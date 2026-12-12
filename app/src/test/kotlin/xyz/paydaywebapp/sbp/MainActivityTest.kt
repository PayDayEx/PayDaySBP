package xyz.paydaywebapp.sbp

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

@RunWith(AndroidJUnit4::class)
@ConscryptMode(ConscryptMode.Mode.OFF)
class MainActivityTest {

    @Test
    @Config(sdk = [28, 35])
    fun startsOnOldAndNewAndroid() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        assertFalse(activity.isFinishing)
    }

    @Test
    @Config(sdk = [28])
    fun ownLinkHandlerCountsAsEnabledBeforeAndroid12() {
        val app: Application = ApplicationProvider.getApplicationContext()
        assertEquals(LinkHandling.Enabled, LinkStatus.of(app))
    }
}
