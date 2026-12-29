package com.bitcount.cleartune;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;
import android.util.Log;

/**
 * Reference-tone generator. Originally synthesized in the 32-bit ARM
 * native library; now pure Java with the same public API and waveforms
 * (0 sine, 1 triangle, 2 square, 3 sawtooth).
 */
public class PitchPipe implements Runnable {
    public static final int ERROR_NO_SUPPORTED_SAMPLE_RATES = 1;
    public static final int SINE = 0;
    public static final int TRIANGLE = 1;
    public static final int SQUARE = 2;
    public static final int SAWTOOTH = 3;
    private static final String TAG = "Cleartune";
    private static final int SAMPLE_RATE = 44100;
    private static final int BUFFER_SAMPLES = 1024;

    public interface PitchPipeDelegate {
        void pitchPipeError(int error);
    }

    private final PitchPipeDelegate delegate;
    private volatile boolean running = false;
    private volatile float frequency = 440.0f;
    private volatile int waveform = SINE;
    private Thread thread;

    public PitchPipe(PitchPipeDelegate delegate) {
        this.delegate = delegate;
    }

    public void setWaveform(int waveform) {
        this.waveform = waveform;
    }

    public void setFrequency(float freq) {
        this.frequency = freq;
    }

    public synchronized void start() {
        if (!running) {
            running = true;
            thread = new Thread(this, "Pitch Pipe");
            thread.setPriority(Thread.MAX_PRIORITY);
            thread.start();
        }
    }

    public void stop() {
        Thread t;
        synchronized (this) {
            if (!running) {
                return;
            }
            running = false;
            t = thread;
        }
        boolean retry = true;
        while (retry) {
            try {
                t.join();
                retry = false;
            } catch (InterruptedException e) {
                // keep joining, as the original did
            }
        }
    }

    @Override
    public void run() {
        int minBuffer = AudioTrack.getMinBufferSize(SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuffer <= 0) {
            delegate.pitchPipeError(ERROR_NO_SUPPORTED_SAMPLE_RATES);
            running = false;
            return;
        }
        AudioTrack player;
        try {
            player = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(Math.max(minBuffer, BUFFER_SAMPLES * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
        } catch (Exception e) {
            Log.d(TAG, "Pitch pipe crashed", e);
            delegate.pitchPipeError(ERROR_NO_SUPPORTED_SAMPLE_RATES);
            running = false;
            return;
        }
        if (player.getState() != AudioTrack.STATE_INITIALIZED) {
            player.release();
            delegate.pitchPipeError(ERROR_NO_SUPPORTED_SAMPLE_RATES);
            running = false;
            return;
        }

        short[] buf = new short[BUFFER_SAMPLES];
        double phase = 0;          // cycles, continuous across buffers
        double gain = 0;           // short fade in/out avoids clicks
        double lowpass = 0;        // softens square/saw aliasing harshness
        try {
            player.play();
            while (running) {
                float freq = frequency;
                int wave = waveform;
                double phaseInc = freq / SAMPLE_RATE;
                double amplitude = (wave == SQUARE || wave == SAWTOOTH) ? 0.28 : 0.6;
                for (int i = 0; i < buf.length; i++) {
                    gain += ((running ? 1.0 : 0.0) - gain) * 0.002;
                    double p = phase - Math.floor(phase);
                    double v;
                    switch (wave) {
                        case TRIANGLE:
                            v = 2.0 * Math.abs(2.0 * p - 1.0) - 1.0;
                            break;
                        case SQUARE:
                            v = (p < 0.5) ? 1.0 : -1.0;
                            break;
                        case SAWTOOTH:
                            v = 2.0 * p - 1.0;
                            break;
                        case SINE:
                        default:
                            v = Math.sin(2.0 * Math.PI * p);
                            break;
                    }
                    if (wave == SQUARE || wave == SAWTOOTH) {
                        lowpass += 0.35 * (v - lowpass);
                        v = lowpass;
                    } else {
                        lowpass = v;
                    }
                    buf[i] = (short) (v * amplitude * gain * 32767);
                    phase += phaseInc;
                    if (phase > 1e6) {
                        phase -= Math.floor(phase);
                    }
                }
                int written = player.write(buf, 0, buf.length);
                if (written < 0) {
                    Log.d(TAG, "AudioTrack.write returned " + written);
                    break;
                }
            }
        } catch (Exception e) {
            Log.d(TAG, "Pitch pipe crashed", e);
        } finally {
            try {
                player.pause();
                player.flush();
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            running = false;
        }
    }
}
