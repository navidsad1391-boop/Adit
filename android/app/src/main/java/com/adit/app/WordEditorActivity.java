package com.adit.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Edit each recognized word and its exact start/end timestamps. */
public class WordEditorActivity extends Activity {
    private final List<Row> rows = new ArrayList<>();

    private static final class Row {
        EditText text;
        EditText start;
        EditText end;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(Color.rgb(16, 16, 20));
        Object extra = getIntent().getSerializableExtra("words");
        if (!(extra instanceof ArrayList)) {
            finish();
            return;
        }
        @SuppressWarnings("unchecked")
        ArrayList<CaptionEngine.Word> words = (ArrayList<CaptionEngine.Word>) extra;
        buildUi(words);
    }

    private void buildUi(List<CaptionEngine.Word> words) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(13, 13, 16));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(24), dp(20), dp(40));
        scroll.addView(content, new ScrollView.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);
        content.addView(text("ویرایش کلمه‌ها و تایمینگ", 26, Color.WHITE, true));
        content.addView(text("متن هر کلمه و شروع/پایان به ثانیه را اصلاح کنید.",
                15, Color.LTGRAY, false));
        for (int i = 0; i < words.size(); i++) {
            CaptionEngine.Word word = words.get(i);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(10), dp(8), dp(10), dp(12));
            card.setBackgroundColor(Color.rgb(30, 35, 42));
            card.addView(text((i + 1) + ". کلمه", 14, Color.rgb(127, 231, 255), true));
            Row row = new Row();
            row.text = editText(word.text, InputType.TYPE_CLASS_TEXT);
            card.addView(row.text);
            LinearLayout times = new LinearLayout(this);
            times.setOrientation(LinearLayout.HORIZONTAL);
            row.start = editText(String.format(Locale.US, "%.3f", word.start),
                    InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            row.start.setHint("شروع (ثانیه)");
            row.end = editText(String.format(Locale.US, "%.3f", word.end),
                    InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            row.end.setHint("پایان (ثانیه)");
            times.addView(row.start, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            times.addView(row.end, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f));
            card.addView(times);
            content.addView(card, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
            rows.add(row);
        }
        content.addView(button("اعمال تغییرات", v -> save()));
    }

    private void save() {
        List<CaptionEngine.Word> result = new ArrayList<>();
        for (Row row : rows) {
            try {
                double start = Double.parseDouble(row.start.getText().toString().trim());
                double end = Double.parseDouble(row.end.getText().toString().trim());
                if (start < 0 || end <= start) {
                    throw new NumberFormatException();
                }
                String value = row.text.getText().toString().trim();
                if (!value.isEmpty()) {
                    result.add(new CaptionEngine.Word(value, start, end));
                }
            } catch (NumberFormatException error) {
                Toast.makeText(this, "تایمینگ هر کلمه باید عدد معتبر و پایان بزرگ‌تر از شروع باشد",
                        Toast.LENGTH_LONG).show();
                return;
            }
        }
        if (result.isEmpty()) {
            Toast.makeText(this, "حداقل یک کلمه لازم است", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent();
        intent.putExtra("words", new ArrayList<>(result));
        setResult(RESULT_OK, intent);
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

    private EditText editText(String value, int inputType) {
        EditText view = new EditText(this);
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setHintTextColor(Color.GRAY);
        view.setTextSize(15);
        view.setInputType(inputType);
        view.setPadding(dp(10), dp(8), dp(10), dp(8));
        view.setBackgroundColor(Color.rgb(45, 45, 52));
        return view;
    }

    private Button button(String label, View.OnClickListener listener) {
        Button view = new Button(this);
        view.setText(label);
        view.setTextColor(Color.WHITE);
        view.setAllCaps(false);
        view.setBackgroundColor(Color.rgb(91, 65, 145));
        view.setOnClickListener(listener);
        return view;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
