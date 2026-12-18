package com.example.biomsAfterWirelessConnectedVersion;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * Setup checklist shown after the user taps Start Test in camera preview.
 * The user must confirm every item, the measured camera distance, and the
 * secure-surface setup before returning to the preview, where the button
 * becomes Begin Test.
 */
public class CameraSetupChecklistActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_camera_setup_checklist);

        CheckBox[] checklistItems = new CheckBox[]{
                findViewById(R.id.check_camera_waist_height),
                findViewById(R.id.check_camera_vertical_level),
                findViewById(R.id.check_full_view),
                findViewById(R.id.check_measure_distance)
        };
        Button continueButton = findViewById(R.id.checklist_continue);
        ImageButton backButton = findViewById(R.id.checklist_back);

        continueButton.setEnabled(false);
        for (CheckBox item : checklistItems) {
            item.setOnCheckedChangeListener((buttonView, isChecked) -> {
                boolean allChecked = true;
                for (CheckBox checklistItem : checklistItems) {
                    if (!checklistItem.isChecked()) {
                        allChecked = false;
                        break;
                    }
                }
                continueButton.setEnabled(allChecked);
            });
        }

        backButton.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });

        continueButton.setOnClickListener(v -> showDistancePrompt());
    }

    private float getRecordedDistance() {
        SharedPreferences preferences = getSharedPreferences(
                PoseLandmarkerHelper.TRIAL_SETUP_PREFS, MODE_PRIVATE);
        return preferences.getFloat(PoseLandmarkerHelper.KEY_MANUAL_DISTANCE_M, 0f);
    }

    private void showDistancePrompt() {
        float distance = getRecordedDistance();
        if (distance <= 0f) {
            new AlertDialog.Builder(this)
                    .setTitle("Camera Distance Required")
                    .setMessage("No camera distance has been entered yet.\n\n"
                            + "\u26A0 Camera distance directly influences accuracy.\n\n"
                            + "Measure the distance from the camera to the spot where "
                            + "you will stand, then enter it to continue.")
                    .setPositiveButton("Enter Distance", (dialog, which) ->
                            showDistanceEditDialog(this::showDistancePrompt))
                    .setNegativeButton("Not Now", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Camera Distance")
                .setMessage(String.format(Locale.US,
                        "Is this camera distance correct for this test?\n\n%.2f meters\n\n"
                                + "\u26A0 Camera distance directly influences accuracy.",
                        distance))
                .setPositiveButton("Yes", (dialog, which) -> showSecureSurfacePrompt())
                .setNegativeButton("Edit", (dialog, which) ->
                        showDistanceEditDialog(this::showDistancePrompt))
                .show();
    }

    private void showDistanceEditDialog(Runnable onSaved) {
        android.view.View dialogView = getLayoutInflater()
                .inflate(R.layout.dialog_trial_distance, null);
        EditText distanceInput = dialogView.findViewById(R.id.distanceInput);
        float current = getRecordedDistance();
        if (current > 0) {
            distanceInput.setText(String.format(Locale.US, "%.2f", current));
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("Camera Distance")
                .setMessage("Tape-measured distance from the camera to where you will stand, in meters.")
                .setView(dialogView)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        dialog.setOnShowListener(shownDialog ->
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(view -> {
                            String text = distanceInput.getText().toString().trim();
                            try {
                                double value = Double.parseDouble(text);
                                if (value < 0.5 || value > 10) {
                                    distanceInput.setError(
                                            "Enter a distance between 0.5 and 10 m");
                                    return;
                                }
                                getSharedPreferences(
                                        PoseLandmarkerHelper.TRIAL_SETUP_PREFS,
                                        MODE_PRIVATE)
                                        .edit()
                                        .putFloat(
                                                PoseLandmarkerHelper.KEY_MANUAL_DISTANCE_M,
                                                (float) value)
                                        .apply();
                                dialog.dismiss();
                                onSaved.run();
                            } catch (NumberFormatException e) {
                                distanceInput.setError("Invalid number format");
                            }
                        }));
        dialog.show();
    }

    private void showSecureSurfacePrompt() {
        new AlertDialog.Builder(this)
                .setTitle("\u26A0 CRITICAL")
                .setMessage("Is the phone on A SECURE SURFACE AND NOT BEING HELD?\n\n"
                        + "If the phone moves, its movement is recorded as body sway "
                        + "and the results will be wrong.")
                .setPositiveButton("Yes", (dialog, which) -> {
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton("No", null)
                .show();
    }
}
