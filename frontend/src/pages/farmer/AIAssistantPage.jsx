import { useState, useRef, useEffect } from "react";
import { useMutation } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { sendChatMessage } from "@/lib/api/ai";
import { useVoiceAssistant } from "@/hooks/useVoiceAssistant";
import { AppLayout } from "@/components/AppLayout";
import { Card } from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { AiMarkdownRenderer } from "@/components/AiMarkdownRenderer";
import {
  Bot,
  Send,
  User,
  Activity,
  Trash2,
  Scale,
  Wheat,
  AlertTriangle,
  Stethoscope,
  BookOpen,
  ShieldAlert,
  Calendar,
  Sparkles,
  Copy,
  Check,
  RotateCcw,
  ThermometerSun,
  TrendingUp,
  Mic,
  MicOff,
  Volume2,
  VolumeX,
  Square,
  History,
} from "lucide-react";

let messageCounter = 0;
function createMessageId(prefix) {
  messageCounter += 1;
  return `${prefix}-${messageCounter}`;
}

const INITIAL_WELCOME_MESSAGE = {
  id: "welcome-msg",
  sender: "ai",
  text: "👋 **Hello! I am PoultryAI — your Farm Operations & Veterinary Assistant.**\n\nI am directly connected to your **MySQL database records** (Day-by-Day mortality, feed consumed, bird weights, FCR, feed stock, and vaccines).\n\nAsk me exact questions about your current batch (e.g., *'Tell the mortality on day 8 of our current batch'*, *'What is our current live bird count?'*), or click any quick prompt below!",
  timestamp: "Today",
  category: "Grounded Database Assistant",
  suggestions: [
    "Tell the mortality on day 8 of our current batch",
    "What was the mortality on day 9?",
    "What is the current live bird count?",
    "Check today's mortality",
    "What was the average weight on day 14?",
    "Check my feed stock",
    "What vaccines have been given?",
    "Give me a summary of our current batch",
  ],
};

