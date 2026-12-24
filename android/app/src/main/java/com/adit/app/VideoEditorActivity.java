package com.adit.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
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
import java.util.Locale;

/** Native on-device video trim, correction, cleanup, caption and export tools. */
public class VideoEditorActivity extends Activity {
    private static final int REQUEST_VIDEO = 3001;
    private static final int REQUEST_AUDIO = 3002;
    private static final int REQUEST_STT = 3003;
    private static final int REQUEST_OVERLAY_IMAGE = 3004;

    private interface Operation {
        void run(FFmpegEngine.Callback callback);
    }

    private final List<Button> operationButtons = new ArrayList<>();
    private File inputVideo;
    private File inputAudio;
    private File overlayImage;
    private File currentOutput;
    private String assPath;
    private List<CaptionEngine.Word> currentWords = new ArrayList<>();
    private CaptionStyle captionStyle = CaptionStyle.defaultStyle();
    private String captionText = "";
    private int exportWidth = 1080;
    private int exportHeight = 1920;
    private int exportFps = 30;
    private boolean busy;

    private TextView statusView;
    private TextView fileView;
    private EditText startInput;
    private EditText endInput;
    private EditText splitInput;
    private EditText silenceInput;
    private EditText widthInput;
    private EditText heightInput;
    private EditText fpsInput;
    private Spinner lookSpinner;
    private EditText overlayXInput;
    private EditText overlayYInput;
    private EditText overlayStartInput;
    private EditText overlayDurationInput;
    private Button shareButton;
    private Button saveButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        captionText = value(getIntent().getStringExtra("captionText"));
        String styleKey = getIntent().getStringExtra("styleKey");
        if (styleKey != null) {
            try {
                captionStyle = CaptionStyle.get(styleKey).copy();
            } catch (IllegalArgumentException ignored) {
                captionStyle = CaptionStyle.defaultStyle();
            }
        }
        String textColor = getIntent().getStringExtra("textColor");
        String highlightColor = getIntent().getStringExtra("highlightColor");
        if (textColor != null && textColor.matches("[0-9A-Fa-f]{6}")) {
            captionStyle.textColor = textColor.toUpperCase(Locale.US);
        }
        if (highlightColor != null && highlightColor.matches("[0-9A-Fa-f]{6}")) {
            captionStyle.highlightColor = highlightColor.toUpperCase(Locale.US);
        }
        exportWidth = getIntent().getIntExtra("width", exportWidth);
        exportHeight = getIntent().getIntExtra("height", exportHeight);
        assPath = getIntent().getStringExtra("assPath");
        Object words = getIntent().getSerializableExtra("words");
        if (words instanceof ArrayList) {
            @SuppressWarnings("unchecked")
            ArrayList<CaptionEngine.Word> list = (ArrayList<CaptionEngine.Word>) words;
            currentWords = list;
        }
        String path = getIntent().getStringExtra("mediaPath");
        if (path != null && new File(path).exists()) {
            inputVideo = new File(path);
        }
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
        content.addView(text("استودیوی ویدیو", 28, Color.WHITE, true));
        content.addView(text("برش، اصلاح رنگ، پاک‌سازی صدا، حذف سکوت و حک کپشن — همه روی دستگاه",
                15, Color.LTGRAY, false));
        content.addView(operationButton("انتخاب ویدیو", v -> openVideo()));
        content.addView(operationButton("تایم‌لاین چندکلیپی و ترنزیشن", v ->
                startActivity(new Intent(this, TimelineActivity.class))));
        fileView = text(inputVideo == null ? "ویدیو انتخاب نشده" : "ویدیو: " + inputVideo.getName(),
                14, Color.GRAY, false);
        content.addView(fileView);

        content.addView(text("برش دقیق", 20, Color.WHITE, true));
        startInput = number("شروع (ثانیه)", "0");
        endInput = number("پایان (ثانیه)", "10");
        content.addView(startInput);
        content.addView(endInput);
        content.addView(operationButton("اعمال Trim", v -> trim()));
        splitInput = number("زمان Split (ثانیه)", "5");
        content.addView(splitInput);
        content.addView(operationButton("Split به دو کلیپ", v -> split()));

