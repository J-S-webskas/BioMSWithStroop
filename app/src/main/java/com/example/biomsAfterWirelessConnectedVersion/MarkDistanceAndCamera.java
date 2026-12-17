package com.example.biomsAfterWirelessConnectedVersion;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;


public class MarkDistanceAndCamera extends AppCompatActivity {

    private static final int CAMERA_PERMISSION_REQUEST_CODE = 100;
    private static boolean preview = true;
    private String pendingAssessmentType;
    private boolean pendingSomeoneRecord;
    private NestedScrollView pendingScrollView;
    private FrameLayout pendingFragmentContainer;

    // In on Create view, if users click the "I will prop the camera up", automatically set the camera to front facing (for preview & test)
    // Show the 2nd title, body and images
    // Otherwise, set it to back camera
    // Pass a notice into the markDistance activity to not show the 2nd title, body, and images

    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_instructions_mark_distance);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(ContextCompat.getColor(this, android.R.color.white));

            // Make status bar icons dark (for better visibility on white background)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                View decorView = window.getDecorView();
                decorView.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            }
        }
        Intent intent = getIntent();
        String assessmentType = intent.getStringExtra("assessmentType");
        boolean someoneRecord = intent.getBooleanExtra("someoneRecord", false);
        boolean seeInstructionsOnly = intent.getBooleanExtra("seeInstructionsOnly", false);
        Log.d("MarkDistanceAndCamera recieving", "seeInstructions seeInstructionsOnly recieved as " + seeInstructionsOnly);
        setupTestControls(assessmentType, someoneRecord, seeInstructionsOnly);

        // set the visibility of the dualTaskRecordARJ & sensoryAtaxiaRecordARJ
        // Grey out Dual Task textview if necessary
    }

    private void setupTestControls(String assessmentType, boolean someoneRecord, boolean seeInstructionsOnly) {
        Button next = findViewById(R.id.next);
        FrameLayout fragmentContainer = findViewById(R.id.fragment_container);
        ImageButton back = findViewById(R.id.back);
        CheckBox propRecording = findViewById(R.id.propRecording);
        TextView surfaceBody = findViewById(R.id.surfaceBody);
        NestedScrollView scrollView = findViewById(R.id.nested_scroll_view); // Add this
        TextView previewModeNext = findViewById(R.id.previewModeNext);
        CheckBox walk = findViewById(R.id.walk);
        TextView sensoryAtaxia = findViewById(R.id.SensoryAtaxia);
        TextView dualTask = findViewById(R.id.DualTask);
        TextView swaAndBalance = findViewById(R.id.SwayAreaAndBalance);

        if (!seeInstructionsOnly) {
            swaAndBalance.setVisibility(GONE);
            if (assessmentType.equals("SwayAreaAndBalance")) {
                sensoryAtaxia.setVisibility(GONE);
                dualTask.setVisibility(GONE);
            } else if (assessmentType.equals("SensoryAtaxia")) {
                dualTask.setVisibility(GONE);
                sensoryAtaxia.setText("Stand feet together, hands clamped to the sides of your body, eyes closed, facing the camera.");            } else if (assessmentType.equals("DualTask")) {
                sensoryAtaxia.setVisibility(GONE);
                dualTask.setText("Stand feet together, hands clamped to the sides of your body, eyes open, saying the ink colors out loud.");
            }
        }


        if (seeInstructionsOnly) {
            next.setVisibility(GONE);
            previewModeNext.setText("Only check off the boxes after you've completed them.");
            Log.d("Entering if", "if entered");
        }

        ImageView propRecord = findViewById(R.id.propRecord);

        if (someoneRecord) {
            propRecording.setVisibility(GONE);
            surfaceBody.setVisibility(GONE);
            propRecord.setVisibility(GONE);
        }

        next.setOnClickListener(v -> requestPermissionsAndLaunchPreview(
                assessmentType, someoneRecord, scrollView, fragmentContainer));

        if (!seeInstructionsOnly) {
            // Normal test flow goes straight to camera preview. The setup
            // checklist is shown after Start Test is tapped in preview,
            // instead of showing these instructions before the preview.
            scrollView.setVisibility(GONE);
            scrollView.post(() -> requestPermissionsAndLaunchPreview(
                    assessmentType, someoneRecord, scrollView, fragmentContainer));
        }

        // Re-enable scrolling when returning from fragment
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
                if (scrollView != null) {
                    scrollView.setVisibility(VISIBLE);
                }
            }
        });

        back.setOnClickListener(v -> {
            finish();
        });
    }

    private void requestPermissionsAndLaunchPreview(String assessmentType,
                                                    boolean someoneRecord,
                                                    NestedScrollView scrollView,
                                                    FrameLayout fragmentContainer) {
        pendingAssessmentType = assessmentType;
        pendingSomeoneRecord = someoneRecord;
        pendingScrollView = scrollView;
        pendingFragmentContainer = fragmentContainer;

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CAMERA},
                    CAMERA_PERMISSION_REQUEST_CODE);
            return;
        }

        if ("DualTask".equals(assessmentType)
                && ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_CODE_AUDIO_PERM);
            return;
        }

        launchCameraPreview(assessmentType, someoneRecord, scrollView, fragmentContainer);
    }

    /** The camera launch that used to run directly from Next. */
    private void launchCameraPreview(String assessmentType, boolean someoneRecord,
                                     NestedScrollView scrollView, FrameLayout fragmentContainer) {
        if (getSupportFragmentManager().findFragmentById(R.id.fragment_container) != null) {
            return;
        }
        if (scrollView != null) {
            scrollView.setVisibility(GONE);
        }

        Bundle bundle = new Bundle();
        bundle.putString("assessmentType", assessmentType);
        bundle.putBoolean("someoneRecord", someoneRecord);
        bundle.putBoolean("preview", preview);

        fragmentContainer.setVisibility(VISIBLE);

        CameraFragment fragment = new CameraFragment();
        fragment.setArguments(bundle);

        getSupportFragmentManager()
                .beginTransaction()
                .add(R.id.fragment_container, fragment)
                .addToBackStack("camera")
                .commit();
    }

    private static final int REQUEST_CODE_AUDIO_PERM = 300;
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == CAMERA_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestPermissionsAndLaunchPreview(pendingAssessmentType,
                        pendingSomeoneRecord, pendingScrollView,
                        pendingFragmentContainer);
            } else {
                Toast.makeText(this, "Camera permission is required for this test.",
                        Toast.LENGTH_LONG).show();
                finish();
            }
            return;
        }

        if (requestCode == REQUEST_CODE_AUDIO_PERM) {
            if (grantResults.length > 0
                    && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestPermissionsAndLaunchPreview(pendingAssessmentType,
                        pendingSomeoneRecord, pendingScrollView,
                        pendingFragmentContainer);
            } else {
                new AlertDialog.Builder(this)
                        .setTitle("Microphone Required")
                        .setMessage("The Dual Task test needs microphone access to detect your spoken answers. "
                                + "Without it, the test cannot run.")
                        .setPositiveButton("Try Again", (d, w) ->
                                requestPermissionsAndLaunchPreview(pendingAssessmentType,
                                        pendingSomeoneRecord, pendingScrollView,
                                        pendingFragmentContainer))
                        .setNegativeButton("Cancel", (d, w) -> finish())
                        .setCancelable(false)
                        .show();
            }
        }
    }
    private void setupVideoView(VideoView videoView, Uri uri) {
        videoView.setVideoURI(uri);
        videoView.setOnPreparedListener(mp -> {
            videoView.start();
            mp.setLooping(true);
        });
        videoView.setOnErrorListener((mp, what, extra) -> {
            // Log error and handle gracefully
            return true; // Return true to indicate error was handled
        });
    }

    private void pauseAllVideos(VideoView... videos) {
        for (VideoView v : videos) {
            if (v != null && v.isPlaying()) {
                v.pause();
            }
        }
    }

    private void resumeAllVideos(VideoView... videos) {
        for (VideoView v : videos) {
            if (v != null && !v.isPlaying()) {
                v.start();
            }
        }
    }
}
