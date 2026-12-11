/*
 * @author Member 5
 */
package member5core;

import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;
import java.util.Locale;

/**
 * Shared design tokens, crisp light palette, frosted glass surfaces,
 * and tactile spring animations matching Reference Pages 1 & 2.
 */
public final class Ui {
  public static final int WHITE = Color.WHITE;

  public static int BG = 0xFFF6F8F7;
  public static int BG_END = 0xFFF6F8F7;
  public static int CREAM = 0xFFEBF7F1;
  public static int SURFACE = 0xFFFFFFFF;
  public static int SURFACE_SOLID = 0xFFFFFFFF;
  public static int SURFACE_ALT = 0xFFF0F5F2;
  public static int INK = 0xFF132A20;
  public static int FOREST = 0xFF1E8A5E;
  public static int MINT = 0xFFD6F2E5;
  public static int MUTED = 0xFF5C7066;
  public static int LINE = 0xFFE3ECE8;
  public static int GOLD = 0xFFDDB359;
  public static int PEACH_BG = 0xFFFFEFEA;
  public static int PEACH_TEXT = 0xFFD9383A;
  public static int DANGER = 0xFFE5484D;
  public static int NAV_BG = 0xFFFFFFFF;
  public static int NAV_BORDER = 0xFFD7EAE1;
  private static boolean DARK_ACTIVE = false;

  private Ui() {}

  public static void applyPalette(boolean dark) {
    DARK_ACTIVE = dark;
    if (dark) {
      BG = 0xFF0D1814;
      BG_END = 0xFF13251E;
      CREAM = BG;
      SURFACE = 0xE614241E;
      SURFACE_SOLID = 0xFF182B24;
      SURFACE_ALT = 0xFF1B2F27;
      INK = 0xFFF1F6F3;
      FOREST = 0xFF229666;
      MINT = 0xFF1A382C;
      MUTED = 0xFF9AB0A5;
      LINE = 0xFF28453A;
      GOLD = 0xFFE3BB62;
      PEACH_BG = 0xFF33201E;
      PEACH_TEXT = 0xFFFF8A80;
      DANGER = 0xFFEF5350;
      NAV_BG = 0xFF152720;
      NAV_BORDER = 0xFF28453A;
    } else {
      BG = 0xFFF6F8F7;
      BG_END = 0xFFF6F8F7;
      CREAM = 0xFFEBF7F1;
      SURFACE = 0xFFFFFFFF;
      SURFACE_SOLID = 0xFFFFFFFF;
      SURFACE_ALT = 0xFFF0F5F2;
      INK = 0xFF132A20;
      FOREST = 0xFF1E8A5E;
      MINT = 0xFFD6F2E5;
      MUTED = 0xFF5C7066;
      LINE = 0xFFE3ECE8;
      GOLD = 0xFFDDB359;
      PEACH_BG = 0xFFFFEFEA;
      PEACH_TEXT = 0xFFD9383A;
      DANGER = 0xFFE5484D;
      NAV_BG = 0xFFFFFFFF;
      NAV_BORDER = 0xFFD7EAE1;
    }
  }

  public static boolean isDark() {
    return DARK_ACTIVE;
  }

  /**
   * Screen background drawable.
   */
  public static Drawable screenBackground() {
    if (DARK_ACTIVE) {
      return new GradientDrawable(
          GradientDrawable.Orientation.TL_BR, new int[] {0xFF0D1814, 0xFF12231C, 0xFF0B1410});
    }
    return new GradientDrawable(
        GradientDrawable.Orientation.TOP_BOTTOM,
        new int[] {0xFFEBF7F1, 0xFFF6F8F7, 0xFFF6F8F7});
  }