        content.addView(text("اصلاح خودکار رنگ", 20, Color.WHITE, true));
        content.addView(operationButton("Natural — طبیعی", v -> autoColor("natural")));
        content.addView(operationButton("Enhanced — تقویت‌شده", v -> autoColor("enhanced")));
        content.addView(operationButton("Creative — خلاقانه", v -> autoColor("creative")));
        lookSpinner = new Spinner(this);
        ArrayAdapter<String> lookAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"مونو", "ویンテージ", "کول", "شارپ", "وینیِت"});
        lookAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        lookSpinner.setAdapter(lookAdapter);
        content.addView(lookSpinner);
        content.addView(operationButton("اعمال فیلتر انتخابی", v -> applyLook()));
        content.addView(operationButton("پس‌زمینه تار + Fit کامل تصویر", v -> blurredBackground()));
        content.addView(operationButton("کراپ مرکزی به اندازه خروجی", v -> cropCenter()));

        content.addView(text("لایه استیکر/عکس", 20, Color.WHITE, true));
        content.addView(operationButton("انتخاب استیکر PNG", v -> openOverlayImage()));
        overlayXInput = number("X استیکر", "0");
        overlayYInput = number("Y استیکر", "0");
        overlayStartInput = number("شروع لایه", "0");
        overlayDurationInput = number("مدت لایه", "3");
        content.addView(overlayXInput);
        content.addView(overlayYInput);
        content.addView(overlayStartInput);
        content.addView(overlayDurationInput);
        content.addView(operationButton("افزودن لایه به ویدیو", v -> addOverlay()));

        content.addView(text("صدا و سکوت", 20, Color.WHITE, true));
        content.addView(operationButton("Voice Cleanup", v -> cleanVoice()));
        silenceInput = number("حداقل سکوت (ثانیه)", "0.4");
        content.addView(silenceInput);
        content.addView(operationButton("حذف سکوت هوشمند", v -> removeSilence()));
        content.addView(operationButton("انتخاب موزیک از گالری", v -> openAudio()));
        content.addView(operationButton("افزودن موزیک به ویدیو", v -> addAudio()));

        content.addView(text("کپشن و خروجی", 20, Color.WHITE, true));
        content.addView(operationButton("رونویسی واقعی ویدیو با Vosk", v -> openStt()));
        widthInput = number("عرض خروجی", String.valueOf(exportWidth));
        heightInput = number("ارتفاع خروجی", String.valueOf(exportHeight));
        fpsInput = number("فریم در ثانیه", String.valueOf(exportFps));
        content.addView(widthInput);
        content.addView(heightInput);
        content.addView(fpsInput);
        content.addView(operationButton("حک کپشن روی ویدیو", v -> burnCaptions()));
        content.addView(operationButton("خروجی ویدیو با تنظیمات", v -> renderVideo()));

        statusView = text("برای شروع یک ویدیو انتخاب کنید", 16, Color.rgb(127, 231, 255), false);
        content.addView(statusView);
        shareButton = button("اشتراک‌گذاری خروجی", v -> shareOutput());
        saveButton = button("ذخیره در گالری/دانلودها", v -> saveOutput());
        shareButton.setEnabled(false);
        saveButton.setEnabled(false);
        content.addView(shareButton);
        content.addView(saveButton);
    }

    private Button operationButton(String label, View.OnClickListener listener) {
        Button button = button(label, listener);
        operationButtons.add(button);
        return button;
    }

    private void openVideo() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("video/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب ویدیو"), REQUEST_VIDEO);
    }

    private void openAudio() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("audio/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب موزیک"), REQUEST_AUDIO);
    }

    private void openOverlayImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب استیکر"), REQUEST_OVERLAY_IMAGE);
    }

    private void openStt() {
        if (inputVideo == null) {
            Toast.makeText(this, "اول ویدیو انتخاب کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, SttActivity.class);
        intent.putExtra("mediaPath", inputVideo.getAbsolutePath());
        startActivityForResult(intent, REQUEST_STT);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        if (requestCode == REQUEST_VIDEO && data.getData() != null) {
            Uri uri = data.getData();
            setBusy(true);
            statusView.setText("در حال کپی ویدیو به فضای کاری…");
            new Thread(() -> {
                try {
                    File copied = AppFiles.copyUriToCache(getApplicationContext(), uri, "video");
                    runOnUiThread(() -> {
                        inputVideo = copied;
                        fileView.setText("ویدیو: " + copied.getName());
                        setBusy(false);
                        statusView.setText("ویدیو آماده ویرایش است");
                    });
                } catch (IOException error) {
                    runOnUiThread(() -> {
                        setBusy(false);
                        statusView.setText("خطا در خواندن ویدیو: " + error.getMessage());
                    });
                }
            }, "adit-video-import").start();
        } else if (requestCode == REQUEST_AUDIO && data.getData() != null) {
            Uri uri = data.getData();
            new Thread(() -> {
                try {
                    File copied = AppFiles.copyUriToCache(getApplicationContext(), uri, "audio");
                    runOnUiThread(() -> {
                        inputAudio = copied;
                        statusView.setText("موزیک آماده است: " + copied.getName());
                    });
                } catch (IOException error) {
                    runOnUiThread(() -> statusView.setText("خطا در خواندن موزیک"));
                }
            }, "adit-audio-import").start();
        } else if (requestCode == REQUEST_OVERLAY_IMAGE && data.getData() != null) {
            Uri uri = data.getData();
            new Thread(() -> {
                try {
                    File copied = AppFiles.copyUriToCache(getApplicationContext(), uri, "sticker");
                    runOnUiThread(() -> {
                        overlayImage = copied;
                        statusView.setText("استیکر آماده است: " + copied.getName());
                    });
                } catch (IOException error) {
                    runOnUiThread(() -> statusView.setText("خطا در خواندن استیکر"));
                }
            }, "adit-sticker-import").start();
        } else if (requestCode == REQUEST_STT) {
            Object extra = data.getSerializableExtra("words");
            if (extra instanceof ArrayList) {
                @SuppressWarnings("unchecked")
                ArrayList<CaptionEngine.Word> words = (ArrayList<CaptionEngine.Word>) extra;
                currentWords = words;
                captionText = joinWords(words);
                try {
                    assPath = writeAss().getAbsolutePath();
                    statusView.setText(words.size() + " کلمه واقعی برای حک کپشن آماده شد");
                } catch (IOException error) {
                    statusView.setText("خطا در ساخت فایل ASS: " + error.getMessage());
                }
            }
        }
    }

    private void trim() {
        if (!requireVideo()) {
            return;
        }
        try {
            double start = Double.parseDouble(startInput.getText().toString().trim());
            double end = Double.parseDouble(endInput.getText().toString().trim());
            if (start < 0 || end <= start) {
                throw new NumberFormatException();
            }
            runOperation(callback -> FFmpegEngine.trim(inputVideo.getAbsolutePath(),
                    outputFile("trim.mp4").getAbsolutePath(), start, end, callback));
        } catch (NumberFormatException error) {
            Toast.makeText(this, "شروع و پایان معتبر وارد کنید", Toast.LENGTH_SHORT).show();
        }
    }

    private void split() {
        if (!requireVideo()) {
            return;
        }
        try {
            double at = Double.parseDouble(splitInput.getText().toString().trim());
            if (at <= 0) {
                throw new NumberFormatException();
            }
            String base = "split_" + System.currentTimeMillis();
            runOperation(callback -> FFmpegEngine.split(inputVideo.getAbsolutePath(),
                    outputFile(base + "_part1.mp4").getAbsolutePath(),
                    outputFile(base + "_part2.mp4").getAbsolutePath(), at, callback));
        } catch (NumberFormatException error) {
            Toast.makeText(this, "زمان Split معتبر نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private void autoColor(String look) {
        if (!requireVideo()) {
            return;
        }
        runOperation(callback -> FFmpegEngine.autoColor(inputVideo.getAbsolutePath(),
                outputFile("color_" + look + ".mp4").getAbsolutePath(), look, callback));
    }

    private void applyLook() {
        if (!requireVideo()) {
            return;
        }
        String[] looks = {"mono", "vintage", "cool", "sharpen", "vignette"};
        int position = lookSpinner.getSelectedItemPosition();
        String look = position >= 0 && position < looks.length ? looks[position] : "vignette";
        runOperation(callback -> FFmpegEngine.applyLook(inputVideo.getAbsolutePath(),
                outputFile("look_" + look + ".mp4").getAbsolutePath(), look, callback));
    }

    private void cropCenter() {
        if (!requireVideo()) {
            return;
        }
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(inputVideo.getAbsolutePath());
            int sourceWidth = Integer.parseInt(retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int sourceHeight = Integer.parseInt(retriever.extractMetadata(
                    MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            readExportSettings();
            int cropWidth = Math.min(sourceWidth, exportWidth);
            int cropHeight = Math.min(sourceHeight, exportHeight);
            int x = Math.max(0, (sourceWidth - cropWidth) / 2);
            int y = Math.max(0, (sourceHeight - cropHeight) / 2);
            runOperation(callback -> FFmpegEngine.crop(inputVideo.getAbsolutePath(),
                    outputFile("center_crop.mp4").getAbsolutePath(), cropWidth, cropHeight,
                    x, y, callback));
        } catch (Exception error) {
            statusView.setText("خواندن ابعاد ویدیو ممکن نبود: " + error.getMessage());
        } finally {
            try {
                retriever.release();
            } catch (IOException ignored) {
                // The metadata reader is best-effort; FFmpeg can still use the file.
            }
        }
    }

    private void blurredBackground() {
        if (!requireVideo()) {
            return;
        }
        readExportSettings();
        runOperation(callback -> FFmpegEngine.blurredBackground(inputVideo.getAbsolutePath(),
                outputFile("blurred_background.mp4").getAbsolutePath(), exportWidth, exportHeight,
                callback));
    }

    private void addOverlay() {
        if (!requireVideo() || overlayImage == null) {
            Toast.makeText(this, "ویدیو و استیکر هر دو لازم هستند", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            int x = Integer.parseInt(overlayXInput.getText().toString().trim());
            int y = Integer.parseInt(overlayYInput.getText().toString().trim());
            double start = Double.parseDouble(overlayStartInput.getText().toString().trim());
            double duration = Double.parseDouble(overlayDurationInput.getText().toString().trim());
            if (start < 0 || duration <= 0) {
                throw new NumberFormatException();
            }
            runOperation(callback -> FFmpegEngine.overlayImage(inputVideo.getAbsolutePath(),
                    overlayImage.getAbsolutePath(), outputFile("with_sticker.mp4").getAbsolutePath(),
                    x, y, start, duration, callback));
        } catch (NumberFormatException error) {
            Toast.makeText(this, "مختصات یا تایمینگ استیکر معتبر نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private void cleanVoice() {
        if (!requireVideo()) {
            return;
        }
        runOperation(callback -> FFmpegEngine.cleanVoice(inputVideo.getAbsolutePath(),
                outputFile("voice_clean.mp4").getAbsolutePath(), callback));
    }

    private void removeSilence() {
        if (!requireVideo()) {
            return;
        }
        try {
            double threshold = Double.parseDouble(silenceInput.getText().toString().trim());
            runOperation(callback -> FFmpegEngine.removeSilenceAudio(inputVideo.getAbsolutePath(),
                    outputFile("silence_removed.mp4").getAbsolutePath(), threshold, callback));
        } catch (NumberFormatException error) {
            Toast.makeText(this, "مدت سکوت معتبر نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private void addAudio() {
        if (!requireVideo() || inputAudio == null) {
            Toast.makeText(this, "ویدیو و موزیک هر دو لازم هستند", Toast.LENGTH_SHORT).show();
            return;
        }
        runOperation(callback -> FFmpegEngine.addAudio(inputVideo.getAbsolutePath(),
                inputAudio.getAbsolutePath(), outputFile("with_music.mp4").getAbsolutePath(), callback));
    }

    private void burnCaptions() {
        if (!requireVideo()) {
            return;
        }
        try {
            if (assPath == null) {
                assPath = writeAss().getAbsolutePath();
            }
            readExportSettings();
            runOperation(callback -> FFmpegEngine.burnAss(inputVideo.getAbsolutePath(), assPath,
                    outputFile("burned_captions.mp4").getAbsolutePath(), exportWidth, exportHeight,
                    exportFps, callback));
        } catch (IOException | NumberFormatException error) {
            statusView.setText("کپشن یا تنظیمات خروجی معتبر نیست: " + error.getMessage());
        }
    }

    private void renderVideo() {
        if (!requireVideo()) {
            return;
        }
        try {
            readExportSettings();
            runOperation(callback -> FFmpegEngine.render(inputVideo.getAbsolutePath(),
                    outputFile("export.mp4").getAbsolutePath(), assPath, exportWidth, exportHeight,
                    exportFps, callback));
        } catch (NumberFormatException error) {
            Toast.makeText(this, "رزولوشن یا فریم‌ریت معتبر نیست", Toast.LENGTH_SHORT).show();
        }
    }

    private File writeAss() throws IOException {
        if (currentWords.isEmpty()) {
            currentWords = CaptionEngine.estimate(captionText);
        }
        if (currentWords.isEmpty()) {
            throw new IOException("ابتدا رونویسی یا متن کپشن را وارد کنید");
        }
        return AppFiles.writeTextCache(getApplicationContext(), "captions",
                "adit_" + System.currentTimeMillis() + ".ass",
                CaptionEngine.toAss(currentWords, captionStyle, exportWidth, exportHeight));
    }

    private void readExportSettings() {
        exportWidth = positiveInt(widthInput, 1080);
        exportHeight = positiveInt(heightInput, 1920);
        exportFps = positiveInt(fpsInput, 30);
    }

    private int positiveInt(EditText input, int fallback) {
        try {
            int value = Integer.parseInt(input.getText().toString().trim());
            return value > 0 ? value : fallback;
        } catch (NumberFormatException error) {
            return fallback;
        }
    }

    private void runOperation(Operation operation) {
        if (busy) {
            return;
        }
        setBusy(true);
        statusView.setText("در حال پردازش روی دستگاه…");
        operation.run(new FFmpegEngine.Callback() {
            @Override
            public void onSuccess(File output) {
                runOnUiThread(() -> {
                    currentOutput = output;
                    setBusy(false);
                    shareButton.setEnabled(true);
                    saveButton.setEnabled(true);
                    statusView.setText("خروجی آماده است: " + output.getName());
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> {
                    setBusy(false);
                    statusView.setText("خطای FFmpeg: " + message);
                });
            }
        });
    }

    private void setBusy(boolean value) {
        busy = value;
        for (Button button : operationButtons) {
            button.setEnabled(!value);
        }
    }

    private boolean requireVideo() {
        if (inputVideo != null && inputVideo.exists()) {
            return true;
        }
        Toast.makeText(this, "اول یک ویدیو انتخاب کنید", Toast.LENGTH_SHORT).show();
        return false;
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
            Toast.makeText(this, "خطا در ذخیره: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String joinWords(List<CaptionEngine.Word> words) {
        StringBuilder value = new StringBuilder();
        for (CaptionEngine.Word word : words) {
            if (value.length() > 0) {
                value.append(' ');
            }
            value.append(word.text);
        }
        return value.toString();
    }

    private static String value(String value) {
        return value == null ? "" : value;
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

    private EditText number(String hint, String value) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setHintTextColor(Color.GRAY);
        view.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        view.setBackgroundColor(Color.rgb(35, 35, 42));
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
