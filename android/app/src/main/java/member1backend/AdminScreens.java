/* Administrator workspace; customer shopping controls are intentionally separate. */
package member1backend;

import static member5core.Ui.*;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import member5core.StoreActivity;
import member5core.ThemeManager;
import org.json.*;

public final class AdminScreens {
  private AdminScreens() {}

  public static View build(StoreActivity a) { return build(a, "Admin"); }

  public static View build(StoreActivity a, String page) {
    if (!AdminUi.authorized(a)) {
      LinearLayout denied = column(a);
      title(denied, "Administrator access required", "Use your store's approved account.");
      return denied;
    }
    switch (page) {
      case "AdminProducts": return AdminInventoryScreens.build(a);
      case "AdminOrders": return AdminOrderScreens.build(a);
      case "AdminReports": return overview(a, true);
      case "AdminMore": return AdminManageScreen.build(a);
      case "AdminSuppliers": return AdminOperationsScreens.build(a, "suppliers");
      case "AdminPurchases": return AdminOperationsScreens.build(a, "purchases");
      case "AdminExpenses": return AdminOperationsScreens.build(a, "expenses");
      case "AdminCustomers": return AdminOperationsScreens.build(a, "customers");
      case "AdminStockHistory": return AdminOperationsScreens.build(a, "stock_movements");
      case "AdminAudit": return AdminOperationsScreens.build(a, "audit");
      case "AdminAccount": return account(a);
      default: return overview(a, false);
    }
  }

