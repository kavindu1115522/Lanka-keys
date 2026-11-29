package com.example.ime

import android.content.ClipboardManager
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager

class LankaKeysInputMethodService : InputMethodService(),
    LankaKeysKeyboardView.KeyboardActionListener {

    private lateinit var prefs: LankaKeysPrefs
    private lateinit var clipboardStore: ClipboardHistoryStore
    private lateinit var mostUsedEmojiStore: MostUsedEmojiStore
    private var clipboardManager: ClipboardManager? = null
    private var keyboardView: LankaKeysKeyboardView? = null

    private var activeLanguage = KeyboardLanguage.SINHALA
    private var activeMode = KeyboardMode.LETTERS
    private var shiftState = ShiftState.OFF
    private var settings = KeyboardSettings()
    private var enterLabel = "ENTER"
    private var activeEmojiCategory = EmojiCategory.SMILEYS
    private var composingRoman = ""
    private var lastShiftTapMs = 0L

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        clipboardStore.syncFromSystemClipboard()
        if (activeMode == KeyboardMode.CLIPBOARD) {
            syncViewState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefs = LankaKeysPrefs(this)
        clipboardStore = ClipboardHistoryStore(this)
        mostUsedEmojiStore = MostUsedEmojiStore(this)
        clipboardManager = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
        clipboardManager?.addPrimaryClipChangedListener(primaryClipListener)
        settings = prefs.load()
        activeLanguage = settings.activeLanguage
    }

    override fun onDestroy() {
        clipboardManager?.removePrimaryClipChangedListener(primaryClipListener)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val view = LankaKeysKeyboardView(this, this)
        keyboardView = view
        syncViewState()
        return view
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val previousHasPhoto = settings.hasBackgroundPhoto
        settings = prefs.load()
        activeLanguage = settings.activeLanguage
        activeMode = KeyboardMode.LETTERS
        shiftState = ShiftState.OFF
        composingRoman = ""
        enterLabel = resolveEnterLabel(info)
        clipboardStore.syncFromSystemClipboard()
        if (previousHasPhoto != settings.hasBackgroundPhoto || settings.hasBackgroundPhoto) {
            keyboardView?.refreshBackgroundPhoto()
        }
        syncViewState()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        composingRoman = ""
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart,
            oldSelEnd,
            newSelStart,
            newSelEnd,
            candidatesStart,
            candidatesEnd
        )
        // If user moved the cursor away from active composing text, finalize composing buffer cleanly
        if (composingRoman.isNotEmpty() && candidatesStart == -1 && candidatesEnd == -1) {
            composingRoman = ""
        }
    }

    override fun onKeyPress(key: KeySpec) {
        val ic = currentInputConnection

        when (key.type) {
            KeyType.CHARACTER -> {
                val ch = key.outputText
                val isAsciiLetter = ch.length == 1 && (ch[0] in 'a'..'z' || ch[0] in 'A'..'Z')

                if (activeLanguage == KeyboardLanguage.SINHALA &&
                    activeMode == KeyboardMode.LETTERS &&
                    isAsciiLetter
                ) {
                    // Direct Sinhala conversion immediately in the text box
                    composingRoman += ch
                    val sinhalaWord = SinglishEngine.directConvert(composingRoman)
                    ic?.setComposingText(sinhalaWord, 1)
                } else {
                    commitActiveComposingIfAny()
                    ic?.commitText(ch, 1)
                }

                if (shiftState == ShiftState.SHIFTED) {
                    shiftState = ShiftState.OFF
                    syncViewState()
                } else {
                    refreshContextStrip()
                }
            }

            KeyType.SPACE -> {
                commitActiveComposingIfAny()
                ic?.commitText(" ", 1)
                refreshContextStrip()
            }

            KeyType.DELETE -> performDelete()

            KeyType.SHIFT -> handleShiftPress()

            KeyType.LANGUAGE_SWITCH -> {
                commitActiveComposingIfAny()
                activeLanguage = if (activeLanguage == KeyboardLanguage.ENGLISH) {
                    KeyboardLanguage.SINHALA
                } else {
                    KeyboardLanguage.ENGLISH
                }
                if (activeMode != KeyboardMode.EMOJI &&
                    activeMode != KeyboardMode.CLIPBOARD
                ) {
                    activeMode = KeyboardMode.LETTERS
                }
                shiftState = ShiftState.OFF
                prefs.setLanguage(activeLanguage)
                syncViewState()
            }

            KeyType.EMOJI -> {
                commitActiveComposingIfAny()
                activeMode = if (activeMode == KeyboardMode.EMOJI) KeyboardMode.LETTERS else KeyboardMode.EMOJI
                syncViewState()
            }

            KeyType.BACK_TO_KEYBOARD -> {
                activeMode = KeyboardMode.LETTERS
                shiftState = ShiftState.OFF
                syncViewState()
            }

            KeyType.SYMBOLS -> {
                commitActiveComposingIfAny()
                activeMode = when (activeMode) {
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
                shiftState = ShiftState.OFF
                syncViewState()
            }

            KeyType.ENTER -> handleEnterPress()
        }
    }

    override fun onDeleteRepeatTick() {
        performDelete()
    }

    override fun onMostUsedEmojiClick(emoji: String) {
        val ic = currentInputConnection ?: return
        commitActiveComposingIfAny()
        ic.commitText(emoji, 1)
        mostUsedEmojiStore.recordEmojiUsed(emoji)
        syncViewState()
    }

    override fun onEmojiClick(emoji: String) {
        val ic = currentInputConnection ?: return
        commitActiveComposingIfAny()
        ic.commitText(emoji, 1)
        mostUsedEmojiStore.recordEmojiUsed(emoji)
        syncViewState()
    }

    override fun onEmojiCategorySelected(category: EmojiCategory) {
        activeEmojiCategory = category
        syncViewState()
    }

    override fun onToggleClipboardMode() {
        commitActiveComposingIfAny()
        clipboardStore.syncFromSystemClipboard()
        activeMode = if (activeMode == KeyboardMode.CLIPBOARD) {
            KeyboardMode.LETTERS
        } else {
            KeyboardMode.CLIPBOARD
        }
        syncViewState()
    }

    override fun onClipboardAction(action: ClipboardAction) {
        val ic = currentInputConnection
        commitActiveComposingIfAny()
        when (action) {
            ClipboardAction.COPY -> {
                val selected = ic?.getSelectedText(0)?.toString()
                if (!selected.isNullOrEmpty()) {
                    clipboardStore.copyToSystemClipboard(selected)
                } else {
                    ic?.performContextMenuAction(android.R.id.copy)
                }
                clipboardStore.syncFromSystemClipboard()
                syncViewState()
            }

            ClipboardAction.PASTE -> {
                val handled = ic?.performContextMenuAction(android.R.id.paste) == true
                if (!handled) {
                    val clip = clipboardStore.getSystemClipboardText()
                        ?: clipboardStore.getClips().firstOrNull()
                    if (!clip.isNullOrEmpty()) {
                        ic?.commitText(clip, 1)
                    }
                }
                refreshContextStrip()
            }

            ClipboardAction.CUT -> {
                val selected = ic?.getSelectedText(0)?.toString()
                if (!selected.isNullOrEmpty()) {
                    clipboardStore.copyToSystemClipboard(selected)
                }
                ic?.performContextMenuAction(android.R.id.cut)
                clipboardStore.syncFromSystemClipboard()
                syncViewState()
            }

            ClipboardAction.SELECT_ALL -> ic?.performContextMenuAction(android.R.id.selectAll)

            ClipboardAction.CLEAR_HISTORY -> {
                clipboardStore.clearAll()
                syncViewState()
            }
        }
    }

    override fun onClipboardItemClick(text: String) {
        val ic = currentInputConnection ?: return
        commitActiveComposingIfAny()
        clipboardStore.copyToSystemClipboard(text)
        ic.commitText(text, 1)
        refreshContextStrip()
    }

    override fun onLanguageSwitchLongClick() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showInputMethodPicker()
    }

    private fun commitActiveComposingIfAny() {
        if (composingRoman.isNotEmpty()) {
            currentInputConnection?.finishComposingText()
            composingRoman = ""
        }
    }

    private fun performDelete() {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)
        if (!selected.isNullOrEmpty()) {
            composingRoman = ""
            ic.commitText("", 1)
            refreshContextStrip()
            return
        }

        if (activeLanguage == KeyboardLanguage.SINHALA && composingRoman.isNotEmpty()) {
            composingRoman = composingRoman.dropLast(1)
            if (composingRoman.isNotEmpty()) {
                val updatedSinhala = SinglishEngine.directConvert(composingRoman)
                ic.setComposingText(updatedSinhala, 1)
            } else {
                ic.setComposingText("", 1)
                ic.finishComposingText()
            }
            refreshContextStrip()
            return
        }

        val before = ic.getTextBeforeCursor(2, 0)
        if (!before.isNullOrEmpty()) {
            val str = before.toString()
            val lastCodePoint = Character.codePointBefore(str, str.length)
            val charCount = Character.charCount(lastCodePoint)
            ic.deleteSurroundingText(charCount, 0)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        }
        refreshContextStrip()
    }

    private fun handleShiftPress() {
        val now = SystemClock.uptimeMillis()
        shiftState = when (shiftState) {
            ShiftState.OFF -> {
                lastShiftTapMs = now
                ShiftState.SHIFTED
            }
            ShiftState.SHIFTED -> {
                if (now - lastShiftTapMs < 350L) ShiftState.CAPS_LOCK else ShiftState.OFF
            }
            ShiftState.CAPS_LOCK -> ShiftState.OFF
        }
        syncViewState()
    }

    private fun handleEnterPress() {
        val ic = currentInputConnection ?: return
        commitActiveComposingIfAny()
        val editorInfo = currentInputEditorInfo
        val actionId = editorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE
        val isMultiLine = (editorInfo?.inputType ?: 0) and
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0

        if (!isMultiLine &&
            actionId != EditorInfo.IME_ACTION_NONE &&
            actionId != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(actionId)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
        refreshContextStrip()
    }

    private fun resolveEnterLabel(info: EditorInfo?): String {
        val isMultiLine = (info?.inputType ?: 0) and
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        if (isMultiLine) return "ENTER"
        return when (info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)) {
            EditorInfo.IME_ACTION_SEARCH -> "SEARCH"
            EditorInfo.IME_ACTION_SEND -> "SEND"
            EditorInfo.IME_ACTION_NEXT -> "NEXT"
            EditorInfo.IME_ACTION_GO -> "GO"
            EditorInfo.IME_ACTION_DONE -> "DONE"
            else -> "ENTER"
        }
    }

    private fun syncViewState() {
        keyboardView?.updateState(
            language = activeLanguage,
            mode = activeMode,
            shiftState = shiftState,
            settings = settings,
            enterLabel = enterLabel,
            mostUsedEmojis = mostUsedEmojiStore.getTopEmojis(),
            emojiCategory = activeEmojiCategory,
            clipboardItems = clipboardStore.getClips()
        )
    }

    private fun refreshContextStrip() {
        // Direct Sinhala typing updates composing text directly without suggestions.
    }
}
