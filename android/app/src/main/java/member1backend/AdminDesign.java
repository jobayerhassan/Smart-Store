package member1backend;

import static member5core.Ui.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import member5core.StoreActivity;

/** Shared visual language for the five administrator pages; no data or permission logic. */
public final class AdminDesign {
  public static final String EDITION = "Admin UI 3";
  public static final int BLUE = 0xFF2768D9;
  public static final int PURPLE = 0xFF7553BB;
  public static final int AMBER = 0xFF9C6517;
  public static final int TEAL = 0xFF167E72;
  private AdminDesign() {}

  public static int mutedSurface(Context context) { return SURFACE_ALT; }

  public static LinearLayout panel(Context context) {
    LinearLayout view = card(context);
    view.setPadding(dp(context, 16), dp(context, 16), dp(context, 16), dp(context, 16));
    view.setBackground(outlined(context, SURFACE_SOLID, LINE, 18));
    return view;
  }

  public static View header(StoreActivity activity, String title, String subtitle) {
    LinearLayout header = column(activity);
    LinearLayout top = row(activity);
    LinearLayout identity = column(activity);
    TextView store = text(activity, Json.object(activity.data(), "settings").optString("shop_name", "Smart Store"), 11, true, MUTED);
    add(identity, store);
    gap(identity, 5);
    TextView name = text(activity, title, 25, true, INK);
    add(identity, name);
    top.addView(identity, new LinearLayout.LayoutParams(0, -2, 1));
    View logout = action(activity, "Logout", "logout", false, () -> logout(activity));
    LinearLayout.LayoutParams logoutParams = new LinearLayout.LayoutParams(-2, -2);
    logoutParams.leftMargin = dp(activity, 10);
    top.addView(logout, logoutParams);
    add(header, top);
    if (subtitle != null && !subtitle.isEmpty()) {
      gap(header, 7);
      add(header, text(activity, subtitle, 13, false, MUTED));
    }
    gap(header, 20);
    return header;
  }

  public static void logout(StoreActivity activity) {
    if (activity.taskRunning()) { activity.toast("Wait for the current action to finish."); return; }
    activity.confirm("Log out", "Log out of this store account?", activity::signOut);
  }

  public static View action(Context context, String label, String iconName, boolean primary, Runnable click) {
    LinearLayout view = row(context);
    view.setGravity(Gravity.CENTER);
    view.setMinimumHeight(dp(context, 48));
    view.setPadding(dp(context, 12), dp(context, 10), dp(context, 12), dp(context, 10));
    int foreground = primary ? WHITE : ("logout".equals(iconName) ? DANGER : INK);
    view.setBackground(primary ? round(context, FOREST, 12) : outlined(context, SURFACE_SOLID, LINE, 12));
    view.addView(icon(context, iconName, foreground), new LinearLayout.LayoutParams(dp(context, 18), dp(context, 18)));
    TextView text = text(context, label, 13, true, foreground);
    text.setGravity(Gravity.CENTER);
    LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
    labelParams.leftMargin = dp(context, 7);
    view.addView(text, labelParams);
    view.setFocusable(true);
    view.setContentDescription(label);
    view.setOnClickListener(v -> { if (click != null) click.run(); });
    attachPressScale(view);
    return view;
  }

  public static TextView badge(Context context, String label, int color) {
    TextView view = text(context, label, 11, true, color);
    view.setPadding(dp(context, 9), dp(context, 5), dp(context, 9), dp(context, 5));
    view.setBackground(round(context, tint(color), 8));
    return view;
  }

  public static int tint(int color) {
    float blend = isDark() ? .19f : .09f;
    return Color.rgb(Math.round(Color.red(SURFACE_SOLID) * (1 - blend) + Color.red(color) * blend),
        Math.round(Color.green(SURFACE_SOLID) * (1 - blend) + Color.green(color) * blend),
        Math.round(Color.blue(SURFACE_SOLID) * (1 - blend) + Color.blue(color) * blend));
  }

