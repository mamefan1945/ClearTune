package com.bitcount.cleartune;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.PowerManager;
import android.preference.PreferenceManager;
import android.util.Log;
import android.view.Menu;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.MenuItem;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ToggleButton;
import com.bitcount.cleartune.NoteWheel;
import com.bitcount.cleartune.OctaveView;
import com.bitcount.cleartune.PitchPipe;
import com.bitcount.cleartune.Tuner;

/* loaded from: classes.dex */
public class Cleartune extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener, View.OnClickListener, CompoundButton.OnCheckedChangeListener, NoteWheel.NoteViewDelegate, OctaveView.OctaveDelegate {
    private static final int MENU_INFO = 1;
    private static final int MENU_SETTINGS = 0;
    private static final String TAG = "Cleartune";
    private static NotationManager notationManager;
    private static TemperamentManager temperamentManager;
    private TextView hudCents;
    private TextView hudFreq;
    private TextView hudNote;
    private TextView modeHint;
    private ImageView indicator;
    private Button infoButton;
    private int lastSelectedNote;
    private ToggleButton lockButton;
    private NeedleView needleView;
    private NoteWheel noteWheel;
    private OctaveView octaveView;
    private ToggleButton pitchButton;
    private PitchPipe pitchPipe;
    private ToggleButton powerButton;
    private TextView statusBar;
    private Tuner tuner;
    private ToggleButton tunerButton;
    private PowerManager.WakeLock wakeLock;
    private GUIUpdater updater = new GUIUpdater(this, null);
    private boolean mTogglingCheck = false;

    public static TemperamentManager getTemperamentManager(Context context) {
        if (temperamentManager == null) {
            try {
                temperamentManager = new TemperamentManager(context);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        }
        return temperamentManager;
    }

    public static NotationManager getNotationManager(Context context) {
        if (notationManager == null) {
            try {
                notationManager = new NotationManager(context);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        }
        return notationManager;
    }

    private void setHudVisible(boolean visible) {
        int visibility = visible ? 0 : 4;
        this.hudFreq.setVisibility(visibility);
        this.hudNote.setVisibility(visibility);
        this.hudCents.setVisibility(visibility);
    }

    private void updateModeHint() {
        if (this.modeHint == null) {
            return;
        }
        if (this.pitchButton.isChecked()) {
            this.modeHint.setText("Tone: spin the wheel to pick a note, tap an octave above, then Start.");
            this.powerButton.setContentDescription("Start or stop the reference tone");
        } else {
            this.modeHint.setText("Play a note \u2014 the needle shows how many cents sharp or flat you are.");
            this.powerButton.setContentDescription("Start or stop listening");
        }
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 0, 0, "Settings").setIcon(android.R.drawable.ic_menu_preferences);
        menu.add(0, 1, 0, "Info").setIcon(android.R.drawable.ic_menu_info_details);
        return true;
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                Intent settingsActivity = new Intent(getBaseContext(), (Class<?>) Preferences.class);
                startActivity(settingsActivity);
                break;
            case 1:
                Intent infoActivity = new Intent(getBaseContext(), (Class<?>) InfoActivity.class);
                startActivity(infoActivity);
                break;
        }
        return true;
    }

