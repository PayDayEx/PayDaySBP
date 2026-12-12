package xyz.paydaywebapp.sbp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xyz.paydaywebapp.sbp.ui.BankPickerScreen
import xyz.paydaywebapp.sbp.ui.HomeScreen
import xyz.paydaywebapp.sbp.ui.PayDayTheme

class MainActivity : ComponentActivity() {

    private val preferences by lazy { Preferences(this) }
    private var handling by mutableStateOf<LinkHandling>(LinkHandling.Ask)
    private var askBeforePaying by mutableStateOf(false)
    private var bankLinks by mutableStateOf(false)
    private var selectedBanks by mutableStateOf(emptySet<String>())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        askBeforePaying = preferences.askBeforePaying
        bankLinks = preferences.bankLinks
        selectedBanks = BankLinks.selected(preferences)
        handling = LinkStatus.of(this)
        BankLinks.syncLater(this)
        setContent {
            PayDayTheme {
                var choosing by rememberSaveable { mutableStateOf(false) }
                val homeScroll = rememberScrollState()
                if (choosing) {
                    BackHandler { choosing = false }
                    val installed by produceState(emptySet<String>()) {
                        value = withContext(Dispatchers.IO) { BankLinks.installed(applicationContext) }
                    }
                    BankPickerScreen(
                        banks = BankLinks.banks,
                        selected = selectedBanks,
                        installed = installed,
                        onToggle = ::toggleBank,
                        onBack = { choosing = false },
                    )
                } else {
                    HomeScreen(
                        handling = handling,
                        botName = TelegramLinks.default.botName,
                        version = BuildConfig.VERSION_NAME,
                        askBeforePaying = askBeforePaying,
                        onAskChange = ::updateAsk,
                        bankLinks = bankLinks,
                        bankNames = BankLinks.banks.filter { it.schema in selectedBanks }.map { it.name },
                        onBankLinksChange = { enabled ->
                            updateBankLinks(enabled)
                            if (enabled && selectedBanks.isEmpty()) choosing = true
                        },
                        onChooseBanks = { choosing = true },
                        onOpenSettings = { openLinkSettings() },
                        onOpenAppSettings = { openAppDetails(it) },
                        onOpenBot = { openBot() },
                        scroll = homeScroll,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handling = LinkStatus.of(this)
    }

    private fun updateAsk(value: Boolean) {
        askBeforePaying = value
        preferences.askBeforePaying = value
    }

    private fun updateBankLinks(value: Boolean) {
        bankLinks = value
        preferences.bankLinks = value
        BankLinks.syncLater(this)
    }

    private fun toggleBank(schema: String, checked: Boolean) {
        selectedBanks = if (checked) selectedBanks + schema else selectedBanks - schema
        preferences.banks = selectedBanks
        BankLinks.syncLater(this)
    }
}
