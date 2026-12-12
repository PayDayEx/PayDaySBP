package xyz.paydaywebapp.sbp

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TelegramLinksTest {

    private val payload = "qr_AD10006M0OA6RPU48IBQ1MIU2GVTB4S6_100000"

    @Test
    fun buildsStartLinks() {
        val links = TelegramLinks("PayDay_Exbot", "start")
        assertEquals("tg://resolve?domain=PayDay_Exbot&start=$payload", links.app(payload))
        assertEquals("https://t.me/PayDay_Exbot?start=$payload", links.web(payload))
        assertEquals("tg://resolve?domain=PayDay_Exbot", links.chatApp())
        assertEquals("https://t.me/PayDay_Exbot", links.chat())
        assertEquals("@PayDay_Exbot", links.botName)
    }

    @Test
    fun buildsStartAppLinks() {
        val links = TelegramLinks("PayDay_Exbot", "startapp")
        assertEquals("tg://resolve?domain=PayDay_Exbot&startapp=$payload", links.app(payload))
        assertEquals("https://t.me/PayDay_Exbot?startapp=$payload", links.web(payload))
    }

    @Test
    fun defaultMatchesBuildConfig() {
        assertEquals("@${BuildConfig.BOT_USERNAME}", TelegramLinks.default.botName)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBadBotName() {
        TelegramLinks("bad name", "start")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBadParameter() {
        TelegramLinks("PayDay_Exbot", "text")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsPayloadWithForbiddenCharacters() {
        TelegramLinks("PayDay_Exbot", "start").app("qr_AD1?x=1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTooLongPayload() {
        TelegramLinks("PayDay_Exbot", "start").app("q".repeat(65))
    }

    @Test
    fun formatsRubles() {
        val ru = Locale.forLanguageTag("ru-RU")
        assertEquals("1 250 ₽", Money.rubles(125000, ru).normalizeSpaces())
        assertEquals("1 250,50 ₽", Money.rubles(125050, ru).normalizeSpaces())
        assertEquals("0,07 ₽", Money.rubles(7, ru).normalizeSpaces())
        assertEquals("1,250.50 ₽", Money.rubles(125050, Locale.US).normalizeSpaces())
    }

    private fun String.normalizeSpaces() = replace(' ', ' ').replace(' ', ' ')
}
