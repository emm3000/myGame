package com.emm.mygame.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.emm.mygame.core.model.learning.talk.TalkTask
import com.emm.mygame.core.model.voice.KeptTalk
import com.emm.mygame.core.model.voice.PhoneRecorder
import com.emm.mygame.core.model.voice.PhoneSound
import com.emm.mygame.core.model.voice.TakeEnd
import com.emm.mygame.core.model.voice.TakeName
import com.emm.mygame.core.model.voice.TakeStart
import com.emm.mygame.core.model.voice.TalkTakes
import java.io.File
import kotlin.time.Duration
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class MediaPhoneRecorder(
    private val context: Context,
    newRecorder: () -> MediaRecorder,
    newPlayer: () -> MediaPlayer,
    dispatcher: CoroutineDispatcher,
    private val lengthOf: (File) -> Duration?,
) : PhoneRecorder, TalkTakes {

    private val queue: CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher.limitedParallelism(1))

    private val files: TakeFiles by lazy { TakeFiles(context.noBackupFilesDir) }

    private val microphone: TakeRecorder by lazy { TakeRecorder(context, queue, newRecorder, files, lengthOf) }

    private val mark = PlayingMark()

    private val player = TakePlayer(queue, newPlayer, mark)

    override val isAllowed: Boolean
        get() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    override val isSounding: StateFlow<Boolean> = mark.isSounding

    override suspend fun freeBytes(): Long = answerOf { files.freeBytes }

    override suspend fun holdsTake(take: TakeName): Boolean = answerOf { files.of(take).exists() }

    override suspend fun record(take: TakeName, longest: Duration, onEnded: () -> Unit): TakeStart {
        var started: Recording? = null
        val start: TakeStart = answerOf {
            player.drop()
            microphone.start(take, longest, onEnded).also { started = microphone.current }
        }
        if (started?.startsSilenced() != true) return start
        answerOf { if (microphone.current === started) microphone.dropUnfinishedTake() }
        return TakeStart.MicrophoneBusy
    }

    override suspend fun stop(): TakeEnd = answerOf { microphone.end() }

    override suspend fun dropTake() {
        answerOf { microphone.dropUnfinishedTake() }
    }

    override fun play(take: TakeName): PhoneSound {
        val request: Int = mark.newRequest()
        queue.launch { player.start(take, files.of(take), request) }
        return PhoneSound { if (mark.isLatest(request)) stopPlaying() }
    }

    override fun stopPlaying() {
        mark.newRequest()
        queue.launch { player.drop() }
    }

    override fun deleteTakes() {
        queue.launch {
            player.drop()
            microphone.dropRecording()
            files.deleteAll()
        }
    }

    override suspend fun keep(task: TalkTask, finishedAt: Instant): Boolean =
        answerOf { files.talks.keep(task, finishedAt) }

    override suspend fun lastOf(task: TalkTask): KeptTalk? = answerOf { files.talks.lastOf(task, lengthOf) }

    override fun delete(take: TakeName.OfTalk) {
        queue.launch { files.of(take).delete() }
    }

    override fun deleteUnfinished() {
        queue.launch {
            val recorded: TakeName? = microphone.current?.take
            if (player.take is TakeName.OfTalk) player.drop()
            if (recorded == null || recorded is TakeName.OfTalk) microphone.dropUnfinishedTake()
            files.talks.deleteUnfinished()
        }
    }

    override fun deleteKept(task: TalkTask) {
        queue.launch {
            val played: TakeName? = player.take
            if (played is TakeName.OfKeptTalk && played.task == task) player.drop()
            files.talks.deleteKept(task)
        }
    }

    private suspend fun <T> answerOf(work: () -> T): T = queue.async { work() }.await()
}
