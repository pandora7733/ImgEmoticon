package com.kraftonjunlge5zz.emoticonimg.keyboard

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.kraftonjunlge5zz.emoticonimg.MainActivity
import com.kraftonjunlge5zz.emoticonimg.data.Sticker
import com.kraftonjunlge5zz.emoticonimg.data.StickerStore
import com.kraftonjunlge5zz.emoticonimg.data.copyToClipboard
import com.kraftonjunlge5zz.emoticonimg.data.insertIntoEditor
import com.kraftonjunlge5zz.emoticonimg.ui.theme.EmoticonImgTheme
import kotlinx.coroutines.delay

/**
 * A keyboard whose keys are the registered images.
 *
 * Compose expects its window to belong to a lifecycle owner, which a service does not provide, so
 * this class supplies one that follows the visibility of the keyboard.
 */
class StickerKeyboardService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    /** When an image was last copied instead of inserted, or 0 when there is nothing to explain. */
    private var copiedAt by mutableLongStateOf(0)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let {
            it.setViewTreeLifecycleOwner(this)
            it.setViewTreeSavedStateRegistryOwner(this)
        }
        val store = StickerStore.get(this)
        return ComposeView(this).apply {
            setContent {
                EmoticonImgTheme {
                    val stickers by store.stickers.collectAsState()
                    LaunchedEffect(copiedAt) {
                        delay(COPY_NOTICE_MILLIS)
                        copiedAt = 0
                    }
                    KeyboardPanel(
                        stickers = stickers,
                        isCopyNoticeVisible = copiedAt != 0L,
                        onSend = ::send,
                        onSwitchBack = ::switchBack,
                        onAdd = ::openApp,
                        onBackspace = { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) },
                    )
                }
            }
        }
    }

    override fun onWindowShown() {
        super.onWindowShown()
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    override fun onWindowHidden() {
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        super.onWindowHidden()
    }

    override fun onDestroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    /** The default covers the whole chat with a text box in landscape. */
    override fun onEvaluateFullscreenMode() = false

    private fun send(sticker: Sticker) {
        if (insertIntoEditor(this, sticker, currentInputEditorInfo, currentInputConnection)) {
            copiedAt = 0
        } else {
            copyToClipboard(this, sticker)
            copiedAt = SystemClock.uptimeMillis()
        }
    }

    private fun switchBack() {
        if (switchToPreviousInputMethod() || switchToNextInputMethod(false)) return
        getSystemService(InputMethodManager::class.java).showInputMethodPicker()
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        requestHideSelf(0)
    }

    private companion object {
        const val COPY_NOTICE_MILLIS = 5_000L
    }
}
