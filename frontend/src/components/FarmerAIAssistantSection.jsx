import { useState, useRef, useEffect } from "react";
import { useMutation } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { sendChatMessage } from "@/lib/api/ai";
import { useVoiceAssistant } from "@/hooks/useVoiceAssistant";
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
  Sparkles,
  Stethoscope,
  Scale,
  Wheat,
  Copy,
  Check,
  RotateCcw,
  ThermometerSun,
  Mic,
  MicOff,
  Volume2,
  Square,
  History,
} from "lucide-react";

let messageCounter = 0;
function createMessageId(prefix) {
  messageCounter += 1;
  return `${prefix}-${messageCounter}`;
}

const DASHBOARD_WELCOME_MESSAGE = {
  id: "welcome-msg",
  sender: "ai",
  text: "👋 **Hello! I'm your Poultry AI Assistant.**\n\nI answer exact questions directly from your **MySQL database records** (Day-by-day mortality, bird weight, feed stock, FCR, and vaccines). Try asking *'Tell the mortality on day 8 of our current batch'* or click a prompt below!",
  timestamp: "Today",
  category: "Grounded Database Assistant",
  suggestions: [
    "Tell the mortality on day 8 of our current batch",
    "What was the mortality on day 9?",
    "What is the current live bird count?",
    "Check today's mortality",
    "Analyze my bird weight & FCR",
    "Check my feed stock",
  ],
};

const QUICK_PROMPTS = [
  { label: "Previous Batch", prompt: "Show my previous batch details and performance", icon: History, color: "hover:border-indigo-500 hover:text-indigo-900" },
  { label: "Compare Last Two", prompt: "Compare my last two batches", icon: Scale, color: "hover:border-blue-500 hover:text-blue-900" },
  { label: "Batch Summary", prompt: "Give me a summary of our current batch", icon: Sparkles, color: "hover:border-indigo-500 hover:text-indigo-900" },
  { label: "Live Bird Count", prompt: "What is the current live bird count?", icon: Activity, color: "hover:border-emerald-500 hover:text-emerald-900" },
  { label: "Feed Stock Balance", prompt: "Check my feed stock and days remaining", icon: Wheat, color: "hover:border-amber-500 hover:text-amber-900" },
  { label: "Weight & FCR", prompt: "Analyze my bird weight and FCR trajectory and suggest practical ways to improve FCR", icon: Scale, color: "hover:border-blue-500 hover:text-blue-900" },
  { label: "Heat Stress Tips", prompt: "How can I prevent heat stress in my broiler shed today?", icon: ThermometerSun, color: "hover:border-orange-500 hover:text-orange-900" },
  { label: "Last Feed Load", prompt: "When was the last feed stock loaded?", icon: Wheat, color: "hover:border-amber-500 hover:text-amber-900" },
  { label: "Vaccine History", prompt: "What vaccines have been administered?", icon: Stethoscope, color: "hover:border-teal-500 hover:text-teal-900" },
];

