/*
 * @author Member 5
 */
package member5core;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Small, resolution-independent illustrations; no network images are required. */
public final class ArtView extends View {
  private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final String kind;
  private final boolean icon;
  private int ink;

  public ArtView(Context context) {
    this(context, "leaf", true, Color.parseColor("#35835E"));
  }

  public ArtView(Context context, String kind, boolean icon, int ink) {
    super(context);
    this.kind = kind.toLowerCase(java.util.Locale.ROOT);
    this.icon = icon;
    this.ink = ink;
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  public void tint(int color) {
    ink = color;
    invalidate();
  }

  private void fill(Canvas c, int color, float l, float t, float r, float b, float radius) {
    p.setStyle(Paint.Style.FILL);
    p.setColor(color);
    c.drawRoundRect(new RectF(l, t, r, b), radius, radius, p);
  }

  private void oval(Canvas c, int color, float l, float t, float r, float b) {
    p.setStyle(Paint.Style.FILL);
    p.setColor(color);
    c.drawOval(new RectF(l, t, r, b), p);
  }

  private void line(Canvas c, float x, float y, float x2, float y2) {
    c.drawLine(x, y, x2, y2, p);
  }

  private void shape(Canvas c, int color, float... xy) {
    Path path = new Path();
    path.moveTo(xy[0], xy[1]);
    for (int i = 2; i < xy.length; i += 2) path.lineTo(xy[i], xy[i + 1]);
    path.close();
    p.setStyle(Paint.Style.FILL);
    p.setColor(color);
    c.drawPath(path, p);
  }

  private int color(String value) {
    return Color.parseColor(value);
  }

  @Override
  protected void onDraw(Canvas c) {
    super.onDraw(c);
    float scale = Math.min(getWidth(), getHeight()) / 100f;
    c.save();
    c.translate((getWidth() - scale * 100) / 2, (getHeight() - scale * 100) / 2);
    c.scale(scale, scale);
    if (icon) drawIcon(c);
    else drawProduct(c);
    c.restore();
  }

  private void drawIcon(Canvas c) {
    p.setColor(ink);
    p.setStyle(Paint.Style.STROKE);
    p.setStrokeWidth(6.5f);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    Path path = new Path();
    switch (kind) {
      case "search":
        c.drawCircle(43, 43, 25, p);
        line(c, 62, 62, 84, 84);
        break;
      case "scan":
        path.moveTo(18, 36);
        path.lineTo(18, 18);
        path.lineTo(36, 18);
        path.moveTo(64, 18);
        path.lineTo(82, 18);
        path.lineTo(82, 36);
        path.moveTo(82, 64);
        path.lineTo(82, 82);
        path.lineTo(64, 82);
        path.moveTo(36, 82);
        path.lineTo(18, 82);
        path.lineTo(18, 64);
        c.drawPath(path, p);
        line(c, 24, 50, 76, 50);
        break;
      case "clock":
        c.drawCircle(50, 50, 33, p);
        line(c, 50, 28, 50, 50);
        line(c, 50, 50, 66, 60);
        break;
      case "tag":
        path.moveTo(17, 49);
        path.lineTo(49, 17);
        path.lineTo(81, 17);
        path.lineTo(81, 49);
        path.lineTo(49, 81);
        path.close();
        c.drawPath(path, p);
        c.drawCircle(65, 33, 4, p);
        break;
      case "layers":
        path.moveTo(15, 36);
        path.lineTo(50, 18);
        path.lineTo(85, 36);
        path.lineTo(50, 54);
        path.close();
        c.drawPath(path, p);
        line(c, 15, 53, 50, 71);
        line(c, 50, 71, 85, 53);
        line(c, 15, 70, 50, 88);
        line(c, 50, 88, 85, 70);
        break;
      case "calendar":
        c.drawRoundRect(new RectF(19, 25, 81, 85), 8, 8, p);
        line(c, 19, 43, 81, 43);
        line(c, 35, 16, 35, 33);
        line(c, 65, 16, 65, 33);
        line(c, 33, 58, 47, 58);
        line(c, 33, 71, 64, 71);
        break;
      case "home":
        path.moveTo(17, 44);
        path.lineTo(50, 16);
        path.lineTo(83, 44);
        path.moveTo(24, 40);
        path.lineTo(24, 83);
        path.lineTo(42, 83);
        path.lineTo(42, 61);
        path.lineTo(60, 61);
        path.lineTo(60, 83);
        path.lineTo(77, 83);
        path.lineTo(77, 40);
        c.drawPath(path, p);
        break;
      case "shop":
        for (int x = 20; x < 70; x += 38)
          for (int y = 20; y < 70; y += 38)
            c.drawRoundRect(new RectF(x, y, x + 25, y + 25), 7, 7, p);
        break;
      case "cart":
        path.moveTo(12, 21);
        path.lineTo(24, 21);
        path.lineTo(34, 65);
        path.lineTo(75, 65);
        path.lineTo(86, 33);
        path.lineTo(28, 33);
        c.drawPath(path, p);
        c.drawCircle(39, 82, 4, p);
        c.drawCircle(73, 82, 4, p);
        break;
      case "profile":
        c.drawCircle(50, 32, 15, p);
        c.drawArc(new RectF(21, 52, 79, 102), 180, 180, false, p);
        break;
      case "heart":
        path.moveTo(50, 82);
        path.cubicTo(4, 53, 11, 22, 30, 22);
        path.cubicTo(41, 22, 46, 28, 50, 35);
        path.cubicTo(56, 22, 70, 17, 81, 25);
        path.cubicTo(105, 45, 70, 70, 50, 82);
        c.drawPath(path, p);
        break;
      case "orders":
        c.drawRoundRect(new RectF(23, 15, 77, 86), 7, 7, p);
        line(c, 36, 37, 64, 37);
        line(c, 36, 51, 64, 51);
        line(c, 36, 65, 56, 65);
        break;
      case "pantry":
        c.drawRoundRect(new RectF(22, 25, 78, 85), 8, 8, p);
        line(c, 25, 49, 75, 49);
        line(c, 32, 15, 68, 15);
        line(c, 39, 63, 60, 63);
        break;
      case "bell":
        path.moveTo(22, 69);
        path.lineTo(28, 61);
        path.lineTo(28, 41);
        path.cubicTo(28, 10, 73, 10, 73, 41);
        path.lineTo(73, 61);
        path.lineTo(81, 69);
        path.close();
        c.drawPath(path, p);
        c.drawArc(new RectF(39, 69, 62, 87), 0, 180, false, p);
        break;
      case "back":
        line(c, 70, 50, 25, 50);
        line(c, 25, 50, 47, 27);
        line(c, 25, 50, 47, 73);
        break;
      case "plus":
        line(c, 50, 23, 50, 77);
        line(c, 23, 50, 77, 50);
        break;
      case "wallet":
        c.drawRoundRect(new RectF(15, 28, 85, 76), 10, 10, p);
        c.drawRoundRect(new RectF(58, 41, 88, 64), 7, 7, p);
        c.drawCircle(68, 52, 2, p);
        break;
      case "assistant":
      case "support":
        c.drawArc(new RectF(18, 18, 82, 80), 190, 160, false, p);
        line(c, 19, 48, 19, 67);
        line(c, 81, 48, 81, 67);
        c.drawRoundRect(new RectF(12, 51, 27, 73), 6, 6, p);
        c.drawRoundRect(new RectF(73, 51, 88, 73), 6, 6, p);
        path.reset();
        path.moveTo(80, 72);
        path.cubicTo(76, 86, 65, 87, 57, 84);
        c.drawPath(path, p);
        c.drawCircle(53, 83, 3, p);
        break;
      case "location":
        c.drawCircle(50, 42, 12, p);
        path.moveTo(50, 86);
        path.cubicTo(29, 64, 23, 52, 23, 40);
        path.cubicTo(23, 21, 35, 12, 50, 12);
        path.cubicTo(65, 12, 77, 21, 77, 40);
        path.cubicTo(77, 52, 71, 64, 50, 86);
        c.drawPath(path, p);
        break;
      case "trash":
        line(c, 31, 29, 69, 29);
        line(c, 40, 20, 60, 20);
        path.moveTo(35, 34);
        path.lineTo(39, 82);
        path.lineTo(61, 82);
        path.lineTo(65, 34);
        c.drawPath(path, p);
        line(c, 46, 43, 46, 70);
        line(c, 55, 43, 55, 70);
        break;
      case "magic":
        // 4-point AI sparkle star
        path.moveTo(50, 14);
        path.quadTo(52, 48, 86, 50);
        path.quadTo(52, 52, 50, 86);
        path.quadTo(48, 52, 14, 50);
        path.quadTo(48, 48, 50, 14);
        path.close();
        c.drawPath(path, p);
        c.drawCircle(78, 22, 4, p);
        break;
      case "chat":
        // Globe / Language icon
        c.drawCircle(50, 50, 32, p);
        c.drawOval(new RectF(34, 18, 66, 82), p);
        line(c, 19, 50, 81, 50);
        line(c, 24, 34, 76, 34);
        line(c, 24, 66, 76, 66);
        break;
      case "discount":
        // Voucher / Ticket icon
        c.drawRoundRect(new RectF(16, 26, 84, 74), 10, 10, p);
        line(c, 38, 64, 62, 36);
        c.drawCircle(38, 40, 4, p);
        c.drawCircle(62, 60, 4, p);
        break;
      case "refresh":
        c.drawArc(new RectF(20, 20, 80, 80), 35, 245, false, p);
        line(c, 73, 20, 82, 36);
        line(c, 82, 36, 64, 37);
        break;
      case "settings":
        c.drawCircle(50, 50, 15, p);
        for (int i = 0; i < 8; i++) {
          double a = Math.toRadians(i * 45);
          float x1 = 50 + (float) Math.cos(a) * 26;
          float y1 = 50 + (float) Math.sin(a) * 26;
          float x2 = 50 + (float) Math.cos(a) * 36;
          float y2 = 50 + (float) Math.sin(a) * 36;
          line(c, x1, y1, x2, y2);
        }
        break;
      case "shield":
        path.moveTo(50, 13);
        path.lineTo(78, 24);
        path.lineTo(75, 55);
        path.cubicTo(70, 72, 59, 82, 50, 87);
        path.cubicTo(41, 82, 30, 72, 25, 55);
        path.lineTo(22, 24);
        path.close();
        c.drawPath(path, p);
        break;
      case "leaf":
      case "planner":
      case "eco":
        path.moveTo(25, 75);
        path.cubicTo(7, 30, 44, 11, 84, 17);
        path.cubicTo(87, 60, 72, 84, 25, 75);
        c.drawPath(path, p);
        line(c, 22, 83, 65, 39);
        line(c, 44, 62, 43, 43);
        break;
      default:
        c.drawCircle(50, 50, 30, p);
        line(c, 38, 50, 47, 61);
        line(c, 47, 61, 67, 38);
    }
  }

  private void drawProduct(Canvas c) {
    int green = color("#35835E"),
        dark = color("#175B42"),
        cream = color("#FFF7E5"),
        orange = color("#F4A451"),
        brown = color("#BD845B");
    oval(c, color("#170D3827"), 20, 82, 82, 91);
    if (kind.contains("banana")) {
      drawBananas(c);
    } else if (kind.contains("apple")) {
      drawApple(c);
    } else if (kind.contains("orange")) {
      oval(c, orange, 20, 31, 80, 86);
      oval(c, color("#FFC56B"), 26, 36, 52, 68);
      fill(c, brown, 47, 24, 52, 36, 2);
      leaf(c, green, 51, 29, 69, 18, 78, 25);
      oval(c, color("#D58731"), 58, 66, 61, 69);
      oval(c, color("#D58731"), 65, 58, 68, 61);
      oval(c, color("#D58731"), 62, 74, 65, 77);
    } else if (kind.contains("fish")) {
      drawFish(c);
    } else if (kind.contains("chicken")) {
      drawChicken(c);
    } else if (kind.contains("beef")) {
      drawBeef(c);
    } else if (kind.contains("rice") || kind.contains("lentil") || kind.contains("salt")) {
      drawGrainBag(c, kind.contains("lentil"), kind.contains("salt"));
    } else if (kind.contains("spinach")) {
      drawSpinach(c);
    } else if (kind.contains("dishwash")) {
      fill(c, dark, 41, 12, 60, 20, 3);
      fill(c, green, 43, 18, 58, 29, 3);
      Path bottle = new Path();
      bottle.moveTo(40, 28);
      bottle.cubicTo(39, 39, 24, 35, 24, 51);
      bottle.lineTo(27, 78);
      bottle.quadTo(28, 85, 36, 85);
      bottle.lineTo(68, 85);
      bottle.quadTo(76, 85, 76, 77);
      bottle.lineTo(76, 50);
      bottle.cubicTo(75, 38, 60, 39, 60, 28);
      bottle.close();
      paintPath(c, color("#91C4A3"), bottle);
      fill(c, cream, 26, 49, 74, 72, 5);
      leaf(c, green, 43, 65, 45, 49, 62, 55);
      oval(c, color("#BDE2CC"), 62, 34, 69, 41);
      fill(c, color("#70FFFFFF"), 31, 39, 36, 47, 3);
    } else if (kind.contains("spices")) {
      fill(c, color("#D99763"), 29, 26, 73, 83, 8);
      fill(c, color("#EAB176"), 33, 30, 68, 78, 5);
      fill(c, dark, 27, 17, 75, 29, 4);
      fill(c, cream, 29, 45, 73, 68, 2);
      shape(c, orange, 38, 61, 47, 49, 57, 57, 65, 61);
      fill(c, brown, 39, 65, 63, 67, 1);
    } else if (kind.contains("yogurt")) {
      shape(c, color("#E1EBDD"), 24, 33, 79, 33, 73, 79, 67, 84, 35, 84, 29, 79);
      shape(c, cream, 25, 34, 69, 34, 65, 82, 35, 82, 30, 77);
      fill(c, green, 27, 49, 75, 67, 1);
      oval(c, color("#F9F6EC"), 41, 50, 62, 67);
      oval(c, green, 23, 23, 80, 40);
      oval(c, color("#82AF88"), 28, 24, 74, 34);
    } else if (kind.contains("milk")) {
      fill(c, cream, 27, 29, 72, 82, 5);
      shape(c, green, 27, 29, 37, 15, 63, 15, 72, 29);
      shape(c, color("#D9EBE1"), 63, 15, 72, 29, 72, 82, 62, 82);
      fill(c, green, 27, 46, 63, 64, 0);
      oval(c, color("#FFFFFF"), 38, 48, 52, 61);
      fill(c, dark, 36, 14, 65, 18, 2);
    } else if (kind.contains("egg")) {
      fill(c, color("#D4B28A"), 17, 61, 84, 81, 6);
      oval(c, color("#EDD7B8"), 21, 35, 45, 71);
      oval(c, cream, 43, 27, 69, 70);
      oval(c, color("#E8CDA8"), 63, 43, 81, 74);
      fill(c, color("#BE976F"), 17, 70, 84, 83, 5);
    } else if (kind.contains("carrot")) {
      c.save();
      c.rotate(25, 50, 50);
      shape(c, orange, 33, 30, 67, 30, 51, 87);
      shape(c, green, 48, 31, 28, 12, 46, 16, 52, 4, 56, 20, 73, 14, 62, 34);
      p.setColor(color("#D67E32"));
      p.setStrokeWidth(3);
      line(c, 37, 44, 48, 44);
      line(c, 49, 58, 59, 58);
      c.restore();
    } else if (kind.contains("tomato")) {
      int fruit = color("#E87558");
      oval(c, fruit, 15, 35, 58, 81);
      oval(c, fruit, 47, 43, 88, 84);
      oval(c, color("#28FFFFFF"), 23, 43, 36, 67);
      shape(c, green, 35, 40, 21, 30, 37, 30, 40, 21, 45, 35, 55, 35, 45, 42);
      shape(c, green, 63, 47, 58, 34, 70, 41, 80, 35, 75, 47);
    } else if (kind.contains("bread")) {
      fill(c, brown, 20, 25, 79, 81, 18);
      fill(c, color("#EAC18A"), 26, 25, 72, 74, 15);
      fill(c, cream, 33, 34, 65, 68, 13);
      p.setColor(color("#D9B17A"));
      p.setStyle(Paint.Style.FILL);
      c.drawCircle(40, 47, 2, p);
      c.drawCircle(56, 54, 2, p);
      c.drawCircle(47, 61, 2, p);
    } else if (kind.contains("oil") || kind.contains("water")) {
      fill(c, dark, 42, 13, 61, 22, 3);
      fill(c, color("#E9BF51"), 38, 22, 65, 36, 7);
      fill(c, color("#F4D26D"), 28, 33, 76, 83, 12);
      fill(c, cream, 29, 46, 75, 70, 1);
      oval(c, green, 42, 49, 61, 67);
      fill(c, color("#60FFFFFF"), 34, 38, 40, 73, 3);
    } else if (kind.contains("potato")
        || kind.contains("onion")
        || kind.contains("ginger")
        || kind.contains("garlic")) {
      int base =
          kind.contains("onion")
              ? color("#CD8D94")
              : kind.contains("garlic") ? color("#E5D9BF") : brown;
      oval(c, base, 15, 40, 59, 80);
      oval(c, base, 43, 26, 84, 75);
      oval(c, color("#28FFFFFF"), 23, 47, 42, 61);
      p.setStyle(Paint.Style.FILL);
      p.setColor(color("#45FFFFFF"));
      c.drawCircle(58, 39, 3, p);
      c.drawCircle(70, 55, 2, p);
      shape(c, green, 59, 30, 52, 14, 62, 24, 71, 14, 67, 31);
    } else {
      fill(c, color("#E3C991"), 24, 20, 77, 83, 9);
      fill(c, color("#EDDAB0"), 27, 24, 71, 79, 6);
      fill(c, green, 27, 43, 71, 64, 0);
      fill(c, dark, 23, 19, 78, 26, 3);
      oval(c, cream, 43, 46, 58, 61);
      p.setStrokeWidth(2);
      p.setColor(color("#C1A267"));
      line(c, 36, 72, 62, 72);
      line(c, 38, 34, 59, 34);
    }
  }

  private void paintPath(Canvas c, int color, Path path) {
    p.setStyle(Paint.Style.FILL);
    p.setColor(color);
    c.drawPath(path, p);
  }

  private void strokePath(Canvas c, int color, float width, Path path) {
    p.setStyle(Paint.Style.STROKE);
    p.setColor(color);
    p.setStrokeWidth(width);
    p.setStrokeCap(Paint.Cap.ROUND);
    p.setStrokeJoin(Paint.Join.ROUND);
    c.drawPath(path, p);
  }

  private void leaf(
      Canvas c, int color, float x, float y, float tipX, float tipY, float endX, float endY) {
    Path path = new Path();
    path.moveTo(x, y);
    path.quadTo(x - 5, tipY - 5, tipX, tipY);
    path.quadTo(endX + 5, endY + 5, x, y);
    paintPath(c, color, path);
  }

  private void drawBananas(Canvas c) {
    Path back = new Path();
    back.moveTo(29, 25);
    back.cubicTo(23, 51, 45, 73, 78, 57);
    back.cubicTo(75, 88, 20, 89, 16, 52);
    back.quadTo(16, 35, 25, 23);
    back.close();
    paintPath(c, color("#E7B748"), back);
    Path front = new Path();
    front.moveTo(34, 25);
    front.cubicTo(27, 52, 53, 70, 83, 41);
    front.cubicTo(87, 68, 59, 87, 36, 73);
    front.cubicTo(19, 64, 20, 39, 29, 24);
    front.close();
    paintPath(c, color("#F6CC5F"), front);
    Path highlight = new Path();
    highlight.moveTo(32, 38);
    highlight.cubicTo(32, 62, 57, 72, 75, 54);
    strokePath(c, color("#FFE598"), 4, highlight);
    Path ridge = new Path();
    ridge.moveTo(20, 47);
    ridge.cubicTo(19, 66, 36, 81, 54, 77);
    strokePath(c, color("#CFA13A"), 2, ridge);
    shape(c, color("#658752"), 24, 24, 27, 14, 33, 15, 35, 27);
    fill(c, color("#776444"), 26, 12, 34, 17, 2);
    oval(c, color("#947441"), 79, 40, 85, 47);
  }

  private void drawApple(Canvas c) {
    Path apple = new Path();
    apple.moveTo(50, 33);
    apple.cubicTo(28, 18, 13, 37, 20, 59);
    apple.cubicTo(24, 75, 34, 88, 48, 82);
    apple.cubicTo(63, 90, 77, 74, 81, 55);
    apple.cubicTo(86, 35, 69, 20, 50, 33);
    apple.close();
    paintPath(c, color("#DE7056"), apple);
    Path side = new Path();
    side.moveTo(66, 30);
    side.cubicTo(92, 40, 75, 88, 54, 83);
    side.cubicTo(69, 70, 78, 45, 66, 30);
    paintPath(c, color("#CB5C47"), side);
    Path shine = new Path();
    shine.moveTo(31, 40);
    shine.quadTo(24, 50, 31, 63);
    strokePath(c, color("#F5A086"), 6, shine);
    Path stem = new Path();
    stem.moveTo(49, 34);
    stem.quadTo(47, 24, 53, 17);
    strokePath(c, color("#8D6547"), 4, stem);
    leaf(c, color("#47855C"), 53, 26, 67, 14, 76, 20);
  }

  private void drawFish(Canvas c) {
    oval(c, color("#E8EADD"), 12, 58, 87, 81);
    shape(c, color("#508879"), 69, 48, 91, 33, 88, 54, 93, 71, 69, 61);
    shape(c, color("#5A9484"), 43, 39, 55, 23, 64, 41);
    shape(c, color("#5A9484"), 47, 67, 63, 77, 62, 62);
    Path body = new Path();
    body.moveTo(12, 53);
    body.cubicTo(24, 26, 58, 27, 78, 53);
    body.cubicTo(58, 80, 26, 80, 12, 53);
    body.close();
    paintPath(c, color("#83ACA0"), body);
    Path belly = new Path();
    belly.moveTo(14, 56);
    belly.cubicTo(32, 63, 55, 65, 76, 54);
    belly.cubicTo(53, 81, 27, 76, 14, 56);
    paintPath(c, color("#CBDDD0"), belly);
    Path gill = new Path();
    gill.moveTo(32, 39);
    gill.quadTo(42, 52, 33, 66);
    strokePath(c, color("#507E71"), 2, gill);
    shape(c, color("#609383"), 44, 53, 59, 53, 49, 63);
    oval(c, color("#F9FAE9"), 22, 45, 30, 53);
    oval(c, color("#264D40"), 24, 47, 28, 51);
    Path scales = new Path();
    scales.moveTo(47, 41);
    scales.quadTo(52, 45, 47, 48);
    scales.moveTo(58, 42);
    scales.quadTo(63, 46, 58, 49);
    strokePath(c, color("#AAC9BA"), 2, scales);
  }

  private void drawChicken(Canvas c) {
    fill(c, color("#D5DED1"), 13, 35, 89, 84, 12);
    fill(c, color("#FFF7E8"), 17, 38, 85, 80, 10);
    c.save();
    c.rotate(-32, 48, 51);
    fill(c, color("#E5D3B3"), 44, 46, 53, 74, 4);
    oval(c, color("#F4E8D2"), 39, 66, 50, 78);
    oval(c, color("#F4E8D2"), 48, 67, 59, 79);
    Path thigh = new Path();
    thigh.moveTo(34, 31);
    thigh.cubicTo(45, 18, 66, 30, 63, 42);
    thigh.cubicTo(61, 49, 55, 50, 53, 60);
    thigh.lineTo(44, 60);
    thigh.cubicTo(42, 52, 26, 43, 34, 31);
    thigh.close();
    paintPath(c, color("#E5AF86"), thigh);
    oval(c, color("#F1C6A2"), 36, 29, 56, 44);
    c.restore();
    c.save();
    c.rotate(22, 69, 55);
    fill(c, color("#E9DABF"), 65, 55, 72, 75, 3);
    oval(c, color("#F3E6CF"), 61, 69, 71, 79);
    oval(c, color("#F3E6CF"), 68, 69, 77, 79);
    oval(c, color("#DEA379"), 54, 32, 80, 61);
    oval(c, color("#EDBB93"), 58, 34, 75, 52);
    c.restore();
    leaf(c, color("#7E9A5D"), 26, 73, 18, 60, 32, 58);
  }

  private void drawBeef(Canvas c) {
    fill(c, color("#D9DED1"), 13, 28, 88, 84, 12);
    fill(c, color("#FFF5E6"), 17, 32, 84, 80, 10);
    Path steak = new Path();
    steak.moveTo(30, 43);
    steak.cubicTo(39, 29, 68, 29, 76, 45);
    steak.cubicTo(84, 64, 70, 79, 53, 72);
    steak.cubicTo(43, 68, 25, 78, 23, 64);
    steak.quadTo(20, 54, 30, 43);
    steak.close();
    paintPath(c, color("#EDC3AD"), steak);
    Path meat = new Path();
    meat.moveTo(33, 46);
    meat.cubicTo(43, 34, 65, 34, 72, 47);
    meat.cubicTo(78, 62, 68, 73, 55, 67);
    meat.cubicTo(44, 62, 28, 71, 28, 62);
    meat.quadTo(26, 55, 33, 46);
    meat.close();
    paintPath(c, color("#BA6957"), meat);
    Path marble = new Path();
    marble.moveTo(49, 39);
    marble.cubicTo(43, 49, 58, 52, 52, 65);
    marble.moveTo(48, 51);
    marble.quadTo(39, 52, 34, 59);
    marble.moveTo(62, 42);
    marble.quadTo(70, 48, 67, 56);
    strokePath(c, color("#E7A992"), 2.5f, marble);
    oval(c, color("#F6E4CC"), 53, 51, 66, 64);
    oval(c, color("#D8BA98"), 57, 55, 62, 60);
  }

  private void drawGrainBag(Canvas c, boolean lentils, boolean salt) {
    int accent = color(lentils ? "#C77D4F" : salt ? "#649B9A" : "#4C815D");
    shape(c, color("#D6BE94"), 28, 19, 74, 19, 70, 31, 80, 79, 74, 86, 25, 86, 19, 79, 31, 31);
    shape(c, color("#F2E0BA"), 30, 22, 67, 22, 65, 33, 73, 80, 68, 83, 28, 83, 24, 77, 34, 33);
    fill(c, accent, 27, 17, 74, 24, 2);
    fill(c, accent, 25, 39, 74, 68, 3);
    oval(c, color("#FFF2D6"), 35, 41, 65, 66);
    if (lentils) {
      for (int row = 0; row < 3; row++) {
        for (int col = 0; col < 4; col++) {
          float x = 40 + col * 5 + (row % 2) * 2;
          float y = 46 + row * 5;
          oval(c, color((row + col) % 2 == 0 ? "#D79051" : "#E9AD68"), x, y, x + 4, y + 3);
        }
      }
    } else if (salt) {
      shape(c, color("#A3BFBB"), 40, 58, 48, 47, 59, 59);
      shape(c, color("#FFFFFF"), 47, 56, 54, 47, 62, 59);
    } else {
      Path stem = new Path();
      stem.moveTo(49, 62);
      stem.quadTo(47, 51, 51, 45);
      strokePath(c, color("#B99A51"), 1.8f, stem);
      for (int i = 0; i < 3; i++) {
        oval(c, color("#D9B863"), 42, 48 + i * 4, 48, 51 + i * 4);
        oval(c, color("#D9B863"), 50, 46 + i * 4, 56, 49 + i * 4);
      }
    }
    fill(c, color("#B9A378"), 37, 74, 63, 76, 1);
    fill(c, color("#D9C396"), 33, 29, 65, 31, 1);
  }

  private void drawSpinach(Canvas c) {
    Path stems = new Path();
    stems.moveTo(45, 84);
    stems.lineTo(32, 46);
    stems.moveTo(49, 83);
    stems.lineTo(50, 29);
    stems.moveTo(53, 83);
    stems.lineTo(72, 41);
    strokePath(c, color("#9AAC62"), 4, stems);
    leaf(c, color("#72975D"), 44, 66, 19, 30, 42, 26);
    leaf(c, color("#387A51"), 50, 65, 48, 14, 67, 24);
    leaf(c, color("#568C56"), 55, 69, 80, 29, 87, 46);
    leaf(c, color("#60975E"), 45, 75, 21, 50, 37, 44);
    Path veins = new Path();
    veins.moveTo(40, 60);
    veins.lineTo(29, 38);
    veins.moveTo(51, 60);
    veins.lineTo(52, 28);
    veins.moveTo(58, 63);
    veins.lineTo(76, 42);
    strokePath(c, color("#A0B776"), 1.6f, veins);
    fill(c, color("#D4BA7D"), 42, 76, 57, 80, 2);
  }
}
