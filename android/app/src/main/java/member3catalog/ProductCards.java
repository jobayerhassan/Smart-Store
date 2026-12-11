/* @author Member 3 */
package member3catalog;

import static member5core.Ui.*;

import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreActivity;
import member5core.StoreImage;
import org.json.JSONArray;
import org.json.JSONObject;

/** Compact product cards use the existing server-backed cart and product detail flows. */
public final class ProductCards {
  private ProductCards() {}

  public static int quantity(ScreenHost h, long id) {
    return Math.max(0, Json.find(h.data(), "cart", "product_id", id).optInt("quantity"));
  }

  public static boolean favorite(ScreenHost h, long id) {
    JSONArray a = Json.array(h.data(), "wishlist");
    for (int i = 0; i < a.length(); i++) if (a.optLong(i) == id) return true;
    return false;
  }

  public static View card(ScreenHost h, JSONObject p) { return compactCard(h, p); }
  public static View coverFlowCard(ScreenHost h, JSONObject p) { return compactCard(h, p); }
  public static View card4(ScreenHost h, JSONObject p) { return compactCard(h, p); }

  /** A complete card with flexible height: photo, two-line name, pack, price and one clear action. */
  public static View compactCard(ScreenHost h, JSONObject p) {
    Context c = h.activity();
    LinearLayout card = column(c);
    card.setBackground(outlined(c, SURFACE_SOLID, LINE, 13));
    card.setPadding(dp(c, 7), dp(c, 7), dp(c, 7), dp(c, 7));
    card.setElevation(0);
    card.setTag("product_card_" + p.optLong("id"));

    FrameLayout media = new CompactMedia(c);
    media.setBackground(round(c, SURFACE_SOLID, 9));
    media.setClipToOutline(true);
    // Only the display clone suppresses the duplicate dark overlay. The disclosure
    // below remains visible; original product metadata and detail view stay intact.
    JSONObject photograph = Json.parse(p.toString());
    Json.put(photograph, "reference_photo", false);
    media.addView(StoreImage.product(c, photograph), new FrameLayout.LayoutParams(-1, -1));

    double price = p.optDouble("price", Double.NaN);
    double previous = p.optDouble("old_price", 0);
    boolean validPrice = Double.isFinite(price) && price > 0;
    boolean genuineReduction = validPrice && Double.isFinite(previous) && previous > price
        && price > 0 && !p.optBoolean("sample_price");
    long percent = genuineReduction ? Math.round((previous - price) * 100 / previous) : 0;
    if (percent > 0 && percent < 100) {
      TextView badge = text(c, percent + "%", 10, true, isDark() ? INK : FOREST);
      badge.setPadding(dp(c, 5), dp(c, 3), dp(c, 5), dp(c, 3));
      badge.setBackground(round(c, MINT, 6));
      badge.setContentDescription(percent + Lang.tr(c, " percent off", " শতাংশ ছাড়"));
      media.addView(badge, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START));
    }
    add(card, media);
    gap(card, 7);

