/* @author Member 1 — native store administration */
package member1backend;

import static member5core.Ui.*;

import android.app.DatePickerDialog;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.math.BigDecimal;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import member5core.StoreActivity;
import member5core.StoreImage;
import org.json.JSONObject;

/** Product, stock and category controls. The server checks every permission and write. */
public final class AdminInventoryScreens {
  private static final int PAGE_SIZE = 25;
  private static final BigDecimal MAX_PRICE = new BigDecimal("10000000");
  private static final String[] FILTER_KEYS = {
      "all", "active", "low_stock", "out_of_stock", "hidden", "missing_photo", "expiring"
  };
  private static final String[] FILTER_LABELS = {
      "All products", "Visible products", "Low stock", "Out of stock", "Hidden products",
      "Missing photo", "Best-before alerts"
  };

  private AdminInventoryScreens() {}

  public static View build(StoreActivity a) {
    LinearLayout page = column(a);
    page.setTag("admin_products");
    if (!isAdmin(a)) {
      title(page, "Admin access required", "Use your authorised store account.");
      return page;
    }
    add(page, AdminDesign.header(a, "Products", "Your catalog, prices and stock"));
    LinearLayout actions = row(a);
    actions.addView(AdminDesign.action(a, "Add product", "plus", true,
        () -> editProduct(a, new JSONObject())), new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams categoryLp = new LinearLayout.LayoutParams(0, -2, 1);
    categoryLp.leftMargin = dp(a, 8);
    actions.addView(AdminDesign.action(a, "Categories", "category", false,
        () -> categories(a)), categoryLp);
    add(page, actions);
    gap(page, 16);

    EditText search = field(a, "Search name, SKU or barcode");
    search.setTag("admin_product_search");
    search.setFilters(new InputFilter[] {new InputFilter.LengthFilter(150)});
    search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    search.setSingleLine(true);
    search.setTextSize(13);
    search.setBackgroundColor(android.graphics.Color.TRANSPARENT);
    search.setPadding(dp(a, 12), dp(a, 13), 0, dp(a, 13));
    search.setMinimumHeight(dp(a, 52));
    List<JSONObject> categories = new ArrayList<>();
    categories.add(Json.obj("id", "", "name", "All categories"));
    categories.addAll(mainCategories(a));
    final int[] filterIndex = {0}, categoryIndex = {0};
    final int[] chipFilters = {0, 2, 3, 4};
    String[] chipLabels = {"All products", "Low stock", "Out of stock", "Hidden"};
    TextView[] chips = new TextView[chipFilters.length];
    TextView filterSummary = text(a, "", 12, false, MUTED);
    filterSummary.setPadding(0, dp(a, 5), dp(a, 8), dp(a, 5));
    TextView clear = text(a, "Clear", 12, true, FOREST);
    clear.setGravity(Gravity.CENTER);
    clear.setMinHeight(dp(a, 48));
    clear.setMinimumWidth(dp(a, 48));
    clear.setPadding(dp(a, 12), dp(a, 8), 0, dp(a, 8));
    clear.setFocusable(true);
    LinearLayout list = column(a);
    final int[] offset = {0};
    final Runnable[] reload = new Runnable[1];
    reload[0] = () -> {
      String key = FILTER_KEYS[filterIndex[0]];
      for (int i = 0; i < chips.length; i++) {
        if (chips[i] == null) continue;
        boolean selected = chipFilters[i] == filterIndex[0];
        chips[i].setSelected(selected);
        chips[i].setTextColor(selected ? FOREST : MUTED);
        chips[i].setTypeface(android.graphics.Typeface.create("sans-serif",
            selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL));
        chips[i].setBackground(selected ? round(a, MINT, 22)
            : outlined(a, SURFACE_SOLID, LINE, 22));
        chips[i].setContentDescription(chipLabels[i] + (selected ? ", selected" : ""));
      }
      String summary = categories.get(categoryIndex[0]).optString("name");
      if (filterIndex[0] == 1 || filterIndex[0] >= 5)
        summary += " · " + FILTER_LABELS[filterIndex[0]];
      filterSummary.setText(summary);
      clear.setVisibility(filterIndex[0] != 0 || categoryIndex[0] != 0
          || !search.getText().toString().trim().isEmpty() ? View.VISIBLE : View.GONE);
      JSONObject filters = Json.obj("q", search.getText().toString().trim(), "filter", key,
          "category", categories.get(categoryIndex[0]).optString("id"),
          "offset", offset[0], "limit", PAGE_SIZE);
      AdminUi.load(a, list, "products", filters, result -> {
        List<JSONObject> products = Json.list(result, "items");
        int total = result.optInt("total"), start = result.optInt("offset", offset[0]);
        int end = start + products.size();
        LinearLayout caption = row(a);
        caption.addView(text(a, "Inventory", 17, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
        caption.addView(text(a, total == 0 ? "0 results" : (start + 1) + "–" + end + " of " + total,
            12, false, MUTED), new LinearLayout.LayoutParams(-2, -2));
        add(list, caption);
        gap(list, 14);
        if (products.isEmpty()) {
          LinearLayout empty = AdminDesign.panel(a);
          add(empty, text(a, "No matching products", 16, true, INK));
          gap(empty, 6);
          add(empty, text(a, "Try another name or barcode, or clear the selected filters.", 13, false, MUTED));
          gap(empty, 14);
          add(empty, AdminDesign.action(a, "Clear filters", "refresh", false, () -> {
            filterIndex[0] = categoryIndex[0] = offset[0] = 0;
            search.setText("");
            reload[0].run();
          }));
          add(list, empty);
        }
        for (JSONObject product : products) {
          add(list, productRow(a, product));
          gap(list, 12);
        }
        addPager(a, list, start, products.size(), total, offset, reload[0]);
      });
    };
    Runnable applySearch = () -> {
      a.hideKeyboard();
      offset[0] = 0;
      reload[0].run();
    };
    LinearLayout searchRow = row(a), searchBox = row(a);
    searchBox.setBackground(outlined(a, AdminDesign.mutedSurface(a), LINE, 14));
    searchBox.addView(search, new LinearLayout.LayoutParams(0, -2, 1));
    searchBox.addView(iconControl(a, "search", "Search products", applySearch),
        new LinearLayout.LayoutParams(dp(a, 48), dp(a, 52)));
    searchRow.addView(searchBox, new LinearLayout.LayoutParams(0, -2, 1));
    View filterControl = iconControl(a, "filter", "Filter products by stock and category", () -> {
      LinearLayout form = column(a);
      Spinner filter = select(form, "Stock and visibility", FILTER_LABELS);
      filter.setSelection(filterIndex[0]);
      Spinner category = select(form, "Category", names(categories));
      category.setSelection(categoryIndex[0]);
      gap(form, 8);
      add(form, text(a, "Filters apply to the full inventory, including products on other pages.", 12, false, MUTED));
      a.showDialog("Filter products", form, "Apply filters", () -> {
        filterIndex[0] = Math.max(0, filter.getSelectedItemPosition());
        categoryIndex[0] = Math.max(0, category.getSelectedItemPosition());
        offset[0] = 0;
        reload[0].run();
      });
    });
    filterControl.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
    LinearLayout.LayoutParams filterLp = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52));
    filterLp.leftMargin = dp(a, 8);
    searchRow.addView(filterControl, filterLp);
    add(page, searchRow);
    search.setOnEditorActionListener((v, actionId, event) -> {
      if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
      applySearch.run();
      return true;
    });
    gap(page, 10);
    HorizontalScrollView chipScroll = new HorizontalScrollView(a);
    chipScroll.setHorizontalScrollBarEnabled(false);
    LinearLayout chipRow = row(a);
    for (int i = 0; i < chipFilters.length; i++) {
      final int selectedFilter = chipFilters[i];
      TextView chip = text(a, chipLabels[i], 12, false, MUTED);
      chip.setSingleLine(true);
      chip.setGravity(Gravity.CENTER);
      chip.setMinHeight(dp(a, 48));
      chip.setPadding(dp(a, 16), dp(a, 9), dp(a, 16), dp(a, 9));
      chip.setFocusable(true);
      chip.setOnClickListener(v -> {
        filterIndex[0] = selectedFilter;
        offset[0] = 0;
        reload[0].run();
      });
      chips[i] = chip;
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) lp.leftMargin = dp(a, 8);
      chipRow.addView(chip, lp);
    }
    chipScroll.addView(chipRow);
    add(page, chipScroll);
    LinearLayout summaryRow = row(a);
    summaryRow.setMinimumHeight(dp(a, 40));
    summaryRow.addView(filterSummary, new LinearLayout.LayoutParams(0, -2, 1));
    clear.setOnClickListener(v -> {
      search.setText("");
      filterIndex[0] = categoryIndex[0] = offset[0] = 0;
      reload[0].run();
    });
    summaryRow.addView(clear, new LinearLayout.LayoutParams(-2, -2));
    add(page, summaryRow);
    gap(page, 6);
    add(page, list);
    reload[0].run();
    return page;
  }

