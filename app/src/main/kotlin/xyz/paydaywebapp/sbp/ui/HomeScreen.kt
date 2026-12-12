package xyz.paydaywebapp.sbp.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import xyz.paydaywebapp.sbp.LinkHandling
import xyz.paydaywebapp.sbp.R

@Composable
fun HomeScreen(
    handling: LinkHandling,
    botName: String,
    version: String,
    askBeforePaying: Boolean,
    onAskChange: (Boolean) -> Unit,
    bankLinks: Boolean,
    bankNames: List<String>,
    onBankLinksChange: (Boolean) -> Unit,
    onChooseBanks: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onOpenBot: () -> Unit,
    scroll: ScrollState = rememberScrollState(),
) {
    var help by rememberSaveable { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Header(onHelp = { help = true })
            StatusCard(handling, botName, onOpenSettings, onOpenAppSettings)
            SettingsGroup {
                SwitchRow(stringResource(R.string.ask_title), stringResource(R.string.ask_text), askBeforePaying, onAskChange)
                GroupDivider()
                SwitchRow(stringResource(R.string.bank_links_title), stringResource(R.string.bank_links_text), bankLinks, onBankLinksChange)
                AnimatedVisibility(
                    visible = bankLinks,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    Column {
                        GroupDivider()
                        NavRow(
                            title = stringResource(R.string.bank_links_banks),
                            value = if (bankNames.isEmpty()) stringResource(R.string.bank_links_none) else bankNames.joinToString(", "),
                            valueColor = if (bankNames.isEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onChooseBanks,
                        )
                    }
                }
            }
            OutlinedButton(onClick = onOpenBot, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_bot, stringResource(R.string.action_open_bot))
            }
            Text(
                text = stringResource(R.string.version, version),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
    if (help) HelpDialog(botName) { help = false }
}

@Composable
private fun Header(onHelp: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
        Image(painterResource(R.drawable.ic_logo), contentDescription = null, modifier = Modifier.size(48.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onHelp) {
            Icon(
                painter = painterResource(R.drawable.ic_help),
                contentDescription = stringResource(R.string.action_help),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusCard(
    handling: LinkHandling,
    botName: String,
    onOpenSettings: () -> Unit,
    onOpenAppSettings: (String) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    when (handling) {
        LinkHandling.Enabled -> SectionCard(container = colors.tertiaryContainer) {
            CardTitle(R.drawable.ic_check_circle, stringResource(R.string.status_enabled_title), colors.onTertiaryContainer)
            Text(stringResource(R.string.status_enabled_text, botName), style = MaterialTheme.typography.bodyMedium)
        }
        LinkHandling.Ask -> SectionCard(container = colors.tertiaryContainer) {
            CardTitle(R.drawable.ic_check_circle, stringResource(R.string.status_ask_title), colors.onTertiaryContainer)
            Text(stringResource(R.string.status_ask_text), style = MaterialTheme.typography.bodyMedium)
        }
        is LinkHandling.Disabled -> SectionCard(container = colors.primaryContainer) {
            CardTitle(R.drawable.ic_link, stringResource(R.string.status_disabled_title), colors.onPrimaryContainer)
            NumberedSteps(listOf(stringResource(R.string.step_settings_1), stringResource(R.string.step_settings_2)))
            Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_settings, stringResource(R.string.action_open_settings))
            }
        }
        is LinkHandling.Taken -> SectionCard(container = colors.primaryContainer) {
            CardTitle(R.drawable.ic_link, stringResource(R.string.status_taken_title, handling.handler), colors.onPrimaryContainer)
            Text(stringResource(R.string.status_taken_text), style = MaterialTheme.typography.bodyMedium)
            Button(onClick = { onOpenAppSettings(handling.packageName) }, modifier = Modifier.fillMaxWidth()) {
                IconLabel(R.drawable.ic_settings, stringResource(R.string.action_open_app_settings, handling.handler))
            }
        }
    }
}

@Composable
private fun HelpDialog(botName: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_ok)) } },
        title = { Text(stringResource(R.string.help_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NumberedSteps(
                    listOf(
                        stringResource(R.string.help_1),
                        stringResource(R.string.help_2, botName),
                        stringResource(R.string.help_3),
                    ),
                )
                Text(stringResource(R.string.help_share), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.help_banks), style = MaterialTheme.typography.bodyMedium)
            }
        },
    )
}

@Preview(showBackground = true, heightDp = 900)
@Composable
private fun HomePreview() {
    PayDayTheme {
        HomeScreen(
            handling = LinkHandling.Disabled(null),
            botName = "@PayDay_Exbot",
            version = "1.0.0",
            askBeforePaying = false,
            onAskChange = {},
            bankLinks = true,
            bankNames = listOf("Т-Банк"),
            onBankLinksChange = {},
            onChooseBanks = {},
            onOpenSettings = {},
            onOpenAppSettings = {},
            onOpenBot = {},
        )
    }
}
