package com.bitcount.cleartune;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.preference.Preference;
import android.view.View;

/* loaded from: classes.dex */
public class CustomNotationPreference extends Preference implements View.OnClickListener {
    private final NotationSelectionActivity activity;

    public CustomNotationPreference(NotationSelectionActivity activity) {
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
        builder.setTitle("Edit Notation");
        builder.setItems(items, new DialogInterface.OnClickListener() { // from class: com.bitcount.cleartune.CustomNotationPreference.1
            @Override // android.content.DialogInterface.OnClickListener
            public void onClick(DialogInterface dialog, int item) {
                if (item != 0) {
                    CustomNotationPreference.this.activity.removeCustomNotation(Integer.parseInt(CustomNotationPreference.this.getKey()));
                } else {
                    Intent editNotationActivity = new Intent(CustomNotationPreference.this.activity, (Class<?>) EditNotationActivity.class);
                    editNotationActivity.setAction("edit");
                    editNotationActivity.putExtra(EditNotationActivity.INTENT_CUSTOM_NOTATION_ID, Integer.parseInt(CustomNotationPreference.this.getKey()));
                    CustomNotationPreference.this.activity.startActivity(editNotationActivity);
                }
                dialog.dismiss();
            }
        });
        AlertDialog alert = builder.create();
        alert.show();
    }
}
