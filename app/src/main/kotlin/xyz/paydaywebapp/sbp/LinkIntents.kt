package xyz.paydaywebapp.sbp

import android.content.Intent
import java.util.Locale

object LinkIntents {

    fun read(intent: Intent?, bankAllowed: (String) -> Boolean = { false }): LinkCheck = when (intent?.action) {
        Intent.ACTION_VIEW -> intent.dataString?.let { SbpLinks.parse(it, bankAllowed) } ?: LinkCheck.Unsupported
        Intent.ACTION_SEND -> sharedTexts(intent)
            .map(SbpLinks::find)
            .firstOrNull { it != LinkCheck.Unsupported }
            ?: LinkCheck.Unsupported
        else -> LinkCheck.Unsupported
    }

    fun fromBank(intent: Intent?): Boolean = intent?.action == Intent.ACTION_VIEW && SbpLinks.isBankScheme(intent.data?.scheme?.lowercase(Locale.ROOT))

    fun forwardable(intent: Intent?): String? = intent
        ?.takeIf { it.action == Intent.ACTION_VIEW }
        ?.dataString
        ?.takeIf { it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true) }

    private fun sharedTexts(intent: Intent): Sequence<String> = sequenceOf(Intent.EXTRA_TEXT, Intent.EXTRA_SUBJECT)
        .mapNotNull { intent.getCharSequenceExtra(it)?.toString() }
}
