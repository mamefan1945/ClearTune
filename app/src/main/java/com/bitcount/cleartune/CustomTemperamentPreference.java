package com.bitcount.cleartune;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.preference.Preference;
import android.view.View;

/* loaded from: classes.dex */
public class CustomTemperamentPreference extends Preference implements View.OnClickListener {
    private final TemperamentSelectionActivity activity;

    public CustomTemperamentPreference(TemperamentSelectionActivity activity) {
        super(activity);
        this.activity = activity;
        setWidgetLayoutResource(R.layout.preference_widget_custom_temperament);
    }

    @Override // android.preference.Preference
    protected void onBindView(View view) {
        super.onBindView(view);
        View widgetView = view.findViewById(R.id.preference_widget_custom_temperament);
        if (widgetView != null) {
            widgetView.setOnClickListener(this);
        }
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View v) {
        CharSequence[] items = {"Edit", "Delete"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this.activity);
        builder.setTitle("Edit Temperament");
        builder.setItems(items, new DialogInterface.OnClickListener() { // from class: com.bitcount.cleartune.CustomTemperamentPreference.1
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int item) {
                if (item != 0) {
                    CustomTemperamentPreference.this.activity.removeCustomTemperament(Integer.parseInt(CustomTemperamentPreference.this.getKey()));
                } else {
                    Intent editTemperamentActivity = new Intent(CustomTemperamentPreference.this.activity, (Class<?>) EditTemperamentActivity.class);
                    editTemperamentActivity.setAction("edit");
                    editTemperamentActivity.putExtra(EditTemperamentActivity.INTENT_CUSTOM_TEMPERAMENT_ID, Integer.parseInt(CustomTemperamentPreference.this.getKey()));
                    CustomTemperamentPreference.this.activity.startActivity(editTemperamentActivity);
                }
                dialog.dismiss();
            }
        });
        AlertDialog alert = builder.create();
        alert.show();
    }
}
