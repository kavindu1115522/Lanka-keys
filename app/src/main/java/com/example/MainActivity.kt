package com.example

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiAssistantViewModel
import com.example.cloud.SnippetRepository
import com.example.cloud.SnippetViewModel
import com.example.cloud.authStateFlow
import com.example.cloud.configureAppCheck
import com.example.cloud.signOut
import com.example.ime.ClipboardHistoryStore
import com.example.ime.KeyboardBackgroundHelper
import com.example.ime.KeyboardSettings
import com.example.ime.LankaKeysInputMethodService
import com.example.ime.LankaKeysPrefs
import com.example.ime.MostUsedEmojiStore
import com.example.ui.AuthScreen
import com.example.ui.ImeStatus
import com.example.ui.LankaKeysCompanionScreen
import com.example.ui.theme.LankaKeysTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {

    private lateinit var prefs: LankaKeysPrefs
    private lateinit var clipboardStore: ClipboardHistoryStore
    private lateinit var mostUsedEmojiStore: MostUsedEmojiStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before UI, ViewModels, or any Firebase operations.
        configureAppCheck(this, intent)

        prefs = LankaKeysPrefs(this)
        clipboardStore = ClipboardHistoryStore(this)
        mostUsedEmojiStore = MostUsedEmojiStore(this)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        setContent {
            LankaKeysTheme {
                val auth = remember { Firebase.auth }
                val currentUser by auth.authStateFlow()
                    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

                var imeStatus by remember { mutableStateOf(queryImeStatus()) }
                var settings by remember { mutableStateOf(prefs.load()) }
                var backgroundBitmap by remember {
                    mutableStateOf(
                        if (settings.hasBackgroundPhoto) {
                            KeyboardBackgroundHelper.loadBackgroundBitmap(this)
                        } else {
                            null
                        }
                    )
                }
                var clipboardItems by remember {
                    mutableStateOf(clipboardStore.syncFromSystemClipboard())
                }
                var mostUsedEmojis by remember {
                    mutableStateOf(mostUsedEmojiStore.getTopEmojis())
                }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null && KeyboardBackgroundHelper.saveBackgroundFromUri(this, uri)) {
                        val updated = settings.copy(hasBackgroundPhoto = true)
                        settings = updated
                        persistSettings(updated)
                        backgroundBitmap = KeyboardBackgroundHelper.loadBackgroundBitmap(this)
                    }
                }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            imeStatus = queryImeStatus()
                            settings = prefs.load()
                            clipboardItems = clipboardStore.syncFromSystemClipboard()
                            mostUsedEmojis = mostUsedEmojiStore.getTopEmojis()
                            backgroundBitmap = if (settings.hasBackgroundPhoto) {
                                KeyboardBackgroundHelper.loadBackgroundBitmap(this@MainActivity)
                            } else {
                                null
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                val openImeSettings: () -> Unit = {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                }
                val showImePicker: () -> Unit = {
                    val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.showInputMethodPicker()
                }

                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        imeStatus = imeStatus,
                        onOpenImeSettings = openImeSettings,
                        onShowImePicker = showImePicker,
                        onAuthSuccess = {}
                    )
                } else {
                    val uid = user.uid
                    val scope = rememberCoroutineScope()
                    val credentialManager = remember(this) { CredentialManager.create(this) }

                    key(uid) {
                        val snippetViewModel: SnippetViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val databaseId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(databaseId)
                                    SnippetViewModel(SnippetRepository(db), uid)
                                }
                            }
                        )
                        val geminiViewModel: GeminiAssistantViewModel = viewModel(key = uid)

                        val snippetState by snippetViewModel.uiState.collectAsStateWithLifecycle()
                        val mutationError by snippetViewModel.mutationError.collectAsStateWithLifecycle()
                        val isSavingSnippet by snippetViewModel.isSaving.collectAsStateWithLifecycle()
                        val geminiState by geminiViewModel.uiState.collectAsStateWithLifecycle()

                        LankaKeysCompanionScreen(
                            imeStatus = imeStatus,
                            settings = settings,
                            backgroundBitmap = backgroundBitmap,
                            clipboardItems = clipboardItems,
                            mostUsedEmojis = mostUsedEmojis,
                            userEmail = user.email,
                            geminiState = geminiState,
                            snippetState = snippetState,
                            snippetMutationError = mutationError,
                            isSavingSnippet = isSavingSnippet,
                            onRecordEmojiUsed = { emoji ->
                                mostUsedEmojis = mostUsedEmojiStore.recordEmojiUsed(emoji)
                            },
                            onOpenImeSettings = openImeSettings,
                            onShowImePicker = showImePicker,
                            onPickBackgroundPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveBackgroundPhoto = {
                                KeyboardBackgroundHelper.removeBackgroundPhoto(this)
                                val updated = settings.copy(hasBackgroundPhoto = false)
                                settings = updated
                                persistSettings(updated)
                                backgroundBitmap = null
                            },
                            onCopyText = { text ->
                                clipboardStore.copyToSystemClipboard(text)
                                clipboardItems = clipboardStore.getClips()
                            },
                            onPasteLatest = {
                                clipboardStore.syncFromSystemClipboard()
                                clipboardItems = clipboardStore.getClips()
                                clipboardStore.getSystemClipboardText() ?: clipboardItems.firstOrNull()
                            },
                            onClearClipboardHistory = {
                                clipboardStore.clearAll()
                                clipboardItems = emptyList()
                            },
                            onUpdateSettings = { updated ->
                                settings = updated
                                persistSettings(updated)
                            },
                            onRunAiAction = { action, input ->
                                geminiViewModel.runWritingAction(action, input)
                            },
                            onResetAi = {
                                geminiViewModel.reset()
                            },
                            onDismissSnippetError = {
                                snippetViewModel.clearMutationError()
                            },
                            onSaveSnippet = { title, content, category, onSaved ->
                                snippetViewModel.saveSnippet(title, content, category, onSaved)
                            },
                            onToggleSnippetPin = { snippet ->
                                snippetViewModel.togglePinned(snippet)
                            },
                            onDeleteSnippet = { snippetId ->
                                snippetViewModel.deleteSnippet(snippetId)
                            },
                            onSignOut = {
                                signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }
    }

    private fun persistSettings(updated: KeyboardSettings) {
        prefs.setLanguage(updated.activeLanguage)
        prefs.setHapticFeedback(updated.hapticFeedbackEnabled)
        prefs.setKeyPopup(updated.keyPopupEnabled)
        prefs.setShowNumberRow(updated.showNumberRow)
        prefs.setShowPillamBar(updated.showPillamBar)
        prefs.setHasBackgroundPhoto(updated.hasBackgroundPhoto)
        prefs.setBackgroundDimAlpha(updated.backgroundDimAlpha)
    }

    private fun queryImeStatus(): ImeStatus {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager
        val expectedComponent = ComponentName(this, LankaKeysInputMethodService::class.java)
        val expectedShortId = expectedComponent.flattenToShortString()
        val expectedFullId = expectedComponent.flattenToString()

        val enabledList = imm?.enabledInputMethodList.orEmpty()
        val isEnabled = enabledList.any { info ->
            info.packageName == packageName &&
                (info.id == expectedShortId || info.id == expectedFullId ||
                    info.serviceName == LankaKeysInputMethodService::class.java.name)
        }

        val currentDefaultId = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ).orEmpty()

        val isDefaultActive = currentDefaultId == expectedShortId ||
            currentDefaultId == expectedFullId ||
            currentDefaultId.endsWith("/${LankaKeysInputMethodService::class.java.name}")

        return ImeStatus(
            isEnabled = isEnabled,
            isDefaultActive = isDefaultActive
        )
    }
}
