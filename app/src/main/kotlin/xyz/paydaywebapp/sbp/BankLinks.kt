package xyz.paydaywebapp.sbp

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.core.net.toUri
import java.util.Locale
import java.util.concurrent.Executors

data class Bank(val schema: String, val name: String)

object BankLinks {

    private val worker by lazy { Executors.newSingleThreadExecutor() }

    val banks: List<Bank>
        get() = BankDirectory.banks

    private val known: Set<String> by lazy { banks.mapTo(HashSet()) { it.schema } }

    fun selected(preferences: Preferences): Set<String> = preferences.banks intersect known

    fun allowed(context: Context, scheme: String): Boolean {
        val preferences = Preferences(context)
        return preferences.bankLinks && scheme.lowercase(Locale.ROOT) in selected(preferences)
    }

    fun component(context: Context, schema: String): ComponentName =
        ComponentName(context.packageName, BankDirectory.ALIAS_PREFIX + schema)

    fun isEnabled(context: Context, schema: String): Boolean = runCatching {
        context.packageManager.getComponentEnabledSetting(component(context, schema)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }.getOrDefault(false)

    fun sync(context: Context) {
        val preferences = Preferences(context)
        val wanted = if (preferences.bankLinks) selected(preferences) else emptySet()
        val pm = context.packageManager
        banks.forEach { bank ->
            val want = bank.schema in wanted
            if (isEnabled(context, bank.schema) != want) {
                val state = if (want) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                runCatching { pm.setComponentEnabledSetting(component(context, bank.schema), state, PackageManager.DONT_KILL_APP) }
            }
        }
    }

    fun syncLater(context: Context) {
        val app = context.applicationContext
        worker.execute { sync(app) }
    }

    fun installed(context: Context): Set<String> = banks
        .filter { bank -> handlers(context, bank.schema).any { it != context.packageName } }
        .mapTo(HashSet()) { it.schema }

    private fun handlers(context: Context, schema: String): List<String> {
        val intent = Intent(Intent.ACTION_VIEW, "$schema://${SbpPayment.PAYMENT_HOST}/".toUri())
        val found: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, 0)
        }
        return found.map { it.activityInfo.packageName }
    }
}
