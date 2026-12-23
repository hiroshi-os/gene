package com.tom7.gene.ui.chat

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.tom7.gene.data.AudioRecorder
import com.tom7.gene.data.AudioTranscriptionWorker
import com.tom7.gene.data.GeneDatabase
import com.tom7.gene.data.transcribeAudioFile
import kotlinx.coroutines.delay

/** In-app mic capture driving [VoiceRecordingBar]. */
class VoiceCaptureState internal constructor(
    private val context: Context,
    private val recorder: AudioRecorder
) {
    var recording by mutableStateOf(false)
        private set
    var busy by mutableStateOf(false)
        private set
    var elapsedMs by mutableLongStateOf(0L)
        private set
    val amplitudes = mutableStateListOf<Float>()

    private var startedAt = 0L

    fun begin() {
        if (recording || busy) return
        amplitudes.clear()
        elapsedMs = 0L
        startedAt = System.currentTimeMillis()
        recording = recorder.start()
    }

    fun discard() {
        if (!recording) return
        recorder.stop()?.let { uri ->
            runCatching { context.contentResolver.delete(uri, null, null) }
            runCatching { java.io.File(uri.path ?: return@let).delete() }
        }
        recording = false
        elapsedMs = 0L
        amplitudes.clear()
    }

    /** Stop recording and return the file URI (null if failed). */
    fun finishUri(): Uri? {
        if (!recording) return null
        val uri = recorder.stop()
        recording = false
        return uri
    }

    suspend fun finishTranscript(): String? {
        busy = true
        return try {
            val uri = finishUri() ?: return null
            transcribeAudioFile(context, uri)
        } finally {
            busy = false
            elapsedMs = 0L
            amplitudes.clear()
        }
    }

    /** Memory path: save audio interaction + enqueue transcription. */
    fun finishAsMemory(db: GeneDatabase, personId: Long): Long? {
        val uri = finishUri() ?: return null
        val id = db.addAudioInteraction(personId, uri.toString())
        AudioTranscriptionWorker.enqueue(context, id, uri)
        elapsedMs = 0L
        amplitudes.clear()
        return id
    }

    internal fun tickSample() {
        if (!recording) return
        elapsedMs = System.currentTimeMillis() - startedAt
        amplitudes.add(recorder.amplitude())
        while (amplitudes.size > 48) amplitudes.removeAt(0)
    }

    fun release() {
        recorder.release()
        recording = false
    }
}

@Composable
fun rememberVoiceCaptureState(): VoiceCaptureState {
    val context = LocalContext.current
    val recorder = remember { AudioRecorder(context.applicationContext) }
    val state = remember { VoiceCaptureState(context.applicationContext, recorder) }

    DisposableEffect(Unit) {
        onDispose { state.release() }
    }

    LaunchedEffect(state.recording) {
        if (!state.recording) return@LaunchedEffect
        while (state.recording) {
            state.tickSample()
            delay(48)
        }
    }

    return state
}

@Composable
fun rememberMicPermissionLauncher(onGranted: () -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onGranted()
    }
    return {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            onGranted()
        } else {
            launcher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
}