    @Override // android.app.Activity
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Modern replacement for the deprecated SCREEN_BRIGHT_WAKE_LOCK:
        // keep the screen on while tuning, no WAKE_LOCK permission needed.
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.main);
        InsetsHelper.apply(this);
        this.statusBar = (TextView) findViewById(R.id.statusBar);
        this.noteWheel = (NoteWheel) findViewById(R.id.notewheel);
        this.needleView = (NeedleView) findViewById(R.id.needleview);
        this.octaveView = (OctaveView) findViewById(R.id.octaveView);
        this.tunerButton = (ToggleButton) findViewById(R.id.tunerButton);
        this.pitchButton = (ToggleButton) findViewById(R.id.pitchButton);
        this.powerButton = (ToggleButton) findViewById(R.id.powerButton);
        this.lockButton = (ToggleButton) findViewById(R.id.lockButton);
        this.indicator = (ImageView) findViewById(R.id.indicator);
        this.infoButton = (Button) findViewById(R.id.infoButton);
        this.hudNote = (TextView) findViewById(R.id.hud_note);
        this.hudFreq = (TextView) findViewById(R.id.hud_freq);
        this.hudCents = (TextView) findViewById(R.id.hud_cents);
        this.modeHint = (TextView) findViewById(R.id.modeHint);
        setModelLegend();
        this.infoButton.setOnClickListener(this);
        this.tunerButton.setOnCheckedChangeListener(this);
        this.pitchButton.setOnCheckedChangeListener(this);
        this.powerButton.setOnCheckedChangeListener(this);
        this.lockButton.setOnCheckedChangeListener(this);
        this.octaveView.setVisibility(4);
        this.octaveView.setDelegate(this);
        this.tuner = new Tuner(this.updater);
        this.pitchPipe = new PitchPipe(this.updater);
        this.noteWheel.setDelegate(this);
        initializeSettings();
        this.tunerButton.setChecked(true);
    }

    /**
     * Engraved model legend tracks the app version, all three digits:
     * versionName "1.7.2-modern" -> "CT-172". Derived at runtime so
     * future version bumps update the legend automatically. On any
     * failure the layout placeholder text is left as-is.
     */
    private void setModelLegend() {
        TextView legend = (TextView) findViewById(R.id.modelLegend);
        if (legend == null) {
            return;
        }
        try {
            String versionName = getPackageManager()
                    .getPackageInfo(getPackageName(), 0).versionName;
            if (versionName == null) {
                return;
            }
            // Numeric part only: "1.7.2-modern" -> "1.7.2" -> "172".
            String numeric = versionName.split("-")[0];
            String digits = numeric.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) {
                legend.setText("PRECISION CHROMATIC TUNER \u00b7 CT-" + digits);
            }
        } catch (PackageManager.NameNotFoundException e) {
            Log.w(TAG, "Could not read versionName for model legend", e);
        }
    }

    private void initializeSettings() {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
        boolean temperamentIsCustom = pref.getBoolean(Preferences.KEY_TEMPERAMENT_IS_CUSTOM, false);
        int temperamentId = pref.getInt(Preferences.KEY_TEMPERAMENT_ID, 0);
        this.pitchPipe.setWaveform(pref.getInt(Preferences.KEY_WAVEFORM, 0));
        this.tuner.setTemperament(getTemperamentManager(this).getTemperament(temperamentId, temperamentIsCustom).getOffsets(), pref.getInt(Preferences.KEY_TEMPERAMENT_ROOT, 0));
        this.tuner.setCalibration(pref.getFloat(Preferences.KEY_CALIBRATION_FREQUENCY, 440.0f));
        int damping = pref.getInt(Preferences.KEY_NEEDLE_DAMPING, 2);
        this.tuner.setNeedleDamping(damping);
        this.needleView.setAnimationEnabled(damping != 0);
        this.noteWheel.setAnimationEnabled(damping != 0);
        this.tuner.setSamplingRate(pref.getBoolean(Preferences.KEY_SAMPLING_RATE_48K, false) ? 48000 : -1);
        noteUpdated();
        boolean notationIsCustom = pref.getBoolean(Preferences.KEY_NOTATION_IS_CUSTOM, false);
        int notationId = pref.getInt(Preferences.KEY_NOTATION_ID, 0);
        this.noteWheel.setNoteNames(getNotationManager(this).getNotation(notationId, notationIsCustom).getNotes());
        this.noteWheel.setTransposition(pref.getInt(Preferences.KEY_TRANSPOSITION, 0));
        setHudVisible(pref.getBoolean(Preferences.KEY_FREQUENCY_DISPLAY, false) && this.tunerButton.isChecked());
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View v) {
        if (v == this.infoButton) {
            Intent settingsActivity = new Intent(getBaseContext(), (Class<?>) Preferences.class);
            startActivity(settingsActivity);
        }
    }

    @Override // android.widget.CompoundButton.OnCheckedChangeListener
    public void onCheckedChanged(CompoundButton b, boolean isChecked) {
        if (!this.mTogglingCheck) {
            if (b == this.tunerButton) {
                if (!isChecked) {
                    this.tunerButton.setChecked(true);
                    return;
                }
                this.mTogglingCheck = true;
                setHudVisible(PreferenceManager.getDefaultSharedPreferences(this).getBoolean(Preferences.KEY_FREQUENCY_DISPLAY, false));
                this.pitchButton.setChecked(false);
                this.powerButton.setChecked(true);
                this.mTogglingCheck = false;
                this.lockButton.setChecked(false);
                this.noteWheel.setMovable(false);
                this.noteWheel.setLockedToNote(true);
                this.pitchPipe.stop();
                startTunerIfPermitted();
                this.octaveView.setVisibility(4);
                this.needleView.setVisibility(0);
                updateModeHint();
                return;
            }
            if (b == this.pitchButton) {
                if (!isChecked) {
                    this.pitchButton.setChecked(true);
                    return;
                }
                setHudVisible(false);
                this.mTogglingCheck = true;
                this.tunerButton.setChecked(false);
                this.powerButton.setChecked(false);
                this.mTogglingCheck = false;
                this.lockButton.setChecked(true);
                this.noteWheel.setMovable(true);
                this.tuner.stop();
                this.needleView.setVisibility(4);
                this.octaveView.setVisibility(0);
                this.needleView.setNeedleAlpha(255);
                this.indicator.getDrawable().setAlpha(255);
                this.indicator.invalidate();
                this.indicator.setSelected(true);
                this.noteWheel.spinToNote(this.lastSelectedNote);
                updateModeHint();
                return;
            }
            if (b == this.lockButton) {
                if (this.tunerButton.isChecked()) {
                    this.noteWheel.setMovable(isChecked);
                    this.tuner.setLockedToNote(isChecked, this.noteWheel.getNote());
                    return;
                } else {
                    if (this.pitchButton.isChecked()) {
                        this.noteWheel.setLockedToNote(isChecked);
                        return;
                    }
                    return;
                }
            }
            if (b == this.powerButton) {
                if (this.pitchButton.isChecked()) {
                    if (isChecked) {
                        this.pitchPipe.start();
                        return;
                    } else {
                        this.pitchPipe.stop();
                        return;
                    }
                }
                if (this.tunerButton.isChecked()) {
                    if (isChecked) {
                        startTunerIfPermitted();
                    } else {
                        this.tuner.stop();
                    }
                }
            }
        }
    }

    private static final int REQUEST_RECORD_AUDIO = 1;

    /** RECORD_AUDIO is a runtime permission on modern Android. */
    private void startTunerIfPermitted() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED) {
            this.tuner.start();
        } else {
            requestPermissions(
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_AUDIO);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_AUDIO
                && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED
                && this.tunerButton.isChecked()
                && this.powerButton.isChecked()) {
            this.tuner.start();
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
        PreferenceManager.getDefaultSharedPreferences(this).unregisterOnSharedPreferenceChangeListener(this);
        SharedPreferences.Editor editor = PreferenceManager.getDefaultSharedPreferences(this).edit();
        if (this.pitchButton.isChecked()) {
            editor.putString(Preferences.KEY_DEFAULT_MODE, Preferences.DEFAULT_MODE_PITCHPIPE);
        } else {
            editor.putString(Preferences.KEY_DEFAULT_MODE, Preferences.DEFAULT_MODE_TUNER);
        }
        editor.putInt(Preferences.KEY_LAST_SELECTED_NOTE, this.lastSelectedNote);
        editor.commit();
        this.tuner.stop();
        this.pitchPipe.stop();
        this.mTogglingCheck = true;
        this.tunerButton.setChecked(false);
        this.pitchButton.setChecked(false);
        this.powerButton.setChecked(false);
        this.mTogglingCheck = false;
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        PreferenceManager.getDefaultSharedPreferences(this).registerOnSharedPreferenceChangeListener(this);
        initializeSettings();
        if (PreferenceManager.getDefaultSharedPreferences(this).getString(Preferences.KEY_DEFAULT_MODE, Preferences.DEFAULT_MODE_TUNER).equals(Preferences.DEFAULT_MODE_PITCHPIPE)) {
            this.pitchButton.setChecked(true);
        } else {
            this.tunerButton.setChecked(true);
        }
        this.lastSelectedNote = PreferenceManager.getDefaultSharedPreferences(this).getInt(Preferences.KEY_LAST_SELECTED_NOTE, 0);
        updateStatusBar();
    }

    @Override // android.content.SharedPreferences.OnSharedPreferenceChangeListener
    public void onSharedPreferenceChanged(SharedPreferences pref, String key) {
        if (key.equals(Preferences.KEY_WAVEFORM)) {
            this.pitchPipe.setWaveform(pref.getInt(Preferences.KEY_WAVEFORM, 0));
            return;
        }
        if (key.equals(Preferences.KEY_TEMPERAMENT_ID) || key.equals(Preferences.KEY_TEMPERAMENT_IS_CUSTOM)) {
            boolean temperamentIsCustom = pref.getBoolean(Preferences.KEY_TEMPERAMENT_IS_CUSTOM, false);
            int temperamentId = pref.getInt(Preferences.KEY_TEMPERAMENT_ID, 0);
            this.tuner.setTemperament(getTemperamentManager(this).getTemperament(temperamentId, temperamentIsCustom).getOffsets(), PreferenceManager.getDefaultSharedPreferences(this).getInt(Preferences.KEY_TEMPERAMENT_ROOT, 0));
            updateStatusBar();
            return;
        }
        if (key.equals(Preferences.KEY_CALIBRATION_FREQUENCY)) {
            this.tuner.setCalibration(PreferenceManager.getDefaultSharedPreferences(this).getFloat(Preferences.KEY_CALIBRATION_FREQUENCY, 440.0f));
            updateStatusBar();
            return;
        }
        if (key.equals(Preferences.KEY_TEMPERAMENT_ROOT)) {
            updateStatusBar();
            return;
        }
        if (key.equals(Preferences.KEY_TRANSPOSITION)) {
            updateStatusBar();
            this.noteWheel.setTransposition(pref.getInt(Preferences.KEY_TRANSPOSITION, 0));
            return;
        }
        if (key.equals(Preferences.KEY_NOTATION_ID) || key.equals(Preferences.KEY_NOTATION_IS_CUSTOM)) {
            boolean notationIsCustom = pref.getBoolean(Preferences.KEY_NOTATION_IS_CUSTOM, false);
            int notationId = pref.getInt(Preferences.KEY_NOTATION_ID, 0);
            this.noteWheel.setNoteNames(getNotationManager(this).getNotation(notationId, notationIsCustom).getNotes());
            return;
        }
        if (key.equals(Preferences.KEY_NEEDLE_DAMPING)) {
            int damping = pref.getInt(Preferences.KEY_NEEDLE_DAMPING, 2);
            this.tuner.setNeedleDamping(damping);
            this.needleView.setAnimationEnabled(damping != 0);
            this.noteWheel.setAnimationEnabled(damping != 0);
            return;
        }
        if (key.equals(Preferences.KEY_FREQUENCY_DISPLAY)) {
            setHudVisible(pref.getBoolean(Preferences.KEY_FREQUENCY_DISPLAY, false)
                    && this.tunerButton.isChecked());
            return;
        }
        if (key.equals(Preferences.KEY_SAMPLING_RATE_48K)) {
            this.tuner.setSamplingRate(pref.getBoolean(Preferences.KEY_SAMPLING_RATE_48K, false) ? 48000 : -1);
        }
    }

    private void updateStatusBar() {
        SharedPreferences pref = PreferenceManager.getDefaultSharedPreferences(this);
        boolean temperamentIsCustom = pref.getBoolean(Preferences.KEY_TEMPERAMENT_IS_CUSTOM, false);
        int temperamentId = pref.getInt(Preferences.KEY_TEMPERAMENT_ID, 0);
        int transposition = pref.getInt(Preferences.KEY_TRANSPOSITION, 0);
        float referenceFrequency = pref.getFloat(Preferences.KEY_CALIBRATION_FREQUENCY, 440.0f);
        String temperamentName = getTemperamentManager(this).getTemperament(temperamentId, temperamentIsCustom).getName();
        int temperamentRoot = pref.getInt(Preferences.KEY_TEMPERAMENT_ROOT, 0);
        StringBuilder buf = new StringBuilder();
        if (transposition != 0) {
            buf.append("↕");
            buf.append(NoteWheel.STANDARD_NOTE_NAMES[(transposition + 3) % 12]);
            buf.append("   ");
        }
        if (referenceFrequency != 440.0f) {
            buf.append("A4=");
            buf.append(String.format("%.1f", Float.valueOf(referenceFrequency)));
            buf.append("Hz   ");
        }
        buf.append(temperamentName);
        if (temperamentRoot != 0 && (temperamentId != 0 || temperamentIsCustom)) {
            buf.append(" ");
            buf.append("(");
            buf.append(NoteWheel.STANDARD_NOTE_NAMES[(temperamentRoot + 3) % 12]);
            buf.append(")");
        }
        this.statusBar.setText(buf);
    }

    private class GUIUpdater implements Runnable, Tuner.TunerDelegate, PitchPipe.PitchPipeDelegate {
        private static final int ALPHA_INCREMENT = 70;
        private static final int MIN_ALPHA = 77;
        float cents_off;
        volatile int currentAlpha;
        float current_frequency;
        volatile boolean fadeIn;
        int note;
        int octave;
        volatile boolean updateDisplay;
        volatile boolean updated;

        private GUIUpdater() {
            this.currentAlpha = 255;
            this.updateDisplay = false;
            this.updated = true;
        }

        /* synthetic */ GUIUpdater(Cleartune cleartune, GUIUpdater gUIUpdater) {
            this();
        }

        @Override // java.lang.Runnable
        public void run() {
            int alpha = this.currentAlpha;
            if (Cleartune.this.tunerButton.isChecked()) {
                if (this.cents_off < -3.0f || this.cents_off > 3.0f) {
                    Cleartune.this.indicator.setSelected(false);
                } else {
                    Cleartune.this.indicator.setSelected(true);
                }
                if (this.updateDisplay) {
                    Cleartune.this.hudFreq.setText(String.format("%.1f Hz", Float.valueOf(this.current_frequency)));
                    Cleartune.this.hudCents.setText(String.format("%+.0f\u00a2", Float.valueOf(this.cents_off)));
                    Cleartune.this.hudCents.setTextColor(
                            (this.cents_off >= -3.0f && this.cents_off <= 3.0f)
                                    ? 0xFF69F07A : 0xFFFFB340);
                    Cleartune.this.hudNote.setText(String.format("%s%d", NoteWheel.STANDARD_NOTE_NAMES[this.note], Integer.valueOf(this.octave)));
                    if (!Cleartune.this.lockButton.isChecked()) {
                        Cleartune.this.noteWheel.setNote(this.note + (this.cents_off / 100.0f));
                    }
                    Cleartune.this.needleView.setValue(this.cents_off);
                }
                if (this.fadeIn) {
                    if (alpha < 255) {
                        int alpha2 = alpha + ALPHA_INCREMENT;
                        Cleartune.this.needleView.setNeedleAlpha(alpha2);
                        Drawable drawable = Cleartune.this.indicator.getDrawable();
                        drawable.setAlpha(alpha2);
                        Cleartune.this.indicator.invalidate();
                        this.currentAlpha = alpha2;
                    }
                } else if (alpha > MIN_ALPHA) {
                    int alpha3 = alpha - 70;
                    Cleartune.this.needleView.setNeedleAlpha(alpha3);
                    Drawable drawable2 = Cleartune.this.indicator.getDrawable();
                    drawable2.setAlpha(alpha3);
                    Cleartune.this.indicator.invalidate();
                    this.currentAlpha = alpha3;
                }
            }
            this.updated = true;
        }

        @Override // com.bitcount.cleartune.Tuner.TunerDelegate
        public void updatedFrequencyData(int note, int octave, float note_freq, float cents_off, float current_frequency, float signal_noise_ratio) {
            if (this.updated) {
                if (signal_noise_ratio > 200.0f) {
                    this.fadeIn = true;
                    this.updated = false;
                    this.note = note;
                    this.octave = octave;
                    this.cents_off = cents_off;
                    this.current_frequency = current_frequency;
                    this.updateDisplay = true;
                    Cleartune.this.runOnUiThread(this);
                    return;
                }
                this.updateDisplay = false;
                this.fadeIn = false;
                if (this.currentAlpha > MIN_ALPHA) {
                    this.updated = false;
                    Cleartune.this.runOnUiThread(this);
                }
            }
        }

        @Override // com.bitcount.cleartune.Tuner.TunerDelegate
        public void notifyContingencySampleRate(int rate) {
            Log.d(Cleartune.TAG, "Using contingency sampling rate: " + rate);
        }

        @Override // com.bitcount.cleartune.Tuner.TunerDelegate
        public void notifyError(int error) {
        }

        @Override // com.bitcount.cleartune.PitchPipe.PitchPipeDelegate
        public void pitchPipeError(int error) {
        }
    }

    @Override // com.bitcount.cleartune.NoteWheel.NoteViewDelegate
    public void noteUpdated() {
        boolean locked = this.lockButton.isChecked();
        this.tuner.setLockedToNote(locked, this.noteWheel.getNote());
        float freq = this.tuner.getNoteFrequency(this.noteWheel.getNote(), locked ? 0.0f : this.noteWheel.getCentsOff(), this.noteWheel.getOctave());
        this.octaveView.setOctave(this.noteWheel.getOctave());
        this.octaveView.setFrequency(freq);
        this.pitchPipe.setFrequency(freq);
        if (this.pitchButton.isChecked()) {
            this.lastSelectedNote = this.noteWheel.getNote();
        }
    }

    @Override // com.bitcount.cleartune.OctaveView.OctaveDelegate
    public void octaveUpdated() {
        this.noteWheel.setOctave(this.octaveView.getOctave());
        noteUpdated();
    }
}
