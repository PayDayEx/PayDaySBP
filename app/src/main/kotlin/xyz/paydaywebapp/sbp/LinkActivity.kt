package xyz.paydaywebapp.sbp

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import xyz.paydaywebapp.sbp.ui.LinkSheet
import xyz.paydaywebapp.sbp.ui.LinkState
import xyz.paydaywebapp.sbp.ui.PayDayTheme

class LinkActivity : ComponentActivity() {

    private var state by mutableStateOf<LinkState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val check = LinkIntents.read(intent) { BankLinks.allowed(this, it) }
        if (check == LinkCheck.Unsupported && LinkIntents.fromBank(intent)) BankLinks.syncLater(this)
        if (savedInstanceState == null && check is LinkCheck.Payment && !Preferences(this).askBeforePaying) {
            if (handOff(check.payment) != Handoff.Failed) {
                finish()
                return
            }
            state = LinkState.Failed(check.payment)
        }
        if (state == null) state = initialState(check)
        enableEdgeToEdge()
        setContent {
            PayDayTheme {
                state?.let {
                    LinkSheet(
                        state = it,
                        botName = TelegramLinks.default.botName,
                        onPay = ::pay,
                        onElsewhere = ::elsewhere,
                        onCopy = ::copy,
                        onDismiss = ::finish,
                    )
                }
            }
        }
    }

    private fun initialState(check: LinkCheck): LinkState = when (check) {
        is LinkCheck.Payment -> LinkState.Confirm(check.payment)
        is LinkCheck.Subscription -> LinkState.Subscription(check.link)
        LinkCheck.Unsupported -> LinkState.Unsupported(LinkIntents.forwardable(intent))
    }

    private fun pay(payment: SbpPayment) {
        if (handOff(payment) == Handoff.Failed) state = LinkState.Failed(payment) else finish()
    }

    private fun elsewhere(link: String) {
        if (openElsewhere(link)) finish()
    }

    private fun copy(payment: SbpPayment) {
        val link = TelegramLinks.default.web(payment.startPayload)
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), link))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }
}
