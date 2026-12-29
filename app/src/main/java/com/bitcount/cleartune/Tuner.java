package com.bitcount.cleartune;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;
import android.util.Log;

/**
 * Microphone pitch detection.
 *
 * Originally this delegated to a 32-bit ARM native library
 * (libcleartune.so) that cannot load on modern 64-bit-only phones.
 * It now uses {@link PitchDetector}, a pure-Java FFT-autocorrelation
 * (NSDF) detector, keeping the same public API and delegate contract:
 * updatedFrequencyData(note, octave, noteFreq, centsOff, currentFreq, snr)
 * where note 0 = A, octave 4 contains A4 = calibration frequency, and
 * snr > 200 means "confident pitch" (the GUI's fade-in threshold).
 */
public class Tuner implements Runnable {
    public static final int ERROR_NO_SUPPORTED_SAMPLE_RATES = 1;
    public static final int SAMPLING_RATE_AUTOMATIC = -1;
    private static final String TAG = "Cleartune";
    private static final char[] HEX_CHARS =
            {'0', '1', '2', '3', '4', '5', '6', '7', '8', '9', 'A', 'B', 'C', 'D', 'E', 'F'};

    private static final int WINDOW = 8192;      // ~186 ms at 44.1 kHz: reaches ~27 Hz
    private static final int HOP = 1024;         // analyze every ~23 ms
    private static final float MIN_FREQ = 25.0f;
    private static final float MAX_FREQ = 4000.0f;
    private static final float MIN_CLARITY = 0.88f;
    private static final float MIN_RMS = 40.0f;  // int16 units; rejects room noise

    public interface TunerDelegate {
        void notifyContingencySampleRate(int rate);

        void notifyError(int error);

        void updatedFrequencyData(int note, int octave, float noteFreq,
                                  float centsOff, float currentFrequency,
                                  float signalNoiseRatio);
    }

    private final TunerDelegate delegate;
    private final float[] offsets = new float[12];
    private final float[] noteFrequencies = new float[12];
    private final float[] noteFrequencyLogs = new float[12];

    private volatile boolean running = false;
    private volatile boolean lockedToNote = false;
    private volatile int lockedNote = 0;
    private volatile int needleDamping = 6;
    private volatile int samplingRate = SAMPLING_RATE_AUTOMATIC;
    private volatile float calibrationFrequency = 440.0f;
    private Thread thread;

    public Tuner(TunerDelegate delegate) {
        this.delegate = delegate;
        setNeedleDamping(1);
        recalcNoteFrequencies();
    }

    public void setSamplingRate(int samplingRate) {
        this.samplingRate = samplingRate;
    }

    public float getNoteFrequency(int note, float centsOff, int octave) {
        float freq = noteFrequencies[note];
        while (octave > 4) {
            freq *= 2.0f;
            octave--;
        }
        while (octave < 4) {
            freq /= 2.0f;
            octave++;
        }
        return (float) (freq * Math.pow(Math.pow(2.0, 1.0 / 1200.0), centsOff));
    }

    public void setNeedleDamping(int damping) {
        // Same mapping as the original: 0 = none, 1 = medium, 2 = strong.
        needleDamping = (damping == 0) ? 0 : (damping == 1) ? 6 : 12;
    }

    public void setLockedToNote(boolean lockedToNote, int note) {
        this.lockedToNote = lockedToNote;
        this.lockedNote = note;
    }

    public float[] getBaseNoteFrequencies() {
        return noteFrequencies;
    }

    private synchronized void recalcNoteFrequencies() {
        for (int i = 0; i < 12; i++) {
            noteFrequencies[i] = (float) (calibrationFrequency
                    * Math.pow(Math.pow(2.0, 1.0 / 1200.0), (i * 100) + offsets[i]));
            noteFrequencyLogs[i] = (float) Math.log(noteFrequencies[i]);
        }
    }

    public synchronized void setCalibration(float calibrationFrequency) {
        this.calibrationFrequency = calibrationFrequency;
        recalcNoteFrequencies();
    }

    public synchronized void setTemperament(float[] offsets, int rootNote) {
        boolean changed = false;
        for (int i = 0; i < 12; i++) {
            int offset = i - rootNote;
            if (offset < 0) {
                offset += 12;
            }
            if (this.offsets[i] != offsets[offset]) {
                this.offsets[i] = offsets[offset];
                changed = true;
            }
        }
        if (changed) {
            recalcNoteFrequencies();
        }
    }

