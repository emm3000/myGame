package com.emm.mygame.voice

import android.media.MediaMetadataRetriever
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

// MediaMetadataRetriever.setDataSource() throws a bare RuntimeException for a file it cannot read
@Suppress("TooGenericExceptionCaught")
internal fun recordedLengthOf(take: File): Duration? {
    val reader = MediaMetadataRetriever()
    return try {
        reader.setDataSource(take.path)
        reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.milliseconds
    } catch (_: RuntimeException) {
        null
    } finally {
        reader.release()
    }
}
