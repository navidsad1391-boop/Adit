package com.adit.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.IOException;

/** AI text/image studio plus an editable multi-platform publish kit. */
public class AiStudioActivity extends Activity {
    private static final String[] PLATFORMS = {"instagram", "tiktok", "linkedin", "x", "telegram"};

    private EditText sourceInput;
    private EditText imagePromptInput;
    private EditText resultInput;
    private EditText publishInput;
    private Spinner platformSpinner;
    private Spinner imageFormatSpinner;
    private ImageView imagePreview;
    private TextView statusView;
    private File generatedImage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        buildUi();
        String initial = getIntent().getStringExtra("captionText");
        if (initial != null && !initial.trim().isEmpty()) {
            sourceInput.setText(initial);
            imagePromptInput.setText(initial);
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
        content.addView(text("AI Studio و Publish Kit", 28, Color.WHITE, true));
        content.addView(text("برای تولید AI، متن یا تصویر شما به سرویس Pollinations ارسال می‌شود. "
                + "اطلاعات حساس وارد نکنید و قبل از انتشار نتیجه را بازبینی کنید.",
                14, Color.rgb(255, 193, 7), false));
        sourceInput = edit("متن ویدیو، ترنسکریپت یا ایده", true);
        content.addView(sourceInput);
        content.addView(text("پلتفرم", 16, Color.LTGRAY, false));
        platformSpinner = spinner(new String[]{"Instagram", "TikTok", "LinkedIn", "X", "Telegram"});
        content.addView(platformSpinner);
        content.addView(button("ساخت کپشن و هشتگ با AI", v -> generateText(false)));
        content.addView(button("پیشنهاد Auto Edit و ویجت با AI", v -> generateText(true)));
        resultInput = edit("نتیجه AI — قابل ویرایش", true);
        resultInput.setMinLines(4);
        content.addView(resultInput);

        content.addView(text("Publish Kit چندپلتفرمی", 22, Color.WHITE, true));
        publishInput = edit("کپشن نهایی و هشتگ‌ها", true);
        publishInput.setMinLines(5);
        content.addView(publishInput);
        content.addView(button("به‌روزرسانی Publish Kit از نتیجه AI", v -> updatePublishKit()));
        content.addView(button("کپی Caption و هشتگ", v -> copyPublishKit()));
        content.addView(button("اشتراک Publish Kit", v -> sharePublishKit()));
        content.addView(button("انتشار در اپ انتخابی", v -> shareToSelectedApp()));
        content.addView(button("ذخیره Publish Kit", v -> savePublishKit()));

        content.addView(text("تولید تصویر با AI", 22, Color.WHITE, true));
        imagePromptInput = edit("شرح تصویر کاور", true);
        content.addView(imagePromptInput);
        imageFormatSpinner = spinner(new String[]{"ریلز ۹:۱۶", "یوتیوب ۱۶:۹", "مربع"});
        content.addView(imageFormatSpinner);
        content.addView(button("تولید و دانلود تصویر", v -> generateImage()));
        imagePreview = new ImageView(this);
        imagePreview.setAdjustViewBounds(true);
        imagePreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        imagePreview.setBackgroundColor(Color.rgb(30, 30, 36));
        content.addView(imagePreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(360)));
        content.addView(button("ذخیره تصویر AI", v -> saveImage()));
        content.addView(button("اشتراک تصویر AI", v -> shareImage()));
        statusView = text("آماده", 15, Color.rgb(127, 231, 255), false);
        content.addView(statusView);
    }

    private void generateText(boolean autoEdit) {
        String source = sourceInput.getText().toString().trim();
        if (source.isEmpty()) {
            Toast.makeText(this, "اول متن یا ایده را وارد کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        String prompt = autoEdit
                ? "Edit this transcript for a short social video. Remove filler words, preserve meaning, "
                + "then suggest a Natural/Enhanced/Creative color look and one ranking or checklist widget. "
                + "Return editable Persian text with short labeled sections:\n\n" + source
                : "Write three distinct social post caption options and relevant hashtags from this transcript. "
                + "Use the selected platform tone, keep it ready to publish, and return only the captions and tags:\n\n"
                + source + "\nPlatform: " + platformLabel();
        statusView.setText("در حال درخواست AI…");
        AiService.generateText(prompt, new AiService.TextCallback() {
            @Override
            public void onSuccess(String text) {
                runOnUiThread(() -> {
                    resultInput.setText(text);
                    statusView.setText("نتیجه AI دریافت شد؛ آن را بازبینی و ویرایش کنید");
                    updatePublishKit();
                });
            }

            @Override
            public void onError(String message) {
                runOnUiThread(() -> statusView.setText("خطای AI: " + message));
            }
        });
    }

    private void generateImage() {
        String prompt = imagePromptInput.getText().toString().trim();
        if (prompt.isEmpty()) {
            Toast.makeText(this, "شرح تصویر را وارد کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        int format = imageFormatSpinner.getSelectedItemPosition();
        int width = format == 1 ? 1024 : format == 2 ? 768 : 576;
        int height = format == 1 ? 576 : format == 2 ? 768 : 1024;
        statusView.setText("در حال تولید تصویر AI؛ ممکن است چند ثانیه طول بکشد…");
        AiService.generateImage(getApplicationContext(), prompt, width, height,
                new AiService.ImageCallback() {
                    @Override
                    public void onSuccess(File image) {
                        runOnUiThread(() -> {
                            generatedImage = image;
                            imagePreview.setImageURI(Uri.fromFile(image));
                            statusView.setText("تصویر آماده است: " + image.getName());
                        });
                    }

                    @Override
                    public void onError(String message) {
                        runOnUiThread(() -> statusView.setText("خطای تولید تصویر: " + message));
                    }
                });
    }

    private void updatePublishKit() {
        publishInput.setText(PublishKit.create(resultInput.getText().toString(), platform()));
    }

    private void copyPublishKit() {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Adit publish kit",
                    publishInput.getText().toString()));
            Toast.makeText(this, "کپی شد", Toast.LENGTH_SHORT).show();
        }
    }

    private void sharePublishKit() {
        try {
            File file = AppFiles.writeTextCache(getApplicationContext(), "publish",
                    "adit_publish_" + System.currentTimeMillis() + ".txt",
                    publishInput.getText().toString());
            AppFiles.share(this, file, "text/plain");
        } catch (IOException error) {
            Toast.makeText(this, "خطا در آماده‌سازی اشتراک", Toast.LENGTH_LONG).show();
        }
    }

    private void shareToSelectedApp() {
        boolean direct = SocialShare.shareTextAndMedia(this, publishInput.getText().toString(),
                generatedImage, generatedImage == null ? "text/plain" : "image/jpeg", platform());
        Toast.makeText(this, direct ? "اپ انتخابی باز شد؛ caption هم کپی شد"
                : "اپ انتخابی نصب نیست؛ از صفحه اشتراک استفاده کن", Toast.LENGTH_LONG).show();
    }

    private void savePublishKit() {
        try {
            File file = AppFiles.writeTextCache(getApplicationContext(), "publish",
                    "adit_publish_" + System.currentTimeMillis() + ".txt",
                    publishInput.getText().toString());
            String path = AppFiles.saveToMediaStore(this, file, "text/plain");
            Toast.makeText(this, "ذخیره شد: " + path, Toast.LENGTH_LONG).show();
        } catch (IOException error) {
            Toast.makeText(this, "خطا در ذخیره: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void saveImage() {
        if (generatedImage == null) {
            Toast.makeText(this, "اول تصویر تولید کنید", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            String path = AppFiles.saveToMediaStore(this, generatedImage, "image/jpeg");
            Toast.makeText(this, "تصویر ذخیره شد: " + path, Toast.LENGTH_LONG).show();
        } catch (IOException error) {
            Toast.makeText(this, "خطا در ذخیره تصویر", Toast.LENGTH_LONG).show();
        }
    }

    private void shareImage() {
        if (generatedImage != null) {
            AppFiles.share(this, generatedImage, "image/jpeg");
        }
    }

    private String platform() {
        int position = platformSpinner.getSelectedItemPosition();
        return position >= 0 && position < PLATFORMS.length ? PLATFORMS[position] : "instagram";
    }

    private String platformLabel() {
        return platformSpinner.getSelectedItem() == null ? "Instagram"
                : platformSpinner.getSelectedItem().toString();
    }

    private Spinner spinner(String[] values) {
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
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

    private EditText edit(String hint, boolean multiline) {
        EditText view = new EditText(this);
        view.setHint(hint);
        view.setTextColor(Color.WHITE);
        view.setHintTextColor(Color.GRAY);
        view.setTextSize(16);
        view.setPadding(dp(12), dp(10), dp(12), dp(10));
        view.setBackgroundColor(Color.rgb(35, 35, 42));
        if (multiline) {
            view.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            view.setMinLines(3);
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
