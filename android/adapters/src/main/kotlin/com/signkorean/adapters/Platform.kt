package com.signkorean.adapters

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.signkorean.core.*
import java.time.LocalDate

class SystemDateProvider : DateProvider {
    override fun today() = LocalDate.now()

    override fun now() = System.currentTimeMillis()
}

class SystemRandomSource : RandomSource {
    override fun nextInt(bound: Int) = kotlin.random.Random.nextInt(bound)
}

class SystemMonotonicClock : MonotonicClock {
    override fun now() = android.os.SystemClock.elapsedRealtime()
}

class AndroidLocaleController(private val supported: Set<String>) : LocaleController {
    override fun current(): String {
        val explicit = AppCompatDelegate.getApplicationLocales().get(0)
        if (explicit != null)
            return explicit.toLanguageTag().takeIf { it in supported }
                ?: explicit.language.takeIf { it in supported }
                ?: "en"
        val list = android.content.res.Resources.getSystem().configuration.locales
        for (i in 0 until list.size()) {
            val l = list[i]
            l.toLanguageTag()
                .takeIf { it in supported }
                ?.let {
                    return it
                }
            l.language
                .takeIf { it in supported }
                ?.let {
                    return it
                }
        }
        return "en"
    }

    override fun set(locale: String) {
        require(locale in supported)
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(locale))
    }
}

@androidx.media3.common.util.UnstableApi
class AssetPronunciationPlayer(context: Context) : PronunciationPlayer {
    private val player = ExoPlayer.Builder(context.applicationContext).build()
    private var listener: Player.Listener? = null
    private var epoch = 0L

    override fun play(asset: String, onFinished: () -> Unit, onError: () -> Unit) {
        stop()
        val current = epoch
        val next =
            object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (current == epoch && state == Player.STATE_ENDED) {
                        stop()
                        onFinished()
                    }
                }

                override fun onPlaybackSuppressionReasonChanged(reason: Int) {
                    if (current == epoch && reason != Player.PLAYBACK_SUPPRESSION_REASON_NONE) {
                        stop()
                        onFinished()
                    }
                }

                override fun onPlayWhenReadyChanged(ready: Boolean, reason: Int) {
                    if (
                        current == epoch &&
                            !ready &&
                            (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS ||
                                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY)
                    ) {
                        stop()
                        onFinished()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (current == epoch) {
                        stop()
                        onError()
                    }
                }
            }
        listener = next
        player.addListener(next)
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            true,
        )
        try {
            player.setHandleAudioBecomingNoisy(true)
            player.setMediaItem(MediaItem.fromUri(Uri.parse("asset:///$asset")))
            player.prepare()
            player.play()
        } catch (_: Exception) {
            stop()
            onError()
        }
    }

    override fun stop() {
        epoch++
        listener?.let { player.removeListener(it) }
        listener = null
        player.stop()
        player.clearMediaItems()
    }

    override fun close() {
        stop()
        player.release()
    }
}
