/* @author Smart Store team */
package member1backend;

import static member5core.Ui.*;

import android.app.AlertDialog;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.Window;
import android.widget.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import member3catalog.ProductSearch;
import member5core.StoreActivity;
import org.json.JSONArray;
import org.json.JSONObject;

/** Supplier, receiving and expense ledgers. All writes use the authorised admin RPC. */
public final class AdminOperationsScreens {
  private static final int PAGE_SIZE = 30;
  private static final String[] METHODS = {"CASH", "BKASH", "NAGAD", "BANK", "CARD", "OTHER"};
  private static final String[] EXPENSE_CATEGORIES = {
      "Rent", "Utilities", "Salary", "Delivery", "Packaging", "Maintenance", "Other"};

  private AdminOperationsScreens() {}

  public static View build(StoreActivity a, String section) {
    LinearLayout page = column(a);
    page.setTag("admin_operations_" + section);
    if (!"ADMIN".equals(Json.object(a.data(), "profile").optString("role"))) {
      title(page, "Admin access required", "Sign in with an approved store account.");
      return page;
    }
    title(page, heading(section), subtitle(section));
    if ("suppliers".equals(section)) {
      add(page, button(a, "+ Add supplier", () -> supplierForm(a, new JSONObject())));
    } else if ("purchases".equals(section)) {
      add(page, button(a, "Receive a purchase", () -> purchaseForm(a)));
    } else if ("expenses".equals(section)) {
      add(page, button(a, "+ Record expense", () -> expenseForm(a)));
    }
    gap(page, 12);
    boolean searchable = !"audit".equals(section) && !"stock_movements".equals(section);
    EditText search = field(a, searchHint(section));
    search.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(150)});
    if (searchable) add(page, search);
    boolean dated = "purchases".equals(section) || "expenses".equals(section)
        || "stock_movements".equals(section) || "audit".equals(section);
    EditText from = dated ? AdminUi.dateInput(page, "From date (optional)", "") : null;
    EditText to = dated ? AdminUi.dateInput(page, "To date (optional)", "") : null;
    Switch includeVoided = new Switch(a);
    if ("expenses".equals(section)) {
      includeVoided.setText("Include voided expenses");
      includeVoided.setTextColor(INK);
      includeVoided.setMinHeight(dp(a, 48));
      add(page, includeVoided);
    }
    int[] offset = {0};
    TextView count = text(a, "", 12, false, MUTED);
    LinearLayout rows = column(a);
    Runnable[] reload = new Runnable[1];
    reload[0] = () -> {
      try {
        JSONObject filters = Json.obj("offset", offset[0], "limit", PAGE_SIZE);
        if (searchable) Json.put(filters, "q", search.getText().toString().trim());
        if (dated) addDateFilters(filters, from, to);
        if ("expenses".equals(section)) Json.put(filters, "include_voided", includeVoided.isChecked());
        AdminUi.load(a, rows, section, filters, result -> {
          rows.removeAllViews();
          List<JSONObject> entries = Json.list(result, "items");
          int total = result.optInt("total"), start = entries.isEmpty() ? 0 : offset[0] + 1;
          int end = entries.isEmpty() ? 0 : offset[0] + entries.size();
          count.setText(start + "–" + end + " of " + total);
          if (entries.isEmpty()) AdminUi.empty(rows, "No records match these filters.");
          for (JSONObject item : entries) renderEntry(a, rows, section, item);
          addPager(a, rows, offset, entries.size(), total, reload[0]);
        });
      } catch (IllegalArgumentException error) {
        a.toast(error.getMessage());
      }
    };
    add(page, button(a, searchable ? "Search / refresh" : "Apply dates / refresh", () -> {
      offset[0] = 0;
      reload[0].run();
    }));
    add(page, link(a, "Clear filters", () -> {
      search.setText("");
      if (from != null) from.setText("");
      if (to != null) to.setText("");
      includeVoided.setChecked(false);
      offset[0] = 0;
      reload[0].run();
    }));
    gap(page, 12);
    add(page, count);
    gap(page, 8);
    add(page, rows);
    reload[0].run();
    return page;
  }

  private static String heading(String section) {
    switch (section) {
      case "suppliers": return "Suppliers";
      case "purchases": return "Purchases & receiving";
      case "expenses": return "Store expenses";
      case "customers": return "Customers";
      case "stock_movements": return "Stock movement history";
      case "audit": return "Admin activity";
      default: return "Store operations";
    }
  }

  private static String subtitle(String section) {
    switch (section) {
      case "suppliers": return "Supplier contacts and active purchasing partners.";
      case "purchases": return "Receive actual goods, record buying cost and track supplier dues.";
      case "expenses": return "Keep operating costs with dates and correction history.";
      case "customers": return "Customer contacts and recorded order history.";
      case "stock_movements": return "Recorded stock changes from the admin update onward.";
      case "audit": return "Recorded admin actions; historical activity is not invented.";
      default: return "Manage your store records.";
    }
  }

  private static String searchHint(String section) {
    if ("purchases".equals(section)) return "Find invoice or supplier";
    if ("customers".equals(section)) return "Find customer name, phone or email";
    if ("expenses".equals(section)) return "Find expense category or note";
    return "Find supplier name, phone or email";
  }

  private static void addDateFilters(JSONObject filters, EditText from, EditText to) {
    String start = checkedDate(from.getText().toString(), "From date", true);
    String end = checkedDate(to.getText().toString(), "To date", true);
    if (!start.isEmpty() && !end.isEmpty() && start.compareTo(end) > 0)
      throw new IllegalArgumentException("From date must be before or equal to To date.");
    if (!start.isEmpty()) Json.put(filters, "from", start);
    if (!end.isEmpty()) Json.put(filters, "to", end);
  }

  private static String checkedDate(String value, String label, boolean optional) {
    String date = value.trim();
    if (optional && date.isEmpty()) return "";
    try {
      if (!date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw new DateTimeParseException("Date", date, 0);
      LocalDate.parse(date);
      return date;
    } catch (DateTimeParseException error) {
      throw new IllegalArgumentException(label + " must be YYYY-MM-DD.");
    }
  }

  private static void addPager(StoreActivity a, LinearLayout target, int[] offset,
      int returned, int total, Runnable reload) {
    if (offset[0] == 0 && returned >= total) return;
    gap(target, 10);
    LinearLayout pager = row(a);
    Button previous = button(a, "Previous", () -> {
      offset[0] = Math.max(0, offset[0] - PAGE_SIZE);
      reload.run();
    });
    previous.setEnabled(offset[0] > 0);
    previous.setAlpha(previous.isEnabled() ? 1f : 0.45f);
    pager.addView(previous, new LinearLayout.LayoutParams(0, -2, 1));
    Button next = button(a, "Next", () -> {
      offset[0] += PAGE_SIZE;
      reload.run();
    });
    next.setEnabled(offset[0] + returned < total && returned > 0);
    next.setAlpha(next.isEnabled() ? 1f : 0.45f);
    LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(0, -2, 1);
    np.leftMargin = dp(a, 10);
    pager.addView(next, np);
    add(target, pager);
  }

  private static void renderEntry(StoreActivity a, LinearLayout target, String section, JSONObject item) {
    switch (section) {
      case "suppliers":
        AdminUi.item(target, item.optString("name"),
            item.optString("phone") + " · " + (item.optBoolean("active", true) ? "Active" : "Inactive"),
            () -> supplierForm(a, item));
        break;
      case "purchases":
        AdminUi.item(target, "Invoice " + item.optString("invoice_no"),
            item.optString("supplier") + " · " + item.optString("purchase_date")
                + "\nTotal " + money(item.optDouble("total")) + " · Due " + money(item.optDouble("balance_due")),
            () -> purchaseDetails(a, item));
        break;
      case "expenses":
        AdminUi.item(target, item.optString("category") + " · " + money(item.optDouble("amount")),
            item.optString("expense_date") + (item.optBoolean("voided") ? " · Voided" : "")
                + "\n" + item.optString("note"), () -> expenseDetails(a, item));
        break;
      case "customers":
        AdminUi.item(target, item.optString("name", "Customer"),
            item.optString("phone") + "\n" + item.optInt("orders_count") + " orders · Delivered "
                + money(item.optDouble("delivered_total")), () -> customerDetails(a, item));
        break;
      case "stock_movements": {
        LinearLayout tile = card(a);
        add(tile, text(a, item.optString("product"), 15, true, INK));
        gap(tile, 5);
        int delta = item.optInt("delta");
        add(tile, text(a, (delta > 0 ? "+" : "") + delta + " packs · Balance " + item.optInt("balance"),
            14, true, delta < 0 ? DANGER : (isDark() ? INK : FOREST)));
        gap(tile, 5);
        add(tile, text(a, item.optString("reason"), 12, false, MUTED));
        add(tile, text(a, AdminUi.date(item.optString("created_at")) + " · " + item.optString("actor"),
            11, false, MUTED));
        add(target, tile);
        gap(target, 10);
        break;
      }
      case "audit": {
        LinearLayout tile = card(a);
        add(tile, text(a, item.optString("action"), 14, true, INK));
        gap(tile, 5);
        add(tile, text(a, item.optString("summary"), 12, false, INK));
        add(tile, text(a, "Record " + item.optString("entity_id") + " · " + item.optString("actor"),
            11, false, MUTED));
        add(tile, text(a, AdminUi.date(item.optString("created_at")), 11, false, MUTED));
        add(target, tile);
        gap(target, 10);
        break;
      }
      default:
        AdminUi.empty(target, "This section is unavailable.");
    }
  }

  private static void supplierForm(StoreActivity a, JSONObject supplier) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    EditText name = input(form, "Supplier name", supplier.optString("name"));
    EditText phone = input(form, "Phone", supplier.optString("phone"));
    phone.setInputType(InputType.TYPE_CLASS_PHONE);
    EditText email = input(form, "Email (optional)", supplier.optString("email"));
    email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    EditText address = input(form, "Address (optional)", supplier.optString("address"));
    address.setSingleLine(false);
    address.setMinLines(2);
    Switch active = new Switch(a);
    active.setText("Available for new purchases");
    active.setTextColor(INK);
    active.setMinHeight(dp(a, 48));
    active.setChecked(supplier.optBoolean("active", true));
    add(form, active);
    a.showDialog(supplier.optLong("id") > 0 ? "Edit supplier" : "Add supplier", form, "Save supplier", () -> {
      String mail = email.getText().toString().trim();
      if (!mail.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(mail).matches())
        throw new IllegalArgumentException("Enter a valid supplier email.");
      AdminUi.submit(a, "supplier.save", Json.obj(
          "id", supplier.optLong("id"), "version", supplier.optLong("version"),
          "name", Json.required(name.getText().toString(), "Supplier name"),
          "phone", phone.getText().toString().trim(), "email", mail,
          "address", address.getText().toString().trim(), "active", active.isChecked()), requestId);
    });
  }

  private static void purchaseForm(StoreActivity a) {
    LinearLayout form = column(a);
    final String requestId = AdminUi.requestId();
    JSONObject[] supplier = {null};
    Button chooseSupplier = button(a, "Choose supplier", () -> {});
    chooseSupplier.setOnClickListener(v -> supplierPicker(a, picked -> {
      supplier[0] = picked;
      chooseSupplier.setText(picked.optString("name") + "  ›");
    }));
    add(form, chooseSupplier);
    gap(form, 12);
    EditText invoice = input(form, "Supplier invoice number", "");
    EditText date = AdminUi.dateInput(form, "Purchase date", AdminUi.today());
    List<PurchaseLine> lines = new ArrayList<>();
    LinearLayout lineViews = column(a);
    TextView summary = text(a, "Total: ৳0", 18, true, INK);
    EditText paid = AdminUi.decimalInput(form, "Paid now (BDT; 0 if unpaid)", "0");
    Spinner method = select(form, "Payment method", METHODS);
    EditText reference = input(form, "Payment reference (optional)", "");
    EditText notes = input(form, "Invoice notes (optional)", "");
    notes.setSingleLine(false);
    Runnable updateTotal = () -> {
      try {
        BigDecimal total = purchaseTotal(lines, false);
        BigDecimal paidNow = rawDecimal(paid.getText().toString());
        if (paidNow.signum() < 0 || paidNow.compareTo(total) > 0) {
          summary.setText("Total " + money(total.doubleValue()) + "\nPaid amount must be between 0 and total.");
        } else {
          summary.setText("Total " + money(total.doubleValue()) + "\nSupplier due "
              + money(total.subtract(paidNow).doubleValue()));
        }
      } catch (IllegalArgumentException invalid) {
        summary.setText("Complete each quantity and buying price to review the total.");
      }
    };
    paid.addTextChangedListener(watcher(updateTotal));
    add(form, button(a, "+ Add product line", () -> {
      if (lines.size() >= 50) { a.toast("A purchase can contain up to 50 products."); return; }
      productPicker(a, picked -> {
        for (PurchaseLine line : lines) {
          if (line.product.optLong("id") == picked.optLong("id")) {
            a.toast("This product is already on the invoice. Edit its quantity.");
            return;
          }
        }
        PurchaseLine line = new PurchaseLine(a, picked);
        lines.add(line);
        lineViews.addView(line.view);
        line.quantity.addTextChangedListener(watcher(updateTotal));
        line.cost.addTextChangedListener(watcher(updateTotal));
        line.remove.setOnClickListener(v -> {
          lines.remove(line);
          lineViews.removeView(line.view);
          updateTotal.run();
        });
        updateTotal.run();
      });
    }));
    gap(form, 10);
    add(form, lineViews);
    gap(form, 12);
    add(form, summary);
    gap(form, 8);
    add(form, text(a, "Quantities are store packs, not individual grams or millilitres. Receiving adds stock and records buying cost.",
        12, false, MUTED));
    CheckBox received = new CheckBox(a);
    received.setText("I checked this invoice and received these goods");
    received.setTextColor(INK);
    received.setMinHeight(dp(a, 48));
    add(form, received);
    a.showDialog("Receive purchase", form, "Receive stock & save", () -> {
      if (supplier[0] == null) throw new IllegalArgumentException("Choose a supplier.");
      if (lines.isEmpty()) throw new IllegalArgumentException("Add at least one product line.");
      if (!received.isChecked()) throw new IllegalArgumentException("Confirm that these goods were received.");
      BigDecimal total = purchaseTotal(lines, true);
      BigDecimal paidNow = AdminUi.decimal(paid, "Paid amount", true);
      if (paidNow.compareTo(total) > 0) throw new IllegalArgumentException("Paid amount cannot exceed invoice total.");
      JSONArray items = new JSONArray();
      for (PurchaseLine line : lines) {
        items.put(Json.obj("product_id", line.product.optLong("id"),
            "quantity", AdminUi.integer(line.quantity, "Quantity", 1, 1000000),
            "unit_cost", AdminUi.decimal(line.cost, "Buying price", false)));
      }
      AdminUi.submit(a, "purchase.receive", Json.obj(
          "supplier_id", supplier[0].optLong("id"),
          "invoice_no", Json.required(invoice.getText().toString(), "Invoice number"),
          "purchase_date", checkedDate(date.getText().toString(), "Purchase date", false),
          "items", items, "paid_amount", paidNow,
          "method", METHODS[method.getSelectedItemPosition()],
          "reference", reference.getText().toString().trim(), "notes", notes.getText().toString().trim()), requestId);
    });
  }

  private static final class PurchaseLine {
    final JSONObject product;
    final LinearLayout view;
    final EditText quantity, cost;
    final TextView remove;
    PurchaseLine(StoreActivity a, JSONObject product) {
      this.product = product;
      view = card(a);
      add(view, text(a, product.optString("name"), 14, true, INK));
      add(view, text(a, "Pack: " + product.optString("unit", "1 pc"), 12, false, MUTED));
      gap(view, 10);
      quantity = input(view, "Number of packs received", "1");
      quantity.setInputType(InputType.TYPE_CLASS_NUMBER);
      cost = AdminUi.decimalInput(view, "Buying price per pack (BDT)", "");
      remove = link(a, "Remove this line", () -> {});
      remove.setTextColor(DANGER);
      add(view, remove);
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
      lp.bottomMargin = dp(a, 10);
      view.setLayoutParams(lp);
    }
  }

  private static BigDecimal purchaseTotal(List<PurchaseLine> lines, boolean validate) {
    BigDecimal total = BigDecimal.ZERO;
    for (PurchaseLine line : lines) {
      int quantity;
      BigDecimal cost;
      if (validate) {
        quantity = AdminUi.integer(line.quantity, "Quantity", 1, 1000000);
        cost = AdminUi.decimal(line.cost, "Buying price", false);
      } else {
        String q = latinDigits(line.quantity.getText().toString());
        if (!q.matches("[0-9]{1,7}")) throw new IllegalArgumentException("Quantity");
        quantity = Integer.parseInt(q);
        if (quantity < 1 || quantity > 1000000) throw new IllegalArgumentException("Quantity");
        cost = rawDecimal(line.cost.getText().toString());
        if (cost.signum() <= 0) throw new IllegalArgumentException("Buying price");
      }
      total = total.add(cost.multiply(BigDecimal.valueOf(quantity)));
    }
    return total;
  }

  private static String latinDigits(String value) {
    String result = value.trim();
    for (int i = 0; i < 10; i++) result = result.replace((char) ('০' + i), (char) ('0' + i));
    return result;
  }

  private static BigDecimal rawDecimal(String value) {
    String number = latinDigits(value);
    if (!number.matches("[0-9]{1,10}(\\.[0-9]{1,2})?"))
      throw new IllegalArgumentException("Enter an amount with up to two decimal places.");
    return new BigDecimal(number);
  }

  private static void supplierPicker(StoreActivity a, Consumer<JSONObject> selected) {
    LinearLayout view = column(a);
    EditText search = input(view, "Search active suppliers", "");
    search.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(150)});
    LinearLayout results = column(a);
    int[] offset = {0};
    AlertDialog dialog = pickerDialog(a, "Choose supplier", view);
    Runnable[] load = new Runnable[1];
    load[0] = () -> AdminUi.load(a, results, "suppliers",
        Json.obj("q", search.getText().toString().trim(), "active", true, "offset", offset[0], "limit", PAGE_SIZE),
        data -> {
          if (!dialog.isShowing()) return;
          results.removeAllViews();
          List<JSONObject> suppliers = Json.list(data, "items");
          if (suppliers.isEmpty()) AdminUi.empty(results, "No active supplier found. Add a supplier from Suppliers first.");
          for (JSONObject supplier : suppliers) {
            AdminUi.item(results, supplier.optString("name"), supplier.optString("phone"), () -> {
              selected.accept(supplier);
              dialog.dismiss();
            });
          }
          addPager(a, results, offset, suppliers.size(), data.optInt("total"), load[0]);
        });
    add(view, button(a, "Search suppliers", () -> { offset[0] = 0; load[0].run(); }));
    gap(view, 8);
    add(view, results);
    load[0].run();
  }

  private static void productPicker(StoreActivity a, Consumer<JSONObject> selected) {
    LinearLayout view = column(a);
    EditText search = input(view, "Product name, SKU or barcode", "");
    search.setFilters(new android.text.InputFilter[] {new android.text.InputFilter.LengthFilter(150)});
    LinearLayout results = column(a);
    AlertDialog dialog = pickerDialog(a, "Choose invoice product", view);
    List<JSONObject> all = Json.list(a.data(), "products");
    int[] shown = {30};
    Runnable[] redraw = new Runnable[1];
    redraw[0] = () -> {
      results.removeAllViews();
      String q = ProductSearch.normalize(search.getText().toString());
      List<JSONObject> found = new ArrayList<>();
      for (JSONObject product : all) {
        String identifiers = ProductSearch.normalize(product.optString("sku") + " " + product.optString("barcode"));
        int score = ProductSearch.score(q, product.optString("name"), product.optString("product_name"),
            product.optString("nameBn", product.optString("name_bn")), product.optString("brand"),
            product.optString("unit"), product.optString("category"), product.optString("subcategory"));
        if (q.isEmpty() || score >= 0 || identifiers.contains(q)) found.add(product);
      }
      add(results, text(a, found.size() + " matching products", 12, false, MUTED));
      int limit = Math.min(shown[0], found.size());
      for (int i = 0; i < limit; i++) {
        JSONObject product = found.get(i);
        AdminUi.item(results, product.optString("name"), product.optString("unit")
            + " · Stock " + product.optInt("stock") + (product.optBoolean("active", true) ? "" : " · Hidden"), () -> {
              selected.accept(product);
              dialog.dismiss();
            });
      }
      if (found.isEmpty()) AdminUi.empty(results, "No matching product. Add it from Products first.");
      if (limit < found.size()) add(results, button(a, "Show 30 more", () -> { shown[0] += 30; redraw[0].run(); }));
    };
    search.addTextChangedListener(watcher(() -> { shown[0] = 30; redraw[0].run(); }));
    add(view, results);
    redraw[0].run();
  }

  private static AlertDialog pickerDialog(StoreActivity a, String title, LinearLayout content) {
    content.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), dp(a, 16));
    content.setBackgroundColor(SURFACE_SOLID);
    ScrollView scroll = new ScrollView(a);
    scroll.addView(content);
    AlertDialog dialog = new AlertDialog.Builder(a).setTitle(title).setView(scroll)
        .setNegativeButton("Close", null).create();
    a.registerDialog(dialog);
    dialog.setOnDismissListener(v -> a.unregisterDialog(dialog));
    dialog.show();
    Window window = dialog.getWindow();
    if (window != null) window.setLayout(-1, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.8f));
    return dialog;
  }

  private static void purchaseDetails(StoreActivity a, JSONObject purchase) {
    LinearLayout form = column(a);
    add(form, text(a, purchase.optString("supplier"), 18, true, INK));
    add(form, text(a, "Invoice " + purchase.optString("invoice_no") + " · " + purchase.optString("purchase_date"),
        12, false, MUTED));
    section(form, "Received goods");
    for (JSONObject item : Json.list(purchase, "items")) {
      BigDecimal line = decimalValue(item, "unit_cost").multiply(BigDecimal.valueOf(item.optInt("quantity")));
      add(form, text(a, item.optInt("quantity") + " × " + item.optString("name"), 13, true, INK));
      add(form, text(a, money(item.optDouble("unit_cost")) + " per pack · " + money(line.doubleValue()), 12, false, MUTED));
      gap(form, 8);
    }
    section(form, "Supplier account");
    add(form, text(a, "Invoice total  " + money(purchase.optDouble("total")), 15, true, INK));
    add(form, text(a, "Paid  " + money(purchase.optDouble("paid_total")), 14, false, INK));
    add(form, text(a, "Due  " + money(purchase.optDouble("balance_due")), 15, true,
        purchase.optDouble("balance_due") > 0 ? DANGER : FOREST));
    if (!purchase.optString("notes").isEmpty()) add(form, text(a, purchase.optString("notes"), 12, false, MUTED));
    List<JSONObject> payments = Json.list(purchase, "payments");
    if (!payments.isEmpty()) {
      section(form, "Latest recorded payments");
      for (JSONObject payment : payments) {
        add(form, text(a, money(payment.optDouble("amount")) + " · " + payment.optString("method"),
            13, true, INK));
        add(form, text(a, AdminUi.date(payment.optString("created_at")), 11, false, MUTED));
        if (!payment.optString("reference").isEmpty())
          add(form, text(a, "Reference: " + payment.optString("reference"), 12, false, MUTED));
        if (!payment.optString("note").isEmpty()) add(form, text(a, payment.optString("note"), 12, false, MUTED));
        gap(form, 9);
      }
      if (payments.size() >= 100)
        add(form, text(a, "Latest 100 payments shown; totals above include every recorded payment.", 11, false, MUTED));
    }
    if (purchase.optDouble("balance_due") > 0) {
      gap(form, 12);
      add(form, button(a, "Record supplier payment", () -> purchasePayment(a, purchase)));
    }
    gap(form, 8);
    add(form, text(a, "Received invoices are kept as history. Correct a stock discrepancy using a reasoned stock adjustment.",
        12, false, MUTED));
    a.showDialog("Purchase #" + purchase.optLong("id"), form, "Close", () -> {});
  }

  private static void purchasePayment(StoreActivity a, JSONObject purchase) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    add(form, text(a, purchase.optString("supplier") + " · Invoice " + purchase.optString("invoice_no"),
        14, true, INK));
    add(form, text(a, "Current recorded due: " + money(purchase.optDouble("balance_due")), 13, false, MUTED));
    gap(form, 12);
    EditText amount = AdminUi.decimalInput(form, "Amount paid (BDT)", "");
    Spinner method = select(form, "Payment method", METHODS);
    EditText reference = input(form, "Reference (optional)", "");
    EditText note = input(form, "Note (optional)", "");
    add(form, text(a, "Record a payment you already made. This screen does not send money.", 12, false, MUTED));
    a.showDialog("Record supplier payment", form, "Save payment record", () -> {
      BigDecimal paid = AdminUi.decimal(amount, "Payment amount", false);
      if (paid.compareTo(decimalValue(purchase, "balance_due")) > 0)
        throw new IllegalArgumentException("Payment cannot exceed the recorded supplier due. Refresh if it changed.");
      AdminUi.submit(a, "purchase.payment", Json.obj("purchase_id", purchase.optLong("id"),
          "amount", paid, "method", METHODS[method.getSelectedItemPosition()],
          "reference", reference.getText().toString().trim(), "note", note.getText().toString().trim()), requestId);
    });
  }

  private static void expenseForm(StoreActivity a) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    Spinner category = select(form, "Expense category", EXPENSE_CATEGORIES);
    EditText amount = AdminUi.decimalInput(form, "Amount (BDT)", "");
    EditText date = AdminUi.dateInput(form, "Expense date", AdminUi.today());
    EditText note = input(form, "Description / receipt reference", "");
    note.setSingleLine(false);
    note.setMinLines(2);
    add(form, text(a, "Record operating costs here. Supplier stock purchases belong in Purchases, so their cost is not counted twice.",
        12, false, MUTED));
    a.showDialog("Record expense", form, "Save expense", () -> AdminUi.submit(a, "expense.save",
        Json.obj("category", EXPENSE_CATEGORIES[category.getSelectedItemPosition()],
            "amount", AdminUi.decimal(amount, "Expense amount", false),
            "expense_date", checkedDate(date.getText().toString(), "Expense date", false),
            "note", Json.required(note.getText().toString(), "Description / receipt reference")), requestId));
  }

  private static void expenseDetails(StoreActivity a, JSONObject expense) {
    LinearLayout form = column(a);
    add(form, text(a, expense.optString("category"), 18, true, INK));
    add(form, text(a, money(expense.optDouble("amount")), 24, true, INK));
    gap(form, 8);
    add(form, text(a, expense.optString("expense_date"), 13, false, MUTED));
    add(form, text(a, expense.optString("note"), 14, false, INK));
    if (expense.optBoolean("voided")) {
      gap(form, 12);
      add(form, text(a, "Voided: " + expense.optString("void_reason"), 13, true, DANGER));
    } else {
      gap(form, 12);
      add(form, link(a, "Void incorrect expense", () -> {
        LinearLayout reasonForm = column(a);
        String requestId = AdminUi.requestId();
        add(reasonForm, text(a, "The record stays in history and is excluded from expense totals.", 13, false, MUTED));
        EditText reason = input(reasonForm, "Reason for voiding", "");
        reason.setSingleLine(false);
        a.showDialog("Void expense #" + expense.optLong("id"), reasonForm, "Confirm void", () ->
            AdminUi.submit(a, "expense.void", Json.obj("id", expense.optLong("id"),
                "reason", Json.required(reason.getText().toString(), "Reason")), requestId));
      }));
    }
    a.showDialog("Expense #" + expense.optLong("id"), form, "Close", () -> {});
  }

  private static void customerDetails(StoreActivity a, JSONObject customer) {
    LinearLayout form = column(a);
    add(form, text(a, customer.optString("name", "Customer"), 20, true, INK));
    gap(form, 8);
    add(form, text(a, "Phone: " + customer.optString("phone", "Not provided"), 14, false, INK));
    add(form, text(a, "Email: " + customer.optString("email", "Not provided"), 14, false, INK));
    gap(form, 12);
    add(form, text(a, customer.optInt("orders_count") + " orders · Delivered total "
        + money(customer.optDouble("delivered_total")), 14, true, INK));
    String last = customer.optString("last_order_at");
    if (!last.isEmpty() && !"null".equals(last)) add(form, text(a, "Last order: " + AdminUi.date(last), 12, false, MUTED));
    gap(form, 12);
    add(form, button(a, "View customer orders", () -> AdminOrderScreens.openCustomer(a, customer)));
    a.showDialog("Customer details", form, "Close", () -> {});
  }

  private static BigDecimal decimalValue(JSONObject row, String key) {
    try { return new BigDecimal(row.optString(key, "0")); }
    catch (NumberFormatException invalid) { return BigDecimal.ZERO; }
  }

  private static TextWatcher watcher(Runnable changed) {
    return new TextWatcher() {
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
      public void onTextChanged(CharSequence s, int start, int before, int count) { changed.run(); }
      public void afterTextChanged(Editable e) {}
    };
  }
}
