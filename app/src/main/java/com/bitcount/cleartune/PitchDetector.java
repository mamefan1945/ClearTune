package com.bitcount.cleartune;

/**
 * Pure-Java replacement for the original 32-bit ARM native pitch detector
 * (libcleartune.so, KISS-FFT based). Uses FFT-based autocorrelation with
 * NSDF normalization (McLeod Pitch Method style peak picking), which is
 * robust against the strong harmonics of real instruments.
 *
 * No Android dependencies, so it can be unit-tested on a desktop JVM.
 */
final class PitchDetector {

    static final class Result {
        float frequency;   // Hz, 0 if none
        float clarity;     // NSDF peak value, 0..1
        float rms;         // RMS level in int16 sample units
    }

    private final int sampleRate;
    private final int windowSize;
    private final int fftSize;
    private final int minTau;
    private final int maxTau;

    private final double[] re;
    private final double[] im;
    private final double[] prefixEnergy;
    private final double[] nsdf;

    PitchDetector(int sampleRate, int windowSize, float minFreq, float maxFreq) {
        this.sampleRate = sampleRate;
        this.windowSize = windowSize;
        int n = 1;
        while (n < windowSize * 2) {
            n <<= 1;
        }
        this.fftSize = n;
        this.minTau = Math.max(2, (int) Math.floor(sampleRate / maxFreq));
        this.maxTau = Math.min(windowSize - 2, (int) Math.ceil(sampleRate / minFreq));
        this.re = new double[fftSize];
        this.im = new double[fftSize];
        this.prefixEnergy = new double[windowSize + 1];
        this.nsdf = new double[maxTau + 2];
    }

    /**
     * Analyze {@code samples[offset .. offset+windowSize)}.
     * Returns a reused Result; frequency is 0 when no clear pitch is present.
     */
    Result analyze(short[] samples, int offset, Result out) {
        // Mean removal + energy prefix sums.
        double mean = 0;
        for (int i = 0; i < windowSize; i++) {
            mean += samples[offset + i];
        }
        mean /= windowSize;

        prefixEnergy[0] = 0;
        for (int i = 0; i < windowSize; i++) {
            double v = samples[offset + i] - mean;
            re[i] = v;
            im[i] = 0;
            prefixEnergy[i + 1] = prefixEnergy[i] + v * v;
        }
        for (int i = windowSize; i < fftSize; i++) {
            re[i] = 0;
            im[i] = 0;
        }
        out.rms = (float) Math.sqrt(prefixEnergy[windowSize] / windowSize);
        out.frequency = 0;
        out.clarity = 0;
        if (out.rms < 1.0f) {
            return out;
        }

        // Autocorrelation via FFT: r = IFFT(|FFT(x)|^2).
        fft(re, im, false);
        for (int i = 0; i < fftSize; i++) {
            re[i] = re[i] * re[i] + im[i] * im[i];
            im[i] = 0;
        }
        fft(re, im, true);

        // NSDF: nsdf[tau] = 2*r[tau] / m[tau],
        // m[tau] = sum_{j=0}^{N-tau-1} (x[j]^2 + x[j+tau]^2).
        double total = prefixEnergy[windowSize];
        for (int tau = 0; tau <= maxTau + 1; tau++) {
            double m = prefixEnergy[windowSize - tau] + (total - prefixEnergy[tau]);
            nsdf[tau] = (m > 0) ? (2.0 * re[tau] / m) : 0;
        }

        // Find the highest NSDF peak in range, then take the first peak
        // that reaches 90% of it (avoids octave-down errors while still
        // preferring the true fundamental over its harmonics).
        double highest = 0;
        for (int tau = minTau; tau <= maxTau; tau++) {
            if (nsdf[tau] > nsdf[tau - 1] && nsdf[tau] >= nsdf[tau + 1]
                    && nsdf[tau] > highest) {
                highest = nsdf[tau];
            }
        }
        if (highest <= 0) {
            return out;
        }
        double threshold = 0.9 * highest;
        int bestTau = -1;
        for (int tau = minTau; tau <= maxTau; tau++) {
            if (nsdf[tau] > nsdf[tau - 1] && nsdf[tau] >= nsdf[tau + 1]
                    && nsdf[tau] >= threshold) {
                bestTau = tau;
                break;
            }
        }
        if (bestTau < 0) {
            return out;
        }

        // Parabolic interpolation for sub-sample period accuracy.
        double alpha = nsdf[bestTau - 1];
        double beta = nsdf[bestTau];
        double gamma = nsdf[bestTau + 1];
        double shift = 0;
        double denom = alpha - 2 * beta + gamma;
        if (denom != 0) {
            shift = 0.5 * (alpha - gamma) / denom;
            if (shift > 1) shift = 1;
            if (shift < -1) shift = -1;
        }
        double period = bestTau + shift;
        out.frequency = (float) (sampleRate / period);
        out.clarity = (float) Math.max(0, Math.min(1, beta));
        return out;
    }

    /** Iterative radix-2 FFT. Inverse transform is scaled by 1/n. */
    private static void fft(double[] re, double[] im, boolean inverse) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                double t = re[i]; re[i] = re[j]; re[j] = t;
                t = im[i]; im[i] = im[j]; im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = 2 * Math.PI / len * (inverse ? 1 : -1);
            double wlenRe = Math.cos(ang);
            double wlenIm = Math.sin(ang);
            for (int i = 0; i < n; i += len) {
                double wRe = 1, wIm = 0;
                for (int j = 0; j < len / 2; j++) {
                    int u = i + j;
                    int v = i + j + len / 2;
                    double vRe = re[v] * wRe - im[v] * wIm;
                    double vIm = re[v] * wIm + im[v] * wRe;
                    re[v] = re[u] - vRe;
                    im[v] = im[u] - vIm;
                    re[u] += vRe;
                    im[u] += vIm;
                    double nextWRe = wRe * wlenRe - wIm * wlenIm;
                    wIm = wRe * wlenIm + wIm * wlenRe;
                    wRe = nextWRe;
                }
            }
        }
        if (inverse) {
            for (int i = 0; i < n; i++) {
                re[i] /= n;
                im[i] /= n;
            }
        }
    }
}
