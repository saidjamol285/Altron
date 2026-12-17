package uz.altron.router

data class Command(val action: String, val target: String)

interface ActionHandler {
    val action: String
    fun run(target: String): String
}

class CommandRouter(private val handlers: List<ActionHandler>) {
    private val open = Regex("^(.+?)\\s+(?:och|oching|ochgin|ochib ber|ochib bering)[.!]?$", RegexOption.IGNORE_CASE)

    /** Short "X ni och" commands work without the server. */
    fun parseLocal(text: String): Command? {
        val name = open.find(text.trim())?.groupValues?.get(1)?.removeSuffix("ni") ?: return null
        return if (name.split(" ").size <= 2) Command("open_app", name) else null
    }

    /** Only registered actions can run. */
    fun route(command: Command): String? = handlers.firstOrNull { it.action == command.action }?.run(command.target)
}
