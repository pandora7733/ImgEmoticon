package com.kraftonjunlge5zz.emoticonimg

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.kraftonjunlge5zz.emoticonimg.data.Sticker
import com.kraftonjunlge5zz.emoticonimg.data.StickerStore
import com.kraftonjunlge5zz.emoticonimg.keyboard.KeyboardPanel
import com.kraftonjunlge5zz.emoticonimg.ui.LibraryScreen
import com.kraftonjunlge5zz.emoticonimg.ui.theme.EmoticonImgTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreensTest {
    @get:Rule
    val compose = createComposeRule()

    private val calls = mutableListOf<Any>()
    private lateinit var view: View

    @OptIn(DelicateCoilApi::class)
    @Before
    fun setUp() {
        // Robolectric's native runtime aborts when Coil decodes on its worker threads.
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication())
                .coroutineContext(Dispatchers.Main.immediate)
                .build()
        )
    }

    @Test
    fun emptyLibraryExplainsWhatToDo() {
        showLibrary(emptyList(), isKeyboardEnabled = false)

        compose.onNodeWithText("아직 이모티콘이 없어요").assertIsDisplayed()
        compose.onNodeWithText("키보드 켜기").performClick()
        compose.onNodeWithContentDescription("이미지 추가").performClick()
        assertEquals(listOf("enable", "add"), calls)
        capture("library_empty")
    }

    @Test
    fun tappingAnImageCopiesIt() {
        val stickers = stickers()
        showLibrary(stickers)

        compose.onNodeWithContentDescription("이모티콘 2").performClick()

        assertEquals(listOf<Any>(stickers[1]), calls)
        capture("library")
    }

    @Test
    fun longPressSelectsAndDeletesAfterConfirming() {
        val stickers = stickers()
        showLibrary(stickers)

        compose.onNodeWithContentDescription("이모티콘 1").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("이모티콘 3").performClick()
        compose.onNodeWithText("2개 선택").assertIsDisplayed()
        capture("library_selecting")
        compose.onNodeWithContentDescription("삭제").performClick()
        assertEquals(emptyList<Any>(), calls)
        compose.onNodeWithText("삭제").performClick()

        assertEquals(listOf<Any>(setOf(stickers[0].id, stickers[2].id)), calls)
        compose.onNodeWithText("내 이모티콘").assertIsDisplayed()
    }

    @Test
    fun keyboardSendsTheTappedImage() {
        val stickers = stickers()
        showKeyboard(stickers)

        compose.onNodeWithContentDescription("이모티콘 3").performClick()
        compose.onNodeWithContentDescription("원래 키보드로 돌아가기").performClick()
        compose.onNodeWithContentDescription("지우기").performClick()

        assertEquals(listOf(stickers[2], "back", "backspace"), calls)
        capture("keyboard")
    }

    @Test
    fun keyboardExplainsWhenTheImageWasOnlyCopied() {
        showKeyboard(stickers(), isCopyNoticeVisible = true)

        compose.onNodeWithText("복사했어요", substring = true).assertIsDisplayed()
        capture("keyboard_copied")
    }

    private fun showLibrary(stickers: List<Sticker>, isKeyboardEnabled: Boolean = true) = show {
        LibraryScreen(
            stickers = stickers,
            isKeyboardEnabled = isKeyboardEnabled,
            onAdd = { calls += "add" },
            onCopy = { calls += it },
            onDelete = { calls.add(it) },
            onEnableKeyboard = { calls += "enable" },
            onChooseKeyboard = { calls += "choose" },
        )
    }

    private fun showKeyboard(stickers: List<Sticker>, isCopyNoticeVisible: Boolean = false) = show {
        KeyboardPanel(
            stickers = stickers,
            isCopyNoticeVisible = isCopyNoticeVisible,
            onSend = { calls += it },
            onSwitchBack = { calls += "back" },
            onAdd = { calls += "add" },
            onBackspace = { calls += "backspace" },
        )
    }

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        view = LocalView.current
        EmoticonImgTheme(dynamicColor = false, content = content)
    }

    private fun stickers(): List<Sticker> {
        val provider = Robolectric.setupContentProvider(TestImageProvider::class.java, TEST_AUTHORITY)
        val colors = listOf(Color.RED, Color.BLUE, Color.GREEN, Color.MAGENTA, Color.CYAN, Color.YELLOW)
        val uris = List(18) { i ->
            val (width, height) = listOf(120 to 120, 200 to 90, 90 to 160)[i % 3]
            val format = if (i % 2 == 0) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val type = if (i % 2 == 0) "image/png" else "image/jpeg"
            provider.put("$i", type, imageBytes(colors[i % colors.size], width, height, format))
        }
        val store = StickerStore(RuntimeEnvironment.getApplication())
        runBlocking { store.add(uris) }
        return store.stickers.value
    }

    /** Saves what is on screen when SCREENSHOT_DIR is set, to look at the design without a device. */
    private fun capture(name: String) {
        val dir = System.getenv("SCREENSHOT_DIR") ?: return
        compose.waitForIdle()
        val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { view.draw(Canvas(image)) }
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
