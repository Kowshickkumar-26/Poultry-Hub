package com.poultry.ai.service.ai;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poultry.ai.client.AuthServiceClient;
import com.poultry.ai.client.OperationsTelemetryClient;
import com.poultry.ai.dto.AiQueryResponse;
import com.poultry.ai.dto.ChatMessageDto;
import com.poultry.ai.dto.ConversationResponse;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto;
import com.poultry.ai.dto.internal.AiBatchTelemetryDto.BatchSummary;
import com.poultry.ai.dto.internal.FarmerSummaryDto;
import com.poultry.ai.entity.*;
import com.poultry.ai.repository.ChatConversationRepository;
import com.poultry.ai.repository.ChatMessageRepository;
import com.poultry.ai.security.UserPrincipal;
import com.poultry.ai.service.ai.VeterinaryKnowledgeIngestionService.KnowledgeMatch;
import com.poultry.ai.service.ai.VeterinarySafetyGuardrail.SafetyCheckResult;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class VeterinaryAiChatService {

    private final ChatLanguageModel chatLanguageModel;
    private final VeterinaryKnowledgeIngestionService knowledgeService;
    private final FlockDataTools flockDataTools;
    private final VeterinarySafetyGuardrail safetyGuardrail;
    private final AuthServiceClient authServiceClient;
    private final OperationsTelemetryClient telemetryClient;
    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
            You are PoultryAI, the intelligent Farm Operations and Veterinary Intelligence Assistant for PoultryHub.
            
            CORE PRINCIPLES & STRICT INTENT RELEVANCE:
            1. Real-Time MySQL Database is your ABSOLUTE source of truth for all farm telemetry, day records, feed delivery loads, mortality, weights, feed intake, feed stock, bird counts, sales, and vaccines.
            2. Answer PRECISELY and EXCLUSIVELY what the user asks. Do NOT provide broad or unsolicited inventory summaries, bird counts, or extraneous metrics when the user asks a specific question.
            3. When asked "When was the last feed stock loaded?", "When was feed delivered?", or similar feed loading questions:
               - State PRECISELY the latest feed delivery record from the MySQL database logs:
                 * Delivery Date (e.g. September 27, 2026)
                 * Feed Type & Quantity (e.g. 100 Finisher bags)
                 * Total Weight (e.g. 5,000 kg @ 50 kg/bag)
               - Do NOT append unnecessary current stock balance, total consumption, mortality, or estimated days of feed remaining unless the user explicitly asks for them.
            4. When answering clinical, disease, symptom, or management questions:
               - Synthesize the retrieved Veterinary Compendium knowledge and recorded flock observations.
               - Explain potential etiologies, differential diagnoses, environmental risk factors (ventilation, temperature, ammonia, litter quality), and practical bio-security remediation steps.
            5. Pharmacology & Medication Safety:
               - Remind farmers to check manufacturer product labels, calculate dosages based on live body weight/water consumption, observe mandatory slaughter withdrawal periods, and consult a licensed veterinarian before administering prescription drugs.
            6. If specific day records or batch data are requested and do not exist in the database, clearly explain that no record has been logged for that date.
            7. Practical & Actionable Format: Keep answers crisp, structured, and immediately usable in the shed or boardroom—use short bullet points, bold key numbers, and when relevant include concrete next actions the farmer or CEO can take today (e.g., ventilation/temperature targets, litter dryness, drinker checks, or batch cost/FCR levers).
            """;

    public AiQueryResponse processQuery(String rawPrompt, Long loggedInUserId) {
        return processChatInternal(null, null, rawPrompt, loggedInUserId);
    }

    public AiQueryResponse processChat(Long conversationId, Long explicitBatchId, String rawPrompt, Long loggedInUserId) {
        return processChatInternal(conversationId, explicitBatchId, rawPrompt, loggedInUserId);
    }

    private AiQueryResponse processChatInternal(Long conversationId, Long explicitBatchId, String rawPrompt, Long loggedInUserId) {
        long tStart = System.nanoTime();
        UserContext user = resolveUserContext(loggedInUserId);

        String prompt = rawPrompt != null ? rawPrompt.trim() : "";
        if (prompt.isEmpty()) {
            return AiQueryResponse.builder()
                    .answer("Please enter a question regarding your farm operations, flock telemetry, or poultry health.")
                    .category("General Assistance")
                    .build();
        }

        SafetyCheckResult safetyResult = safetyGuardrail.evaluatePrePrompt(prompt);
        if (safetyResult.isSecurityViolation()) {
            return AiQueryResponse.builder()
                    .answer(safetyResult.getSecurityViolationMessage())
                    .category("Security Guardrail")
                    .confidence("High")
                    .requiresVeterinarian(false)
                    .build();
        }

        long tIntentStart = System.nanoTime();
        // Load authorized batches once for this user (enforces strict farmer data isolation)
        List<BatchSummary> authorizedBatches = resolveAuthorizedBatches(user);
        BatchSummary explicitBatch = resolveExplicitBatchIfAuthorized(user, authorizedBatches, explicitBatchId);
        if (explicitBatchId != null && explicitBatch == null) {
            return AiQueryResponse.builder()
                    .answer("I could not access the requested batch. You can only query batches belonging to your farm account.")
                    .category("Authorization Notice")
                    .confidence("High")
                    .build();
        }

        BatchSummary activeBatch = explicitBatch != null
                ? explicitBatch
                : authorizedBatches.stream().filter(b -> b.getStatus() == BatchStatus.ACTIVE).findFirst().orElse(null);
        BatchSummary previousBatch = resolvePreviousBatch(authorizedBatches, activeBatch);

        ChatConversation conversation = getOrCreateConversation(conversationId, user.id(), activeBatch != null ? activeBatch : previousBatch, prompt);
        List<ChatMessageEntity> pastMessages = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.getId());

        QueryContext queryContext = analyzeQueryContext(prompt, pastMessages);
        long intentMs = (System.nanoTime() - tIntentStart) / 1_000_000L;

        // Resolve target batch from natural language AND conversation follow-up context ("its mortality", "that batch")
        String lowerPrompt = prompt.toLowerCase(Locale.ENGLISH);
        BatchSummary targetBatch = resolveTargetBatchFromPrompt(lowerPrompt, authorizedBatches, activeBatch, previousBatch, pastMessages);

        // If user has no batches at all
        if (targetBatch == null && authorizedBatches.isEmpty() && user.role() == Role.FARMER) {
            String noBatchesMsg = "You do not have any batch records yet. Create your first batch from **My Farm** or the **Dashboard** to start tracking mortality, feed, weight, FCR, sales, and expenses.";
            saveMessage(conversation, "USER", prompt, null, null, false, null, null, null);
            saveMessage(conversation, "AI", noBatchesMsg, "Batch Notice", "High (MySQL Database)", false, null, null, null);
            return AiQueryResponse.builder()
                    .answer(noBatchesMsg)
                    .category("Batch Notice")
                    .confidence("High (MySQL Database)")
                    .conversationId(conversation.getId())
                    .build();
        }

        // Contextual Missing-Current-Batch Handling (never silently substitute historical data as current!)
        boolean wantsPreviousBatch = isPreviousBatchQuery(lowerPrompt);
        boolean wantsCurrentOnly = isCurrentBatchOnlyQuery(lowerPrompt);
        if (wantsCurrentOnly && activeBatch == null && user.role() == Role.FARMER) {
            String msg;
            if (previousBatch != null) {
                msg = String.format(
                        "You currently don't have an **active batch** recorded, so live/current metrics are unavailable.\n\nHowever, I can show your latest completed batch (**`%s`**, %s → %s). Ask *\"Show my previous batch details\"* or *\"What was the mortality in `%s`?\"* to inspect its historical records.",
                        previousBatch.getBatchCode(),
                        previousBatch.getStartDate() != null ? previousBatch.getStartDate() : "N/A",
                        previousBatch.getEndDate() != null ? previousBatch.getEndDate() : "N/A",
                        previousBatch.getBatchCode()
                );
            } else {
                msg = "You currently don't have an active batch or any completed batch records yet. Start your first batch to begin tracking live flock performance.";
            }
            saveMessage(conversation, "USER", prompt, null, null, false, null, null, null);
            saveMessage(conversation, "AI", msg, "Batch Notice", "High (MySQL Database)", false, null, null, null);
            return AiQueryResponse.builder()
                    .answer(msg)
                    .category("Batch Notice")
                    .confidence("High (MySQL Database)")
                    .conversationId(conversation.getId())
                    .suggestions(previousBatch != null
                            ? List.of("Show my previous batch details", "What was the mortality in " + previousBatch.getBatchCode() + "?", "Compare all my batches")
                            : List.of("Give me broiler brooding tips", "What vaccines are recommended for broilers?"))
                    .build();
        }

        // Database-First check for explicit previous batch request when none exists
        if (wantsPreviousBatch && previousBatch == null && authorizedBatches.size() <= 1 && !lowerPrompt.contains("compare")) {
            String noPrev = "No previous/completed batch records were found for your farm account yet.";
            saveMessage(conversation, "USER", prompt, null, null, false, null, null, null);
            saveMessage(conversation, "AI", noPrev, "Historical Batch Analysis", "High (MySQL Database)", false, null, null, null);
            return AiQueryResponse.builder()
                    .answer(noPrev)
                    .category("Historical Batch Analysis")
                    .confidence("High (MySQL Database)")
                    .conversationId(conversation.getId())
                    .suggestions(List.of("Give me a summary of my current batch", "What is the current live bird count?", "Check my feed stock"))
                    .build();
        }

        long tDbStart = System.nanoTime();
        boolean isMultiBatchQuery = isMultiBatchComparisonQuery(lowerPrompt, queryContext);
        DatabaseEvidence dbEvidence;
        if (isMultiBatchQuery && !authorizedBatches.isEmpty()) {
            dbEvidence = gatherMultiBatchEvidence(authorizedBatches, activeBatch, previousBatch, lowerPrompt, queryContext);
        } else {
            dbEvidence = gatherDatabaseEvidence(targetBatch, queryContext, user);
        }
        long dbMs = (System.nanoTime() - tDbStart) / 1_000_000L;

        if (dbEvidence.isRequestedRecordMissing()) {
            String batchLabel = targetBatch != null ? targetBatch.getBatchCode() : "N/A";
            String notFoundAnswer = queryContext.getDayNumber() != null
                    ? String.format("I couldn't find a record for Day %d in batch `%s`.", queryContext.getDayNumber(), batchLabel)
                    : "The requested batch records are not available in the database.";
            saveMessage(conversation, "USER", prompt, null, null, false, null, null, null);
            saveMessage(conversation, "AI", notFoundAnswer, "Database Query", "High (MySQL Database)", false, null, null, null);

            return AiQueryResponse.builder()
                    .answer(notFoundAnswer)
                    .category("Database Query")
                    .confidence("High (MySQL Database)")
                    .conversationId(conversation.getId())
                    .suggestions(List.of("Show my previous batch details", "Analyze my current batch", "Check feed stock"))
                    .build();
        }

        // Database-First FAST PATH: return exact MySQL answer immediately without slow LLM call
        boolean requiresKnowledgeRag = queryContext.isClinicalQuery() || queryContext.isManagementQuery()
                || lowerPrompt.contains("recommend") || lowerPrompt.contains("how can i improve") || lowerPrompt.contains("best practice");
        boolean isStructuredDbFastPath = !requiresKnowledgeRag
                && (isMultiBatchQuery || wantsPreviousBatch || queryContext.getDayNumber() != null || queryContext.getMetric() != null);

        long vectorMs = 0L;
        long llmMs = 0L;
        List<KnowledgeMatch> matches = Collections.emptyList();
        String finalAnswer;
        String confidence;

        if (isStructuredDbFastPath) {
            finalAnswer = dbEvidence.getDynamicDatabaseAnswer();
            confidence = "High (MySQL Database)";
        } else {
            long tVecStart = System.nanoTime();
            if (requiresKnowledgeRag) {
                matches = knowledgeService.searchKnowledge(prompt, 4, 0.35);
            }
            vectorMs = (System.nanoTime() - tVecStart) / 1_000_000L;

            List<ChatMessage> conversationMessages = new ArrayList<>();
            conversationMessages.add(new SystemMessage(SYSTEM_PROMPT));

            StringBuilder contextBuilder = new StringBuilder();
            contextBuilder.append("=== AUTHORITATIVE MYSQL DATABASE EVIDENCE ===\n");
            contextBuilder.append(dbEvidence.getEvidenceText()).append("\n");

            if (!matches.isEmpty()) {
                contextBuilder.append("\n=== RETRIEVED VETERINARY KNOWLEDGE COMPENDIUM ===\n");
                for (KnowledgeMatch km : matches) {
                    contextBuilder.append(String.format("--- Topic: %s (Source: %s) ---\n%s\n\n", km.getTopic(), km.getSource(), km.getText()));
                }
            } else if (queryContext.isClinicalQuery()) {
                contextBuilder.append("\n=== VETERINARY KNOWLEDGE NOTICE ===\n");
                contextBuilder.append("Notice: Dynamic vector retrieval returned no specific clinical compendium articles for this query. Provide general, safe, and factual poultry health guidance based on standard avian veterinary principles. Do not invent unverified clinical citations, and explicitly advise physical examination by a licensed avian veterinarian if symptoms are severe.\n\n");
            }

            conversationMessages.add(new SystemMessage(contextBuilder.toString()));

            int startIdx = Math.max(0, pastMessages.size() - 6);
            for (int i = startIdx; i < pastMessages.size(); i++) {
                ChatMessageEntity pme = pastMessages.get(i);
                if ("USER".equalsIgnoreCase(pme.getSender())) {
                    conversationMessages.add(new UserMessage(pme.getText()));
                } else {
                    conversationMessages.add(new AiMessage(pme.getText()));
                }
            }
            conversationMessages.add(new UserMessage(prompt));

            long tLlmStart = System.nanoTime();
            try {
                Response<AiMessage> response = chatLanguageModel.generate(conversationMessages);
                finalAnswer = response.content().text().trim();
                confidence = matches.isEmpty() ? "High (MySQL + AI)" : "High (Hybrid DB + RAG)";
            } catch (Exception e) {
                log.warn("Remote LLM unavailable ({}). Returning verified MySQL database answer.", e.getMessage());
                finalAnswer = dbEvidence.getDynamicDatabaseAnswer();
                confidence = "High (MySQL Database Fallback)";
            }
            llmMs = (System.nanoTime() - tLlmStart) / 1_000_000L;
        }

        long totalMs = (System.nanoTime() - tStart) / 1_000_000L;
        log.info("[AI-TIMING] mode={} total={}ms intent={}ms db={}ms vector={}ms llm={}ms batch={}",
                isStructuredDbFastPath ? "DB_FAST_PATH" : "HYBRID_RAG_LLM",
                totalMs, intentMs, dbMs, vectorMs, llmMs,
                targetBatch != null ? targetBatch.getBatchCode() : "ENTERPRISE");

        boolean isEmergency = safetyResult.isEmergency() || finalAnswer.toLowerCase(Locale.ENGLISH).contains("emergency");
        if (queryContext.isClinicalQuery()) {
            finalAnswer = safetyGuardrail.sanitizeAndEnforcePostResponse(finalAnswer, isEmergency);
        }

        List<String> possibleCauses = extractDynamicCauses(finalAnswer, matches);
        List<String> recommendedActions = extractDynamicActions(finalAnswer, queryContext);
        List<String> sourceCitations = matches.stream()
                .map(m -> String.format("%s (%s)", m.getSource(), m.getTopic()))
                .distinct()
                .collect(Collectors.toList());

        List<String> keyInsights = generateKeyInsights(targetBatch != null ? targetBatch : activeBatch);
        List<String> suggestions = generateFollowUpSuggestions(queryContext);

        saveMessage(conversation, "USER", prompt, null, null, false, null, null, null);
        saveMessage(conversation, "AI", finalAnswer, queryContext.getCategory(), confidence,
                queryContext.isClinicalQuery(), keyInsights, safetyResult.getEmergencyWarnings(), sourceCitations);

        return AiQueryResponse.builder()
                .answer(finalAnswer)
                .category(queryContext.getCategory())
                .confidence(confidence)
                .requiresVeterinarian(queryContext.isClinicalQuery() && (isEmergency || finalAnswer.toLowerCase(Locale.ENGLISH).contains("veterinarian")))
                .possibleCauses(possibleCauses)
                .recommendedActions(recommendedActions)
                .keyInsights(keyInsights)
                .warningSigns(safetyResult.getEmergencyWarnings())
                .sources(sourceCitations)
                .suggestions(suggestions)
                .conversationId(conversation.getId())
                .dataPoints(dbEvidence.getDataPoints())
                .build();
    }

    private UserContext resolveUserContext(Long loggedInUserId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal && principal.getId().equals(loggedInUserId)) {
            return new UserContext(principal.getId(), principal.getName(), principal.getRole());
        }
        AuthServiceClient.UserProfileDto userDto = authServiceClient.findUserById(loggedInUserId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + loggedInUserId));
        return new UserContext(userDto.getId(), userDto.getName(), userDto.getRole());
    }

    private List<BatchSummary> resolveAuthorizedBatches(UserContext user) {
        List<BatchSummary> raw;
        if (user.role() == Role.FARMER) {
            FarmerSummaryDto farmer = authServiceClient.findFarmerByUserId(user.id()).orElse(null);
            if (farmer == null) {
                return Collections.emptyList();
            }
            raw = telemetryClient.getBatchesByFarmer(farmer.getId());
        } else if (user.role() == Role.CEO) {
            raw = telemetryClient.getAllBatches();
        } else {
            return Collections.emptyList();
        }

        List<BatchSummary> sorted = new ArrayList<>(raw);
        sorted.sort((a, b) -> {
            if (a.getStartDate() != null && b.getStartDate() != null) {
                int cmp = b.getStartDate().compareTo(a.getStartDate());
                if (cmp != 0) return cmp;
            }
            long idA = a.getId() != null ? a.getId() : 0L;
            long idB = b.getId() != null ? b.getId() : 0L;
            return Long.compare(idB, idA);
        });
        return sorted;
    }

    private BatchSummary resolveExplicitBatchIfAuthorized(UserContext user, List<BatchSummary> authorizedBatches, Long explicitBatchId) {
        if (explicitBatchId == null) return null;
        return authorizedBatches.stream()
                .filter(b -> explicitBatchId.equals(b.getId()))
                .findFirst()
                .orElse(null);
    }

    private BatchSummary resolvePreviousBatch(List<BatchSummary> sortedBatches, BatchSummary activeBatch) {
        return sortedBatches.stream()
                .filter(b -> b.getStatus() == BatchStatus.COMPLETED)
                .filter(b -> activeBatch == null || !Objects.equals(b.getId(), activeBatch.getId()))
                .findFirst()
                .orElseGet(() -> sortedBatches.stream()
                        .filter(b -> activeBatch == null || !Objects.equals(b.getId(), activeBatch.getId()))
                        .findFirst()
                        .orElse(null));
    }

    private BatchSummary resolveTargetBatchFromPrompt(
            String lower,
            List<BatchSummary> sortedBatches,
            BatchSummary activeBatch,
            BatchSummary previousBatch,
            List<ChatMessageEntity> pastMessages
    ) {
        // 1. Explicit batch code mention in current prompt (e.g., "BATCH-05")
        BatchSummary explicitByCode = findAuthorizedBatchByCode(lower, sortedBatches);
        if (explicitByCode != null) return explicitByCode;

        // 2. Explicit relative references
        if (lower.contains("oldest batch") || lower.contains("first batch") || lower.contains("earliest batch")) {
            return sortedBatches.isEmpty() ? null : sortedBatches.get(sortedBatches.size() - 1);
        }
        if (isPreviousBatchQuery(lower)) {
            return previousBatch != null ? previousBatch : activeBatch;
        }
        if (lower.contains("current batch") || lower.contains("active batch") || lower.contains("present batch") || lower.contains("this batch")) {
            return activeBatch != null ? activeBatch : previousBatch;
        }

        // 3. Follow-up pronoun / context resolution ("its mortality", "that batch", "it")
        boolean isFollowUpRef = lower.contains(" its ") || lower.startsWith("its ") || lower.contains("that batch")
                || lower.contains("same batch") || lower.contains(" it ") || lower.endsWith(" it?")
                || lower.contains("earlier") || lower.contains("previously");
        if (isFollowUpRef && pastMessages != null && !pastMessages.isEmpty()) {
            for (int i = pastMessages.size() - 1; i >= Math.max(0, pastMessages.size() - 6); i--) {
                String pastText = pastMessages.get(i).getText();
                if (pastText == null) continue;
                BatchSummary referenced = findAuthorizedBatchByCode(pastText.toLowerCase(Locale.ENGLISH), sortedBatches);
                if (referenced != null) return referenced;
            }
        }

        if (activeBatch != null) return activeBatch;
        return previousBatch != null ? previousBatch : (sortedBatches.isEmpty() ? null : sortedBatches.get(0));
    }

    private BatchSummary findAuthorizedBatchByCode(String lowerText, List<BatchSummary> sortedBatches) {
        Pattern codePattern = Pattern.compile("\\b(batch[-\\s]?\\d+)\\b", Pattern.CASE_INSENSITIVE);
        Matcher codeMatcher = codePattern.matcher(lowerText);
        while (codeMatcher.find()) {
            String normalizedRef = codeMatcher.group(1).replaceAll("[\\s-]+", "-").toUpperCase(Locale.ENGLISH);
            for (BatchSummary b : sortedBatches) {
                if (b.getBatchCode() != null && b.getBatchCode().replaceAll("[\\s-]+", "-").toUpperCase(Locale.ENGLISH).equals(normalizedRef)) {
                    return b;
                }
            }
        }
        return null;
    }

    private boolean isCurrentBatchOnlyQuery(String lower) {
        if (isPreviousBatchQuery(lower) || lower.contains("compare") || lower.contains("all batch")
                || lower.contains("history") || lower.contains("oldest") || lower.contains("first batch")) {
            return false;
        }
        return lower.contains("currently alive") || lower.contains("current live") || lower.contains("current mortality")
                || lower.contains("current batch") || lower.contains("active batch") || lower.contains("today's mortality")
                || lower.contains("birds alive now") || lower.contains("right now");
    }

    private boolean isPreviousBatchQuery(String lower) {
        return lower.contains("previous batch") || lower.contains("last batch") || lower.contains("completed batch")
                || lower.contains("past batch") || lower.contains("ended batch") || lower.contains("old batch")
                || lower.contains("last completed") || lower.contains("earlier batch") || lower.contains("previous production");
    }

    private boolean isMultiBatchComparisonQuery(String lower, QueryContext ctx) {
        if (lower.contains("compare") || lower.contains("all batch") || lower.contains("all my batch")
                || lower.contains("highest mortality") || lower.contains("lowest mortality")
                || lower.contains("best batch") || lower.contains("best performing") || lower.contains("best-performing")
                || lower.contains("worst batch") || lower.contains("worst performing") || lower.contains("worst-performing")
                || lower.contains("better") || lower.contains("which batch") || lower.contains("last two batch")
                || lower.contains("previous batches") || lower.contains("batch history")) {
            return true;
        }
        return "COMPARE".equals(ctx.getMetric()) || "MORTALITY_COMPARISON".equals(ctx.getMetric());
    }

    private DatabaseEvidence gatherMultiBatchEvidence(
            List<BatchSummary> authorizedBatches,
            BatchSummary activeBatch,
            BatchSummary previousBatch,
            String lower,
            QueryContext ctx
    ) {
        // Limit to max 10 most recent batches for speed & bounded telemetry fetching
        List<BatchSummary> batchesToCompare;
        if (lower.contains("last two") && activeBatch != null && previousBatch != null) {
            batchesToCompare = List.of(activeBatch, previousBatch);
        } else {
            batchesToCompare = authorizedBatches.size() > 10 ? authorizedBatches.subList(0, 10) : authorizedBatches;
        }

        StringBuilder sb = new StringBuilder();
        StringBuilder ev = new StringBuilder("=== MULTI-BATCH COMPARISON (MYSQL DATABASE) ===\n");
        if (lower.contains("last two") && batchesToCompare.size() == 2) {
            sb.append("### Comparison: Current vs Previous Batch\n\n");
        } else {
            sb.append("### Historical Batch Comparison (MySQL Records)\n\n");
        }
        sb.append("| Batch | Status | Dates | Days | Initial | Mortality | Sold | Live | Feed (kg) | Avg Wt (g) | FCR | Sales (Rs.) | Expenses (Rs.) | Margin (Rs.) |\n");
        sb.append("| :--- | :--- | :--- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |\n");

        BatchSummary lowestMortBatch = null;
        double lowestMortRate = Double.MAX_VALUE;
        BatchSummary highestMortBatch = null;
        double highestMortRate = -1.0;
        BatchSummary bestFcrBatch = null;
        double bestFcr = Double.MAX_VALUE;

        List<Map<String, Object>> batchStatsList = new ArrayList<>();
        for (BatchSummary b : batchesToCompare) {
            Optional<AiBatchTelemetryDto> telOpt = telemetryClient.getBatchTelemetry(b.getId());
            if (telOpt.isEmpty()) continue;
            Map<String, Object> ov = flockDataTools.buildFlockOverview(telOpt.get());
            batchStatsList.add(ov);

            int initial = ((Number) ov.get("initialBirds")).intValue();
            int live = ((Number) ov.get("remainingLiveBirds")).intValue();
            int sold = ((Number) ov.get("totalBirdsSold")).intValue();
            int mort = ((Number) ov.get("cumulativeMortality")).intValue();
            double mortPct = ((Number) ov.get("mortalityPercentage")).doubleValue();
            BigDecimal feedKg = ov.get("totalFeedConsumedKg") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            BigDecimal rev = ov.get("totalSalesRevenue") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            BigDecimal exp = ov.get("totalExpenses") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            BigDecimal margin = rev.subtract(exp);
            Object fcrObj = ov.get("cumulativeFCR");
            Object weightObj = ov.get("latestAverageWeightG");

            String row = String.format(
                    "| **%s** | %s | %s → %s | %d | %,d | %,d (%.2f%%) | %,d | %,d | %,.0f | %s | %s | %,.0f | %,.0f | %,.0f |\n",
                    b.getBatchCode(), b.getStatus(), ov.get("startDate"), ov.get("endDate"),
                    ((Number) ov.get("ageInDays")).intValue(),
                    initial, mort, mortPct, sold, live, feedKg.doubleValue(), weightObj, fcrObj,
                    rev.doubleValue(), exp.doubleValue(), margin.doubleValue()
            );
            sb.append(row);
            ev.append(row);

            if (initial > 0) {
                if (mortPct < lowestMortRate) { lowestMortRate = mortPct; lowestMortBatch = b; }
                if (mortPct > highestMortRate) { highestMortRate = mortPct; highestMortBatch = b; }
            }
            if (fcrObj instanceof BigDecimal fcrBd && fcrBd.compareTo(BigDecimal.ZERO) > 0 && fcrBd.doubleValue() < bestFcr) {
                bestFcr = fcrBd.doubleValue();
                bestFcrBatch = b;
            }
        }

        if (batchStatsList.isEmpty()) {
            return new DatabaseEvidence(true, "No batch records available.", "No batch records could be retrieved from MySQL.", Collections.emptyMap());
        }

        sb.append("\n**Key Takeaways (Calculated from MySQL):**\n");
        if (lowestMortBatch != null) {
            sb.append(String.format("- Lowest Mortality: **`%s`** (**%.2f%%**)\n", lowestMortBatch.getBatchCode(), lowestMortRate));
        }
        if (highestMortBatch != null) {
            sb.append(String.format("- Highest Mortality: **`%s`** (**%.2f%%**)\n", highestMortBatch.getBatchCode(), highestMortRate));
        }
        if (bestFcrBatch != null) {
            sb.append(String.format("- Best FCR: **`%s`** (**%.3f**)\n", bestFcrBatch.getBatchCode(), bestFcr));
        }

        return new DatabaseEvidence(false, ev.toString(), sb.toString(), Map.of("batchesCompared", batchStatsList));
    }

    private QueryContext analyzeQueryContext(String prompt, List<ChatMessageEntity> pastMessages) {
        String lower = prompt.toLowerCase();
        Integer dayNumber = extractDayNumber(lower);
        String metric = extractMetric(lower);
        boolean isClinical = isClinicalPrompt(lower);
        boolean isManagement = isManagementPrompt(lower);

        if (dayNumber == null && !pastMessages.isEmpty()) {
            if (lower.contains("next day") || lower.contains("day after")) {
                Integer prevDay = findPreviousReferencedDay(pastMessages);
                if (prevDay != null) dayNumber = prevDay + 1;
            }
        }

        if (metric == null && !pastMessages.isEmpty()) {
            metric = findPreviousReferencedMetric(pastMessages);
        }

        String category = deduceCategory(prompt, metric, isClinical, dayNumber);
        return new QueryContext(dayNumber, metric, isClinical, isManagement, category);
    }

    private Integer extractDayNumber(String text) {
        Pattern p1 = Pattern.compile("\\b(?:day|age)[\\s-]*(\\d+)\\b|\\b(\\d+)(?:st|nd|rd|th)\\s*day\\b");
        Matcher m1 = p1.matcher(text);
        if (m1.find()) {
            String numStr = m1.group(1) != null ? m1.group(1) : m1.group(2);
            try {
                return Integer.parseInt(numStr);
            } catch (NumberFormatException ignored) {}
        }
        for (Map.Entry<String, Integer> entry : getWordNumberMap().entrySet()) {
            if (text.contains(entry.getKey())) return entry.getValue();
        }
        Pattern p2 = Pattern.compile("\\b(?:what about|and|how about|on)\\s+(\\d+)\\b");
        Matcher m2 = p2.matcher(text);
        if (m2.find()) {
            try {
                int val = Integer.parseInt(m2.group(1));
                if (val >= 1 && val <= 60) return val;
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    private Map<String, Integer> getWordNumberMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("first day", 1); map.put("day one", 1);
        map.put("second day", 2); map.put("day two", 2);
        map.put("third day", 3); map.put("day three", 3);
        map.put("fourth day", 4); map.put("day four", 4);
        map.put("fifth day", 5); map.put("day five", 5);
        map.put("sixth day", 6); map.put("day six", 6);
        map.put("seventh day", 7); map.put("day seven", 7);
        map.put("eighth day", 8); map.put("day eight", 8);
        map.put("ninth day", 9); map.put("day nine", 9);
        map.put("tenth day", 10); map.put("day ten", 10);
        return map;
    }

    private String extractMetric(String lower) {
        boolean hasTemporalWord = lower.contains("when") || lower.contains("last") || lower.contains("latest")
                || lower.contains("recent") || lower.contains("date") || lower.contains("time")
                || lower.contains("first") || lower.contains("newest") || lower.contains("previous");
        boolean hasFeedDeliveryWord = lower.contains("load") || lower.contains("deliver") || lower.contains("arrival")
                || lower.contains("received") || lower.contains("stocked") || lower.contains("added")
                || lower.contains("supply") || lower.contains("supplied");
        boolean hasFeedWord = lower.contains("feed");

        if ((hasTemporalWord && hasFeedWord) || (hasFeedWord && hasFeedDeliveryWord) || lower.contains("stock loaded") || lower.contains("last delivery")) {
            if (!lower.contains("remaining") && !lower.contains("balance") && !lower.contains("left")
                    && !lower.contains("how much feed is left") && !lower.contains("how much feed left") && !lower.contains("how much feed do we have")) {
                return "FEED_DELIVERY";
            }
        }
        if (lower.contains("feed stock") || lower.contains("feed balance") || lower.contains("bags left")
                || lower.contains("stock remaining") || lower.contains("feed remaining")
                || lower.contains("how much feed is left") || lower.contains("how much feed left")
                || lower.contains("how much feed do we have") || lower.contains("current stock") || lower.contains("current feed")) {
            return "FEED_STOCK";
        }
        if (lower.contains("feed intake") || lower.contains("feed consumed") || lower.contains("feed consumption")
                || lower.contains("consumed kg") || lower.contains("eaten") || lower.contains("feed used")) {
            return "FEED_CONSUMPTION";
        }
        if (lower.contains("sold") || lower.contains("sales") || lower.contains("revenue") || lower.contains("lifting") || lower.contains("birds sold")) return "SALES";
        if (lower.contains("lowest mortality") || lower.contains("highest mortality")) return "MORTALITY_COMPARISON";
        if (lower.contains("compare") || lower.contains("previous batches") || lower.contains("all batch") || lower.contains("batch history")) return "COMPARE";
        if (lower.contains("previous batch") || lower.contains("last batch") || lower.contains("old batch")
                || lower.contains("earlier batch") || lower.contains("last completed") || lower.contains("previous production")) return "PREVIOUS_BATCH";
        if (lower.contains("mortality") || lower.contains("died") || lower.contains("dead") || lower.contains("death") || lower.contains("die")) return "MORTALITY";
        if (lower.contains("live bird") || lower.contains("remaining bird") || lower.contains("bird count") || lower.contains("birds left") || lower.contains("how many birds") || lower.contains("live count") || lower.contains("birds alive")) return "LIVE_BIRDS";
        if (lower.contains("weight") || lower.contains("weigh") || lower.contains("heavy") || lower.contains("grams") || lower.contains("gain")) return "WEIGHT";
        if (lower.contains("fcr") || lower.contains("feed conversion")) return "FCR";
        if (lower.contains("vaccin") || lower.contains("gumboro") || lower.contains("lasota") || lower.contains("marek") || lower.contains("immuniz")) return "VACCINE";
        if (lower.contains("expense") || lower.contains("cost") || lower.contains("spent") || lower.contains("spending")) return "EXPENSE";
        if (lower.contains("remark") || lower.contains("note") || lower.contains("observation")) return "REMARK";
        if (lower.contains("age") || lower.contains("how old") || lower.contains("what day are we")) return "AGE";
        if (lower.contains("summary") || lower.contains("overview") || lower.contains("status") || lower.contains("performance") || lower.contains("current batch") || lower.contains("my batch") || lower.contains("analyze")) return "SUMMARY";
        return null;
    }

    private boolean isClinicalPrompt(String lower) {
        return lower.contains("cough") || lower.contains("snick") || lower.contains("gasp") || lower.contains("rattle")
                || lower.contains("diarrhea") || lower.contains("droppings") || lower.contains("bloody") || lower.contains("white diarrhea")
                || lower.contains("paralysis") || lower.contains("torticollis") || lower.contains("twisted neck")
                || lower.contains("coccidiosis") || lower.contains("newcastle") || lower.contains("gumboro") || lower.contains("bronchitis")
                || lower.contains("sick") || lower.contains("disease") || lower.contains("treatment") || lower.contains("infection")
                || lower.contains("antibiotic") || lower.contains("dose") || lower.contains("dosage") || lower.contains("medicine") || lower.contains("tornic") || lower.contains("enrofloxacin")
                || lower.contains("warning signs") || lower.contains("symptom");
    }

    private boolean isManagementPrompt(String lower) {
        return lower.contains("heat") || lower.contains("panting") || lower.contains("summer") || lower.contains("temperature")
                || lower.contains("ventilation") || lower.contains("airflow") || lower.contains("ammonia") || lower.contains("litter")
                || lower.contains("biosecurity") || lower.contains("water line") || lower.contains("lighting") || lower.contains("brooding");
    }

    private Integer findPreviousReferencedDay(List<ChatMessageEntity> pastMessages) {
        for (int i = pastMessages.size() - 1; i >= 0; i--) {
            Integer day = extractDayNumber(pastMessages.get(i).getText().toLowerCase());
            if (day != null) return day;
        }
        return null;
    }

    private String findPreviousReferencedMetric(List<ChatMessageEntity> pastMessages) {
        for (int i = pastMessages.size() - 1; i >= 0; i--) {
            String m = extractMetric(pastMessages.get(i).getText().toLowerCase());
            if (m != null) return m;
        }
        return "MORTALITY";
    }

    private String deduceCategory(String prompt, String metric, boolean isClinical, Integer dayNumber) {
        String p = prompt.toLowerCase();
        if (p.contains("medicine") || p.contains("dose") || p.contains("dosage") || p.contains("tornic") || p.contains("antibiotic") || p.contains("enrofloxacin")) return "Medication Safety";
        if (p.contains("heat") || p.contains("summer") || p.contains("panting")) return "Heat Stress Management";
        if (p.contains("warning") || p.contains("cough") || p.contains("sick") || p.contains("sneeze") || p.contains("respiratory") || isClinical) return "Health & Warning Signs";
        if ("FEED_DELIVERY".equals(metric)) return "Feed Deliveries & Logistics";
        if ("FEED_STOCK".equals(metric) || "FEED_CONSUMPTION".equals(metric)) return "Feed & Inventory";
        if ("LIVE_BIRDS".equals(metric)) return "Flock Count & Population";
        if ("WEIGHT".equals(metric) || p.contains("weight") || p.contains("gain")) return "Weight & Growth";
        if ("FCR".equals(metric) || p.contains("fcr")) return "FCR & Efficiency";
        if (p.contains("lowest mortality") || p.contains("highest mortality") || "MORTALITY_COMPARISON".equals(metric)) return "Mortality Analysis";
        if ("PREVIOUS_BATCH".equals(metric)) return "Historical Batch Analysis";
        if ("COMPARE".equals(metric) || p.contains("compare") || p.contains("batch history")) return "Comparative Performance";
        if ("MORTALITY".equals(metric)) return "Mortality Analysis";
        if ("VACCINE".equals(metric)) return "Vaccination Schedule & History";
        if ("SALES".equals(metric) || "EXPENSE".equals(metric)) return "Sales & Financials";
        if (p.contains("current batch") || p.contains("active batch") || p.contains("my batch") || p.contains("analyze my batch")) return "Current Batch Analysis";
        if (dayNumber != null) return "Day " + dayNumber + " Record";
        return "Farm Intelligence & Operations";
    }

    private DatabaseEvidence gatherDatabaseEvidence(BatchSummary activeBatch, QueryContext ctx, UserContext user) {
        if (activeBatch == null) {
            if (user.role() == Role.CEO) {
                List<BatchSummary> allBatches = telemetryClient.getAllBatches();
                List<BatchSummary> activeBatches = allBatches.stream().filter(b -> b.getStatus() == BatchStatus.ACTIVE).toList();
                List<BatchSummary> completedBatches = allBatches.stream().filter(b -> b.getStatus() == BatchStatus.COMPLETED).toList();

                int totalActiveBirds = activeBatches.stream().mapToInt(b -> b.getInitialBirds() != null ? b.getInitialBirds() : 0).sum();
                int totalTrackedBirds = allBatches.stream().mapToInt(b -> b.getInitialBirds() != null ? b.getInitialBirds() : 0).sum();

                StringBuilder sb = new StringBuilder();
                sb.append("=== ENTERPRISE FLOCK OVERVIEW (CEO SUITE) ===\n");
                sb.append(String.format("Total Registered Batches: %d (%d Active, %d Completed)\n", allBatches.size(), activeBatches.size(), completedBatches.size()));
                sb.append(String.format("Total Active Birds Placed: %,d birds\n", totalActiveBirds));
                sb.append(String.format("Total Tracked Lifetime Birds: %,d birds\n", totalTrackedBirds));

                String dynamicAnswer = String.format("### Enterprise Overview\n\n- **Active Batches:** %d batches (%,d birds in production)\n- **Completed Batches:** %d batches in archive\n- **Total Batches Tracked:** %d batches (%,d lifetime birds placed)",
                        activeBatches.size(), totalActiveBirds, completedBatches.size(), allBatches.size(), totalTrackedBirds);

                return new DatabaseEvidence(false, sb.toString(), dynamicAnswer, Map.of(
                        "totalBatches", allBatches.size(),
                        "activeBatches", activeBatches.size(),
                        "totalActiveBirds", totalActiveBirds
                ));
            }
            return new DatabaseEvidence(true, "No active batch found.", "You currently do not have an active batch.", Collections.emptyMap());
        }

        AiBatchTelemetryDto telemetry = telemetryClient.getBatchTelemetry(activeBatch.getId())
                .orElseThrow(() -> new IllegalStateException("Unable to load flock telemetry for batch " + activeBatch.getId()));

        Map<String, Object> dataPoints = new LinkedHashMap<>();
        StringBuilder evidence = new StringBuilder();

        int flockAge = calculateAge(activeBatch.getStartDate());
        Map<String, Object> overview = flockDataTools.buildFlockOverview(telemetry);
        dataPoints.put("flockOverview", overview);

        evidence.append(String.format("=== BATCH PROFILE: %s ===\n", activeBatch.getBatchCode()));
        evidence.append(String.format("Status: %s | Start Date: %s | Current Age: Day %d\n", activeBatch.getStatus(), activeBatch.getStartDate(), flockAge));
        evidence.append(String.format("Initial Birds Placed: %,d | Current Live Birds: %,d | Cumulative Mortality: %,d (%.2f%%)\n",
                overview.get("initialBirds"), overview.get("remainingLiveBirds"), overview.get("cumulativeMortality"), ((Number) overview.get("mortalityPercentage")).doubleValue()));
        evidence.append(String.format("Latest Recorded Avg Weight: %s g | Cumulative FCR: %s\n", overview.get("latestAverageWeightG"), overview.get("cumulativeFCR")));
        evidence.append(String.format("Current Remaining Feed Stock: %s kg (%s bags)\n\n", overview.get("currentFeedStockKg"), overview.get("currentFeedStockBags")));

        boolean dayRecordMissing = false;
        Map<String, Object> targetDayRecord = null;
        if (ctx.getDayNumber() != null) {
            targetDayRecord = flockDataTools.buildDayRecord(telemetry, ctx.getDayNumber());
            boolean found = Boolean.TRUE.equals(targetDayRecord.get("found"));
            if (!found) {
                dayRecordMissing = true;
            } else {
                dataPoints.put("dayRecord", targetDayRecord);
                evidence.append(String.format("=== SPECIFIC QUERY RECORD: DAY %d ===\n", ctx.getDayNumber()));
                evidence.append(String.format("Date: %s | Daily Mortality: %s (Morning: %s, Afternoon: %s)\n",
                        targetDayRecord.get("recordDate"), targetDayRecord.get("mortality"), targetDayRecord.get("morningMortality"), targetDayRecord.get("afternoonMortality")));
                evidence.append(String.format("Cumulative Mortality to Day %d: %s birds (%.2f%%) | Remaining Live Birds: %,d\n",
                        ctx.getDayNumber(), targetDayRecord.get("cumulativeMortality"), ((Number) targetDayRecord.get("cumulativeMortalityPercentage")).doubleValue(), ((Number) targetDayRecord.get("remainingBirds")).intValue()));
                evidence.append(String.format("Feed Consumed: %s kg (%s bags of %s) | Closing Stock: %s bags\n",
                        targetDayRecord.get("feedConsumedKg"), targetDayRecord.get("feedBagsConsumed"), targetDayRecord.get("feedType"), targetDayRecord.get("closingFeedStockBags")));
                evidence.append(String.format("Average Bird Weight: %s g | Day FCR: %s (Standard: %s)\n",
                        targetDayRecord.get("averageWeightG"), targetDayRecord.get("fcr"), targetDayRecord.get("standardFcr")));
                if (targetDayRecord.get("notes") != null && !targetDayRecord.get("notes").toString().isBlank()) {
                    evidence.append(String.format("Farmer Daily Notes: \"%s\"\n", targetDayRecord.get("notes")));
                }
                evidence.append("\n");
            }
        }

        Map<String, Object> feedSummary = flockDataTools.buildFeedStockAndConsumption(telemetry);
        dataPoints.put("feedSummary", feedSummary);
        evidence.append("=== FEED DELIVERIES & INVENTORY (MYSQL DATABASE) ===\n");
        @SuppressWarnings("unchecked")
        Map<String, Object> latestDeliv = (Map<String, Object>) feedSummary.get("latestDelivery");
        if (latestDeliv != null) {
            String lDate = latestDeliv.get("formattedDate") != null ? latestDeliv.get("formattedDate").toString() : latestDeliv.get("date").toString();
            evidence.append(String.format("LATEST FEED DELIVERY / LOAD RECORD:\n  - Delivery Date: %s (%s)\n  - Feed Type: %s\n  - Quantity: %s bags (%s kg/bag = %,.0f kg total)\n\n",
                    lDate, latestDeliv.get("date"), latestDeliv.get("feedType"), latestDeliv.get("bags"),
                    latestDeliv.get("weightPerBagKg"), ((Number) latestDeliv.get("totalWeightKg")).doubleValue()));
        } else {
            evidence.append("LATEST FEED DELIVERY RECORD: None recorded yet\n\n");
        }

        Map<String, Object> growthSummary = flockDataTools.buildGrowthAndFcrMetrics(telemetry);
        dataPoints.put("growthSummary", growthSummary);

        Map<String, Object> vaxSummary = flockDataTools.buildVaccinationHistory(telemetry);
        dataPoints.put("vaccines", vaxSummary);
        evidence.append("=== VACCINATION RECORDS ===\n");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> vList = (List<Map<String, Object>>) vaxSummary.get("vaccinationRecords");
        if (vList != null && !vList.isEmpty()) {
            for (Map<String, Object> v : vList) {
                evidence.append(String.format("- %s (Administered on: %s, Flock Age: Day %s)\n", v.get("vaccineName"), v.get("givenDate"), v.get("ageDays")));
            }
        } else {
            evidence.append("No vaccinations logged yet for this batch.\n");
        }
        evidence.append("\n");

        Map<String, Object> remSummary = flockDataTools.buildRecentObservationsAndRemarks(telemetry);
        dataPoints.put("remarks", remSummary);
        evidence.append("=== RECENT FARMER / CLINICAL OBSERVATIONS ===\n");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rList = (List<Map<String, Object>>) remSummary.get("remarks");
        if (rList != null && !rList.isEmpty()) {
            for (Map<String, Object> r : rList) {
                evidence.append(String.format("- [%s] %s: %s\n", r.get("date"), r.get("author"), r.get("note")));
            }
        } else {
            evidence.append("No clinical observations or notes recorded.\n");
        }
        evidence.append("\n");

        Map<String, Object> salesSummary = flockDataTools.buildFinancialSummary(telemetry);
        dataPoints.put("sales", salesSummary);
        evidence.append("=== SALES & LIFTING ===\n");
        evidence.append(String.format("Total Birds Sold: %,d | Total Sales Revenue: Rs. %,.2f | Lifting Entries: %s\n",
                salesSummary.get("totalBirdsSold"), ((Number) salesSummary.get("totalSalesRevenue")).doubleValue(), salesSummary.get("salesEntriesCount")));

        String dynamicAnswer = buildDynamicDatabaseAnswer(ctx, activeBatch, overview, targetDayRecord, feedSummary, salesSummary, remSummary, growthSummary, vaxSummary, user);
        return new DatabaseEvidence(dayRecordMissing, evidence.toString(), dynamicAnswer, dataPoints);
    }

    private String buildDynamicDatabaseAnswer(
            QueryContext ctx,
            BatchSummary activeBatch,
            Map<String, Object> overview,
            Map<String, Object> dayRecord,
            Map<String, Object> feedSummary,
            Map<String, Object> salesSummary,
            Map<String, Object> remSummary,
            Map<String, Object> growthSummary,
            Map<String, Object> vaxSummary,
            UserContext user
    ) {
        if (dayRecord != null && Boolean.TRUE.equals(dayRecord.get("found"))) {
            int day = ctx.getDayNumber();
            String metric = ctx.getMetric() != null ? ctx.getMetric() : "ALL";
            if ("MORTALITY".equals(metric)) {
                return String.format("On **Day %d** of batch `%s`, recorded mortality was **%s birds** (%s in the morning, %s in the afternoon). Cumulative mortality reached **%s birds** (%.2f%%), with **%,d** live birds remaining.",
                        day, activeBatch.getBatchCode(), dayRecord.get("mortality"), dayRecord.get("morningMortality"), dayRecord.get("afternoonMortality"),
                        dayRecord.get("cumulativeMortality"), ((Number) dayRecord.get("cumulativeMortalityPercentage")).doubleValue(),
                        ((Number) dayRecord.get("remainingBirds")).intValue());
            }
            if ("WEIGHT".equals(metric)) {
                return String.format("On **Day %d**, the recorded average bird weight for batch `%s` was **%s g**.", day, activeBatch.getBatchCode(), dayRecord.get("averageWeightG"));
            }
            if ("FEED".equals(metric) || "FEED_CONSUMPTION".equals(metric)) {
                return String.format("On **Day %d**, the flock consumed **%s kg** (%s bags of %s feed).", day, dayRecord.get("feedConsumedKg"), dayRecord.get("feedBagsConsumed"), dayRecord.get("feedType"));
            }
            if ("FCR".equals(metric)) {
                return String.format("On **Day %d**, the recorded Feed Conversion Ratio (FCR) was **%s** (standard benchmark: %s).", day, dayRecord.get("fcr"), dayRecord.get("standardFcr"));
            }
            return String.format("### Day %d Telemetry (`%s`)\n- **Mortality:** %s birds (%s morning, %s afternoon)\n- **Cumulative Mortality:** %s birds (%.2f%%)\n- **Remaining Live Birds:** %,d birds\n- **Feed Consumed:** %s kg (%s bags)\n- **Average Weight:** %s g\n- **FCR:** %s",
                    day, activeBatch.getBatchCode(), dayRecord.get("mortality"), dayRecord.get("morningMortality"), dayRecord.get("afternoonMortality"),
                    dayRecord.get("cumulativeMortality"), ((Number) dayRecord.get("cumulativeMortalityPercentage")).doubleValue(),
                    ((Number) dayRecord.get("remainingBirds")).intValue(), dayRecord.get("feedConsumedKg"), dayRecord.get("feedBagsConsumed"),
                    dayRecord.get("averageWeightG"), dayRecord.get("fcr"));
        }

        if ("FEED_DELIVERY".equals(ctx.getMetric())) {
            @SuppressWarnings("unchecked")
            Map<String, Object> latestLoad = (Map<String, Object>) feedSummary.get("latestDelivery");
            if (latestLoad != null) {
                String dDate = latestLoad.get("formattedDate") != null ? latestLoad.get("formattedDate").toString() : latestLoad.get("date").toString();
                return String.format("The last feed stock was loaded on **%s** — **%s %s bags** (**%,.0f kg** at %s kg/bag).",
                        dDate, latestLoad.get("bags"), latestLoad.get("feedType"),
                        ((Number) latestLoad.get("totalWeightKg")).doubleValue(), latestLoad.get("weightPerBagKg"));
            }
            return String.format("No feed load deliveries have been recorded for batch `%s` yet.", activeBatch.getBatchCode());
        }

        if ("FEED_STOCK".equals(ctx.getMetric())) {
            return String.format("Current feed stock remaining for batch `%s` is **%,.0f kg** (approx. **%s bags**). Total loaded: **%,.0f kg**, total consumed: **%,.0f kg**.",
                    activeBatch.getBatchCode(), ((Number) feedSummary.get("currentStockKg")).doubleValue(),
                    feedSummary.get("currentStockBags"), ((Number) feedSummary.get("totalLoadedKg")).doubleValue(),
                    ((Number) feedSummary.get("totalConsumedKg")).doubleValue());
        }

        if ("FEED_CONSUMPTION".equals(ctx.getMetric())) {
            return String.format("Total feed consumed to date for batch `%s` is **%,.0f kg** (approx. **%s bags**). Latest daily intake was **%s kg**.",
                    activeBatch.getBatchCode(), ((Number) feedSummary.get("totalConsumedKg")).doubleValue(),
                    feedSummary.get("totalConsumedBags"), feedSummary.get("latestDailyIntakeKg"));
        }

        if ("LIVE_BIRDS".equals(ctx.getMetric()) || "Flock Count & Population".equals(ctx.getCategory())) {
            return String.format("Current live bird count for batch `%s` is **%,d birds** (out of %,d initial birds placed). Cumulative mortality is **%s birds** (%.2f%%).",
                    activeBatch.getBatchCode(), ((Number) overview.get("remainingLiveBirds")).intValue(),
                    ((Number) overview.get("initialBirds")).intValue(), overview.get("cumulativeMortality"),
                    ((Number) overview.get("mortalityPercentage")).doubleValue());
        }

        if ("MORTALITY".equals(ctx.getMetric())) {
            return String.format("Current cumulative mortality for batch `%s` is **%s birds** (%.2f%%) out of %,d initial birds placed. Remaining live birds: **%,d**.",
                    activeBatch.getBatchCode(), overview.get("cumulativeMortality"),
                    ((Number) overview.get("mortalityPercentage")).doubleValue(), ((Number) overview.get("initialBirds")).intValue(),
                    ((Number) overview.get("remainingLiveBirds")).intValue());
        }

        if ("WEIGHT".equals(ctx.getMetric()) || "Weight & Growth".equals(ctx.getCategory())) {
            BigDecimal latestWeight = growthSummary != null && growthSummary.get("latestWeightG") instanceof BigDecimal ? (BigDecimal) growthSummary.get("latestWeightG") : BigDecimal.ZERO;
            Object prevWeight = growthSummary != null ? growthSummary.get("previousWeightG") : "None";
            BigDecimal gain = growthSummary != null && growthSummary.get("weightGainG") instanceof BigDecimal ? (BigDecimal) growthSummary.get("weightGainG") : BigDecimal.ZERO;
            String gainStr = gain.compareTo(BigDecimal.ZERO) >= 0 ? "+" + gain : gain.toString();

            return String.format("The latest recorded average bird weight for batch `%s` is **%s g** (previous: %s g, gain: **%s g**). Cumulative FCR is **%s** at Day %s.",
                    activeBatch.getBatchCode(), latestWeight, prevWeight, gainStr, overview.get("cumulativeFCR"), overview.get("ageInDays"));
        }

        if ("VACCINE".equals(ctx.getMetric()) || "Vaccination Schedule & History".equals(ctx.getCategory())) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> vList = (List<Map<String, Object>>) vaxSummary.get("vaccinationRecords");
            if (vList == null || vList.isEmpty()) {
                return String.format("No vaccination records have been logged for batch `%s` yet.", activeBatch.getBatchCode());
            }
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("### Vaccination History for Batch `%s`\n\n", activeBatch.getBatchCode()));
            for (Map<String, Object> v : vList) {
                sb.append(String.format("- **%s** — Administered on **%s** (Flock Age: Day %s)%s\n",
                        v.get("vaccineName"), v.get("givenDate"), v.get("ageDays"),
                        (v.get("remarks") != null && !v.get("remarks").toString().isBlank()) ? " (" + v.get("remarks") + ")" : ""));
            }
            return sb.toString();
        }

        if ("SALES".equals(ctx.getMetric()) || "EXPENSE".equals(ctx.getMetric()) || "Sales & Financials".equals(ctx.getCategory())) {
            BigDecimal revenue = salesSummary.get("totalSalesRevenue") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            BigDecimal expenses = salesSummary.get("totalExpenses") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
            BigDecimal margin = revenue.subtract(expenses);
            return String.format("### Financials for Batch `%s` (%s)\n- **Birds Sold:** %,d (%s lifting entries)\n- **Total Sales Revenue:** Rs. %,.2f\n- **Total Expenses:** Rs. %,.2f\n- **Net Operational Margin:** Rs. %,.2f",
                    activeBatch.getBatchCode(), activeBatch.getStatus(),
                    salesSummary.get("totalBirdsSold"), salesSummary.get("salesEntriesCount"),
                    revenue.doubleValue(), expenses.doubleValue(), margin.doubleValue());
        }

        if ("Medication Safety".equals(ctx.getCategory())) {
            return """
                    ### Medication & Dosage Safety Advisory
                    The AI Assistant strictly does NOT calculate, prescribe, or invent drug dosages or water dilution concentrations without diagnostic verification.
                    
                    1. **Inspect Product Packaging:** Check the manufacturer label on the bottle/sachet for exact active ingredient concentration.
                    2. **Consult a Veterinarian:** Consult a Veterinarian or technical field officer before administering prescription therapeutics.
                    3. **Mandatory Slaughter Withdrawal Period:** Observe strict withdrawal periods before marketing.
                    """;
        }

        if ("Heat Stress Management".equals(ctx.getCategory())) {
            return """
                    ### Heat Stress Management Actions
                    1. **Airflow Velocity:** Ensure tunnel fans provide minimum airspeed of 2.5 to 3.0 m/s over birds.
                    2. **Water Line Flushing:** Flush drinking lines regularly to keep water cool (< 24°C / 75°F).
                    3. **Feeding Schedule:** Shift feeding times to early morning and late night.
                    4. **Electrolytes & Vitamin C:** Supplement drinking water with electrolytes and Vitamin C.
                    """;
        }

        if ("Health & Warning Signs".equals(ctx.getCategory())) {
            StringBuilder healthSb = new StringBuilder();
            healthSb.append(String.format("#### RECORDED FLOCK STATUS (Batch `%s`)\n", activeBatch.getBatchCode()));
            healthSb.append(String.format("- **Flock Age:** Day %s\n", overview.get("ageInDays")));
            healthSb.append(String.format("- **Live Birds:** %,d (Initial: %,d)\n",
                    ((Number) overview.get("remainingLiveBirds")).intValue(), ((Number) overview.get("initialBirds")).intValue()));
            healthSb.append(String.format("- **Cumulative Mortality:** %s (%.2f%%)\n",
                    overview.get("cumulativeMortality"), ((Number) overview.get("mortalityPercentage")).doubleValue()));
            healthSb.append(String.format("- **Latest Avg Weight:** %s g | **Cumulative FCR:** %s\n\n",
                    overview.get("latestAverageWeightG"), overview.get("cumulativeFCR")));

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> rList = (List<Map<String, Object>>) remSummary.get("remarks");
            if (rList != null && !rList.isEmpty()) {
                healthSb.append("#### RECENT FLOCK OBSERVATIONS & REMARKS\n");
                for (Map<String, Object> r : rList) {
                    healthSb.append(String.format("- **%s:** %s\n", r.get("date"), r.get("note")));
                }
                healthSb.append("\n");
            }
            healthSb.append("#### POSSIBLE CAUSES & CLINICAL EVALUATION\n");
            healthSb.append("- Review ventilation, ammonia levels, and observed respiratory symptoms. Consult your technical veterinarian if mortality rises.\n");
            return healthSb.toString();
        }

        if ("COMPARE".equals(ctx.getMetric()) || "Comparative Performance".equals(ctx.getCategory()) || "Mortality Analysis".equals(ctx.getCategory())) {
            FarmerSummaryDto farmer = authServiceClient.findFarmerByUserId(user.id()).orElse(null);
            List<BatchSummary> farmerBatches = farmer != null
                    ? telemetryClient.getBatchesByFarmer(farmer.getId())
                    : telemetryClient.getAllBatches();

            StringBuilder sb = new StringBuilder("### Comparative Performance & Batch Comparison\n\n");
            BatchSummary lowestMortBatch = null;
            double lowestMortRate = 999.0;

            for (BatchSummary b : farmerBatches) {
                Map<String, Object> ov = flockDataTools.getFlockOverview(b.getId());
                if (ov.containsKey("error")) continue;
                int initial = ((Number) ov.get("initialBirds")).intValue();
                int mort = ((Number) ov.get("cumulativeMortality")).intValue();
                double mortPct = ((Number) ov.get("mortalityPercentage")).doubleValue();

                sb.append(String.format("- **Batch `%s` (%s):** %,d initial birds, **%s mortalities** (%.2f%%), Latest avg weight: %s g\n",
                        b.getBatchCode(), b.getStatus(), initial, mort, mortPct, ov.get("latestAverageWeightG")));

                if (mortPct < lowestMortRate && initial > 0) {
                    lowestMortRate = mortPct;
                    lowestMortBatch = b;
                }
            }
            if (lowestMortBatch != null) {
                sb.append(String.format("\n**Lowest Mortality Batch:** Batch `%s` with only **%.2f%%** cumulative mortality rate.\n",
                        lowestMortBatch.getBatchCode(), lowestMortRate));
            }
            return sb.toString();
        }

        String label = activeBatch.getStatus() == BatchStatus.COMPLETED ? "Previous/Completed Batch" : "Current Batch";
        BigDecimal totalFeedKg = overview.get("totalFeedConsumedKg") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
        BigDecimal salesRev = overview.get("totalSalesRevenue") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
        BigDecimal expAmt = overview.get("totalExpenses") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
        BigDecimal marginAmt = overview.get("netMargin") instanceof BigDecimal bd ? bd : BigDecimal.ZERO;
        return String.format("""
                ### %s: `%s` (%s)
                - **Duration:** %s → %s (**%s days**)
                - **Initial Birds:** %,d
                - **Total Mortality:** %,d (**%.2f%%**)
                - **Birds Sold:** %,d | **Final/Remaining Live Birds:** %,d
                - **Total Feed Consumed:** %,.0f kg | **Feed Stock Remaining:** %,.0f kg
                - **Latest Avg Weight:** %s g | **Avg Daily Gain (ADG):** %s g/day
                - **FCR:** %s
                - **Sales Revenue:** Rs. %,.2f | **Expenses:** Rs. %,.2f | **Net Margin:** Rs. %,.2f""",
                label,
                activeBatch.getBatchCode(),
                activeBatch.getStatus(),
                overview.get("startDate"),
                overview.get("endDate"),
                overview.get("ageInDays"),
                ((Number) overview.get("initialBirds")).intValue(),
                ((Number) overview.get("cumulativeMortality")).intValue(),
                ((Number) overview.get("mortalityPercentage")).doubleValue(),
                ((Number) overview.get("totalBirdsSold")).intValue(),
                ((Number) overview.get("remainingLiveBirds")).intValue(),
                totalFeedKg.doubleValue(),
                ((Number) overview.get("currentFeedStockKg")).doubleValue(),
                overview.get("latestAverageWeightG"),
                overview.get("averageDailyGainG"),
                overview.get("cumulativeFCR"),
                salesRev.doubleValue(),
                expAmt.doubleValue(),
                marginAmt.doubleValue());
    }

    private List<String> extractDynamicCauses(String answer, List<KnowledgeMatch> matches) {
        Set<String> causes = new LinkedHashSet<>();
        for (KnowledgeMatch km : matches) {
            if (km.getTopic() != null && !km.getTopic().isBlank()) causes.add(km.getTopic());
        }
        String lower = answer.toLowerCase();
        if (lower.contains("infectious bronchitis") || lower.contains(" ib ")) causes.add("Infectious Bronchitis (IB)");
        if (lower.contains("newcastle") || lower.contains(" nd ")) causes.add("Newcastle Disease (ND)");
        if (lower.contains("coccidiosis")) causes.add("Coccidiosis (Eimeria spp.)");
        if (lower.contains("infectious bursal disease") || lower.contains("gumboro") || lower.contains(" ibd ")) causes.add("Infectious Bursal Disease (Gumboro)");
        if (lower.contains("chronic respiratory disease") || lower.contains(" crd ") || lower.contains("mycoplasma")) causes.add("Chronic Respiratory Disease (CRD)");
        if (lower.contains("heat stress")) causes.add("Acute Heat Stress");
        if (lower.contains("ammonia")) causes.add("High Ammonia & Inadequate Airflow");
        if (lower.contains("ascites") || lower.contains("water belly")) causes.add("Ascites / Pulmonary Hypertension");
        return new ArrayList<>(causes);
    }

    private List<String> extractDynamicActions(String answer, QueryContext ctx) {
        if (!ctx.isClinicalQuery() && !ctx.isManagementQuery()) return Collections.emptyList();
        List<String> actions = new ArrayList<>();
        for (String line : answer.split("\n")) {
            String trimmed = line.trim();
            if ((trimmed.startsWith("- **") || trimmed.startsWith("1.") || trimmed.startsWith("2.") || trimmed.startsWith("3.") || trimmed.startsWith("•"))
                    && trimmed.length() > 15 && trimmed.length() < 160) {
                actions.add(trimmed.replaceAll("^[0-9]+\\.\\s*|^-\\s*|^•\\s*|\\*\\*", "").trim());
                if (actions.size() >= 4) break;
            }
        }
        if (actions.isEmpty()) {
            actions.add("Verify ventilation rates and minimize shed temperature fluctuations");
            actions.add("Inspect drinker lines and observe 24-hour mortality trends");
            actions.add("Consult your licensed poultry veterinarian for precise diagnostic testing");
        }
        return actions;
    }

    private List<String> generateKeyInsights(BatchSummary activeBatch) {
        if (activeBatch == null) return Collections.emptyList();
        return List.of(String.format("Batch %s telemetry verified via Operations Microservice", activeBatch.getBatchCode()));
    }

    private List<String> generateFollowUpSuggestions(QueryContext ctx) {
        List<String> suggestions = new ArrayList<>();
        if ("FEED_DELIVERY".equals(ctx.getMetric())) {
            suggestions.add("What is our current feed stock remaining?");
            suggestions.add("How much feed was consumed in total?");
            suggestions.add("Check today's mortality");
        } else if ("FEED_STOCK".equals(ctx.getMetric())) {
            suggestions.add("When was the last feed stock loaded?");
            suggestions.add("How many days of feed are remaining?");
            suggestions.add("Check today's mortality");
        } else if (ctx.getDayNumber() != null) {
            suggestions.add(String.format("What was the mortality on day %d?", ctx.getDayNumber() + 1));
            suggestions.add(String.format("What was the average weight on day %d?", ctx.getDayNumber()));
            suggestions.add("When was the last feed stock loaded?");
        } else if ("MORTALITY".equals(ctx.getMetric())) {
            suggestions.add("What is the current live bird count?");
            suggestions.add("Analyze my bird weight & FCR");
            suggestions.add("When was the last feed stock loaded?");
        } else if (ctx.isClinicalQuery()) {
            suggestions.add("What are the recommended biosecurity steps?");
            suggestions.add("Check recent remarks and observations");
            suggestions.add("What vaccines have been administered?");
        } else {
            suggestions.add("When was the last feed stock loaded?");
            suggestions.add("What is the current live bird count?");
            suggestions.add("Check my feed stock");
        }
        return suggestions;
    }

    private int calculateAge(LocalDate startDate) {
        if (startDate == null) return 1;
        return (int) Math.max(1, ChronoUnit.DAYS.between(startDate, LocalDate.now()) + 1);
    }

    private ChatConversation getOrCreateConversation(Long conversationId, Long userId, BatchSummary activeBatch, String prompt) {
        if (conversationId != null) {
            Optional<ChatConversation> convOpt = conversationRepository.findByIdAndUserId(conversationId, userId);
            if (convOpt.isPresent()) return convOpt.get();
        }
        String title = prompt.length() > 40 ? prompt.substring(0, 37) + "..." : prompt;
        return conversationRepository.save(ChatConversation.builder()
                .userId(userId)
                .batchId(activeBatch != null ? activeBatch.getId() : null)
                .title(title)
                .build());
    }

    private void saveMessage(
            ChatConversation conversation, String sender, String text, String category, String confidence,
            boolean requiresVet, List<String> keyInsights, List<String> warningSigns, List<String> sources
    ) {
        try {
            messageRepository.save(ChatMessageEntity.builder()
                    .conversation(conversation)
                    .sender(sender)
                    .text(text)
                    .category(category)
                    .confidence(confidence)
                    .requiresVeterinarian(requiresVet)
                    .keyInsightsJson(keyInsights != null ? objectMapper.writeValueAsString(keyInsights) : null)
                    .warningSignsJson(warningSigns != null ? objectMapper.writeValueAsString(warningSigns) : null)
                    .sourcesJson(sources != null ? objectMapper.writeValueAsString(sources) : null)
                    .build());
        } catch (Exception e) {
            log.error("Failed to persist chat message: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getUserConversations(Long loggedInUserId) {
        List<ChatConversation> conversations = conversationRepository.findByUserIdOrderByUpdatedAtDesc(loggedInUserId);
        Map<Long, BatchSummary> batchMap = conversations.stream().anyMatch(c -> c.getBatchId() != null)
                ? telemetryClient.getAllBatchesMap()
                : Collections.emptyMap();

        return conversations.stream().map(c -> {
            List<ChatMessageDto> dtos = messageRepository.findByConversationIdOrderByCreatedAtAsc(c.getId())
                    .stream().map(this::toDto).toList();
            BatchSummary b = c.getBatchId() != null ? batchMap.get(c.getBatchId()) : null;
            return ConversationResponse.builder()
                    .id(c.getId())
                    .userId(c.getUserId())
                    .batchId(c.getBatchId())
                    .batchCode(b != null ? b.getBatchCode() : null)
                    .title(c.getTitle())
                    .createdAt(c.getCreatedAt())
                    .updatedAt(c.getUpdatedAt())
                    .messages(dtos)
                    .build();
        }).toList();
    }

    @Transactional(readOnly = true)
    public ConversationResponse getConversationHistory(Long conversationId, Long loggedInUserId) {
        ChatConversation conversation = conversationRepository.findByIdAndUserId(conversationId, loggedInUserId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        List<ChatMessageDto> dtos = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.getId())
                .stream().map(this::toDto).toList();
        String batchCode = null;
        if (conversation.getBatchId() != null) {
            batchCode = telemetryClient.getBatchTelemetry(conversation.getBatchId())
                    .map(t -> t.getBatch().getBatchCode())
                    .orElse(null);
        }
        return ConversationResponse.builder()
                .id(conversation.getId())
                .userId(conversation.getUserId())
                .batchId(conversation.getBatchId())
                .batchCode(batchCode)
                .title(conversation.getTitle())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .messages(dtos)
                .build();
    }

    @Transactional
    public void deleteConversation(Long conversationId, Long loggedInUserId) {
        ChatConversation conversation = conversationRepository.findByIdAndUserId(conversationId, loggedInUserId)
                .orElseThrow(() -> new EntityNotFoundException("Conversation not found: " + conversationId));
        conversationRepository.delete(conversation);
    }

    private ChatMessageDto toDto(ChatMessageEntity entity) {
        return ChatMessageDto.builder()
                .id(entity.getId())
                .conversationId(entity.getConversation().getId())
                .sender(entity.getSender())
                .text(entity.getText())
                .category(entity.getCategory())
                .confidence(entity.getConfidence())
                .requiresVeterinarian(entity.isRequiresVeterinarian())
                .keyInsights(parseJsonList(entity.getKeyInsightsJson()))
                .warningSigns(parseJsonList(entity.getWarningSignsJson()))
                .sources(parseJsonList(entity.getSourcesJson()))
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private List<String> parseJsonList(String json) {
        if (json == null || json.isBlank()) return Collections.emptyList();
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private record UserContext(Long id, String name, Role role) {}

    private static class QueryContext {
        private final Integer dayNumber;
        private final String metric;
        private final boolean clinicalQuery;
        private final boolean managementQuery;
        private final String category;

        QueryContext(Integer dayNumber, String metric, boolean clinicalQuery, boolean managementQuery, String category) {
            this.dayNumber = dayNumber;
            this.metric = metric;
            this.clinicalQuery = clinicalQuery;
            this.managementQuery = managementQuery;
            this.category = category;
        }

        public Integer getDayNumber() { return dayNumber; }
        public String getMetric() { return metric; }
        public boolean isClinicalQuery() { return clinicalQuery; }
        public boolean isManagementQuery() { return managementQuery; }
        public String getCategory() { return category; }
    }

    private static class DatabaseEvidence {
        private final boolean requestedRecordMissing;
        private final String evidenceText;
        private final String dynamicDatabaseAnswer;
        private final Map<String, Object> dataPoints;

        DatabaseEvidence(boolean requestedRecordMissing, String evidenceText, String dynamicDatabaseAnswer, Map<String, Object> dataPoints) {
            this.requestedRecordMissing = requestedRecordMissing;
            this.evidenceText = evidenceText;
            this.dynamicDatabaseAnswer = dynamicDatabaseAnswer;
            this.dataPoints = dataPoints;
        }

        public boolean isRequestedRecordMissing() { return requestedRecordMissing; }
        public String getEvidenceText() { return evidenceText; }
        public String getDynamicDatabaseAnswer() { return dynamicDatabaseAnswer; }
        public Map<String, Object> getDataPoints() { return dataPoints; }
    }
}