  /** Tactile spring micro-interaction on press/release. */
  @android.annotation.SuppressLint("ClickableViewAccessibility")
  public static void attachPressScale(View v) {
    v.setOnTouchListener(
        (view, event) -> {
          int action = event.getActionMasked();
          if (action == MotionEvent.ACTION_DOWN) {
            view.animate().scaleX(0.95f).scaleY(0.95f).setDuration(90).start();
          } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(180)
                .setInterpolator(new OvershootInterpolator(1.6f))
                .start();
          }
          return false;
        });
  }

  public static int dp(Context c, float v) {
    return Math.round(v * c.getResources().getDisplayMetrics().density);
  }

  public static GradientDrawable bg(int color, int r) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(r);
    return d;
  }

  public static GradientDrawable round(Context c, int color, int r) {
    return bg(color, dp(c, r));
  }

  public static GradientDrawable outlined(Context c, int fill, int stroke, int r) {
    GradientDrawable d = round(c, fill, r);
    d.setStroke(dp(c, 1), stroke);
    return d;
  }

  public static LinearLayout column(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.VERTICAL);
    return v;
  }

  public static LinearLayout row(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.HORIZONTAL);
    v.setGravity(Gravity.CENTER_VERTICAL);
    return v;
  }

  public static TextView text(Context c, String s, float size, boolean bold, int color) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setFontFeatureSettings("kern");
    t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
    t.setIncludeFontPadding(false);
    t.setLineSpacing(dp(c, 3), 1f);
    return t;
  }

  public static void add(LinearLayout p, View v) {
    p.addView(v, new LinearLayout.LayoutParams(-1, -2));
  }

  public static void gap(LinearLayout p, int n) {
    View v = new View(p.getContext());
    p.addView(v, new LinearLayout.LayoutParams(1, dp(p.getContext(), n)));
  }

  public static LinearLayout card(Context c) {
    LinearLayout v = column(c);
    v.setBackground(outlined(c, SURFACE, LINE, 20));
    v.setElevation(dp(c, 3));
    v.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
    return v;
  }

  public static Button button(Context c, String label, Runnable action) {
    Button b = new Button(c);
    b.setText(label);
    b.setAllCaps(false);
    b.setTextSize(13);
    b.setTextColor(WHITE);
    b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    b.setMinHeight(dp(c, 42));
    b.setPadding(dp(c, 14), dp(c, 6), dp(c, 14), dp(c, 6));
    b.setBackground(new RippleDrawable(ColorStateList.valueOf(MINT), round(c, FOREST, 14), null));
    attachPressScale(b);
    b.setOnClickListener(v -> action.run());
    return b;
  }

  public static TextView link(Context c, String label, Runnable action) {
    TextView t = text(c, label, 13, true, FOREST);
    t.setGravity(Gravity.CENTER);
    t.setMinHeight(dp(c, 38));
    t.setOnClickListener(v -> action.run());
    return t;
  }

  public static EditText field(Context c, String hint) {
    EditText e = new EditText(c);
    e.setHint(hint);
    e.setTextSize(14);
    e.setTextColor(INK);
    e.setHintTextColor(MUTED);
    e.setSingleLine(true);
    e.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(isDark() ? SURFACE_ALT : 0xFFF7FAF8);
    bg.setCornerRadius(dp(c, 14));
    bg.setStroke(dp(c, 1.2f), 0xFFCBD8D2);
    e.setBackground(bg);
    
    e.setMinHeight(dp(c, 48));
    e.setContentDescription(hint);
    return e;
  }

  public static EditText input(LinearLayout parent, String label, String value) {
    Context c = parent.getContext();
    add(parent, text(c, label, 11.5f, false, MUTED));
    gap(parent, 6);
    EditText e = field(c, label);
    e.setText(value);
    add(parent, e);
    gap(parent, 12);
    return e;
  }

  public static Spinner select(LinearLayout parent, String label, String[] values) {
    Context c = parent.getContext();
    add(parent, text(c, label, 11.5f, false, MUTED));
    gap(parent, 6);
    Spinner s = new Spinner(c);
    s.setAdapter(new ArrayAdapter<>(c, android.R.layout.simple_spinner_dropdown_item, values));
    s.setMinimumHeight(dp(c, 48));
    
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(isDark() ? SURFACE_ALT : 0xFFF7FAF8);
    bg.setCornerRadius(dp(c, 14));
    bg.setStroke(dp(c, 1.2f), 0xFFCBD8D2);
    s.setBackground(bg);
    
    add(parent, s);
    gap(parent, 12);
    return s;
  }

  public static void title(LinearLayout p, String title, String subtitle) {
    Context c = p.getContext();
    add(p, text(c, title, 25, true, INK));
    gap(p, 5);
    if (!subtitle.isEmpty()) add(p, text(c, subtitle, 13, false, MUTED));
    gap(p, 16);
  }

  public static void section(LinearLayout p, String title) {
    gap(p, 16);
    add(p, text(p.getContext(), title, 18, true, INK));
    gap(p, 10);
  }

  public static void pill(LinearLayout p, String label, int color) {
    TextView t = text(p.getContext(), label, 11, true, FOREST);
    t.setPadding(
        dp(p.getContext(), 10),
        dp(p.getContext(), 6),
        dp(p.getContext(), 10),
        dp(p.getContext(), 6));
    t.setBackground(round(p.getContext(), color, 20));
    p.addView(t);
  }

  public static String money(double n) {
    return "৳" + String.format(Locale.US, "%,.0f", n);
  }
}
