package bd.edu.smartstore.screens.account;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import java.util.*;

/**
 * Apple / Stripe-grade 3-Slide First-Launch Onboarding with 60fps 3D Tilted Orbital Burst Animation.
 * - Slide 1: 3D Tilted Orbital Cluster (burst + perspective depth + Z-ordering)
 * - Slide 2: Floating Gemini AI OCR List-Match Card with staggered checkmarks
 * - Slide 3: Floating Eco Wallet Card (Issued -> Returned -> Refunded OOP State Pattern)
 */
public final class OnboardingScreen {
    private static final String PREFS = "smartstore_onboarding";
    private static final String KEY_DONE = "onboarding_done_v1";

    private OnboardingScreen() {}

    public static boolean shouldShow(Context c) {
        return !c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false);
    }

    public static void markDone(Context c) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, true).apply();
    }

    public static void reset(Context c) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DONE, false).apply();
    }

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    public static View build(Context c, Runnable onComplete, Runnable onPreview) {
        final int[] page = {0};

        FrameLayout root = new FrameLayout(c);
        GradientDrawable bg =
                new GradientDrawable(
                        GradientDrawable.Orientation.TOP_BOTTOM,
                        isDark()
                                ? new int[] {0xFF0E2119, 0xFF0B1612, 0xFF0A120F}
                                : new int[] {0xFFE7FAF2, 0xFFF9FBFA, 0xFFFFFFFF});
        root.setBackground(bg);

        LinearLayout layout = column(c);
        layout.setPadding(dp(c, 22), dp(c, 42), dp(c, 22), dp(c, 26));
        layout.setGravity(Gravity.CENTER_HORIZONTAL);

        // Top Bar with subtle Skip button
        LinearLayout topBar = row(c);
        topBar.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        TextView skipBtn = text(c, "Skip", 14, true, isDark() ? 0xFFA5C4B6 : 0xFF6B7B74);
        skipBtn.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        attachPressScale(skipBtn);
        skipBtn.setOnClickListener(
                v -> {
                    markDone(c);
                    onComplete.run();
                });
        topBar.addView(skipBtn);
        layout.addView(topBar, new LinearLayout.LayoutParams(-1, dp(c, 36)));

        // Upper Animated Visual Stage
        FrameLayout stage = new FrameLayout(c);
        stage.setClipChildren(false);
        stage.setClipToPadding(false);
        layout.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Editorial Typography
        TextView headline = text(c, "", 28, true, isDark() ? WHITE : 0xFF111815);
        headline.setGravity(Gravity.CENTER);
        headline.setLineSpacing(dp(c, 3), 1f);
        layout.addView(headline, new LinearLayout.LayoutParams(-1, -2));

        gap(layout, 10);

        TextView subtitle = text(c, "", 14, false, isDark() ? 0xFFA5BDB2 : 0xFF5D6B65);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setLineSpacing(dp(c, 3), 1f);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(-1, -2);
        subLp.leftMargin = dp(c, 10);
        subLp.rightMargin = dp(c, 10);
        layout.addView(subtitle, subLp);

        gap(layout, 22);

        // Animated Pill Progress Indicator
        LinearLayout dotsRow = row(c);
        dotsRow.setGravity(Gravity.CENTER);
        View[] dots = new View[3];
        for (int i = 0; i < 3; i++) {
            View d = new View(c);
            dots[i] = d;
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(c, 8), dp(c, 7));
            dlp.leftMargin = dp(c, 4);
            dlp.rightMargin = dp(c, 4);
            dotsRow.addView(d, dlp);
        }
        layout.addView(dotsRow, new LinearLayout.LayoutParams(-1, dp(c, 14)));

        gap(layout, 22);

        // Primary Dark Charcoal-Emerald Pill CTA
        Button cta = new Button(c);
        cta.setAllCaps(false);
        cta.setTextSize(15.5f);
        cta.setTextColor(isDark() ? 0xFF0A1913 : WHITE);
        cta.setTypeface(Typeface.DEFAULT_BOLD);
        cta.setBackground(round(c, isDark() ? 0xFF6EE7B7 : 0xFF111815, 28));
        cta.setElevation(dp(c, 6));
        attachPressScale(cta);
        layout.addView(cta, new LinearLayout.LayoutParams(-1, dp(c, 54)));

        // Subtle Preview Store link (Slide 3)
        TextView previewLink =
                text(c, "Preview Store  →", 13.5f, true, isDark() ? 0xFF8CCFB2 : 0xFF3A4D45);
        previewLink.setGravity(Gravity.CENTER);
        previewLink.setPadding(dp(c, 12), dp(c, 14), dp(c, 12), dp(c, 4));
        attachPressScale(previewLink);
        previewLink.setOnClickListener(
                v -> {
                    markDone(c);
                    if (onPreview != null) onPreview.run();
                    else onComplete.run();
                });
        layout.addView(previewLink, new LinearLayout.LayoutParams(-1, dp(c, 42)));

        root.addView(layout, new FrameLayout.LayoutParams(-1, -1));

        final Runnable[] renderRef = new Runnable[1];
        renderRef[0] =
                () -> {
                    int idx = page[0];
                    for (int i = 0; i < 3; i++) {
                        boolean active = (i == idx);
                        ViewGroup.LayoutParams lp = dots[i].getLayoutParams();
                        lp.width = dp(c, active ? 26 : 7);
                        lp.height = dp(c, 7);
                        dots[i].setLayoutParams(lp);
                        dots[i].setBackground(
                                round(
                                        c,
                                        active
                                                ? (isDark() ? 0xFF6EE7B7 : 0xFF0F3D2E)
                                                : (isDark() ? 0xFF284237 : 0xFFD0D8D4),
                                        6));
                    }

                    skipBtn.setVisibility(idx < 2 ? View.VISIBLE : View.INVISIBLE);
                    previewLink.setVisibility(idx == 2 ? View.VISIBLE : View.INVISIBLE);
                    cta.setText(idx < 2 ? "Continue" : "Get Started");

                    String[] titles = {
                            "Smarter Groceries,\nEffortless Living.",
                            "Scan a List.\nBuild Your Basket.",
                            "Return Packaging.\nEarn Real Cashback."
                    };
                    String[] subs = {
                            "Fresh aisles, AI meal planning, and eco rewards unified in one intelligent store.",
                            "Snap handwritten Bangla or English bazar lists, or let Gemini AI plan meals to your budget.",
                            "Every returned eco-bag and container credits your wallet automatically on your next order."
                    };

                    headline.setAlpha(0f);
                    headline.setTranslationY(dp(c, 12));
                    headline.setText(titles[idx]);
                    headline.animate().alpha(1f).translationY(0f).setDuration(260).start();

                    subtitle.setAlpha(0f);
                    subtitle.setTranslationY(dp(c, 14));
                    subtitle.setText(subs[idx]);
                    subtitle.animate().alpha(1f).translationY(0f).setStartDelay(60).setDuration(260).start();

                    stage.removeAllViews();
                    View visual =
                            idx == 0
                                    ? new OrbitalClusterView(c)
                                    : idx == 1 ? buildAiScanStage(c) : buildEcoWalletStage(c);
                    visual.setAlpha(0f);
                    visual.setScaleX(0.92f);
                    visual.setScaleY(0.92f);
                    stage.addView(visual, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
                    visual
                            .animate()
                            .alpha(1f)
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(320)
                            .setInterpolator(new DecelerateInterpolator(1.6f))
                            .start();
                };

        cta.setOnClickListener(
                v -> {
                    if (page[0] < 2) {
                        page[0]++;
                        renderRef[0].run();
                    } else {
                        markDone(c);
                        onComplete.run();
                    }
                });

        GestureDetector swipe =
                new GestureDetector(
                        c,
                        new GestureDetector.SimpleOnGestureListener() {
                            @Override
                            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                                if (e1 == null || e2 == null) return false;
                                float dx = e2.getX() - e1.getX();
                                if (Math.abs(dx) > dp(c, 48) && Math.abs(vx) > 200) {
                                    if (dx < 0 && page[0] < 2) {
                                        page[0]++;
                                        renderRef[0].run();
                                        return true;
                                    } else if (dx > 0 && page[0] > 0) {
                                        page[0]--;
                                        renderRef[0].run();
                                        return true;
                                    }
                                }
                                return false;
                            }
                        });
        root.setOnTouchListener((v, e) -> swipe.onTouchEvent(e));

        renderRef[0].run();
        return root;
    }

    private static View buildAiScanStage(Context c) {
        FrameLayout wrap = new FrameLayout(c);
        wrap.setClipChildren(false);

        LinearLayout card = column(c);
        GradientDrawable cardBg =
                new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR, new int[] {0xFF174534, 0xFF0D281E});
        cardBg.setCornerRadius(dp(c, 22));
        cardBg.setStroke(dp(c, 1.2f), 0xFF2D6A52);
        card.setBackground(cardBg);
        card.setElevation(dp(c, 14));
        card.setPadding(dp(c, 18), dp(c, 18), dp(c, 18), dp(c, 18));

        LinearLayout header = row(c);
        header.setBackground(round(c, 0x26FFFFFF, 14));
        header.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(text(c, "✦", 16, true, 0xFF6EE7B7));
        LinearLayout hText = column(c);
        hText.setPadding(dp(c, 8), 0, 0, 0);
        add(hText, text(c, "Gemini AI", 12.5f, true, WHITE));
        add(hText, text(c, "AI Matched • ৳690", 11, false, 0xFFB8E6D3));
        header.addView(hText);
        add(card, header);

        gap(card, 14);

        LinearLayout itemsBox = column(c);
        itemsBox.setBackground(round(c, 0x1AFFFFFF, 16));
        itemsBox.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
        String[][] rows = {{"Rice", "2kg"}, {"Eggs", "12pc"}, {"Oil", "1L"}};
        for (int i = 0; i < rows.length; i++) {
            LinearLayout r = row(c);
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.addView(text(c, rows[i][0], 15, true, WHITE), new LinearLayout.LayoutParams(0, -2, 1));
            r.addView(text(c, rows[i][1] + "  ✓", 14.5f, true, 0xFF6EE7B7));
            r.setAlpha(0f);
            r.setTranslationX(-dp(c, 10));
            r.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setStartDelay(180L + i * 130L)
                    .setDuration(300)
                    .setInterpolator(new OvershootInterpolator(1.2f))
                    .start();
            add(itemsBox, r);
            if (i < rows.length - 1) gap(itemsBox, 11);
        }
        add(card, itemsBox);

        wrap.addView(card, new FrameLayout.LayoutParams(dp(c, 224), -2, Gravity.CENTER));

        ValueAnimator fl = ValueAnimator.ofFloat(-1f, 1f);
        fl.setDuration(2600);
        fl.setRepeatMode(ValueAnimator.REVERSE);
        fl.setRepeatCount(ValueAnimator.INFINITE);
        fl.setInterpolator(new AccelerateDecelerateInterpolator());
        fl.addUpdateListener(a -> card.setTranslationY((float) a.getAnimatedValue() * dp(c, 6)));
        wrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { fl.start(); }
            @Override public void onViewDetachedFromWindow(View v) { fl.cancel(); }
        });

        return wrap;
    }

    private static View buildEcoWalletStage(Context c) {
        FrameLayout wrap = new FrameLayout(c);
        wrap.setClipChildren(false);

        LinearLayout card = column(c);
        GradientDrawable cardBg =
                new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR, new int[] {0xFF28694F, 0xFF164331});
        cardBg.setCornerRadius(dp(c, 24));
        cardBg.setStroke(dp(c, 1.2f), 0xFF479A78);
        card.setBackground(cardBg);
        card.setElevation(dp(c, 16));
        card.setPadding(dp(c, 20), dp(c, 20), dp(c, 20), dp(c, 18));
        card.setRotation(-5f);

        add(card, text(c, "Smart Store", 13.5f, true, WHITE));
        add(card, text(c, "Eco Wallet", 12, false, 0xFFB8E2CF));
        gap(card, 18);
        add(card, text(c, "৳50.00", 34, true, WHITE));
        gap(card, 24);

        TextView statePill = text(c, "Issued  →  Returned  →  Refunded", 10.5f, true, 0xFFE3FFF3);
        statePill.setGravity(Gravity.CENTER);
        statePill.setPadding(dp(c, 10), dp(c, 7), dp(c, 10), dp(c, 7));
        statePill.setBackground(round(c, 0x2B000000, 14));
        add(card, statePill);

        wrap.addView(card, new FrameLayout.LayoutParams(dp(c, 232), -2, Gravity.CENTER));

        ValueAnimator fl = ValueAnimator.ofFloat(-1f, 1f);
        fl.setDuration(2800);
        fl.setRepeatMode(ValueAnimator.REVERSE);
        fl.setRepeatCount(ValueAnimator.INFINITE);
        fl.setInterpolator(new AccelerateDecelerateInterpolator());
        fl.addUpdateListener(
                a -> {
                    float v = (float) a.getAnimatedValue();
                    card.setTranslationY(v * dp(c, 7));
                    card.setRotation(-5f + v * 2.2f);
                });
        wrap.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) { fl.start(); }
            @Override public void onViewDetachedFromWindow(View v) { fl.cancel(); }
        });

        return wrap;
    }

    /** 60fps 3D Tilted Orbital Cluster Animation (burst + perspective depth + Z-ordering). */
    private static final class OrbitalClusterView extends View {
        private static final class Satellite {
            final int bgColor;
            final String glyph;
            final float baseAngle;
            final float ringRadiusFactor;

            Satellite(int bgColor, String glyph, float baseAngle, float ringRadiusFactor) {
                this.bgColor = bgColor;
                this.glyph = glyph;
                this.baseAngle = baseAngle;
                this.ringRadiusFactor = ringRadiusFactor;
            }
        }

        private final Satellite[] sats = {
                new Satellite(0xFF146C4B, "🌿", 0f, 1.00f),
                new Satellite(0xFF262B2E, "▦", (float) (Math.PI / 3.0), 0.92f),
                new Satellite(0xFF4F46E5, "✦", (float) (2.0 * Math.PI / 3.0), 1.04f),
                new Satellite(0xFFD06A3A, "🍲", (float) Math.PI, 0.96f),
                new Satellite(0xFF566B7A, "🛍", (float) (4.0 * Math.PI / 3.0), 1.00f),
                new Satellite(0xFF218C8D, "💧", (float) (5.0 * Math.PI / 3.0), 0.94f)
        };

        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint circlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glyphPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint centerIconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final BlurMaskFilter centerBlur;
        private final BlurMaskFilter satBlur;
        private final List<float[]> drawList = new ArrayList<>(6);
        private final float[] ringFactors = {0.62f, 0.86f, 1.04f};
        private final Path basketBodyPath = new Path();

        private float burst = 0f;
        private float orbitPhase = 0f;
        private float centerScale = 0f;
        private ValueAnimator burstAnim;
        private ValueAnimator orbitAnim;

        OrbitalClusterView(Context c) {
            super(c);
            setLayerType(LAYER_TYPE_SOFTWARE, null);
            centerBlur = new BlurMaskFilter(dp(c, 14), BlurMaskFilter.Blur.NORMAL);
            satBlur = new BlurMaskFilter(dp(c, 8), BlurMaskFilter.Blur.NORMAL);
            for (int i = 0; i < sats.length; i++) drawList.add(new float[5]);

            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(dp(c, 1f));
            ringPaint.setColor(isDark() ? 0x2A6EE7B7 : 0x24111815);
            ringPaint.setPathEffect(new DashPathEffect(new float[] {dp(c, 4), dp(c, 4)}, 0));

            shadowPaint.setStyle(Paint.Style.FILL);
            glyphPaint.setTextAlign(Paint.Align.CENTER);
            glyphPaint.setColor(WHITE);

            centerIconPaint.setColor(WHITE);
            centerIconPaint.setStyle(Paint.Style.STROKE);
            centerIconPaint.setStrokeCap(Paint.Cap.ROUND);
            centerIconPaint.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            burstAnim = ValueAnimator.ofFloat(0f, 1f);
            burstAnim.setDuration(1100);
            burstAnim.setInterpolator(new OvershootInterpolator(1.15f));
            burstAnim.addUpdateListener(
                    a -> {
                        float v = (float) a.getAnimatedValue();
                        centerScale = Math.min(1f, v * 1.45f);
                        burst = Math.max(0f, (v - 0.18f) / 0.82f);
                        invalidate();
                    });
            burstAnim.start();

            orbitAnim = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
            orbitAnim.setDuration(14000);
            orbitAnim.setRepeatCount(ValueAnimator.INFINITE);
            orbitAnim.setInterpolator(new LinearInterpolator());
            orbitAnim.addUpdateListener(
                    a -> {
                        orbitPhase = (float) a.getAnimatedValue();
                        invalidate();
                    });
            orbitAnim.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (burstAnim != null) burstAnim.cancel();
            if (orbitAnim != null) orbitAnim.cancel();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.5f;
            float cy = getHeight() * 0.5f;
            float minDim = Math.min(getWidth(), getHeight());
            float maxR = minDim * 0.36f;
            float tiltY = 0.72f;

            if (burst > 0.1f) {
                ringPaint.setAlpha((int) (Math.min(1f, burst) * (isDark() ? 65 : 45)));
                for (float rf : ringFactors) {
                    float rx = maxR * rf * Math.min(1f, burst);
                    canvas.drawOval(cx - rx, cy - rx * tiltY, cx + rx, cy + rx * tiltY, ringPaint);
                }
            }

            for (int i = 0; i < sats.length; i++) {
                Satellite s = sats[i];
                float angle = s.baseAngle + orbitPhase;
                float r = maxR * s.ringRadiusFactor * burst;
                float x = cx + (float) Math.cos(angle) * r;
                float sinA = (float) Math.sin(angle);
                float y = cy + sinA * r * tiltY;
                float perspective = 0.84f + 0.22f * ((sinA + 1f) * 0.5f);
                float[] slot = drawList.get(i);
                slot[0] = i;
                slot[1] = x;
                slot[2] = y;
                slot[3] = sinA;
                slot[4] = perspective;
            }
            drawList.sort(Comparator.comparingDouble(a -> a[3]));

            for (float[] item : drawList) {
                if (item[3] < 0f) drawSatellite(canvas, sats[(int) item[0]], item[1], item[2], item[4], minDim);
            }

            float centerR = minDim * 0.175f * Math.max(0.01f, centerScale);
            shadowPaint.setColor(isDark() ? 0x55000000 : 0x260F3D2E);
            shadowPaint.setMaskFilter(centerBlur);
            canvas.drawCircle(cx, cy + dp(getContext(), 6), centerR, shadowPaint);

            circlePaint.setColor(0xFF0F3D2E);
            canvas.drawCircle(cx, cy, centerR, circlePaint);
            drawBasketGlyph(canvas, cx, cy, centerR * 0.46f);

            for (float[] item : drawList) {
                if (item[3] >= 0f) drawSatellite(canvas, sats[(int) item[0]], item[1], item[2], item[4], minDim);
            }
        }

        private void drawSatellite(
                Canvas canvas, Satellite s, float x, float y, float scale, float minDim) {
            float alpha = Math.max(0f, Math.min(1f, burst * 1.25f));
            if (alpha <= 0.02f) return;
            float r = minDim * 0.068f * scale * Math.min(1f, burst + 0.15f);

            shadowPaint.setColor(isDark() ? 0x45000000 : 0x22000000);
            shadowPaint.setMaskFilter(satBlur);
            canvas.drawCircle(x, y + dp(getContext(), 4), r, shadowPaint);

            circlePaint.setColor(s.bgColor);
            circlePaint.setAlpha((int) (alpha * 255));
            canvas.drawCircle(x, y, r, circlePaint);

            glyphPaint.setTextSize(r * 0.92f);
            glyphPaint.setAlpha((int) (alpha * 255));
            Paint.FontMetrics fm = glyphPaint.getFontMetrics();
            canvas.drawText(s.glyph, x, y - (fm.ascent + fm.descent) * 0.5f, glyphPaint);
        }

        private void drawBasketGlyph(Canvas canvas, float cx, float cy, float s) {
            centerIconPaint.setStrokeWidth(Math.max(dp(getContext(), 2.5f), s * 0.15f));
            canvas.drawLine(cx - s, cy - s * 0.12f, cx + s, cy - s * 0.12f, centerIconPaint);
            canvas.drawLine(cx - s * 0.52f, cy - s * 0.12f, cx - s * 0.24f, cy - s * 0.72f, centerIconPaint);
            canvas.drawLine(cx + s * 0.52f, cy - s * 0.12f, cx + s * 0.24f, cy - s * 0.72f, centerIconPaint);
            basketBodyPath.reset();
            basketBodyPath.moveTo(cx - s * 0.85f, cy - s * 0.12f);
            basketBodyPath.lineTo(cx - s * 0.62f, cy + s * 0.68f);
            basketBodyPath.lineTo(cx + s * 0.62f, cy + s * 0.68f);
            basketBodyPath.lineTo(cx + s * 0.85f, cy - s * 0.12f);
            canvas.drawPath(basketBodyPath, centerIconPaint);
            canvas.drawLine(cx, cy + s * 0.10f, cx, cy + s * 0.48f, centerIconPaint);
            canvas.drawLine(cx - s * 0.34f, cy + s * 0.10f, cx - s * 0.28f, cy + s * 0.48f, centerIconPaint);
            canvas.drawLine(cx + s * 0.34f, cy + s * 0.10f, cx + s * 0.28f, cy + s * 0.48f, centerIconPaint);
        }
    }
}