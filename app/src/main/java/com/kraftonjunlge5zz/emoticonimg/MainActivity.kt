package com.kraftonjunlge5zz.emoticonimg

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.kraftonjunlge5zz.emoticonimg.data.Sticker
import com.kraftonjunlge5zz.emoticonimg.data.StickerStore
import com.kraftonjunlge5zz.emoticonimg.data.copyToClipboard
import com.kraftonjunlge5zz.emoticonimg.ui.LibraryScreen
import com.kraftonjunlge5zz.emoticonimg.ui.theme.EmoticonImgTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val store by lazy { StickerStore.get(this) }
    private val inputMethodManager by lazy { getSystemService(InputMethodManager::class.java) }
    private val imagePicker = registerForActivityResult(PickMultipleVisualMedia(), ::addImages)
    private var isKeyboardEnabled by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EmoticonImgTheme {
                val stickers by store.stickers.collectAsState()
                LibraryScreen(
                    stickers = stickers,
                    isKeyboardEnabled = isKeyboardEnabled,
                    onAdd = { imagePicker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
                    onCopy = ::copy,
                    onDelete = { ids -> lifecycleScope.launch { store.delete(ids) } },
                    onEnableKeyboard = {
                        startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onChooseKeyboard = inputMethodManager::showInputMethodPicker,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The user turns the keyboard on in system settings, so check again on every return.
        isKeyboardEnabled =
            inputMethodManager.enabledInputMethodList.any { it.packageName == packageName }
    }

    private fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        lifecycleScope.launch {
            val failed = store.add(uris)
            if (failed > 0) showToast(getString(R.string.import_failed, failed))
        }
    }

    private fun copy(sticker: Sticker) {
        copyToClipboard(this, sticker)
        // Android 13 and later confirm every copy on their own.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            showToast(getString(R.string.copied))
        }
    }

    private fun showToast(message: String) =
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
