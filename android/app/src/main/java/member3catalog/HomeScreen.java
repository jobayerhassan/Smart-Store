/*
 * @author Member 3
 */
package member3catalog;

import static member5core.Ui.*;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import member1backend.Json;
import member2account.EcoWalletScreen;
import member5core.ArtView;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreImage;
import java.util.*;
import org.json.*;

/**
 * 4-Per-Row Shwapno-style Layout Update:
 * - Recommended for you: Diverse top-rated items (4 per row).
 * - Weekday Flash Deals!: 4 deal cards per row.
 * - Everyday Essentials: ProductCards.grid4 for 4-per-row vertical grid.
 */
public final class HomeScreen {
  private static String selectedChip = "All";
  private static int shownCount = 12;

  private HomeScreen() {}

  public static View build(ScreenHost h) {
    Context c = h.activity();
    LinearLayout root = column(c);
    root.setClipChildren(false);
    root.setClipToPadding(false);
    root.setPadding(0, 0, 0, dp(c, 16));

    List<JSONObject> allProducts = Json.list(h.data(), "products");
    allProducts.removeIf(p -> !p.optBoolean("active", true));
    List<JSONObject> filtered = filterProducts(allProducts, selectedChip);
    if (filtered.isEmpty()) filtered = allProducts;

    LinearLayout everydayGridHolder = column(c);

    // 1. Compact Header ("Smart Store", "📍 YKSG 3 · ● Live", "Eco Wallet ৳50", Bell) - UNCHANGED
    View headerView = header(h);
    add(root, headerView);
    gap(root, 8);

    // 2. Frosted Search Bar + "Scan List 📷" Pill - UNCHANGED
    View searchView = searchBar(h);
    add(root, searchView);
    gap(root, 10);

    // 3. Full-width Banner Carousel - UNCHANGED
    int screenW = c.getResources().getDisplayMetrics().widthPixels;
    int totalSidePad = dp(c, 8) + root.getPaddingLeft();
    LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(screenW, -2);
    bLp.leftMargin = -totalSidePad;
    bLp.rightMargin = -totalSidePad;
    HomeBannerCarousel carousel = new HomeBannerCarousel(h);
    carousel.setClipChildren(false);
    carousel.setClipToPadding(false);
    root.addView(carousel, bLp);
    gap(root, 10);

    // 4. 5 Circular Quick Action Icons
    View quickActions = quickActionRow(h);
    add(root, quickActions);
    gap(root, 10);

    // 5. Dual "Smart Refill + Live Budget" Bar
    View refillBudgetBar = smartRefillBudgetBar(h);
    add(root, refillBudgetBar);
    gap(root, 12);

    // 6. Shwapno-Style 3-Row Horizontally Scrollable Favourite Categories
    View favCategories = favoriteCategoriesView(h);
    add(root, favCategories);
    gap(root, 12);

    // 7. Recommended for you 4-per-row Row (Diverse Items)
    View recsView = recommendedRow(h, allProducts);
    add(root, recsView);
    gap(root, 14);

    // 8. Weekday Flash Deals with Live Countdown (4 per row)
    View flashView = flashDealsSection(h, allProducts);
    add(root, flashView);
    gap(root, 14);

    // 9. Buy Again in 1-Tap + Smart Store Feature Cards
    View buyAgainUtility = buyAgainAndUtilitySection(h, allProducts);
    add(root, buyAgainUtility);
    gap(root, 14);

    // 10. Everyday Essentials 4-Per-Row Vertical Grid with category filter chips
    View chipsView = quickFilterChips(h, allProducts, everydayGridHolder);
    add(root, chipsView);
    gap(root, 10);

    add(
        root,
        sectionHeader(
            c,
            Lang.tr(c, "Everyday Essentials", "প্রতিদিনের প্রয়োজনীয় পণ্য"),
            Lang.tr(c, "See All ›", "সব দেখুন ›"),
            () -> h.browse("", "", "")));
    gap(root, 8);
    shownCount = 12;
    renderEverydayGrid(h, everydayGridHolder, filtered);
    add(root, everydayGridHolder);
    gap(root, 16);

    // 11. 4-Item Trust Footer
    add(root, trustFooter(c));

    // Staggered smooth entrance cascade animation
    animateCascade(root);
    return root;
  }

