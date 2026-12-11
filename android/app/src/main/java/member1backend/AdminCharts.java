package member1backend;

import static member5core.Ui.*;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.math.BigDecimal;
import java.math.MathContext;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;
import member5core.StoreActivity;
import member5core.StoreImage;
import org.json.JSONArray;
import org.json.JSONObject;

/** Native, read-only charts drawn from the admin report response. No sample data or dependencies. */
public final class AdminCharts {
  private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.US);
  private static final DateTimeFormatter FULL_DATE = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US);
  private static final String[] STATUSES = {
      "NEW", "CONFIRMED", "PACKING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"
  };

  private AdminCharts() {}

  /** Includes its own card, total, daily bars and selected-day controls. */
  public static View sales(Context context, JSONArray daily) {
    LinearLayout card = chartCard(context, "Sales overview", "Daily delivered sales · before returns");
    List<SalesPoint> points;
    try { points = salesPoints(daily); }
    catch (IllegalArgumentException invalid) {
      add(card, text(context, "Daily sales data could not be displayed. Refresh this report.", 13, false, MUTED));
      return card;
    }
    if (points.isEmpty()) {
      add(card, text(context, "No daily sales data was returned for this period.", 13, false, MUTED));
      return card;
    }

    BigDecimal total = BigDecimal.ZERO;
    for (SalesPoint point : points) total = total.add(point.sales);
    add(card, text(context, "BDT " + amount(total), 23, true, INK));
    gap(card, 4);
    add(card, text(context, "Total for " + points.size() + (points.size() == 1 ? " day" : " days"), 12, false, MUTED));
    if (total.signum() == 0) {
      gap(card, 9);
      add(card, text(context, "No delivered sales in this period.", 13, false, MUTED));
    }
    gap(card, 12);

    SalesPlot plot = new SalesPlot(context, points, total);
    add(card, plot);
    gap(card, 10);
    TextView selected = text(context, "", 13, true, INK);
    selected.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    selected.setGravity(Gravity.CENTER);
    selected.setPadding(dp(context, 8), dp(context, 8), dp(context, 8), dp(context, 8));
    LinearLayout inspector = row(context);
    inspector.setPadding(dp(context, 4), dp(context, 4), dp(context, 4), dp(context, 4));
    inspector.setBackground(round(context, SURFACE_ALT, 14));
    View previous = dayButton(context, true);
    View next = dayButton(context, false);
    previous.setOnClickListener(v -> plot.select(plot.selectedIndex() - 1));
    next.setOnClickListener(v -> plot.select(plot.selectedIndex() + 1));
    inspector.addView(previous, new LinearLayout.LayoutParams(dp(context, 48), dp(context, 52)));
    inspector.addView(selected, new LinearLayout.LayoutParams(0, -2, 1));
    inspector.addView(next, new LinearLayout.LayoutParams(dp(context, 48), dp(context, 52)));
    add(card, inspector);
    gap(card, 7);
    add(card, text(context, "Tap a bar to inspect its day.", 11, false, MUTED));
    plot.onSelection(index -> {
      SalesPoint point = points.get(index);
      selected.setText(point.date.format(FULL_DATE) + "\nBDT " + amount(point.sales)
          + (point.orders < 0 ? "" : " · " + count(point.orders) + (point.orders == 1 ? " order" : " orders")));
      previous.setEnabled(index > 0);
      next.setEnabled(index + 1 < points.size());
      previous.setAlpha(previous.isEnabled() ? 1f : .45f);
      next.setAlpha(next.isEnabled() ? 1f : .45f);
    });
    return card;
  }

  /** Current status distribution of orders placed during the selected report period. */
  public static View statuses(Context context, JSONArray statuses) {
    LinearLayout card = chartCard(context, "Order status", "Orders placed in the selected period");
    Map<String, Long> counts = new LinkedHashMap<>();
    for (String status : STATUSES) counts.put(status, 0L);
    long total = 0;
    try {
      Set<String> seen = new HashSet<>();
      if (statuses != null) for (int i = 0; i < statuses.length(); i++) {
        JSONObject item = statuses.optJSONObject(i);
        if (item == null) throw new IllegalArgumentException();
        String status = item.optString("status").trim();
        if (status.isEmpty() || !seen.add(status)) throw new IllegalArgumentException();
        long value = whole(item, "count");
        counts.put(status, value);
        total = Math.addExact(total, value);
      }
    } catch (RuntimeException invalid) {
      add(card, text(context, "Order-status data could not be displayed. Refresh this report.", 13, false, MUTED));
      return card;
    }
    add(card, new Donut(context, counts, total));
    if (total == 0) {
      add(card, text(context, "No orders were placed in this period.", 13, false, MUTED));
      return card;
    }
    List<Map.Entry<String, Long>> entries = new ArrayList<>(counts.entrySet());
    for (int i = 0; i < entries.size(); i += 2) {
      LinearLayout legends = row(context);
      legends.setGravity(Gravity.TOP);
      for (int j = i; j < Math.min(i + 2, entries.size()); j++) {
        Map.Entry<String, Long> entry = entries.get(j);
        LinearLayout legend = row(context);
        legend.setGravity(Gravity.TOP);
        legend.setPadding(0, dp(context, 8), dp(context, 8), dp(context, 8));
        View dot = new View(context);
        dot.setBackground(round(context, statusColor(entry.getKey()), 4));
        LinearLayout.LayoutParams dotParams = new LinearLayout.LayoutParams(dp(context, 8), dp(context, 8));
        dotParams.topMargin = dp(context, 4);
        dotParams.rightMargin = dp(context, 8);
        legend.addView(dot, dotParams);
        LinearLayout copy = column(context);
        add(copy, text(context, statusLabel(entry.getKey()), 12, false, MUTED));
        gap(copy, 4);
        String percent = String.format(Locale.US, "%.1f%%", entry.getValue() / (double) total * 100);
        add(copy, text(context, count(entry.getValue()) + " · " + percent, 13, true, INK));
        legend.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
        legends.addView(legend, new LinearLayout.LayoutParams(0, -2, 1));
      }
      if (i + 1 == entries.size()) legends.addView(new View(context), new LinearLayout.LayoutParams(0, 1, 1));
      add(card, legends);
    }
    return card;
  }

  /** Top five products, using gross delivered revenue from the report response. */
  public static View topProducts(Context context, JSONArray products) {
    LinearLayout card = chartCard(context, "Best selling products", "By delivered revenue · before returns");
    List<ProductPoint> points = new ArrayList<>();
    try {
      if (products != null) for (int i = 0; i < products.length(); i++) {
        JSONObject item = products.optJSONObject(i);
        if (item == null) throw new IllegalArgumentException();
        String name = item.optString("name").trim();
        if (name.isEmpty()) name = "Product #" + item.optString("product_id");
        points.add(new ProductPoint(item.optLong("product_id"), name, moneyValue(item, "revenue"), whole(item, "quantity")));
      }
      points.sort((left, right) -> right.revenue.compareTo(left.revenue));
    } catch (RuntimeException invalid) {
      add(card, text(context, "Product revenue could not be displayed. Refresh this report.", 13, false, MUTED));
      return card;
    }
    if (points.isEmpty()) {
      add(card, text(context, "No delivered product sales in this period.", 13, false, MUTED));
      return card;
    }
    int limit = Math.min(5, points.size());
    BigDecimal maximum = points.get(0).revenue;
    Map<Long, JSONObject> catalog = new LinkedHashMap<>();
    if (context instanceof StoreActivity)
      for (JSONObject item : Json.list(((StoreActivity) context).data(), "products")) catalog.put(item.optLong("id"), item);
    for (int i = 0; i < limit; i++) {
      ProductPoint point = points.get(i);
      LinearLayout product = row(context);
      product.setGravity(Gravity.TOP);
      JSONObject metadata = catalog.get(point.id);
      View thumbnail;
      if (metadata != null && !metadata.optString("image_url").trim().isEmpty()) {
        thumbnail = StoreImage.product(context, metadata);
      } else {
        LinearLayout holder = column(context);
        holder.setGravity(Gravity.CENTER);
        holder.setBackground(round(context, SURFACE_ALT, 12));
        holder.addView(AdminDesign.icon(context, "products", MUTED), new LinearLayout.LayoutParams(dp(context, 22), dp(context, 22)));
        thumbnail = holder;
      }
      product.addView(thumbnail, new LinearLayout.LayoutParams(dp(context, 48), dp(context, 48)));
      LinearLayout copy = column(context);
      add(copy, text(context, point.name, 13, true, INK));
      gap(copy, 4);
      add(copy, text(context, count(point.quantity) + (point.quantity == 1 ? " pack sold" : " packs sold"), 11, false, MUTED));
      gap(copy, 5);
      add(copy, text(context, "BDT " + amount(point.revenue), 13, true, INK));
      gap(copy, 8);
      double ratio = maximum.signum() == 0 ? 0 : point.revenue.divide(maximum, MathContext.DECIMAL64).doubleValue();
      add(copy, new Bar(context, ratio, FOREST));
      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
      cp.leftMargin = dp(context, 12);
      product.addView(copy, cp);
      add(card, product);
      if (i + 1 < limit) gap(card, 18);
    }
    if (points.size() > limit) {
      gap(card, 12);
      add(card, text(context, "Showing the top " + limit + " products. The CSV includes the report's full top-product list.", 12, false, MUTED));
    }
    return card;
  }

  private static LinearLayout chartCard(Context context, String heading, String description) {
    LinearLayout card = AdminDesign.panel(context);
    add(card, text(context, heading, 17, true, INK));
    gap(card, 5);
    add(card, text(context, description, 12, false, MUTED));
    gap(card, 14);
    return card;
  }

  private static View dayButton(Context context, boolean previous) {
    LinearLayout button = column(context);
    button.setGravity(Gravity.CENTER);
    button.setMinimumHeight(dp(context, 52));
    button.setBackground(outlined(context, SURFACE_SOLID, LINE, 12));
    button.setContentDescription(previous ? "Previous day" : "Next day");
    button.setFocusable(true);
    button.setClickable(true);
    View icon = AdminDesign.icon(context, "chevron", FOREST);
    if (previous) icon.setRotation(180);
    button.addView(icon, new LinearLayout.LayoutParams(dp(context, 18), dp(context, 18)));
    return button;
  }

  private static List<SalesPoint> salesPoints(JSONArray array) {
    List<SalesPoint> points = new ArrayList<>();
    if (array == null) return points;
    if (array.length() > 366) throw new IllegalArgumentException();
    Set<LocalDate> dates = new HashSet<>();
    try {
      for (int i = 0; i < array.length(); i++) {
        JSONObject item = array.optJSONObject(i);
        if (item == null) throw new IllegalArgumentException();
        LocalDate date = LocalDate.parse(item.optString("date"));
        if (!dates.add(date)) throw new IllegalArgumentException();
        long orders = item.has("orders") ? whole(item, "orders") : -1;
        points.add(new SalesPoint(date, moneyValue(item, "sales"), orders));
      }
      points.sort(Comparator.comparing(point -> point.date));
    } catch (RuntimeException invalid) { throw new IllegalArgumentException("Invalid daily sales data.", invalid); }
    return points;
  }

  private static BigDecimal moneyValue(JSONObject item, String key) {
    BigDecimal number = new BigDecimal(item.optString(key));
    double value = number.doubleValue();
    if (number.signum() < 0 || Double.isInfinite(value) || Double.isNaN(value)) throw new IllegalArgumentException();
    return number;
  }

  private static long whole(JSONObject item, String key) {
    long number = new BigDecimal(item.optString(key)).longValueExact();
    if (number < 0) throw new IllegalArgumentException();
    return number;
  }

  private static String amount(BigDecimal value) {
    NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
    format.setMinimumFractionDigits(2);
    format.setMaximumFractionDigits(2);
    return format.format(value);
  }

  private static String count(long value) {
    return NumberFormat.getIntegerInstance(Locale.US).format(value);
  }

  private static String statusLabel(String status) {
    if ("OUT_FOR_DELIVERY".equals(status)) return "Out for delivery";
    String value = status.toLowerCase(Locale.US).replace('_', ' ');
    return value.isEmpty() ? "Unknown" : Character.toUpperCase(value.charAt(0)) + value.substring(1);
  }

  private static String compact(double value) {
    if (value >= 1e15) return String.format(Locale.US, "%.1e", value);
    double divisor = value >= 1e12 ? 1e12 : value >= 1e9 ? 1e9 : value >= 1e6 ? 1e6 : value >= 1e3 ? 1e3 : 1;
    String suffix = value >= 1e12 ? "T" : value >= 1e9 ? "B" : value >= 1e6 ? "M" : value >= 1e3 ? "k" : "";
    NumberFormat format = NumberFormat.getNumberInstance(Locale.US);
    format.setMaximumFractionDigits(divisor == 1 ? 2 : 1);
    format.setGroupingUsed(false);
    return format.format(value / divisor) + suffix;
  }

  private static final class SalesPoint {
    final LocalDate date;
    final BigDecimal sales;
    final long orders;
    SalesPoint(LocalDate date, BigDecimal sales, long orders) {
      this.date = date; this.sales = sales; this.orders = orders;
    }
  }

  private static final class ProductPoint {
    final long id;
    final String name;
    final BigDecimal revenue;
    final long quantity;
    ProductPoint(long id, String name, BigDecimal revenue, long quantity) {
      this.id = id; this.name = name; this.revenue = revenue; this.quantity = quantity;
    }
  }

  private static int statusColor(String status) {
    switch (status) {
      case "NEW": return 0xFF3D88D5;
      case "CONFIRMED": return 0xFF7953BD;
      case "PACKING": return 0xFFC08A32;
      case "OUT_FOR_DELIVERY": return 0xFF23A58B;
      case "DELIVERED": return FOREST;
      case "CANCELLED": return DANGER;
      default: return MUTED;
    }
  }

  private static final class Donut extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF ring = new RectF();
    private final Map<String, Long> counts;
    private final long total;

    Donut(Context context, Map<String, Long> counts, long total) {
      super(context);
      this.counts = new LinkedHashMap<>(counts);
      this.total = total;
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeCap(Paint.Cap.BUTT);
      label.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
      label.setTextAlign(Paint.Align.CENTER);
      setContentDescription("Order status chart. " + count(total) + " total orders. Exact counts and percentages are listed below.");
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    @Override protected void onMeasure(int width, int height) {
      setMeasuredDimension(resolveSize(dp(getContext(), 260), width), resolveSize(dp(getContext(), 190), height));
    }

    @Override protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float diameter = Math.min(getWidth() - dp(getContext(), 12), getHeight() - dp(getContext(), 18));
      if (diameter < dp(getContext(), 60)) return;
      float thickness = Math.min(dp(getContext(), 24), diameter / 7f);
      float radius = (diameter - thickness) / 2;
      float cx = getWidth() / 2f, cy = getHeight() / 2f;
      ring.set(cx - radius, cy - radius, cx + radius, cy + radius);
      paint.setStrokeWidth(thickness);
      paint.setColor(SURFACE_ALT);
      canvas.drawArc(ring, -90, 360, false, paint);
      if (total > 0) {
        float angle = -90;
        for (Map.Entry<String, Long> entry : counts.entrySet()) {
          if (entry.getValue() == 0) continue;
          float sweep = (float) (entry.getValue() / (double) total * 360);
          paint.setColor(statusColor(entry.getKey()));
          canvas.drawArc(ring, angle, sweep, false, paint);
          angle += sweep;
        }
      }
      String number = count(total);
      label.setColor(INK);
      label.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 27, getResources().getDisplayMetrics()));
      float maxText = Math.max(dp(getContext(), 36), (radius - thickness / 2) * 1.65f);
      if (label.measureText(number) > maxText) label.setTextSize(label.getTextSize() * maxText / label.measureText(number));
      Paint.FontMetrics fm = label.getFontMetrics();
      canvas.drawText(number, cx, cy - (fm.ascent + fm.descent) / 2 - dp(getContext(), 9), label);
      label.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11, getResources().getDisplayMetrics()));
      label.setColor(MUTED);
      if (label.measureText("Total orders") > maxText) label.setTextSize(label.getTextSize() * maxText / label.measureText("Total orders"));
      canvas.drawText("Total orders", cx, cy + dp(getContext(), 22), label);
    }
  }

  /** Bars keep text in native TextViews so long names and large font sizes can wrap. */
  private static final class Bar extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private final float fraction;
    private final int color;
    Bar(Context context, double fraction, int color) {
      super(context);
      this.fraction = (float) Math.max(0, Math.min(1, fraction));
      this.color = color;
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onMeasure(int width, int height) {
      setMeasuredDimension(resolveSize(dp(getContext(), 240), width), resolveSize(dp(getContext(), 9), height));
    }
    @Override protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      float radius = getHeight() / 2f;
      bounds.set(0, 0, getWidth(), getHeight());
      paint.setColor(SURFACE_ALT);
      canvas.drawRoundRect(bounds, radius, radius, paint);
      if (fraction > 0) {
        bounds.right = getWidth() * fraction;
        paint.setColor(color);
        canvas.drawRoundRect(bounds, radius, radius, paint);
      }
    }
  }

  /** One bar per returned date; heights are actual daily delivered totals. */
  private static final class SalesPlot extends View {
    private final List<SalesPoint> points;
    private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bar = new RectF();
    private final RectF plot = new RectF();
    private final double ceiling;
    private final String summary;
    private final int touchSlop;
    private int selected;
    private IntConsumer listener;
    private float downX;
    private float downY;
    private boolean scrubbing;

    SalesPlot(Context context, List<SalesPoint> points, BigDecimal total) {
      super(context);
      this.points = points;
      this.selected = points.size() - 1;
      double maximum = 0;
      for (int i = 0; i < points.size(); i++) {
        double value = points.get(i).sales.doubleValue();
        if (value > maximum) { maximum = value; selected = i; }
      }
      ceiling = axisMaximum(maximum);
      summary = "Daily delivered sales bar chart, before returns. " + points.size() + " days. Total BDT " + amount(total) + ". ";
      touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
      label.setTextSize(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11, getResources().getDisplayMetrics()));
      label.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
      grid.setStrokeWidth(Math.max(1, dp(context, 1)));
      setFocusable(true);
      setClickable(true);
      setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
      updateDescription();
    }

    int selectedIndex() { return selected; }

    void onSelection(IntConsumer listener) {
      this.listener = listener;
      listener.accept(selected);
    }

    void select(int index) {
      int next = Math.max(0, Math.min(points.size() - 1, index));
      if (selected == next) return;
      selected = next;
      updateDescription();
      if (listener != null) listener.accept(selected);
      invalidate();
    }

    private void updateDescription() {
      SalesPoint point = points.get(selected);
      setContentDescription(summary + "Selected " + point.date.format(FULL_DATE) + ", BDT " + amount(point.sales)
          + (point.orders < 0 ? ". " : ", " + count(point.orders) + " orders. ")
          + "Use previous or next day controls to inspect the data.");
    }

    @Override protected void onMeasure(int width, int height) {
      Paint.FontMetrics metrics = label.getFontMetrics();
      int desired = dp(getContext(), 180) + Math.round((metrics.descent - metrics.ascent) * 2.4f);
      setMeasuredDimension(resolveSize(dp(getContext(), 300), width), resolveSize(desired, height));
    }

    @Override protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      Paint.FontMetrics metrics = label.getFontMetrics();
      float textHeight = metrics.descent - metrics.ascent;
      float widest = 0;
      for (int tick = 0; tick <= 4; tick++) widest = Math.max(widest, label.measureText(compact(ceiling * (tick / 4d))));
      plot.set(widest + dp(getContext(), 10), Math.max(dp(getContext(), 10), textHeight / 2 + dp(getContext(), 3)),
          getWidth() - dp(getContext(), 8), getHeight() - textHeight * 1.8f - dp(getContext(), 12));
      if (plot.width() < dp(getContext(), 28) || plot.height() < dp(getContext(), 28)) return;
      grid.setColor(LINE);
      label.setColor(MUTED);
      label.setTextAlign(Paint.Align.RIGHT);
      for (int tick = 0; tick <= 4; tick++) {
        float y = plot.bottom - plot.height() * tick / 4;
        canvas.drawLine(plot.left, y, plot.right, y, grid);
        canvas.drawText(compact(ceiling * (tick / 4d)), plot.left - dp(getContext(), 7),
            y - (metrics.ascent + metrics.descent) / 2, label);
      }

      double daySpan = points.size() == 1 ? 1 : points.get(points.size() - 1).date.toEpochDay() - points.get(0).date.toEpochDay() + 1;
      float slot = (float) (plot.width() / daySpan);
      float width = Math.min(dp(getContext(), 30), Math.max(.4f, slot * .72f));
      for (int i = 0; i < points.size(); i++) {
        if (points.get(i).sales.signum() == 0) continue;
        float x = x(i);
        bar.set(Math.max(plot.left, x - width / 2), y(i), Math.min(plot.right, x + width / 2), plot.bottom);
        fill.setColor(i == selected ? 0xFF258CD5 : (points.size() > 60 ? 0xFF8EBAD7 : SURFACE_ALT));
        float radius = Math.min(dp(getContext(), 5), width / 3);
        canvas.drawRoundRect(bar, radius, radius, fill);
      }
      if (points.get(selected).sales.signum() == 0) {
        fill.setColor(0xFF258CD5);
        canvas.drawCircle(x(selected), plot.bottom, dp(getContext(), 3), fill);
      }
      drawDates(canvas, getHeight() - dp(getContext(), 3) - metrics.descent);
    }

    private float x(int index) {
      if (points.size() == 1) return plot.centerX();
      long first = points.get(0).date.toEpochDay();
      long span = points.get(points.size() - 1).date.toEpochDay() - first + 1;
      return plot.left + (float) ((points.get(index).date.toEpochDay() - first + .5) / span) * plot.width();
    }

    private float y(int index) {
      return plot.bottom - (float) (points.get(index).sales.doubleValue() / ceiling) * plot.height();
    }

    private void drawDates(Canvas canvas, float baseline) {
      String first = points.get(0).date.format(SHORT_DATE);
      String last = points.get(points.size() - 1).date.format(SHORT_DATE);
      if (points.size() == 1 || label.measureText(first) + label.measureText(last) + dp(getContext(), 14) > plot.width()) {
        label.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(last, plot.centerX(), baseline, label);
        return;
      }
      label.setTextAlign(Paint.Align.LEFT);
      canvas.drawText(first, plot.left, baseline, label);
      label.setTextAlign(Paint.Align.RIGHT);
      canvas.drawText(last, plot.right, baseline, label);
      if (points.size() > 2) {
        int middle = points.size() / 2;
        String value = points.get(middle).date.format(SHORT_DATE);
        float half = label.measureText(value) / 2;
        float middleX = x(middle);
        if (plot.left + label.measureText(first) + dp(getContext(), 10) < middleX - half
            && middleX + half + dp(getContext(), 10) < plot.right - label.measureText(last)) {
          label.setTextAlign(Paint.Align.CENTER);
          canvas.drawText(value, middleX, baseline, label);
        }
      }
    }

    private void selectNearest(float touchX) {
      int nearest = selected;
      float distance = Float.MAX_VALUE;
      for (int i = 0; i < points.size(); i++) {
        float candidate = Math.abs(x(i) - touchX);
        if (candidate < distance) { distance = candidate; nearest = i; }
      }
      select(nearest);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
      switch (event.getActionMasked()) {
        case MotionEvent.ACTION_DOWN:
          downX = event.getX(); downY = event.getY(); scrubbing = false;
          selectNearest(downX);
          return true;
        case MotionEvent.ACTION_MOVE:
          float horizontal = Math.abs(event.getX() - downX);
          float vertical = Math.abs(event.getY() - downY);
          if (horizontal > touchSlop && horizontal > vertical) {
            scrubbing = true;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
          }
          if (scrubbing) selectNearest(event.getX());
          return true;
        case MotionEvent.ACTION_UP:
          selectNearest(event.getX());
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
          performClick();
          return true;
        case MotionEvent.ACTION_CANCEL:
          scrubbing = false;
          if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
          return true;
        default: return super.onTouchEvent(event);
      }
    }

    @Override public boolean performClick() {
      super.performClick();
      return true;
    }

    @Override public boolean onKeyDown(int code, KeyEvent event) {
      if (code == KeyEvent.KEYCODE_DPAD_LEFT && selected > 0) { select(selected - 1); return true; }
      if (code == KeyEvent.KEYCODE_DPAD_RIGHT && selected + 1 < points.size()) { select(selected + 1); return true; }
      return super.onKeyDown(code, event);
    }

    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
      super.onInitializeAccessibilityNodeInfo(info);
      info.setScrollable(points.size() > 1);
      if (selected > 0) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
          AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, "Previous day"));
      if (selected + 1 < points.size()) info.addAction(new AccessibilityNodeInfo.AccessibilityAction(
          AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, "Next day"));
    }

    @Override public boolean performAccessibilityAction(int action, Bundle arguments) {
      if (action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD && selected > 0) { select(selected - 1); return true; }
      if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD && selected + 1 < points.size()) { select(selected + 1); return true; }
      return super.performAccessibilityAction(action, arguments);
    }

    private static double axisMaximum(double maximum) {
      if (maximum <= 1) return 1;
      double magnitude = Math.pow(10, Math.floor(Math.log10(maximum)));
      for (double step : new double[] {1, 2, 4, 5, 10}) {
        double top = magnitude * step;
        if (!Double.isInfinite(top) && top >= maximum) return top;
      }
      return maximum;
    }
  }
}
