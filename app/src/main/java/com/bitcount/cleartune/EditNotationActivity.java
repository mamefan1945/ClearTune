package com.bitcount.cleartune;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import com.bitcount.cleartune.NotationManager;
import java.io.IOException;

/* loaded from: classes.dex */
public class EditNotationActivity extends Activity implements View.OnClickListener {
    public static final String ACTION_CREATE = "create";
    public static final String ACTION_EDIT = "edit";
    public static final String INTENT_CUSTOM_NOTATION_ID = "custom_notation_id";
    public static final int MENU_DONE = 0;
    public static final int MENU_REVERT = 1;
    private int customNotationId;
    private EditText nameField;
    private EditText[] noteFields;
    private String originalName;
    private String[] originalStrings;

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        if (getIntent().getAction().equals("create")) {
            menu.add(0, 0, 0, "Add").setIcon(android.R.drawable.ic_menu_add);
            menu.add(0, 1, 0, "Cancel").setIcon(android.R.drawable.ic_menu_delete);
        } else {
            menu.add(0, 0, 0, "Done").setIcon(android.R.drawable.ic_menu_save);
            menu.add(0, 1, 0, "Revert").setIcon(android.R.drawable.ic_menu_revert);
        }
        return true;
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 0:
                try { done(); } catch (IOException e) { android.util.Log.d("Cleartune", "Save failed", e); }
                break;
            case 1:
                revert();
                break;
        }
        return true;
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View v) {
        switch (v.getId()) {
            case R.id.saveButton /* 2131230733 */:
                try { done(); } catch (IOException e) { android.util.Log.d("Cleartune", "Save failed", e); }
                break;
            case R.id.discardButton /* 2131230734 */:
                revert();
                break;
        }
    }

    private void done() throws IOException {
        String name = this.nameField.getText().toString();
        if (name.length() == 0) {
            alertEmptyName();
            return;
        }
        String[] notes = new String[12];
        for (int i = 0; i < 12; i++) {
            notes[i] = this.noteFields[(i + 9) % 12].getText().toString();
        }
        if (getIntent().getAction().equals("create")) {
            Cleartune.getNotationManager(this).addCustomNotation(name, notes);
        } else {
            Cleartune.getNotationManager(this).editCustomNotation(this.customNotationId, name, notes);
        }
        setResult(-1);
        finish();
    }

    private void alertEmptyName() {
        runOnUiThread(new Runnable() { // from class: com.bitcount.cleartune.EditNotationActivity.1
            @Override // java.lang.Runnable
            public void run() {
                Dialog alert = new AlertDialog.Builder(EditNotationActivity.this).setMessage("Please enter a name for this notation.").setIcon(android.R.drawable.ic_dialog_alert).setPositiveButton("OK", (DialogInterface.OnClickListener) null).create();
                alert.show();
            }
        });
    }

    private void revert() {
        if (getIntent().getAction().equals("create")) {
            finish();
            return;
        }
        this.nameField.setText(this.originalName);
        for (int i = 0; i < 12; i++) {
            this.noteFields[(i + 9) % 12].setText(this.originalStrings[i]);
        }
    }

    private EditText[] getTextFields() {
        EditText[] a = {(EditText) findViewById(R.id.temperament_offset_1), (EditText) findViewById(R.id.temperament_offset_2), (EditText) findViewById(R.id.temperament_offset_3), (EditText) findViewById(R.id.temperament_offset_4), (EditText) findViewById(R.id.temperament_offset_5), (EditText) findViewById(R.id.temperament_offset_6), (EditText) findViewById(R.id.temperament_offset_7), (EditText) findViewById(R.id.temperament_offset_8), (EditText) findViewById(R.id.temperament_offset_9), (EditText) findViewById(R.id.temperament_offset_10), (EditText) findViewById(R.id.temperament_offset_11), (EditText) findViewById(R.id.temperament_offset_12)};
        return a;
    }

    @Override // android.app.Activity
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        InsetsHelper.apply(this);
        setContentView(R.layout.edit_notation);
        View v = findViewById(R.id.saveButton);
        v.setOnClickListener(this);
        this.noteFields = getTextFields();
        this.nameField = (EditText) findViewById(R.id.temperament_name);
        if (getIntent().getAction().equals("create")) {
            Button doneButton = (Button) findViewById(R.id.saveButton);
            doneButton.setText("Add");
            Button revertButton = (Button) findViewById(R.id.discardButton);
            revertButton.setText("Cancel");
            return;
        }
        if (getIntent().getAction().equals("edit")) {
            this.customNotationId = getIntent().getIntExtra(INTENT_CUSTOM_NOTATION_ID, 0);
            NotationManager.Notation notation = Cleartune.getNotationManager(this).getNotation(this.customNotationId, true);
            this.nameField.setText(notation.getName());
            this.originalName = notation.getName();
            this.originalStrings = notation.getNotes();
            for (int i = 0; i < 12; i++) {
                this.noteFields[(i + 9) % 12].setText(this.originalStrings[i]);
            }
        }
    }

    @Override // android.app.Activity
    protected void onPause() {
        super.onPause();
    }

    @Override // android.app.Activity
    protected void onResume() {
        super.onResume();
    }
}
