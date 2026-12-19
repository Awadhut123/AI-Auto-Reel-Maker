
package com.autoreel.ai

import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.ChannelMixingAudioProcessor
import androidx.media3.common.audio.ChannelMixingMatrix
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.audio.ToInt16PcmAudioProcessor
import androidx.media3.common.util.UnstableApi

@UnstableApi
object VideoAudioFormat {

    private const val OUTPUT_SAMPLE_RATE = 48000
    private const val OUTPUT_CHANNELS = 2

    /**
     * Normalizes audio to:
     * 48 kHz, 16-bit PCM, stereo.
     *
     * Volume is applied independently for each track.
     */
    fun createAudioProcessors(
        volume: Float = 1f
    ): List<AudioProcessor> {

        val safeVolume = volume.coerceIn(0f, 1f)

        val channelMixer = ChannelMixingAudioProcessor()

        for (inputChannels in 1..8) {

            val coefficients = FloatArray(
                inputChannels * OUTPUT_CHANNELS
            )

            when (inputChannels) {

                1 -> {
                    coefficients[0] = safeVolume
                    coefficients[1] = safeVolume
                }

                2 -> {
                    coefficients[0] = safeVolume
                    coefficients[3] = safeVolume
                }

                else -> {
                    // Preserve the first two channels as stereo.
                    coefficients[0] = safeVolume
                    coefficients[3] = safeVolume
                }
            }

            channelMixer.putChannelMixingMatrix(
                ChannelMixingMatrix(
                    inputChannels,
                    OUTPUT_CHANNELS,
                    coefficients
                )
            )
        }

        val sampleRateProcessor = SonicAudioProcessor().apply {
            setOutputSampleRateHz(OUTPUT_SAMPLE_RATE)
        }

        return listOf(
            ToInt16PcmAudioProcessor(),
            sampleRateProcessor,
            channelMixer
        )
    }
}
