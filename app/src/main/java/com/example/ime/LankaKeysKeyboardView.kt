package com.example.ime

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.R
import kotlin.math.roundToInt

class LankaKeysKeyboardView(
    context: Context,
    private val listener: KeyboardActionListener
) : FrameLayout(context) {

    interface KeyboardActionListener {
        fun onKeyPress(key: KeySpec)
        fun onDeleteRepeatTick()
        fun onMostUsedEmojiClick(emoji: String)
        fun onEmojiClick(emoji: String)
        fun onEmojiCategorySelected(category: EmojiCategory)
        fun onToggleClipboardMode()
        fun onClipboardAction(action: ClipboardAction)
        fun onClipboardItemClick(text: String)
        fun onLanguageSwitchLongClick()
    }

    private val colorBackgroundBlack = Color.parseColor("#000000")
    private val colorEnglishBackground = Color.parseColor("#0B111A")
    private val colorKeyDarkGrey = Color.parseColor("#1E1E1E")
    private val colorKeyDarkGreyTranslucent = Color.argb(226, 0x1E, 0x1E, 0x1E)
    private val colorEnglishKeyDark = Color.parseColor("#182230")
    private val colorEnglishKeyDarkTranslucent = Color.argb(226, 0x18, 0x22, 0x30)
    private val colorKeyPressed = Color.parseColor("#323232")
    private val colorEnglishKeyPressed = Color.parseColor("#26364D")
    private val colorKeyBorder = Color.parseColor("#2E2E2E")
    private val colorEnglishKeyBorder = Color.parseColor("#2B3B50")
    private val colorWhite = Color.parseColor("#FFFFFF")
    private val colorHintGrey = Color.parseColor("#BDBDBD")
    private val colorSinhalaHintOrange = Color.parseColor("#FFA040")
    private val colorOrange = Color.parseColor("#FF6D00")
    private val colorOrangePressed = Color.parseColor("#FF8F00")
    private val colorOrangeBorder = Color.parseColor("#FFA040")
    private val colorEnglishBlue = Color.parseColor("#1E88E5")
    private val colorEnglishBluePressed = Color.parseColor("#1565C0")
    private val colorEnglishBlueBorder = Color.parseColor("#64B5F6")

    private val bgImageView: ImageView
    private val bgScrimView: View
    private val contentRoot: LinearLayout

    private val stripContainer: LinearLayout
    private val stripScrollView: HorizontalScrollView
    private val stripRow: LinearLayout
    private val stripLangBadge: TextView
    private val clipboardToggleButton: TextView

    private val rowsContainer: LinearLayout

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isDeletingHeld = false
    private val deleteRepeatRunnable = object : Runnable {
        override fun run() {
            if (!isDeletingHeld) return
            listener.onDeleteRepeatTick()
            performKeyHaptic()
            repeatHandler.postDelayed(this, DELETE_REPEAT_INTERVAL_MS)
        }
    }

    private var currentLanguage = KeyboardLanguage.SINHALA
    private var currentMode = KeyboardMode.LETTERS
    private var currentShiftState = ShiftState.OFF
    private var currentSettings = KeyboardSettings()
    private var currentEnterLabel = "ENTER"
    private var currentMostUsedEmojis: List<String> = MostUsedEmojiStore.DEFAULT_EMOJIS
    private var currentEmojiCategory = EmojiCategory.SMILEYS
    private var currentClipboardItems: List<String> = emptyList()
    private var cachedBgBitmap: Bitmap? = null

    private var popupWindow: PopupWindow? = null
    private var popupTextView: TextView? = null

    init {
        setBackgroundColor(colorBackgroundBlack)

        bgImageView = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        addView(bgImageView)

        bgScrimView = View(context).apply {
            setBackgroundColor(colorBackgroundBlack)
            visibility = View.GONE
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        addView(bgScrimView)

        contentRoot = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(6), dp(4), dp(8))
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }
        addView(contentRoot)

        ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            contentRoot.setPadding(dp(4), dp(6), dp(4), dp(8) + navInsets.bottom)
            insets
        }

        stripContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), dp(1), dp(2), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val stripHeaderRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), 0, dp(4), dp(3))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val stripTitle = TextView(context).apply {
            text = "Most Used Emojis"
            setTextColor(colorSinhalaHintOrange)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        stripHeaderRow.addView(stripTitle)

        stripLangBadge = TextView(context).apply {
            setTextColor(colorOrange)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(1), dp(8), dp(1))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        stripHeaderRow.addView(stripLangBadge)
        stripContainer.addView(stripHeaderRow)

        val stripBarRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(36)
            )
        }

        stripRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        stripScrollView = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
            addView(stripRow)
        }
        stripBarRow.addView(stripScrollView)

        clipboardToggleButton = TextView(context).apply {
            text = "📋"
            setTextColor(colorWhite)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            gravity = Gravity.CENTER
            contentDescription = "Clipboard copy and paste"
            setPadding(dp(8), dp(2), dp(8), dp(2))
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(32)).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                performKeyHaptic()
                listener.onToggleClipboardMode()
            }
        }
        stripBarRow.addView(clipboardToggleButton)
        stripContainer.addView(stripBarRow)

        contentRoot.addView(stripContainer)

        rowsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        contentRoot.addView(rowsContainer)

        initPopupPreview()
        rebuildKeyboard()
    }

    private fun initPopupPreview() {
        val textView = TextView(context).apply {
            setTextColor(colorWhite)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            gravity = Gravity.CENTER
            background = createRoundedDrawable(
                fillColor = colorKeyDarkGrey,
                strokeColor = colorOrange,
                cornerRadiusDp = 10f,
                strokeWidthDp = 1.5f
            )
            elevation = dp(8).toFloat()
        }
        popupTextView = textView
        popupWindow = PopupWindow(textView, dp(54), dp(58), false).apply {
            isTouchable = false
            isClippingEnabled = false
        }
    }

    fun updateState(
        language: KeyboardLanguage,
        mode: KeyboardMode,
        shiftState: ShiftState,
        settings: KeyboardSettings,
        enterLabel: String,
        mostUsedEmojis: List<String>,
        emojiCategory: EmojiCategory,
        clipboardItems: List<String>
    ) {
        val bgChanged = settings.hasBackgroundPhoto != currentSettings.hasBackgroundPhoto ||
            settings.backgroundDimAlpha != currentSettings.backgroundDimAlpha

        val layoutChanged = bgChanged ||
            language != currentLanguage ||
            mode != currentMode ||
            shiftState != currentShiftState ||
            settings.showNumberRow != currentSettings.showNumberRow ||
            settings.showPillamBar != currentSettings.showPillamBar ||
            enterLabel != currentEnterLabel ||
            (mode == KeyboardMode.EMOJI && emojiCategory != currentEmojiCategory) ||
            (mode == KeyboardMode.CLIPBOARD && clipboardItems != currentClipboardItems)

        currentLanguage = language
        currentMode = mode
        currentShiftState = shiftState
        currentSettings = settings
        currentEnterLabel = enterLabel
        currentMostUsedEmojis = mostUsedEmojis.ifEmpty { MostUsedEmojiStore.DEFAULT_EMOJIS }
        currentEmojiCategory = emojiCategory
        currentClipboardItems = clipboardItems

        if (bgChanged || (settings.hasBackgroundPhoto && cachedBgBitmap == null)) {
            refreshBackgroundLayer()
        }

        if (layoutChanged) {
            rebuildKeyboard()
        } else {
            refreshStrip()
        }
    }

    fun refreshBackgroundPhoto() {
        cachedBgBitmap = if (currentSettings.hasBackgroundPhoto) {
            KeyboardBackgroundHelper.loadBackgroundBitmap(context)
        } else {
            null
        }
        refreshBackgroundLayer()
        rebuildKeyboard()
    }

    private fun refreshBackgroundLayer() {
        val bgBaseColor = if (currentLanguage == KeyboardLanguage.ENGLISH) {
            colorEnglishBackground
        } else {
            colorBackgroundBlack
        }
        setBackgroundColor(bgBaseColor)
        bgScrimView.setBackgroundColor(bgBaseColor)

        if (currentSettings.hasBackgroundPhoto) {
            if (cachedBgBitmap == null) {
                cachedBgBitmap = KeyboardBackgroundHelper.loadBackgroundBitmap(context)
            }
            val bmp = cachedBgBitmap
            if (bmp != null) {
                bgImageView.setImageBitmap(bmp)
                bgImageView.visibility = View.VISIBLE
                bgScrimView.visibility = View.VISIBLE
                bgScrimView.alpha = currentSettings.backgroundDimAlpha
                return
            }
        }
        bgImageView.visibility = View.GONE
        bgScrimView.visibility = View.GONE
    }

    private fun keyFillColor(): Int {
        val hasPhoto = currentSettings.hasBackgroundPhoto && cachedBgBitmap != null
        return if (currentLanguage == KeyboardLanguage.ENGLISH) {
            if (hasPhoto) colorEnglishKeyDarkTranslucent else colorEnglishKeyDark
        } else {
            if (hasPhoto) colorKeyDarkGreyTranslucent else colorKeyDarkGrey
        }
    }

    private fun keyBorderColor(): Int =
        if (currentLanguage == KeyboardLanguage.ENGLISH) colorEnglishKeyBorder else colorKeyBorder

    private fun activeAccentColor(): Int =
        if (currentLanguage == KeyboardLanguage.ENGLISH) colorEnglishBlueBorder else colorOrange

    private fun rebuildKeyboard() {
        refreshBackgroundLayer()
        val showTopStrip = currentSettings.showPillamBar ||
            currentMode == KeyboardMode.EMOJI ||
            currentMode == KeyboardMode.CLIPBOARD
        stripContainer.visibility = if (showTopStrip) View.VISIBLE else View.GONE
        refreshStrip()

        rowsContainer.removeAllViews()

        when (currentMode) {
            KeyboardMode.EMOJI -> buildEmojiPanel()
            KeyboardMode.CLIPBOARD -> buildClipboardPanel()
            else -> Unit
        }

        val rows = KeyboardLayouts.buildRows(
            language = currentLanguage,
            mode = currentMode,
            shiftState = currentShiftState,
            showNumberRow = currentSettings.showNumberRow,
            enterLabel = currentEnterLabel
        )

        val rowHeightDp = when {
            currentMode == KeyboardMode.EMOJI ||
                currentMode == KeyboardMode.CLIPBOARD -> 48
            currentSettings.showNumberRow -> 46
            else -> 52
        }

        rows.forEachIndexed { rowIndex, rowKeys ->
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(rowHeightDp)
                ).apply {
                    if (rowIndex < rows.lastIndex) {
                        bottomMargin = dp(6)
                    }
                }
            }

            val isNineKeyRow = rowKeys.size == 9 && rowKeys.none { it.type != KeyType.CHARACTER }
            if (isNineKeyRow) {
                rowLayout.setPadding(dp(16), 0, dp(16), 0)
            } else {
                rowLayout.setPadding(dp(2), 0, dp(2), 0)
            }

            rowKeys.forEachIndexed { colIndex, keySpec ->
                val keyView = createKeyView(keySpec)
                val params = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    keySpec.weight
                ).apply {
                    if (colIndex < rowKeys.lastIndex) {
                        marginEnd = dp(4)
                    }
                }
                rowLayout.addView(keyView, params)
            }

            rowsContainer.addView(rowLayout)
        }
    }

    private fun buildEmojiPanel() {
        val categoryScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(38)
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val categoryRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), 0)
        }

        EmojiCategory.entries.forEach { category ->
            val isSelected = category == currentEmojiCategory
            val tabView = TextView(context).apply {
                text = "${category.icon} ${category.label}"
                setTextColor(if (isSelected) colorOrange else colorWhite)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = if (isSelected) {
                    Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                } else {
                    Typeface.DEFAULT
                }
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = createRoundedDrawable(
                    fillColor = keyFillColor(),
                    strokeColor = if (isSelected) colorOrange else colorKeyBorder,
                    cornerRadiusDp = 10f,
                    strokeWidthDp = if (isSelected) 1.5f else 1f
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(32)
                ).apply {
                    marginEnd = dp(6)
                }
                setOnClickListener {
                    performKeyHaptic()
                    listener.onEmojiCategorySelected(category)
                }
            }
            categoryRow.addView(tabView)
        }
        categoryScroll.addView(categoryRow)
        rowsContainer.addView(categoryScroll)

        val emojiScroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(168)
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val gridContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        val emojis = EmojiRepository.getEmojis(currentEmojiCategory)
        val columns = 8
        emojis.chunked(columns).forEach { chunk ->
            val emojiRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(42)
                ).apply {
                    bottomMargin = dp(4)
                }
            }
            for (i in 0 until columns) {
                if (i < chunk.size) {
                    val emoji = chunk[i]
                    val cell = TextView(context).apply {
                        text = emoji
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
                        gravity = Gravity.CENTER
                        background = createRoundedDrawable(
                            fillColor = keyFillColor(),
                            strokeColor = colorKeyBorder,
                            cornerRadiusDp = 8f,
                            strokeWidthDp = 0.8f
                        )
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            1f
                        ).apply {
                            if (i < columns - 1) marginEnd = dp(4)
                        }
                        setOnClickListener {
                            performKeyHaptic()
                            listener.onEmojiClick(emoji)
                        }
                    }
                    emojiRow.addView(cell)
                } else {
                    val spacer = View(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                    }
                    emojiRow.addView(spacer)
                }
            }
            gridContainer.addView(emojiRow)
        }

        emojiScroll.addView(gridContainer)
        rowsContainer.addView(emojiScroll)
    }

    private fun buildClipboardPanel() {
        val actionsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(40)
            ).apply {
                bottomMargin = dp(6)
            }
        }

        val actions = listOf(
            "COPY" to ClipboardAction.COPY,
            "PASTE" to ClipboardAction.PASTE,
            "CUT" to ClipboardAction.CUT,
            "SELECT ALL" to ClipboardAction.SELECT_ALL,
            "CLEAR" to ClipboardAction.CLEAR_HISTORY
        )
        actions.forEachIndexed { idx, (label, action) ->
            val btn = TextView(context).apply {
                text = label
                setTextColor(if (action == ClipboardAction.PASTE) colorOrange else colorWhite)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                gravity = Gravity.CENTER
                background = createRoundedDrawable(
                    fillColor = keyFillColor(),
                    strokeColor = if (action == ClipboardAction.PASTE) colorOrange else colorKeyBorder,
                    cornerRadiusDp = 8f,
                    strokeWidthDp = 1f
                )
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    1f
                ).apply {
                    if (idx < actions.lastIndex) marginEnd = dp(4)
                }
                setOnClickListener {
                    performKeyHaptic()
                    listener.onClipboardAction(action)
                }
            }
            actionsRow.addView(btn)
        }
        rowsContainer.addView(actionsRow)

        val clipScroll = ScrollView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(166)
            ).apply {
                bottomMargin = dp(6)
            }
        }
        val listContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
        }

        if (currentClipboardItems.isEmpty()) {
            val emptyLabel = TextView(context).apply {
                text = "Clipboard is empty. Copy text anywhere or tap COPY above."
                setTextColor(colorHintGrey)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(36), dp(12), dp(36))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }
            listContainer.addView(emptyLabel)
        } else {
            currentClipboardItems.forEach { clip ->
                val clipRow = TextView(context).apply {
                    text = clip
                    setTextColor(colorWhite)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    background = createRoundedDrawable(
                        fillColor = keyFillColor(),
                        strokeColor = colorKeyBorder,
                        cornerRadiusDp = 8f,
                        strokeWidthDp = 1f
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = dp(5)
                    }
                    setOnClickListener {
                        performKeyHaptic()
                        listener.onClipboardItemClick(clip)
                    }
                }
                listContainer.addView(clipRow)
            }
        }

        clipScroll.addView(listContainer)
        rowsContainer.addView(clipScroll)
    }

    private fun refreshStrip() {
        val fill = keyFillColor()
        val isEnglish = currentLanguage == KeyboardLanguage.ENGLISH
        val badgeColor = if (isEnglish) colorEnglishBlueBorder else colorOrange
        val badgeStroke = if (isEnglish) colorEnglishBlue else colorOrange
        stripLangBadge.text = if (isEnglish) "EN" else "SI · සිංහල"
        stripLangBadge.setTextColor(badgeColor)
        stripLangBadge.background = createRoundedDrawable(
            fillColor = fill,
            strokeColor = badgeStroke,
            cornerRadiusDp = 10f,
            strokeWidthDp = 1.2f
        )

        val isClipboardOpen = currentMode == KeyboardMode.CLIPBOARD
        clipboardToggleButton.background = createRoundedDrawable(
            fillColor = fill,
            strokeColor = if (isClipboardOpen) activeAccentColor() else keyBorderColor(),
            cornerRadiusDp = 10f,
            strokeWidthDp = if (isClipboardOpen) 1.5f else 1f
        )

        val emojis = currentMostUsedEmojis.ifEmpty { MostUsedEmojiStore.DEFAULT_EMOJIS }
        stripRow.removeAllViews()
        emojis.forEach { emoji ->
            val emojiChip = TextView(context).apply {
                text = emoji
                setTextColor(colorWhite)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                gravity = Gravity.CENTER
                minWidth = dp(40)
                contentDescription = "Insert $emoji"
                setPadding(dp(8), dp(2), dp(8), dp(2))
                background = createRoundedDrawable(
                    fillColor = fill,
                    strokeColor = keyBorderColor(),
                    cornerRadiusDp = 8f,
                    strokeWidthDp = 1f
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    dp(34)
                ).apply {
                    marginEnd = dp(5)
                }
                setOnClickListener {
                    performKeyHaptic()
                    listener.onMostUsedEmojiClick(emoji)
                }
            }
            stripRow.addView(emojiChip)
        }
        stripScrollView.scrollTo(0, 0)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createKeyView(keySpec: KeySpec): View {
        val isEnglish = currentLanguage == KeyboardLanguage.ENGLISH
        val isLangSwitch = keySpec.type == KeyType.LANGUAGE_SWITCH
        val isBackBtn = keySpec.type == KeyType.BACK_TO_KEYBOARD
        val isShiftActive = keySpec.type == KeyType.SHIFT && currentShiftState != ShiftState.OFF

        val accentColor = activeAccentColor()
        val defaultFill = when {
            isLangSwitch && isEnglish -> colorEnglishBlue
            isLangSwitch -> colorOrange
            else -> keyFillColor()
        }
        val pressedFill = when {
            isLangSwitch && isEnglish -> colorEnglishBluePressed
            isLangSwitch -> colorOrangePressed
            isEnglish -> colorEnglishKeyPressed
            else -> colorKeyPressed
        }
        val strokeColor = when {
            isLangSwitch && isEnglish -> colorEnglishBlueBorder
            isLangSwitch -> colorOrangeBorder
            isShiftActive || isBackBtn -> accentColor
            else -> keyBorderColor()
        }

        val container = FrameLayout(context).apply {
            background = createRoundedDrawable(
                fillColor = defaultFill,
                strokeColor = strokeColor,
                cornerRadiusDp = 8f,
                strokeWidthDp = if (isShiftActive || isLangSwitch || isBackBtn) 1.25f else 1f
            )
            contentDescription = keySpec.contentDescription
            isClickable = true
            isFocusable = true
        }

        val hasSinhalaHint = !isEnglish &&
            !keySpec.sinhalaHint.isNullOrEmpty() &&
            keySpec.type == KeyType.CHARACTER

        if (hasSinhalaHint) {
            val hintText = TextView(context).apply {
                text = keySpec.sinhalaHint
                setTextColor(colorSinhalaHintOrange)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                includeFontPadding = false
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(3), 0, 0)
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            }
            container.addView(hintText)
        }

        val mainText = TextView(context).apply {
            text = when (keySpec.type) {
                KeyType.SHIFT -> if (currentShiftState == ShiftState.CAPS_LOCK) "⇪" else "⇧"
                KeyType.DELETE -> "⌫"
                else -> keySpec.primaryLabel
            }
            setTextColor(
                when {
                    isShiftActive || isBackBtn -> accentColor
                    else -> colorWhite
                }
            )
            val textSp = when (keySpec.type) {
                KeyType.CHARACTER -> 19f
                KeyType.EMOJI -> 20f
                KeyType.SPACE, KeyType.BACK_TO_KEYBOARD -> 12.5f
                KeyType.LANGUAGE_SWITCH -> 14f
                KeyType.ENTER -> if (keySpec.primaryLabel.length > 4) 10.5f else 12f
                KeyType.SYMBOLS -> 12f
                KeyType.SHIFT, KeyType.DELETE -> 19f
            }
            setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp)
            typeface = when (keySpec.type) {
                KeyType.LANGUAGE_SWITCH, KeyType.SPACE, KeyType.ENTER,
                KeyType.BACK_TO_KEYBOARD ->
                    Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                else -> Typeface.DEFAULT
            }
            gravity = Gravity.CENTER
            includeFontPadding = false
            if (hasSinhalaHint) {
                setPadding(0, dp(10), 0, 0)
            }
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }
        container.addView(mainText)

        if (keySpec.type == KeyType.DELETE) {
            val subLabel = TextView(context).apply {
                text = "DEL"
                setTextColor(colorHintGrey)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 8f)
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                setPadding(0, 0, 0, dp(3))
                layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            }
            container.addView(subLabel)
        }

        var longPressTriggered = false
        val longPressCheckRunnable = Runnable {
            if (keySpec.type == KeyType.LANGUAGE_SWITCH) {
                longPressTriggered = true
                performKeyHaptic()
                listener.onLanguageSwitchLongClick()
            }
        }

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    longPressTriggered = false
                    view.background = createRoundedDrawable(
                        fillColor = pressedFill,
                        strokeColor = strokeColor,
                        cornerRadiusDp = 8f,
                        strokeWidthDp = if (isShiftActive || isLangSwitch || isBackBtn) 1.25f else 1f
                    )
                    performKeyHaptic()
                    if (keySpec.type == KeyType.CHARACTER && currentSettings.keyPopupEnabled) {
                        val popupLabel = if (!keySpec.sinhalaHint.isNullOrEmpty()) {
                            "${keySpec.primaryLabel}  ${keySpec.sinhalaHint}"
                        } else {
                            keySpec.primaryLabel
                        }
                        showPopupForKey(view, popupLabel)
                    }
                    if (keySpec.type == KeyType.DELETE) {
                        isDeletingHeld = true
                        listener.onKeyPress(keySpec)
                        repeatHandler.postDelayed(deleteRepeatRunnable, DELETE_INITIAL_DELAY_MS)
                    } else if (keySpec.type == KeyType.LANGUAGE_SWITCH) {
                        repeatHandler.postDelayed(longPressCheckRunnable, 480L)
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    view.background = createRoundedDrawable(
                        fillColor = defaultFill,
                        strokeColor = strokeColor,
                        cornerRadiusDp = 8f,
                        strokeWidthDp = if (isShiftActive || isLangSwitch || isBackBtn) 1.25f else 1f
                    )
                    dismissPopup()
                    repeatHandler.removeCallbacks(longPressCheckRunnable)
                    if (keySpec.type == KeyType.DELETE) {
                        stopDeleteRepeat()
                    } else if (!longPressTriggered) {
                        listener.onKeyPress(keySpec)
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    view.background = createRoundedDrawable(
                        fillColor = defaultFill,
                        strokeColor = strokeColor,
                        cornerRadiusDp = 8f,
                        strokeWidthDp = if (isShiftActive || isLangSwitch || isBackBtn) 1.25f else 1f
                    )
                    dismissPopup()
                    repeatHandler.removeCallbacks(longPressCheckRunnable)
                    if (keySpec.type == KeyType.DELETE) {
                        stopDeleteRepeat()
                    }
                    true
                }

                else -> false
            }
        }

        return container
    }

    private fun showPopupForKey(anchor: View, label: String) {
        val window = popupWindow ?: return
        val textView = popupTextView ?: return
        if (!anchor.isAttachedToWindow || windowToken == null) return

        textView.text = label
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, if (label.length > 2) 19f else 24f)
        val location = IntArray(2)
        anchor.getLocationInWindow(location)
        val popupW = if (label.length > 2) dp(68) else dp(54)
        val popupH = dp(58)
        val xOffset = location[0] + (anchor.width - popupW) / 2
        val yOffset = location[1] - dp(62)

        runCatching {
            if (window.isShowing) {
                window.update(xOffset, yOffset, popupW, popupH)
            } else {
                window.width = popupW
                window.height = popupH
                window.showAtLocation(this, Gravity.NO_GRAVITY, xOffset, yOffset)
            }
        }
    }

    private fun dismissPopup() {
        runCatching {
            if (popupWindow?.isShowing == true) {
                popupWindow?.dismiss()
            }
        }
    }

    private fun stopDeleteRepeat() {
        isDeletingHeld = false
        repeatHandler.removeCallbacks(deleteRepeatRunnable)
    }

    private fun performKeyHaptic() {
        if (currentSettings.hapticFeedbackEnabled) {
            performHapticFeedback(
                HapticFeedbackConstants.KEYBOARD_TAP,
                HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING
            )
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopDeleteRepeat()
        dismissPopup()
    }

    private fun createRoundedDrawable(
        fillColor: Int,
        strokeColor: Int,
        cornerRadiusDp: Float,
        strokeWidthDp: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            cornerRadius = dpF(cornerRadiusDp)
            setStroke(dpF(strokeWidthDp).roundToInt().coerceAtLeast(1), strokeColor)
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).roundToInt()

    private fun dpF(value: Float): Float =
        value * resources.displayMetrics.density

    companion object {
        private const val DELETE_INITIAL_DELAY_MS = 380L
        private const val DELETE_REPEAT_INTERVAL_MS = 55L
    }
}