    TextView name = text(c, productTitle(p), 12.5f, true, INK);
    name.setMinLines(2);
    name.setMaxLines(2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setLineSpacing(dp(c, 1), 1f);
    name.setContentDescription(p.optString("name"));
    add(card, name);
    gap(card, 3);
    String unit = p.optString("unit").trim();
    TextView pack = text(c, unit.isEmpty() ? Lang.tr(c, "Pack not specified", "প্যাক উল্লেখ নেই") : unit,
        10.5f, false, MUTED);
    pack.setMaxLines(2);
    pack.setEllipsize(TextUtils.TruncateAt.END);
    pack.setLineSpacing(dp(c, 1), 1f);
    add(card, pack);
    addDisclosures(c, card, p);

    // Equal-height rows put surplus room here, aligning bottom actions.
    card.addView(new View(c), new LinearLayout.LayoutParams(-1, 0, 1));
    gap(card, 7);
    TextView amount = text(c, validPrice ? money(price) : Lang.tr(c, "Unavailable", "পাওয়া যাচ্ছে না"),
        14, true, INK);
    amount.setMaxLines(1);
    amount.setAutoSizeTextTypeUniformWithConfiguration(11, 14, 1, TypedValue.COMPLEX_UNIT_SP);
    amount.setContentDescription(validPrice ? Lang.tr(c, "Price ", "মূল্য ") + money(price)
        : Lang.tr(c, "Price unavailable", "মূল্য পাওয়া যাচ্ছে না"));
    add(card, amount);
    if (genuineReduction) {
      TextView oldPrice = text(c, money(previous), 10, false, MUTED);
      oldPrice.setPaintFlags(oldPrice.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
      oldPrice.setMaxLines(1);
      oldPrice.setEllipsize(TextUtils.TruncateAt.END);
      gap(card, 2);
      add(card, oldPrice);
    }
    gap(card, 7);
    addCompactCartControl(h, card, p, validPrice);
    card.setFocusable(true);
    card.setContentDescription(p.optString("name") + ", " + unit
        + (validPrice ? ", " + money(price) : "") + Lang.tr(c, ". View details", ". বিস্তারিত দেখুন"));
    card.setOnClickListener(v -> h.showProduct(p));
    media.setOnClickListener(v -> h.showProduct(p));
    name.setOnClickListener(v -> h.showProduct(p));
    return card;
  }

  private static String productTitle(JSONObject p) {
    String title = p.optString("name").trim();
    if (title.isEmpty()) title = "Product #" + p.optLong("id");
    String unit = p.optString("unit").trim();
    if (!unit.isEmpty() && title.endsWith(" (" + unit + ")"))
      return title.substring(0, title.length() - unit.length() - 3);
    return title;
  }

  private static void addDisclosures(Context c, LinearLayout card, JSONObject p) {
    if (p.optBoolean("reference_photo")) {
      gap(card, 3);
      add(card, text(c, Lang.tr(c, "Reference photo", "নমুনা ছবি"), 9.5f, false, MUTED));
    }
    String review = p.optBoolean("sample_price")
        ? Lang.tr(c, "Price needs review", "মূল্য যাচাই বাকি") : "";
    if (p.optBoolean("sample_stock")) review = p.optBoolean("sample_price")
        ? Lang.tr(c, "Price & stock review", "মূল্য ও স্টক যাচাই বাকি")
        : Lang.tr(c, "Stock needs review", "স্টক যাচাই বাকি");
    if (!review.isEmpty()) {
      gap(card, 3);
      TextView note = text(c, review, 9.5f, false, MUTED);
      note.setLineSpacing(dp(c, 1), 1f);
      add(card, note);
    }
  }

  private static int available(JSONObject product) {
    return product.optBoolean("active", true) ? Math.max(0, Math.min(99, product.optInt("stock"))) : 0;
  }

  private static boolean awaitingReview(JSONObject product) {
    return product.optBoolean("sample_price") || product.optBoolean("sample_stock");
  }

  private static boolean confirmedForSale(JSONObject product) {
    double price = product.optDouble("price", Double.NaN);
    return !awaitingReview(product) && Double.isFinite(price) && price > 0;
  }

  private static JSONObject currentProduct(ScreenHost h, JSONObject original) {
    JSONObject current = Json.find(h.data(), "products", "id", original.optLong("id"));
    return current.length() > 0 ? current : original;
  }

  private static void addCompactCartControl(ScreenHost h, LinearLayout card, JSONObject p, boolean validPrice) {
    Context c = h.activity();
    long id = p.optLong("id");
    int count = quantity(h, id);
    boolean inCart = count > 0;
    boolean reviewPending = awaitingReview(p);
    boolean canAdd = id > 0 && validPrice && !reviewPending && available(p) > 0;
    String label = inCart ? count + Lang.tr(c, " in cart", "টি কার্টে")
        : reviewPending ? Lang.tr(c, "Awaiting review", "যাচাই বাকি")
        : canAdd ? Lang.tr(c, "+ Add", "+ যোগ")
        : Lang.tr(c, "Unavailable", "পাওয়া যাচ্ছে না");
    TextView action = text(c, label, 11.5f, true, inCart ? (isDark() ? INK : FOREST)
        : canAdd ? WHITE : MUTED);
    action.setGravity(Gravity.CENTER);
    action.setMinHeight(dp(c, 48));
    action.setPadding(dp(c, 3), dp(c, 8), dp(c, 3), dp(c, 8));
    action.setLineSpacing(dp(c, 1), 1f);
    action.setBackground(inCart ? outlined(c, MINT, LINE, 9)
        : canAdd ? round(c, FOREST, 9) : outlined(c, SURFACE_ALT, LINE, 9));
    action.setEnabled(inCart || canAdd);
    action.setFocusable(inCart || canAdd);
    action.setContentDescription(inCart
        ? p.optString("name") + ", " + count + Lang.tr(c, " in cart. Change quantity", "টি কার্টে। পরিমাণ বদলান")
        : (reviewPending ? Lang.tr(c, "Store confirming price/stock: ", "স্টোর মূল্য ও স্টক যাচাই করছে: ")
            : canAdd ? Lang.tr(c, "Add to cart: ", "কার্টে যোগ করুন: ")
            : Lang.tr(c, "Unavailable: ", "পাওয়া যাচ্ছে না: ")) + p.optString("name"));
    action.setOnClickListener(v -> {
      if (quantity(h, id) > 0) { showQuantitySheet(h, p); return; }
      JSONObject latest = currentProduct(h, p);
      double price = latest.optDouble("price", Double.NaN);
      if (awaitingReview(latest)) {
        h.toast(Lang.tr(c, "The store is confirming this product's price or stock. It cannot be added yet.",
            "স্টোর এই পণ্যের মূল্য বা স্টক যাচাই করছে। এখনো কার্টে যোগ করা যাবে না।"));
        return;
      }
      if (id <= 0 || available(latest) < 1 || !Double.isFinite(price) || price <= 0) {
        h.toast(Lang.tr(c, "This product is not available to add.", "এই পণ্যটি এখন যোগ করা যাবে না।"));
        return;
      }
      h.mutate("cart.set", Json.obj("product_id", id, "quantity", 1));
    });
    add(card, action);
  }

  /** Quantity changes remain drafts until Update cart succeeds through the existing mutation. */
  private static void showQuantitySheet(ScreenHost h, JSONObject p) {
    Context c = h.activity();
    if (!(h.activity() instanceof StoreActivity)) { h.showProduct(p); return; }
    StoreActivity a = (StoreActivity) h.activity();
    if (a.taskRunning()) return;
    long id = p.optLong("id");
    JSONObject latest = currentProduct(h, p);
    int maximum = confirmedForSale(latest) ? available(latest) : 0;
    int[] selected = {Math.min(99, quantity(h, id))};
    LinearLayout form = column(c);
    add(form, text(c, productTitle(p), 17, true, INK));
    gap(form, 5);
    add(form, text(c, p.optString("unit"), 13, false, MUTED));
    gap(form, 14);
    add(form, text(c, awaitingReview(latest)
        ? Lang.tr(c, "Store confirming price/stock. You can remove this item from your cart while it is being reviewed.",
            "স্টোর মূল্য ও স্টক যাচাই করছে। যাচাই চলাকালে পণ্যটি কার্ট থেকে সরিয়ে দিতে পারো।")
        : maximum > 0 ? Lang.tr(c, "Available quantity: ", "পাওয়া যাবে: ") + maximum
        : Lang.tr(c, "Currently unavailable. You can remove it from your cart.", "এখন পাওয়া যাচ্ছে না। কার্ট থেকে সরিয়ে দিতে পারো।"),
        13, false, MUTED));
    gap(form, 14);
    LinearLayout stepper = row(c);
    stepper.setBackground(outlined(c, SURFACE_ALT, LINE, 13));
    stepper.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
    TextView minus = quantityButton(c, "−", Lang.tr(c, "Decrease quantity", "পরিমাণ কমান"));
    TextView count = text(c, String.valueOf(selected[0]), 24, true, INK);
    count.setGravity(Gravity.CENTER);
    count.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    TextView plus = quantityButton(c, "+", Lang.tr(c, "Increase quantity", "পরিমাণ বাড়ান"));
    stepper.addView(minus, new LinearLayout.LayoutParams(dp(c, 52), dp(c, 52)));
    stepper.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
    stepper.addView(plus, new LinearLayout.LayoutParams(dp(c, 52), dp(c, 52)));
    add(form, stepper);
    Runnable paint = () -> {
      count.setText(String.valueOf(selected[0]));
      count.setContentDescription(selected[0] + Lang.tr(c, " packs selected", "টি প্যাক নির্বাচন করা হয়েছে"));
      minus.setEnabled(selected[0] > 0);
      plus.setEnabled(selected[0] < maximum);
      minus.setAlpha(minus.isEnabled() ? 1f : .35f);
      plus.setAlpha(plus.isEnabled() ? 1f : .35f);
    };
    minus.setOnClickListener(v -> { if (selected[0] > 0) selected[0]--; paint.run(); });
    plus.setOnClickListener(v -> { if (selected[0] < maximum) selected[0]++; paint.run(); });
    paint.run();
    gap(form, 10);
    TextView remove = link(c, Lang.tr(c, "Remove from cart", "কার্ট থেকে সরান"), () -> {
      selected[0] = 0; paint.run();
    });
    remove.setMinHeight(dp(c, 48));
    add(form, remove);
    add(form, text(c, Lang.tr(c, "Choose 0 to remove the item. Changes are saved when you update the cart.",
        "সরাতে ০ নির্বাচন করো। কার্ট আপডেট করলে পরিবর্তন সেভ হবে।"), 12, false, MUTED));
    a.showDialog(Lang.tr(c, "Cart quantity", "কার্টের পরিমাণ"), form,
        Lang.tr(c, "Update cart", "কার্ট আপডেট করুন"), () -> {
          JSONObject current = currentProduct(h, p);
          if (selected[0] > 0 && !confirmedForSale(current))
            throw new IllegalArgumentException(Lang.tr(c, "The store must confirm a positive price and available stock before this item can be purchased. You can remove it from your cart.",
                "কেনার আগে স্টোরকে সঠিক মূল্য ও স্টক নিশ্চিত করতে হবে। পণ্যটি কার্ট থেকে সরিয়ে দিতে পারো।"));
          if (selected[0] < 0 || selected[0] > available(current))
            throw new IllegalArgumentException(Lang.tr(c, "Choose a quantity within the available stock, or remove this item.",
                "স্টকে থাকা পরিমাণ নির্বাচন করো অথবা পণ্যটি সরিয়ে দাও।"));
          h.mutate("cart.set", Json.obj("product_id", id, "quantity", selected[0]));
        });
  }

  private static TextView quantityButton(Context c, String label, String description) {
    TextView button = text(c, label, 25, true, isDark() ? INK : FOREST);
    button.setGravity(Gravity.CENTER);
    button.setFocusable(true);
    button.setContentDescription(description);
    button.setBackground(outlined(c, SURFACE_SOLID, LINE, 11));
    return button;
  }

  /** Existing detail strips keep their explicit width and gain the same compact card. */
  public static View buyAgainMiniCard(ScreenHost h, JSONObject p) { return compactCard(h, p); }

  /** Three complete phone columns, measured against the actual containing view. */
  public static View compactGrid(ScreenHost h, List<JSONObject> products, int limit) {
    return new CompactProductGrid(h, products, limit);
  }

  public static int gridColumns(Context c) {
    int widthDp = c.getResources().getConfiguration().screenWidthDp;
    if (widthDp <= 0) widthDp = Math.round(c.getResources().getDisplayMetrics().widthPixels
        / c.getResources().getDisplayMetrics().density);
    return columnsForWidth(Math.max(1, widthDp - 32), c.getResources().getConfiguration().fontScale);
  }

  static int columnsForWidth(int availableDp, float fontScale) {
    if (availableDp < 180) return 1;
    if (availableDp < 276 || fontScale >= 1.4f) return 2;
    return 3;
  }

  public static void grid(ScreenHost h, LinearLayout target, List<JSONObject> products) {
    add(target, compactGrid(h, products, products.size()));
  }

  public static void grid4(ScreenHost h, LinearLayout target, List<JSONObject> products) {
    add(target, compactGrid(h, products, products.size()));
  }

  private static final class CompactMedia extends FrameLayout {
    CompactMedia(Context c) { super(c); }
    @Override protected void onMeasure(int widthSpec, int heightSpec) {
      int width = MeasureSpec.getSize(widthSpec);
      int desired = Math.max(dp(getContext(), 72), Math.min(dp(getContext(), 104), width));
      super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(resolveSize(desired, heightSpec), MeasureSpec.EXACTLY));
    }
  }
}
