package com.bitcount.cleartune;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;
import android.preference.PreferenceCategory;
import android.preference.PreferenceManager;
import android.preference.PreferenceScreen;
import android.view.Menu;
import android.view.MenuItem;

/* loaded from: classes.dex */
public class TemperamentSelectionActivity extends PreferenceActivity {
    private static final int MENU_ADD = 0;
    private PreferenceCategory customCategory;

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 0, 0, "Add").setIcon(android.R.drawable.ic_menu_add);
        return true;
    }

    @Override // android.preference.PreferenceActivity, android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                Intent editTemperamentActivity = new Intent(getBaseContext(), (Class<?>) EditTemperamentActivity.class);
                editTemperamentActivity.setAction("create");
                startActivity(editTemperamentActivity);
                return true;
            default:
                return false;
        }
    }

    private void addDefaultTemperamentNames() {
        TemperamentManager temperamentManager = Cleartune.getTemperamentManager(this);
        int count = temperamentManager.getTemperamentCount(false);
        for (int i = 0; i < count; i++) {
            Preference temperament = findPreference(String.valueOf(i));
            temperament.setTitle(temperamentManager.getTemperament(i, false).getName());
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
        addPreferencesFromResource(R.xml.temperaments);
        addDefaultTemperamentNames();
        addCustomTemperaments();
    }

    private void addCustomTemperaments() {
        TemperamentManager mgr = Cleartune.getTemperamentManager(this);
        int count = mgr.getTemperamentCount(true);
        if (count != 0) {
            this.customCategory = new PreferenceCategory(this);
            this.customCategory.setTitle("Custom");
            getPreferenceScreen().addPreference(this.customCategory);
            for (int i = 0; i < count; i++) {
                CustomTemperamentPreference pref = new CustomTemperamentPreference(this);
                pref.setKey(String.valueOf(i));
                pref.setTitle(mgr.getTemperament(i, true).getName());
                this.customCategory.addPreference(pref);
            }
        }
    }

    void removeCustomTemperament(int id) {
        TemperamentManager mgr = Cleartune.getTemperamentManager(this);
        int customCount = this.customCategory.getPreferenceCount();
        try { mgr.removeCustomTemperament(id); } catch (java.io.IOException e) { android.util.Log.d("Cleartune", "Remove failed", e); }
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
        boolean isCustom = preference instanceof CustomTemperamentPreference;
        int id = Integer.parseInt(preference.getKey());
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(getBaseContext());
        SharedPreferences.Editor editor = prefs.edit();
        editor.putInt(Preferences.KEY_TEMPERAMENT_ID, id);
        editor.putBoolean(Preferences.KEY_TEMPERAMENT_IS_CUSTOM, isCustom);
        editor.commit();
        finish();
        return true;
    }
}
