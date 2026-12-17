package uz.altron.device

import android.content.Context
import android.content.Intent
import uz.altron.router.ActionHandler

class AppLauncher(private val context: Context) : ActionHandler {
    override val action = "open_app"
    private val aliases = mapOf("kamera" to "camera", "sozlamalar" to "settings", "kalkulyator" to "calculator",
        "galereya" to "gallery", "soat" to "clock", "xarita" to "maps", "kontaktlar" to "contacts")

    private fun clean(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    override fun run(target: String): String {
        val pm = context.packageManager
        val wanted = clean(target)
        if (wanted.length < 2) return "Qaysi ilovani ochay?"
        val names = listOfNotNull(wanted, aliases[wanted])
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { clean(it.loadLabel(pm).toString()) to it.activityInfo.packageName }
        val hit = apps.firstOrNull { it.first in names }
            ?: apps.filter { app -> names.any { app.first.startsWith(it) } }.singleOrNull()
        val intent = hit?.let { pm.getLaunchIntentForPackage(it.second) } ?: return "“$target” ilovasi topilmadi."
        context.startActivity(intent)
        return "$target ochilmoqda."
    }
}
