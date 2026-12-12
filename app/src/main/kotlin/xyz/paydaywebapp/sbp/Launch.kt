package xyz.paydaywebapp.sbp

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri

enum class Handoff { Telegram, Browser, Failed }

fun Context.launch(intent: Intent): Boolean = try {
    startActivity(intent)
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    false
}

fun viewIntent(link: String): Intent = Intent(Intent.ACTION_VIEW, link.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)

fun Context.handOff(payment: SbpPayment, links: TelegramLinks = TelegramLinks.default): Handoff = when {
    launch(Intent(Intent.ACTION_VIEW, links.app(payment.startPayload).toUri())) -> Handoff.Telegram
    launch(viewIntent(links.web(payment.startPayload))) -> Handoff.Browser
    else -> Handoff.Failed
}

fun Context.openBot(links: TelegramLinks = TelegramLinks.default): Boolean =
    launch(Intent(Intent.ACTION_VIEW, links.chatApp().toUri())) || launch(viewIntent(links.chat()))

fun Context.openElsewhere(link: String): Boolean {
    val chooser = Intent.createChooser(viewIntent(link), getString(R.string.open_with))
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, LinkActivity::class.java)))
    return launch(chooser)
}

fun Context.openLinkSettings(): Boolean {
    val uri = "package:$packageName".toUri()
    val openByDefault = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, uri) else null
    return listOfNotNull(openByDefault, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)).any(::launch)
}

fun Context.openAppDetails(packageName: String): Boolean =
    launch(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:$packageName".toUri()))
