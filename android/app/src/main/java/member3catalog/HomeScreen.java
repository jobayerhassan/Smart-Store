package member3catalog;

import static member5core.Ui.*;

import android.content.Context;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import member1backend.Json;
import member2account.EcoWalletScreen;
import member4shopping.PlannerScreen;
import member5core.ArtView;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreActivity;
import member5core.StoreImage;
import org.json.*;

/** Compact customer storefront. Every section resolves to the signed-in store snapshot. */
public final class HomeScreen {
  private HomeScreen() {}
  public static View build(ScreenHost host) { return new Page(host).root; }
  public static List<JSONObject> buyAgain(ScreenHost host) {
    return HomeContent.buyAgain(host.data(), Integer.MAX_VALUE);
  }

  private static final class Page {
    final ScreenHost host;
    final Context c;
    final LinearLayout root, essentials;
    final List<JSONObject> products;
    String selectedChip = "All";
    int shown = 9;

    Page(ScreenHost host) {
      this.host = host;
      c = host.activity();
      root = column(c);
      root.setTag("v2_page_home");
      root.setPadding(0, 0, 0, dp(c, 12));
      HomeMerchandising.Feed feed = HomeMerchandising.build(host.data());
      products = feed.remainingProducts;
      essentials = column(c);

      add(root, header(host));
      if(host.demo()){
        TextView note=text(c,Lang.tr(c,"Showcase  ·  Sample prices and stock  ·  No real orders",
            "শোকেস  ·  নমুনা দাম ও স্টক  ·  বাস্তব অর্ডার নয়"),11,true,FOREST);
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(c,6),dp(c,7),dp(c,6),dp(c,7));
        note.setBackground(round(c,MINT,10));
        add(root,note);
      }
      gap(root, 8);
      add(root, search(host));
      gap(root, 14);
      add(root, new HomeBannerCarousel(host));
      gap(root, 10);
      add(root, shortcuts(host));
      gap(root, 14);
      add(root, shoppingTools(host));
      gap(root, 18);
      add(root, categories(host));
      gap(root, 18);
      add(root, planning(host));

      for (HomeMerchandising.Section shelf : feed.sections) section(shelf);

      if (!products.isEmpty()) {
        gap(root, 20);
        add(root, heading(c, Lang.tr(c, "Explore more", "আরও পণ্য দেখুন"),
            () -> host.browse("", "", "")));
        add(root, filters());
        gap(root, 10);
        renderEssentials();
        add(root, essentials);
      }
      gap(root, 20);
      TextView help = link(c, Lang.tr(c, "Need help? Contact the store", "সাহায্য লাগবে? স্টোরে যোগাযোগ করুন"),
          () -> host.navigate("Contact"));
      help.setMinHeight(dp(c, 48));
      help.setGravity(Gravity.CENTER);
      add(root, help);
    }

    void section(HomeMerchandising.Section section) {
      gap(root, 20);
      LinearLayout label = column(c);
      label.setPadding(dp(c, 10), 0, dp(c, 6), dp(c, 9));
      label.setBackground(round(c, SURFACE_ALT, 12));
      add(label, heading(c, Lang.tr(c, section.title, section.titleBn),
          () -> host.browse("", "", "home:" + section.id)));
      String description = Lang.tr(c, section.subtitle, section.subtitleBn);
      if (!description.isEmpty()) add(label, text(c, description, 11.5f, false, MUTED));
      add(root, label);
      gap(root, 8);
      add(root, ProductCards.compactGrid(host, section.items, 3));
    }

    View filters() {
      HorizontalScrollView scroll = new HorizontalScrollView(c);
      scroll.setHorizontalScrollBarEnabled(false);
      LinearLayout line = row(c);
      String[][] chips = {{"All", "সব"}, {"Offers", "অফার"}, {"Cooking", "রান্না"},
          {"Fruits & Veg", "ফল ও সবজি"}, {"Fish & Meat", "মাছ ও মাংস"}, {"Dairy & Eggs", "ডেইরি ও ডিম"}};
      List<TextView> buttons = new ArrayList<>();
      Runnable paint = () -> {
        for (int i = 0; i < buttons.size(); i++) {
          boolean selected = chips[i][0].equals(selectedChip);
          TextView button = buttons.get(i);
          button.setSelected(selected);
          button.setTextColor(selected ? WHITE : INK);
          button.setBackground(selected ? round(c, FOREST, 20) : outlined(c, SURFACE_SOLID, LINE, 20));
        }
      };
      for (String[] entry : chips) {
        TextView button = text(c, Lang.tr(c, entry[0], entry[1]), 12, true, INK);
        button.setMinHeight(dp(c, 48));
        button.setPadding(dp(c, 13), dp(c, 8), dp(c, 13), dp(c, 8));
        button.setGravity(Gravity.CENTER);
        button.setSingleLine(true);
        button.setFocusable(true);
        button.setOnClickListener(v -> { selectedChip = entry[0]; shown = 9; paint.run(); renderEssentials(); });
        buttons.add(button);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        if (buttons.size() > 1) lp.leftMargin = dp(c, 7);
        line.addView(button, lp);
      }
      paint.run();
      scroll.addView(line);
      return scroll;
    }