export function FarmerAIAssistantSection() {
  const [inputPrompt, setInputPrompt] = useState("");
  const [conversationId, setConversationId] = useState(undefined);
  const [messages, setMessages] = useState([DASHBOARD_WELCOME_MESSAGE]);
  const [copiedId, setCopiedId] = useState(null);
  const lastPromptRef = useRef("");
  const messagesEndRef = useRef(null);
  const inputRef = useRef(null);

  const voice = useVoiceAssistant({
    onTranscript: (text) => setInputPrompt(text),
  });

  const handleCopy = async (id, text) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedId(id);
      setTimeout(() => setCopiedId((curr) => (curr === id ? null : curr)), 1800);
    } catch {
      // Clipboard API unavailable
    }
  };

  const hasMountedRef = useRef(false);

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
  };

  useEffect(() => {
    // Skip auto-scrolling on initial dashboard mount so the page stays at the top
    if (!hasMountedRef.current) {
      hasMountedRef.current = true;
      return;
    }
    scrollToBottom();
  }, [messages]);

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
        text: data.answer || "Flock query completed.",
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
    },
    onError: (error) => {
      const errorText = isAxiosError(error)
        ? error.response?.data?.message || "Sorry, I encountered an issue retrieving your farm data."
        : "Failed to connect to AI Assistant.";
      const aiReply = {
        id: createMessageId("ai-err"),
        sender: "ai",
        text: "⚠️ **Notice:** " + errorText + "\n\nPlease try again or check your active batch.",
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
    setMessages([DASHBOARD_WELCOME_MESSAGE]);
    setConversationId(undefined);
  };

  return (
    <Card className="overflow-hidden rounded-2xl border-slate-200 bg-white shadow-xs">
      {/* Header */}
      <div className="flex flex-col gap-3 border-b border-slate-100 bg-gradient-to-r from-emerald-900 via-teal-950 to-slate-900 p-5 text-white sm:flex-row sm:items-center sm:justify-between">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-500/20 text-emerald-300 ring-1 ring-emerald-400/30">
            <Sparkles size={20} />
          </div>
          <div>
            <div className="flex items-center gap-2">
              <h3 className="text-base font-bold text-white">AI Assistant (Database Grounded)</h3>
              <span className="rounded-full bg-emerald-500/20 px-2 py-0.5 text-[10px] font-semibold text-emerald-300 ring-1 ring-emerald-400/30">
                Live MySQL Data
              </span>
            </div>
            <p className="text-xs text-emerald-100/70">
              Ask questions about daily mortality, feed consumption, bird weight, FCR, and flock history.
            </p>
          </div>
        </div>

        <Button
          variant="outline"
          size="sm"
          onClick={handleClearChat}
          className="h-8 self-start rounded-xl border-emerald-700/60 bg-emerald-950/40 text-xs font-medium text-emerald-200 hover:bg-emerald-900/60 hover:text-white transition-colors sm:self-auto"
        >
          <Trash2 size={13} className="mr-1.5" />
          Reset Chat
        </Button>
      </div>

      {/* Quick Prompt Chips */}
      <div className="border-b border-slate-100 bg-slate-50/70 px-5 py-3">
        <div className="flex items-center gap-2 overflow-x-auto pb-1 scrollbar-thin">
          <span className="text-[11px] font-bold uppercase tracking-wider text-slate-400 shrink-0 mr-1">
            Quick Prompts:
          </span>
          {QUICK_PROMPTS.map((qp, idx) => {
            const Icon = qp.icon;
            return (
              <button
                key={idx}
                onClick={() => handleSendMessage(qp.prompt)}
                disabled={aiMutation.isPending}
                className={`flex shrink-0 items-center gap-1.5 rounded-full border border-slate-200 bg-white px-3 py-1 text-xs font-medium text-slate-700 shadow-2xs hover:bg-slate-50 transition-all ${qp.color}`}
              >
                <Icon size={12} className="text-emerald-600" />
                <span>{qp.label}</span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Chat Messages Log */}
      <div className="max-h-[380px] min-h-[220px] overflow-y-auto bg-slate-50/40 p-4 md:p-6 space-y-4">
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
              className={`max-w-[92%] sm:max-w-2xl rounded-2xl p-3 sm:p-4 text-xs md:text-sm shadow-xs ${
                msg.sender === "user"
                  ? "bg-emerald-600 text-white"
                  : "border border-slate-200 bg-white text-slate-900"
              }`}
            >
              {/* Category */}
              {msg.sender === "ai" && msg.category && (
                <div className="flex flex-wrap items-center gap-2 mb-2">
                  <span className="inline-flex items-center gap-1 rounded-full bg-emerald-50 border border-emerald-200 px-2 py-0.5 text-[10px] font-bold uppercase tracking-wider text-emerald-800">
                    <Activity size={10} className="text-emerald-600" />
                    {msg.category}
                  </span>
                </div>
              )}

              {/* Message Content */}
              {msg.sender === "ai" ? (
                <AiMarkdownRenderer content={msg.text} />
              ) : (
                <div className="whitespace-pre-wrap leading-relaxed font-medium">
                  {msg.text}
                </div>
              )}

              {/* Suggestions */}
              {msg.suggestions && msg.suggestions.length > 0 && (
                <div className="mt-3 border-t border-slate-100 pt-2">
                  <p className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Related Inquiries:</p>
                  <div className="mt-1.5 flex flex-wrap gap-1.5">
                    {msg.suggestions.map((sug, i) => (
                      <button
                        key={i}
                        onClick={() => handleSendMessage(sug)}
                        disabled={aiMutation.isPending}
                        className="rounded-lg bg-emerald-50 border border-emerald-200/60 px-2.5 py-1 text-[11px] font-semibold text-emerald-800 hover:bg-emerald-100 transition-colors text-left"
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
              <span className="text-xs font-semibold text-slate-600">Querying MySQL database & generating grounded response...</span>
            </div>
          </div>
        )}

        <div ref={messagesEndRef} />
      </div>

      {/* Input Bar */}
      <div className="border-t border-slate-100 bg-white p-3 md:p-4 space-y-2">
        {(voice.isListening || voice.voiceError) && (
          <div className={`flex items-center justify-between rounded-xl px-3 py-1.5 text-xs font-medium ${
            voice.isListening
              ? "bg-rose-50 border border-rose-200 text-rose-800"
              : "bg-amber-50 border border-amber-200 text-amber-800"
          }`}>
            <span>
              {voice.isListening
                ? `Listening (${voice.language === "ta-IN" ? "Tamil" : "English"})... speak your question.`
                : voice.voiceError}
            </span>
            {voice.voiceError && (
              <button onClick={voice.clearVoiceError} className="ml-2 text-amber-700 hover:underline">
                Dismiss
              </button>
            )}
          </div>
        )}
        <div className="flex items-center gap-2">
          <Button
            type="button"
            variant="outline"
            onClick={voice.isListening ? voice.stopListening : voice.startListening}
            disabled={aiMutation.isPending}
            title={voice.isListening ? "Stop recording" : `Voice typing (${voice.language === "ta-IN" ? "Tamil" : "English"})`}
            aria-label={voice.isListening ? "Stop recording" : "Start voice typing"}
            className={`h-10 md:h-11 w-10 md:w-11 shrink-0 rounded-xl p-0 transition-colors ${
              voice.isListening
                ? "border-rose-400 bg-rose-600 text-white hover:bg-rose-700 animate-pulse"
                : "border-slate-200 bg-white text-slate-700 hover:border-emerald-400 hover:bg-emerald-50 hover:text-emerald-700"
            }`}
          >
            {voice.isListening ? <MicOff size={17} /> : <Mic size={17} />}
          </Button>
          <Input
            ref={inputRef}
            value={inputPrompt}
            onChange={(e) => setInputPrompt(e.target.value)}
            onKeyDown={(e) => e.key === "Enter" && !e.shiftKey && handleSendMessage()}
            placeholder="Ask about previous batch, day 8 mortality, weight, feed, FCR, or speak..."
            disabled={aiMutation.isPending}
            className="flex-1 rounded-xl bg-slate-50 text-xs md:text-sm shadow-2xs border-slate-200 focus:border-emerald-500 focus:ring-emerald-500 h-10 md:h-11"
          />
          <Button
            onClick={() => handleSendMessage()}
            disabled={!inputPrompt.trim() || aiMutation.isPending}
            className="h-10 md:h-11 rounded-xl bg-emerald-600 px-3.5 sm:px-6 font-semibold text-white shadow-sm hover:bg-emerald-700 transition-colors shrink-0"
            aria-label="Ask AI"
          >
            <Send size={15} className="sm:mr-1.5" />
            <span className="hidden sm:inline">Ask AI</span>
          </Button>
        </div>
      </div>
    </Card>
  );
}
