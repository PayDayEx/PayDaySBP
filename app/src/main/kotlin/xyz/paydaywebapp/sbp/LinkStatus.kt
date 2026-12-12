package xyz.paydaywebapp.sbp

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.os.Build
import androidx.annotation.RequiresApi

sealed interface LinkHandling {
    data object Enabled : LinkHandling
    data class Disabled(val handler: String?) : LinkHandling
    data class Taken(val handler: String, val packageName: String) : LinkHandling
    data object Ask : LinkHandling
}

object LinkStatus {

    private const val PROBE = "https://${SbpPayment.PAYMENT_HOST}/AD100000000000000000000000000000"
    private val systemResolvers = setOf("android", "com.android.internal.app", "com.huawei.android.internal.app")

    private data class Handler(val label: String, val packageName: String)

    fun of(context: Context): LinkHandling {
        val handler = defaultHandler(context)
        val ours = handler?.packageName == context.packageName
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return if (ours || selected(context)) LinkHandling.Enabled else LinkHandling.Disabled(handler?.label)
        }
        return when {
            ours -> LinkHandling.Enabled
            handler == null -> LinkHandling.Ask
            else -> LinkHandling.Taken(handler.label, handler.packageName)
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private fun selected(context: Context): Boolean {
        val state = context.getSystemService(DomainVerificationManager::class.java)
            ?.runCatching { getDomainVerificationUserState(context.packageName) }
            ?.getOrNull()
            ?: return false
        val host = state.hostToStateMap[SbpPayment.PAYMENT_HOST]
        return state.isLinkHandlingAllowed &&
            (host == DomainVerificationUserState.DOMAIN_STATE_SELECTED || host == DomainVerificationUserState.DOMAIN_STATE_VERIFIED)
    }

    private fun defaultHandler(context: Context): Handler? {
        val pm = context.packageManager
        val info = resolve(pm)?.activityInfo ?: return null
        if (info.packageName in systemResolvers || info.name.endsWith("ResolverActivity")) return null
        return Handler(info.applicationInfo.loadLabel(pm).toString(), info.packageName)
    }

    private fun resolve(pm: PackageManager): ResolveInfo? {
        val intent = viewIntent(PROBE)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
    }
}
