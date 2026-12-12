package xyz.paydaywebapp.sbp

import java.net.URI
import java.net.URISyntaxException
import java.util.Locale

data class SbpPayment(val id: String, val sumKopecks: Long?, val link: String) {

    val startPayload: String
        get() = if (sumKopecks == null) "qr_$id" else "qr_${id}_$sumKopecks"

    val canonicalLink: String
        get() = "https://$PAYMENT_HOST/$id"

    companion object {
        const val PAYMENT_HOST = "qr.nspk.ru"
    }
}

sealed interface LinkCheck {
    data class Payment(val payment: SbpPayment) : LinkCheck
    data class Subscription(val link: String) : LinkCheck
    data object Unsupported : LinkCheck
}

object SbpLinks {

    private const val SUBSCRIPTION_HOST = "sub.nspk.ru"
    private const val MAX_SUM_DIGITS = 12
    private val webSchemes = setOf("https", "http")
    private val idPattern = Regex("[A-Za-z0-9]{32}")
    private val bankSchemePattern = Regex("bank[0-9]{12}")
    private val sumPattern = Regex("[0-9]{1,$MAX_SUM_DIGITS}")
    private val linkInText = Regex(
        """(?i)(?<![A-Za-z0-9./@-])((?:[a-z][a-z0-9+.-]*://)?(qr|sub)\.nspk\.ru/([A-Za-z0-9]{32})(?![A-Za-z0-9])/?(\?[^\s<>"'«»]*)?)""",
    )

    fun isBankScheme(scheme: String?): Boolean = scheme != null && bankSchemePattern.matches(scheme)

    fun parse(link: String, bankAllowed: (String) -> Boolean = { false }): LinkCheck {
        val uri = try {
            URI(link.trim())
        } catch (_: URISyntaxException) {
            return LinkCheck.Unsupported
        }
        val scheme = uri.scheme?.lowercase(Locale.ROOT)
        val host = uri.host?.lowercase(Locale.ROOT)
        val fromBank = isBankScheme(scheme) && bankAllowed(scheme!!)
        if ((scheme !in webSchemes && !fromBank) || uri.rawUserInfo != null || uri.port != -1) return LinkCheck.Unsupported
        val id = uri.rawPath.orEmpty().removePrefix("/").removeSuffix("/")
        if (!idPattern.matches(id)) return LinkCheck.Unsupported
        val original = if (fromBank) "https://$host/$id" + uri.rawQuery?.let { "?$it" }.orEmpty() else link.trim()
        return when (host) {
            SbpPayment.PAYMENT_HOST -> LinkCheck.Payment(SbpPayment(id.uppercase(Locale.ROOT), sumOf(uri.rawQuery), original))
            SUBSCRIPTION_HOST -> LinkCheck.Subscription(original)
            else -> LinkCheck.Unsupported
        }
    }

    fun find(text: String): LinkCheck {
        val match = linkInText.find(text) ?: return LinkCheck.Unsupported
        val (_, prefix, id, rawQuery) = match.destructured
        val query = rawQuery.trimEnd('.', ',', ';', ':', '!', ')', ']')
        val host = prefix.lowercase(Locale.ROOT)
        val link = "https://$host.nspk.ru/$id" + query.takeIf { it.length > 1 }.orEmpty()
        return when (host) {
            "qr" -> LinkCheck.Payment(SbpPayment(id.uppercase(Locale.ROOT), sumOf(query.removePrefix("?")), link))
            else -> LinkCheck.Subscription(link)
        }
    }

    private fun sumOf(query: String?): Long? = query.orEmpty()
        .split('&')
        .firstNotNullOfOrNull { part ->
            val (key, value) = part.split('=', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
            value.takeIf { key.equals("sum", ignoreCase = true) }
        }
        ?.takeIf(sumPattern::matches)
        ?.toLong()
        ?.takeIf { it > 0 }
}
