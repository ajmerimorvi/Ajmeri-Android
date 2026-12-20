package com.example.feature.chat

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

/**
 * Inspects content URI metadata (MIME type + byte size) without loading the full image into RAM.
 */
fun inspectUriMetadata(context: Context, uri: Uri): Pair<String?, Long> {
    val resolver = context.contentResolver
    val mimeType = resolver.getType(uri)
    val size = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
            } else -1L
        } ?: -1L
    }.getOrDefault(-1L)
    if (size >= 0L) return mimeType to size
    // Fallback for file:// or providers that omit OpenableColumns.SIZE
    val fallbackSize = runCatching {
        resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
    }.getOrDefault(-1L)
    return mimeType to fallbackSize.coerceAtLeast(0L)
}

/**
 * Creates a temporary file in `cacheDir/chat_camera/` and returns its FileProvider URI.
 */
fun createChatCameraTempUri(context: Context): Pair<File, Uri> {
    val dir = File(context.cacheDir, "chat_camera").apply { mkdirs() }
    val photoFile = File.createTempFile("chat_cam_${System.currentTimeMillis()}_", ".jpg", dir)
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        photoFile,
    )
    return photoFile to uri
}

/**
 * Safe MediaRecorder wrapper for voice notes:
 * - AAC / M4A at 32 kbps mono (60 seconds ~ 240 KB, well under the 1 MB limit).
 * - Hard stop at [CHAT_VOICE_MAX_SEC] seconds.
 * - Guaranteed release() on stop, cancel, error, or dispose.
 */
class VoiceRecorderController(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onAutoStopped: (File, Int) -> Unit,
) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var timerJob: Job? = null
    private var startTimeMs: Long = 0L

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _elapsedSec = MutableStateFlow(0)
    val elapsedSec: StateFlow<Int> = _elapsedSec.asStateFlow()

    fun start(): Result<Unit> {
        stopAndReleaseInternal(deleteFile = true)
        return runCatching {
            val file = File.createTempFile("chat_voice_${System.currentTimeMillis()}_", ".m4a", context.cacheDir)
            val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            newRecorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(22050)
                setAudioEncodingBitRate(32000)
                setAudioChannels(1)
                setMaxDuration(CHAT_VOICE_MAX_SEC * 1000)
                setOutputFile(file.absolutePath)
                setOnInfoListener { _, what, _ ->
                    if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_DURATION_REACHED) {
                        val finished = stopForSend()
                        if (finished != null) {
                            onAutoStopped(finished.first, CHAT_VOICE_MAX_SEC)
                        }
                    }
                }
                prepare()
                start()
            }
            recorder = newRecorder
            outputFile = file
            startTimeMs = System.currentTimeMillis()
            _elapsedSec.value = 0
            _isRecording.value = true

            timerJob = scope.launch(Dispatchers.Main) {
                while (isActive && _isRecording.value) {
                    delay(250L)
                    val sec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt()
                    _elapsedSec.value = clampVoiceDurationSec(sec)
                    if (sec >= CHAT_VOICE_MAX_SEC) {
                        val finished = stopForSend()
                        if (finished != null) {
                            onAutoStopped(finished.first, CHAT_VOICE_MAX_SEC)
                        }
                        break
                    }
                }
            }
        }.onFailure {
            stopAndReleaseInternal(deleteFile = true)
        }
    }

    /**
     * Stops recording and returns `(file, durationSec)` ready for upload, or null if invalid.
     */
    fun stopForSend(): Pair<File, Int>? {
        val rec = recorder ?: return null
        val file = outputFile ?: return null
        val rawSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(1)
        val duration = clampVoiceDurationSec(rawSec)
        timerJob?.cancel()
        timerJob = null
        recorder = null
        outputFile = null
        _isRecording.value = false
        _elapsedSec.value = 0

        val stoppedCleanly = runCatching {
            rec.stop()
        }.isSuccess
        runCatching { rec.reset() }
        runCatching { rec.release() }

        return if (stoppedCleanly && file.exists() && file.length() > 0L) {
            file to duration
        } else {
            runCatching { file.delete() }
            null
        }
    }

    fun cancel() {
        stopAndReleaseInternal(deleteFile = true)
    }

    fun release() {
        stopAndReleaseInternal(deleteFile = true)
    }

    private fun stopAndReleaseInternal(deleteFile: Boolean) {
        timerJob?.cancel()
        timerJob = null
        val rec = recorder
        val file = outputFile
        recorder = null
        outputFile = null
        _isRecording.value = false
        _elapsedSec.value = 0
        if (rec != null) {
            runCatching { rec.stop() }
            runCatching { rec.reset() }
            runCatching { rec.release() }
        }
        if (deleteFile && file != null) {
            runCatching { file.delete() }
        }
    }
}

/**
 * Single active MediaPlayer controller for playing ImageKit CDN voice notes in the chat feed.
 */
data class VoicePlaybackState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val progress: Float = 0f,
    val currentPositionSec: Int = 0,
    val durationSec: Int = 0,
)

class VoicePlayerController(
    private val scope: CoroutineScope,
) {
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    fun togglePlayPause(messageId: String, url: String) {
        val current = _state.value
        val player = mediaPlayer

        if (current.activeMessageId == messageId && player != null && !current.isPreparing) {
            if (current.isPlaying) {
                runCatching { player.pause() }
                progressJob?.cancel()
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { player.start() }
                _state.value = current.copy(isPlaying = true)
                startProgressLoop()
            }
            return
        }

        releasePlayer()
        if (url.isBlank()) return

        _state.value = VoicePlaybackState(
            activeMessageId = messageId,
            isPreparing = true,
            isPlaying = false,
        )

        val mp = MediaPlayer()
        mediaPlayer = mp
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            mp.setDataSource(url)
            mp.setOnPreparedListener { readyPlayer ->
                val durMs = readyPlayer.duration.coerceAtLeast(1)
                readyPlayer.start()
                _state.value = VoicePlaybackState(
                    activeMessageId = messageId,
                    isPlaying = true,
                    isPreparing = false,
                    progress = 0f,
                    currentPositionSec = 0,
                    durationSec = (durMs / 1000).coerceAtLeast(1),
                )
                startProgressLoop()
            }
            mp.setOnCompletionListener {
                progressJob?.cancel()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    progress = 0f,
                    currentPositionSec = 0,
                )
            }
            mp.setOnErrorListener { _, _, _ ->
                releasePlayer()
                true
            }
            mp.prepareAsync()
        }.onFailure {
            releasePlayer()
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (!playing) break
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val dur = runCatching { mp.duration }.getOrDefault(1).coerceAtLeast(1)
                _state.value = _state.value.copy(
                    isPlaying = true,
                    progress = (pos.toFloat() / dur.toFloat()).coerceIn(0f, 1f),
                    currentPositionSec = pos / 1000,
                    durationSec = (dur / 1000).coerceAtLeast(1),
                )
                delay(150L)
            }
        }
    }

    fun releasePlayer() {
        progressJob?.cancel()
        progressJob = null
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        _state.value = VoicePlaybackState()
    }
}
