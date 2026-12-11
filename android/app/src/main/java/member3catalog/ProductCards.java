/*
 * @author Member 3
 */
package member3catalog;

import static member5core.Ui.*;

import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreImage;
import member5core.Ui;
import java.util.*;
import org.json.*;

/**
 * Frosted-glass product cards matching Reference Pages 1 & 2:
 * - Cover-Flow showcase cards
 * - Everyday 2-column cards & 4-per-row grid4 cards
 * - Buy Again 1-Tap & Recommended 4-per-row mini cards
 */
public final class ProductCards {
  private ProductCards() {}

  public static int quantity(ScreenHost h, long id) {
    return Json.find(h.data(), "cart", "product_id", id).optInt("quantity");
  }

  public static boolean favorite(ScreenHost h, long id) {
    JSONArray a = Json.array(h.data(), "wishlist");
    for (int i = 0; i < a.length(); i++) if (a.optLong(i) == id) return true;
    return false;
  }

  /** Page 2 style 2-column frosted product card with pastel category badge & inline [- 1 +] stepper. */
  public static View card(ScreenHost h, JSONObject p) {
    return buildCard(h, p, false);
  }

  /** Page 1 style elevated Cover-Flow showcase card (~216dp wide). */
  public static View coverFlowCard(ScreenHost h, JSONObject p) {
    return buildCard(h, p, true);
  }

