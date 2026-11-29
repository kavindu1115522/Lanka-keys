package com.example.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AiWritingAction
import com.example.ai.GeminiUiState
import com.example.cloud.SavedSnippet
import com.example.cloud.SnippetCategory
import com.example.cloud.SnippetUiState
import com.example.ime.ClipboardAction
import com.example.ime.EmojiCategory
import com.example.ime.KeySpec
import com.example.ime.KeyType
import com.example.ime.KeyboardLanguage
import com.example.ime.KeyboardMode
import com.example.ime.KeyboardSettings
import com.example.ime.ShiftState
import com.example.ime.SinglishEngine
import com.example.ui.theme.EmeraldActive
import com.example.ui.theme.KeyBorderGrey
import com.example.ui.theme.KeyDarkGrey
import com.example.ui.theme.LankaOrange
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

data class ImeStatus(
    val isEnabled: Boolean = false,
    val isDefaultActive: Boolean = false
)

@Composable
fun LankaKeysCompanionScreen(
    imeStatus: ImeStatus,
    settings: KeyboardSettings,
    backgroundBitmap: Bitmap?,
    clipboardItems: List<String>,
    mostUsedEmojis: List<String>,
    userEmail: String?,
    geminiState: GeminiUiState,
    snippetState: SnippetUiState,
    snippetMutationError: String?,
    isSavingSnippet: Boolean,
    onRecordEmojiUsed: (String) -> Unit,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onPickBackgroundPhoto: () -> Unit,
    onRemoveBackgroundPhoto: () -> Unit,
    onCopyText: (String) -> Unit,
    onPasteLatest: () -> String?,
    onClearClipboardHistory: () -> Unit,
    onUpdateSettings: (KeyboardSettings) -> Unit,
    onRunAiAction: (AiWritingAction, String) -> Unit,
    onResetAi: () -> Unit,
    onDismissSnippetError: () -> Unit,
    onSaveSnippet: (String, String, SnippetCategory, () -> Unit) -> Unit,
    onToggleSnippetPin: (SavedSnippet) -> Unit,
    onDeleteSnippet: (String) -> Unit,
    onSignOut: () -> Unit
) {
    var playgroundText by remember { mutableStateOf("") }
    var composingRoman by remember { mutableStateOf("") }
    var lastRenderedSinhala by remember { mutableStateOf("") }
    var previewLanguage by remember(settings.activeLanguage) {
        mutableStateOf(settings.activeLanguage)
    }
    var previewMode by remember { mutableStateOf(KeyboardMode.LETTERS) }
    var previewShift by remember { mutableStateOf(ShiftState.OFF) }
    var activeEmojiCategory by remember { mutableStateOf(EmojiCategory.SMILEYS) }
    var showInAppPreview by remember { mutableStateOf(true) }

    fun commitComposing() {
        composingRoman = ""
        lastRenderedSinhala = ""
    }

    Scaffold(
        containerColor = ObsidianBlack,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBlack)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeaderBanner(
                    imeStatus = imeStatus,
                    userEmail = userEmail,
                    onSignOut = onSignOut
                )

                SetupStepsCard(
                    imeStatus = imeStatus,
                    onOpenImeSettings = onOpenImeSettings,
                    onShowImePicker = onShowImePicker
                )

                TypingPlaygroundCard(
                    text = playgroundText,
                    onTextChange = {
                        commitComposing()
                        playgroundText = it
                    },
                    showInAppPreview = showInAppPreview,
                    onToggleInAppPreview = { showInAppPreview = !showInAppPreview },
                    previewLanguage = previewLanguage,
                    previewMode = previewMode,
                    previewShift = previewShift,
                    settings = settings,
                    backgroundBitmap = backgroundBitmap,
                    mostUsedEmojis = mostUsedEmojis,
                    activeEmojiCategory = activeEmojiCategory,
                    clipboardItems = clipboardItems,
                    onCopyText = onCopyText,
                    onPasteLatest = {
                        commitComposing()
                        val pasted = onPasteLatest()
                        if (!pasted.isNullOrEmpty()) {
                            playgroundText += pasted
                        }
                    },
                    onPreviewKeyPress = { key ->
                        when (key.type) {
                            KeyType.CHARACTER -> {
                                val ch = key.outputText
                                val isAsciiLetter = ch.length == 1 && (ch[0] in 'a'..'z' || ch[0] in 'A'..'Z')
                                if (previewLanguage == KeyboardLanguage.SINHALA &&
                                    previewMode == KeyboardMode.LETTERS &&
                                    isAsciiLetter
                                ) {
                                    val base = if (lastRenderedSinhala.isNotEmpty() && playgroundText.endsWith(lastRenderedSinhala)) {
                                        playgroundText.dropLast(lastRenderedSinhala.length)
                                    } else {
                                        commitComposing()
                                        playgroundText
                                    }
                                    composingRoman += ch
                                    val converted = SinglishEngine.directConvert(composingRoman)
                                    playgroundText = base + converted
                                    lastRenderedSinhala = converted
                                } else {
                                    commitComposing()
                                    playgroundText += ch
                                }
                                if (previewShift == ShiftState.SHIFTED) {
                                    previewShift = ShiftState.OFF
                                }
                            }

                            KeyType.SPACE -> {
                                commitComposing()
                                playgroundText += " "
                            }

                            KeyType.DELETE -> {
                                if (previewLanguage == KeyboardLanguage.SINHALA && composingRoman.isNotEmpty()) {
                                    val base = if (lastRenderedSinhala.isNotEmpty() && playgroundText.endsWith(lastRenderedSinhala)) {
                                        playgroundText.dropLast(lastRenderedSinhala.length)
                                    } else {
                                        playgroundText
                                    }
                                    composingRoman = composingRoman.dropLast(1)
                                    if (composingRoman.isNotEmpty()) {
                                        val converted = SinglishEngine.directConvert(composingRoman)
                                        playgroundText = base + converted
                                        lastRenderedSinhala = converted
                                    } else {
                                        playgroundText = base
                                        lastRenderedSinhala = ""
                                    }
                                } else {
                                    commitComposing()
                                    playgroundText = dropLastCodePoint(playgroundText)
                                }
                            }

                            KeyType.SHIFT -> {
                                previewShift = if (previewShift == ShiftState.OFF) {
                                    ShiftState.SHIFTED
                                } else {
                                    ShiftState.OFF
                                }
                            }

                            KeyType.LANGUAGE_SWITCH -> {
                                commitComposing()
                                previewLanguage = if (previewLanguage == KeyboardLanguage.ENGLISH) {
                                    KeyboardLanguage.SINHALA
                                } else {
                                    KeyboardLanguage.ENGLISH
                                }
                                if (previewMode != KeyboardMode.EMOJI &&
                                    previewMode != KeyboardMode.CLIPBOARD
                                ) {
                                    previewMode = KeyboardMode.LETTERS
                                }
                                previewShift = ShiftState.OFF
                                onUpdateSettings(settings.copy(activeLanguage = previewLanguage))
                            }

                            KeyType.EMOJI -> {
                                commitComposing()
                                previewMode = if (previewMode == KeyboardMode.EMOJI) {
                                    KeyboardMode.LETTERS
                                } else {
                                    KeyboardMode.EMOJI
                                }
                            }

                            KeyType.BACK_TO_KEYBOARD -> {
                                previewMode = KeyboardMode.LETTERS
                                previewShift = ShiftState.OFF
                            }

                            KeyType.SYMBOLS -> {
                                commitComposing()
                                previewMode = when (previewMode) {
                                    KeyboardMode.LETTERS -> KeyboardMode.SYMBOLS_PRIMARY
                                    KeyboardMode.SYMBOLS_PRIMARY -> {
                                        if (key.primaryLabel == "=\\<") KeyboardMode.SYMBOLS_SECONDARY
                                        else KeyboardMode.LETTERS
                                    }
                                    KeyboardMode.SYMBOLS_SECONDARY -> {
                                        if (key.primaryLabel == "?123") KeyboardMode.SYMBOLS_PRIMARY
                                        else KeyboardMode.LETTERS
                                    }
                                    else -> KeyboardMode.LETTERS
                                }
                                previewShift = ShiftState.OFF
                            }

                            KeyType.ENTER -> {
                                commitComposing()
                                playgroundText += "\n"
                            }
                        }
                    },
                    onMostUsedEmojiClick = { emoji ->
                        commitComposing()
                        playgroundText += emoji
                        onRecordEmojiUsed(emoji)
                    },
                    onEmojiCategorySelected = { activeEmojiCategory = it },
                    onEmojiClick = { emoji ->
                        commitComposing()
                        playgroundText += emoji
                        onRecordEmojiUsed(emoji)
                    },
                    onToggleClipboardMode = {
                        commitComposing()
                        previewMode = if (previewMode == KeyboardMode.CLIPBOARD) {
                            KeyboardMode.LETTERS
                        } else {
                            KeyboardMode.CLIPBOARD
                        }
                    },
                    onClipboardAction = { action ->
                        commitComposing()
                        when (action) {
                            ClipboardAction.COPY -> {
                                if (playgroundText.isNotEmpty()) onCopyText(playgroundText)
                            }
                            ClipboardAction.PASTE -> {
                                val pasted = onPasteLatest()
                                if (!pasted.isNullOrEmpty()) playgroundText += pasted
                            }
                            ClipboardAction.CUT -> {
                                if (playgroundText.isNotEmpty()) {
                                    onCopyText(playgroundText)
                                    playgroundText = ""
                                }
                            }
                            ClipboardAction.SELECT_ALL -> Unit
                            ClipboardAction.CLEAR_HISTORY -> onClearClipboardHistory()
                        }
                    },
                    onClipboardItemClick = { clip ->
                        commitComposing()
                        playgroundText += clip
                    }
                )

                GeminiAssistantCard(
                    playgroundText = playgroundText,
                    geminiState = geminiState,
                    onRunAction = onRunAiAction,
                    onReset = onResetAi,
                    onInsertResult = { resultText ->
                        commitComposing()
                        playgroundText = if (playgroundText.isBlank()) {
                            resultText
                        } else {
                            "$playgroundText\n$resultText"
                        }
                    },
                    onCopyResult = onCopyText,
                    onSaveResultAsSnippet = { resultText ->
                        val title = resultText.lineSequence().firstOrNull().orEmpty()
                            .take(40)
                            .ifBlank { "Gemini Draft" }
                        onSaveSnippet(title, resultText, SnippetCategory.AI_DRAFT) {}
                    }
                )

                CloudSnippetsCard(
                    playgroundText = playgroundText,
                    snippetState = snippetState,
                    mutationError = snippetMutationError,
                    isSaving = isSavingSnippet,
                    onDismissError = onDismissSnippetError,
                    onSaveSnippet = onSaveSnippet,
                    onTogglePin = onToggleSnippetPin,
                    onDeleteSnippet = onDeleteSnippet,
                    onInsertSnippet = { content ->
                        commitComposing()
                        playgroundText = if (playgroundText.isBlank()) content else "$playgroundText $content"
                    },
                    onCopySnippet = onCopyText
                )

                BackgroundPhotoCard(
                    settings = settings,
                    onPickBackgroundPhoto = onPickBackgroundPhoto,
                    onRemoveBackgroundPhoto = onRemoveBackgroundPhoto,
                    onDimAlphaChange = { alpha ->
                        onUpdateSettings(settings.copy(backgroundDimAlpha = alpha))
                    }
                )

                PreferencesCard(
                    settings = settings,
                    onUpdateSettings = onUpdateSettings
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private fun dropLastCodePoint(text: String): String {
    if (text.isEmpty()) return ""
    val lastCodePoint = Character.codePointBefore(text, text.length)
    val charCount = Character.charCount(lastCodePoint)
    return text.dropLast(charCount)
}

@Composable
private fun HeaderBanner(
    imeStatus: ImeStatus,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = KeyDarkGrey,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, LankaOrange),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "අ",
                            color = LankaOrange,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column {
                    Text(
                        text = "LankaKeys",
                        style = MaterialTheme.typography.headlineLarge,
                        color = PureWhite
                    )
                    Text(
                        text = "Singlish • English • Gemini AI",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSilver
                    )
                }
            }

            val (badgeText, badgeColor) = when {
                imeStatus.isDefaultActive -> "ACTIVE" to EmeraldActive
                imeStatus.isEnabled -> "ENABLED" to LankaOrange
                else -> "SETUP" to MutedSilver
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = KeyDarkGrey,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f)),
                    modifier = Modifier.testTag("ime_status_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(badgeColor)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        tint = MutedSilver
                    )
                }
            }
        }

        if (!userEmail.isNullOrBlank()) {
            Text(
                text = "Signed in as $userEmail",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver
            )
        }
    }
}

