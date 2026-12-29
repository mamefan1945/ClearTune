package com.bitcount.cleartune;

import android.content.Context;
import android.content.res.Resources;
import android.util.Log;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.Arrays;

/* loaded from: classes.dex */
public class TemperamentManager {
    private Temperament[] customTemperaments;
    private Temperament[] defaultTemperaments;
    private Context mContext;

    TemperamentManager(Context context) throws Resources.NotFoundException, IOException {
        this.mContext = context;
        loadDefaultTemperaments();
        loadCustomTemperaments();
    }

    private void loadDefaultTemperaments() throws Resources.NotFoundException {
        String[] temperamentNames = this.mContext.getResources().getStringArray(R.array.temperamentNames);
        String[] temperamentOffsets = this.mContext.getResources().getStringArray(R.array.temperamentValues);
        this.defaultTemperaments = new Temperament[temperamentOffsets.length];
        for (int i = 0; i < temperamentOffsets.length; i++) {
            Temperament temperament = new Temperament();
            float[] offsets = new float[12];
            String[] offsetStrings = temperamentOffsets[i].split(",");
            for (int j = 0; j < 12; j++) {
                offsets[j] = Float.valueOf(offsetStrings[j]).floatValue();
            }
            temperament.name = temperamentNames[i];
            temperament.offsets = offsets;
            this.defaultTemperaments[i] = temperament;
        }
    }

    private void loadCustomTemperaments() throws IOException {
        FileInputStream f = null;
        try {
            try {
                try {
                    f = this.mContext.openFileInput("custom_temperaments");
                    ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(f));
                    this.customTemperaments = (Temperament[]) in.readObject();
                    Arrays.sort(this.customTemperaments);
                    if (f != null) {
                        try {
                            f.close();
                        } catch (Exception e) {
                        }
                    }
                } catch (FileNotFoundException e2) {
                    this.customTemperaments = new Temperament[0];
                    if (f != null) {
                        try {
                            f.close();
                        } catch (Exception e3) {
                        }
                    }
                }
            } catch (Exception e4) {
                Log.d("Cleartune", "Could not load custom temperaments", e4);
                this.customTemperaments = new Temperament[0];
                if (f != null) {
                    try {
                        f.close();
                    } catch (Exception e5) {
                    }
                }
            }
        } catch (Throwable th) {
            if (f != null) {
                try {
                    f.close();
                } catch (Exception e6) {
                }
            }
            throw th;
        }
    }

    private void saveCustomTemperaments() throws IOException {
        Arrays.sort(this.customTemperaments);
        FileOutputStream f = null;
        try {
            try {
                f = this.mContext.openFileOutput("custom_temperaments", 0);
                ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(f));
                out.writeObject(this.customTemperaments);
                out.flush();
                if (f != null) {
                    try {
                        f.close();
                    } catch (Exception e) {
                    }
                }
            } catch (Throwable th) {
                if (f != null) {
                    try {
                        f.close();
                    } catch (Exception e2) {
                    }
                }
                throw th;
            }
        } catch (Exception e3) {
            Log.d("Cleartune", "Could not store custom temperaments", e3);
            try {
                f.close();
            } catch (Exception e4) {
            }
            this.mContext.deleteFile("custom_temperaments");
            FileOutputStream f2 = null;
            if (0 != 0) {
                try {
                    f2.close();
                } catch (Exception e5) {
                }
            }
        }
    }

    public Temperament getTemperament(int id, boolean isCustom) {
        Temperament[] arr = isCustom ? this.customTemperaments : this.defaultTemperaments;
        if (id < 0 || id > arr.length - 1) {
            return this.defaultTemperaments[0];
        }
        return arr[id];
    }

    public int getTemperamentCount(boolean custom) {
        return custom ? this.customTemperaments.length : this.defaultTemperaments.length;
    }

    public void addCustomTemperament(String name, float[] offsets) throws IOException {
        if (offsets.length != 12) {
            throw new IllegalArgumentException("Array must contain 12 offsets");
        }
        Temperament t = new Temperament();
        t.name = name;
        t.offsets = offsets;
        Temperament[] newArr = new Temperament[this.customTemperaments.length + 1];
        System.arraycopy(this.customTemperaments, 0, newArr, 0, this.customTemperaments.length);
        newArr[this.customTemperaments.length] = t;
        Arrays.sort(newArr);
        this.customTemperaments = newArr;
        saveCustomTemperaments();
    }

    public void editCustomTemperament(int id, String name, float[] offsets) throws IOException {
        if (offsets.length != 12) {
            throw new IllegalArgumentException("Array must contain 12 offsets");
        }
        Temperament t = this.customTemperaments[id];
        t.name = name;
        t.offsets = offsets;
        Arrays.sort(this.customTemperaments);
        saveCustomTemperaments();
    }

    public void removeCustomTemperament(int id) throws IOException {
        Temperament[] newArr = new Temperament[this.customTemperaments.length - 1];
        System.arraycopy(this.customTemperaments, 0, newArr, 0, id);
        System.arraycopy(this.customTemperaments, id + 1, newArr, id, newArr.length - id);
        this.customTemperaments = newArr;
        saveCustomTemperaments();
    }

    public static class Temperament implements Serializable, Comparable<Temperament> {
        private static final long serialVersionUID = 1;
        String name;
        float[] offsets;

        public String getName() {
            return this.name;
        }

        public float[] getOffsets() {
            return this.offsets;
        }

        @Override // java.lang.Comparable
        public int compareTo(Temperament o) {
            return this.name.compareToIgnoreCase(o.name);
        }
    }
}
