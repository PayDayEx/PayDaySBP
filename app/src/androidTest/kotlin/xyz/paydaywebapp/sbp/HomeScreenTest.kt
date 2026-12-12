package xyz.paydaywebapp.sbp

import android.os.SystemClock
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val activity get() = compose.activity

    private val tbank = "bank100000000004"

    private fun reset() {
        Preferences(activity).apply {
            askBeforePaying = false
            bankLinks = false
            banks = emptySet()
        }
        BankLinks.sync(activity)
    }

    private fun eventually(check: () -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (!check()) {
            assertTrue(SystemClock.uptimeMillis() < deadline)
            SystemClock.sleep(50)
        }
    }

    @Before
    fun setUp() {
        reset()
        compose.activityRule.scenario.recreate()
    }

    @After
    fun tearDown() {
        reset()
    }

    @Test
    fun showsAppStatusAndSteps() {
        compose.onNodeWithText(activity.getString(R.string.app_name)).assertIsDisplayed()
        val status = when (LinkStatus.of(activity)) {
            LinkHandling.Enabled -> R.string.status_enabled_title
            is LinkHandling.Disabled -> R.string.status_disabled_title
            is LinkHandling.Taken -> R.string.status_taken_title
            LinkHandling.Ask -> R.string.status_ask_title
        }
        compose.onNodeWithText(activity.getString(status)).assertIsDisplayed()
        compose.onNodeWithContentDescription(activity.getString(R.string.action_help)).performClick()
        compose.onNodeWithText(activity.getString(R.string.help_title)).assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.action_ok)).performClick()
        compose.onNodeWithText(activity.getString(R.string.version, BuildConfig.VERSION_NAME)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun askSwitchIsSaved() {
        val card = compose.onNodeWithText(activity.getString(R.string.ask_title)).performScrollTo()
        card.assertIsOff().performClick()
        compose.waitForIdle()
        card.assertIsOn()
        assertTrue(Preferences(activity).askBeforePaying)
        card.performClick()
        compose.waitForIdle()
        assertFalse(Preferences(activity).askBeforePaying)
    }

    @Test
    fun bankLinksNeedTheSwitchAndAChosenBank() {
        val switch = compose.onNodeWithText(activity.getString(R.string.bank_links_title)).performScrollTo()
        switch.assertIsOff()
        assertFalse(BankLinks.isEnabled(activity, tbank))
        switch.performClick()
        compose.onNodeWithText(activity.getString(R.string.banks_title)).assertIsDisplayed()
        assertTrue(Preferences(activity).bankLinks)
        compose.onNode(hasSetTextAction()).performTextInput("т-банк")
        compose.onNodeWithText("Т-Банк").assertIsOff().performClick()
        compose.onNodeWithText("Т-Банк").assertIsOn()
        assertEquals(setOf(tbank), Preferences(activity).banks)
        eventually { BankLinks.isEnabled(activity, tbank) }
        compose.onNodeWithText(activity.getString(R.string.action_done)).performClick()
        compose.onNodeWithText("Т-Банк").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(activity.getString(R.string.bank_links_banks)).performClick()
        compose.onNodeWithText(activity.getString(R.string.banks_title)).assertIsDisplayed()
        compose.onNodeWithContentDescription(activity.getString(R.string.action_back)).performClick()
        compose.onNodeWithText(activity.getString(R.string.bank_links_title)).performScrollTo().assertIsOn().performClick()
        assertFalse(Preferences(activity).bankLinks)
        eventually { !BankLinks.isEnabled(activity, tbank) }
    }
}
