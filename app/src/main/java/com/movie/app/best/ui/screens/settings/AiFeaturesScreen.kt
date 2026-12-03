package com.movie.app.best.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.movie.app.best.data.settings.AiSettings
import com.movie.app.best.data.translate.SerpTranslator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

private val Slate = Color.White.copy(alpha = 0.55f)

@HiltViewModel
class AiFeaturesViewModel @Inject constructor(
    private val translator: SerpTranslator
) : ViewModel() {
    suspend fun validateKey(key: String): Boolean = translator.validateKey(key)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiFeaturesScreen(
    onBackClick: () -> Unit = {},
    onOpenApiKeyPage: () -> Unit = {},
    viewModel: AiFeaturesViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    var aiEnabled by remember { mutableStateOf(AiSettings.isAiEnabled(context)) }
    var showTranslate by remember { mutableStateOf(AiSettings.isShowPgTranslate(context)) }
    var tone by remember { mutableStateOf(AiSettings.getTone(context)) }
    var lang by remember { mutableStateOf(AiSettings.getTargetLang(context)) }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showPlotMsg by remember { mutableStateOf(false) }
    var showSavedToast by remember { mutableStateOf(false) }

    if (showKeyDialog) {
        ApiKeyDialog(
            existingKey = AiSettings.getApiKey(context),
            onDismiss = { showKeyDialog = false },
            onOpenApiKeyPage = onOpenApiKeyPage,
            validate = viewModel::validateKey,
            onSaved = {
                showKeyDialog = false
                aiEnabled = true
                showSavedToast = true
            }
        )
    }

    if (showPlotMsg) {
        AlertDialog(
            onDismissRequest = { showPlotMsg = false },
            containerColor = Color(0xFF141414),
            title = { Text("Coming Soon", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("Plot translation is not available yet. It will arrive in an upcoming update.", color = Slate, fontSize = 14.sp) },
            confirmButton = { TextButton(onClick = { showPlotMsg = false }) { Text("OK", color = Color(0xFFE50914), fontWeight = FontWeight.Bold) } }
        )
    }

    if (showSavedToast) {
        AlertDialog(
            onDismissRequest = { showSavedToast = false },
            containerColor = Color(0xFF141414),
            title = { Text("Key Saved", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("API key saved successfully. AI features are now enabled.", color = Slate, fontSize = 14.sp) },
            confirmButton = { TextButton(onClick = { showSavedToast = false }) { Text("OK", color = Color(0xFFE50914), fontWeight = FontWeight.Bold) } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("AI Features", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 20.sp, letterSpacing = (-0.3).sp)
                    Text("Translation powered by your own AI key", color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp)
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
            SettingsSectionHeader(title = "AI Engine")

            SettingsGroupCard {
                AiToggleRow(
                    icon = Icons.Default.AutoAwesome,
                    gradient = listOf(Color(0xFFE50914).copy(alpha = 0.30f), Color(0xFF8B0000).copy(alpha = 0.15f)),
                    tint = Color(0xFFFF4D5E),
                    title = "Enable AI Features",
                    subtitle = if (aiEnabled) {
                        val key = AiSettings.getApiKey(context)
                        "Active · key ${maskKey(key)}"
                    } else {
                        "Add your Google AI Studio API key to unlock translation"
                    },
                    checked = aiEnabled,
                    onCheckedChange = { on ->
                        if (on) {
                            if (AiSettings.getApiKey(context).isBlank()) {
                                showKeyDialog = true
                            } else {
                                aiEnabled = true
                                AiSettings.setAiEnabled(context, true)
                            }
                        } else {
                            aiEnabled = false
                            AiSettings.setAiEnabled(context, false)
                        }
                    }
                )

                if (aiEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showKeyDialog = true }
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Change API key", color = Color(0xFFFF5252), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (aiEnabled) {
                Spacer(Modifier.height(18.dp))
                SettingsSectionHeader(title = "AI Translation")

                SettingsGroupCard {
                    AiToggleRow(
                        icon = Icons.Default.Translate,
                        gradient = listOf(Color(0xFF6366F1).copy(alpha = 0.30f), Color(0xFF4338CA).copy(alpha = 0.15f)),
                        tint = Color(0xFF818CF8),
                        title = "Show translate button on Parents Guide",
                        subtitle = "Per-note and \"Translate all\" buttons in the PG Info sheet",
                        checked = showTranslate,
                        onCheckedChange = {
                            showTranslate = it
                            AiSettings.setShowPgTranslate(context, it)
                        }
                    )

                    Spacer(Modifier.height(12.dp))
                    SettingsDivider()
                    Spacer(Modifier.height(12.dp))

                    AiToggleRow(
                        icon = Icons.Default.Translate,
                        gradient = listOf(Color(0xFF06B6D4).copy(alpha = 0.30f), Color(0xFF0E7490).copy(alpha = 0.15f)),
                        tint = Color(0xFF22D3EE),
                        title = "Show plot translate button",
                        subtitle = "Translate the synopsis on detail pages",
                        checked = false,
                        onCheckedChange = { showPlotMsg = true }
                    )

                    Spacer(Modifier.height(16.dp))
                    SettingsDivider()
                    Spacer(Modifier.height(16.dp))

                    Text("TRANSLATION TONE", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Spacer(Modifier.height(8.dp))
                    SlidingSegmentedControl(
                        items = AiSettings.TONES.map { it.second to it.first },
                        selectedItem = tone,
                        onItemSelected = {
                            tone = it
                            AiSettings.setTone(context, it)
                        }
                    )

                    Spacer(Modifier.height(18.dp))

                    Text("TRANSLATE IN LANGUAGE", color = Color(0xFF9CA3AF), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    Spacer(Modifier.height(8.dp))
                    LanguageDropdown(
                        selectedCode = lang,
                        onSelected = {
                            lang = it
                            AiSettings.setTargetLang(context, it)
                        }
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Your API key stays only on this device. We never store it on our servers. Keep a copy safe — clearing app data or reinstalling will require pasting it again.",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
        }
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.05f))
    )
}

@Composable
private fun AiToggleRow(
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
            Text(title, color = if (enabled) Color.White else Color.White.copy(alpha = 0.5f), fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            Text(subtitle, color = if (enabled) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.3f), fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(10.dp))
        MakkhanSwitch(checked = checked, onCheckedChange = { if (enabled) onCheckedChange(it) })
    }
}

@Composable
private fun LanguageDropdown(
    selectedCode: String,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(Color(0xFF141418))
                .border(1.dp, Color(0xFF26262B), RoundedCornerShape(11.dp))
                .clickable { expanded = true }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(AiSettings.languageName(selectedCode), color = Color.White, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            AiSettings.LANGUAGES.forEach { (code, name) ->
                DropdownMenuItem(
                    text = { Text(name, color = Color.White, fontSize = 14.sp) },
                    onClick = {
                        expanded = false
                        onSelected(code)
                    }
                )
            }
        }
    }
}

@Composable
private fun ApiKeyDialog(
    existingKey: String,
    onDismiss: () -> Unit,
    onOpenApiKeyPage: () -> Unit,
    validate: suspend (String) -> Boolean,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var keyText by remember { mutableStateOf(existingKey) }
    var checking by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!checking) onDismiss() },
        containerColor = Color(0xFF141414),
        title = { Text("Enable AI Features", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text("Collect and enter your Google AI Studio API key", color = Slate, fontSize = 13.sp, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it.trim(); error = null },
                    singleLine = true,
                    placeholder = { Text("AIza...", color = Color.White.copy(alpha = 0.35f)) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0E0E11),
                        unfocusedContainerColor = Color(0xFF0E0E11),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color(0xFFE50914),
                        focusedIndicatorColor = Color(0xFFE50914),
                        unfocusedIndicatorColor = Color(0xFF26262B)
                    )
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "You don't have a key? Follow this step →",
                    color = Color(0xFF64B5F6),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable { onOpenApiKeyPage() }
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF59E0B).copy(alpha = 0.10f))
                        .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.30f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Your key stays only on this device. We never store it on our servers. Keep a copy safe — app data clear ya reinstall hone par dobara paste karni padegi.",
                        color = Color(0xFFFFD08A),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
                if (error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(error!!, color = Color(0xFFFF5252), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !checking && keyText.isNotBlank(),
                onClick = {
                    checking = true
                    error = null
                    scope.launch {
                        val ok = validate(keyText)
                        if (ok) {
                            AiSettings.setApiKey(context, keyText)
                            AiSettings.setAiEnabled(context, true)
                            checking = false
                            onSaved()
                        } else {
                            checking = false
                            error = "Invalid key. Please check and try again."
                        }
                    }
                }
            ) {
                if (checking) {
                    CircularProgressIndicator(color = Color(0xFFE50914), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text("Save", color = Color(0xFFE50914), fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !checking) {
                Text("Cancel", color = Color.White.copy(alpha = 0.7f))
            }
        }
    )
}

private fun maskKey(key: String): String {
    val k = key.trim()
    if (k.length <= 8) return "••••"
    return "••••" + k.takeLast(6)
}