@Composable
private fun SetupStepsCard(
    imeStatus: ImeStatus,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit
) {
    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Keyboard,
                    contentDescription = null,
                    tint = LankaOrange,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "System Keyboard Setup",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenImeSettings,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (imeStatus.isEnabled) ObsidianBlack else LankaOrange,
                        contentColor = PureWhite
                    ),
                    border = if (imeStatus.isEnabled) BorderStroke(1.dp, EmeraldActive) else null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("enable_ime_button")
                ) {
                    Icon(
                        imageVector = if (imeStatus.isEnabled) Icons.Default.CheckCircle else Icons.Default.Settings,
                        contentDescription = null,
                        tint = if (imeStatus.isEnabled) EmeraldActive else PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (imeStatus.isEnabled) "1. Enabled" else "1. Enable",
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onShowImePicker,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (imeStatus.isDefaultActive) ObsidianBlack else LankaOrange,
                        contentColor = PureWhite
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (imeStatus.isDefaultActive) EmeraldActive else LankaOrange
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("select_ime_button")
                ) {
                    Icon(
                        imageVector = if (imeStatus.isDefaultActive) Icons.Default.CheckCircle else Icons.Default.Language,
                        contentDescription = null,
                        tint = if (imeStatus.isDefaultActive) EmeraldActive else PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (imeStatus.isDefaultActive) "2. Active" else "2. Select",
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun TypingPlaygroundCard(
    text: String,
    onTextChange: (String) -> Unit,
    showInAppPreview: Boolean,
    onToggleInAppPreview: () -> Unit,
    previewLanguage: KeyboardLanguage,
    previewMode: KeyboardMode,
    previewShift: ShiftState,
    settings: KeyboardSettings,
    backgroundBitmap: Bitmap?,
    mostUsedEmojis: List<String>,
    activeEmojiCategory: EmojiCategory,
    clipboardItems: List<String>,
    onCopyText: (String) -> Unit,
    onPasteLatest: () -> Unit,
    onPreviewKeyPress: (KeySpec) -> Unit,
    onMostUsedEmojiClick: (String) -> Unit,
    onEmojiCategorySelected: (EmojiCategory) -> Unit,
    onEmojiClick: (String) -> Unit,
    onToggleClipboardMode: () -> Unit,
    onClipboardAction: (ClipboardAction) -> Unit,
    onClipboardItemClick: (String) -> Unit
) {
    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Singlish & English Pad",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, KeyBorderGrey),
                        modifier = Modifier
                            .clickable(enabled = text.isNotEmpty()) { onCopyText(text) }
                            .testTag("playground_copy_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy text",
                                tint = if (text.isNotEmpty()) PureWhite else MutedSilver,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Copy",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (text.isNotEmpty()) PureWhite else MutedSilver
                            )
                        }
                    }

                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, KeyBorderGrey),
                        modifier = Modifier
                            .clickable(onClick = onPasteLatest)
                            .testTag("playground_paste_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste text",
                                tint = LankaOrange,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Paste",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite
                            )
                        }
                    }

                    Surface(
                        color = ObsidianBlack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (showInAppPreview) LankaOrange else KeyBorderGrey),
                        modifier = Modifier
                            .clickable(onClick = onToggleInAppPreview)
                            .testTag("toggle_preview_keyboard")
                    ) {
                        Text(
                            text = if (showInAppPreview) "Hide" else "Show",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (showInAppPreview) LankaOrange else MutedSilver,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = {
                    Text(
                        text = "Type k for ක, or tap EN for English & 😊...",
                        color = MutedSilver,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                trailingIcon = {
                    if (text.isNotEmpty()) {
                        IconButton(
                            onClick = { onTextChange("") },
                            modifier = Modifier.testTag("clear_playground_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear text",
                                tint = MutedSilver
                            )
                        }
                    }
                },
                minLines = 2,
                maxLines = 4,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = ObsidianBlack,
                    unfocusedContainerColor = ObsidianBlack,
                    focusedBorderColor = LankaOrange,
                    unfocusedBorderColor = KeyBorderGrey,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite,
                    cursorColor = LankaOrange
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("typing_playground_input")
            )

            AnimatedVisibility(visible = showInAppPreview) {
                InteractivePreviewKeyboard(
                    language = previewLanguage,
                    mode = previewMode,
                    shiftState = previewShift,
                    settings = settings,
                    backgroundBitmap = backgroundBitmap,
                    mostUsedEmojis = mostUsedEmojis,
                    activeEmojiCategory = activeEmojiCategory,
                    clipboardItems = clipboardItems,
                    onKeyPress = onPreviewKeyPress,
                    onMostUsedEmojiClick = onMostUsedEmojiClick,
                    onEmojiCategorySelected = onEmojiCategorySelected,
                    onEmojiClick = onEmojiClick,
                    onToggleClipboardMode = onToggleClipboardMode,
                    onClipboardAction = onClipboardAction,
                    onClipboardItemClick = onClipboardItemClick
                )
            }
        }
    }
}

