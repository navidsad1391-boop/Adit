package com.adit.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaRecorder;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Offline Vosk transcription screen with real word timestamps. */
public class SttActivity extends Activity {
    private static final int REQUEST_MEDIA = 2001;
    private static final int REQUEST_RECORD_PERMISSION = 2002;

    private Spinner languageSpinner;
    private TextView statusView;
    private TextView resultView;
    private TextView fileView;
    private Button transcribeButton;
    private Button useButton;
    private Button recordButton;
    private MediaRecorder recorder;
    private File recordingFile;
    private boolean recording;
    private Uri selectedUri;
    private File mediaFile;
    private List<CaptionEngine.Word> recognizedWords = new ArrayList<>();
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        buildUi();
        String initialPath = getIntent().getStringExtra("mediaPath");
        if (initialPath != null && new File(initialPath).exists()) {
            mediaFile = new File(initialPath);
            fileView.setText("فایل: " + mediaFile.getName());
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(13, 13, 16));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(40));
        scroll.addView(content, new ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        content.addView(text("رونویسی آفلاین با Vosk", 28, Color.WHITE, true));
        content.addView(text("تایمینگ واقعی هر کلمه؛ مدل فقط یک‌بار دانلود می‌شود و بعد آفلاین کار می‌کند.",
                15, Color.LTGRAY, false));
        content.addView(text("زبان گفتار", 16, Color.LTGRAY, false));
        languageSpinner = new Spinner(this);
        List<String> labels = new ArrayList<>();
        for (VoskModelManager.Language language : VoskModelManager.languages()) {
            labels.add(language.label + " · " + language.sizeLabel);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        languageSpinner.setAdapter(adapter);
        languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recognizedWords = new ArrayList<>();
                resultView.setText("هنوز رونویسی انجام نشده");
                useButton.setEnabled(false);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        content.addView(languageSpinner);
        content.addView(button("انتخاب فایل صوتی یا ویدیو", v -> openMedia()));
        recordButton = button("ضبط میکروفون و رونویسی", v -> toggleRecording());
        content.addView(recordButton);
        fileView = text("فایل انتخاب نشده", 14, Color.GRAY, false);
        content.addView(fileView);
        transcribeButton = button("شروع رونویسی و تایمینگ کلمه‌ای", v -> startTranscription());
        content.addView(transcribeButton);
        statusView = text("برای شروع یک فایل انتخاب کنید", 16, Color.rgb(127, 231, 255), false);
        content.addView(statusView);
        resultView = text("هنوز رونویسی انجام نشده", 18, Color.WHITE, false);
        resultView.setMinLines(4);
        content.addView(resultView);
        useButton = button("استفاده از این کپشن در ادیتور", v -> useCaptions());
        useButton.setEnabled(false);
        content.addView(useButton);
        content.addView(text("برای مدل فارسی حدود ۴۷ مگابایت و برای عربی حدود ۳۱۸ مگابایت فضای ذخیره‌سازی لازم است.",
                13, Color.GRAY, false));
    }

    private void toggleRecording() {
        if (recording) {
            stopRecording();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},
                    REQUEST_RECORD_PERMISSION);
            return;
        }
        startRecording();
    }

    private void startRecording() {
        try {
            recordingFile = File.createTempFile("adit-mic-", ".m4a", getCacheDir());
            recorder = new MediaRecorder();
            recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setOutputFile(recordingFile.getAbsolutePath());
            recorder.prepare();
            recorder.start();
            recording = true;
            recordButton.setText("توقف ضبط و شروع رونویسی");
            statusView.setText("در حال ضبط صدا…");
        } catch (Exception error) {
            releaseRecorder();
            statusView.setText("ضبط میکروفون ممکن نبود: " + error.getMessage());
        }
    }

    private void stopRecording() {
        if (!recording) {
            return;
        }
        try {
            recorder.stop();
            recording = false;
            releaseRecorder();
            mediaFile = recordingFile;
            fileView.setText("صدا ضبط شد: " + recordingFile.getName());
            recordButton.setText("ضبط میکروفون و رونویسی");
            statusView.setText("صدا آماده رونویسی است");
            startTranscription();
        } catch (Exception error) {
            recording = false;
            releaseRecorder();
            statusView.setText("ضبط کامل نشد: " + error.getMessage());
        }
    }

    private void releaseRecorder() {
        if (recorder != null) {
            try {
                recorder.release();
            } catch (Exception ignored) {
            }
            recorder = null;
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_RECORD_PERMISSION && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startRecording();
        }
    }

    private void openMedia() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/*", "video/*"});
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب صوت یا ویدیو"), REQUEST_MEDIA);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_MEDIA || resultCode != RESULT_OK || data == null
                || data.getData() == null) {
            return;
        }
        selectedUri = data.getData();
        busy = true;
        transcribeButton.setEnabled(false);
        statusView.setText("در حال آماده‌سازی فایل برای رونویسی…");
        new Thread(() -> {
            try {
                File copied = AppFiles.copyUriToCache(getApplicationContext(), selectedUri, "stt-media");
                runOnUiThread(() -> {
                    mediaFile = copied;
                    fileView.setText("فایل: " + copied.getName());
                    statusView.setText("فایل آماده است");
                    busy = false;
                    transcribeButton.setEnabled(true);
                });
            } catch (IOException error) {
                runOnUiThread(() -> {
                    busy = false;
                    transcribeButton.setEnabled(true);
                    statusView.setText("خواندن فایل ممکن نبود: " + error.getMessage());
                });
            }
        }, "adit-import-media").start();
    }

    private void startTranscription() {
        if (busy) {
            return;
        }
        if (mediaFile == null) {
            Toast.makeText(this, "اول یک فایل انتخاب کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        busy = true;
        transcribeButton.setEnabled(false);
        useButton.setEnabled(false);
        VoskModelManager.Language language = VoskModelManager.languages()
                .get(languageSpinner.getSelectedItemPosition());
        VoskTranscriber.transcribe(getApplicationContext(), mediaFile.getAbsolutePath(), language.id,
                new VoskTranscriber.Callback() {
                    @Override
                    public void onStatus(String message) {
                        runOnUiThread(() -> statusView.setText(message));
                    }

                    @Override
                    public void onSuccess(List<CaptionEngine.Word> words) {
                        runOnUiThread(() -> {
                            recognizedWords = words;
                            busy = false;
                            transcribeButton.setEnabled(true);
                            useButton.setEnabled(true);
                            statusView.setText(words.size() + " کلمه با تایمینگ واقعی پیدا شد");
                            StringBuilder preview = new StringBuilder();
                            for (CaptionEngine.Word word : words) {
                                if (preview.length() > 0) {
                                    preview.append(' ');
                                }
                                preview.append(word.text);
                            }
                            resultView.setText(preview.toString());
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> {
                            busy = false;
                            transcribeButton.setEnabled(true);
                            statusView.setText("خطا: " + message);
                        });
                    }
                });
    }

    @Override
    protected void onDestroy() {
        recording = false;
        releaseRecorder();
        super.onDestroy();
    }

    private void useCaptions() {
        if (recognizedWords.isEmpty()) {
            return;
        }
        Intent result = new Intent();
        result.putExtra("words", new ArrayList<>(recognizedWords));
        if (mediaFile != null) {
            result.putExtra("mediaPath", mediaFile.getAbsolutePath());
        }
        setResult(RESULT_OK, result);
        finish();
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(4), dp(6), dp(4), dp(6));
        if (bold) {
            view.setTypeface(view.getTypeface(), android.graphics.Typeface.BOLD);
        }
        return view;
    }

    private Button button(String label, View.OnClickListener listener) {
        Button view = new Button(this);
        view.setText(label);
        view.setTextColor(Color.WHITE);
        view.setTextSize(15);
        view.setAllCaps(false);
        view.setBackgroundColor(Color.rgb(91, 65, 145));
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setOnClickListener(listener);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
