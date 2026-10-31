package com.signkorean.app

import android.media.MediaMetadataRetriever
import androidx.media3.common.util.UnstableApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.signkorean.adapters.AssetPronunciationPlayer
import com.signkorean.adapters.BundleCatalog
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NativeMediaTest {
    @UnstableApi
    @Test
    fun missingAudioReportsErrorWithoutFallback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val error = CountDownLatch(1)
        val finished = AtomicBoolean(false)
        lateinit var player: AssetPronunciationPlayer
        instrumentation.runOnMainSync {
            player = AssetPronunciationPlayer(instrumentation.targetContext)
            player.play(
                "audio/absent.mp3",
                {
                    finished.set(true)
                    error.countDown()
                },
                { error.countDown() },
            )
        }
        try {
            assertTrue(error.await(10, TimeUnit.SECONDS))
            assertFalse(finished.get())
        } finally {
            instrumentation.runOnMainSync { player.close() }
        }
    }

    @UnstableApi
    @Test
    fun replacingPlaybackCannotDeliverOldCallback() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val catalog = BundleCatalog(instrumentation.targetContext)
        val done = CountDownLatch(1)
        val old = AtomicBoolean(false)
        val failed = AtomicBoolean(false)
        lateinit var player: AssetPronunciationPlayer
        instrumentation.runOnMainSync {
            player = AssetPronunciationPlayer(instrumentation.targetContext)
            player.play(requireNotNull(catalog.audio("약국")), { old.set(true) }, { old.set(true) })
            player.play(
                requireNotNull(catalog.audio("화장실")),
                { done.countDown() },
                {
                    failed.set(true)
                    done.countDown()
                },
            )
        }
        try {
            assertTrue(done.await(15, TimeUnit.SECONDS))
            assertFalse(old.get())
            assertFalse(failed.get())
        } finally {
            instrumentation.runOnMainSync { player.close() }
        }
    }

    @Test
    fun all123BundledMp3DecodeAndMapToAll180Cards() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val catalog = BundleCatalog(context)
        val files = catalog.cards.map { requireNotNull(catalog.audio(it.korean)) }.distinct()
        assertEquals(123, files.size)
        files.forEach { file ->
            val reader = MediaMetadataRetriever()
            try {
                context.assets.openFd(file).use {
                    reader.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                }
                assertTrue(
                    file,
                    (reader
                        .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 0) > 0,
                )
            } finally {
                reader.release()
            }
        }
    }

    @UnstableApi
    @Test
    fun originalThreeTrialWordsReachPlaybackEndWithoutTts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val catalog = BundleCatalog(context)
        for (word in listOf("약국", "화장실", "제육볶음")) {
            val done = CountDownLatch(1)
            val failed = AtomicBoolean(false)
            lateinit var player: AssetPronunciationPlayer
            instrumentation.runOnMainSync {
                player = AssetPronunciationPlayer(context)
                player.play(
                    requireNotNull(catalog.audio(word)),
                    { done.countDown() },
                    {
                        failed.set(true)
                        done.countDown()
                    },
                )
            }
            try {
                assertTrue("Playback timeout: $word", done.await(15, TimeUnit.SECONDS))
                assertFalse("Decoder failed: $word", failed.get())
            } finally {
                instrumentation.runOnMainSync { player.close() }
            }
        }
    }
}