@Composable
private fun BackgroundPhotoCard(
    settings: KeyboardSettings,
    onPickBackgroundPhoto: () -> Unit,
    onRemoveBackgroundPhoto: () -> Unit,
    onDimAlphaChange: (Float) -> Unit
) {
    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    tint = LankaOrange,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Gallery Background Photo",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onPickBackgroundPhoto,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LankaOrange,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pick_gallery_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (settings.hasBackgroundPhoto) "Change Photo" else "Choose Photo",
                        maxLines = 1
                    )
                }

                if (settings.hasBackgroundPhoto) {
                    OutlinedButton(
                        onClick = onRemoveBackgroundPhoto,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ObsidianBlack,
                            contentColor = PureWhite
                        ),
                        border = BorderStroke(1.dp, KeyBorderGrey),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("remove_gallery_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove background photo",
                            tint = MutedSilver,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }

            AnimatedVisibility(visible = settings.hasBackgroundPhoto) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Black Overlay Dim",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "${(settings.backgroundDimAlpha * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = LankaOrange
                        )
                    }
                    Slider(
                        value = settings.backgroundDimAlpha,
                        onValueChange = onDimAlphaChange,
                        valueRange = 0.25f..0.90f,
                        colors = SliderDefaults.colors(
                            thumbColor = LankaOrange,
                            activeTrackColor = LankaOrange,
                            inactiveTrackColor = ObsidianBlack
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun PreferencesCard(
    settings: KeyboardSettings,
    onUpdateSettings: (KeyboardSettings) -> Unit
) {
    Surface(
        color = KeyDarkGrey,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, KeyBorderGrey),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = LankaOrange,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Keyboard Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite
                )
            }

            PreferenceToggleRow(
                title = "Most Used Emojis Bar",
                subtitle = "Show Most Used Emojis row above the keyboard",
                checked = settings.showPillamBar,
                testTag = "pref_pillam_bar",
                onCheckedChange = { onUpdateSettings(settings.copy(showPillamBar = it)) }
            )

            PreferenceToggleRow(
                title = "Number Row",
                subtitle = "Show dedicated 1–0 row above letters",
                checked = settings.showNumberRow,
                testTag = "pref_number_row",
                onCheckedChange = { onUpdateSettings(settings.copy(showNumberRow = it)) }
            )

            PreferenceToggleRow(
                title = "Key Popup Preview",
                subtitle = "Show floating magnified character on key press",
                checked = settings.keyPopupEnabled,
                testTag = "pref_key_popup",
                onCheckedChange = { onUpdateSettings(settings.copy(keyPopupEnabled = it)) }
            )

            PreferenceToggleRow(
                title = "Haptic Key Feedback",
                subtitle = "Tactile vibration on every key press",
                checked = settings.hapticFeedbackEnabled,
                testTag = "pref_haptic",
                onCheckedChange = { onUpdateSettings(settings.copy(hapticFeedbackEnabled = it)) }
            )
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = PureWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSilver
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = PureWhite,
                checkedTrackColor = LankaOrange,
                uncheckedThumbColor = MutedSilver,
                uncheckedTrackColor = ObsidianBlack,
                uncheckedBorderColor = KeyBorderGrey
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
