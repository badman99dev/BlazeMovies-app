package com.movie.app.best.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.settings.ModerationSettings
import com.movie.app.best.data.settings.UnblurSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafetyOptionsScreen(
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    var moderationEnabled by remember { mutableStateOf(ModerationSettings.isEnabled(context)) }
    var moderationMode by remember { mutableStateOf(ModerationSettings.getMode(context)) }
    var unblurEnabled by remember { mutableStateOf(UnblurSettings.isEnabled(context)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "Child Safety & Filters",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 20.sp,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Content moderation, blur & unblur controls",
                        color = Color.White.copy(alpha = 0.45f),
                        fontSize = 11.sp
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Black),
            windowInsets = WindowInsets.statusBars
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 24.dp)
        ) {
            SettingsSectionHeader(title = "Content Moderation")

            SettingsGroupCard {
                SafetyToggleRow(
                    icon = Icons.Default.Security,
                    gradient = listOf(
                        Color(0xFFE50914).copy(alpha = 0.30f),
                        Color(0xFF8B0000).copy(alpha = 0.15f)
                    ),
                    tint = Color(0xFFFF4D5E),
                    title = "Content Moderation Filter",
                    subtitle = if (!moderationEnabled) {
                        "Off — Show all content uncensored"
                    } else if (moderationMode == ModerationSettings.MODE_BLUR) {
                        "Blur inappropriate scenes & posters"
                    } else {
                        "Hide sexual & inappropriate titles"
                    },
                    checked = moderationEnabled,
                    onCheckedChange = {
                        moderationEnabled = it
                        ModerationSettings.setEnabled(context, it)
                    }
                )

                if (moderationEnabled) {
                    Spacer(Modifier.height(12.dp))
                    SlidingSegmentedControl(
                        items = listOf(
                            "Blur (Recommended)" to ModerationSettings.MODE_BLUR,
                            "Hide Completely" to ModerationSettings.MODE_HIDE
                        ),
                        selectedItem = moderationMode,
                        onItemSelected = { mode ->
                            moderationMode = mode
                            ModerationSettings.setMode(context, mode)
                        }
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            SettingsSectionHeader(title = "Unblur")

            SettingsGroupCard {
                SafetyToggleRow(
                    icon = Icons.Default.Visibility,
                    gradient = listOf(
                        Color(0xFF22C55E).copy(alpha = 0.30f),
                        Color(0xFF15803D).copy(alpha = 0.15f)
                    ),
                    tint = Color(0xFF4ADE80),
                    title = "Enable Unblur",
                    subtitle = if (unblurEnabled) {
                        "Long-press any blurred image to reveal it"
                    } else {
                        "Allow long-press to reveal blurred images"
                    },
                    checked = unblurEnabled,
                    onCheckedChange = {
                        unblurEnabled = it
                        UnblurSettings.setEnabled(context, it)
                    }
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = "When enabled, long-press a blurred poster or image to unblur it. On list and grid pages a long-press opens a quick sheet with Unblur and Save-in-my-list options. Reveals last only for the current session and reset when the app restarts.",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun SafetyToggleRow(
    icon: ImageVector,
    gradient: List<Color>,
    tint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconBadge(
            icon = icon,
            gradientColors = gradient,
            contentColor = if (enabled) tint else tint.copy(alpha = 0.4f)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f),
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp
            )
            Text(
                subtitle,
                color = if (enabled) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.3f),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
        Spacer(Modifier.width(10.dp))
        MakkhanSwitch(checked = checked, onCheckedChange = { if (enabled) onCheckedChange(it) })
    }
}
