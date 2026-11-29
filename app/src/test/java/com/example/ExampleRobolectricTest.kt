package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.ime.KeyboardLanguage
import com.example.ime.LankaKeysPrefs
import com.example.ime.MostUsedEmojiStore
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("LankaKeys", appName)
  }

  @Test
  fun `most used emoji store defaults and sorts by usage`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val store = MostUsedEmojiStore(context)
    store.clearHistory()

    assertEquals(
      listOf("😂", "❤️", "🙏", "😊", "🔥", "👍", "🥺", "😍"),
      store.getTopEmojis()
    )

    store.recordEmojiUsed("🥳")
    store.recordEmojiUsed("🚀")
    store.recordEmojiUsed("🚀")
    store.recordEmojiUsed("🦁")
    store.recordEmojiUsed("🦁")
    store.recordEmojiUsed("🦁")

    val top = store.getTopEmojis()
    assertEquals("🦁", top[0])
    assertEquals("🚀", top[1])
    assertEquals("🥳", top[2])

    val extra = listOf("🐶", "🍕", "⚽", "✈️", "💡", "🎉", "🌟", "☕", "🌺", "🎵")
    extra.forEach { store.recordEmojiUsed(it) }
    assertEquals(12, store.getTopEmojis().size)
  }

  @Test
  fun `default keyboard language is Sinhala direct typing`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val settings = LankaKeysPrefs(context).load()
    assertEquals(KeyboardLanguage.SINHALA, settings.activeLanguage)
  }
}
