package xyz.paydaywebapp.sbp

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.net.toUri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BankRoutingTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val preferences = Preferences(context)
    private val sber = "bank100000000111"
    private val link = "$sber://qr.nspk.ru/AD10006M0OA6RPU48IBQ1MIU2GVTB4S6?type=02&bank=100000000111&sum=125050&cur=RUB"
    private val sheetTitle = By.text(context.getString(R.string.link_pay_title))

    @Before
    fun setUp() {
        preferences.askBeforePaying = true
        device.pressHome()
    }

    @After
    fun tearDown() {
        preferences.askBeforePaying = false
        preferences.bankLinks = false
        preferences.banks = emptySet()
        BankLinks.sync(context)
        device.pressBack()
        device.pressHome()
    }

    private fun ourHandlers(): List<String> {
        val intent = Intent(Intent.ACTION_VIEW, link.toUri()).addCategory(Intent.CATEGORY_BROWSABLE)
        val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return found.filter { it.activityInfo.packageName == context.packageName }.map { it.activityInfo.name }
    }

    private fun openFromOutside() {
        device.executeShellCommand("am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d $link")
    }

    @Test
    fun bankLinksAreIgnoredUntilTheSettingIsOn() {
        preferences.banks = setOf(sber)
        BankLinks.sync(context)
        assertTrue(ourHandlers().isEmpty())
        openFromOutside()
        assertFalse(device.wait(Until.hasObject(sheetTitle), SHORT))
    }

    @Test
    fun chosenBankLinkOpensTheApp() {
        preferences.bankLinks = true
        preferences.banks = setOf(sber)
        BankLinks.sync(context)
        assertEquals(listOf(BankLinks.component(context, sber).className), ourHandlers())
        openFromOutside()
        assertTrue(device.wait(Until.hasObject(sheetTitle), TIMEOUT))
        assertTrue(device.hasObject(By.text(Money.rubles(125050))))
    }

    @Test
    fun turningTheSettingOffReleasesTheScheme() {
        preferences.bankLinks = true
        preferences.banks = setOf(sber)
        BankLinks.sync(context)
        assertEquals(1, ourHandlers().size)
        preferences.bankLinks = false
        BankLinks.sync(context)
        assertTrue(ourHandlers().isEmpty())
    }

    private companion object {
        const val TIMEOUT = 10_000L
        const val SHORT = 3_000L
    }
}
