package com.adit.app;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Main native Android screen for covers, motion and captions. */
public class MainActivity extends Activity {
    private static final int REQUEST_IMAGE = 1001;
    private static final int REQUEST_AUDIO = 1002;
    private static final int REQUEST_VIDEO_EDITOR = 1003;
    private static final int REQUEST_STT = 1004;
    private static final int REQUEST_WORD_EDITOR = 1005;

    private final List<CoverTemplate> templates = CoverTemplate.all();
    private String categoryFilter = "all";
    private CoverTemplate selectedTemplate;
    private Bitmap selectedImage;
    private Bitmap originalSelectedImage;
    private List<CaptionEngine.Word> currentWords = new ArrayList<>();
    private CaptionStyle selectedCaptionStyle = CaptionStyle.defaultStyle();
    private File lastCoverFile;
    private File lastMotionFile;

    private ScrollView rootScroll;
    private LinearLayout galleryContainer;
    private LinearLayout editorSection;
    private CoverView editorPreview;
    private EditText titleInput;
    private EditText subtitleInput;
    private EditText captionInput;
    private TextView captionPreview;
    private SeekBar brightnessSeek;
    private SeekBar contrastSeek;
    private SeekBar saturationSeek;
    private SeekBar warmthSeek;
    private SpeechRecognizer speechRecognizer;
    private Spinner captionStyleSpinner;
    private EditText captionTextColor;
    private EditText captionHighlightColor;
    private Spinner captionExportMode;
    private Spinner publishPlatformSpinner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        selectedTemplate = templates.get(0);
        buildUi();
    }

    private void buildUi() {
        rootScroll = new ScrollView(this);
        rootScroll.setFillViewport(true);
        rootScroll.setBackgroundColor(Color.rgb(13, 13, 16));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(40));
        rootScroll.addView(content, new ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(rootScroll);

        content.addView(text("Adit", 36, Color.WHITE, true));
        content.addView(text("کاور، موشن و کپشن خودکار — نسخه اندروید", 16, Color.LTGRAY, false));
        content.addView(text("قالب‌های کاور", 24, Color.WHITE, true));

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL);
        filters.setGravity(Gravity.CENTER);
        addFilterButton(filters, "همه", "all");
        addFilterButton(filters, "ریلز", CoverTemplate.REEL);
        addFilterButton(filters, "استوری", CoverTemplate.STORY);
        addFilterButton(filters, "یوتیوب", CoverTemplate.YOUTUBE);
        addFilterButton(filters, "پست تصویری", CoverTemplate.POST);
        content.addView(filters, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        galleryContainer = new LinearLayout(this);
        galleryContainer.setOrientation(LinearLayout.VERTICAL);
        content.addView(galleryContainer, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        rebuildGallery();

        buildEditor(content);
        buildCaptionSection(content);
        buildToolsSection(content);
    }

    private void buildToolsSection(LinearLayout content) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(0, dp(28), 0, dp(12));
        content.addView(section, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        section.addView(text("ابزارهای کامل تولید محتوا", 24, Color.WHITE, true));
        section.addView(button("استودیوی ویدیو، برش و خروجی", v -> openVideoEditor()));
        section.addView(button("تایم‌لاین چندکلیپی و ترنزیشن", v -> openTimeline()));
        section.addView(button("رونویسی واقعی ویدیو با تایمینگ کلمه‌ای", v -> openStt()));
        section.addView(button("AI Studio و Publish Kit", v -> openAiStudio()));
        section.addView(text("پلتفرم انتشار", 16, Color.LTGRAY, false));
        publishPlatformSpinner = new Spinner(this);
        ArrayAdapter<String> publishAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Instagram", "TikTok", "Telegram", "YouTube"});
        publishAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        publishPlatformSpinner.setAdapter(publishAdapter);
        section.addView(publishPlatformSpinner);
    }

    private void addFilterButton(LinearLayout parent, String label, String value) {
        Button button = button(label, v -> {
            categoryFilter = value;
            rebuildGallery();
        });
        button.setTextSize(13);
        parent.addView(button, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
    }

    private void rebuildGallery() {
        galleryContainer.removeAllViews();
        List<CoverTemplate> visible = new ArrayList<>();
        for (CoverTemplate template : templates) {
            if ("all".equals(categoryFilter) || template.category.equals(categoryFilter)) {
                visible.add(template);
            }
        }
        for (int i = 0; i < visible.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setBaselineAligned(false);
            row.addView(coverCard(visible.get(i)), new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            if (i + 1 < visible.size()) {
                row.addView(coverCard(visible.get(i + 1)), new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            } else {
                View spacer = new View(this);
                row.addView(spacer, new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            }
            galleryContainer.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private LinearLayout coverCard(CoverTemplate template) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(6), dp(6), dp(6), dp(12));
        card.setOnClickListener(v -> selectTemplate(template));

        CoverView preview = new CoverView(this);
        preview.setTemplate(template);
        card.addView(preview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(210)));
        card.addView(text(template.name, 15, Color.WHITE, true));
        Button select = button("انتخاب", v -> selectTemplate(template));
        select.setTextSize(12);
        card.addView(select, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private void selectTemplate(CoverTemplate template) {
        selectedTemplate = template;
        selectedImage = null;
        originalSelectedImage = null;
        editorPreview.setTemplate(template);
        editorPreview.setImage(null);
        titleInput.setText(template.title);
        subtitleInput.setText(template.subtitle);
        editorSection.setVisibility(View.VISIBLE);
        rootScroll.fullScroll(View.FOCUS_DOWN);
        Toast.makeText(this, "قالب «" + template.name + "» انتخاب شد", Toast.LENGTH_SHORT).show();
    }

    private void buildEditor(LinearLayout content) {
        editorSection = new LinearLayout(this);
        editorSection.setOrientation(LinearLayout.VERTICAL);
        editorSection.setPadding(0, dp(28), 0, dp(12));
        content.addView(editorSection, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        editorSection.addView(text("ویرایش کاور", 24, Color.WHITE, true));

        editorPreview = new CoverView(this);
        editorPreview.setTemplate(selectedTemplate);
        editorSection.addView(editorPreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(420)));

        titleInput = editText("عنوان", selectedTemplate.title);
        titleInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                editorPreview.setTitle(editable.toString());
            }
        });
        editorSection.addView(titleInput);

        subtitleInput = editText("زیرعنوان", selectedTemplate.subtitle);
        subtitleInput.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable editable) {
                editorPreview.setSubtitle(editable.toString());
            }
        });
        editorSection.addView(subtitleInput);

        editorSection.addView(button("انتخاب تصویر از گالری", v -> openImagePicker()));
        editorSection.addView(button("حذف پس‌زمینه سوژه با ML Kit", v -> removeBackground()));
        editorSection.addView(button("بازگشت به تصویر اصلی", v -> restoreOriginalImage()));
        editorSection.addView(button("پخش پیش‌نمایش موشن", v -> editorPreview.playMotion()));

        Spinner motion = new Spinner(this);
        ArrayAdapter<String> motionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"بدون موشن", "پاپ", "فید", "اسلاید"});
        motionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        motion.setAdapter(motionAdapter);
        motion.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                editorPreview.setMotionType(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        editorSection.addView(text("نوع موشن", 15, Color.LTGRAY, false));
        editorSection.addView(motion);

        brightnessSeek = addAdjustment("روشنایی", 50, 150, 100);
        contrastSeek = addAdjustment("کنتراست", 50, 150, 100);
        saturationSeek = addAdjustment("اشباع رنگ", 0, 200, 100);
        warmthSeek = addAdjustment("گرمی رنگ", -50, 50, 0);
        editorSection.addView(button("ذخیره کاور به صورت PNG", v -> saveCover()));
        editorSection.addView(button("اشتراک‌گذاری کاور", v -> shareCover()));
        editorSection.addView(button("ساخت ویدیو موشن از کاور", v -> createMotionFromCover()));
        editorSection.addView(button("اشتراک ویدیو موشن", v -> shareMotion()));
    }

    private SeekBar addAdjustment(String label, int min, int max, int initial) {
        TextView labelView = text(label, 15, Color.LTGRAY, false);
        editorSection.addView(labelView);
        SeekBar seek = new SeekBar(this);
        seek.setMax(max - min);
        seek.setProgress(initial - min);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                labelView.setText(label + ": " + (progress + min));
                updateAdjustments();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
            }
        });
        editorSection.addView(seek, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return seek;
    }

    private void updateAdjustments() {
        if (editorPreview == null || brightnessSeek == null || contrastSeek == null
                || saturationSeek == null || warmthSeek == null) {
            return;
        }
        float brightness = (brightnessSeek.getProgress() + 50) / 100.0f;
        float contrast = (contrastSeek.getProgress() + 50) / 100.0f;
        float saturation = saturationSeek.getProgress() / 100.0f;
        float warmth = (warmthSeek.getProgress() - 50) / 100.0f;
        editorPreview.setAdjustments(brightness, contrast, saturation, warmth);
    }

    private void buildCaptionSection(LinearLayout content) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(0, dp(28), 0, dp(12));
        content.addView(section, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        section.addView(text("کپشن خودکار", 24, Color.WHITE, true));
        section.addView(text("متن را بنویس یا از میکروفون گفتار را تبدیل کن", 15, Color.LTGRAY, false));

        captionInput = editText("متن کپشن", "سلام دنیا این یک نمونه زیرنویس فارسی است");
        captionInput.setMinLines(3);
        captionInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        section.addView(captionInput);
        section.addView(text("استایل کپشن (۴۱ قالب)", 16, Color.LTGRAY, false));
        captionStyleSpinner = new Spinner(this);
        List<String> styleNames = new ArrayList<>();
        List<CaptionStyle> availableStyles = CaptionStyle.all();
        for (CaptionStyle style : availableStyles) {
            styleNames.add(style.nameFa + " · " + style.nameEn
                    + (style.pro ? " · PRO" : "") + (style.isNew ? " · NEW" : ""));
        }
        ArrayAdapter<String> styleAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, styleNames);
        styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        captionStyleSpinner.setAdapter(styleAdapter);
        captionStyleSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCaptionStyle = availableStyles.get(position).copy();
                if (captionTextColor != null && captionHighlightColor != null) {
                    captionTextColor.setText(selectedCaptionStyle.textColor);
                    captionHighlightColor.setText(selectedCaptionStyle.highlightColor);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        section.addView(captionStyleSpinner);
        captionTextColor = editText("رنگ متن به صورت RRGGBB", selectedCaptionStyle.textColor);
        captionHighlightColor = editText("رنگ هایلایت به صورت RRGGBB",
                selectedCaptionStyle.highlightColor);
        section.addView(captionTextColor);
        section.addView(captionHighlightColor);
        for (int i = 0; i < availableStyles.size(); i++) {
            if (availableStyles.get(i).key.equals(selectedCaptionStyle.key)) {
                captionStyleSpinner.setSelection(i);
                break;
            }
        }
        section.addView(button("ساخت کپشن کلمه‌به‌کلمه", v -> generateCaptions()));
        section.addView(button("ویرایش متن و تایمینگ هر کلمه", v -> openWordEditor()));
        section.addView(button("شروع گفتار و ساخت کپشن", v -> startVoice()));
        section.addView(button("رونویسی واقعی فایل با Vosk", v -> openStt()));

        captionPreview = text("پیش‌نمایش کپشن ظاهر می‌شود", 18, Color.rgb(255, 212, 0), true);
        captionPreview.setMinLines(2);
        section.addView(captionPreview);
        section.addView(text("حالت خروجی", 15, Color.LTGRAY, false));
        captionExportMode = new Spinner(this);
        ArrayAdapter<String> exportAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"کلمه‌به‌کلمه", "خط‌به‌خط"});
        exportAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        captionExportMode.setAdapter(exportAdapter);
        section.addView(captionExportMode);

        LinearLayout exports = new LinearLayout(this);
        exports.setOrientation(LinearLayout.HORIZONTAL);
        exports.addView(button("SRT", v -> exportCaptions("srt")),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        exports.addView(button("VTT", v -> exportCaptions("vtt")),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        exports.addView(button("ASS", v -> exportCaptions("ass")),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
        section.addView(exports, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        section.addView(text("متن دستی زمان‌بندی تخمینی دارد؛ برای تایمینگ واقعی از رونویسی Vosk استفاده کنید.",
                13, Color.GRAY, false));
    }

    private void generateCaptions() {
        String value = captionInput.getText().toString().trim();
        if (value.isEmpty()) {
            Toast.makeText(this, "اول متن کپشن را بنویسید", Toast.LENGTH_SHORT).show();
            return;
        }
        currentWords = CaptionEngine.estimate(value);
        StringBuilder preview = new StringBuilder();
        for (CaptionEngine.Word word : currentWords) {
            if (preview.length() > 0) {
                preview.append(' ');
            }
            preview.append(word.text);
        }
        preview.append("\n\n").append(currentWords.size()).append(" کلمه زمان‌بندی شد");
        captionPreview.setText(preview.toString());
        Toast.makeText(this, "کپشن ساخته شد", Toast.LENGTH_SHORT).show();
    }

    private void exportCaptions(String format) {
        if (currentWords.isEmpty()) {
            generateCaptions();
            if (currentWords.isEmpty()) {
                return;
            }
        }
        syncCaptionStyle();
        boolean wordLevel = captionExportMode == null
                || captionExportMode.getSelectedItemPosition() == 0;
        String content;
        String extension;
        String mime;
        if ("srt".equals(format)) {
            content = CaptionEngine.toSrt(currentWords, selectedCaptionStyle, wordLevel);
            extension = "srt";
            mime = "application/x-subrip";
        } else if ("vtt".equals(format)) {
            content = CaptionEngine.toVtt(currentWords, selectedCaptionStyle, wordLevel);
            extension = "vtt";
            mime = "text/vtt";
        } else {
            content = CaptionEngine.toAss(currentWords, selectedCaptionStyle);
            extension = "ass";
            mime = "text/x-ass";
        }
        String name = "adit_captions_" + System.currentTimeMillis() + "." + extension;
        try {
            String path = writeText(content, name, mime);
            Toast.makeText(this, "خروجی ذخیره شد: " + path, Toast.LENGTH_LONG).show();
        } catch (IOException error) {
            Toast.makeText(this, "خطا در ذخیره: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void syncCaptionStyle() {
        if (selectedCaptionStyle == null) {
            selectedCaptionStyle = CaptionStyle.defaultStyle();
        }
        if (captionTextColor != null && captionHighlightColor != null) {
            selectedCaptionStyle.textColor = validColor(captionTextColor.getText().toString(),
                    selectedCaptionStyle.textColor);
            selectedCaptionStyle.highlightColor = validColor(
                    captionHighlightColor.getText().toString(), selectedCaptionStyle.highlightColor);
        }
    }

    private static String validColor(String value, String fallback) {
        String color = value == null ? "" : value.replace("#", "").trim().toUpperCase(Locale.US);
        return color.matches("[0-9A-F]{6}") ? color : fallback;
    }

    private void openWordEditor() {
        if (currentWords.isEmpty()) {
            generateCaptions();
        }
        if (currentWords.isEmpty()) {
            return;
        }
        Intent intent = new Intent(this, WordEditorActivity.class);
        intent.putExtra("words", new ArrayList<>(currentWords));
        startActivityForResult(intent, REQUEST_WORD_EDITOR);
    }

    private void openStt() {
        startActivityForResult(new Intent(this, SttActivity.class), REQUEST_STT);
    }

    private void openVideoEditor() {
        syncCaptionStyle();
        Intent intent = new Intent(this, VideoEditorActivity.class);
        intent.putExtra("captionText", captionInput.getText().toString());
        intent.putExtra("styleKey", selectedCaptionStyle.key);
        intent.putExtra("textColor", selectedCaptionStyle.textColor);
        intent.putExtra("highlightColor", selectedCaptionStyle.highlightColor);
        intent.putExtra("words", new ArrayList<>(currentWords));
        intent.putExtra("width", selectedTemplate == null ? 1080 : selectedTemplate.outputWidth());
        intent.putExtra("height", selectedTemplate == null ? 1920 : selectedTemplate.outputHeight());
        startActivityForResult(intent, REQUEST_VIDEO_EDITOR);
    }

    private String selectedPublishPlatform() {
        if (publishPlatformSpinner == null) {
            return "instagram";
        }
        switch (publishPlatformSpinner.getSelectedItemPosition()) {
            case 1:
                return "tiktok";
            case 2:
                return "telegram";
            case 3:
                return "youtube";
            default:
                return "instagram";
        }
    }

    private void openTimeline() {
        startActivity(new Intent(this, TimelineActivity.class));
    }

    private void openAiStudio() {
        Intent intent = new Intent(this, AiStudioActivity.class);
        intent.putExtra("captionText", captionInput.getText().toString());
        startActivity(intent);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "انتخاب تصویر"), REQUEST_IMAGE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) {
            return;
        }
        if (requestCode == REQUEST_WORD_EDITOR || requestCode == REQUEST_STT) {
            Object extra = data.getSerializableExtra("words");
            if (extra instanceof ArrayList) {
                @SuppressWarnings("unchecked")
                ArrayList<CaptionEngine.Word> words = (ArrayList<CaptionEngine.Word>) extra;
                currentWords = words;
                StringBuilder value = new StringBuilder();
                for (CaptionEngine.Word word : words) {
                    if (value.length() > 0) {
                        value.append(' ');
                    }
                    value.append(word.text);
                }
                captionInput.setText(value.toString());
                captionPreview.setText(value + "\n\n" + words.size()
                        + " کلمه با تایمینگ قابل ویرایش");
            }
            return;
        }
        if (requestCode != REQUEST_IMAGE || data.getData() == null) {
            return;
        }
        try {
            selectedImage = decodeBitmap(data.getData());
            originalSelectedImage = selectedImage;
            editorPreview.setImage(selectedImage);
            Toast.makeText(this, "تصویر اضافه شد", Toast.LENGTH_SHORT).show();
        } catch (IOException error) {
            Toast.makeText(this, "تصویر قابل خواندن نیست", Toast.LENGTH_LONG).show();
        }
    }

    private void removeBackground() {
        if (selectedImage == null) {
            Toast.makeText(this, "اول یک تصویر انتخاب کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        if (originalSelectedImage == null) {
            originalSelectedImage = selectedImage;
        }
        Toast.makeText(this, "در حال جداسازی سوژه روی دستگاه…", Toast.LENGTH_SHORT).show();
        BackgroundRemover.removeBackground(selectedImage, new BackgroundRemover.Callback() {
            @Override
            public void onSuccess(Bitmap foreground) {
                runOnUiThread(() -> {
                    selectedImage = foreground;
                    editorPreview.setImage(foreground);
                    Toast.makeText(MainActivity.this, "پس‌زمینه حذف شد؛ نتیجه را بازبینی کن",
                            Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "حذف پس‌زمینه ممکن نشد: " + message, Toast.LENGTH_LONG).show());
            }
        });
    }

    private void restoreOriginalImage() {
        if (originalSelectedImage == null) {
            Toast.makeText(this, "تصویر اصلی در دسترس نیست", Toast.LENGTH_SHORT).show();
            return;
        }
        selectedImage = originalSelectedImage;
        editorPreview.setImage(selectedImage);
    }

    private Bitmap decodeBitmap(Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        InputStream input = getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IOException("Unable to open image");
        }
        try {
            BitmapFactory.decodeStream(input, null, bounds);
        } finally {
            input.close();
        }
        int sample = 1;
        while (bounds.outWidth / (sample * 2) >= 1080
                && bounds.outHeight / (sample * 2) >= 1080) {
            sample *= 2;
        }
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = sample;
        input = getContentResolver().openInputStream(uri);
        if (input == null) {
            throw new IOException("Unable to open image");
        }
        try {
            Bitmap bitmap = BitmapFactory.decodeStream(input, null, options);
            if (bitmap == null) {
                throw new IOException("Unable to decode image");
            }
            return bitmap;
        } finally {
            input.close();
        }
    }

    private void saveCover() {
        int width = selectedTemplate == null ? 1080 : selectedTemplate.outputWidth();
        int height = selectedTemplate == null ? 1920 : selectedTemplate.outputHeight();
        Bitmap bitmap = editorPreview.exportBitmap(width, height);
        String name = "adit_cover_" + System.currentTimeMillis() + ".png";
        try {
            File directory = new File(getCacheDir(), "covers");
            if (!directory.exists() && !directory.mkdirs()) {
                throw new IOException("Could not create cover directory");
            }
            lastCoverFile = new File(directory, name);
            try (FileOutputStream output = new FileOutputStream(lastCoverFile)) {
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw new IOException("Could not write cover");
                }
            }
            String path = writeBitmap(bitmap, name);
            Toast.makeText(this, "کاور ذخیره شد: " + path, Toast.LENGTH_LONG).show();
        } catch (IOException error) {
            Toast.makeText(this, "خطا در ذخیره کاور: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void shareCover() {
        if (lastCoverFile == null) {
            Toast.makeText(this, "اول کاور را ذخیره کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        String caption = selectedTemplate == null ? "Adit cover"
                : selectedTemplate.title + "\n" + selectedTemplate.subtitle;
        SocialShare.shareTextAndMedia(this, caption, lastCoverFile, "image/png",
                selectedPublishPlatform());
    }

    private void createMotionFromCover() {
        if (lastCoverFile == null) {
            Toast.makeText(this, "اول کاور را ذخیره کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        int width = selectedTemplate == null ? 1080 : selectedTemplate.outputWidth();
        int height = selectedTemplate == null ? 1920 : selectedTemplate.outputHeight();
        File directory = getExternalFilesDir(Environment.DIRECTORY_MOVIES);
        if (directory == null) {
            directory = getCacheDir();
        }
        directory = new File(directory, "Adit");
        if (!directory.exists() && !directory.mkdirs()) {
            Toast.makeText(this, "فضای خروجی در دسترس نیست", Toast.LENGTH_SHORT).show();
            return;
        }
        File output = new File(directory, "adit_motion_" + System.currentTimeMillis() + ".mp4");
        Toast.makeText(this, "در حال ساخت ویدیو موشن…", Toast.LENGTH_SHORT).show();
        FFmpegEngine.createMotionVideo(lastCoverFile.getAbsolutePath(), output.getAbsolutePath(),
                width, height, editorPreview.getMotionType(), new FFmpegEngine.Callback() {
                    @Override
                    public void onSuccess(File file) {
                        runOnUiThread(() -> {
                            lastMotionFile = file;
                            try {
                                String path = AppFiles.saveToMediaStore(MainActivity.this, file,
                                        "video/mp4");
                                Toast.makeText(MainActivity.this, "موشن ذخیره شد: " + path,
                                        Toast.LENGTH_LONG).show();
                            } catch (IOException error) {
                                Toast.makeText(MainActivity.this, "موشن ساخته شد اما ذخیره نشد",
                                        Toast.LENGTH_LONG).show();
                            }
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> Toast.makeText(MainActivity.this,
                                "خطای موشن: " + message, Toast.LENGTH_LONG).show());
                    }
                });
    }

    private void shareMotion() {
        if (lastMotionFile == null) {
            Toast.makeText(this, "اول ویدیو موشن را بسازید", Toast.LENGTH_SHORT).show();
            return;
        }
        String caption = selectedTemplate == null ? "Adit motion"
                : selectedTemplate.title + "\n" + selectedTemplate.subtitle;
        SocialShare.shareTextAndMedia(this, caption, lastMotionFile, "video/mp4",
                selectedPublishPlatform());
    }

    private String writeBitmap(Bitmap bitmap, String name) throws IOException {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            values.put(MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/Adit");
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Storage unavailable");
            }
            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null || !bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    throw new IOException("Could not write image");
                }
            }
            return "Pictures/Adit/" + name;
        }
        File directory = new File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "Adit");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create directory");
        }
        File file = new File(directory, name);
        try (FileOutputStream output = new FileOutputStream(file)) {
            if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                throw new IOException("Could not write image");
            }
        }
        return file.getAbsolutePath();
    }

    private String writeText(String content, String name, String mime) throws IOException {
        byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
        if (Build.VERSION.SDK_INT >= 29) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
            values.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Adit");
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                throw new IOException("Storage unavailable");
            }
            try (OutputStream output = getContentResolver().openOutputStream(uri)) {
                if (output == null) {
                    throw new IOException("Could not open output");
                }
                output.write(bytes);
            }
            return "Downloads/Adit/" + name;
        }
        File directory = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Adit");
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Could not create directory");
        }
        File file = new File(directory, name);
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(bytes);
        }
        return file.getAbsolutePath();
    }

    private void startVoice() {
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQUEST_AUDIO);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "تشخیص گفتار روی این دستگاه در دسترس نیست", Toast.LENGTH_LONG).show();
            return;
        }
        if (speechRecognizer == null) {
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
            speechRecognizer.setRecognitionListener(new RecognitionListener() {
                @Override
                public void onReadyForSpeech(Bundle params) {
                }

                @Override
                public void onBeginningOfSpeech() {
                }

                @Override
                public void onRmsChanged(float rmsdB) {
                }

                @Override
                public void onBufferReceived(byte[] buffer) {
                }

                @Override
                public void onEndOfSpeech() {
                }

                @Override
                public void onError(int error) {
                    Toast.makeText(MainActivity.this, "گفتار خوانده نشد؛ دوباره تلاش کنید",
                            Toast.LENGTH_LONG).show();
                }

                @Override
                public void onResults(Bundle results) {
                    ArrayList<String> matches = results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION);
                    if (matches != null && !matches.isEmpty()) {
                        captionInput.setText(matches.get(0));
                        generateCaptions();
                    }
                }

                @Override
                public void onPartialResults(Bundle partialResults) {
                }

                @Override
                public void onEvent(int eventType, Bundle params) {
                }
            });
        }
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR");
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechRecognizer.startListening(intent);
        Toast.makeText(this, "در حال گوش دادن…", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_AUDIO && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startVoice();
        }
    }

    @Override
    protected void onDestroy() {
        if (speechRecognizer != null) {
            speechRecognizer.destroy();
            speechRecognizer = null;
        }
        super.onDestroy();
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

    private EditText editText(String hint, String value) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setHintTextColor(Color.GRAY);
        view.setTextSize(16);
        view.setPadding(dp(14), dp(12), dp(14), dp(12));
        view.setBackgroundColor(Color.rgb(35, 35, 42));
        view.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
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

    /** Avoids repeating empty TextWatcher methods in the two text fields. */
    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override
        public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(CharSequence text, int start, int before, int count) {
        }
    }
}
