package com.bitcount.cleartune;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.preference.Preference;
import android.preference.PreferenceActivity;

/* loaded from: classes.dex */
public class InfoActivity extends PreferenceActivity {
    @Override // android.preference.PreferenceActivity, android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.apply(this);
        addPreferencesFromResource(R.xml.info);
        findPreference("support_email").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { // from class: com.bitcount.cleartune.InfoActivity.1
            @Override // android.preference.Preference.OnPreferenceClickListener
            public boolean onPreferenceClick(Preference preference) {
                String email = "\n\n\n\nDevice Info: " + Build.FINGERPRINT;
                Intent emailIntent = new Intent("android.intent.action.SEND");
                emailIntent.setType("plain/text");
                emailIntent.putExtra("android.intent.extra.EMAIL", new String[]{"support@bitcount.com"});
                emailIntent.putExtra("android.intent.extra.SUBJECT", "Cleartune support");
                emailIntent.putExtra("android.intent.extra.TEXT", email);
                InfoActivity.this.startActivity(Intent.createChooser(emailIntent, "Send mail..."));
                return false;
            }
        });
        findPreference("website").setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() { // from class: com.bitcount.cleartune.InfoActivity.2
            @Override // android.preference.Preference.OnPreferenceClickListener
            public boolean onPreferenceClick(Preference preference) {
                Intent webIntent = new Intent("android.intent.action.VIEW");
                webIntent.setData(Uri.parse("http://www.bitcount.com"));
                InfoActivity.this.startActivity(webIntent);
                return false;
            }
        });
    }
}
