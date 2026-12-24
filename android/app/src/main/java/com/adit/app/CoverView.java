package com.adit.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/** Draws an editable cover and its small motion preview without external libraries. */
public class CoverView extends View {
    private CoverTemplate template;
    private Bitmap image;
    private String title = "";
    private String subtitle = "";

    private float brightness = 1.0f;
    private float contrast = 1.0f;
    private float saturation = 1.0f;
    private float warmth = 0.0f;
    private int motionType = 0;
    private float motionProgress = 1.0f;
    private ValueAnimator animator;

    private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint imagePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint titlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint subtitlePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
    private final TextPaint smallPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);

    public CoverView(Context context) {
        super(context);
        init();
    }

    public CoverView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        subtitlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        smallPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        titlePaint.setTextAlign(Paint.Align.CENTER);
        subtitlePaint.setTextAlign(Paint.Align.CENTER);
        smallPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setTemplate(CoverTemplate template) {
        this.template = template;
        if (template != null) {
            this.title = template.title;
            this.subtitle = template.subtitle;
        }
        invalidate();
    }

    public CoverTemplate getTemplate() {
        return template;
    }

    public void setTitle(String title) {
        this.title = title == null ? "" : title;
        invalidate();
    }

    public void setSubtitle(String subtitle) {
        this.subtitle = subtitle == null ? "" : subtitle;
        invalidate();
    }

    public void setImage(Bitmap image) {
        this.image = image;
        invalidate();
    }

    public void setAdjustments(float brightness, float contrast, float saturation, float warmth) {
        this.brightness = brightness;
        this.contrast = contrast;
        this.saturation = saturation;
        this.warmth = warmth;
        invalidate();
    }

    public void setMotionType(int motionType) {
        cancelAnimation();
        this.motionType = motionType;
        this.motionProgress = 1.0f;
        invalidate();
    }

    public int getMotionType() {
        return motionType;
    }

    public void playMotion() {
        cancelAnimation();
        if (motionType == 0) {
            motionType = 1;
        }
        motionProgress = 0.0f;
        animator = ValueAnimator.ofFloat(0.0f, 1.0f);
        animator.setDuration(900);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                motionProgress = (Float) animation.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    private void cancelAnimation() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        render(canvas, getWidth(), getHeight());
    }

    /** Render at an arbitrary output size, used for the final PNG export. */
    public Bitmap exportBitmap(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(Math.max(1, width), Math.max(1, height),
                Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        render(canvas, width, height);
        return bitmap;
    }

    private void render(Canvas canvas, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        if (template == null) {
            template = CoverTemplate.all().get(0);
        }

        drawBackground(canvas, width, height);
        if (image != null) {
            drawImage(canvas, width, height);
        }
        drawDecorations(canvas, width, height);
        drawText(canvas, width, height);
    }

    private void drawBackground(Canvas canvas, int width, int height) {
        int start = template.background;
        int end = blend(start, Color.BLACK, 0.42f);
        backgroundPaint.setShader(new LinearGradient(0, 0, width, height,
                start, end, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, width, height, backgroundPaint);
        backgroundPaint.setShader(null);
    }

    private void drawImage(Canvas canvas, int width, int height) {
        float scale = Math.max((float) width / image.getWidth(),
                (float) height / image.getHeight());
        int sourceWidth = Math.max(1, (int) (width / scale));
        int sourceHeight = Math.max(1, (int) (height / scale));
        int left = Math.max(0, (image.getWidth() - sourceWidth) / 2);
        int top = Math.max(0, (image.getHeight() - sourceHeight) / 2);
        Rect source = new Rect(left, top,
                Math.min(image.getWidth(), left + sourceWidth),
                Math.min(image.getHeight(), top + sourceHeight));
        imagePaint.setColorFilter(makeColorFilter());
        canvas.drawBitmap(image, source, new RectF(0, 0, width, height), imagePaint);
        imagePaint.setColorFilter(null);

        shapePaint.setStyle(Paint.Style.FILL);
        shapePaint.setColor(Color.argb(85, 0, 0, 0));
        canvas.drawRect(0, height * 0.52f, width, height, shapePaint);
    }

    private ColorMatrixColorFilter makeColorFilter() {
        ColorMatrix saturationMatrix = new ColorMatrix();
        saturationMatrix.setSaturation(saturation);
        float lift = (brightness - 1.0f) * 255.0f;
        float warm = warmth * 45.0f;
        ColorMatrix correction = new ColorMatrix(new float[]{
                contrast, 0, 0, 0, lift + warm,
                0, contrast, 0, 0, lift,
                0, 0, contrast, 0, lift - warm,
                0, 0, 0, 1, 0
        });
        saturationMatrix.postConcat(correction);
        return new ColorMatrixColorFilter(saturationMatrix);
    }

    private void drawDecorations(Canvas canvas, int width, int height) {
        int accent = withAlpha(template.accent, 150);
        shapePaint.setStyle(Paint.Style.STROKE);
        shapePaint.setStrokeWidth(Math.max(2, width * 0.006f));
        shapePaint.setColor(accent);
        shapePaint.setAntiAlias(true);

        if (template.layout == 1 || template.layout == 4 || template.layout == 10) {
            canvas.drawCircle(width * 0.84f, height * 0.20f, width * 0.16f, shapePaint);
            canvas.drawCircle(width * 0.84f, height * 0.20f, width * 0.10f, shapePaint);
        } else if (template.layout == 2 || template.layout == 6) {
            for (int i = 0; i < 3; i++) {
                float y = height * (0.18f + i * 0.055f);
                canvas.drawLine(width * 0.78f, y, width * 0.90f, y - height * 0.035f, shapePaint);
                canvas.drawLine(width * 0.90f, y - height * 0.035f,
                        width * 0.78f, y - height * 0.07f, shapePaint);
            }
        } else if (template.layout == 5) {
            canvas.drawCircle(width * 0.50f, height * 0.34f, width * 0.29f, shapePaint);
            canvas.drawLine(width * 0.10f, height * 0.18f, width * 0.18f, height * 0.18f, shapePaint);
            canvas.drawLine(width * 0.14f, height * 0.14f, width * 0.14f, height * 0.22f, shapePaint);
        } else if (template.layout == 8 || template.layout == 12 || template.layout == 13) {
            shapePaint.setStyle(Paint.Style.FILL);
            shapePaint.setColor(Color.argb(185, 255, 255, 255));
            RectF card = new RectF(width * 0.07f, height * 0.48f,
                    width * 0.93f, height * 0.82f);
            canvas.drawRoundRect(card, width * 0.05f, width * 0.05f, shapePaint);
            shapePaint.setStyle(Paint.Style.STROKE);
            shapePaint.setColor(withAlpha(template.accent, 180));
            canvas.drawRoundRect(card, width * 0.05f, width * 0.05f, shapePaint);
        } else if (template.layout == 15 || template.layout == 16 || template.layout == 17) {
            shapePaint.setStyle(Paint.Style.FILL);
            shapePaint.setColor(withAlpha(template.accent, 210));
            canvas.drawRect(0, 0, width * 0.035f, height, shapePaint);
            canvas.drawRect(width * 0.965f, 0, width, height, shapePaint);
        }
        shapePaint.setStyle(Paint.Style.FILL);
    }

    private void drawText(Canvas canvas, int width, int height) {
        boolean lightCard = template.layout == 12 || template.layout == 13;
        int textColor = lightCard ? Color.rgb(30, 30, 30) : template.secondary;
        float margin = width * 0.07f;
        int textWidth = Math.max(1, (int) (width - 2 * margin));

        titlePaint.setColor(textColor);
        titlePaint.setTextSize(Math.max(18, width * (isYoutube() ? 0.105f : 0.085f)));
        StaticLayout titleLayout = new StaticLayout(title, titlePaint, textWidth,
                Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);

        float titleY = height * 0.12f;
        if (template.layout == 5 || template.layout == 6) {
            titleY = height * 0.29f;
        } else if (template.layout == 8 || template.layout == 10) {
            titleY = height * 0.53f;
        } else if (template.layout == 12 || template.layout == 13) {
            titleY = height * 0.54f;
        }

        float scale = 1.0f;
        float offset = 0.0f;
        int alpha = 255;
        if (motionType == 1) {
            scale = 0.65f + 0.35f * motionProgress
                    + 0.12f * (float) Math.sin(motionProgress * Math.PI);
        } else if (motionType == 2) {
            alpha = Math.max(0, Math.min(255, (int) (255 * motionProgress)));
        } else if (motionType == 3) {
            offset = (1.0f - motionProgress) * height * 0.16f;
            alpha = Math.max(0, Math.min(255, (int) (255 * motionProgress)));
        }

        canvas.save();
        canvas.translate(0, offset);
        canvas.scale(scale, scale, width / 2.0f, height / 2.0f);
        titlePaint.setAlpha(alpha);
        canvas.translate(margin, titleY);
        titleLayout.draw(canvas);
        canvas.restore();

        if (subtitle != null && !subtitle.isEmpty()) {
            subtitlePaint.setColor(template.accent);
            subtitlePaint.setTextSize(Math.max(14, width * 0.042f));
            int subtitleWidth = Math.max(1, (int) (width * 0.82f));
            StaticLayout subtitleLayout = new StaticLayout(subtitle, subtitlePaint, subtitleWidth,
                    Layout.Alignment.ALIGN_CENTER, 1.0f, 0.0f, false);
            float subtitleY = titleY + titleLayout.getHeight() + height * 0.035f;
            float boxHeight = subtitleLayout.getHeight() + height * 0.025f;

            if (template.layout == 2 || template.layout == 7 || template.layout == 15
                    || template.layout == 16 || template.layout == 17) {
                shapePaint.setStyle(Paint.Style.FILL);
                shapePaint.setColor(withAlpha(template.accent, 235));
                RectF box = new RectF((width - subtitleWidth) / 2.0f - width * 0.02f,
                        subtitleY - height * 0.012f,
                        (width + subtitleWidth) / 2.0f + width * 0.02f,
                        subtitleY + boxHeight);
                canvas.drawRoundRect(box, width * 0.015f, width * 0.015f, shapePaint);
                subtitlePaint.setColor(textColor);
            } else if (template.layout == 8 || template.layout == 12 || template.layout == 13) {
                subtitlePaint.setColor(lightCard ? Color.rgb(50, 50, 50) : template.accent);
            }

            subtitlePaint.setAlpha(alpha);
            canvas.save();
            canvas.translate(0, offset);
            canvas.scale(scale, scale, width / 2.0f, height / 2.0f);
            canvas.translate((width - subtitleWidth) / 2.0f, subtitleY);
            subtitleLayout.draw(canvas);
            canvas.restore();
        }

        titlePaint.setAlpha(255);
        subtitlePaint.setAlpha(255);
        smallPaint.setColor(withAlpha(textColor, 170));
        smallPaint.setTextSize(Math.max(11, width * 0.025f));
        canvas.drawText("ADIT  •  " + template.name, width / 2.0f,
                height - Math.max(12, height * 0.025f), smallPaint);
    }

    private boolean isYoutube() {
        return CoverTemplate.YOUTUBE.equals(template.category);
    }

    private static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }

    private static int blend(int first, int second, float amount) {
        float remaining = 1.0f - amount;
        return Color.rgb(
                Math.round(Color.red(first) * remaining + Color.red(second) * amount),
                Math.round(Color.green(first) * remaining + Color.green(second) * amount),
                Math.round(Color.blue(first) * remaining + Color.blue(second) * amount));
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimation();
        super.onDetachedFromWindow();
    }
}
