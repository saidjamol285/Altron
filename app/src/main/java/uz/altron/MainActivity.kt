package uz.altron

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.view.inputmethod.EditorInfo
import java.util.concurrent.Executors
import uz.altron.ai.AiEngine
import uz.altron.device.AppLauncher
import uz.altron.memory.HistoryDb
import uz.altron.memory.Message
import uz.altron.router.Command
import uz.altron.router.CommandRouter
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.*
import uz.altron.ui.CoreState
import uz.altron.ui.CoreView
import uz.altron.voice.VoiceEngine

class MainActivity : Activity(), VoiceEngine.Listener {
    private lateinit var core: CoreView
    private lateinit var status: TextView
    private lateinit var chat: TextView
    private lateinit var scroll: ScrollView
    private lateinit var mic: Button
    private lateinit var voice: VoiceEngine

    private val io = Executors.newSingleThreadExecutor()
    private lateinit var db: HistoryDb
    private lateinit var router: CommandRouter
    private val prefs by lazy { getSharedPreferences("altron", MODE_PRIVATE) }
    private var busy = false
    private var visible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val cyan = Color.rgb(0, 229, 255)
        core = CoreView(this)
        status = TextView(this).apply { setTextColor(cyan); textSize = 16f; gravity = Gravity.CENTER; letterSpacing = 0.2f }
        chat = TextView(this).apply { setTextColor(Color.WHITE); textSize = 17f }
        scroll = ScrollView(this).apply { addView(chat) }
        mic = Button(this).apply { setOnClickListener { toggle() } }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(4, 7, 12))
            setPadding(40, 40, 40, 40)
            addView(status)
            addView(core, LinearLayout.LayoutParams(-1, 0, 1.2f))
            addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(EditText(context).apply {
                hint = "Yoki yozing…"
                setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
                isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_SEND
                setOnEditorActionListener { view, _, _ ->
                    if (!busy) { onResult(view.text.toString()); view.text = "" }
                    true
                }
            })
            addView(mic)
            addView(LinearLayout(context).apply {
                addView(Button(context).apply { text = "SERVER"; setOnClickListener { serverDialog() } })
                addView(Button(context).apply { text = "TARIXNI O‘CHIRISH"; setOnClickListener { clearDialog() } })
            })
        })
        voice = VoiceEngine(this, this)
        show(CoreState.IDLE)
        db = HistoryDb.open(this)
        router = CommandRouter(listOf(AppLauncher(this)))
        io.execute {
            val old = db.dao().last(50)
            runOnUiThread { old.forEach { add((if (it.role == "user") "Siz: " else "ALTRON: ") + it.text) } }
        }
    }

    private fun toggle() {
        val mic = Manifest.permission.RECORD_AUDIO
        when {
            busy -> return
            core.state == CoreState.LISTENING -> { voice.stop(); show(CoreState.IDLE) }
            checkSelfPermission(mic) == PackageManager.PERMISSION_GRANTED -> voice.startListening()
            shouldShowRequestPermissionRationale(mic) ->
                ask("Mikrofon faqat GAPIRISH bosilganda ishlatiladi.") { requestPermissions(arrayOf(mic), 1) }
            else -> requestPermissions(arrayOf(mic), 1)
        }
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        if (results.isEmpty()) return
        if (results[0] == PackageManager.PERMISSION_GRANTED) voice.startListening()
        else if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            ask("Mikrofonni ilova sozlamalarida yoqing.") {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
            }
        } else onError("Mikrofon ruxsati berilmadi. Yozib ham so‘rashingiz mumkin.")
    }

    private fun ask(message: String, yes: () -> Unit) {
        AlertDialog.Builder(this).setMessage(message)
            .setPositiveButton("Davom etish") { _, _ -> yes() }.setNegativeButton("Bekor", null).show()
    }

    private fun clearDialog() = ask("Suhbat tarixi o‘chirilsinmi?") {
        io.execute { db.dao().clear() }
        chat.text = ""
    }

    private fun serverDialog() {
        val url = EditText(this).apply { hint = "https://server-manzili"; setText(prefs.getString("url", "")) }
        val token = EditText(this).apply {
            hint = "APP_TOKEN"; setText(prefs.getString("token", ""))
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(url); addView(token) }
        AlertDialog.Builder(this).setTitle("Server").setView(box).setPositiveButton("Saqlash") { _, _ ->
            prefs.edit().putString("url", url.text.toString().trim()).putString("token", token.text.toString().trim()).apply()
        }.setNegativeButton("Bekor", null).show()
    }

    private fun show(state: CoreState) {
        core.state = state
        status.text = "ALTRON • ${state.label}"
        mic.text = if (state == CoreState.LISTENING) "TO‘XTATISH" else "GAPIRISH"
    }

    private fun add(line: String) {
        chat.append("$line\n\n")
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun onListening() = show(CoreState.LISTENING)
    override fun onLevel(level: Float) { core.level = level }
    override fun onProcessing() = show(CoreState.THINKING)
    override fun onSpeaking(active: Boolean) = show(if (active) CoreState.SPEAKING else CoreState.IDLE)
    override fun onError(message: String) { show(CoreState.ERROR); add("⚠ $message") }
    override fun onResult(text: String) {
        if (busy || text.isBlank()) return
        show(CoreState.IDLE)
        add("Siz: $text")
        router.parseLocal(text)?.let { command -> router.route(command)?.let { answer(text, it); return } }
        val url = prefs.getString("url", "").orEmpty()
        if (url.isEmpty()) { onError("Avval server manzilini kiriting."); serverDialog(); return }
        val ai = AiEngine(url, prefs.getString("token", "").orEmpty())
        busy = true
        show(CoreState.THINKING)
        io.execute {
            try {
                val history = db.dao().last(10).map { it.role to it.text }
                val result = ai.ask(text, history)
                runOnUiThread {
                    // Never launch apps from the background
                    val done = if (visible) router.route(Command(result.action, result.target)) else null
                    answer(text, done ?: result.reply)
                }
            } catch (e: Exception) {
                runOnUiThread { busy = false; onError(e.message ?: "Ulanib bo‘lmadi.") }
            }
        }
    }

    private fun answer(user: String, reply: String) {
        busy = false
        show(CoreState.IDLE)
        add("ALTRON: $reply")
        io.execute {
            db.dao().add(Message(role = "user", text = user))
            db.dao().add(Message(role = "model", text = reply))
        }
        if (!voice.speak(reply)) add("(O‘zbek yoki turk ovozi topilmadi.)")
    }

    override fun onStart() { super.onStart(); visible = true }
    override fun onStop() { visible = false; voice.stopListening(); if (!busy) show(CoreState.IDLE); super.onStop() }
    override fun onDestroy() { voice.release(); io.shutdown(); super.onDestroy() }
}