  private static View quickActionRow(ScreenHost h) {
    Context c = h.activity();
    LinearLayout row = row(c);
    row.setGravity(Gravity.CENTER);

    String[][] actions = {
      {"Offers", "discount", "#FFFFECEB", "#D9383A"},
      {"Expiring", "magic", "#FFF4DE", "#D97706"},
      {"Combos", "pantry", "#E2F6EC", "#1E8A5E"},
      {"Reorder", "refresh", "#E4F1FF", "#0288D1"},
      {"Brands", "orders", "#F1E8FF", "#7C3AED"}
    };

    for (String[] act : actions) {
      final String label = act[0];
      final String kind = act[1];
      int bgHex = Color.parseColor(act[2]);
      int tintHex = Color.parseColor(act[3]);

      LinearLayout item = column(c);
      item.setGravity(Gravity.CENTER);
      item.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
      attachPressScale(item);

      FrameLayout circle = new FrameLayout(c);
      circle.setBackground(round(c, bgHex, 24));
      ArtView art = new ArtView(c, kind, true, tintHex);
      circle.addView(art, new FrameLayout.LayoutParams(dp(c, 26), dp(c, 26), Gravity.CENTER));

      LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(c, 46), dp(c, 46));
      item.addView(circle, cp);

      gap(item, 4);
      TextView tv = text(c, label, 11, true, INK);
      tv.setSingleLine(true);
      tv.setGravity(Gravity.CENTER);
      item.addView(tv);

      item.setOnClickListener(v -> {
        switch (label) {
          case "Offers":
            h.browse("", "", "offers");
            break;
          case "Expiring":
          case "Combos":
            h.navigate("Planner");
            break;
          case "Reorder":
            h.navigate("Orders");
            break;
          case "Brands":
            h.browse("", "", "all-brands");
            break;
        }
      });

      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      row.addView(item, lp);
    }
    return row;
  }

  private static View smartRefillBudgetBar(ScreenHost h) {
    Context c = h.activity();
    LinearLayout card = card(c);
    card.setBackground(outlined(c, isDark() ? SURFACE : 0xD9E4F5EC, LINE, 16));
    card.setPadding(dp(c, 10), dp(c, 10), dp(c, 10), dp(c, 10));

    LinearLayout row = row(c);

    // Left: Smart Refill
    LinearLayout refill = column(c);
    refill.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
    refill.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFFFFFFF, 12));
    attachPressScale(refill);
    add(refill, text(c, "✨ Smart Refill", 11, true, FOREST));
    gap(refill, 2);
    add(refill, text(c, "Milk & Eggs · 1-Tap Add", 10.5f, false, INK));
    refill.setOnClickListener(v -> {
      List<JSONObject> products = Json.list(h.data(), "products");
      List<JSONObject> items = new ArrayList<>();
      for (JSONObject p : products) {
        if (!p.optBoolean("active", true) || p.optInt("stock", 0) <= 0) continue;
        String n = p.optString("name").toLowerCase(Locale.ROOT);
        if (n.contains("milk") || n.contains("egg")) {
          long pid = p.optLong("id");
          int current = Json.find(h.data(), "cart", "product_id", pid).optInt("quantity");
          int next = Math.min(Math.min(99, p.optInt("stock", 1)), current + 1);
          if (next > current) {
            items.add(Json.obj("product_id", pid, "quantity", next));
          }
          if (items.size() >= 2) break;
        }
      }
      h.addManyToCart(items, "Added Milk & Eggs to cart!", "");
    });
    LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, -2, 1);
    rLp.rightMargin = dp(c, 5);
    row.addView(refill, rLp);

    // Right: Budget
    LinearLayout budget = column(c);
    budget.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
    budget.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFFFFFFF, 12));
    attachPressScale(budget);

    double cartTotal = 0;
    JSONArray cart = Json.array(h.data(), "cart");
    for (int i = 0; i < cart.length(); i++) {
      JSONObject line = cart.optJSONObject(i);
      if (line != null) {
        long pid = line.optLong("product_id");
        int qty = line.optInt("quantity");
        JSONObject p = Json.find(h.data(), "products", "id", pid);
        if (p.length() > 0) {
          cartTotal += p.optDouble("price", 0) * qty;
        }
      }
    }
    double weeklyBudget = 1500.0;
    add(budget, text(c, "Live Budget", 11, true, GOLD));
    gap(budget, 2);
    add(budget, text(c, money(cartTotal) + " / " + money(weeklyBudget), 10.5f, true, INK));

    ProgressBar bar = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
    bar.setMax(100);
    int pct = (int) Math.min(100, (cartTotal / weeklyBudget) * 100);
    bar.setProgress(pct);
    LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, dp(c, 4));
    bp.topMargin = dp(c, 4);
    budget.addView(bar, bp);

    budget.setOnClickListener(v -> h.navigate("Planner"));
    LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, -2, 1);
    bLp.leftMargin = dp(c, 5);
    row.addView(budget, bLp);

    card.addView(row);
    return card;
  }

  private static View favoriteCategoriesView(ScreenHost h) {
    Context c = h.activity();
    LinearLayout container = column(c);

    add(
        container,
        sectionHeader(
            c,
            Lang.tr(c, "Favourite Categories", "পছন্দের ক্যাটাগরি"),
            Lang.tr(c, "See All ›", "সব দেখুন ›"),
            () -> h.navigate("Categories")));
    gap(container, 8);

    HorizontalScrollView scroll = new HorizontalScrollView(c);
    scroll.setHorizontalScrollBarEnabled(false);
    LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, -2);
    scroll.setLayoutParams(scrollLp);

    LinearLayout stack = column(c);
    LinearLayout.LayoutParams stackLp = new LinearLayout.LayoutParams(-2, -2);
    stack.setLayoutParams(stackLp);

    String[][][] rowsData = {
      {
        {"Eggs", "sub_dairy_eggs", "egg"},
        {"Cooking Oil", "sub_cooking_oil", "oil"},
        {"Spices", "sub_masala_mix", "spice"},
        {"Chicken", "sub_chicken_meat", "chicken"},
        {"Tea & Coffee", "sub_tea_coffee", "tea"}
      },
      {
        {"Fish & Meat", "sub_river_fish", "fish"},
        {"Rice & Dal", "sub_rice_dal", "rice"},
        {"Milk & Dairy", "sub_dairy_eggs", "dairy"},
        {"Beef & Mutton", "sub_chicken_meat", "beef"},
        {"Cleaning", "cat_cleaning", "cleaning"}
      },
      {
        {"Snacks", "cat_snacks", "snack"},
        {"Vegetables", "sub_vegetables", "vegetables"},
        {"Fruits", "sub_fruits", "fruit"},
        {"Baby Care", "cat_baby", "baby"},
        {"Stationery", "cat_stationery", "stationery"}
      }
    };

    for (int r = 0; r < rowsData.length; r++) {
      LinearLayout rowLayout = row(c);
      LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(-2, -2);
      rowLayout.setLayoutParams(rowLp);

      for (int i = 0; i < rowsData[r].length; i++) {
        String name = rowsData[r][i][0];
        String drawableKey = rowsData[r][i][1];
        String query = rowsData[r][i][2];

        LinearLayout card = row(c);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(outlined(c, isDark() ? SURFACE : 0xFFFFFFFF, LINE, 12));
        card.setPadding(dp(c, 4), dp(c, 4), dp(c, 8), dp(c, 4));
        attachPressScale(card);

        StoreImage img = new StoreImage(c, drawableKey, "");
        img.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFF2F8F5, 10));
        card.addView(img, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 40)));

        TextView tv = text(c, name, 11.5f, true, INK);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, -2, 1);
        tp.leftMargin = dp(c, 8);
        card.addView(tv, tp);

        card.setOnClickListener(v -> h.browse("", query, ""));

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(dp(c, 136), dp(c, 48));
        if (i < rowsData[r].length - 1) cardLp.rightMargin = dp(c, 8);
        rowLayout.addView(card, cardLp);
      }
      stack.addView(rowLayout);
      if (r < rowsData.length - 1) gap(stack, 8);
    }

    scroll.addView(stack, new HorizontalScrollView.LayoutParams(-2, -2));
    container.addView(scroll, scrollLp);
    return container;
  }

  private static View recommendedRow(ScreenHost h, List<JSONObject> products) {
    Context c = h.activity();
    LinearLayout container = column(c);

    add(
        container,
        sectionHeader(
            c,
            Lang.tr(c, "Recommended for you", "আপনার জন্য সুপারিশকৃত"),
            Lang.tr(c, "See All ›", "সব দেখুন ›"),
            () -> h.browse("", "", "")));
    gap(container, 8);

    List<JSONObject> sorted = new ArrayList<>(products);
    sorted.sort((a, b) -> Double.compare(b.optDouble("rating", 0), a.optDouble("rating", 0)));

    List<JSONObject> recs = new ArrayList<>();
    Set<String> seenSubcategories = new HashSet<>();
    for (JSONObject p : sorted) {
      String sub = p.optString("subcategory", "").trim().toLowerCase(Locale.ROOT);
      if (sub.isEmpty()) sub = p.optString("category", "").trim().toLowerCase(Locale.ROOT);
      if (!seenSubcategories.contains(sub)) {
        seenSubcategories.add(sub);
        recs.add(p);
      }
      if (recs.size() >= 8) break;
    }
    if (recs.size() < 8) {
      for (JSONObject p : sorted) {
        if (!recs.contains(p)) recs.add(p);
        if (recs.size() >= 8) break;
      }
    }

    ProductCards.grid4(h, container, recs);
    return container;
  }

  private static View flashDealsSection(ScreenHost h, List<JSONObject> allProducts) {
    Context c = h.activity();
    LinearLayout container = column(c);

    LinearLayout headerRow = row(c);
    headerRow.addView(text(c, Lang.tr(c, "Weekday Flash Deals!", "সপ্তাহের ফ্ল্যাশ ডিল!"), 16, true, INK), new LinearLayout.LayoutParams(0, -2, 1));

    TextView countdownBadge = text(c, "01 : 02 : 30 : 45", 11, true, WHITE);
    countdownBadge.setBackground(round(c, DANGER, 14));
    countdownBadge.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
    headerRow.addView(countdownBadge);

    Handler handler = new Handler(Looper.getMainLooper());
    final long[] endTime = {System.currentTimeMillis() + 3600000 * 24};
    Runnable timerRunnable = new Runnable() {
      @Override
      public void run() {
        long diff = Math.max(0, endTime[0] - System.currentTimeMillis());
        long hours = diff / (1000 * 60 * 60);
        long mins = (diff / (1000 * 60)) % 60;
        long secs = (diff / 1000) % 60;
        long millis = (diff / 10) % 100;
        countdownBadge.setText(String.format(Locale.ROOT, "%02d : %02d : %02d : %02d", hours, mins, secs, millis));
        handler.postDelayed(this, 100);
      }
    };
    countdownBadge.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
      @Override public void onViewAttachedToWindow(View v) { handler.post(timerRunnable); }
      @Override public void onViewDetachedFromWindow(View v) { handler.removeCallbacks(timerRunnable); }
    });

    container.addView(headerRow);
    gap(container, 8);

    LinearLayout cardStripContainer = column(c);
    updateFlashCardStrip(h, cardStripContainer, allProducts, "Cooking Oil");
    container.addView(cardStripContainer);

    return container;
  }

  private static void updateFlashCardStrip(ScreenHost h, LinearLayout stripHolder, List<JSONObject> allProducts, String tab) {
    stripHolder.removeAllViews();
    Context c = h.activity();
    LinearLayout stripRow = row(c);
    stripRow.setGravity(Gravity.TOP);

    List<JSONObject> flashItems = new ArrayList<>();
    for (JSONObject p : allProducts) {
      double price = p.optDouble("price", 0);
      double old = p.optDouble("old_price", 0);
      if (old > price) {
        String name = p.optString("name").toLowerCase(Locale.ROOT);
        String sub = p.optString("subcategory").toLowerCase(Locale.ROOT);
        if (tab.equals("Cooking Oil") && (name.contains("oil") || sub.contains("oil"))) flashItems.add(p);
        else if (tab.equals("Spices") && (name.contains("spice") || name.contains("masala") || sub.contains("spice"))) flashItems.add(p);
        else if (tab.equals("Fish & Meat") && (name.contains("fish") || name.contains("meat") || name.contains("chicken") || name.contains("beef"))) flashItems.add(p);
        else if (tab.equals("Rice & Dal") && (name.contains("rice") || name.contains("dal") || name.contains("lentil"))) flashItems.add(p);
        else if (tab.equals("All Offers")) flashItems.add(p);
      }
    }
    if (flashItems.isEmpty()) flashItems = allProducts.subList(0, Math.min(4, allProducts.size()));

    for (int i = 0; i < Math.min(4, flashItems.size()); i++) {
      JSONObject p = flashItems.get(i);
      long id = p.optLong("id");
      double price = p.optDouble("price", 0);
      double old = p.optDouble("old_price", 0);
      int pct = old > price && old > 0 ? (int) Math.round((old - price) / old * 100) : 0;

      int screenW = c.getResources().getDisplayMetrics().widthPixels;
      int cardW4 = (screenW - dp(c, 16) - dp(c, 18)) / 4;

      LinearLayout card = card(c);
      card.setLayoutParams(new LinearLayout.LayoutParams(cardW4, -2));
      card.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
      card.setGravity(Gravity.CENTER_HORIZONTAL);
      attachPressScale(card);

      FrameLayout media = new FrameLayout(c);
      media.setBackground(round(c, 0xFFF2F8F5, 12));
      StoreImage img = new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url"));
      media.addView(img, new FrameLayout.LayoutParams(-1, dp(c, 58)));

      if (pct > 0) {
        TextView badge = text(c, pct + "%", 8.5f, true, WHITE);
        badge.setBackground(round(c, DANGER, 8));
        badge.setPadding(dp(c, 4), dp(c, 2), dp(c, 4), dp(c, 2));
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        bp.setMargins(dp(c, 3), dp(c, 3), 0, 0);
        media.addView(badge, bp);
      }

      String unit = p.optString("unit", "1 pc");
      TextView packPill = text(c, unit, 8.5f, true, INK);
      packPill.setBackground(outlined(c, SURFACE, LINE, 8));
      packPill.setPadding(dp(c, 4), dp(c, 1), dp(c, 4), dp(c, 1));
      FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.START);
      pp.setMargins(dp(c, 3), 0, 0, dp(c, 3));
      media.addView(packPill, pp);

      card.addView(media, new LinearLayout.LayoutParams(-1, dp(c, 58)));
      gap(card, 4);

      TextView title = text(c, p.optString("name"), 10.5f, true, INK);
      title.setMinLines(2);
      title.setMaxLines(2);
      title.setEllipsize(TextUtils.TruncateAt.END);
      title.setGravity(Gravity.START);
      add(card, title);

      gap(card, 4);
      LinearLayout bottom = row(c);
      bottom.addView(text(c, money(price), 11f, true, INK), new LinearLayout.LayoutParams(0, -2, 1));

      TextView addBtn = text(c, "+", 11.5f, true, WHITE);
      addBtn.setGravity(Gravity.CENTER);
      addBtn.setBackground(round(c, FOREST, 11));
      addBtn.setOnClickListener(v -> h.mutate("cart.set", Json.obj("product_id", id, "quantity", 1)));
      bottom.addView(addBtn, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));

      add(card, bottom);

      media.setOnClickListener(v -> h.showProduct(p));
      title.setOnClickListener(v -> h.showProduct(p));

      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.leftMargin = dp(c, 6);
      stripRow.addView(card, lp);
    }
    for (int j = flashItems.size(); j < 4; j++) {
      View empty = new View(c);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, 0, 1);
      if (j > 0) lp.leftMargin = dp(c, 6);
      stripRow.addView(empty, lp);
    }

    stripHolder.addView(stripRow);
  }

  private static View buyAgainAndUtilitySection(ScreenHost h, List<JSONObject> allProducts) {
    Context c = h.activity();
    LinearLayout container = column(c);

    List<JSONObject> again = buyAgain(h);
    if (again.isEmpty() && !allProducts.isEmpty()) {
      again = allProducts.subList(0, Math.min(6, allProducts.size()));
    }
    if (!again.isEmpty()) {
      add(
          container,
          sectionHeader(
              c, Lang.tr(c, "↺  Buy Again in 1-Tap", "↺  ১-ট্যাপে আবার কিনুন"), Lang.tr(c, "See All ›", "সব দেখুন ›"), () -> h.browse("", "", "buy-again")));
      gap(container, 8);
      add(container, buyAgainRow(h, again));
      gap(container, 12);
    }

    View utilView = utilityRow(h);
    container.addView(utilView);

    return container;
  }

  private static View utilityRow(ScreenHost h) {
    Context c = h.activity();
    LinearLayout row = row(c);

    LinearLayout planner = card(c);
    planner.setBackground(outlined(c, isDark() ? SURFACE : 0xD9E4F5EC, LINE, 18));
    planner.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    attachPressScale(planner);
    LinearLayout pTop = row(c);
    pTop.addView(text(c, "🍱", 18, false, INK), new LinearLayout.LayoutParams(0, -2, 1));
    pTop.addView(text(c, "🥗", 18, false, INK));
    add(planner, pTop);
    gap(planner, 6);
    add(planner, text(c, "Smart Meal\nPlanner", 14, true, INK));
    gap(planner, 4);
    add(planner, text(c, "Auto-build weekly list ›", 11, true, FOREST));
    planner.setOnClickListener(v -> h.navigate("Planner"));
    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1);
    lp1.rightMargin = dp(c, 5);
    row.addView(planner, lp1);

    LinearLayout eco = card(c);
    eco.setBackground(outlined(c, isDark() ? SURFACE : 0xD9E4F5EC, LINE, 18));
    eco.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    attachPressScale(eco);
    LinearLayout eTop = row(c);
    eTop.addView(text(c, "🫙", 18, false, INK), new LinearLayout.LayoutParams(0, -2, 1));
    eTop.addView(text(c, "📦", 18, false, INK));
    add(eco, eTop);
    gap(eco, 6);
    add(eco, text(c, "Eco Container ·\n+৳50 Cashback", 14, true, INK));
    gap(eco, 4);
    add(eco, text(c, "Issued → Returned", 11, true, FOREST));
    eco.setOnClickListener(v -> h.navigate("EcoWallet"));
    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1);
    lp2.leftMargin = dp(c, 5);
    row.addView(eco, lp2);

    return row;
  }

  public static List<JSONObject> buyAgain(ScreenHost h) {
    if ("ADMIN".equals(Json.object(h.data(), "profile").optString("role")))
      return Collections.emptyList();
    LinkedHashMap<Long, JSONObject> unique = new LinkedHashMap<>();
    List<JSONObject> orders = Json.list(h.data(), "orders");
    orders.sort((a, b) -> b.optString("created_at").compareTo(a.optString("created_at")));
    for (JSONObject order : orders) {
      if (!"DELIVERED".equals(order.optString("status"))) continue;
      JSONArray items = order.optJSONArray("items");
      if (items == null) continue;
      for (int i = 0; i < items.length(); i++) {
        JSONObject line = items.optJSONObject(i);
        if (line == null) continue;
        long id = line.optLong("product_id");
        JSONObject p = Json.find(h.data(), "products", "id", id);
        if (p.length() > 0 && p.optBoolean("active", true) && p.optInt("stock", 0) > 0)
          unique.putIfAbsent(id, p);
      }
    }
    return new ArrayList<>(unique.values());
  }

  private static View buyAgainRow(ScreenHost h, List<JSONObject> products) {
    Context c = h.activity();
    LinearLayout row = row(c);
    row.setGravity(Gravity.TOP);
    row.setTag("home_buy_again");

    List<JSONObject> sub = new ArrayList<>(products);
    for (int i = 0; i < Math.min(4, sub.size()); i++) {
      View card = ProductCards.buyAgainMiniCard(h, sub.get(i));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.leftMargin = dp(c, 6);
      row.addView(card, lp);
    }
    return row;
  }

  private static View trustFooter(Context c) {
    LinearLayout row = row(c);
    row.setGravity(Gravity.CENTER);
    String[] items = {"🚚 45m Delivery", "🔍 Fresh Check", "🌿 Eco Pay", "💳 Easy Pay"};
    for (String item : items) {
      TextView tv = text(c, item, 10.5f, true, MUTED);
      tv.setGravity(Gravity.CENTER);
      tv.setPadding(dp(c, 6), dp(c, 8), dp(c, 6), dp(c, 8));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      row.addView(tv, lp);
    }
    return row;
  }

  private static void animateCascade(LinearLayout root) {
    int count = root.getChildCount();
    long delay = 0;
    for (int i = 0; i < count; i++) {
      View child = root.getChildAt(i);
      if (child.getLayoutParams() != null && child.getLayoutParams().height <= 20) continue;
      child.setAlpha(0f);
      child.setTranslationY(dp(root.getContext(), 14));
      child
          .animate()
          .alpha(1f)
          .translationY(0f)
          .setStartDelay(delay)
          .setDuration(240)
          .setInterpolator(new DecelerateInterpolator())
          .start();
      delay += 35;
    }
  }

  private static View header(ScreenHost h) {
    Context c = h.activity();
    LinearLayout top = row(c);

    LinearLayout left = column(c);
    left.setBackground(null);
    add(left, text(c, "Smart Store", 21, true, INK));
    gap(left, 2);

    LinearLayout subRow = row(c);
    TextView address = text(c, "📍 " + deliveryLabel(h.data()) + " · ", 11, false, MUTED);
    address.setSingleLine(true);
    address.setEllipsize(TextUtils.TruncateAt.END);
    subRow.addView(address);

    TextView liveDot = text(c, "●", 10, true, FOREST);
    TextView liveText = text(c, " Live", 11, true, FOREST);
    subRow.addView(liveDot);
    subRow.addView(liveText);

    ValueAnimator pulse = ValueAnimator.ofFloat(1f, 0.35f);
    pulse.setDuration(900);
    pulse.setRepeatCount(ValueAnimator.INFINITE);
    pulse.setRepeatMode(ValueAnimator.REVERSE);
    pulse.addUpdateListener(
        anim -> {
          float v = (float) anim.getAnimatedValue();
          liveDot.setAlpha(v);
        });
    liveDot.addOnAttachStateChangeListener(
        new View.OnAttachStateChangeListener() {
          @Override public void onViewAttachedToWindow(View v) { pulse.start(); }
          @Override public void onViewDetachedFromWindow(View v) { pulse.cancel(); }
        });

    add(left, subRow);
    left.setOnClickListener(v -> h.navigate("Addresses"));
    top.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

    LinearLayout walletPill = column(c);
    walletPill.setGravity(Gravity.CENTER);
    walletPill.setBackground(outlined(c, SURFACE_SOLID, LINE, 16));
    walletPill.setElevation(dp(c, 3));
    walletPill.setPadding(dp(c, 13), dp(c, 6), dp(c, 13), dp(c, 6));
    add(walletPill, text(c, "Eco Wallet", 10, false, INK));
    TextView bal = text(c, money(EcoWalletScreen.getWalletBalance(c)), 13, true, FOREST);
    bal.setGravity(Gravity.CENTER);
    add(walletPill, bal);
    attachPressScale(walletPill);
    walletPill.setOnClickListener(v -> h.navigate("EcoWallet"));
    LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(-2, -2);
    wp.rightMargin = dp(c, 8);
    top.addView(walletPill, wp);

    FrameLayout bell = new FrameLayout(c);
    bell.setBackground(outlined(c, SURFACE, LINE, 20));
    ArtView bellIcon = new ArtView(c, "bell", true, INK);
    bell.addView(bellIcon, new FrameLayout.LayoutParams(dp(c, 21), dp(c, 21), Gravity.CENTER));
    int count = notificationCount(h.data());
    if (count > 0) {
      TextView badge = text(c, count > 9 ? "9+" : String.valueOf(count), 9, true, WHITE);
      badge.setGravity(Gravity.CENTER);
      badge.setBackground(round(c, DANGER, 10));
      FrameLayout.LayoutParams bp =
          new FrameLayout.LayoutParams(dp(c, 16), dp(c, 16), Gravity.TOP | Gravity.END);
      bell.addView(badge, bp);
    }
    bell.setTag("home_notifications");
    bell.setContentDescription("Notifications" + (count > 0 ? ", " + count + " updates" : ""));
    attachPressScale(bell);
    bell.setOnClickListener(v -> h.navigate("Notifications"));
    top.addView(bell, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));

    return top;
  }

  private static View searchBar(ScreenHost h) {
    Context c = h.activity();
    LinearLayout search = row(c);
    search.setBackground(outlined(c, SURFACE_SOLID, LINE, 18));
    search.setElevation(dp(c, 3));
    search.setPadding(dp(c, 6), dp(c, 5), dp(c, 6), dp(c, 5));

    EditText query = new EditText(c);
    query.setHint(Lang.tr(c, "Search items or scan…", "পণ্য খুঁজুন বা স্ক্যান করুন…"));
    query.setTextSize(13);
    query.setTextColor(INK);
    query.setHintTextColor(MUTED);
    query.setBackground(null);
    query.setSingleLine(true);
    query.setPadding(dp(c, 10), dp(c, 8), dp(c, 8), dp(c, 8));
    query.setTag("home_search");
    query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    query.setOnEditorActionListener(
        (v, action, event) -> {
          if (action == EditorInfo.IME_ACTION_SEARCH) {
            h.browse("", query.getText().toString(), "");
            return true;
          }
          return false;
        });
    search.addView(query, new LinearLayout.LayoutParams(0, dp(c, 40), 1));

    TextView scan =
        text(c, Lang.tr(c, "Scan List  📷", "স্ক্যান লিস্ট  📷"), 12, true, isDark() ? WHITE : INK);
    scan.setTag("home_scan_list");
    scan.setGravity(Gravity.CENTER);
    scan.setPadding(dp(c, 12), dp(c, 8), dp(c, 12), dp(c, 8));
    scan.setBackground(round(c, isDark() ? FOREST : 0xFFEDEFF3, 13));
    scan.setClickable(true);
    scan.setFocusable(true);
    attachPressScale(scan);
    scan.setOnClickListener(v -> h.navigate("ShoppingList"));
    search.addView(scan, new LinearLayout.LayoutParams(-2, dp(c, 36)));
    return search;
  }

  private static View quickFilterChips(
      ScreenHost h,
      List<JSONObject> allProducts,
      LinearLayout everydayGridHolder) {
    Context c = h.activity();
    HorizontalScrollView scroll = new HorizontalScrollView(c);
    scroll.setHorizontalScrollBarEnabled(false);
    LinearLayout row = row(c);

    String[][] chips = {
      {"All", Lang.tr(c, "All", "সব")},
      {"Offers", Lang.tr(c, "🔥 Offers", "🔥 অফার")},
      {"Cooking", Lang.tr(c, "🍳 Cooking", "🍳 রান্নার জিনিস")},
      {"Fruits & Veg", Lang.tr(c, "🥬 Fruits & Veg", "🥬 ফল ও শাকসবজি")},
      {"Fish & Meat", Lang.tr(c, "🐟 Fish & Meat", "🐟 মাছ ও মাংস")},
      {"Dairy & Eggs", Lang.tr(c, "🥛 Dairy & Eggs", "🥛 ডেইরি ও ডিম")}
    };

    List<TextView> views = new ArrayList<>();
    for (String[] item : chips) {
      final String key = item[0];
      final String label = item[1];
      boolean active = key.equals(selectedChip);
      TextView chip = text(c, label, 12, true, active ? WHITE : INK);
      chip.setSingleLine(true);
      chip.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
      chip.setBackground(active ? round(c, FOREST, 20) : outlined(c, SURFACE_SOLID, LINE, 20));
      chip.setElevation(dp(c, active ? 3 : 1));
      attachPressScale(chip);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      lp.rightMargin = dp(c, 8);
      views.add(chip);

      chip.setOnClickListener(
          v -> {
            selectedChip = key;
            for (int i = 0; i < views.size(); i++) {
              boolean isAct = chips[i][0].equals(selectedChip);
              TextView tv = views.get(i);
              tv.setTextColor(isAct ? WHITE : INK);
              tv.setBackground(
                  isAct ? round(c, FOREST, 20) : outlined(c, SURFACE_SOLID, LINE, 20));
              tv.setElevation(dp(c, isAct ? 3 : 1));
            }
            List<JSONObject> next = filterProducts(allProducts, selectedChip);
            if (next.isEmpty()) next = allProducts;
            final List<JSONObject> targetList = next;
            shownCount = 12;

            everydayGridHolder
                .animate()
                .alpha(0f)
                .setDuration(70)
                .withEndAction(
                    () -> {
                      renderEverydayGrid(h, everydayGridHolder, targetList);
                      everydayGridHolder.animate().alpha(1f).setDuration(70).start();
                    })
                .start();
          });
      row.addView(chip, lp);
    }

    scroll.addView(row);
    return scroll;
  }

  private static List<JSONObject> filterProducts(List<JSONObject> all, String chip) {
    List<JSONObject> out = new ArrayList<>();
    for (JSONObject p : all) {
      String text =
          (p.optString("name") + " " + p.optString("category") + " " + p.optString("subcategory") + " " + p.optString("department"))
              .toLowerCase(Locale.ROOT);
      if ("All".equals(chip)) {
        out.add(p);
      } else if ("Offers".equals(chip)) {
        if (p.optDouble("old_price", 0) > p.optDouble("price")) out.add(p);
      } else if ("Cooking".equals(chip)) {
        if (text.contains("spices_oil")
            || text.contains("oil")
            || text.contains("spice")
            || text.contains("masala")
            || text.contains("rice")
            || text.contains("salt")
            || text.contains("lentil")
            || text.contains("dal")
            || text.contains("sugar")
            || text.contains("atta")
            || text.contains("flour")) out.add(p);
      } else if ("Fruits & Veg".equals(chip)) {
        if (text.contains("fruit")
            || text.contains("veg")
            || text.contains("banana")
            || text.contains("apple")
            || text.contains("tomato")
            || text.contains("potato")
            || text.contains("onion")
            || text.contains("spinach")) out.add(p);
      } else if ("Fish & Meat".equals(chip)) {
        if (text.contains("fish_meat")
            || text.contains("fish")
            || text.contains("meat")
            || text.contains("chicken")
            || text.contains("beef")
            || text.contains("mutton")) out.add(p);
      } else if ("Dairy & Eggs".equals(chip)) {
        if (text.contains("dairy")
            || text.contains("milk")
            || text.contains("egg")
            || text.contains("yogurt")
            || text.contains("butter")
            || text.contains("cheese")) out.add(p);
      }
    }

    out.sort((a, b) -> {
      int salesA = a.optInt("sales", 0);
      int salesB = b.optInt("sales", 0);
      if (salesA != salesB) return Integer.compare(salesB, salesA);

      double ratingA = a.optDouble("rating", 0.0);
      double ratingB = b.optDouble("rating", 0.0);
      if (Double.compare(ratingA, ratingB) != 0) return Double.compare(ratingB, ratingA);

      double discA = Math.max(0, a.optDouble("old_price", a.optDouble("price")) - a.optDouble("price"));
      double discB = Math.max(0, b.optDouble("old_price", b.optDouble("price")) - b.optDouble("price"));
      return Double.compare(discB, discA);
    });

    return out;
  }

  private static void renderEverydayGrid(
      ScreenHost h, LinearLayout holder, List<JSONObject> products) {
    holder.removeAllViews();
    Context c = h.activity();
    if (products.isEmpty()) {
      add(
          holder,
          text(
              c,
              Lang.tr(c, "No products found in this category.", "এই ক্যাটাগরিতে কোনো পণ্য পাওয়া যায়নি।"),
              14,
              false,
              MUTED));
    } else {
      List<JSONObject> subList = products.subList(0, Math.min(shownCount, products.size()));
      ProductCards.grid4(h, holder, subList);
      if (shownCount < products.size()) {
        gap(holder, 10);
        Button showMoreBtn = button(
            c,
            Lang.tr(c, "Show More", "আরও দেখুন"),
            () -> {
              shownCount += 12;
              renderEverydayGrid(h, holder, products);
            });
        holder.addView(showMoreBtn);
      }
    }
  }

  private static String deliveryLabel(JSONObject data) {
    List<JSONObject> addresses = Json.list(data, "addresses");
    JSONObject selected = null;
    for (JSONObject a : addresses) if (a.optBoolean("is_default")) selected = a;
    if (selected == null && !addresses.isEmpty()) selected = addresses.get(0);
    if (selected == null) return "YKSG 3";
    String label = selected.optString("label", "Home");
    String address = selected.optString("address", "").trim();
    if (address.isEmpty()) return label;
    if (address.length() > 18) address = address.substring(0, 18).trim() + "…";
    return address;
  }

  private static int notificationCount(JSONObject data) {
    int count = 0;
    for (JSONObject o : Json.list(data, "orders")) {
      String status = o.optString("status");
      if (!"DELIVERED".equals(status) && !"CANCELLED".equals(status)) count++;
    }
    return count;
  }

  private static View sectionHeader(Context c, String title, String action, Runnable click) {
    LinearLayout row = row(c);
    row.addView(text(c, title, 16, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    TextView link = link(c, action, click);
    link.setMinHeight(dp(c, 30));
    row.addView(link);
    return row;
  }
}
