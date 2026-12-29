package com.bitcount.cleartune;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.preference.EditTextPreference;
import android.util.AttributeSet;

/* loaded from: classes.dex */
public class CalibrationPreference extends EditTextPreference {
    public CalibrationPreference(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    public CalibrationPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CalibrationPreference(Context context) {
        super(context);
    }

    @Override // android.preference.Preference
    protected boolean persistString(String value) {
        if (!value.startsWith("-")) {
            return super.persistFloat(formatValue(value));
        }
        SharedPreferences.Editor editor = getSharedPreferences().edit();
        editor.putBoolean(Preferences.KEY_DEBUG_ENABLED, true);
        editor.commit();
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setMessage("Debug options enabled. Please exit the preference screen and return to access debug options.").setCancelable(true);
        AlertDialog alert = builder.create();
        alert.show();
        return false;
    }

    private float formatValue(String value) throws NumberFormatException {
        float val;
        if (value.equals("*123") && !getSharedPreferences().getBoolean(Preferences.KEY_DEBUG_ENABLED, false)) {
            return -1.0f;
        }
        try {
            val = Float.parseFloat(value);
        } catch (NumberFormatException e) {
            val = 440.0f;
        }
        if (val < 1.0f) {
            val = 1.0f;
        } else if (val > 1000.0f) {
            val = 1000.0f;
        }
        return Math.round(val * 10.0f) / 10.0f;
    }

    @Override // android.preference.Preference
    protected String getPersistedString(String defaultReturnValue) throws NumberFormatException {
        float value = 0.0f;
        if (defaultReturnValue != null) {
            value = Float.parseFloat(defaultReturnValue);
        }
        return String.valueOf(super.getPersistedFloat(value));
    }

    @Override // android.preference.EditTextPreference
    public void setText(String text) {
        super.setText(String.valueOf(formatValue(text)));
    }
}
