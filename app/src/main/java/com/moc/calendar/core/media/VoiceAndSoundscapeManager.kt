package com.moc.calendar.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import com.moc.calendar.data.settings.SoundscapeTrack
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Offline synthesized ambient soundscape engine (Rain on Paper, Typewriter Room,
 * Warm Vinyl Hum, Night Crickets) + voice note recorder/player.
 */
class SoundscapeEngine {
    @Volatile
    private var playingThread: Thread? = null
    @Volatile
    private var isPlaying = false
    @Volatile
    private var currentVolume = 0.5f

    fun start(track: SoundscapeTrack, volume: Float) {
        stop()
        if (track == SoundscapeTrack.NONE) return
        currentVolume = volume.coerceIn(0f, 1f)
        isPlaying = true

        playingThread = Thread {
            val sr = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sr,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val buf = ShortArray(1024)
            val rng = Random(1986)
            var lp = 0.0
            var phase = 0L

            runCatching {
                audioTrack.play()
                while (isPlaying) {
                    val vol = currentVolume * 0.45f
                    for (i in buf.indices) {
                        val t = phase / sr.toDouble()
                        val sample = when (track) {
                            SoundscapeTrack.PAPER_RAIN -> {
                                val white = rng.nextDouble(-1.0, 1.0)
                                lp = lp * 0.86 + white * 0.14
                                lp * 0.75
                            }
                            SoundscapeTrack.TYPEWRITER_ROOM -> {
                                val roomHum = 0.08 * sin(2 * PI * 110.0 * t) + rng.nextDouble(-0.08, 0.08)
                                val click = if ((phase % 6500L) < 35L) rng.nextDouble(-0.7, 0.7) else 0.0
                                roomHum + click * 0.45
                            }
                            SoundscapeTrack.WARM_VINYL -> {
                                val hum = 0.15 * sin(2 * PI * 55.0 * t) + 0.07 * sin(2 * PI * 110.0 * t)
                                val crackle = if (rng.nextInt(900) == 0) rng.nextDouble(-0.65, 0.65) else rng.nextDouble(-0.04, 0.04)
                                hum + crackle
                            }
                            SoundscapeTrack.NIGHT_CRICKETS -> {
                                val pulse = if (((phase / 4400L) % 4L) < 2L) 1.0 else 0.12
                                val chirp = 0.25 * pulse * sin(2 * PI * 4100.0 * t) * sin(2 * PI * 18.0 * t)
                                chirp + rng.nextDouble(-0.04, 0.04)
                            }
                            SoundscapeTrack.NONE -> 0.0
                        }
                        buf[i] = (sample * vol * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
                        phase++
                    }
                    audioTrack.write(buf, 0, buf.size)
                }
                audioTrack.stop()
            }
            audioTrack.release()
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun updateVolume(volume: Float) {
        currentVolume = volume.coerceIn(0f, 1f)
    }

    fun stop() {
        isPlaying = false
        playingThread?.join(250)
        playingThread = null
    }
}

class VoiceNoteHelper(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activePath: String? = null

    fun startRecording(): String? {
        stopRecording()
        val dir = File(context.filesDir, "voice_notes").apply { mkdirs() }
        val file = File(dir, "moc_voice_${System.currentTimeMillis()}.m4a")
        return runCatching {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setOutputFile(file.absolutePath)
            mr.prepare()
            mr.start()
            recorder = mr
            activePath = file.absolutePath
            activePath
        }.getOrNull()
    }

    fun stopRecording(): String? {
        val path = activePath
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        return path
    }

    fun play(path: String, onCompleted: () -> Unit = {}) {
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                setOnCompletionListener { onCompleted() }
                prepare()
                start()
            }
            player = mp
        }
    }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }
}
