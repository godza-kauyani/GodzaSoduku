package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PreferencesRepository.BooleanPrefKey
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.ui.theme.LocalSudokuColors

@Composable
fun SettingsScreen(
    displayName: String?,
    email: String?,
    preferences: UserPreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onUpdatePreference: (BooleanPrefKey, Boolean) -> Unit,
    onResetStats: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val boardColors = LocalSudokuColors.current
    var showResetDialog by remember { mutableStateOf(false) }

    val safeName = displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "Player"
    val initial = safeName.first().uppercaseChar().toString()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = cs.onBackground,
                )
            }

            // Account Card
            item(key = "account") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_account))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = cs.primaryContainer,
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = initial,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = cs.onPrimaryContainer,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = safeName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!email.isNullOrBlank()) {
                                        Text(
                                            text = email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = boardColors.success,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.settings_synced_label),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = boardColors.success,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(
                                onClick = onSignOut,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_sign_out_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.settings_sign_out))
                            }
                        }
                    }
                }
            }

            // Appearance Card
            item(key = "appearance") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_appearance))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ThemeSegment(
                                icon = Icons.Rounded.BrightnessAuto,
                                label = stringResource(R.string.settings_theme_system),
                                selected = preferences.themeMode == ThemeMode.SYSTEM,
                                onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                                testTag = "theme_option_system",
                                modifier = Modifier.weight(1f),
                            )
                            ThemeSegment(
                                icon = Icons.Rounded.LightMode,
                                label = stringResource(R.string.settings_theme_light),
                                selected = preferences.themeMode == ThemeMode.LIGHT,
                                onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                                testTag = "theme_option_light",
                                modifier = Modifier.weight(1f),
                            )
                            ThemeSegment(
                                icon = Icons.Rounded.DarkMode,
                                label = stringResource(R.string.settings_theme_dark),
                                selected = preferences.themeMode == ThemeMode.DARK,
                                onClick = { onSelectThemeMode(ThemeMode.DARK) },
                                testTag = "theme_option_dark",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Gameplay Assists Card
            item(key = "gameplay") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_gameplay))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_highlight_same),
                                subtitle = stringResource(R.string.settings_pref_highlight_same_sub),
                                checked = preferences.highlightSameDigits,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.HIGHLIGHT_SAME, it) },
                                testTag = "pref_highlight_same",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_highlight_peers),
                                subtitle = stringResource(R.string.settings_pref_highlight_peers_sub),
                                checked = preferences.highlightPeers,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.HIGHLIGHT_PEERS, it) },
                                testTag = "pref_highlight_peers",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_auto_notes),
                                subtitle = stringResource(R.string.settings_pref_auto_notes_sub),
                                checked = preferences.autoRemoveNotes,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.AUTO_REMOVE_NOTES, it) },
                                testTag = "pref_auto_notes",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_conflicts),
                                subtitle = stringResource(R.string.settings_pref_conflicts_sub),
                                checked = preferences.showConflicts,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.SHOW_CONFLICTS, it) },
                                testTag = "pref_show_conflicts",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_check_solution),
                                subtitle = stringResource(R.string.settings_pref_check_solution_sub),
                                checked = preferences.checkAgainstSolution,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.CHECK_SOLUTION, it) },
                                testTag = "pref_check_solution",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_mistake_limit),
                                subtitle = stringResource(R.string.settings_pref_mistake_limit_sub),
                                checked = preferences.mistakeLimitEnabled,
                                enabled = preferences.checkAgainstSolution,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.MISTAKE_LIMIT, it) },
                                testTag = "pref_mistake_limit",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_show_timer),
                                subtitle = stringResource(R.string.settings_pref_show_timer_sub),
                                checked = preferences.showTimer,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.SHOW_TIMER, it) },
                                testTag = "pref_show_timer",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_hide_completed),
                                subtitle = stringResource(R.string.settings_pref_hide_completed_sub),
                                checked = preferences.hideCompletedDigits,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.HIDE_COMPLETED, it) },
                                testTag = "pref_hide_completed",
                            )
                            SettingsDivider()
                            PreferenceSwitchRow(
                                title = stringResource(R.string.settings_pref_haptics),
                                subtitle = stringResource(R.string.settings_pref_haptics_sub),
                                checked = preferences.hapticsEnabled,
                                onCheckedChange = { onUpdatePreference(BooleanPrefKey.HAPTICS, it) },
                                testTag = "pref_haptics",
                            )
                        }
                    }
                }
            }

            // Data Card
            item(key = "data") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel(stringResource(R.string.settings_section_data))
                    Surface(
                        onClick = { showResetDialog = true },
                        shape = RoundedCornerShape(20.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_stats_row"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = cs.error,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_reset_stats),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.error,
                                )
                                Text(
                                    text = stringResource(R.string.settings_reset_stats_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bottom_pad") {
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_title)) },
            text = { Text(stringResource(R.string.settings_reset_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        onResetStats()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.error,
                        contentColor = cs.onError,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("settings_reset_confirm_button"),
                ) {
                    Text(stringResource(R.string.settings_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(R.string.common_cancel))
                }
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun ThemeSegment(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val bg by animateColorAsState(
        targetValue = if (selected) cs.primary else cs.surface,
        animationSpec = tween(160),
        label = "themeSegBg",
    )
    val fg by animateColorAsState(
        targetValue = if (selected) cs.onPrimary else cs.onSurfaceVariant,
        animationSpec = tween(160),
        label = "themeSegFg",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = fg,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    enabled: Boolean = true,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) },
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = null,
        )
    }
}
