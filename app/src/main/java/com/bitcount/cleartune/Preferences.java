package com.bitcount.cleartune;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceManager;

/* loaded from: classes.dex */
public class Preferences extends PreferenceActivity implements SharedPreferences.OnSharedPreferenceChangeListener {
    public static final String DEFAULT_MODE_PITCHPIPE = "pitchpipe";
    public static final String DEFAULT_MODE_TUNER = "tuner";
    public static final String KEY_CALIBRATION_FREQUENCY = "calibration_frequency";
    public static final String KEY_DEBUG_ENABLED = "debugEnabled";
    public static final String KEY_DEFAULT_MODE = "default_mode";
    public static final String KEY_FREQUENCY_DISPLAY = "hud_enabled";
    public static final String KEY_LAST_SELECTED_NOTE = "last_selected_note";
    public static final String KEY_NEEDLE_DAMPING = "needle_damping";
    public static final String KEY_NOTATION_ID = "notation_id";
    public static final String KEY_NOTATION_IS_CUSTOM = "notation_is_custom";
    public static final String KEY_SAMPLING_RATE_48K = "sampling_rate_override";
    public static final String KEY_TEMPERAMENT_ID = "temperament_id";
    public static final String KEY_TEMPERAMENT_IS_CUSTOM = "temperament_is_custom";
    public static final String KEY_TEMPERAMENT_ROOT = "temperament_root";
    public static final String KEY_TRANSPOSITION = "transposition";
    public static final String KEY_WAVEFORM = "waveform";
    private static final int NOTATION_ACTIVITY = 0;
    private static final int TEMPERAMENT_ACTIVITY = 0;
    private Preference mCalibrationPref;
    private Preference mFrequencyDisplayPref;
    private Preference mNeedleDampingPref;
    private Preference mNotationPref;
    private Preference mTemperamentPref;
    private Preference mTemperamentRootPref;
    private Preference mTranspositionPref;
    private Preference mWaveformPref;

    @Override // android.preference.PreferenceActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.apply(this);
        addPreferencesFromResource(R.xml.preferences);
        this.mTemperamentPref = findPreference("temperamentPref");
        this.mTemperamentPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { // from class: com.bitcount.cleartune.Preferences.1
            @Override // android.preference.Preference.OnPreferenceClickListener
            public boolean onPreferenceClick(Preference preference) {
                Intent intent = new Intent();
                intent.setClass(Preferences.this, TemperamentSelectionActivity.class);
                Preferences.this.startActivityForResult(intent, 0);
                return true;
            }
        });
        this.mTemperamentRootPref = findPreference(KEY_TEMPERAMENT_ROOT);
        this.mNotationPref = findPreference("notationPref");
        this.mNotationPref.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { // from class: com.bitcount.cleartune.Preferences.2
            @Override // android.preference.Preference.OnPreferenceClickListener
            public boolean onPreferenceClick(Preference preference) {
                Intent intent = new Intent();
                intent.setClass(Preferences.this, NotationSelectionActivity.class);
                Preferences.this.startActivityForResult(intent, 0);
                return true;
            }
        });
        this.mWaveformPref = findPreference(KEY_WAVEFORM);
        this.mTranspositionPref = findPreference(KEY_TRANSPOSITION);
        this.mNeedleDampingPref = findPreference(KEY_NEEDLE_DAMPING);
        this.mFrequencyDisplayPref = findPreference(KEY_FREQUENCY_DISPLAY);
        this.mCalibrationPref = findPreference(KEY_CALIBRATION_FREQUENCY);
        getPreferenceScreen().getSharedPreferences().registerOnSharedPreferenceChangeListener(this);
        if (!PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getBoolean(KEY_DEBUG_ENABLED, false)) {
            getPreferenceScreen().removePreference(findPreference(getResources().getString(R.string.debug_preferences)));
        }
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        updateTemperamentDisplay();
        updateWaveformDisplay();
        updateNotationDisplay();
        updateTranspositionDisplay();
        updateNeedleDampingDisplay();
        updateCalibrationFrequencyDisplay();
    }

    @Override // android.preference.PreferenceActivity, android.app.Activity
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == 0) {
            updateTemperamentDisplay();
        } else {
            updateNotationDisplay();
        }
    }

    private void updateCalibrationFrequencyDisplay() {
        float val = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getFloat(KEY_CALIBRATION_FREQUENCY, 440.0f);
        this.mCalibrationPref.setSummary(String.format("%.1fHz", Float.valueOf(val)));
    }

    private void updateWaveformDisplay() {
        int id = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getInt(KEY_WAVEFORM, 0);
        String name = getResources().getStringArray(R.array.waveformNames)[id];
        this.mWaveformPref.setSummary(name);
    }

    private void updateNeedleDampingDisplay() {
        int id = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getInt(KEY_NEEDLE_DAMPING, 2);
        String name = getResources().getStringArray(R.array.needleDampingNames)[id];
        this.mNeedleDampingPref.setSummary(name);
    }

    private void updateTranspositionDisplay() {
        int id = PreferenceManager.getDefaultSharedPreferences(this).getInt(KEY_TRANSPOSITION, 0);
        String name = getResources().getStringArray(R.array.standardNoteNames)[id];
        this.mTranspositionPref.setSummary(name);
    }

    private void updateNotationDisplay() {
        boolean isCustom = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getBoolean(KEY_NOTATION_IS_CUSTOM, false);
        int id = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getInt(KEY_NOTATION_ID, 0);
        this.mNotationPref.setSummary(Cleartune.getNotationManager(this).getNotation(id, isCustom).getName());
    }

    private void updateTemperamentDisplay() {
        boolean isCustom = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getBoolean(KEY_TEMPERAMENT_IS_CUSTOM, false);
        int id = PreferenceManager.getDefaultSharedPreferences(getBaseContext()).getInt(KEY_TEMPERAMENT_ID, 0);
        int temperamentRoot = PreferenceManager.getDefaultSharedPreferences(this).getInt(KEY_TEMPERAMENT_ROOT, 0);
        String temperamentNote = getResources().getStringArray(R.array.standardNoteNames)[temperamentRoot];
        this.mTemperamentPref.setSummary(Cleartune.getTemperamentManager(this).getTemperament(id, isCustom).getName());
        this.mTemperamentRootPref.setEnabled(id != 0 || isCustom);
        if (id != 0 || isCustom) {
            this.mTemperamentRootPref.setSummary(temperamentNote);
        } else {
            this.mTemperamentRootPref.setSummary("N/A");
        }
    }

    @Override // android.content.SharedPreferences.OnSharedPreferenceChangeListener
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (key.equals(KEY_WAVEFORM)) {
            updateWaveformDisplay();
            return;
        }
        if (key.equals(KEY_CALIBRATION_FREQUENCY)) {
            updateCalibrationFrequencyDisplay();
            return;
        }
        if (key.equals(KEY_TRANSPOSITION)) {
            updateTranspositionDisplay();
            return;
        }
        if (key.equals(KEY_TEMPERAMENT_ID) || key.equals(KEY_TEMPERAMENT_IS_CUSTOM) || key.equals(KEY_TEMPERAMENT_ROOT)) {
            updateTemperamentDisplay();
            return;
        }
        if (key.equals(KEY_NOTATION_ID) || key.equals(KEY_NOTATION_IS_CUSTOM)) {
            updateNotationDisplay();
        } else if (key.equals(KEY_NEEDLE_DAMPING)) {
            updateNeedleDampingDisplay();
        }
    }
}
