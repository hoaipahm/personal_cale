package com.moc.calendar.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.moc.calendar.R

class SoundEffectPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val soundPool: SoundPool
    private var tearSoundId: Int = 0
    private var loaded: Boolean = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(3)
            .setAudioAttributes(attrs)
            .build()
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == tearSoundId) {
                loaded = true
            }
        }
        tearSoundId = soundPool.load(appContext, R.raw.paper_tear, 1)
    }

    fun playPaperTear(enabled: Boolean) {
        if (!enabled || !loaded || tearSoundId == 0) return
        soundPool.play(tearSoundId, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun release() {
        soundPool.release()
    }
}