  public static View metric(Context context, String label, String value, String iconName, int accent) {
    LinearLayout tile = panel(context);
    tile.setPadding(dp(context, 13), dp(context, 13), dp(context, 13), dp(context, 14));
    LinearLayout first = row(context);
    View glyph = icon(context, iconName, accent);
    glyph.setBackground(round(context, tint(accent), 9));
    glyph.setPadding(dp(context, 7), dp(context, 7), dp(context, 7), dp(context, 7));
    first.addView(glyph, new LinearLayout.LayoutParams(dp(context, 32), dp(context, 32)));
    TextView caption = text(context, label, 12, false, MUTED);
    LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1);
    textParams.leftMargin = dp(context, 9);
    first.addView(caption, textParams);
    add(tile, first);
    gap(tile, 13);
    TextView number = text(context, value, 21, true, INK);
    number.setTextIsSelectable(true);
    add(tile, number);
    return tile;
  }

  public static void section(LinearLayout parent, String title, String actionLabel, Runnable click) {
    Context context = parent.getContext();
    gap(parent, 18);
    LinearLayout heading = row(context);
    heading.addView(text(context, title, 17, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    if (actionLabel != null && !actionLabel.isEmpty() && click != null) {
      TextView action = link(context, actionLabel, click);
      action.setMinimumHeight(dp(context, 48));
      action.setGravity(Gravity.CENTER);
      action.setPadding(dp(context, 8), 0, 0, 0);
      heading.addView(action, new LinearLayout.LayoutParams(-2, -2));
    } else heading.setMinimumHeight(dp(context, 38));
    add(parent, heading);
    gap(parent, 8);
  }

  public static View icon(Context context, String name, int color) { return new LineIcon(context, name, color); }

  /** Consistent 24-unit, two-stroke vector icons, drawn locally and exposed through labelled controls. */
  private static final class LineIcon extends View {
    private final String name;
    private final int color;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    LineIcon(Context context, String name, int color) {
      super(context);
      this.name = name == null ? "manage" : name;
      this.color = color;
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(1.7f);
      paint.setStrokeCap(Paint.Cap.ROUND);
      paint.setStrokeJoin(Paint.Join.ROUND);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onMeasure(int width, int height) {
      setMeasuredDimension(resolveSize(dp(getContext(), 24), width), resolveSize(dp(getContext(), 24), height));
    }
    private void line(Canvas c, float x1, float y1, float x2, float y2) { c.drawLine(x1, y1, x2, y2, paint); }
    private void box(Canvas c, float left, float top, float right, float bottom, float radius) {
      rect.set(left, top, right, bottom); c.drawRoundRect(rect, radius, radius, paint);
    }
    private void shape(Canvas c, float... points) {
      path.reset(); path.moveTo(points[0], points[1]);
      for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
      c.drawPath(path, paint);
    }
    @Override protected void onDraw(Canvas c) {
      super.onDraw(c);
      float width = getWidth() - getPaddingLeft() - getPaddingRight();
      float height = getHeight() - getPaddingTop() - getPaddingBottom();
      float scale = Math.min(width, height) / 24f;
      if (scale <= 0) return;
      c.save();
      c.translate(getPaddingLeft() + (width - 24 * scale) / 2, getPaddingTop() + (height - 24 * scale) / 2);
      c.scale(scale, scale); paint.setColor(color);
      switch (name) {
        case "dashboard":
          box(c,3,3,10,11,1.5f); box(c,14,3,21,8,1.5f); box(c,3,15,10,21,1.5f); box(c,14,12,21,21,1.5f); break;
        case "products": case "stock":
          shape(c,3,7,12,3,21,7,21,17,12,21,3,17,3,7,12,11,21,7); line(c,12,11,12,21); line(c,7.5f,5,16.5f,9); break;
        case "orders":
          box(c,5,4,19,21,2); box(c,9,2,15,6,1); line(c,8,10,16,10); line(c,8,14,16,14); line(c,8,18,13,18); break;
        case "reports":
          shape(c,3,3,3,21,21,21); line(c,7,17,7,12); line(c,12,17,12,7); line(c,17,17,17,3); break;
        case "manage": case "category":
          box(c,3,3,10,10,2); box(c,14,3,21,10,2); box(c,3,14,10,21,2); box(c,14,14,21,21,2); break;
        case "search":
          c.drawCircle(10.5f,10.5f,6.5f,paint); line(c,16,16,21,21); break;
        case "filter":
          line(c,3,6,21,6); line(c,3,12,21,12); line(c,3,18,21,18); box(c,7,4,9,8,1); box(c,15,10,17,14,1); box(c,7,16,9,20,1); break;
        case "plus": line(c,12,5,12,19); line(c,5,12,19,12); break;
        case "logout":
          shape(c,10,4,5,4,5,20,10,20); line(c,9,12,21,12); shape(c,17,8,21,12,17,16); break;
        case "profile":
          c.drawCircle(12,7,4,paint); rect.set(4,13,20,26); c.drawArc(rect,180,180,false,paint); break;
        case "customers":
          c.drawCircle(9,7,3.5f,paint); rect.set(2,13,16,25); c.drawArc(rect,180,180,false,paint);
          rect.set(13,3,21,11); c.drawArc(rect,270,180,false,paint); shape(c,18,14,21,16,21,20); break;
        case "refresh":
          rect.set(4,4,20,20); c.drawArc(rect,40,280,false,paint); shape(c,15,3,20,4,20,9); break;
        case "download":
          line(c,12,3,12,15); shape(c,8,11,12,15,16,11); shape(c,4,15,4,21,20,21,20,15); break;
        case "chevron": shape(c,9,5,16,12,9,19); break;
        case "arrow_up": shape(c,5,16,11,10,15,13,21,5); shape(c,15,5,21,5,21,11); break;
        case "arrow_down": shape(c,5,8,11,14,15,11,21,19); shape(c,15,19,21,19,21,13); break;
        case "suppliers":
          box(c,2,6,14,17,1); shape(c,14,10,18,10,22,14,22,17,14,17); c.drawCircle(6,18,2,paint); c.drawCircle(18,18,2,paint); break;
        case "expense":
          box(c,4,3,20,21,2); line(c,8,7,16,7); line(c,8,11,13,11); line(c,8,16,16,16); break;
        case "wallet":
          box(c,3,5,21,20,2); box(c,14,10,22,16,1); c.drawCircle(17,13,.5f,paint); shape(c,3,6,17,3,17,5); break;
        case "banner":
          box(c,3,4,21,20,2); c.drawCircle(8,9,2,paint); shape(c,4,18,10,12,14,16,17,13,21,17); break;
        case "settings":
          c.drawCircle(12,12,5,paint); c.drawCircle(12,12,2,paint);
          for (int i=0;i<8;i++) { double angle=i*Math.PI/4; line(c,12+(float)Math.cos(angle)*7,12+(float)Math.sin(angle)*7,12+(float)Math.cos(angle)*9,12+(float)Math.sin(angle)*9); } break;
        case "clock": c.drawCircle(12,12,9,paint); shape(c,12,6,12,12,16,14); break;
        case "check": shape(c,5,12,10,17,20,6); break;
        case "warning": shape(c,12,3,22,20,2,20,12,3); line(c,12,8,12,13); c.drawCircle(12,17,.5f,paint); break;
        case "cart": shape(c,2,4,5,4,8,16,19,16,22,7,6,7); c.drawCircle(9,20,1,paint); c.drawCircle(18,20,1,paint); break;
        default: c.drawCircle(12,12,8,paint); line(c,12,8,12,13); c.drawCircle(12,17,.5f,paint); break;
      }
      c.restore();
    }
  }
}