    void renderEssentials() {
      essentials.removeAllViews();
      List<JSONObject> matches = HomeContent.filter(products, selectedChip);
      if (matches.isEmpty()) {
        add(essentials, text(c, Lang.tr(c, "No additional items here. Featured products are shown in the sections above.",
            "এখানে আর পণ্য নেই। উপরের সেকশনগুলোতেও নির্বাচিত পণ্য দেখানো হয়েছে।"), 13, false, MUTED));
        TextView browse = link(c, Lang.tr(c, "Browse the full collection", "এই বিভাগের সব পণ্য দেখুন"), () -> {
          switch (selectedChip) {
            case "Offers": host.browse("", "", "home:deals"); break;
            case "Cooking": host.browse("", "", "home:cooking-staples"); break;
            case "Fruits & Veg": host.browse("", "", "home:fresh-produce"); break;
            case "Fish & Meat": host.browse("fish_meat", "", ""); break;
            case "Dairy & Eggs": host.browse("", "", "home:dairy-breakfast"); break;
            default: host.browse("", "", ""); break;
          }
        });
        browse.setMinHeight(dp(c, 48)); browse.setGravity(Gravity.CENTER);
        add(essentials, browse);
        return;
      }
      add(essentials, ProductCards.compactGrid(host, matches, shown));
      if (shown < matches.size()) {
        gap(essentials, 12);
        TextView more = link(c, Lang.tr(c, "Show more products", "আরও পণ্য দেখুন"),
            () -> { shown += 9; renderEssentials(); });
        more.setMinHeight(dp(c, 48)); more.setGravity(Gravity.CENTER);
        more.setBackground(outlined(c, SURFACE_SOLID, LINE, 12));
        add(essentials, more);
      }
    }
  }

  private static View header(ScreenHost h) {
    Context c = h.activity();
    LinearLayout header = column(c), top = row(c);
    String name = Json.object(h.data(), "settings").optString("shop_name", "Smart Store").trim();
    if (name.isEmpty()) name = "Smart Store";
    TextView brand = text(c, name, 22, true, INK);
    brand.setMaxLines(1); brand.setEllipsize(TextUtils.TruncateAt.END);
    top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams wallet = new LinearLayout.LayoutParams(-2, dp(c, 48));
    wallet.leftMargin = dp(c, 6);
    wallet.rightMargin = dp(c, 8);
    top.addView(EcoWalletScreen.headerEntry(h), wallet);
    FrameLayout bell = new FrameLayout(c);
    bell.setBackground(outlined(c, SURFACE_SOLID, LINE, 13));
    bell.addView(new ArtView(c, "bell", true, INK),
        new FrameLayout.LayoutParams(dp(c, 23), dp(c, 23), Gravity.CENTER));
    int activeOrders = 0;
    for (JSONObject order : Json.list(h.data(), "orders"))
      if (Arrays.asList("NEW", "CONFIRMED", "PACKING", "OUT_FOR_DELIVERY").contains(order.optString("status"))) activeOrders++;
    if (activeOrders > 0) {
      TextView badge = text(c, activeOrders > 9 ? "9+" : String.valueOf(activeOrders), 9, true, WHITE);
      badge.setGravity(Gravity.CENTER); badge.setBackground(round(c, DANGER, 10));
      bell.addView(badge, new FrameLayout.LayoutParams(dp(c, 17), dp(c, 17), Gravity.TOP | Gravity.END));
    }
    bell.setContentDescription(Lang.tr(c, "Notifications", "নোটিফিকেশন"));
    bell.setFocusable(true); bell.setTag("home_notifications");
    bell.setOnClickListener(v -> h.navigate("Notifications"));
    top.addView(bell, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
    add(header, top);
    LinearLayout address = row(c);
    address.setMinimumHeight(dp(c, 40));
    address.addView(new ArtView(c, "location", true, FOREST), new LinearLayout.LayoutParams(dp(c, 17), dp(c, 17)));
    TextView delivery = text(c, deliveryLabel(h.data()) + " ›", 12, false, MUTED);
    delivery.setSingleLine(true); delivery.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.leftMargin = dp(c, 6);
    address.addView(delivery, lp);
    address.setFocusable(true); address.setOnClickListener(v -> h.navigate("Addresses"));
    add(header, address);
    return header;
  }

  private static View search(ScreenHost h) {
    Context c = h.activity();
    LinearLayout bar = row(c);
    bar.setPadding(dp(c, 12), dp(c, 4), dp(c, 5), dp(c, 4));
    bar.setBackground(outlined(c, SURFACE_ALT, LINE, 13));
    bar.addView(new ArtView(c, "search", true, MUTED), new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
    EditText query = new EditText(c);
    query.setTextSize(13); query.setTextColor(INK); query.setHintTextColor(MUTED);
    query.setHint(Lang.tr(c, "Search products", "পণ্য খুঁজুন"));
    query.setContentDescription(Lang.tr(c, "Search products", "পণ্য খুঁজুন"));
    query.setSingleLine(true); query.setBackground(null); query.setMinimumHeight(dp(c, 48));
    query.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
    query.setFilters(new InputFilter[] {new InputFilter.LengthFilter(150)});
    query.setTag("home_search"); query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    query.setOnEditorActionListener((v, action, event) -> {
      if (action != EditorInfo.IME_ACTION_SEARCH) return false;
      if (h instanceof StoreActivity) ((StoreActivity) h).hideKeyboard();
      h.browse("", query.getText().toString().trim(), ""); return true;
    });
    bar.addView(query, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout scan = row(c);
    scan.setMinimumHeight(dp(c, 48)); scan.setGravity(Gravity.CENTER);
    scan.setPadding(dp(c, 8), 0, dp(c, 8), 0); scan.setBackground(round(c, SURFACE_SOLID, 10));
    scan.addView(new ArtView(c, "scan", true, FOREST), new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
    TextView label = text(c, Lang.tr(c, "Scan list", "স্ক্যান"), 12, true, INK);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.leftMargin = dp(c, 5); scan.addView(label, lp);
    scan.setTag("home_scan_list"); scan.setFocusable(true);
    scan.setContentDescription(Lang.tr(c, "Scan a shopping list", "বাজারের তালিকা স্ক্যান করুন"));
    scan.setOnClickListener(v -> h.navigate("ShoppingList"));
    bar.addView(scan, new LinearLayout.LayoutParams(-2, -2));
    return bar;
  }

  private static View shortcuts(ScreenHost h) {
    Context c = h.activity();
    LinearLayout line = row(c); line.setGravity(Gravity.TOP);
    String[][] items = {{"discount", "Offers", "অফার"}, {"pantry", "Pantry", "প্যান্ট্রি"},
        {"clock", "Freshness", "মেয়াদ"}, {"orders", "Orders", "অর্ডার"}, {"tag", "Brands", "ব্র্যান্ড"}};
    for (String[] item : items) {
      LinearLayout button = column(c); button.setGravity(Gravity.CENTER_HORIZONTAL);
      FrameLayout icon = new FrameLayout(c); icon.setBackground(round(c, SURFACE_ALT, 13));
      icon.addView(new ArtView(c, item[0], true, FOREST), new FrameLayout.LayoutParams(dp(c, 23), dp(c, 23), Gravity.CENTER));
      button.addView(icon, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
      gap(button, 5);
      TextView label = text(c, Lang.tr(c, item[1], item[2]), 11, false, INK);
      label.setGravity(Gravity.CENTER); label.setMaxLines(2); add(button, label);
      button.setFocusable(true); button.setContentDescription(label.getText());
      button.setOnClickListener(v -> {
        switch (item[1]) {
          case "Offers": h.browse("", "", "offers"); break;
          case "Pantry": planner(h, "pantry"); break;
          case "Freshness": planner(h, "freshness"); break;
          case "Orders": h.navigate("Orders"); break;
          default: h.browse("", "", "all-brands"); break;
        }
      });
      attachPressScale(button);
      line.addView(button, new LinearLayout.LayoutParams(0, -2, 1));
    }
    return line;
  }

  private static View shoppingTools(ScreenHost h) {
    Context c = h.activity();
    LinearLayout line = row(c); line.setGravity(Gravity.TOP);
    long subtotal = HomeContent.cartSubtotalCents(h.data());
    String amount = subtotal < 0 ? Lang.tr(c, "Open cart to review", "কার্ট দেখুন") : money(subtotal / 100.0);
    line.addView(tool(c, "refresh", Lang.tr(c, "Smart refill", "স্মার্ট রিফিল"),
        Lang.tr(c, "Review past purchases", "আগের কেনাকাটা দেখুন"), () -> refill(h)), new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.leftMargin = dp(c, 8);
    line.addView(tool(c, "cart", Lang.tr(c, "Cart subtotal", "কার্টের পণ্যমূল্য"), amount,
        () -> h.navigate("Cart")), lp);
    return line;
  }

  private static View tool(Context c, String icon, String title, String sub, Runnable click) {
    LinearLayout box = column(c); box.setPadding(dp(c, 10), dp(c, 11), dp(c, 10), dp(c, 11));
    box.setMinimumHeight(dp(c, 68)); box.setBackground(outlined(c, SURFACE_SOLID, LINE, 12));
    LinearLayout label = row(c);
    label.addView(new ArtView(c, icon, true, FOREST), new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
    TextView name = text(c, title, 12, true, INK);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.leftMargin = dp(c, 6); label.addView(name, lp);
    add(box, label); gap(box, 5); add(box, text(c, sub, 12, false, MUTED));
    box.setFocusable(true); box.setOnClickListener(v -> click.run()); return box;
  }

  private static View categories(ScreenHost h) {
    Context c = h.activity(); LinearLayout section = column(c);
    add(section, heading(c, Lang.tr(c, "Shop by category", "ক্যাটাগরি অনুযায়ী কিনুন"), () -> h.navigate("Categories")));
    List<JSONObject> categories = HomeContent.categories(h.data(), 6);
    if (categories.isEmpty()) { add(section, text(c, Lang.tr(c, "Categories will appear when products are available.", "পণ্য পাওয়া গেলে এখানে ক্যাটাগরি দেখা যাবে।"), 12, false, MUTED)); return section; }
    int columns = c.getResources().getConfiguration().fontScale >= 1.4f ? 2 : 3;
    for (int start = 0; start < categories.size(); start += columns) {
      LinearLayout line = row(c); line.setGravity(Gravity.TOP);
      for (int i = 0; i < columns; i++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1); if (i > 0) lp.leftMargin = dp(c, 8);
        if (start + i >= categories.size()) { line.addView(new View(c), lp); continue; }
        JSONObject category = categories.get(start + i);
        LinearLayout tile = column(c); tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setPadding(dp(c, 5), dp(c, 9), dp(c, 5), dp(c, 9));
        tile.setBackground(outlined(c, SURFACE_SOLID, LINE, 12)); tile.setMinimumHeight(dp(c, 82));
        StoreImage image = new StoreImage(c, category.optString("icon", "basket"), category.optString("thumbnail_url"));
        tile.addView(image, new LinearLayout.LayoutParams(dp(c, 36), dp(c, 32)));
        gap(tile, 6);
        TextView name = text(c, category.optString("name"), 11, true, INK); name.setGravity(Gravity.CENTER);
        name.setMaxLines(2); name.setEllipsize(TextUtils.TruncateAt.END); add(tile, name);
        tile.setFocusable(true); tile.setContentDescription(category.optString("name"));
        tile.setOnClickListener(v -> h.browse(category.optString("id"), "", ""));
        line.addView(tile, lp);
      }
      add(section, line); if (start + columns < categories.size()) gap(section, 8);
    }
    return section;
  }

  private static View planning(ScreenHost h) {
    Context c = h.activity(); LinearLayout section = column(c);
    add(section, heading(c, Lang.tr(c, "Plan your shopping", "কেনাকাটার পরিকল্পনা"), () -> h.navigate("Planner")));
    LinearLayout row = row(c);
    String[][] actions = {{"calendar", "Recipes", "রেসিপি", "recipe"},
        {"profile", "Family essentials", "পরিবারের প্রয়োজন", "family"}, {"orders", "Saved lists", "সেভ করা তালিকা", "saved"}};
    for (int i = 0; i < actions.length; i++) {
      String[] item = actions[i]; LinearLayout cell = column(c); cell.setGravity(Gravity.CENTER_HORIZONTAL);
      cell.setMinimumHeight(dp(c, 76)); cell.setPadding(dp(c, 4), dp(c, 10), dp(c, 4), dp(c, 10));
      cell.setBackground(round(c, SURFACE_ALT, 12));
      cell.addView(new ArtView(c, item[0], true, FOREST), new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
      gap(cell, 5); TextView label = text(c, Lang.tr(c, item[1], item[2]), 11, true, INK);
      label.setGravity(Gravity.CENTER); add(cell, label); cell.setFocusable(true);
      cell.setOnClickListener(v -> planner(h, item[3]));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); if (i > 0) lp.leftMargin = dp(c, 8); row.addView(cell, lp);
    }
    add(section, row); return section;
  }

  private static void planner(ScreenHost h, String tool) {
    h.navigate("Planner");
    if (h instanceof StoreActivity) PlannerScreen.openTool((StoreActivity) h, tool);
  }

  private static void refill(ScreenHost h) {
    if (!(h instanceof StoreActivity)) { h.browse("", "", "buy-again"); return; }
    StoreActivity a = (StoreActivity) h;
    List<JSONObject> candidates = HomeContent.refillCandidates(h.data(), LocalDate.now(ZoneId.of("Asia/Dhaka")), 12);
    LinearLayout form = column(a);
    add(form, text(a, "Review previous purchases. Check what is already at home, then select the packs you need. One pack is added for each selection.", 13, false, MUTED));
    if (candidates.isEmpty()) {
      gap(form, 14); add(form, text(a, "No refill suggestions yet. Delivered purchases that are absent from your cart and recorded pantry can appear here.", 14, false, INK));
      a.showDialog("Smart refill", form, "Browse products", () -> a.browse("", "", "")); return;
    }
    List<CheckBox> choices = new ArrayList<>();
    for (JSONObject product : candidates) {
      CheckBox box = new CheckBox(a);
      box.setText(product.optString("name") + " · " + product.optString("unit") + " · " + money(product.optDouble("price")));
      box.setTextColor(INK); box.setTextSize(13); box.setChecked(false);
      box.setMinHeight(dp(a, 52)); choices.add(box); add(form, box);
    }
    String requestId = UUID.randomUUID().toString();
    String[] attempted = {null};
    a.showDialog("Smart refill", form, "Add selected to cart", () -> {
      JSONArray items = new JSONArray(); List<JSONObject> picked = new ArrayList<>();
      for (int i = 0; i < choices.size(); i++) if (choices.get(i).isChecked()) {
        JSONObject product = candidates.get(i); picked.add(product);
        items.put(Json.obj("product_id", product.optLong("id"), "quantity", 1));
      }
      if (picked.isEmpty()) throw new IllegalArgumentException("Select at least one product.");
      String signature = items.toString();
      if (attempted[0] != null && !attempted[0].equals(signature))
        throw new IllegalStateException("Check Cart before changing a selection whose previous request was not confirmed.");
      a.task("Checking refill products…", () -> {
        JSONObject fresh = a.repository().refresh();
        // Validate a fresh selection once. A lost response may follow a committed add;
        // replay its same ID so the server can return the stored receipt without adding twice.
        if (attempted[0] == null) {
          for (JSONObject item : picked) {
            JSONObject product = Json.find(fresh, "products", "id", item.optLong("id"));
            int existing = Json.find(fresh, "cart", "product_id", item.optLong("id")).optInt("quantity");
            if (product.length() == 0 || !product.optBoolean("active", true) || existing + 1 > Math.min(99, product.optInt("stock")))
              throw new IllegalStateException("A selected product is no longer available. Reopen Smart refill and review the current stock.");
            if (new BigDecimal(item.optString("price")).compareTo(new BigDecimal(product.optString("price"))) != 0
                || !item.optString("unit").equals(product.optString("unit")))
              throw new IllegalStateException("A selected price or pack changed. Reopen Smart refill to review it.");
          }
        }
        attempted[0] = signature;
        return a.repository().mutate("cart.add_many", Json.obj("items", items, "request_id", requestId));
      }, receipt -> { a.dismissDialogs(); a.navigate("Cart"); a.toast("Selected refill packs added."); });
    });
  }

  private static String deliveryLabel(JSONObject data) {
    List<JSONObject> addresses = Json.list(data, "addresses"); JSONObject selected = null;
    for (JSONObject address : addresses) if (address.optBoolean("is_default")) { selected = address; break; }
    if (selected == null && !addresses.isEmpty()) selected = addresses.get(0);
    if (selected == null) return "Choose delivery address";
    String address = selected.optString("address").trim();
    return address.isEmpty() ? selected.optString("label", "Delivery address") : address;
  }

  private static View heading(Context c, String title, Runnable action) {
    LinearLayout row = row(c); row.setMinimumHeight(dp(c, 48));
    row.addView(text(c, title, 17, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    TextView seeAll = link(c, Lang.tr(c, "See all", "সব দেখুন"), action);
    seeAll.setMinHeight(dp(c, 48)); seeAll.setMinimumWidth(dp(c, 48)); seeAll.setGravity(Gravity.CENTER);
    seeAll.setPadding(dp(c, 8), 0, 0, 0); row.addView(seeAll, new LinearLayout.LayoutParams(-2, -2));
    return row;
  }
}
