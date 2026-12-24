package com.emm.mygame.voice

import android.media.MediaPlayer
import com.emm.mygame.core.model.voice.TakeName
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class TakePlayer(
    private val queue: CoroutineScope,
    private val newPlayer: () -> MediaPlayer,
    private val mark: PlayingMark,
) {

    private var playing: Playing? = null

    val take: TakeName?
        get() = playing?.take

    fun start(take: TakeName, sound: File, request: Int) {
        drop()
        val player: MediaPlayer = newPlayer()
        val releaseEnded: (MediaPlayer) -> Unit = { ended: MediaPlayer -> queue.launch { release(ended) } }
        if (!player.hasStartedFrom(sound, onEnd = releaseEnded)) return player.release()
        playing = Playing(player, request, take)
        mark.started(request)
    }

    fun drop() {
        val dropped: Playing = playing ?: return
        playing = null
        dropped.player.release()
        mark.ended(dropped.request)
    }

    private fun release(ended: MediaPlayer) {
        if (playing?.player === ended) return drop()
        ended.release()
    }

    private class Playing(val player: MediaPlayer, val request: Int, val take: TakeName)
}

private fun MediaPlayer.hasStartedFrom(take: File, onEnd: (MediaPlayer) -> Unit): Boolean = try {
    setDataSource(take.path)
    setOnCompletionListener(onEnd)
    setOnErrorListener { failed: MediaPlayer, _: Int, _: Int ->
        onEnd(failed)
        true
    }
    prepare()
    start()
    true
} catch (_: IOException) {
    false
} catch (_: IllegalStateException) {
    false
}
