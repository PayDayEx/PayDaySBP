package xyz.paydaywebapp.sbp

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intended
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.espresso.intent.matcher.IntentMatchers.hasData
import androidx.test.espresso.intent.matcher.UriMatchers.hasHost
import androidx.test.espresso.intent.matcher.UriMatchers.hasScheme
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LinkHandoffTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val id = "AD10006M0OA6RPU48IBQ1MIU2GVTB4S6"
    private val link = "https://qr.nspk.ru/$id?type=02&bank=100000000111&sum=125050&cur=RUB&crc=AB12"
    private val telegram = "tg://resolve?domain=${BuildConfig.BOT_USERNAME}&${BuildConfig.START_PARAMETER}=qr_${id}_125050"

    @Before
    fun setUp() {
        Intents.init()
        intending(anyOf(hasData(hasScheme("tg")), hasData(hasHost("t.me"))))
            .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, null))
    }

    @After
    fun tearDown() {
        Intents.release()
        Preferences(context).askBeforePaying = false
    }

    private fun launch(intent: Intent): ActivityScenario<LinkActivity> =
        ActivityScenario.launch(intent.setClass(context, LinkActivity::class.java))

    @Test
    fun paymentLinkGoesStraightToTelegram() {
        Preferences(context).askBeforePaying = false
        launch(Intent(Intent.ACTION_VIEW, Uri.parse(link))).use { scenario ->
            intended(allOf(hasAction(Intent.ACTION_VIEW), hasData(telegram)))
            assertEquals(Lifecycle.State.DESTROYED, scenario.state)
        }
    }

    @Test
    fun sharedTextGoesToTelegram() {
        Preferences(context).askBeforePaying = false
        val share = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "Оплатите заказ: $link.")
        launch(share).use {
            intended(allOf(hasAction(Intent.ACTION_VIEW), hasData(telegram)))
        }
    }

    @Test
    fun askBeforePayingShowsTheSheetFirst() {
        Preferences(context).askBeforePaying = true
        launch(Intent(Intent.ACTION_VIEW, Uri.parse(link))).use { scenario ->
            compose.onNodeWithText(context.getString(R.string.link_pay_title)).assertIsDisplayed()
            assertEquals(Lifecycle.State.RESUMED, scenario.state)
            compose.onNodeWithText(context.getString(R.string.action_pay)).performClick()
            compose.waitForIdle()
            intended(allOf(hasAction(Intent.ACTION_VIEW), hasData(telegram)))
        }
    }

    @Test
    fun subscriptionLinkIsNotPaid() {
        launch(Intent(Intent.ACTION_VIEW, Uri.parse("https://sub.nspk.ru/$id"))).use {
            compose.onNodeWithText(context.getString(R.string.link_subscription_title)).assertIsDisplayed()
        }
    }
}
