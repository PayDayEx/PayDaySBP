package xyz.paydaywebapp.sbp

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
@ConscryptMode(ConscryptMode.Mode.OFF)
class BankLinksTest {

    private val id = "AD10006M0OA6RPU48IBQ1MIU2GVTB4S6"
    private val sber = "bank100000000111"
    private val tbank = "bank100000000004"
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val preferences = Preferences(app)

    @Before
    fun setUp() {
        preferences.askBeforePaying = false
        shadowOf(app).checkActivities(true)
    }

    @After
    fun tearDown() {
        preferences.bankLinks = false
        preferences.banks = emptySet()
        BankLinks.sync(app)
    }

    private fun bankIntent(scheme: String, rest: String = "qr.nspk.ru/$id?type=02&sum=125050&cur=RUB") =
        Intent(Intent.ACTION_VIEW, Uri.parse("$scheme://$rest")).addCategory(Intent.CATEGORY_BROWSABLE)

    private fun ourHandlers(intent: Intent): List<String> = app.packageManager
        .queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        .filter { it.activityInfo.packageName == app.packageName }
        .map { it.activityInfo.name }

    private fun telegramInstalled() {
        val component = ComponentName("org.example.telegram", "org.example.telegram.Main")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("tg")
            })
        }
    }

    @Test
    fun directoryComesFromTheNspkList() {
        val banks = BankLinks.banks
        assertTrue(banks.size > 100)
        assertEquals(banks.size, banks.map { it.schema }.toSet().size)
        assertTrue(banks.all { SbpLinks.isBankScheme(it.schema) && it.name.isNotBlank() })
        assertEquals("Сбербанк", banks.first { it.schema == sber }.name)
    }

    @Test
    fun everyBankHasADisabledAlias() {
        val pm = app.packageManager
        BankLinks.banks.forEach { bank ->
            val info = pm.getActivityInfo(BankLinks.component(app, bank.schema), PackageManager.MATCH_DISABLED_COMPONENTS)
            assertEquals(LinkActivity::class.java.name, info.targetActivity)
            assertFalse(info.enabled)
            assertFalse(BankLinks.isEnabled(app, bank.schema))
        }
    }

    @Test
    fun offByDefault() {
        assertFalse(preferences.bankLinks)
        assertTrue(preferences.banks.isEmpty())
        BankLinks.sync(app)
        assertTrue(ourHandlers(bankIntent(sber)).isEmpty())
    }

    @Test
    fun enablesOnlyChosenBanksWhileTheSettingIsOn() {
        preferences.banks = setOf(sber, "bank999999999999")
        BankLinks.sync(app)
        assertTrue(ourHandlers(bankIntent(sber)).isEmpty())

        preferences.bankLinks = true
        BankLinks.sync(app)
        assertEquals(listOf(BankLinks.component(app, sber).className), ourHandlers(bankIntent(sber)))
        assertTrue(ourHandlers(bankIntent(tbank)).isEmpty())
        assertEquals(setOf(sber), BankLinks.selected(preferences))

        preferences.banks = setOf(tbank)
        BankLinks.sync(app)
        assertTrue(ourHandlers(bankIntent(sber)).isEmpty())
        assertEquals(1, ourHandlers(bankIntent(tbank)).size)

        preferences.bankLinks = false
        BankLinks.sync(app)
        assertTrue(ourHandlers(bankIntent(tbank)).isEmpty())
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, app.packageManager.getComponentEnabledSetting(BankLinks.component(app, tbank)))
    }

    @Test
    fun aliasesAcceptAnyLinkOfTheirScheme() {
        preferences.bankLinks = true
        preferences.banks = setOf(sber)
        BankLinks.sync(app)
        assertEquals(1, ourHandlers(bankIntent(sber, "sub.nspk.ru/$id")).size)
        assertEquals(1, ourHandlers(bankIntent(sber, "")).size)
        assertTrue(ourHandlers(bankIntent("bank100000000112")).isEmpty())
    }

    @Test
    fun spotsInstalledBankApps() {
        val component = ComponentName("org.example.bank", "org.example.bank.Pay")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(component, IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme(tbank)
            })
        }
        preferences.bankLinks = true
        preferences.banks = setOf(sber, tbank)
        BankLinks.sync(app)
        assertEquals(setOf(tbank), BankLinks.installed(app))
    }

    @Test
    fun chosenBankLinkGoesToTelegram() {
        telegramInstalled()
        preferences.bankLinks = true
        preferences.banks = setOf(sber)
        val intent = bankIntent(sber).setComponent(BankLinks.component(app, sber))
        val activity = Robolectric.buildActivity(LinkActivity::class.java, intent).setup().get()
        val started = shadowOf(activity).nextStartedActivity
        assertEquals("tg://resolve?domain=${BuildConfig.BOT_USERNAME}&${BuildConfig.START_PARAMETER}=qr_${id}_125050", started.dataString)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun bankLinkIsRefusedWhenTheSettingIsOff() {
        telegramInstalled()
        preferences.banks = setOf(sber)
        listOf(false to sber, true to tbank).forEach { (enabled, scheme) ->
            preferences.bankLinks = enabled
            val activity = Robolectric.buildActivity(LinkActivity::class.java, bankIntent(scheme).setClass(app, LinkActivity::class.java)).setup().get()
            assertNull(shadowOf(activity).nextStartedActivity)
            assertFalse(activity.isFinishing)
        }
    }
}
