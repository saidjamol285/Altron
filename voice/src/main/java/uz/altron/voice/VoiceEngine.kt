package uz.altron.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.*
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

class VoiceEngine(private val context: Context, private val listener: Listener) {
    interface Listener {
        fun onListening()
        fun onLevel(level: Float)
        fun onProcessing()
        fun onResult(text: String)
        fun onError(message: String)
        fun onSpeaking(active: Boolean)
    }

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var lang: String? = null

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                lang = listOf("uz-UZ", "tr-TR").firstOrNull {
                    (tts?.isLanguageAvailable(Locale.forLanguageTag(it)) ?: -2) >= TextToSpeech.LANG_AVAILABLE
                }
                lang?.let { tts?.language = Locale.forLanguageTag(it) }
            }
        }
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) { main.post { listener.onSpeaking(true) } }
            override fun onDone(id: String?) { main.post { listener.onSpeaking(false) } }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { main.post { listener.onSpeaking(false) } }
        })
    }

    fun speak(text: String): Boolean {
        val active = lang ?: return false
        // Fallback: a Turkish voice reading respelled Uzbek
        val spoken = if (active == "tr-TR") turkish(text) else text
        return tts?.speak(spoken.take(3900), TextToSpeech.QUEUE_FLUSH, null, "altron") == TextToSpeech.SUCCESS
    }

    private fun turkish(t: String) = t.lowercase().replace(Regex("[‘’ʻʼ`]"), "'")
        .replace("o'", "ö").replace("g'", "ğ").replace("sh", "ş").replace("ch", "ç")
        .replace("x", "h").replace("q", "k").replace("j", "c")

    fun stopListening() { recognizer?.cancel() }

    fun startListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            listener.onError("Nutqni aniqlash xizmati yo‘q. Google ilovasini yoqing.")
            return
        }
        tts?.stop()
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(callbacks)
            startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "uz-UZ")
            )
        }
        listener.onListening()
    }

    fun stop() { recognizer?.cancel(); tts?.stop() }
    fun release() { recognizer?.destroy(); tts?.shutdown() }

    private val callbacks = object : RecognitionListener {
        override fun onRmsChanged(rmsdB: Float) = listener.onLevel(rmsdB / 10f)
        override fun onEndOfSpeech() = listener.onProcessing()
        override fun onResults(results: Bundle?) {
            val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
            if (text.isNullOrBlank()) listener.onError("Tushunmadim.") else listener.onResult(text)
        }
        override fun onError(error: Int) = listener.onError(
            when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "Tushunmadim, qayta ayting."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Ovoz eshitilmadi."
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Internetni tekshiring."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Google ilovasiga ham mikrofon ruxsatini bering."
                12, 13 -> "Bu qurilmada o‘zbekcha nutqni aniqlash mavjud emas."
                else -> "Nutq xatosi: $error"
            }
        )
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }
}
