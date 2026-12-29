import com.bitcount.cleartune.*;
import java.lang.reflect.*;
import java.util.*;

public class TestPitch {
    public static void main(String[] a) throws Exception {
        // PitchDetector is package-private; test via reflection-free copy? Use Class.forName
        Class<?> pd = Class.forName("com.bitcount.cleartune.PitchDetector");
        Class<?> res = Class.forName("com.bitcount.cleartune.PitchDetector$Result");
        Constructor<?> ctor = pd.getDeclaredConstructor(int.class,int.class,float.class,float.class);
        ctor.setAccessible(true);
        Object det = ctor.newInstance(44100, 8192, 25f, 4000f);
        Method analyze = pd.getDeclaredMethod("analyze", short[].class, int.class, res);
        analyze.setAccessible(true);
        Constructor<?> rc = res.getDeclaredConstructor(); rc.setAccessible(true);
        Field fF = res.getDeclaredField("frequency"); fF.setAccessible(true);
        Field fC = res.getDeclaredField("clarity"); fC.setAccessible(true);
        Field fR = res.getDeclaredField("rms"); fC.setAccessible(true); fR.setAccessible(true);

        double[] freqs = {27.5, 41.2, 82.41, 110, 146.83, 196, 261.63, 440, 442, 659.25, 880, 1318.5, 2093, 3520};
        Random rnd = new Random(42);
        for (double f : freqs) {
            for (int kind = 0; kind < 3; kind++) {
                short[] s = new short[8192];
                for (int i = 0; i < s.length; i++) {
                    double t = i / 44100.0, v = 0;
                    if (kind == 0) v = Math.sin(2*Math.PI*f*t);
                    else if (kind == 1) { // guitar-like harmonics, weak fundamental
                        v = 0.4*Math.sin(2*Math.PI*f*t) + 0.8*Math.sin(2*Math.PI*2*f*t+0.3)
                          + 0.5*Math.sin(2*Math.PI*3*f*t+1.1) + 0.25*Math.sin(2*Math.PI*4*f*t)
                          + 0.12*Math.sin(2*Math.PI*5*f*t+2.0);
                    } else { // harmonics + noise + decay
                        v = (Math.sin(2*Math.PI*f*t) + 0.6*Math.sin(2*Math.PI*2*f*t)
                          + 0.3*Math.sin(2*Math.PI*3*f*t)) * Math.exp(-t*2)
                          + 0.05*(rnd.nextDouble()*2-1);
                    }
                    s[i] = (short) Math.max(-32767, Math.min(32767, v * 9000));
                }
                Object r = analyze.invoke(det, s, 0, rc.newInstance());
                float est = fF.getFloat(r), clar = fC.getFloat(r);
                double cents = 1200*Math.log(est/f)/Math.log(2);
                System.out.printf("f=%8.2f kind=%d est=%9.3f cents=%7.2f clarity=%.3f %s%n",
                    f, kind, est, cents, clar, Math.abs(cents) < 5 ? "OK" : "** FAIL **");
            }
        }
        // silence and noise
        for (int kind = 0; kind < 2; kind++) {
            short[] s = new short[8192];
            if (kind == 1) for (int i=0;i<s.length;i++) s[i]=(short)(rnd.nextGaussian()*300);
            Object r = analyze.invoke(det, s, 0, rc.newInstance());
            System.out.printf("kind=%s est=%.2f clarity=%.3f rms=%.1f%n", kind==0?"silence":"noise",
                fF.getFloat(r), fC.getFloat(r), fR.getFloat(r));
        }
        // timing
        short[] s = new short[8192];
        for (int i=0;i<s.length;i++) s[i]=(short)(9000*Math.sin(2*Math.PI*110*i/44100.0));
        Object r = rc.newInstance();
        long t0=System.nanoTime(); int N=200;
        for(int i=0;i<N;i++) analyze.invoke(det,s,0,r);
        System.out.printf("analyze: %.2f ms/call%n",(System.nanoTime()-t0)/1e6/N);
    }
}
