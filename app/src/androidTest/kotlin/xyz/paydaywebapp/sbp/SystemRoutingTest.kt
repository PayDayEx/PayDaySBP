package xyz.paydaywebapp.sbp

import android.content.pm.PackageManager
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

@RunWith(AndroidJUnit4::class)
class SystemRoutingTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val device = UiDevice.getInstance(instrumentation)
    private val packageName = context.packageName
    private val link = "https://qr.nspk.ru/AD10006M0OA6RPU48IBQ1MIU2GVTB4S6?type=02&sum=125050&cur=RUB"
    private val sheetTitle = By.text(context.getString(R.string.link_pay_title))

    @Before
    fun setUp() {
        Preferences(context).askBeforePaying = true
        device.pressHome()
    }

    @After
    fun tearDown() {
        Preferences(context).askBeforePaying = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) select(false)
        device.pressBack()
        device.pressHome()
    }

    private fun select(enabled: Boolean) {
        device.executeShellCommand("pm set-app-links-user-selection --user cur --package $packageName $enabled ${SbpPayment.PAYMENT_HOST}")
    }

    private fun openFromOutside() {
        device.executeShellCommand("am start -a android.intent.action.VIEW -c android.intent.category.BROWSABLE -d $link")
    }

    private fun handlers(target: String): List<String> {
        val intent = viewIntent(target)
        val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        }
        return found.map { "${it.activityInfo.packageName}/${it.activityInfo.name}" }
    }

    @Test
    fun appIsRegisteredForPaymentLinks() {
        assertTrue(handlers(link).contains("$packageName/${LinkActivity::class.java.name}"))
        assertTrue(handlers("https://example.com/").none { it.startsWith("$packageName/") })
    }

    @Test
    fun selectedHostOpensTheApp() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        select(true)
        assertEquals(LinkHandling.Enabled, LinkStatus.of(context))
        openFromOutside()
        assertTrue(device.wait(Until.hasObject(sheetTitle), TIMEOUT))
    }

    @Test
    fun unselectedHostStaysWithTheBrowser() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        assumeTrue(handlers("https://example.com/").isNotEmpty())
        select(false)
        assertTrue(LinkStatus.of(context) is LinkHandling.Disabled)
    }

    @Test
    fun chooserOffersTheAppBeforeAndroid12() {
        assumeTrue(Build.VERSION.SDK_INT < Build.VERSION_CODES.S)
        openFromOutside()
        val label = context.getString(R.string.app_name)
        val title = context.getString(R.string.link_pay_title)
        val either = By.text(Pattern.compile("${Pattern.quote(label)}|${Pattern.quote(title)}"))
        assertTrue(device.wait(Until.hasObject(either), TIMEOUT))
        if (!device.hasObject(sheetTitle)) {
            device.findObject(By.text(label)).click()
            device.wait(Until.findObject(By.res("android", "button_once").enabled(true)), SHORT)?.click()
        }
        assertTrue(device.wait(Until.hasObject(sheetTitle), TIMEOUT))
    }

    private companion object {
        const val TIMEOUT = 10_000L
        const val SHORT = 3_000L
    }
}
