package xyz.paydaywebapp.sbp

class TelegramLinks(private val bot: String, private val parameter: String) {

    init {
        require(botPattern.matches(bot)) { "Invalid bot username: $bot" }
        require(parameter in parameters) { "Invalid start parameter: $parameter" }
    }

    fun app(payload: String): String = "tg://resolve?domain=$bot&$parameter=${checked(payload)}"

    fun web(payload: String): String = "https://t.me/$bot?$parameter=${checked(payload)}"

    fun chat(): String = "https://t.me/$bot"

    fun chatApp(): String = "tg://resolve?domain=$bot"

    val botName: String
        get() = "@$bot"

    private fun checked(payload: String): String {
        require(payloadPattern.matches(payload)) { "Invalid start payload: $payload" }
        return payload
    }

    companion object {
        private val botPattern = Regex("[A-Za-z][A-Za-z0-9_]{3,31}")
        private val payloadPattern = Regex("[A-Za-z0-9_-]{1,64}")
        private val parameters = setOf("start", "startapp")

        val default: TelegramLinks by lazy { TelegramLinks(BuildConfig.BOT_USERNAME, BuildConfig.START_PARAMETER) }
    }
}
