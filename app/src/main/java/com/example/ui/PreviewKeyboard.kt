package com.example.ui

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ime.ClipboardAction
import com.example.ime.EmojiCategory
import com.example.ime.EmojiRepository
import com.example.ime.KeySpec
import com.example.ime.KeyType
import com.example.ime.KeyboardLanguage
import com.example.ime.KeyboardLayouts
import com.example.ime.KeyboardMode
import com.example.ime.KeyboardSettings
import com.example.ime.MostUsedEmojiStore
import com.example.ime.ShiftState
import com.example.ui.theme.KeyBorderGrey
import com.example.ui.theme.KeyDarkGrey
import com.example.ui.theme.KeyPressedGrey
import com.example.ui.theme.LankaOrange
import com.example.ui.theme.LankaOrangePressed
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite

private val SinhalaHintOrange = Color(0xFFFFA040)
private val KeyDarkGreyTranslucent = Color(0xE21E1E1E)
private val EnglishBgBlack = Color(0xFF0B111A)
private val EnglishKeyDark = Color(0xFF182230)
private val EnglishKeyDarkTranslucent = Color(0xE2182230)
private val EnglishKeyPressed = Color(0xFF26364D)
private val EnglishKeyBorder = Color(0xFF2B3B50)
private val EnglishBlue = Color(0xFF1E88E5)
private val EnglishBluePressed = Color(0xFF1565C0)
private val EnglishBlueBorder = Color(0xFF64B5F6)

