// AGROVISION — Multilingual Voice Assistant (Web Speech API)
class AgroVoiceAssistant {
  constructor() {
    this.recognition = null;
    this.isListening = false;
    this.synth = window.speechSynthesis || null;
    this.selectedLanguage = "en";
    
    this.langMap = {
      en: "en-IN",
      hi: "hi-IN",
      bn: "bn-IN",
      ta: "ta-IN",
      te: "te-IN",
      kn: "kn-IN",
      mr: "mr-IN",
      pa: "pa-IN",
    };

    this._initRecognition();
  }

  _initRecognition() {
    const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
    if (SpeechRecognition) {
      this.recognition = new SpeechRecognition();
      this.recognition.continuous = false;
      this.recognition.interimResults = true;
      this.recognition.maxAlternatives = 1;
    } else {
      console.warn("Web Speech Recognition is not supported in this browser.");
    }
  }

  setLanguage(langCode) {
    this.selectedLanguage = langCode;
    if (this.recognition) {
      this.recognition.lang = this.langMap[langCode] || "en-IN";
    }
  }

  startListening(onResult, onStatusChange, onError) {
    if (!this.recognition) {
      if (onError) onError("not-supported");
      return;
    }

    if (this.isListening) {
      this.stopListening();
      return;
    }

    this.recognition.lang = this.langMap[this.selectedLanguage] || "en-IN";

    this.recognition.onstart = () => {
      this.isListening = true;
      if (onStatusChange) onStatusChange(true);
    };

    this.recognition.onresult = (event) => {
      let interim = "";
      let finalTranscript = "";

      for (let i = event.resultIndex; i < event.results.length; ++i) {
        if (event.results[i].isFinal) {
          finalTranscript += event.results[i][0].transcript;
        } else {
          interim += event.results[i][0].transcript;
        }
      }

      if (onResult) {
        onResult(finalTranscript || interim, Boolean(finalTranscript));
      }
    };

    this.recognition.onerror = (event) => {
      console.warn("Speech recognition error:", event.error);
      this.isListening = false;
      if (onStatusChange) onStatusChange(false);
      if (onError) onError(event.error);
    };

    this.recognition.onend = () => {
      this.isListening = false;
      if (onStatusChange) onStatusChange(false);
    };

    try {
      this.recognition.start();
    } catch (err) {
      console.warn("Failed to start speech recognition:", err);
      this.isListening = false;
      if (onStatusChange) onStatusChange(false);
      if (onError) onError("start-failed");
    }
  }

  stopListening() {
    if (this.recognition && this.isListening) {
      this.recognition.stop();
      this.isListening = false;
    }
  }

  speak(text, onEnd, lang) {
    this.stopSpeaking();

    const targetLang = (lang || this.selectedLanguage || "en").toLowerCase();
    console.log(`[AgroVoice] Streaming native audio for text in language '${targetLang}'`);

    let cleanText = (text || "").trim();
    if (!cleanText) {
      if (onEnd) onEnd();
      return;
    }

    // Strict Language Isolation Guard:
    // If targetLang is "en", verify it doesn't contain Devanagari Hindi characters
    const hasDevanagari = /[\u0900-\u097F]/.test(cleanText);
    if (targetLang === "en" && hasDevanagari) {
      console.warn("[AgroVoice] Devanagari text passed with lang='en'. Sanitizing to English.");
      cleanText = "AGROVISION Advisory: Your crop diagnosis and treatment plan are available on your screen. Maintain balanced irrigation.";
    }

    // Use backend gTTS streaming endpoint for crystal-clear native pronunciation
    const url = `/api/voice/tts?text=${encodeURIComponent(cleanText)}&lang=${targetLang}`;
    const audio = new Audio(url);
    this.audioPlayer = audio;

    audio.onended = () => {
      this.audioPlayer = null;
      if (onEnd) onEnd();
    };

    audio.onerror = (err) => {
      console.warn("[AgroVoice] Backend TTS stream error, using browser synthesis fallback:", err);
      this._fallbackWebSpeech(text, onEnd, targetLang);
    };

    audio.play().catch((playErr) => {
      console.warn("[AgroVoice] Autoplay blocked, falling back to Web Speech:", playErr);
      this._fallbackWebSpeech(text, onEnd, targetLang);
    });
  }

  stopSpeaking() {
    if (this.audioPlayer) {
      try {
        this.audioPlayer.pause();
        this.audioPlayer.currentTime = 0;
      } catch (e) {}
      this.audioPlayer = null;
    }
    if (this.synth) {
      this.synth.cancel();
    }
  }

  _fallbackWebSpeech(text, onEnd, lang) {
    if (!this.synth) {
      if (onEnd) onEnd();
      return;
    }
    try {
      const targetLocale = this.langMap[lang] || "en-IN";
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = targetLocale;
      utterance.rate = 0.92;
      utterance.onend = () => { if (onEnd) onEnd(); };
      utterance.onerror = () => { if (onEnd) onEnd(); };
      this.synth.speak(utterance);
    } catch (e) {
      if (onEnd) onEnd();
    }
  }
}

window.agroVoice = new AgroVoiceAssistant();