  private static View overview(StoreActivity a, boolean reports) {
    LinearLayout page = column(a);
    page.setTag(reports ? "admin_reports" : "admin_dashboard");
    add(page, AdminDesign.header(a, reports ? "Reports" : "Dashboard",
        reports ? "Sales, payments & store finances" : "Your store at a glance"));

    LocalDate today = LocalDate.now(AdminUi.STORE_ZONE);
    LocalDate[] range = {today.minusDays(29), today};
    int[] selectedDays = {30};
    TextView[] choices = new TextView[4];
    String[] labels = {"Today", "7 days", "30 days", "Custom"};
    int[] days = {1, 7, 30};
    LinearLayout periods = row(a);
    periods.setPadding(dp(a, 4), dp(a, 4), dp(a, 4), dp(a, 4));
    periods.setBackground(round(a, AdminDesign.mutedSurface(a), 16));
    LinearLayout content = column(a);
    TextView period = text(a, "", 12, false, MUTED);
    Runnable paintPeriod = () -> {
      DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US);
      period.setText(range[0].equals(range[1]) ? range[0].format(dateFormat)
          : range[0].format(dateFormat) + " – " + range[1].format(dateFormat));
      period.setContentDescription("Selected reporting period: " + period.getText() + ". Bangladesh time.");
      for (int i = 0; i < choices.length; i++) {
        if (choices[i] == null) continue;
        boolean selected = i == 3 ? selectedDays[0] == 0 : selectedDays[0] == days[i];
        choices[i].setSelected(selected);
        choices[i].setTextColor(selected ? FOREST : MUTED);
        choices[i].setBackground(selected ? outlined(a, SURFACE_SOLID, LINE, 12) : null);
        choices[i].setContentDescription(labels[i] + (selected ? ", selected" : ""));
      }
    };
    Runnable load = () -> {
      paintPeriod.run();
      AdminUi.load(a, content, reports ? "reports" : "dashboard",
          Json.obj("from", range[0].toString(), "to", range[1].toString()),
          result -> drawOverview(a, content, result, reports));
    };
    for (int i = 0; i < choices.length; i++) {
      final int index = i;
      TextView choice = text(a, labels[i], 12, true, INK);
      choice.setGravity(android.view.Gravity.CENTER);
      choice.setMinHeight(dp(a, 48));
      choice.setPadding(dp(a, 5), dp(a, 8), dp(a, 5), dp(a, 8));
      choice.setFocusable(true);
      choice.setOnClickListener(v -> {
        if (index < 3) {
          LocalDate currentDay = LocalDate.now(AdminUi.STORE_ZONE);
          range[0] = currentDay.minusDays(days[index] - 1);
          range[1] = currentDay;
          selectedDays[0] = days[index];
          load.run();
        } else {
          LinearLayout form = column(a);
          add(form, text(a, "Choose up to 366 days. Reports use Bangladesh time.", 13, false, MUTED));
          gap(form, 12);
          EditText from = AdminUi.dateInput(form, "From", range[0].toString());
          EditText to = AdminUi.dateInput(form, "To", range[1].toString());
          a.showDialog("Custom report period", form, "Apply dates", () -> {
            LocalDate start;
            LocalDate end;
            try {
              start = LocalDate.parse(from.getText().toString());
              end = LocalDate.parse(to.getText().toString());
            } catch (RuntimeException invalid) {
              throw new IllegalArgumentException("Choose valid From and To dates.");
            }
            if (start.isBefore(LocalDate.of(2000, 1, 1)) || end.isBefore(start)
                || end.isAfter(LocalDate.now(AdminUi.STORE_ZONE))
                || java.time.temporal.ChronoUnit.DAYS.between(start, end) > 365)
              throw new IllegalArgumentException("Choose dates from 2000 to today, with a range of at most 366 days.");
            range[0] = start;
            range[1] = end;
            selectedDays[0] = 0;
            load.run();
          });
        }
      });
      choices[i] = choice;
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i > 0) lp.leftMargin = dp(a, 3);
      periods.addView(choice, lp);
    }
    add(page, periods);
    gap(page, 4);
    LinearLayout periodRow = row(a);
    period.setPadding(0, dp(a, 8), dp(a, 8), dp(a, 8));
    periodRow.addView(period, new LinearLayout.LayoutParams(0, -2, 1));
    TextView refresh = link(a, "Refresh", load);
    refresh.setMinHeight(dp(a, 48));
    refresh.setPadding(dp(a, 12), 0, dp(a, 12), 0);
    refresh.setFocusable(true);
    periodRow.addView(refresh, new LinearLayout.LayoutParams(-2, -2));
    add(page, periodRow);
    gap(page, 8);
    add(page, content);
    load.run();
    return page;
  }

  private static void drawOverview(StoreActivity a, LinearLayout parent, JSONObject result, boolean reports) {
    JSONObject m = Json.object(result, "metrics");
    final int blue = 0xFF277DC1, violet = 0xFF7953BD, amber = 0xFFA57121;
    if (reports) {
      metricPair(a, parent, "Delivered sales", money(m.optDouble("sales_total")), "reports", blue,
          "Returns", money(m.optDouble("refunds_total")), "arrow_down", amber);
      metricPair(a, parent, "Payments received", money(m.optDouble("cash_received")), "wallet", FOREST,
          "Cash refunded", money(m.optDouble("cash_refunded")), "arrow_up", violet);
    } else {
      metricPair(a, parent, "Delivered sales", money(m.optDouble("sales_total")), "reports", blue,
          "Orders placed", String.valueOf(m.optInt("orders_total")), "orders", violet);
      metricPair(a, parent, "Customers · current", String.valueOf(m.optInt("customers_total")), "customers", amber,
          "Gross profit", optionalMoney(m, "gross_profit"), "wallet", FOREST);
    }
    gap(parent, 4);
    add(parent, AdminCharts.sales(a, Json.array(result, "daily")));
    gap(parent, 16);
    if (m.optInt("legacy_delivery_dates") > 0) {
      add(parent, text(a, m.optInt("legacy_delivery_dates")
          + " earlier deliveries use their order date; the delivery date was not recorded.", 12, false, MUTED));
      gap(parent, 12);
    }

    if (reports) {
      LinearLayout exports = row(a);
      View csv = AdminDesign.action(a, "Export CSV", "download", true, () -> exportReport(a, result));
      View days = AdminDesign.action(a, "Daily figures", "clock", false, () -> dailyFigures(a, result));
      addPair(a, exports, csv, days);
      add(parent, exports);
      gap(parent, 20);
      LinearLayout finance = AdminDesign.panel(a);
      AdminDesign.section(finance, "Financial summary", "", null);
      financeRow(a, finance, "Gross profit", optionalMoney(m, "gross_profit"), "wallet", FOREST);
      financeRow(a, finance, "Operating expenses", money(m.optDouble("expenses_total")), "expense", amber);
      financeRow(a, finance, "After recorded expenses", optionalMoney(m, "net_result"), "reports", blue);
      financeRow(a, finance, "Supplier due · current", money(m.optDouble("supplier_due")), "suppliers", violet);
      if (m.isNull("gross_profit") || !m.has("gross_profit")) {
        gap(finance, 6);
        add(finance, text(a, "Profit needs the original buying costs. Sales and payment records remain available.", 12, false, MUTED));
      }
      add(parent, finance);
      gap(parent, 16);
      add(parent, AdminCharts.topProducts(a, Json.array(result, "top_products")));
      gap(parent, 16);
      LinearLayout costs = AdminDesign.panel(a);
      AdminDesign.section(costs, "Purchases & inventory", "", null);
      financeRow(a, costs, "Purchase invoices", money(m.optDouble("purchases_total")), "cart", blue);
      financeRow(a, costs, "Known cost of sales", money(m.optDouble("known_cogs")), "products", violet);
      financeRow(a, costs, "Known available stock cost", money(m.optDouble("stock_value")), "stock", FOREST);
      financeRow(a, costs, "Stock items missing cost", String.valueOf(m.optInt("unknown_stock_cost_count")), "warning", amber);
      add(parent, costs);
      gap(parent, 16);
      add(parent, AdminCharts.statuses(a, Json.array(result, "statuses")));
    } else {
      LinearLayout quick = row(a);
      addPair(a, quick,
          AdminDesign.action(a, "Add product", "plus", true, () -> AdminInventoryScreens.editProduct(a, new JSONObject())),
          AdminDesign.action(a, "View orders", "orders", false, () -> a.navigate("AdminOrders")));
      add(parent, quick);
      gap(parent, 20);
      add(parent, AdminCharts.statuses(a, Json.array(result, "statuses")));
      gap(parent, 16);
      LinearLayout inventory = AdminDesign.panel(a);
      AdminDesign.section(inventory, "Inventory summary", "View all", () -> a.navigate("AdminProducts"));
      compactInventory(a, inventory, "Active products", m.optInt("active_products"), "products", blue,
          "Low stock", m.optInt("low_stock_count"), "warning", amber);
      compactInventory(a, inventory, "Out of stock", m.optInt("out_of_stock_count"), "stock", DANGER,
          "Open orders", m.optInt("pending_orders"), "orders", violet);
      add(parent, inventory);
      gap(parent, 16);
      add(parent, AdminCharts.topProducts(a, Json.array(result, "top_products")));
      gap(parent, 16);
      LinearLayout attention = AdminDesign.panel(a);
      AdminDesign.section(attention, "Stock attention", "Manage", () -> a.navigate("AdminProducts"));
      List<JSONObject> low = Json.list(result, "low_stock");
      if (low.isEmpty()) {
        add(attention, text(a, m.optInt("active_products") == 0
            ? "No active products yet. Add products to monitor stock."
            : "All active products are above their reorder level.", 13, false, MUTED));
      } else {
        for (int i = 0; i < Math.min(4, low.size()); i++) {
          JSONObject product = low.get(i);
          LinearLayout item = row(a);
          item.setMinimumHeight(dp(a, 58));
          TextView name = text(a, product.optString("name"), 13, true, INK);
          item.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
          TextView stock = AdminDesign.badge(a, product.optInt("stock") + " left", DANGER);
          LinearLayout.LayoutParams stockLp = new LinearLayout.LayoutParams(-2, -2);
          stockLp.leftMargin = dp(a, 10);
          item.addView(stock, stockLp);
          item.setFocusable(true);
          item.setOnClickListener(v -> a.navigate("AdminProducts"));
          add(attention, item);
        }
      }
      add(parent, attention);
      gap(parent, 16);
      add(parent, AdminDesign.action(a, "View financial reports", "reports", false, () -> a.navigate("AdminReports")));
    }
    gap(parent, 12);
    add(parent, link(a, "How these figures are calculated", () -> {
      LinearLayout explanation = column(a);
      add(explanation, text(a, "Amounts are BDT. Sales and best sellers show gross delivered sales; returns are separate. The selected dates use Bangladesh time.", 13, false, INK));
      gap(explanation, 12);
      JSONArray notes = Json.array(result, "notes");
      for (int i = 0; i < notes.length(); i++) {
        add(explanation, text(a, notes.optString(i), 13, false, INK));
        gap(explanation, 12);
      }
      a.showDialog("About store reports", explanation, "Done", () -> {});
    }));
  }

  private static void financeRow(StoreActivity a, LinearLayout parent, String label, String value, String icon, int color) {
    LinearLayout item = row(a);
    item.setGravity(android.view.Gravity.TOP);
    item.setPadding(0, dp(a, 12), 0, dp(a, 12));
    item.addView(AdminDesign.icon(a, icon, color), new LinearLayout.LayoutParams(dp(a, 20), dp(a, 20)));
    LinearLayout copy = column(a);
    add(copy, text(a, label, 12, false, MUTED));
    gap(copy, 5);
    add(copy, text(a, value, 19, true, INK));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.leftMargin = dp(a, 12);
    item.addView(copy, lp);
    add(parent, item);
  }

  private static void compactInventory(StoreActivity a, LinearLayout parent,
      String label1, int value1, String icon1, int color1, String label2, int value2, String icon2, int color2) {
    LinearLayout line = row(a);
    line.setGravity(android.view.Gravity.TOP);
    String[] labels = {label1, label2};
    String[] icons = {icon1, icon2};
    int[] values = {value1, value2}, colors = {color1, color2};
    for (int i = 0; i < 2; i++) {
      LinearLayout tile = column(a);
      tile.setPadding(0, dp(a, 8), dp(a, 8), dp(a, 12));
      tile.addView(AdminDesign.icon(a, icons[i], colors[i]), new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
      gap(tile, 8);
      add(tile, text(a, String.valueOf(values[i]), 23, true, INK));
      add(tile, text(a, labels[i], 12, false, MUTED));
      line.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
    }
    add(parent, line);
  }

  private static void addPair(StoreActivity a, LinearLayout row, View first, View second) {
    LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, -2, 1);
    left.rightMargin = dp(a, 10);
    row.addView(first, left);
    row.addView(second, new LinearLayout.LayoutParams(0, -2, 1));
  }

  private static void dailyFigures(StoreActivity a, JSONObject result) {
    LinearLayout form = column(a);
    add(form, text(a, result.optString("from") + " – " + result.optString("to")
        + " · BDT · Bangladesh time", 12, false, MUTED));
    gap(form, 12);
    List<JSONObject> daily = Json.list(result, "daily");
    if (daily.isEmpty()) AdminUi.empty(form, "No daily sales data was returned for this period.");
    for (JSONObject day : daily) {
      add(form, text(a, AdminUi.date(day.optString("date")) + "   "
          + money(day.optDouble("sales")) + "   · " + day.optInt("orders") + " delivered orders", 13, false, INK));
      gap(form, 10);
    }
    a.showDialog("Daily delivered sales", form, "Done", () -> {});
  }

  private static String optionalMoney(JSONObject value, String key) {
    return !value.has(key) || value.isNull(key) ? "Not available" : money(value.optDouble(key));
  }

  private static void metricPair(StoreActivity a, LinearLayout parent,
      String label1, String value1, String icon1, int color1,
      String label2, String value2, String icon2, int color2) {
    LinearLayout row = row(a);
    row.setGravity(android.view.Gravity.TOP);
    addPair(a, row, AdminDesign.metric(a, label1, value1, icon1, color1),
        AdminDesign.metric(a, label2, value2, icon2, color2));
    add(parent, row);
    gap(parent, 10);
  }

  private static View account(StoreActivity a) {
    LinearLayout page = column(a);
    JSONObject profile = Json.object(a.data(), "profile");
    add(page, AdminDesign.header(a, "Admin account", profile.optString("email")));
    AdminUi.item(page, profile.optString("name", "Store administrator"),
        "Role: ADMIN\n" + profile.optString("phone"), null);
    add(page, button(a, "Edit name and phone", () -> {
      LinearLayout form = column(a);
      EditText name = input(form, "Name", profile.optString("name"));
      EditText phone = input(form, "Phone", profile.optString("phone"));
      phone.setInputType(InputType.TYPE_CLASS_PHONE);
      a.showDialog("Admin profile", form, "Save profile", () -> a.mutate("profile.save",
          Json.obj("name", Json.required(name.getText().toString(), "Name"), "phone", phone.getText().toString())));
    }));
    gap(page, 10);
    add(page, button(a, "Appearance", () -> {
      LinearLayout form = column(a);
      String[] modes = {ThemeManager.MODE_LIGHT, ThemeManager.MODE_DARK, ThemeManager.MODE_SYSTEM};
      Spinner choice = select(form, "Theme", new String[] {"Light", "Dark", "System default"});
      choice.setSelection(Math.max(0, Arrays.asList(modes).indexOf(ThemeManager.getMode(a))));
      a.showDialog("Appearance", form, "Apply", () -> {
        ThemeManager.setMode(a, modes[choice.getSelectedItemPosition()]);
        a.render();
      });
    }));
    gap(page, 10);
    add(page, button(a, "Refresh account access", a::refresh));
    gap(page, 16);
    add(page, button(a, "Sign out", () -> a.confirm("Sign out", "Sign out of the admin account?", a::signOut)));
    return page;
  }

  public static void settings(StoreActivity a) {
    JSONObject value = Json.object(a.data(), "settings");
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    EditText name = input(form, "Store name", value.optString("shop_name", "Smart Store"));
    EditText email = input(form, "Support email", value.optString("support_email"));
    EditText phone = input(form, "Support phone", value.optString("support_phone"));
    EditText address = input(form, "Store address", value.optString("address"));
    EditText hours = input(form, "Opening hours", value.optString("opening_hours"));
    EditText delivery = input(form, "Delivery information", value.optString("delivery_note"));
    address.setSingleLine(false);
    delivery.setSingleLine(false);
    phone.setInputType(InputType.TYPE_CLASS_PHONE);
    email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    a.showDialog("Store details", form, "Save store details", () -> AdminUi.submit(a, "settings.save",
        Json.obj("shop_name", Json.required(name.getText().toString(), "Store name"),
            "support_email", email.getText().toString().trim(), "support_phone", phone.getText().toString().trim(),
            "address", address.getText().toString().trim(), "opening_hours", hours.getText().toString().trim(),
            "delivery_note", delivery.getText().toString().trim()), requestId));
  }

  private static String csv(String value) {
    String text = value == null ? "" : value;
    if (text.matches("(?s)^[\\s]*[=+@-].*")) text = "'" + text;
    return "\"" + text.replace("\"", "\"\"") + "\"";
  }

  private static void csvRow(StringBuilder csv, String... cells) {
    for (int i = 0; i < cells.length; i++) {
      if (i > 0) csv.append(',');
      csv.append(csv(cells[i]));
    }
    csv.append("\r\n");
  }

  private static void exportReport(StoreActivity a, JSONObject result) {
    try {
      StringBuilder csv = new StringBuilder("\uFEFF");
      csvRow(csv, "Smart Store admin report", "Currency BDT", "Timezone Asia/Dhaka");
      csvRow(csv, "From", result.optString("from"), "To", result.optString("to"));
      csvRow(csv, "Metric", "Value");
      JSONObject metrics = Json.object(result, "metrics");
      List<String> keys = new ArrayList<>();
      for (Iterator<String> it = metrics.keys(); it.hasNext();) keys.add(it.next());
      Collections.sort(keys);
      for (String key : keys) csvRow(csv, key, metrics.isNull(key) ? "Unknown / insufficient cost data" : metrics.optString(key));
      csvRow(csv, "Daily sales");
      csvRow(csv, "Date", "Sales BDT", "Orders");
      for (JSONObject day : Json.list(result, "daily"))
        csvRow(csv, day.optString("date"), day.optString("sales"), day.optString("orders"));
      csvRow(csv, "Top delivered products");
      csvRow(csv, "Product ID", "Name", "Quantity", "Revenue BDT");
      for (JSONObject p : Json.list(result, "top_products"))
        csvRow(csv, p.optString("product_id"), p.optString("name"), p.optString("quantity"), p.optString("revenue"));
      csvRow(csv, "Report notes");
      JSONArray notes = Json.array(result, "notes");
      for (int i = 0; i < notes.length(); i++) csvRow(csv, notes.optString(i));
      File dir = new File(a.getCacheDir(), "admin-reports");
      if (!dir.exists() && !dir.mkdirs()) throw new java.io.IOException("Cannot prepare report file.");
      File file = new File(dir, "SmartStore-Report-" + System.currentTimeMillis() + ".csv");
      try (FileOutputStream out = new FileOutputStream(file)) { out.write(csv.toString().getBytes(StandardCharsets.UTF_8)); }
      Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", file);
      Intent share = new Intent(Intent.ACTION_SEND);
      share.setType("text/csv");
      share.putExtra(Intent.EXTRA_STREAM, uri);
      share.setClipData(ClipData.newRawUri("Store report", uri));
      share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
      a.startActivity(Intent.createChooser(share, "Save or share report"));
    } catch (Exception error) { a.toast("Could not export report: " + AdminUi.message(error)); }
  }
  public static void banners(StoreActivity a) {
    LinearLayout f = card(a);
    add(f, button(a, "+ Create banner", () -> banner(a, new JSONObject())));
    gap(f, 16);
    for (JSONObject banner : Json.list(a.data(), "banners")) {
      AccountScreens.menu(
          f,
          banner.optString("title").replace('\n', ' '),
          banner.optBoolean("active", true) ? "Active" : "Hidden",
          () -> banner(a, banner));
    }
    a.showDialog("Home banners", f, "Done", () -> {});
  }

  private static void banner(StoreActivity a, JSONObject banner) {
    LinearLayout f = card(a);
    final String requestId = AdminUi.requestId();
    EditText image = input(f, "Full banner image URL", banner.optString("image_url"));
    add(f, link(a, "Upload full banner artwork", () -> a.pickImage(image::setText)));
    EditText title = input(f, "Banner name / headline (optional with image)", banner.optString("title"));
    title.setSingleLine(false);
    EditText subtitle = input(f, "Short description (optional)", banner.optString("subtitle"));
    Switch showText = new Switch(a);
    showText.setText("Show text overlay on banner image");
    showText.setChecked(banner.optBoolean("show_text", false));
    showText.setMinHeight(dp(a, 44));
    add(f, showText);
    List<JSONObject> cats = new ArrayList<>();
    cats.add(Json.obj("id", "", "name", "All products"));
    for (JSONObject c : Json.list(a.data(), "categories"))
      if (c.optString("parent_id").isEmpty()) cats.add(c);
    Spinner category =
        select(
            f, "Open category", cats.stream().map(c -> c.optString("name")).toArray(size -> new String[size]));
    for (int i = 0; i < cats.size(); i++)
      if (cats.get(i).optString("id").equals(banner.optString("category")))
        category.setSelection(i);
    String[] targets = {"", "offers", "big-sale", "unilever", "women", "all-brands"};
    Spinner target =
        select(
            f,
            "Collection (optional)",
            new String[] {
              "No collection filter", "Offers", "Big Sale", "Unilever", "Women", "All Brands"
            });
    target.setSelection(Math.max(0, Arrays.asList(targets).indexOf(banner.optString("target"))));
    Switch active = new Switch(a);
    active.setText("Show on home page");
    active.setChecked(banner.optBoolean("active", true));
    add(f, active);
    if (banner.has("id"))
      add(
          f,
          link(
              a,
              "Delete banner",
              () ->
                  a.confirm(
                      "Delete banner",
                      "Remove this banner from the home page?",
                      () ->
                          AdminUi.submit(a,
                              "banner.delete", Json.obj("id", banner.optString("id")), requestId))));
    a.showDialog(
        "Banner details",
        f,
        "Save banner",
        () ->
            AdminUi.submit(a,
                "banner.save",
                Json.obj(
                    "id",
                    banner.optString("id"),
                    "title",
                    !image.getText().toString().trim().isEmpty() && title.getText().toString().trim().isEmpty()
                        ? "Promotional Banner"
                        : Json.required(title.getText().toString(), "Headline"),
                    "subtitle",
                    subtitle.getText().toString(),
                    "image_url",
                    image.getText().toString().trim(),
                    "show_text",
                    showText.isChecked(),
                    "category",
                    cats.get(category.getSelectedItemPosition()).optString("id"),
                    "target",
                    targets[target.getSelectedItemPosition()],
                    "active",
                    active.isChecked()), requestId));
  }

}
