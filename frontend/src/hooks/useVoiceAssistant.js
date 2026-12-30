import { useState, useRef, useEffect, useCallback } from "react";

const AUTO_SPEAK_KEY = "poultryhub_auto_speak";
const VOICE_LANG_KEY = "poultryhub_voice_lang";

function getSpeechRecognitionCtor() {
  if (typeof window === "undefined") return null;
  return window.SpeechRecognition || window.webkitSpeechRecognition || null;
}

function stripMarkdownForSpeech(text = "") {
  return String(text)
    .replace(/```[\s\S]*?```/g, " ")
    .replace(/`([^`]+)`/g, "$1")
    .replace(/\*\*([^*]+)\*\*/g, "$1")
    .replace(/\*([^*]+)\*/g, "$1")
    .replace(/^#{1,6}\s+/gm, "")
    .replace(/^[•\-↳]\s*/gm, "")
    .replace(/\|/g, ", ")
    .replace(/[\u{1F300}-\u{1FAFF}]/gu, "")
    .replace(/\s+/g, " ")
    .trim();
}

export function useVoiceAssistant({ onTranscript } = {}) {
  const isSttSupported = Boolean(getSpeechRecognitionCtor());
  const isTtsSupported = typeof window !== "undefined" && "speechSynthesis" in window;

  const [isListening, setIsListening] = useState(false);
  const [voiceError, setVoiceError] = useState(null);
  const [speakingId, setSpeakingId] = useState(null);
  const [language, setLanguage] = useState(() => {
    try {
      return localStorage.getItem(VOICE_LANG_KEY) || "en-IN";
    } catch {
      return "en-IN";
    }
  });
  const [autoSpeak, setAutoSpeak] = useState(() => {
    try {
      return localStorage.getItem(AUTO_SPEAK_KEY) === "true";
    } catch {
      return false;
    }
  });

  const recognitionRef = useRef(null);
  const onTranscriptRef = useRef(onTranscript);
  useEffect(() => {
    onTranscriptRef.current = onTranscript;
  }, [onTranscript]);

  const stopSpeaking = useCallback(() => {
    if (isTtsSupported) {
      window.speechSynthesis.cancel();
    }
    setSpeakingId(null);
  }, [isTtsSupported]);

  const stopListening = useCallback(() => {
    if (recognitionRef.current) {
      try {
        recognitionRef.current.stop();
      } catch {
        // Ignore stop errors if already ended
      }
    }
    setIsListening(false);
  }, []);

  const toggleLanguage = useCallback(() => {
    setLanguage((prev) => {
      const next = prev === "ta-IN" ? "en-IN" : "ta-IN";
      try {
        localStorage.setItem(VOICE_LANG_KEY, next);
      } catch {
        // Ignore storage errors
      }
      return next;
    });
  }, []);

  const toggleAutoSpeak = useCallback(() => {
    setAutoSpeak((prev) => {
      const next = !prev;
      try {
        localStorage.setItem(AUTO_SPEAK_KEY, String(next));
      } catch {
        // Ignore storage errors
      }
      if (!next) {
        stopSpeaking();
      }
      return next;
    });
  }, [stopSpeaking]);

  const startListening = useCallback(() => {
    setVoiceError(null);
    const SpeechRecognition = getSpeechRecognitionCtor();
    if (!SpeechRecognition) {
      setVoiceError("Voice typing is not supported in this browser. Please use Chrome or Edge.");
      return;
    }

    stopSpeaking();

    try {
      if (recognitionRef.current) {
        recognitionRef.current.abort();
      }
    } catch {
      // Ignore abort errors
    }

    const recognition = new SpeechRecognition();
    recognition.lang = language;
    recognition.interimResults = true;
    recognition.continuous = false;
    recognition.maxAlternatives = 1;

    let finalTranscript = "";

    recognition.onstart = () => {
      setIsListening(true);
      setVoiceError(null);
    };

    recognition.onresult = (event) => {
      let interim = "";
      for (let i = event.resultIndex; i < event.results.length; i += 1) {
        const result = event.results[i];
        const piece = result[0]?.transcript || "";
        if (result.isFinal) {
          finalTranscript += piece;
        } else {
          interim += piece;
        }
      }
      const combined = `${finalTranscript}${interim}`.trim();
      if (combined && onTranscriptRef.current) {
        onTranscriptRef.current(combined);
      }
    };

    recognition.onerror = (event) => {
      if (event.error === "not-allowed" || event.error === "service-not-allowed") {
        setVoiceError("Microphone permission denied. Please allow microphone access in your browser.");
      } else if (event.error === "no-speech") {
        setVoiceError("No speech detected. Please tap the mic and try again.");
      } else if (event.error === "network") {
        setVoiceError("Voice recognition network error. Please check your connection.");
      } else if (event.error !== "aborted") {
        setVoiceError(`Voice recognition error: ${event.error}`);
      }
      setIsListening(false);
    };

    recognition.onend = () => {
      setIsListening(false);
    };

    recognitionRef.current = recognition;
    try {
      recognition.start();
    } catch (err) {
      setVoiceError(err?.message || "Unable to start microphone.");
      setIsListening(false);
    }
  }, [language, stopSpeaking]);

  const speak = useCallback(
    (id, rawText) => {
      if (!isTtsSupported) {
        setVoiceError("Voice playback is not supported in this browser.");
        return;
      }

      if (speakingId === id) {
        stopSpeaking();
        return;
      }

      const cleaned = stripMarkdownForSpeech(rawText);
      if (!cleaned) return;

      window.speechSynthesis.cancel();
      const utterance = new SpeechSynthesisUtterance(cleaned);
      utterance.lang = language;
      utterance.rate = 1.0;
      utterance.pitch = 1.0;

      utterance.onstart = () => setSpeakingId(id);
      utterance.onend = () => setSpeakingId((curr) => (curr === id ? null : curr));
      utterance.onerror = () => setSpeakingId((curr) => (curr === id ? null : curr));

      window.speechSynthesis.speak(utterance);
    },
    [isTtsSupported, language, speakingId, stopSpeaking]
  );

  useEffect(() => {
    return () => {
      try {
        recognitionRef.current?.abort();
      } catch {
        // Ignore cleanup errors
      }
      if (isTtsSupported) {
        window.speechSynthesis.cancel();
      }
    };
  }, [isTtsSupported]);

  return {
    isSttSupported,
    isTtsSupported,
    isListening,
    voiceError,
    clearVoiceError: () => setVoiceError(null),
    speakingId,
    language,
    autoSpeak,
    startListening,
    stopListening,
    toggleLanguage,
    toggleAutoSpeak,
    speak,
    stopSpeaking,
  };
}
