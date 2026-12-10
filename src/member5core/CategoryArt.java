/*
 * @author Member 5
 */
package member5core;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.view.animation.LinearInterpolator;

/**
 * Dual-mode Category Artwork Engine:
 * 1) Monoline Mode (animated = false): Crisp vector line-art icons for the right category rail
 *    (matching Reference Image 2).
 * 2) Hero Galaxy Mode (animated = true): Rich 3D-shaded category centerpiece surrounded by a
 *    continuous 60fps 3D Galaxy Orbital Starfield, Nebula Aura, and depth-sorted cosmic particles.
 */
public final class CategoryArt extends View {
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final String kind;
  private final boolean animated;
  private float orbitAngle = 0f;
  private ValueAnimator animator;

  private static final int GREEN = 0xFF1E8A5E,
      LIGHT_GREEN = 0xFF52B788,
      NEON_MINT = 0xFF2EE59D,
      AQUA = 0xFF48CAE4,
      DARK = 0xFF132A20,
      CREAM = 0xFFFBF8ED,
      GOLD = 0xFFF2B84B,
      AMBER = 0xFFD9822B,
      PEACH = 0xFFF08068,
      RED = 0xFFD9383A,
      BLUE = 0xFF5FA8D3,
      SILVER = 0xFF98B4C8,
      WOOD = 0xFFD8B08C,
      BROWN = 0xFF8D5B4C;

  // 24 deterministic galaxy stardust particles: {orbitRadius, speedMultiplier, angleOffset, yOffset, size, color}
  private static final float[][] STARS = {
    {42f, 1.0f, 0.0f, -8f, 2.6f, NEON_MINT},
    {45f, 1.2f, 0.8f, 6f, 2.0f, GOLD},
    {38f, -0.9f, 1.6f, -14f, 2.2f, AQUA},
    {47f, 0.8f, 2.4f, 10f, 2.8f, PEACH},
    {34f, 1.4f, 3.1f, -4f, 1.9f, NEON_MINT},
    {44f, -1.1f, 3.9f, 12f, 2.4f, GOLD},
    {40f, 1.0f, 4.7f, -18f, 2.1f, AQUA},
    {48f, 1.3f, 5.4f, 2f, 2.7f, NEON_MINT},
    {31f, -1.2f, 0.4f, -22f, 1.8f, GOLD},
    {46f, 0.9f, 1.2f, 16f, 2.3f, PEACH},
    {36f, 1.5f, 2.0f, -10f, 2.5f, AQUA},
    {43f, -1.0f, 2.8f, 8f, 2.0f, NEON_MINT},
    {29f, 1.1f, 3.5f, 19f, 1.7f, GOLD},
    {49f, 0.7f, 4.3f, -15f, 2.9f, AQUA},
    {37f, -1.3f, 5.1f, -6f, 2.2f, PEACH},
    {41f, 1.2f, 5.9f, 14f, 2.4f, NEON_MINT}
  };

  public CategoryArt(Context c) {
    this(c, "basket", false);
  }

  public CategoryArt(Context c, String k) {
    this(c, k, false);
  }