@Composable
fun InteractivePreviewKeyboard(
    language: KeyboardLanguage,
    mode: KeyboardMode,
    shiftState: ShiftState,
    settings: KeyboardSettings,
    backgroundBitmap: Bitmap?,
    mostUsedEmojis: List<String>,
    activeEmojiCategory: EmojiCategory,
    clipboardItems: List<String>,
    onKeyPress: (KeySpec) -> Unit,
    onMostUsedEmojiClick: (String) -> Unit,
    onEmojiCategorySelected: (EmojiCategory) -> Unit,
    onEmojiClick: (String) -> Unit,
    onToggleClipboardMode: () -> Unit,
    onClipboardAction: (ClipboardAction) -> Unit,
    onClipboardItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val rows = remember(language, mode, shiftState, settings.showNumberRow) {
        KeyboardLayouts.buildRows(
            language = language,
            mode = mode,
            shiftState = shiftState,
            showNumberRow = settings.showNumberRow,
            enterLabel = "ENTER"
        )
    }

    val topEmojis = remember(mostUsedEmojis) {
        mostUsedEmojis.ifEmpty { MostUsedEmojiStore.DEFAULT_EMOJIS }
    }

    val isEnglish = language == KeyboardLanguage.ENGLISH
    val hasBg = settings.hasBackgroundPhoto && backgroundBitmap != null
    val bgColor = if (isEnglish) EnglishBgBlack else ObsidianBlack
    val keyFill = when {
        isEnglish && hasBg -> EnglishKeyDarkTranslucent
        isEnglish -> EnglishKeyDark
        hasBg -> KeyDarkGreyTranslucent
        else -> KeyDarkGrey
    }
    val keyBorder = if (isEnglish) EnglishKeyBorder else KeyBorderGrey
    val modeAccent = if (isEnglish) EnglishBlueBorder else LankaOrange

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .testTag("preview_keyboard_container")
    ) {
        if (hasBg && backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap.asImageBitmap(),
                contentDescription = "Keyboard background photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(bgColor.copy(alpha = settings.backgroundDimAlpha))
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (settings.showPillamBar ||
                mode == KeyboardMode.EMOJI ||
                mode == KeyboardMode.CLIPBOARD
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("most_used_emojis_bar"),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Most Used Emojis",
                            color = if (isEnglish) EnglishBlueBorder else SinhalaHintOrange,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = keyFill,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isEnglish) EnglishBlue else LankaOrange),
                            modifier = Modifier.testTag("preview_mode_badge")
                        ) {
                            Text(
                                text = if (isEnglish) "EN" else "SI · සිංහල",
                                color = modeAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            topEmojis.forEachIndexed { index, emoji ->
                                Surface(
                                    color = keyFill,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, keyBorder),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .widthIn(min = 38.dp)
                                        .clickable {
                                            if (settings.hapticFeedbackEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            onMostUsedEmojiClick(emoji)
                                        }
                                        .testTag("most_used_emoji_$index")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp)
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 18.sp
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = keyFill,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (mode == KeyboardMode.CLIPBOARD) 1.5.dp else 1.dp,
                                if (mode == KeyboardMode.CLIPBOARD) modeAccent else keyBorder
                            ),
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .height(32.dp)
                                .clickable {
                                    if (settings.hapticFeedbackEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onToggleClipboardMode()
                                }
                                .testTag("preview_clipboard_toggle")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(text = "📋", fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            when (mode) {
                KeyboardMode.EMOJI -> PreviewEmojiPanel(
                    activeCategory = activeEmojiCategory,
                    keyFill = keyFill,
                    onCategorySelected = {
                        if (settings.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onEmojiCategorySelected(it)
                    },
                    onEmojiClick = {
                        if (settings.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onEmojiClick(it)
                    }
                )

                KeyboardMode.CLIPBOARD -> PreviewClipboardPanel(
                    keyFill = keyFill,
                    clipboardItems = clipboardItems,
                    onClipboardAction = {
                        if (settings.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClipboardAction(it)
                    },
                    onItemClick = {
                        if (settings.hapticFeedbackEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onClipboardItemClick(it)
                    }
                )

                else -> Unit
            }

            val rowHeight = when {
                mode == KeyboardMode.EMOJI ||
                    mode == KeyboardMode.CLIPBOARD -> 46.dp
                settings.showNumberRow -> 44.dp
                else -> 50.dp
            }

            rows.forEach { rowKeys ->
                val isNineKeyRow = rowKeys.size == 9 && rowKeys.none { it.type != KeyType.CHARACTER }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .padding(horizontal = if (isNineKeyRow) 14.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    rowKeys.forEach { key ->
                        PreviewKeyCap(
                            key = key,
                            language = language,
                            shiftState = shiftState,
                            keyFill = keyFill,
                            onClick = {
                                if (settings.hapticFeedbackEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onKeyPress(key)
                            },
                            modifier = Modifier
                                .weight(key.weight)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewEmojiPanel(
    activeCategory: EmojiCategory,
    keyFill: Color,
    onCategorySelected: (EmojiCategory) -> Unit,
    onEmojiClick: (String) -> Unit
) {
    val emojis = remember(activeCategory) { EmojiRepository.getEmojis(activeCategory) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EmojiCategory.entries.forEach { category ->
                val isSelected = category == activeCategory
                Surface(
                    color = keyFill,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) LankaOrange else KeyBorderGrey
                    ),
                    modifier = Modifier
                        .height(34.dp)
                        .clickable { onCategorySelected(category) }
                        .testTag("emoji_category_${category.name.lowercase()}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "${category.icon} ${category.label}",
                            color = if (isSelected) LankaOrange else PureWhite,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(166.dp)
                .testTag("preview_emoji_grid")
        ) {
            items(emojis) { emoji ->
                Surface(
                    color = keyFill,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, KeyBorderGrey),
                    modifier = Modifier
                        .height(40.dp)
                        .clickable { onEmojiClick(emoji) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = emoji, fontSize = 20.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewClipboardPanel(
    keyFill: Color,
    clipboardItems: List<String>,
    onClipboardAction: (ClipboardAction) -> Unit,
    onItemClick: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                "COPY" to ClipboardAction.COPY,
                "PASTE" to ClipboardAction.PASTE,
                "CLEAR" to ClipboardAction.CLEAR_HISTORY
            ).forEach { (label, action) ->
                val isPaste = action == ClipboardAction.PASTE
                Surface(
                    color = keyFill,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (isPaste) LankaOrange else KeyBorderGrey),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onClipboardAction(action) }
                        .testTag("preview_clipboard_${action.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (isPaste) LankaOrange else PureWhite,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(162.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (clipboardItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Clipboard is empty. Copy text or tap COPY above.",
                        color = MutedSilver,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                clipboardItems.forEach { clip ->
                    Surface(
                        color = keyFill,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KeyBorderGrey),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onItemClick(clip) }
                    ) {
                        Text(
                            text = clip,
                            color = PureWhite,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewKeyCap(
    key: KeySpec,
    language: KeyboardLanguage,
    shiftState: ShiftState,
    keyFill: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isEnglish = language == KeyboardLanguage.ENGLISH
    val isLangSwitch = key.type == KeyType.LANGUAGE_SWITCH
    val isBackBtn = key.type == KeyType.BACK_TO_KEYBOARD
    val isShiftActive = key.type == KeyType.SHIFT && shiftState != ShiftState.OFF
    val hasSinhalaHint = !isEnglish && !key.sinhalaHint.isNullOrEmpty() && key.type == KeyType.CHARACTER

    val accentColor = if (isEnglish) EnglishBlueBorder else LankaOrange

    val backgroundColor = when {
        isLangSwitch && isEnglish && isPressed -> EnglishBluePressed
        isLangSwitch && isEnglish -> EnglishBlue
        isLangSwitch && isPressed -> LankaOrangePressed
        isLangSwitch -> LankaOrange
        isPressed && isEnglish -> EnglishKeyPressed
        isPressed -> KeyPressedGrey
        else -> keyFill
    }

    val borderColor = when {
        isLangSwitch && isEnglish -> EnglishBlueBorder
        isLangSwitch -> LankaOrangePressed
        isShiftActive || isBackBtn -> accentColor
        isEnglish -> EnglishKeyBorder
        else -> KeyBorderGrey
    }

    val displayText = when (key.type) {
        KeyType.SHIFT -> if (shiftState == ShiftState.CAPS_LOCK) "⇪" else "⇧"
        KeyType.DELETE -> "⌫"
        else -> key.primaryLabel
    }

    val tagName = when (key.type) {
        KeyType.LANGUAGE_SWITCH -> "preview_key_language_switch"
        KeyType.EMOJI -> "preview_key_emoji"
        KeyType.BACK_TO_KEYBOARD -> "preview_key_back_to_keyboard"
        KeyType.SPACE -> "preview_key_space"
        KeyType.DELETE -> "preview_key_delete"
        KeyType.SHIFT -> "preview_key_shift"
        KeyType.ENTER -> "preview_key_enter"
        KeyType.SYMBOLS -> "preview_key_symbols"
        KeyType.CHARACTER -> "preview_key_${key.primaryLabel}"
    }

    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(if (isShiftActive || isLangSwitch || isBackBtn) 1.2.dp else 1.dp, borderColor),
        modifier = modifier
            .testTag(tagName)
            .semantics { contentDescription = key.contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasSinhalaHint) {
                Text(
                    text = key.sinhalaHint!!,
                    color = SinhalaHintOrange,
                    fontSize = 9.5.sp,
                    lineHeight = 10.sp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 2.dp)
                )
            }

            Text(
                text = displayText,
                color = if (isShiftActive || isBackBtn) accentColor else PureWhite,
                fontSize = when (key.type) {
                    KeyType.SPACE, KeyType.SYMBOLS, KeyType.BACK_TO_KEYBOARD -> 11.5.sp
                    KeyType.ENTER -> 10.5.sp
                    KeyType.LANGUAGE_SWITCH -> 13.sp
                    KeyType.EMOJI -> 17.sp
                    KeyType.SHIFT, KeyType.DELETE -> 17.sp
                    KeyType.CHARACTER -> 17.5.sp
                },
                fontWeight = when (key.type) {
                    KeyType.LANGUAGE_SWITCH, KeyType.SPACE, KeyType.ENTER,
                    KeyType.BACK_TO_KEYBOARD -> FontWeight.Bold
                    else -> FontWeight.Normal
                },
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = if (hasSinhalaHint) 9.dp else 0.dp)
            )

            if (key.type == KeyType.DELETE) {
                Text(
                    text = "DEL",
                    color = MutedSilver,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                )
            }
        }
    }
}
