package xyz.paydaywebapp.sbp

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
class LinkActivityTest {

    private val id = "AD10006M0OA6RPU48IBQ1MIU2GVTB4S6"
    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        Preferences(app).askBeforePaying = false
        shadowOf(app).checkActivities(true)
    }

    private fun register(packageName: String, filter: IntentFilter) {
        val component = ComponentName(packageName, "$packageName.Main")
        shadowOf(app.packageManager).apply {
            addActivityIfNotPresent(component)
            addIntentFilterForActivity(component, filter)
        }
    }

    private fun telegramInstalled() = register("org.example.telegram", IntentFilter(Intent.ACTION_VIEW).apply {
        addCategory(Intent.CATEGORY_DEFAULT)
        addDataScheme("tg")
    })

    private fun browserInstalled() = register("org.example.browser", IntentFilter(Intent.ACTION_VIEW).apply {
        addCategory(Intent.CATEGORY_DEFAULT)
        addCategory(Intent.CATEGORY_BROWSABLE)
        addDataScheme("https")
    })

    private fun view(link: String) = Intent(Intent.ACTION_VIEW, Uri.parse(link)).setClass(app, LinkActivity::class.java)

    private fun share(text: String) = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).setClass(app, LinkActivity::class.java)

    private fun launch(intent: Intent): LinkActivity = Robolectric.buildActivity(LinkActivity::class.java, intent).setup().get()

    @Test
    fun handsPaymentLinkToTelegram() {
        telegramInstalled()
        val activity = launch(view("https://qr.nspk.ru/$id?type=02&sum=100000&cur=RUB&crc=AB12"))
        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("tg://resolve?domain=${BuildConfig.BOT_USERNAME}&${BuildConfig.START_PARAMETER}=qr_${id}_100000", started.dataString)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun fallsBackToWebLinkWithoutTelegram() {
        browserInstalled()
        val activity = launch(view("https://qr.nspk.ru/$id"))
        val started = shadowOf(activity).nextStartedActivity
        assertEquals("https://t.me/${BuildConfig.BOT_USERNAME}?${BuildConfig.START_PARAMETER}=qr_$id", started.dataString)
        assertTrue(started.hasCategory(Intent.CATEGORY_BROWSABLE))
        assertTrue(activity.isFinishing)
    }

    @Test
    fun staysOpenWhenNothingCanOpenTheBot() {
        val activity = launch(view("https://qr.nspk.ru/$id"))
        assertNull(shadowOf(activity).nextStartedActivity)
        assertFalse(activity.isFinishing)
    }

    @Test
    fun handsSharedTextToTelegram() {
        telegramInstalled()
        val activity = launch(share("Оплата заказа: https://qr.nspk.ru/$id?sum=35000"))
        assertEquals("tg://resolve?domain=${BuildConfig.BOT_USERNAME}&${BuildConfig.START_PARAMETER}=qr_${id}_35000", shadowOf(activity).nextStartedActivity.dataString)
        assertTrue(activity.isFinishing)
    }

    @Test
    fun asksFirstWhenPreferred() {
        telegramInstalled()
        Preferences(app).askBeforePaying = true
        val activity = launch(view("https://qr.nspk.ru/$id"))
        assertNull(shadowOf(activity).nextStartedActivity)
        assertFalse(activity.isFinishing)
    }

    @Test
    fun keepsUnsupportedLinksOnScreen() {
        telegramInstalled()
        listOf(view("https://qr.nspk.ru/proxyapp/c2bmembers.json"), view("https://sub.nspk.ru/$id"), share("без ссылки")).forEach {
            val activity = launch(it)
            assertNull(shadowOf(activity).nextStartedActivity)
            assertFalse(activity.isFinishing)
        }
    }

    @Test
    fun manifestRoutesOnlyPaymentLinksAndSharedText() {
        val pm = app.packageManager
        fun handlers(intent: Intent) = pm.queryIntentActivities(intent, 0).map { it.activityInfo.name }
        val ours = LinkActivity::class.java.name
        fun web(link: String) = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addCategory(Intent.CATEGORY_BROWSABLE)
        assertTrue(ours in handlers(web("https://qr.nspk.ru/$id")))
        assertTrue(ours in handlers(web("http://qr.nspk.ru/$id")))
        assertFalse(ours in handlers(web("https://sub.nspk.ru/$id")))
        assertFalse(ours in handlers(web("https://example.com/$id")))
        assertFalse(ours in handlers(web("bank100000000111://qr.nspk.ru/$id")))
        assertTrue(ours in handlers(Intent(Intent.ACTION_SEND).setType("text/plain")))
        assertFalse(ours in handlers(Intent(Intent.ACTION_SEND).setType("image/png")))
    }
}