    public synchronized void start() {
        if (!running) {
            running = true;
            thread = new Thread(this, "Tuner");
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
        // Join outside the lock: the tuner thread may be in a delegate
        // callback, and start()/setCalibration() take the same lock.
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
        int[] rates = (samplingRate == 48000)
                ? new int[]{48000, 44100}
                : new int[]{44100, 48000};
        AudioRecord rec = null;
        int sampleRate = 0;
        for (int rate : rates) {
            rec = openRecorder(rate);
            if (rec != null) {
                sampleRate = rate;
                break;
            }
        }
        if (rec == null) {
            Log.d(TAG, "No supported sample rates!");
            delegate.notifyError(ERROR_NO_SUPPORTED_SAMPLE_RATES);
            running = false;
            return;
        }
        if (sampleRate < 44100) {
            delegate.notifyContingencySampleRate(sampleRate);
        }
        Log.d(TAG, "Recording at " + sampleRate + " source:" + rec.getAudioSource());

        PitchDetector detector = new PitchDetector(sampleRate, WINDOW, MIN_FREQ, MAX_FREQ);
        PitchDetector.Result result = new PitchDetector.Result();
        short[] history = new short[WINDOW];
        short[] chunk = new short[HOP];

        // Median-of-3 + log-domain smoothing, strength from needle damping.
        float[] recent = new float[3];
        int recentCount = 0;
        double smoothedLogFreq = 0;
        boolean haveSmoothed = false;
        int lostFrames = 0;

        try {
            rec.startRecording();
            while (running) {
                int read = 0;
                while (read < HOP && running) {
                    int n = rec.read(chunk, read, HOP - read);
                    if (n <= 0) {
                        break;
                    }
                    read += n;
                }
                if (read <= 0) {
                    // Permission revoked or recorder error: don't spin.
                    Log.d(TAG, "AudioRecord.read returned " + read);
                    break;
                }
                System.arraycopy(history, read, history, 0, WINDOW - read);
                System.arraycopy(chunk, 0, history, WINDOW - read, read);

                detector.analyze(history, 0, result);
                boolean confident = result.frequency > 0
                        && result.clarity >= MIN_CLARITY
                        && result.rms >= MIN_RMS;
                if (!confident) {
                    if (++lostFrames > 8) {
                        haveSmoothed = false;
                        recentCount = 0;
                    }
                    // snr 0 tells the GUI to fade the needle out.
                    delegate.updatedFrequencyData(0, 4, 0, 0, 0, 0);
                    continue;
                }
                lostFrames = 0;

                recent[recentCount % 3] = result.frequency;
                recentCount++;
                float freq = (recentCount >= 3) ? median3(recent) : result.frequency;

                double logFreq = Math.log(freq);
                if (!haveSmoothed
                        || Math.abs(logFreq - smoothedLogFreq) > Math.log(2) / 12.0) {
                    // New note (or first lock): snap instead of gliding.
                    smoothedLogFreq = logFreq;
                    haveSmoothed = true;
                } else {
                    double alpha = (needleDamping == 0) ? 1.0
                            : (needleDamping <= 6) ? 0.35 : 0.18;
                    smoothedLogFreq += alpha * (logFreq - smoothedLogFreq);
                }
                float displayFreq = (float) Math.exp(smoothedLogFreq);
                report(displayFreq, result.clarity);
            }
        } catch (Exception e) {
            Log.d(TAG, "Tuner crashed", e);
        } finally {
            try {
                if (rec.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop();
                }
            } catch (Exception ignored) {
            }
            rec.release();
            running = false;
        }
    }

    private AudioRecord openRecorder(int rate) {
        int minBuffer = AudioRecord.getMinBufferSize(
                rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuffer <= 0) {
            return null;
        }
        int bufferSize = Math.max(minBuffer, HOP * 4 * 2);
        // UNPROCESSED avoids AGC/noise-suppression mangling the pitch;
        // fall back to the plain mic if the device won't give it to us.
        int[] sources = {MediaRecorder.AudioSource.UNPROCESSED,
                MediaRecorder.AudioSource.MIC,
                MediaRecorder.AudioSource.DEFAULT};
        for (int source : sources) {
            try {
                AudioRecord rec = new AudioRecord(source, rate,
                        AudioFormat.CHANNEL_IN_MONO,
                        AudioFormat.ENCODING_PCM_16BIT, bufferSize);
                if (rec.getState() == AudioRecord.STATE_INITIALIZED) {
                    return rec;
                }
                rec.release();
            } catch (Exception e) {
                Log.d(TAG, "AudioSource " + source + " unavailable at " + rate);
            }
        }
        return null;
    }

    /** Map a frequency to note/octave/cents, honoring temperament + lock. */
    private void report(float freq, float clarity) {
        float calibration;
        float[] offs = new float[12];
        synchronized (this) {
            calibration = calibrationFrequency;
            System.arraycopy(offsets, 0, offs, 0, 12);
        }
        double approxSemitones = 12.0 * Math.log(freq / calibration) / Math.log(2);
        int bestK = 0;
        double bestCents = Double.MAX_VALUE;
        float bestTarget = 0;
        if (lockedToNote) {
            int note = ((lockedNote % 12) + 12) % 12;
            int k = note + 12 * (int) Math.round((approxSemitones - note) / 12.0);
            bestK = k;
            bestTarget = (float) (calibration
                    * Math.pow(2.0, (k * 100.0 + offs[note]) / 1200.0));
            bestCents = 1200.0 * Math.log(freq / bestTarget) / Math.log(2);
        } else {
            int center = (int) Math.round(approxSemitones);
            for (int k = center - 2; k <= center + 2; k++) {
                int note = ((k % 12) + 12) % 12;
                float target = (float) (calibration
                        * Math.pow(2.0, (k * 100.0 + offs[note]) / 1200.0));
                double cents = 1200.0 * Math.log(freq / target) / Math.log(2);
                if (Math.abs(cents) < Math.abs(bestCents)) {
                    bestCents = cents;
                    bestK = k;
                    bestTarget = target;
                }
            }
        }
        int note = ((bestK % 12) + 12) % 12;
        int octave = 4 + Math.floorDiv(bestK, 12);
        float cents = (float) Math.max(-600, Math.min(600, bestCents));
        // GUI fades in when snr > 200; scale clarity onto that contract.
        delegate.updatedFrequencyData(note, octave, bestTarget, cents, freq,
                clarity * 1000.0f);
    }

    private static float median3(float[] v) {
        float a = v[0], b = v[1], c = v[2];
        return Math.max(Math.min(a, b), Math.min(Math.max(a, b), c));
    }

    public static String toHexString(byte[] in, int off, int len) {
        if (in == null) {
            return null;
        }
        StringBuilder out = new StringBuilder((len * 3) - 1);
        for (int i = 0; i < len; i++) {
            if (i > 0) {
                out.append(' ');
            }
            out.append(HEX_CHARS[(in[i + off] >> 4) & 15]);
            out.append(HEX_CHARS[in[i + off] & 15]);
        }
        return out.toString();
    }
}
