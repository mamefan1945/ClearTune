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
public class NotationManager {
    private Notation[] customNotations;
    private Notation[] defaultNotations;
    private Context mContext;

    NotationManager(Context context) throws Resources.NotFoundException, IOException {
        this.mContext = context;
        loadDefaultNotations();
        loadCustomNotations();
    }

    private void loadDefaultNotations() throws Resources.NotFoundException {
        String[] notationNames = this.mContext.getResources().getStringArray(R.array.notationNames);
        String[] notationNotes = this.mContext.getResources().getStringArray(R.array.notationValues);
        this.defaultNotations = new Notation[notationNotes.length];
        for (int i = 0; i < notationNotes.length; i++) {
            Notation notation = new Notation();
            String[] notes = notationNotes[i].split(",");
            notation.name = notationNames[i];
            notation.notes = notes;
            this.defaultNotations[i] = notation;
        }
    }

    private void loadCustomNotations() throws IOException {
        FileInputStream f = null;
        try {
            try {
                try {
                    f = this.mContext.openFileInput("custom_notations");
                    ObjectInputStream in = new ObjectInputStream(new BufferedInputStream(f));
                    this.customNotations = (Notation[]) in.readObject();
                    Arrays.sort(this.customNotations);
                    if (f != null) {
                        try {
                            f.close();
                        } catch (Exception e) {
                        }
                    }
                } catch (FileNotFoundException e2) {
                    this.customNotations = new Notation[0];
                    if (f != null) {
                        try {
                            f.close();
                        } catch (Exception e3) {
                        }
                    }
                }
            } catch (Exception e4) {
                Log.d("Cleartune", "Could not load custom notations", e4);
                this.customNotations = new Notation[0];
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

    private void saveCustomNotations() throws IOException {
        Arrays.sort(this.customNotations);
        FileOutputStream f = null;
        try {
            try {
                f = this.mContext.openFileOutput("custom_notations", 0);
                ObjectOutputStream out = new ObjectOutputStream(new BufferedOutputStream(f));
                out.writeObject(this.customNotations);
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
            Log.d("Cleartune", "Could not store custom notations", e3);
            try {
                f.close();
            } catch (Exception e4) {
            }
            this.mContext.deleteFile("custom_notations");
            FileOutputStream f2 = null;
            if (0 != 0) {
                try {
                    f2.close();
                } catch (Exception e5) {
                }
            }
        }
    }

    public Notation getNotation(int id, boolean isCustom) {
        Notation[] arr = isCustom ? this.customNotations : this.defaultNotations;
        if (id < 0 || id > arr.length - 1) {
            return this.defaultNotations[0];
        }
        return arr[id];
    }

    public int getNotationCount(boolean custom) {
        return custom ? this.customNotations.length : this.defaultNotations.length;
    }

    public void addCustomNotation(String name, String[] notes) throws IOException {
        if (notes.length != 12) {
            throw new IllegalArgumentException("Array must contain 12 notes");
        }
        Notation t = new Notation();
        t.name = name;
        t.notes = notes;
        Notation[] newArr = new Notation[this.customNotations.length + 1];
        System.arraycopy(this.customNotations, 0, newArr, 0, this.customNotations.length);
        newArr[this.customNotations.length] = t;
        Arrays.sort(newArr);
        this.customNotations = newArr;
        saveCustomNotations();
    }

    public void editCustomNotation(int id, String name, String[] notes) throws IOException {
        if (notes.length != 12) {
            throw new IllegalArgumentException("Array must contain 12 offsets");
        }
        Notation t = this.customNotations[id];
        t.name = name;
        t.notes = notes;
        Arrays.sort(this.customNotations);
        saveCustomNotations();
    }

    public void removeCustomNotation(int id) throws IOException {
        Notation[] newArr = new Notation[this.customNotations.length - 1];
        System.arraycopy(this.customNotations, 0, newArr, 0, id);
        System.arraycopy(this.customNotations, id + 1, newArr, id, newArr.length - id);
        this.customNotations = newArr;
        saveCustomNotations();
    }

    public static class Notation implements Serializable, Comparable<Notation> {
        private static final long serialVersionUID = 1;
        String name;
        String[] notes;

        public String getName() {
            return this.name;
        }

        public String[] getNotes() {
            return this.notes;
        }

        @Override // java.lang.Comparable
        public int compareTo(Notation o) {
            return this.name.compareToIgnoreCase(o.name);
        }
    }
}