  public CategoryArt(Context c, String k, boolean animated) {
    super(c);
    this.kind = k == null ? "basket" : k;
    this.animated = animated;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    if (animated) {
      animator = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2.0));
      animator.setDuration(5200);
      animator.setRepeatCount(ValueAnimator.INFINITE);
      animator.setRepeatMode(ValueAnimator.RESTART);
      animator.setInterpolator(new LinearInterpolator());
      animator.addUpdateListener(
          a -> {
            orbitAngle = (float) a.getAnimatedValue();
            invalidate();
          });
      animator.start();
    }
  }

  @Override
  protected void onDetachedFromWindow() {
    if (animator != null) {
      animator.cancel();
      animator = null;
    }
    super.onDetachedFromWindow();
  }

  private void rect(Canvas c, float l, float t, float r, float b, float radius, int color) {
    paint.setColor(Color.WHITE);
    paint.setShader(
        new LinearGradient(
            l, t, r, b, new int[] {light(color, 34), dark(color, 16)}, null, Shader.TileMode.CLAMP));
    paint.setStyle(Paint.Style.FILL);
    c.drawRoundRect(l, t, r, b, radius, radius, paint);
    paint.setShader(null);
  }

  private static int light(int color, int delta) {
    return Color.rgb(
        Math.min(255, Color.red(color) + delta),
        Math.min(255, Color.green(color) + delta),
        Math.min(255, Color.blue(color) + delta));
  }

  private static int dark(int color, int delta) {
    return Color.rgb(
        Math.max(0, Color.red(color) - delta),
        Math.max(0, Color.green(color) - delta),
        Math.max(0, Color.blue(color) - delta));
  }

  private void oval(Canvas c, float l, float t, float r, float b, int color) {
    paint.setStyle(Paint.Style.FILL);
    paint.setShader(
        new RadialGradient(
            (l + r) * 0.42f,
            (t + b) * 0.36f,
            Math.max(1f, (r - l) * 0.68f),
            new int[] {light(color, 38), color, dark(color, 22)},
            new float[] {0f, 0.65f, 1f},
            Shader.TileMode.CLAMP));
    c.drawOval(l, t, r, b, paint);
    paint.setShader(null);
  }

  private void flatOval(Canvas c, float l, float t, float r, float b, int color) {
    paint.setShader(null);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(color);
    c.drawOval(l, t, r, b, paint);
  }

  private void line(Canvas c, float x, float y, float xx, float yy, int color, float width) {
    paint.setShader(null);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(width);
    paint.setStrokeCap(Paint.Cap.ROUND);
    paint.setStrokeJoin(Paint.Join.ROUND);
    paint.setColor(color);
    c.drawLine(x, y, xx, yy, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void strokeRect(Canvas c, float l, float t, float r, float b, float rad, int color, float w) {
    paint.setShader(null);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(w);
    paint.setColor(color);
    c.drawRoundRect(l, t, r, b, rad, rad, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void strokeOval(Canvas c, float l, float t, float r, float b, int color, float w) {
    paint.setShader(null);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(w);
    paint.setColor(color);
    c.drawOval(l, t, r, b, paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void path(Canvas c, int color, float... xy) {
    Path p = new Path();
    p.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) p.lineTo(xy[i], xy[i + 1]);
    p.close();
    paint.setShader(null);
    paint.setColor(color);
    paint.setStyle(Paint.Style.FILL);
    c.drawPath(p, paint);
  }

  private void drawFourPointStar(Canvas c, float cx, float cy, float r, int color) {
    Path p = new Path();
    p.moveTo(cx, cy - r);
    p.quadTo(cx, cy, cx + r, cy);
    p.quadTo(cx, cy, cx, cy + r);
    p.quadTo(cx, cy, cx - r, cy);
    p.quadTo(cx, cy, cx, cy - r);
    p.close();
    paint.setShader(null);
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(color);
    c.drawPath(p, paint);
  }

  /** Draws galaxy background nebula + back-half of 3D orbital rings & stardust. */
  private void drawGalaxyBack(Canvas c) {
    float pulse = (float) Math.sin(orbitAngle * 2f);
    // Nebula radial glow
    paint.setStyle(Paint.Style.FILL);
    paint.setShader(
        new RadialGradient(
            50f,
            48f,
            44f + pulse * 3f,
            new int[] {0x442EE59D, 0x2848CAE4, 0x18F08068, 0x00FFFFFF},
            new float[] {0f, 0.45f, 0.78f, 1f},
            Shader.TileMode.CLAMP));
    c.drawCircle(50f, 48f, 46f, paint);
    paint.setShader(null);

    // Tilted galaxy orbital ring (back arc)
    c.save();
    c.rotate(-18f, 50f, 50f);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(1.4f);
    paint.setColor(0x401E8A5E);
    c.drawArc(6f, 34f, 94f, 66f, 180f, 180f, false, paint);
    c.restore();

    // Back-hemisphere orbiting galaxy particles (sin(theta) < 0)
    for (float[] s : STARS) {
      float theta = orbitAngle * s[1] + s[2];
      float depth = (float) Math.sin(theta);
      if (depth >= 0) continue; // front half drawn after 3D object
      drawOrbitStar(c, s, theta, depth);
    }
  }

  /** Draws front-half of 3D galaxy orbital rings & foreground glowing stardust. */
  private void drawGalaxyFront(Canvas c) {
    c.save();
    c.rotate(-18f, 50f, 50f);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(1.8f);
    paint.setColor(0x662EE59D);
    c.drawArc(6f, 34f, 94f, 66f, 0f, 180f, false, paint);
    c.restore();

    for (float[] s : STARS) {
      float theta = orbitAngle * s[1] + s[2];
      float depth = (float) Math.sin(theta);
      if (depth < 0) continue;
      drawOrbitStar(c, s, theta, depth);
    }
  }

  private void drawOrbitStar(Canvas c, float[] s, float theta, float depth) {
    float rx = s[0];
    float ry = s[0] * 0.36f;
    float x = (float) (50f + rx * Math.cos(theta));
    float y = (float) (50f + s[3] + ry * depth);
    // Rotate point by -18 degrees around (50, 50)
    double rad = Math.toRadians(-18.0);
    float dx = x - 50f, dy = y - 50f;
    float rxPt = (float) (50f + dx * Math.cos(rad) - dy * Math.sin(rad));
    float ryPt = (float) (50f + dx * Math.sin(rad) + dy * Math.cos(rad));

    float scale = 0.65f + 0.55f * ((depth + 1f) * 0.5f);
    float radius = s[4] * scale;
    int baseColor = (int) s[5];

    // Outer halo glow
    paint.setStyle(Paint.Style.FILL);
    paint.setShader(
        new RadialGradient(
            rxPt, ryPt, radius * 2.4f,
            new int[] {baseColor, 0x00FFFFFF},
            null,
            Shader.TileMode.CLAMP));
    c.drawCircle(rxPt, ryPt, radius * 2.4f, paint);
    paint.setShader(null);

    if (radius > 2.3f) {
      drawFourPointStar(c, rxPt, ryPt, radius * 1.6f, baseColor);
    } else {
      flatOval(c, rxPt - radius, ryPt - radius, rxPt + radius, ryPt + radius, baseColor);
    }
  }

  /** Crisp dark-ink monoline vector icon for the Right Side Rail (matching Reference Image 2). */
  private void drawMonolineIcon(Canvas c) {
    int ink = Ui.INK;
    float w = 3.2f;
    switch (kind) {
      case "fish":
        strokeOval(c, 18, 28, 72, 56, ink, w);
        line(c, 72, 42, 86, 28, ink, w);
        line(c, 72, 42, 86, 56, ink, w);
        line(c, 86, 28, 86, 56, ink, w);
        flatOval(c, 28, 38, 34, 44, ink);
        strokeOval(c, 26, 62, 76, 82, ink, w);
        strokeOval(c, 38, 67, 52, 77, ink, 2.4f);
        break;
      case "spices":
      case "oil":
        strokeRect(c, 52, 26, 78, 78, 6, ink, w);
        strokeRect(c, 59, 16, 71, 26, 3, ink, w);
        strokeOval(c, 58, 44, 72, 60, ink, 2.5f);
        strokeRect(c, 20, 44, 46, 78, 5, ink, w);
        line(c, 20, 54, 46, 54, ink, 2.5f);
        line(c, 24, 36, 42, 36, ink, w);
        break;
      case "toys":
        strokeOval(c, 32, 20, 68, 52, ink, w);
        strokeOval(c, 26, 16, 40, 30, ink, w);
        strokeOval(c, 60, 16, 74, 30, ink, w);
        flatOval(c, 42, 31, 47, 36, ink);
        flatOval(c, 53, 31, 58, 36, ink);
        strokeRect(c, 20, 56, 46, 80, 4, ink, w);
        strokeRect(c, 52, 56, 78, 80, 4, ink, w);
        break;
      case "baby":
        strokeOval(c, 28, 34, 74, 72, ink, w);
        line(c, 28, 52, 74, 52, ink, w);
        line(c, 52, 34, 72, 22, ink, w);
        line(c, 20, 32, 32, 42, ink, w);
        strokeOval(c, 30, 72, 44, 86, ink, w);
        strokeOval(c, 58, 72, 72, 86, ink, w);
        break;
      case "cleaning":
        strokeRect(c, 28, 42, 64, 82, 7, ink, w);
        strokeRect(c, 38, 28, 54, 42, 3, ink, w);
        line(c, 32, 24, 62, 24, ink, w);
        line(c, 62, 24, 68, 32, ink, w);
        drawFourPointStar(c, 74, 36, 6f, GREEN);
        break;
      case "kitchen":
        strokeOval(c, 18, 32, 70, 80, ink, w);
        line(c, 66, 40, 86, 20, ink, 4.2f);
        strokeOval(c, 34, 46, 54, 66, ink, 2.6f);
        break;
      case "beauty":
        strokeRect(c, 24, 38, 50, 82, 5, ink, w);
        strokeRect(c, 30, 22, 44, 38, 3, ink, w);
        strokeOval(c, 56, 26, 82, 62, ink, w);
        line(c, 69, 62, 69, 82, ink, w);
        line(c, 58, 82, 80, 82, ink, w);
        break;
      case "pet":
        strokeOval(c, 34, 44, 66, 74, ink, w);
        strokeOval(c, 22, 28, 36, 44, ink, w);
        strokeOval(c, 42, 20, 56, 36, ink, w);
        strokeOval(c, 62, 28, 76, 44, ink, w);
        break;
      case "stationery":
        strokeRect(c, 24, 20, 72, 82, 6, ink, w);
        line(c, 36, 36, 60, 36, ink, 2.6f);
        line(c, 36, 50, 60, 50, ink, 2.6f);
        line(c, 36, 64, 52, 64, ink, 2.6f);
        break;
      case "gadgets":
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(w);
        paint.setColor(ink);
        c.drawArc(22, 20, 78, 76, 180, 180, false, paint);
        strokeRect(c, 20, 48, 34, 78, 6, ink, w);
        strokeRect(c, 66, 48, 80, 78, 6, ink, w);
        break;
      default:
        // Fresh Food basket outline
        strokeRect(c, 20, 44, 80, 80, 8, ink, w);
        line(c, 16, 44, 84, 44, ink, w);
        line(c, 34, 44, 44, 22, ink, w);
        line(c, 66, 44, 56, 22, ink, w);
        line(c, 36, 56, 36, 70, ink, 2.6f);
        line(c, 50, 56, 50, 70, ink, 2.6f);
        line(c, 64, 56, 64, 70, ink, 2.6f);
        break;
    }
  }

  @Override
  protected void onDraw(Canvas c) {
    super.onDraw(c);
    float scale = Math.min(getWidth(), getHeight()) / 100f;
    c.save();
    c.translate((getWidth() - scale * 100) / 2f, (getHeight() - scale * 100) / 2f);
    c.scale(scale, scale);

    if (!animated) {
      drawMonolineIcon(c);
      c.restore();
      return;
    }

    // 1. Galaxy Nebula & Back Orbital Particles
    drawGalaxyBack(c);

    // 2. Dynamic ground shadow + levitating 3D centerpiece
    float floatWave = (float) Math.sin(orbitAngle * 2f);
    float shadowPad = (floatWave + 1f) * 2.2f;
    flatOval(c, 20 + shadowPad, 83, 80 - shadowPad, 90, 0x22132A20);

    c.save();
    c.translate(0f, floatWave * -3.8f);

    switch (kind) {
      case "fish":
        rect(c, 12, 42, 88, 82, 10, WOOD);
        rect(c, 15, 44, 85, 78, 8, 0xFFEAD2B5);
        oval(c, 18, 28, 62, 48, SILVER);
        path(c, 0xFF6C8EA4, 14, 38, 6, 29, 8, 46);
        flatOval(c, 52, 34, 56, 38, DARK);
        rect(c, 34, 50, 66, 72, 10, RED);
        rect(c, 38, 53, 62, 68, 8, PEACH);
        flatOval(c, 45, 57, 53, 63, CREAM);
        oval(c, 64, 42, 84, 62, AMBER);
        line(c, 79, 57, 87, 66, CREAM, 4.5f);
        oval(c, 20, 56, 32, 66, LIGHT_GREEN);
        oval(c, 25, 61, 36, 70, GREEN);
        break;

      case "spices":
      case "oil":
        rect(c, 58, 28, 82, 74, 8, GOLD);
        rect(c, 65, 17, 75, 30, 3, GOLD);
        rect(c, 64, 13, 76, 19, 3, GREEN);
        rect(c, 61, 43, 79, 61, 4, LIGHT_GREEN);
        flatOval(c, 66, 47, 74, 56, GOLD);
        oval(c, 16, 40, 48, 58, RED);
        rect(c, 15, 48, 49, 67, 9, BROWN);
        oval(c, 32, 52, 64, 70, GOLD);
        rect(c, 31, 60, 65, 79, 9, BROWN);
        line(c, 18, 74, 34, 78, RED, 5f);
        line(c, 14, 72, 18, 74, GREEN, 2.5f);
        oval(c, 66, 68, 84, 79, AMBER);
        break;

      case "toys":
        // Plush 3D Teddy Bear (matching Reference Image 2 closely!)
        oval(c, 27, 14, 43, 30, BROWN);
        flatOval(c, 31, 18, 39, 26, WOOD);
        oval(c, 57, 14, 73, 30, BROWN);
        flatOval(c, 61, 18, 69, 26, WOOD);
        oval(c, 31, 18, 69, 54, AMBER);
        oval(c, 29, 46, 71, 78, AMBER);
        flatOval(c, 39, 52, 61, 73, WOOD);
        flatOval(c, 42, 34, 58, 47, CREAM);
        flatOval(c, 41, 29, 46, 34, DARK);
        flatOval(c, 54, 29, 59, 34, DARK);
        flatOval(c, 47, 36, 53, 41, DARK);
        // 3D A-B-C Blocks on left
        rect(c, 14, 56, 32, 74, 4, BLUE);
        rect(c, 24, 42, 41, 58, 4, PEACH);
        rect(c, 31, 58, 49, 76, 4, GOLD);
        // Glossy Red Toy Car on right
        rect(c, 53, 62, 87, 76, 6, RED);
        rect(c, 59, 53, 80, 65, 5, PEACH);
        flatOval(c, 57, 71, 67, 81, DARK);
        flatOval(c, 74, 71, 84, 81, DARK);
        break;

      case "baby":
        rect(c, 28, 34, 64, 82, 11, CREAM);
        rect(c, 27, 28, 65, 41, 6, BLUE);
        rect(c, 38, 16, 54, 30, 6, GOLD);
        oval(c, 39, 10, 53, 22, GOLD);
        rect(c, 34, 46, 58, 70, 6, 0xFFD6E9DD);
        oval(c, 64, 60, 86, 82, PEACH);
        flatOval(c, 69, 65, 81, 77, CREAM);
        break;

      case "cleaning":
        rect(c, 19, 40, 49, 83, 8, BLUE);
        rect(c, 25, 27, 45, 44, 5, BLUE);
        rect(c, 25, 20, 51, 30, 3, DARK);
        rect(c, 24, 54, 45, 71, 3, CREAM);
        rect(c, 58, 46, 81, 82, 6, GREEN);
        rect(c, 62, 34, 77, 50, 3, GOLD);
        rect(c, 56, 75, 85, 84, 3, GOLD);
        break;

      case "kitchen":
        line(c, 63, 40, 88, 17, DARK, 8);
        oval(c, 14, 30, 73, 85, DARK);
        oval(c, 18, 31, 68, 79, BLUE);
        oval(c, 24, 35, 63, 74, 0xFFD8E9DF);
        flatOval(c, 31, 42, 59, 67, CREAM);
        oval(c, 39, 47, 51, 59, GOLD);
        break;

      case "beauty":
        rect(c, 20, 34, 52, 82, 8, PEACH);
        rect(c, 30, 20, 42, 36, 3, DARK);
        rect(c, 31, 17, 53, 23, 3, DARK);
        rect(c, 24, 48, 48, 69, 4, CREAM);
        oval(c, 32, 54, 41, 63, GREEN);
        rect(c, 62, 42, 81, 82, 5, GOLD);
        rect(c, 62, 35, 81, 49, 3, DARK);
        rect(c, 66, 21, 77, 38, 4, RED);
        break;

      case "pet":
        path(c, PEACH, 25, 36, 24, 15, 45, 30);
        path(c, PEACH, 57, 30, 79, 15, 77, 41);
        oval(c, 21, 28, 82, 80, GOLD);
        flatOval(c, 35, 44, 41, 52, DARK);
        flatOval(c, 62, 44, 68, 52, DARK);
        path(c, PEACH, 46, 56, 57, 56, 52, 63);
        break;

      case "stationery":
        rect(c, 20, 21, 69, 83, 6, BLUE);
        rect(c, 28, 24, 67, 78, 3, CREAM);
        c.save();
        c.rotate(21, 75, 49);
        rect(c, 71, 18, 80, 74, 2, GOLD);
        c.restore();
        break;

      case "gadgets":
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(9);
        paint.setColor(DARK);
        c.drawArc(22, 20, 78, 85, 180, 180, false, paint);
        paint.setStyle(Paint.Style.FILL);
        rect(c, 17, 46, 34, 82, 8, BLUE);
        rect(c, 67, 46, 84, 82, 8, BLUE);
        break;

      default:
        oval(c, 20, 18, 46, 48, LIGHT_GREEN);
        oval(c, 30, 22, 52, 48, GREEN);
        c.save();
        c.rotate(18, 70, 34);
        rect(c, 58, 16, 76, 52, 9, GOLD);
        c.restore();
        path(c, AMBER, 28, 32, 42, 32, 35, 54);
        oval(c, 34, 32, 54, 52, RED);
        rect(c, 48, 28, 63, 52, 5, CREAM);
        rect(c, 50, 23, 61, 29, 3, BLUE);
        rect(c, 16, 44, 84, 82, 9, GREEN);
        rect(c, 13, 42, 87, 50, 5, LIGHT_GREEN);
        for (int i = 0; i < 5; i++) {
          rect(c, 23 + i * 12, 53, 28 + i * 12, 75, 2.5f, DARK);
        }
        line(c, 42, 45, 45, 21, DARK, 4.5f);
        line(c, 58, 45, 55, 21, DARK, 4.5f);
        line(c, 45, 21, 55, 21, DARK, 4.5f);
        break;
    }

    c.restore();

    // 3. Foreground Galaxy Orbit Ring & Front Stardust Particles
    drawGalaxyFront(c);
    c.restore();
  }
}