  private static View productRow(StoreActivity a, JSONObject product) {
    LinearLayout panel = AdminDesign.panel(a);
    LinearLayout heading = row(a);
    heading.setGravity(Gravity.TOP);
    StoreImage photo = StoreImage.product(a, product);
    photo.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
    photo.setPadding(dp(a, 5), dp(a, 5), dp(a, 5), dp(a, 5));
    photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
    photo.setContentDescription("Edit " + product.optString("name"));
    photo.setFocusable(true);
    heading.addView(photo, new LinearLayout.LayoutParams(dp(a, 76), dp(a, 76)));
    LinearLayout copy = column(a);
    TextView name = text(a, product.optString("name"), 15, true, INK);
    name.setMaxLines(2);
    name.setEllipsize(TextUtils.TruncateAt.END);
    name.setContentDescription(product.optString("name"));
    add(copy, name);
    gap(copy, 4);
    add(copy, text(a, product.optString("unit"), 12, false, MUTED));
    gap(copy, 6);
    add(copy, text(a, money(product.optDouble("price")), 18, true, INK));
    String sku = product.optString("sku").trim();
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
    cp.leftMargin = dp(a, 12);
    heading.addView(copy, cp);
    add(panel, heading);
    gap(panel, 14);
    int stock = product.optInt("stock"), level = product.optInt("reorder_level", 5);
    boolean active = product.optBoolean("active", true);
    String stockState = !active ? "Hidden" : stock == 0 ? "Out of stock" : stock <= level ? "Low stock" : "In stock";
    int stockColor = !active ? MUTED : stock == 0 ? DANGER : stock <= level ? GOLD : FOREST;
    LinearLayout stockRow = row(a);
    stockRow.addView(AdminDesign.badge(a, stockState, stockColor), new LinearLayout.LayoutParams(-2, -2));
    TextView quantity = text(a, stock + (stock == 1 ? " pack" : " packs"), 13, true, INK);
    quantity.setGravity(Gravity.END);
    stockRow.addView(quantity, new LinearLayout.LayoutParams(0, -2, 1));
    add(panel, stockRow);
    gap(panel, 8);
    add(panel, text(a, (sku.isEmpty() ? "Product #" + product.optLong("id") : "SKU " + sku)
        + " · Reorder at " + level, 11, false, MUTED));
    gap(panel, 4);
    add(panel, text(a, product.isNull("cost_price") || !product.has("cost_price")
        ? "Buying cost not recorded" : "Buying cost · " + money(product.optDouble("cost_price")) + " / pack",
        12, false, MUTED));
    List<String> flags = new ArrayList<>();
    if (product.optString("image_url").trim().isEmpty()) flags.add("Photo missing");
    if (product.optBoolean("reference_photo")) flags.add("Reference photo");
    if (product.optBoolean("sample_price")) flags.add("Price needs review");
    if (product.optBoolean("sample_stock")) flags.add("Stock needs review");
    if (!flags.isEmpty()) {
      gap(panel, 4);
      add(panel, text(a, String.join(" · ", flags), 11, false, MUTED));
    }
    String expiry = value(product, "expiry_date");
    if (!expiry.isEmpty()) {
      boolean soon = false;
      try { soon = !LocalDate.parse(expiry).isAfter(LocalDate.now(AdminUi.STORE_ZONE).plusDays(7)); }
      catch (RuntimeException ignored) { }
      add(panel, text(a, "Best before " + expiry + " · manually maintained", 11, false, soon ? DANGER : MUTED));
    }
    gap(panel, 14);
    LinearLayout actions = row(a);
    actions.addView(AdminDesign.action(a, "Edit", "products", false, () -> editProduct(a, product)),
        new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams stockLp = new LinearLayout.LayoutParams(0, -2, 1);
    stockLp.leftMargin = dp(a, 8);
    actions.addView(AdminDesign.action(a, "Stock", "stock", false, () -> stockAdjustment(a, product)), stockLp);
    LinearLayout.LayoutParams historyLp = new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48));
    historyLp.leftMargin = dp(a, 8);
    View history = iconControl(a, "clock", "Stock history for " + product.optString("name"),
        () -> stockHistory(a, product));
    history.setBackground(outlined(a, SURFACE_SOLID, LINE, 12));
    actions.addView(history, historyLp);
    add(panel, actions);
    photo.setOnClickListener(v -> editProduct(a, product));
    name.setOnClickListener(v -> editProduct(a, product));
    return panel;
  }

  private static View iconControl(StoreActivity a, String name, String description, Runnable action) {
    FrameLayout button = new FrameLayout(a);
    button.setMinimumHeight(dp(a, 48));
    button.setMinimumWidth(dp(a, 48));
    button.addView(AdminDesign.icon(a, name, FOREST),
        new FrameLayout.LayoutParams(dp(a, 22), dp(a, 22), Gravity.CENTER));
    button.setFocusable(true);
    button.setContentDescription(description);
    button.setOnClickListener(v -> action.run());
    return button;
  }

  /** Existing products must come from the admin products query so their private version is present. */
  public static void editProduct(StoreActivity a, JSONObject product) {
    if (!isAdmin(a)) { a.toast("Admin access required."); return; }
    boolean existing = product.optLong("id") > 0;
    if (existing && !product.has("version")) {
      a.toast("Open the product from Products to load its current stock and cost details.");
      a.navigate("AdminProducts");
      return;
    }
    List<JSONObject> categories = mainCategories(a);
    if (categories.isEmpty()) {
      a.toast("Create a main category before adding a product.");
      categories(a);
      return;
    }
    String requestId = AdminUi.requestId();
    LinearLayout form = column(a);
    EditText name = limitedInput(form, "Product name", value(product, "name"), 150);
    EditText nameBn = limitedInput(form, "Bangla name (optional)", value(product, "nameBn"), 150);
    EditText description = limitedInput(form, "Description", value(product, "description"), 2000);
    description.setSingleLine(false);
    description.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    description.setMinLines(3);
    description.setMaxLines(8);
    description.setGravity(Gravity.TOP | Gravity.START);

    Spinner category = select(form, "Main category", names(categories));
    selectId(category, categories, product.optString("category"));
    List<JSONObject> children = new ArrayList<>();
    Spinner subcategory = select(form, "Subcategory", new String[] {"None"});
    Runnable populate = () -> {
      children.clear();
      children.add(Json.obj("id", "", "name", "None"));
      String parent = selected(categories, category).optString("id");
      for (JSONObject c : Json.list(a.data(), "categories"))
        if (parent.equals(c.optString("parent_id"))) children.add(c);
      subcategory.setAdapter(new ArrayAdapter<>(a, android.R.layout.simple_spinner_dropdown_item, names(children)));
      if (parent.equals(product.optString("category"))) selectId(subcategory, children, product.optString("subcategory"));
    };
    category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
      public void onNothingSelected(AdapterView<?> parent) {}
      public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { populate.run(); }
    });
    populate.run();
    EditText brand = limitedInput(form, "Brand", value(product, "brand"), 80);
    EditText unit = limitedInput(form, "Selling pack / unit", existing ? value(product, "unit") : "1 pc", 40);
    EditText sku = limitedInput(form, "SKU (optional)", value(product, "sku"), 80);
    EditText barcode = limitedInput(form, "Barcode (optional)", value(product, "barcode"), 80);
    EditText price = AdminUi.decimalInput(form, "Selling price per pack (BDT)", value(product, "price"));
    EditText oldPrice = AdminUi.decimalInput(form, "Original price (0 = no offer)",
        value(product, "old_price").isEmpty() ? "0" : value(product, "old_price"));
    EditText cost = AdminUi.decimalInput(form, "Buying cost per pack (blank = unknown)", value(product, "cost_price"));
    add(form, text(a, "Buying cost is visible only to store admins. Supplier receipts update this cost.", 12, false, MUTED));
    gap(form, 12);
    EditText initialStock;
    if (existing) {
      add(form, text(a, "Available stock: " + product.optInt("stock") + " packs", 14, true, INK));
      add(form, text(a, "Use Adjust stock or Purchases to change stock; editing details keeps the current quantity.", 12, false, MUTED));
      gap(form, 12);
      initialStock = null;
    } else {
      initialStock = limitedInput(form, "Opening stock (packs)", "0", 7);
      initialStock.setInputType(InputType.TYPE_CLASS_NUMBER);
    }
    EditText reorder = limitedInput(form, "Low-stock / reorder level (packs)", product.optString("reorder_level", "5"), 7);
    reorder.setInputType(InputType.TYPE_CLASS_NUMBER);
    EditText expiry = limitedInput(form, "Earliest best-before date (optional, YYYY-MM-DD)", value(product, "expiry_date"), 10);
    expiry.setInputType(InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_DATE);
    add(form, link(a, "Choose best-before date", () -> datePicker(a, expiry)));
    add(form, text(a, "Use the earliest date still in stock. Review it after stock changes.", 12, false, MUTED));
    gap(form, 12);
    EditText image = limitedInput(form, "Product photo HTTPS URL", value(product, "image_url"), 2048);
    image.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
    add(form, link(a, "Upload product photo", () -> a.pickImage(image::setText)));
    gap(form, 12);
    Switch active = toggle(a, "Visible to customers", product.optBoolean("active", true));
    add(form, active);
    section(form, "Review product information");
    add(form, text(a, "Mark a check only after verifying the actual product, selling price or physical stock.", 12, false, MUTED));
    CheckBox verifiedPrice = check(a, "I verified this selling price");
    CheckBox verifiedStock = check(a, "I checked the physical stock");
    CheckBox verifiedPhoto = check(a, "This photo matches the exact product / pack");
    add(form, verifiedPrice);
    add(form, verifiedStock);
    add(form, verifiedPhoto);
    a.showDialog(existing ? "Edit product" : "New product", form, "Save product", () -> {
      BigDecimal selling = AdminUi.decimal(price, "Selling price", false);
      BigDecimal original = AdminUi.decimal(oldPrice, "Original price", true);
      BigDecimal buying = cost.getText().toString().trim().isEmpty() ? null
          : AdminUi.decimal(cost, "Buying cost", true);
      requireMoneyLimit(selling, "Selling price");
      requireMoneyLimit(original, "Original price");
      if (buying != null) requireMoneyLimit(buying, "Buying cost");
      if (original.signum() > 0 && original.compareTo(selling) < 0)
        throw new IllegalArgumentException("Original price must be 0 or at least the selling price.");
      String imageUrl = secureImage(image.getText().toString());
      if (verifiedPhoto.isChecked() && imageUrl.isEmpty())
        throw new IllegalArgumentException("Add a product photo before marking it as verified.");
      String expiryText = expiry.getText().toString().trim();
      if (!expiryText.isEmpty()) {
        try { LocalDate.parse(expiryText); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Use a valid best-before date: YYYY-MM-DD."); }
      }
      JSONObject selectedCategory = selected(categories, category);
      JSONObject payload = Json.obj("id", product.optLong("id"), "name", required(name, "Product name"),
          "nameBn", nameBn.getText().toString().trim(), "description", description.getText().toString().trim(),
          "category", selectedCategory.optString("id"), "subcategory", selected(children, subcategory).optString("id"),
          "brand", brand.getText().toString().trim(), "unit", required(unit, "Selling pack"),
          "sku", sku.getText().toString().trim(), "barcode", barcode.getText().toString().trim(),
          "price", selling, "old_price", original, "cost_price", buying == null ? JSONObject.NULL : buying,
          "reorder_level", AdminUi.integer(reorder, "Reorder level", 0, 1000000),
          "expiry_date", expiryText.isEmpty() ? JSONObject.NULL : expiryText,
          "image_url", imageUrl, "active", active.isChecked(),
          "icon", product.optString("icon", selectedCategory.optString("icon", "basket")),
          "verify_price", verifiedPrice.isChecked(), "verify_stock", verifiedStock.isChecked(),
          "verify_photo", verifiedPhoto.isChecked());
      if (existing) Json.put(payload, "version", product.optLong("version"));
      else Json.put(payload, "initial_stock", AdminUi.integer(initialStock, "Opening stock", 0, 1000000));
      AdminUi.submit(a, "product.save", payload, requestId);
    });
  }

  public static void stockAdjustment(StoreActivity a, JSONObject product) {
    if (!isAdmin(a)) { a.toast("Admin access required."); return; }
    String requestId = AdminUi.requestId();
    int currentStock = product.optInt("stock");
    LinearLayout form = column(a);
    add(form, text(a, product.optString("name"), 17, true, INK));
    gap(form, 6);
    add(form, text(a, "Current stock: " + currentStock + " packs", 14, true, INK));
    gap(form, 8);
    add(form, text(a, "Use Purchases for supplier deliveries so the invoice and buying cost are recorded.", 12, false, MUTED));
    gap(form, 12);
    EditText delta = limitedInput(form, "Change in packs (+10 or -2)", "", 8);
    delta.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
    TextView after = text(a, "Enter the stock difference.", 13, true, MUTED);
    add(form, after);
    gap(form, 12);
    Spinner reasonType = select(form, "Reason", new String[] {"Stock count correction", "Damaged stock", "Expired stock", "Other"});
    EditText reason = limitedInput(form, "Reason / count reference", "", 300);
    delta.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int start, int count, int afterCount) {}
      public void onTextChanged(CharSequence s, int start, int before, int count) {
        try {
          long balance = currentStock + Long.parseLong(s.toString().trim());
          after.setText("Stock after adjustment: " + balance + " packs");
          after.setTextColor(balance < 0 || balance > 1000000 ? DANGER : INK);
        } catch (NumberFormatException e) { after.setText("Enter a whole-number stock difference."); after.setTextColor(MUTED); }
      }
      public void afterTextChanged(android.text.Editable e) {}
    });
    a.showDialog("Adjust stock", form, "Record adjustment", () -> {
      int change = AdminUi.integer(delta, "Stock change", -1000000, 1000000);
      if (change == 0) throw new IllegalArgumentException("Enter a nonzero stock change.");
      if ((reasonType.getSelectedItemPosition() == 1 || reasonType.getSelectedItemPosition() == 2) && change > 0)
        throw new IllegalArgumentException("Use a negative stock change for damaged or expired items.");
      if (currentStock + change < 0 || currentStock + change > 1000000)
        throw new IllegalArgumentException("Stock after adjustment must be between 0 and 1,000,000 packs.");
      String why = reasonType.getSelectedItem().toString() + ": " + required(reason, "Reason");
      AdminUi.submit(a, "stock.adjust", Json.obj("product_id", product.optLong("id"),
          "delta", change, "expected_stock", currentStock, "reason", why), requestId);
    });
  }

  public static void stockHistory(StoreActivity a, JSONObject product) {
    if (!isAdmin(a)) { a.toast("Admin access required."); return; }
    LinearLayout content = column(a);
    add(content, text(a, product.optString("name"), 16, true, INK));
    gap(content, 12);
    LinearLayout list = column(a);
    add(content, list);
    int[] offset = {0};
    Runnable[] reload = new Runnable[1];
    reload[0] = () -> AdminUi.load(a, list, "stock_movements",
        Json.obj("product_id", product.optLong("id"), "offset", offset[0], "limit", PAGE_SIZE), result -> {
          List<JSONObject> rows = Json.list(result, "items");
          if (rows.isEmpty()) AdminUi.empty(list, "No stock movements have been recorded yet.");
          for (JSONObject movement : rows) {
            LinearLayout entry = card(a);
            int change = movement.optInt("delta");
            add(entry, text(a, (change >= 0 ? "+" : "") + change + " packs · balance " + movement.optInt("balance"),
                14, true, INK));
            gap(entry, 5);
            add(entry, text(a, movement.optString("reason"), 12, false, INK));
            add(entry, text(a, AdminUi.date(movement.optString("created_at")) + " · " + movement.optString("actor"),
                11, false, MUTED));
            add(list, entry);
            gap(list, 8);
          }
          addPager(a, list, result.optInt("offset", offset[0]), rows.size(), result.optInt("total"), offset, reload[0]);
        });
    a.showDialog("Stock history", content, "Done", () -> {});
    reload[0].run();
  }

  public static void categories(StoreActivity a) {
    if (!isAdmin(a)) { a.toast("Admin access required."); return; }
    LinearLayout content = column(a);
    add(content, button(a, "+ Add category", () -> {
      a.dismissDialogs();
      editCategory(a, new JSONObject());
    }));
    gap(content, 12);
    EditText search = field(a, "Search categories");
    add(content, search);
    gap(content, 12);
    LinearLayout list = column(a);
    add(content, list);
    List<JSONObject> categories = Json.list(a.data(), "categories");
    Runnable render = () -> {
      list.removeAllViews();
      String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
      int count = 0;
      for (JSONObject category : categories) {
        if (!(category.optString("name") + " " + category.optString("id")).toLowerCase(Locale.ROOT).contains(q)) continue;
        count++;
        String parentId = category.optString("parent_id");
        String parentName = parentId.isEmpty() ? "Main category" : "Under " + categoryName(categories, parentId);
        AdminUi.item(list, category.optString("name"), parentName + " · " + category.optString("id"), () -> {
          a.dismissDialogs();
          editCategory(a, category);
        });
      }
      if (count == 0) AdminUi.empty(list, "No matching categories.");
    };
    search.addTextChangedListener(new android.text.TextWatcher() {
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      public void onTextChanged(CharSequence s, int start, int before, int count) { render.run(); }
      public void afterTextChanged(android.text.Editable e) {}
    });
    render.run();
    a.showDialog("Categories", content, "Done", () -> {});
  }

  private static void editCategory(StoreActivity a, JSONObject category) {
    String requestId = AdminUi.requestId();
    boolean existing = !category.optString("id").isEmpty();
    LinearLayout form = column(a);
    EditText name = limitedInput(form, "Category name", category.optString("name"), 100);
    EditText id = limitedInput(form, "Category ID (leave blank to generate)", category.optString("id"), 80);
    id.setEnabled(!existing);
    List<JSONObject> parents = new ArrayList<>();
    parents.add(Json.obj("id", "", "name", "Main category"));
    for (JSONObject parent : mainCategories(a))
      if (!parent.optString("id").equals(category.optString("id"))) parents.add(parent);
    Spinner parent = select(form, "Group", names(parents));
    selectId(parent, parents, category.optString("parent_id"));
    String[] iconChoices = {"basket", "apple", "carrot", "rice", "eggs", "bread", "cookies", "tea",
        "fish", "spices", "oil", "baby", "diaper", "cleaning", "pet", "beauty", "fashion", "kitchen", "stationery", "toys", "gadgets"};
    List<String> iconKeys = new ArrayList<>();
    String currentIcon = category.optString("icon", "basket");
    if (currentIcon.trim().isEmpty()) currentIcon = "basket";
    iconKeys.add(currentIcon);
    for (String key : iconChoices) if (!iconKeys.contains(key)) iconKeys.add(key);
    Spinner icon = select(form, "Category illustration", iconKeys.toArray(new String[0]));
    if (existing) {
      add(form, text(a, "The category ID stays unchanged so existing products keep their category.", 12, false, MUTED));
      add(form, link(a, "Delete unused category", () -> {
        String deleteRequest = AdminUi.requestId();
        a.confirm("Delete category", "Delete “" + category.optString("name")
            + "”? Categories assigned to products or containing subcategories cannot be deleted.",
            () -> AdminUi.submit(a, "category.delete", Json.obj("id", category.optString("id")), deleteRequest));
      }));
    }
    a.showDialog(existing ? "Edit category" : "New category", form, "Save category", () -> {
      String slug = id.getText().toString().trim();
      if (!slug.isEmpty() && !slug.matches("[a-z0-9][a-z0-9_-]{0,79}"))
        throw new IllegalArgumentException("Category ID may use lowercase letters, numbers, - and _.");
      AdminUi.submit(a, "category.save", Json.obj("id", slug, "name", required(name, "Category name"),
          "parent_id", selected(parents, parent).optString("id"),
          "icon", iconKeys.get(Math.max(0, icon.getSelectedItemPosition()))), requestId);
    });
  }

  private static void addPager(StoreActivity a, LinearLayout parent, int start, int count, int total,
      int[] offset, Runnable reload) {
    if (total <= PAGE_SIZE && start == 0) return;
    gap(parent, 8);
    LinearLayout controls = row(a);
    View previous = AdminDesign.action(a, "Previous", "arrow_up", false,
        () -> { offset[0] = Math.max(0, start - PAGE_SIZE); reload.run(); });
    previous.setEnabled(start > 0);
    previous.setAlpha(start > 0 ? 1f : 0.4f);
    View next = AdminDesign.action(a, "Next", "arrow_down", false,
        () -> { offset[0] = start + PAGE_SIZE; reload.run(); });
    boolean hasNext = start + count < total && start + PAGE_SIZE <= 100000;
    next.setEnabled(hasNext);
    next.setAlpha(hasNext ? 1f : 0.4f);
    controls.addView(previous, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
    np.leftMargin = dp(a, 12);
    controls.addView(next, np);
    add(parent, controls);
  }

  private static boolean isAdmin(StoreActivity a) {
    return !a.demo() && "ADMIN".equals(Json.object(a.data(), "profile").optString("role"));
  }

  private static List<JSONObject> mainCategories(StoreActivity a) {
    List<JSONObject> categories = Json.list(a.data(), "categories");
    categories.removeIf(c -> !c.optString("parent_id").isEmpty());
    return categories;
  }

  private static String[] names(List<JSONObject> values) {
    String[] result = new String[values.size()];
    for (int i = 0; i < values.size(); i++) result[i] = values.get(i).optString("name");
    return result;
  }

  private static JSONObject selected(List<JSONObject> values, Spinner spinner) {
    int position = spinner.getSelectedItemPosition();
    if (position < 0 || position >= values.size()) throw new IllegalArgumentException("Choose a valid category.");
    return values.get(position);
  }

  private static void selectId(Spinner spinner, List<JSONObject> values, String id) {
    for (int i = 0; i < values.size(); i++) {
      if (id.equals(values.get(i).optString("id"))) { spinner.setSelection(i); return; }
    }
    spinner.setSelection(0);
  }

  private static String categoryName(List<JSONObject> categories, String id) {
    for (JSONObject category : categories) if (id.equals(category.optString("id"))) return category.optString("name");
    return id;
  }

  private static EditText limitedInput(LinearLayout parent, String label, String value, int length) {
    EditText field = input(parent, label, value);
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(length)});
    return field;
  }

  private static String value(JSONObject data, String key) {
    return !data.has(key) || data.isNull(key) ? "" : data.optString(key);
  }

  private static String required(EditText input, String label) {
    return Json.required(input.getText().toString(), label);
  }

  private static CheckBox check(StoreActivity a, String label) {
    CheckBox check = new CheckBox(a);
    check.setText(label);
    check.setTextColor(INK);
    check.setTextSize(13);
    check.setMinimumHeight(dp(a, 48));
    return check;
  }

  private static Switch toggle(StoreActivity a, String label, boolean checked) {
    Switch toggle = new Switch(a);
    toggle.setText(label);
    toggle.setTextColor(INK);
    toggle.setTextSize(14);
    toggle.setChecked(checked);
    toggle.setMinimumHeight(dp(a, 48));
    return toggle;
  }

  private static void requireMoneyLimit(BigDecimal amount, String label) {
    if (amount.compareTo(MAX_PRICE) > 0) throw new IllegalArgumentException(label + " must be at most ৳10,000,000.");
  }

  private static String secureImage(String raw) {
    String value = raw.trim();
    if (value.isEmpty()) return value;
    try {
      URI uri = new URI(value);
      if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null)
        throw new IllegalArgumentException();
    } catch (Exception e) { throw new IllegalArgumentException("Use a valid HTTPS product photo URL."); }
    return value;
  }

  private static void datePicker(StoreActivity a, EditText target) {
    LocalDate chosen;
    try { chosen = LocalDate.parse(target.getText().toString()); }
    catch (RuntimeException e) { chosen = LocalDate.now(java.time.ZoneId.of("Asia/Dhaka")); }
    DatePickerDialog picker = new DatePickerDialog(a, (view, year, month, day) ->
        target.setText(LocalDate.of(year, month + 1, day).toString()),
        chosen.getYear(), chosen.getMonthValue() - 1, chosen.getDayOfMonth());
    a.registerDialog(picker);
    picker.setOnDismissListener(d -> a.unregisterDialog(picker));
    picker.show();
  }
}
