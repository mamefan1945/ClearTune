package com.bitcount.cleartune;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceCategory;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.view.Menu;
import android.view.MenuItem;

/* loaded from: classes.dex */
public class NotationSelectionActivity extends PreferenceActivity {
    private static final int MENU_ADD = 0;
    private PreferenceCategory customCategory;

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        MenuItem add = menu.add(0, 0, 0, "Add").setIcon(android.R.drawable.ic_menu_add);
        if (Build.VERSION.SDK_INT >= 11) {
            add.setShowAsActionFlags(2);
            return true;
        }
        return true;
    }

    @Override // android.preference.PreferenceActivity, android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                Intent editNotationActivity = new Intent(getBaseContext(), (Class<?>) EditNotationActivity.class);
                editNotationActivity.setAction("create");
                startActivity(editNotationActivity);
                return true;
            default:
                return false;
        }
    }

    private void addDefaultNotationNames() {
        NotationManager notationManager = Cleartune.getNotationManager(this);
        int count = notationManager.getNotationCount(false);
        for (int i = 0; i < count; i++) {
            Preference notation = findPreference(String.valueOf(i));
            notation.setTitle(notationManager.getNotation(i, false).getName());
        }
    }

    @Override // android.preference.PreferenceActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.apply(this);
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
        if (getPreferenceScreen() != null) {
            getPreferenceScreen().removeAll();
        }
        addPreferencesFromResource(R.xml.notations);
        addDefaultNotationNames();
        addCustomNotations();
    }

    private void addCustomNotations() {
        NotationManager mgr = Cleartune.getNotationManager(this);
        int count = mgr.getNotationCount(true);
        if (count != 0) {
            this.customCategory = new PreferenceCategory(this);
            this.customCategory.setTitle("Custom");
            getPreferenceScreen().addPreference(this.customCategory);
            for (int i = 0; i < count; i++) {
                CustomNotationPreference pref = new CustomNotationPreference(this);
                pref.setKey(String.valueOf(i));
                pref.setTitle(mgr.getNotation(i, true).getName());
                this.customCategory.addPreference(pref);
            }
        }
    }

    void removeCustomNotation(int id) {
        NotationManager mgr = Cleartune.getNotationManager(this);
        int customCount = this.customCategory.getPreferenceCount();
        try { mgr.removeCustomNotation(id); } catch (java.io.IOException e) { android.util.Log.d("Cleartune", "Remove failed", e); }
        this.customCategory.removePreference(this.customCategory.getPreference(id));
        while (id < customCount - 1) {
            this.customCategory.getPreference(id).setKey(String.valueOf(id));
            id++;
        }
        if (customCount == 1) {
            getPreferenceScreen().removePreference(this.customCategory);
        }
    }

    @Override // android.preference.PreferenceActivity
    public boolean onPreferenceTreeClick(PreferenceScreen preferenceScreen, Preference preference) throws NumberFormatException {
        boolean isCustom = preference instanceof CustomNotationPreference;
        int id = Integer.parseInt(preference.getKey());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(Preferences.KEY_NOTATION_ID, id);
        editor.putBoolean(Preferences.KEY_NOTATION_IS_CUSTOM, isCustom);
        editor.commit();
        finish();
        return true;
    }
}