  private static View buildCard(ScreenHost h, JSONObject p, boolean coverFlow) {
    Context c = h.activity();
    long id = p.optLong("id");
    int stockCount = p.optInt("stock");
    double price = p.optDouble("price"), old = p.optDouble("old_price", 0);

    LinearLayout card = Ui.card(c);
    card.setBackground(outlined(c, coverFlow ? SURFACE_SOLID : SURFACE, LINE, 20));
    card.setElevation(dp(c, coverFlow ? 6 : 3));
    card.setPadding(dp(c, 11), dp(c, 11), dp(c, 11), dp(c, 11));
    attachPressScale(card);

    FrameLayout media = new FrameLayout(c);
    media.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFF7F9F7, 15));
    media.setClipToOutline(true);
    media.addView(
        new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url")),
        new FrameLayout.LayoutParams(-1, -1));

    if (coverFlow) {
      String label =
          (stockCount > 0 && stockCount <= 10)
              ? "Only " + stockCount + " left!"
              : (old > price && old > 0)
                  ? Math.round((old - price) * 100 / old) + "% OFF"
                  : "";
      if (!label.isEmpty()) {
        TextView badge = text(c, label, 9, true, INK);
        badge.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        badge.setBackground(outlined(c, isDark() ? SURFACE : 0xF5FFFFFF, LINE, 12));
        badge.setElevation(dp(c, 2));
        FrameLayout.LayoutParams bp =
            new FrameLayout.LayoutParams(-2, -2, Gravity.START | Gravity.TOP);
        bp.setMargins(dp(c, 7), dp(c, 7), 0, 0);
        media.addView(badge, bp);
      }
    } else {
      TextView iconBadge = text(c, emojiFor(p), 12, false, INK);
      iconBadge.setGravity(Gravity.CENTER);
      iconBadge.setBackground(round(c, badgeTintFor(p), 9));
      FrameLayout.LayoutParams ibp =
          new FrameLayout.LayoutParams(dp(c, 28), dp(c, 28), Gravity.START | Gravity.TOP);
      ibp.setMargins(dp(c, 6), dp(c, 6), 0, 0);
      media.addView(iconBadge, ibp);
    }

    card.addView(media, new LinearLayout.LayoutParams(-1, dp(c, coverFlow ? 128 : 108)));

    gap(card, 9);
    String titleText = p.optString("name");
    String unitText = p.optString("unit", "");
    if (coverFlow && !unitText.isEmpty() && !titleText.toLowerCase(Locale.ROOT).contains(unitText.toLowerCase(Locale.ROOT))) {
      titleText = titleText + " " + unitText;
    }
    TextView name = text(c, titleText, coverFlow ? 14 : 13, true, INK);
    name.setMinLines(coverFlow ? 1 : 2);
    name.setMaxLines(coverFlow ? 1 : 2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    add(card, name);

    gap(card, 7);
    LinearLayout bottom = row(c);
    LinearLayout priceCol = row(c);
    priceCol.addView(text(c, money(price), coverFlow ? 16 : 14, true, INK));
    if (old > price) {
      TextView oldPrice = text(c, money(old), 11, false, MUTED);
      oldPrice.setPaintFlags(oldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
      LinearLayout.LayoutParams op = new LinearLayout.LayoutParams(-2, -2);
      op.leftMargin = dp(c, 5);
      priceCol.addView(oldPrice, op);
    }
    bottom.addView(priceCol, new LinearLayout.LayoutParams(0, -2, 1));

    int qty = quantity(h, id);
    if (qty > 0) {
      LinearLayout stepper = row(c);
      stepper.setBackground(round(c, isDark() ? FOREST : 0xFF63B995, 15));
      stepper.setPadding(dp(c, 6), dp(c, 3), dp(c, 6), dp(c, 3));

      TextView minus = text(c, "−", 14, true, WHITE);
      minus.setGravity(Gravity.CENTER);
      minus.setPadding(dp(c, 6), dp(c, 2), dp(c, 6), dp(c, 2));
      minus.setOnClickListener(
          v -> h.mutate("cart.set", Json.obj("product_id", id, "quantity", qty - 1)));

      TextView count = text(c, String.valueOf(qty), 12, true, WHITE);
      count.setGravity(Gravity.CENTER);
      count.setPadding(dp(c, 5), 0, dp(c, 5), 0);

      TextView plus = text(c, "+", 14, true, WHITE);
      plus.setGravity(Gravity.CENTER);
      plus.setPadding(dp(c, 6), dp(c, 2), dp(c, 6), dp(c, 2));
      plus.setEnabled(stockCount > qty);
      plus.setOnClickListener(
          v -> h.mutate("cart.set", Json.obj("product_id", id, "quantity", qty + 1)));

      stepper.addView(minus);
      stepper.addView(count);
      stepper.addView(plus);
      bottom.addView(stepper);
    } else if (coverFlow) {
      TextView addBtn = text(c, Lang.tr(c, "+ Add", "+ যোগ"), 12, true, WHITE);
      addBtn.setGravity(Gravity.CENTER);
      addBtn.setPadding(dp(c, 13), dp(c, 7), dp(c, 13), dp(c, 7));
      addBtn.setBackground(round(c, FOREST, 16));
      attachPressScale(addBtn);
      addBtn.setOnClickListener(
          v -> {
            if (stockCount > 0) h.mutate("cart.set", Json.obj("product_id", id, "quantity", 1));
          });
      bottom.addView(addBtn);
    } else {
      TextView addBtn = text(c, Lang.tr(c, "+ Add", "+ যোগ"), 12, true, FOREST);
      addBtn.setGravity(Gravity.CENTER);
      addBtn.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
      addBtn.setBackground(outlined(c, SURFACE_SOLID, LINE, 16));
      addBtn.setElevation(dp(c, 1));
      attachPressScale(addBtn);
      addBtn.setOnClickListener(
          v -> {
            if (stockCount > 0) h.mutate("cart.set", Json.obj("product_id", id, "quantity", 1));
          });
      bottom.addView(addBtn);
    }

    add(card, bottom);

    media.setOnClickListener(v -> h.showProduct(p));
    name.setOnClickListener(v -> h.showProduct(p));
    return card;
  }

  private static String emojiFor(JSONObject p) {
    String n = p.optString("name", "").toLowerCase(Locale.ROOT);
    if (n.contains("banana")) return "🍌";
    if (n.contains("bread") || n.contains("toast")) return "🍞";
    if (n.contains("tomato")) return "🍅";
    if (n.contains("chicken") || n.contains("meat") || n.contains("fish")) return "🍗";
    if (n.contains("milk") || n.contains("yogurt") || n.contains("dairy")) return "🥛";
    if (n.contains("egg")) return "🥚";
    if (n.contains("rice") || n.contains("atta")) return "🌾";
    if (n.contains("apple") || n.contains("fruit")) return "🍎";
    return "🥬";
  }

  private static int badgeTintFor(JSONObject p) {
    if (isDark()) return SURFACE;
    String n = p.optString("name", "").toLowerCase(Locale.ROOT);
    if (n.contains("banana") || n.contains("apple") || n.contains("vegetable")) return 0xFFD4F4DD;
    if (n.contains("bread") || n.contains("rice") || n.contains("egg")) return 0xFFFCE8C8;
    return 0xFFFFD9D9;
  }

  /** Compact Buy-Again 1-Tap mini card sized for 4 per row across screen width. */
  public static View buyAgainMiniCard(ScreenHost h, JSONObject p) {
    Context c = h.activity();
    long id = p.optLong("id");
    int stockCount = p.optInt("stock");
    int qty = quantity(h, id);
    double price = p.optDouble("price");

    int screenW = c.getResources().getDisplayMetrics().widthPixels;
    int cardW4 = (screenW - dp(c, 16) - dp(c, 18)) / 4;

    LinearLayout card = Ui.card(c);
    card.setLayoutParams(new LinearLayout.LayoutParams(cardW4, -2));
    card.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
    card.setGravity(Gravity.CENTER_HORIZONTAL);
    attachPressScale(card);

    StoreImage img = new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url"));
    img.setBackground(round(c, badgeTintFor(p), 10));
    img.setClipToOutline(true);
    card.addView(img, new LinearLayout.LayoutParams(-1, dp(c, 60)));

    gap(card, 4);
    TextView title = text(c, p.optString("name"), 10.5f, true, INK);
    title.setMinLines(2);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setGravity(Gravity.START);
    add(card, title);

    gap(card, 4);
    LinearLayout bottom = row(c);
    bottom.addView(
        text(c, money(price), 11f, true, INK),
        new LinearLayout.LayoutParams(0, -2, 1));

    TextView plus =
        text(c, qty > 0 ? String.valueOf(qty) : "+", 11.5f, true, qty > 0 ? WHITE : FOREST);
    plus.setGravity(Gravity.CENTER);
    plus.setBackground(qty > 0 ? round(c, FOREST, 11) : outlined(c, SURFACE_SOLID, LINE, 11));
    plus.setElevation(dp(c, 1));
    plus.setOnClickListener(
        v -> {
          if (stockCount > 0 || qty > 0) {
            h.mutate("cart.set", Json.obj("product_id", id, "quantity", qty + 1));
          }
        });
    bottom.addView(plus, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));

    add(card, bottom);
    img.setOnClickListener(v -> h.showProduct(p));
    title.setOnClickListener(v -> h.showProduct(p));
    return card;
  }

  /** Compact 4-per-row grid card helper. */
  public static View card4(ScreenHost h, JSONObject p) {
    Context c = h.activity();
    long id = p.optLong("id");
    int stockCount = p.optInt("stock");
    int qty = quantity(h, id);
    double price = p.optDouble("price"), old = p.optDouble("old_price", 0);

    int screenW = c.getResources().getDisplayMetrics().widthPixels;
    int cardW4 = (screenW - dp(c, 16) - dp(c, 18)) / 4;

    LinearLayout card = Ui.card(c);
    card.setLayoutParams(new LinearLayout.LayoutParams(cardW4, -2));
    card.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
    card.setGravity(Gravity.CENTER_HORIZONTAL);
    attachPressScale(card);

    FrameLayout media = new FrameLayout(c);
    media.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFF7F9F7, 12));
    media.setClipToOutline(true);
    media.addView(
        new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url")),
        new FrameLayout.LayoutParams(-1, -1));

    if (old > price) {
      int pct = (int) Math.round((old - price) / old * 100);
      TextView badge = text(c, pct + "%", 8.5f, true, WHITE);
      badge.setBackground(round(c, DANGER, 8));
      badge.setPadding(dp(c, 4), dp(c, 2), dp(c, 4), dp(c, 2));
      FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
      bp.setMargins(dp(c, 3), dp(c, 3), 0, 0);
      media.addView(badge, bp);
    }

    card.addView(media, new LinearLayout.LayoutParams(-1, dp(c, 64)));

    gap(card, 4);
    TextView title = text(c, p.optString("name"), 10.5f, true, INK);
    title.setMinLines(2);
    title.setMaxLines(2);
    title.setEllipsize(TextUtils.TruncateAt.END);
    title.setGravity(Gravity.START);
    add(card, title);

    gap(card, 4);
    LinearLayout bottom = row(c);
    bottom.addView(
        text(c, money(price), 11f, true, INK),
        new LinearLayout.LayoutParams(0, -2, 1));

    TextView plus =
        text(c, qty > 0 ? String.valueOf(qty) : "+", 11.5f, true, qty > 0 ? WHITE : FOREST);
    plus.setGravity(Gravity.CENTER);
    plus.setBackground(qty > 0 ? round(c, FOREST, 11) : outlined(c, SURFACE_SOLID, LINE, 11));
    plus.setElevation(dp(c, 1));
    plus.setOnClickListener(
        v -> {
          if (stockCount > 0 || qty > 0) {
            h.mutate("cart.set", Json.obj("product_id", id, "quantity", qty + 1));
          }
        });
    bottom.addView(plus, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));

    add(card, bottom);
    media.setOnClickListener(v -> h.showProduct(p));
    title.setOnClickListener(v -> h.showProduct(p));
    return card;
  }

  public static void grid(ScreenHost h, LinearLayout target, List<JSONObject> products) {
    Context c = h.activity();
    for (int i = 0; i < products.size(); i += 2) {
      LinearLayout row = row(c);
      row.setGravity(Gravity.TOP);
      for (int j = i; j < Math.min(i + 2, products.size()); j++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (j == i) lp.rightMargin = dp(c, 5);
        else lp.leftMargin = dp(c, 5);
        row.addView(card(h, products.get(j)), lp);
      }
      if (i + 1 == products.size())
        row.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
      add(target, row);
      gap(target, 10);
    }
  }

  public static void grid4(ScreenHost h, LinearLayout target, List<JSONObject> products) {
    Context c = h.activity();
    for (int i = 0; i < products.size(); i += 4) {
      LinearLayout row = row(c);
      row.setGravity(Gravity.TOP);
      for (int j = i; j < Math.min(i + 4, products.size()); j++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (j > i) lp.leftMargin = dp(c, 6);
        row.addView(card4(h, products.get(j)), lp);
      }
      for (int j = products.size() - i; j < 4; j++) {
        View empty = new View(c);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 0, 1);
        if (j > 0) lp.leftMargin = dp(c, 6);
        row.addView(empty, lp);
      }
      add(target, row);
      gap(target, 8);
    }
  }
}
