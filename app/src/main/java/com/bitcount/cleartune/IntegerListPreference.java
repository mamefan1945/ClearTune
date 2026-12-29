package com.bitcount.cleartune;

import android.content.Context;
import android.preference.ListPreference;
import android.util.AttributeSet;

/* loaded from: classes.dex */
public class IntegerListPreference extends ListPreference {
    public IntegerListPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public IntegerListPreference(Context context) {
        super(context);
    }

    @Override // android.preference.Preference
    protected boolean persistString(String value) {
        return super.persistInt(Integer.parseInt(value));
    }

    @Override // android.preference.Preference
    protected String getPersistedString(String defaultReturnValue) throws NumberFormatException {
        int value = 0;
        if (defaultReturnValue != null) {
            value = Integer.parseInt(defaultReturnValue);
        }
        return String.valueOf(super.getPersistedInt(value));
    }
}