export default function FarmerAIAssistantPage() {
  const [inputPrompt, setInputPrompt] = useState("");
  const [conversationId, setConversationId] = useState(undefined);
  const [messages, setMessages] = useState([INITIAL_WELCOME_MESSAGE]);
  const [copiedId, setCopiedId] = useState(null);
  const lastPromptRef = useRef("");
  const messagesEndRef = useRef(null);
  const inputRef = useRef(null);

  const voice = useVoiceAssistant({
    onTranscript: (text) => setInputPrompt(text),
  });

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
  };

  useEffect(() => {
    scrollToBottom();
  }, [messages]);

  const handleCopy = async (id, text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedId(id);
      setTimeout(() => setCopiedId((curr) => (curr === id ? null : curr)), 1800);
    } catch {
      // Clipboard API unavailable
    }
  };

  const aiMutation = useMutation({
    mutationFn: (promptText) =>
      sendChatMessage({
        prompt: promptText,
        conversationId,
      }),
    onSuccess: (data) => {
      if (data.conversationId && !conversationId) {
        setConversationId(data.conversationId);
      }

      const aiReply = {
        id: createMessageId("ai"),
        sender: "ai",
        text: data.answer || "Query processed.",
        category: data.category || "Database Query",
        keyInsights: data.keyInsights || [],
        possibleCauses: data.possibleCauses || [],
        recommendedActions: data.recommendedActions || [],
        warningSigns: data.warningSigns || [],
        requiresVeterinarian: data.requiresVeterinarian || false,
        sources: data.sources || [],
        confidence: data.confidence || "High",
        suggestions: data.suggestions || [],
        timestamp: "Just now",
      };
      setMessages((prev) => [...prev, aiReply]);
      if (voice.autoSpeak) {
        voice.speak(aiReply.id, aiReply.text);
      }
    },
    onError: (error) => {
      const errorText = isAxiosError(error)
        ? error.response?.data?.message || "Sorry, I encountered an issue retrieving your farm data."
        : "Failed to connect to AI Assistant.";
      const aiReply = {
        id: createMessageId("ai-err"),
        sender: "ai",
        text: "⚠️ **Notice:** " + errorText + "\n\nPlease verify that your active batch is loaded.",
        category: "Error Notice",
        isError: true,
        retryPrompt: lastPromptRef.current,
        timestamp: "Just now",
      };
      setMessages((prev) => [...prev, aiReply]);
    },
  });

  const handleSendMessage = (promptToSend) => {
    const text = (promptToSend || inputPrompt).trim();
    if (!text || aiMutation.isPending) return;

    lastPromptRef.current = text;
    const userMsg = {
      id: createMessageId("user"),
      sender: "user",
      text,
      timestamp: "Just now",
    };

    setMessages((prev) => [...prev, userMsg]);
    if (!promptToSend) setInputPrompt("");
    aiMutation.mutate(text);

    setTimeout(() => inputRef.current?.focus(), 50);
  };

  const handleClearChat = () => {
    setMessages([INITIAL_WELCOME_MESSAGE]);
    setConversationId(undefined);
  };

  const quickPrompts = [
    { label: "Previous Batch", prompt: "Show my previous batch details and performance", icon: History, color: "hover:border-indigo-500 hover:text-indigo-900" },
    { label: "Compare Last Two", prompt: "Compare my last two batches", icon: Scale, color: "hover:border-blue-500 hover:text-blue-900" },
    { label: "Highest Mortality", prompt: "Which batch had the highest mortality?", icon: AlertTriangle, color: "hover:border-rose-500 hover:text-rose-900" },
    { label: "Batch Summary", prompt: "Give me a summary of our current batch", icon: Sparkles, color: "hover:border-indigo-500 hover:text-indigo-900" },
    { label: "Live Bird Count", prompt: "What is the current live bird count?", icon: Activity, color: "hover:border-emerald-500 hover:text-emerald-900" },
    { label: "Feed Stock Balance", prompt: "Check my feed stock and days remaining", icon: Wheat, color: "hover:border-amber-500 hover:text-amber-900" },
    { label: "Weight & FCR", prompt: "Analyze my bird weight and FCR trajectory and suggest practical ways to improve FCR", icon: Scale, color: "hover:border-blue-500 hover:text-blue-900" },
    { label: "Heat Stress Tips", prompt: "How can I prevent heat stress in my broiler shed today?", icon: ThermometerSun, color: "hover:border-orange-500 hover:text-orange-900" },
    { label: "Last Feed Load", prompt: "When was the last feed stock loaded?", icon: Wheat, color: "hover:border-amber-500 hover:text-amber-900" },
    { label: "Vaccine History", prompt: "What vaccines have been administered?", icon: Stethoscope, color: "hover:border-teal-500 hover:text-teal-900" },
    { label: "Profit & Cost", prompt: "Summarize my current batch sales revenue, expenses, and margin", icon: TrendingUp, color: "hover:border-emerald-500 hover:text-emerald-900" },
    { label: "Day 8 Mortality", prompt: "Tell the mortality on day 8 of our current batch", icon: Calendar, color: "hover:border-emerald-500 hover:text-emerald-900" },
  ];

  return (
    <AppLayout
      title="AI Farm Assistant"
      breadcrumb={[{ label: "Home", href: "/dashboard" }, { label: "AI Assistant" }]}
    >
      <div className="flex h-[calc(100dvh-64px)] sm:h-[calc(100dvh-76px)] min-h-0 flex-col p-2.5 sm:p-4 md:p-6 max-w-6xl mx-auto w-full">
        {/* Assistant Header Card */}
        <div className="flex items-center justify-between rounded-2xl bg-gradient-to-r from-emerald-900 via-teal-950 to-slate-950 p-4 text-white shadow-lg border border-emerald-800/30">
          <div className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-500/20 text-emerald-400 ring-1 ring-emerald-400/40 shadow-inner">
              <Bot size={24} />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-base md:text-lg font-bold tracking-tight">Poultry AI Assistant</h2>
                <span className="inline-flex items-center rounded-full bg-emerald-500/20 px-2.5 py-0.5 text-[10px] font-semibold text-emerald-300 ring-1 ring-emerald-500/30">
                  MySQL Database Grounded
                </span>
              </div>
              <p className="text-xs text-emerald-100/70 hidden sm:block">
                Directly answers day-by-day flock metrics, mortality, weights, FCR, feed stock, and health records.
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5 sm:gap-2">
            <Button
              variant="outline"
              size="sm"
              onClick={voice.toggleLanguage}
              title="Toggle voice language (English / Tamil)"
              className="h-8 rounded-xl border-emerald-700/50 bg-emerald-950/40 px-2.5 text-[11px] font-semibold text-emerald-200 hover:bg-emerald-900/60 hover:text-white"
            >
              {voice.language === "ta-IN" ? "தமிழ்" : "EN"}
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={voice.toggleAutoSpeak}
              title={voice.autoSpeak ? "Auto-speak ON (click to turn off)" : "Auto-speak OFF (click to turn on)"}
              className={`h-8 rounded-xl border-emerald-700/50 px-2.5 text-xs font-medium transition-colors ${
                voice.autoSpeak
                  ? "bg-emerald-500/30 text-white"
                  : "bg-emerald-950/40 text-emerald-200 hover:bg-emerald-900/60 hover:text-white"
              }`}
            >
              {voice.autoSpeak ? <Volume2 size={14} /> : <VolumeX size={14} />}
            </Button>
            <Button
              variant="outline"
              size="sm"
              onClick={handleClearChat}
              className="h-8 rounded-xl border-emerald-700/50 bg-emerald-950/40 text-xs font-medium text-emerald-200 hover:bg-emerald-900/60 hover:text-white transition-colors"
            >
              <Trash2 size={13} className="sm:mr-1.5" />
              <span className="hidden sm:inline">New Chat</span>
            </Button>
          </div>
        </div>

        {/* Suggested Quick Prompt Chips */}
        <div className="mt-3 flex gap-2 overflow-x-auto pb-2 scrollbar-thin">
          {quickPrompts.map((qp, idx) => {
            const Icon = qp.icon;
            return (
              <button
                key={idx}
                onClick={() => handleSendMessage(qp.prompt)}
                disabled={aiMutation.isPending}
                className={`flex shrink-0 items-center gap-1.5 rounded-full border border-slate-200 bg-white px-3.5 py-1.5 text-xs font-medium text-slate-700 shadow-2xs hover:bg-slate-50 transition-all ${qp.color}`}
              >
                <Icon size={13} className="text-emerald-600" />
                <span>{qp.label}</span>
              </button>
            );
          })}
        </div>

        {/* Chat Stream Window */}
        <Card className="mt-3 flex-1 overflow-y-auto rounded-2xl border-slate-200 bg-slate-50/60 p-3 md:p-6 shadow-inner">
          <div className="space-y-4">
            {messages.map((msg) => (
              <div
                key={msg.id}
                className={`flex gap-3 ${msg.sender === "user" ? "justify-end" : "justify-start"}`}
              >
                {msg.sender === "ai" && (
                  <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-emerald-700 text-white shadow-xs">
                    <Bot size={16} />
                  </div>
                )}

                <div
                  className={`max-w-[92%] sm:max-w-2xl rounded-2xl p-3 sm:p-4 text-sm shadow-xs ${
                    msg.sender === "user"
                      ? "bg-emerald-600 text-white"
                      : "border border-slate-200 bg-white text-slate-900"
                  }`}
                >
                  {/* Category Pill & Veterinarian Emergency Alert */}
                  {msg.sender === "ai" && (
                    <div className="flex flex-wrap items-center gap-2 mb-2.5">
                      {msg.category && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 border border-emerald-200 px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wider text-emerald-800">
                          <Activity size={11} className="text-emerald-600" />
                          {msg.category}
                        </span>
                      )}
                      {msg.requiresVeterinarian && (
                        <span className="inline-flex items-center gap-1 rounded-full bg-rose-100 border border-rose-300 px-2.5 py-0.5 text-[10px] font-extrabold uppercase tracking-wider text-rose-800 animate-pulse">
                          <ShieldAlert size={12} className="text-rose-600" />
                          Licensed Vet Consultation Required
                        </span>
                      )}
                    </div>
                  )}

                  {/* Main Text / Markdown */}
                  {msg.sender === "ai" ? (
                    <AiMarkdownRenderer content={msg.text} />
                  ) : (
                    <div className="whitespace-pre-wrap leading-relaxed font-medium">
                      {msg.text}
                    </div>
                  )}

                  {/* Differential Diagnoses Tags */}
                  {msg.possibleCauses && msg.possibleCauses.length > 0 && (
                    <div className="mt-3 rounded-xl bg-amber-50/80 p-3 border border-amber-200 text-xs">
                      <div className="flex items-center gap-1.5 font-bold text-amber-900 mb-1.5">
                        <AlertTriangle size={14} className="text-amber-600" /> Potential Clinical Observations:
                      </div>
                      <div className="flex flex-wrap gap-1.5">
                        {msg.possibleCauses.map((cause, i) => (
                          <span key={i} className="rounded-md bg-white px-2 py-0.5 font-semibold text-amber-800 border border-amber-200 shadow-2xs">
                            {cause}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {/* Source Citations & References */}
                  {msg.sources && msg.sources.length > 0 && (
                    <div className="mt-3 rounded-xl bg-slate-50 p-2.5 border border-slate-200 text-xs text-slate-600">
                      <div className="flex items-center gap-1 font-bold text-slate-800 mb-1">
                        <BookOpen size={13} className="text-emerald-600" /> References:
                      </div>
                      <ul className="list-disc pl-4 space-y-0.5 text-[11px]">
                        {msg.sources.map((src, i) => (
                          <li key={i}>{src}</li>
                        ))}
                      </ul>
                    </div>
                  )}

                  {/* Dynamic Follow-up Suggestions */}
                  {msg.suggestions && msg.suggestions.length > 0 && (
                    <div className="mt-3.5 border-t border-slate-100 pt-3">
                      <p className="text-[11px] font-bold uppercase tracking-wider text-slate-500">Related Inquiries:</p>
                      <div className="mt-2 flex flex-wrap gap-1.5">
                        {msg.suggestions.map((sug, i) => (
                          <button
                            key={i}
                            onClick={() => handleSendMessage(sug)}
                            disabled={aiMutation.isPending}
                            className="rounded-lg bg-emerald-50 border border-emerald-200/50 px-3 py-1.5 text-xs font-semibold text-emerald-800 hover:bg-emerald-100 hover:border-emerald-300 transition-colors text-left"
                          >
                            ↳ {sug}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}

                  <div
                    className={`mt-2 flex items-center justify-between gap-2 text-[10px] ${
                      msg.sender === "user" ? "text-emerald-100" : "text-slate-400"
                    }`}
                  >
                    <span>{msg.timestamp}</span>
                    {msg.sender === "ai" && (
                      <div className="flex items-center gap-2">
                        {msg.isError && msg.retryPrompt && (
                          <button
                            onClick={() => handleSendMessage(msg.retryPrompt)}
                            disabled={aiMutation.isPending}
                            className="inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 font-semibold text-rose-700 hover:bg-rose-50 transition-colors"
                          >
                            <RotateCcw size={11} />
                            Retry
                          </button>
                        )}
                        {voice.isTtsSupported && (
                          <button
                            onClick={() => voice.speak(msg.id, msg.text)}
                            className={`inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 font-medium transition-colors ${
                              voice.speakingId === msg.id
                                ? "bg-emerald-100 text-emerald-800"
                                : "text-slate-500 hover:bg-slate-100 hover:text-slate-800"
                            }`}
                            title={voice.speakingId === msg.id ? "Stop speaking" : "Listen to response"}
                          >
                            {voice.speakingId === msg.id ? <Square size={10} className="fill-current" /> : <Volume2 size={11} />}
                            {voice.speakingId === msg.id ? "Stop" : "Listen"}
                          </button>
                        )}
                        <button
                          onClick={() => handleCopy(msg.id, msg.text)}
                          className="inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 font-medium text-slate-500 hover:bg-slate-100 hover:text-slate-800 transition-colors"
                          title="Copy response"
                        >
                          {copiedId === msg.id ? <Check size={11} className="text-emerald-600" /> : <Copy size={11} />}
                          {copiedId === msg.id ? "Copied" : "Copy"}
                        </button>
                      </div>
                    )}
                  </div>
                </div>

                {msg.sender === "user" && (
                  <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-slate-800 text-white shadow-xs">
                    <User size={16} />
                  </div>
                )}
              </div>
            ))}

            {/* AI Typing Indicator */}
            {aiMutation.isPending && (
              <div className="flex items-center gap-3">
                <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-700 text-white shadow-xs">
                  <Bot size={16} />
                </div>
                <div className="flex items-center gap-2 rounded-2xl border border-slate-200 bg-white px-4 py-3 shadow-xs">
                  <div className="flex gap-1">
                    <div className="h-2 w-2 animate-bounce rounded-full bg-emerald-600"></div>
                    <div className="h-2 w-2 animate-bounce rounded-full bg-emerald-600 delay-150"></div>
                    <div className="h-2 w-2 animate-bounce rounded-full bg-emerald-600 delay-300"></div>
                  </div>
                  <span className="text-xs font-semibold text-slate-600">Querying MySQL flock records & generating grounded response...</span>
                </div>
              </div>
            )}

            <div ref={messagesEndRef} />
          </div>
        </Card>

        {/* Voice Status / Error Banner */}
        {(voice.isListening || voice.voiceError) && (
          <div className={`mt-2 flex items-center justify-between rounded-xl px-3 py-1.5 text-xs font-medium ${
            voice.isListening
              ? "bg-rose-50 border border-rose-200 text-rose-800"
              : "bg-amber-50 border border-amber-200 text-amber-800"
          }`}>
            <span>
              {voice.isListening
                ? `Listening (${voice.language === "ta-IN" ? "Tamil" : "English"})... speak your question and tap Stop when done.`
                : voice.voiceError}
            </span>
            {voice.voiceError && (
              <button onClick={voice.clearVoiceError} className="ml-2 text-amber-700 hover:underline">
                Dismiss
              </button>
            )}
          </div>
        )}

        {/* Input Bar */}
        <div className="mt-2.5 flex items-center gap-2">
          <Button
            type="button"
            variant="outline"
            onClick={voice.isListening ? voice.stopListening : voice.startListening}
            disabled={aiMutation.isPending}
            title={voice.isListening ? "Stop recording" : `Voice typing (${voice.language === "ta-IN" ? "Tamil" : "English"})`}
            aria-label={voice.isListening ? "Stop recording" : "Start voice typing"}
            className={`h-11 w-11 shrink-0 rounded-xl p-0 transition-colors ${
              voice.isListening
                ? "border-rose-400 bg-rose-600 text-white hover:bg-rose-700 animate-pulse"
                : "border-slate-200 bg-white text-slate-700 hover:border-emerald-400 hover:bg-emerald-50 hover:text-emerald-700"
            }`}
          >
            {voice.isListening ? <MicOff size={18} /> : <Mic size={18} />}
          </Button>
          <Input
            ref={inputRef}
            value={inputPrompt}
            onChange={(e) => setInputPrompt(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && !e.shiftKey && handleSendMessage()}
            placeholder="Ask about previous batch, day 8 mortality, weight, feed stock, FCR, or speak..."
            disabled={aiMutation.isPending}
            className="flex-1 rounded-xl bg-white text-sm shadow-xs border-slate-200 focus:border-emerald-500 focus:ring-emerald-500 h-11"
          />
          <Button
            onClick={() => handleSendMessage()}
            disabled={!inputPrompt.trim() || aiMutation.isPending}
            className="h-11 rounded-xl bg-emerald-600 px-3.5 sm:px-6 font-semibold text-white shadow-md hover:bg-emerald-700 transition-colors shrink-0"
            aria-label="Send message"
          >
            <Send size={16} className="sm:mr-1.5" />
            <span className="hidden sm:inline">Send</span>
          </Button>
        </div>
      </div>
    </AppLayout>
  );
}
