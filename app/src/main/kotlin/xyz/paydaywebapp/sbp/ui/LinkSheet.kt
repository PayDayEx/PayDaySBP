package xyz.paydaywebapp.sbp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xyz.paydaywebapp.sbp.Money
import xyz.paydaywebapp.sbp.R
import xyz.paydaywebapp.sbp.SbpPayment

sealed interface LinkState {
    data class Confirm(val payment: SbpPayment) : LinkState
    data class Failed(val payment: SbpPayment) : LinkState
    data class Subscription(val link: String) : LinkState
    data class Unsupported(val link: String?) : LinkState
}

@Composable
fun LinkSheet(
    state: LinkState,
    botName: String,
    onPay: (SbpPayment) -> Unit,
    onElsewhere: (String) -> Unit,
    onCopy: (SbpPayment) -> Unit,
    onDismiss: () -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(visible = shown, enter = slideInVertically { it } + fadeIn()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Column(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    when (state) {
                        is LinkState.Confirm -> Confirm(state.payment, botName, onPay, onElsewhere, onDismiss)
                        is LinkState.Failed -> Failed(state.payment, onCopy, onElsewhere, onDismiss)
                        is LinkState.Subscription -> Message(
                            title = stringResource(R.string.link_subscription_title),
                            text = stringResource(R.string.link_subscription_text),
                        ) {
                            Button(onClick = { onElsewhere(state.link) }, modifier = Modifier.fillMaxWidth()) {
                                IconLabel(R.drawable.ic_external, stringResource(R.string.action_open_elsewhere))
                            }
                            CloseButton(onDismiss)
                        }
                        is LinkState.Unsupported -> Message(
                            title = stringResource(R.string.link_unsupported_title),
                            text = stringResource(R.string.link_unsupported_text),
                        ) {
                            state.link?.let { link ->
                                OutlinedButton(onClick = { onElsewhere(link) }, modifier = Modifier.fillMaxWidth()) {
                                    IconLabel(R.drawable.ic_external, stringResource(R.string.action_open_other))
                                }
                            }
                            CloseButton(onDismiss)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.Confirm(
    payment: SbpPayment,
    botName: String,
    onPay: (SbpPayment) -> Unit,
    onElsewhere: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_qr),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(stringResource(R.string.link_pay_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.link_pay_text, botName), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    payment.sumKopecks?.let { sum ->
        Text(
            text = Money.rubles(sum),
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(vertical = 8.dp),
        )
    }
    Spacer(Modifier.height(4.dp))
    Button(onClick = { onPay(payment) }, modifier = Modifier.fillMaxWidth()) {
        IconLabel(R.drawable.ic_pay, stringResource(R.string.action_pay))
    }
    OutlinedButton(onClick = { onElsewhere(payment.link) }, modifier = Modifier.fillMaxWidth()) {
        IconLabel(R.drawable.ic_external, stringResource(R.string.action_open_elsewhere))
    }
    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.action_cancel))
    }
}

@Composable
private fun ColumnScope.Failed(
    payment: SbpPayment,
    onCopy: (SbpPayment) -> Unit,
    onElsewhere: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Message(title = stringResource(R.string.link_failed_title), text = stringResource(R.string.link_failed_text)) {
        Button(onClick = { onCopy(payment) }, modifier = Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_copy, stringResource(R.string.action_copy_bot_link))
        }
        OutlinedButton(onClick = { onElsewhere(payment.link) }, modifier = Modifier.fillMaxWidth()) {
            IconLabel(R.drawable.ic_external, stringResource(R.string.action_open_elsewhere))
        }
        CloseButton(onDismiss)
    }
}

@Composable
private fun ColumnScope.Message(title: String, text: String, actions: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(4.dp))
    actions()
}

@Composable
private fun ColumnScope.CloseButton(onDismiss: () -> Unit) {
    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.action_close))
    }
}

@Preview
@Composable
private fun ConfirmPreview() {
    PayDayTheme {
        LinkSheet(
            state = LinkState.Confirm(SbpPayment("AD10006M8KH1Q8B3PB9ASM1U5JB9BG3O", 125000, "https://qr.nspk.ru/AD10006M8KH1Q8B3PB9ASM1U5JB9BG3O")),
            botName = "@PayDay_Exbot",
            onPay = {},
            onElsewhere = {},
            onCopy = {},
            onDismiss = {},
        )
    }
}
