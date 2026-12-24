package com.adit.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Multi-clip timeline: pick, reorder, remove, concat and transition clips. */
public class TimelineActivity extends Activity {
    private static final int REQUEST_CLIPS = 4001;

    private final List<File> clips = new ArrayList<>();
    private LinearLayout clipList;
    private TextView statusView;
    private Spinner transitionSpinner;
    private EditText durationInput;
    private File currentOutput;
    private boolean busy;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        buildUi();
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
        content.addView(text("تایم‌لاین چندکلیپی", 28, Color.WHITE, true));
        content.addView(text("کلیپ‌ها را انتخاب کنید، با دکمه‌های بالا/پایین مرتب کنید و سپس concatenation یا ترنزیشن بسازید.",
                15, Color.LTGRAY, false));
        content.addView(button("افزودن کلیپ‌های ویدیو", v -> openClips()));
        clipList = new LinearLayout(this);
        clipList.setOrientation(LinearLayout.VERTICAL);
        content.addView(clipList);
        content.addView(text("ترنزیشن بین دو کلیپ", 20, Color.WHITE, true));
        transitionSpinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"fade", "slideleft", "circleopen", "dissolve", "warp"});
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        transitionSpinner.setAdapter(adapter);
        content.addView(transitionSpinner);
        durationInput = new EditText(this);
        durationInput.setText("0.8");
        durationInput.setHint("مدت ترنزیشن (ثانیه)");
        durationInput.setTextColor(Color.WHITE);
        durationInput.setHintTextColor(Color.GRAY);
        content.addView(durationInput);
        content.addView(button("ساخت concat از ترتیب فعلی", v -> concat()));
        content.addView(button("ساخت ترنزیشن بین دو کلیپ", v -> transition()));
        statusView = text("هنوز کلیپی انتخاب نشده", 16, Color.rgb(127, 231, 255), false);
        content.addView(statusView);
        content.addView(button("اشتراک خروجی", v -> shareOutput()));
        content.addView(button("ذخیره خروجی", v -> saveOutput()));
        rebuildClips();
    }

    private void openClips() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب کلیپ‌ها"), REQUEST_CLIPS);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_CLIPS || resultCode != RESULT_OK || data == null) {
            return;
        }
        List<Uri> uris = new ArrayList<>();
        ClipData clipData = data.getClipData();
        if (clipData != null) {
            for (int i = 0; i < clipData.getItemCount(); i++) {
                uris.add(clipData.getItemAt(i).getUri());
            }
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        if (uris.isEmpty()) {
            return;
        }
        busy = true;
        statusView.setText("در حال کپی کلیپ‌ها…");
        new Thread(() -> {
            List<File> copied = new ArrayList<>();
            try {
                for (Uri uri : uris) {
                    copied.add(AppFiles.copyUriToCache(getApplicationContext(), uri, "timeline"));
                }
                runOnUiThread(() -> {
                    clips.addAll(copied);
                    busy = false;
                    statusView.setText(clips.size() + " کلیپ در تایم‌لاین");
                    rebuildClips();
                });
            } catch (IOException error) {
                runOnUiThread(() -> {
                    busy = false;
                    statusView.setText("خطا در کپی کلیپ: " + error.getMessage());
                });
            }
        }, "adit-timeline-import").start();
    }

    private void rebuildClips() {
        clipList.removeAllViews();
        for (int i = 0; i < clips.size(); i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(6), dp(6), dp(6), dp(6));
            row.setBackgroundColor(Color.rgb(30, 30, 38));
            TextView name = text((i + 1) + ". " + clips.get(i).getName(), 14, Color.WHITE, false);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            row.addView(smallButton("↑", v -> move(index, -1)));
            row.addView(smallButton("↓", v -> move(index, 1)));
            row.addView(smallButton("حذف", v -> {
                clips.remove(index);
                rebuildClips();
            }));
            clipList.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void move(int index, int direction) {
        int target = index + direction;
        if (target < 0 || target >= clips.size()) {
            return;
        }
        File temporary = clips.get(index);
        clips.set(index, clips.get(target));
        clips.set(target, temporary);
        rebuildClips();
    }

    private void concat() {
        if (!readyForOutput()) {
            return;
        }
        List<String> paths = new ArrayList<>();
        for (File clip : clips) {
            paths.add(clip.getAbsolutePath());
        }
        File output = outputFile("timeline_" + System.currentTimeMillis() + ".mp4");
        runFFmpeg(callback -> FFmpegEngine.concat(paths, output.getAbsolutePath(), callback), output);
    }

    private void transition() {
        if (clips.size() != 2) {
            Toast.makeText(this, "برای ترنزیشن دقیقا دو کلیپ انتخاب کنید", Toast.LENGTH_LONG).show();
            return;
        }
        if (!readyForOutput()) {
            return;
        }
        final double duration;
        try {
            duration = Double.parseDouble(durationInput.getText().toString().trim());
            if (duration <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException error) {
            Toast.makeText(this, "مدت ترنزیشن معتبر نیست", Toast.LENGTH_SHORT).show();
            return;
        }
        String type = transitionSpinner.getSelectedItem().toString();
        File output = outputFile("transition_" + System.currentTimeMillis() + ".mp4");
        runFFmpeg(callback -> FFmpegEngine.transition(clips.get(0).getAbsolutePath(),
                clips.get(1).getAbsolutePath(), output.getAbsolutePath(), type, 1080, 1920,
                duration, callback), output);
    }

    private boolean readyForOutput() {
        if (busy) {
            return false;
        }
        if (clips.size() < 2) {
            Toast.makeText(this, "حداقل دو کلیپ لازم است", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void runFFmpeg(FfmpegOperation operation, File output) {
        busy = true;
        statusView.setText("در حال ساخت خروجی تایم‌لاین…");
        operation.run(new FFmpegEngine.Callback() {
            @Override
            public void onSuccess(File file) {
                runOnUiThread(() -> {
                    currentOutput = file;
                    busy = false;
                    statusView.setText("خروجی آماده است: " + file.getName());
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    busy = false;
                    statusView.setText("خطای FFmpeg: " + message);
                });
            }
        });
    }

    private interface FfmpegOperation {
        void run(FFmpegEngine.Callback callback);
    }

    private File outputFile(String name) {
        File directory = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (directory == null) {
            directory = getCacheDir();
        }
        directory = new File(directory, "Adit");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IllegalStateException("Could not create output directory");
        }
        return new File(directory, name);
    }

    private void shareOutput() {
        if (currentOutput != null) {
            AppFiles.share(this, currentOutput, "video/mp4");
        }
    }

    private void saveOutput() {
        if (currentOutput == null) {
            return;
        }
        try {
            String path = AppFiles.saveToMediaStore(this, currentOutput, "video/mp4");
            Toast.makeText(this, "ذخیره شد: " + path, Toast.LENGTH_LONG).show();
        } catch (IOException error) {
            Toast.makeText(this, "خطا در ذخیره", Toast.LENGTH_LONG).show();
        }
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
        view.setAllCaps(false);
        view.setBackgroundColor(Color.rgb(91, 65, 145));
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setOnClickListener(listener);
        return view;
    }

    private Button smallButton(String label, View.OnClickListener listener) {
        Button view = button(label, listener);
        view.setTextSize(12);
        view.setPadding(dp(4), dp(2), dp(4), dp(2));
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
