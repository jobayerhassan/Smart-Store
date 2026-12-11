package member1backend;

import static member5core.Ui.*;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import member5core.StoreActivity;
import org.json.*;

/** Fulfilment and explicitly recorded payments/refunds, independent of customer shopping screens. */
public final class AdminOrderScreens {
  private AdminOrderScreens() {}
  private static final String[] METHODS = {"CASH", "BKASH", "NAGAD", "BANK", "CARD", "OTHER"};
  private static final String[] STATUS_KEYS = {"", "NEW", "CONFIRMED", "PACKING", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED"};
  private static final String[] STATUS_LABELS = {"All orders", "New", "Confirmed", "Packing", "On the way", "Delivered", "Cancelled"};

  public static View build(StoreActivity a) { return page(a, null); }

  public static void openCustomer(StoreActivity a, JSONObject customer) {
    if (!AdminUi.authorized(a)) { a.toast("Administrator access is required."); return; }
    a.showDialog(customer.optString("name", "Customer") + " · orders", page(a, customer), "", null);
  }

  private static View page(StoreActivity a, JSONObject customer) {
    LinearLayout page = column(a);
    page.setTag("admin_orders");
    if (!AdminUi.authorized(a)) { AdminUi.empty(page, "Administrator access is required."); return page; }
    if (customer == null) {
      add(page, AdminDesign.header(a, "Orders", "Manage fulfilment and customer payments"));
    } else {
      add(page, text(a, customer.optString("name", "Customer"), 21, true, INK));
      gap(page, 5);
      add(page, text(a, "Order history · " + customer.optString("email"), 12, false, MUTED));
      gap(page, 16);
    }

    int[] selectedStatus = {0};
    String[] dates = {"", ""};
    TextView[] chips = new TextView[STATUS_KEYS.length];
    TextView dateSummary = text(a, "", 12, false, MUTED);
    dateSummary.setVisibility(View.GONE);
    EditText query = field(a, "Order number, name or phone");
    query.setTag("admin_order_search");
    query.setFilters(new InputFilter[] {new InputFilter.LengthFilter(150)});
    query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    query.setBackgroundColor(android.graphics.Color.TRANSPARENT);
    query.setPadding(dp(a, 4), dp(a, 12), dp(a, 8), dp(a, 12));
    LinearLayout results = column(a);
    LinearLayout activeFilters = row(a);
    activeFilters.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
    final int[] offset = {0};
    final Runnable[] reload = new Runnable[1];
    Runnable paintFilters = () -> {
      for (int i = 0; i < chips.length; i++) {
        if (chips[i] == null) continue;
        boolean selected = selectedStatus[0] == i;
        chips[i].setTextColor(selected ? WHITE : MUTED);
        chips[i].setBackground(selected ? round(a, FOREST, 12) : outlined(a, SURFACE_SOLID, LINE, 12));
        chips[i].setSelected(selected);
        chips[i].setContentDescription(STATUS_LABELS[i] + (selected ? ", selected" : ""));
      }
      boolean filteredDates = !dates[0].isEmpty() || !dates[1].isEmpty();
      activeFilters.setVisibility(filteredDates || selectedStatus[0] != 0 || query.getText().length() > 0
          ? View.VISIBLE : View.GONE);
      dateSummary.setVisibility(filteredDates ? View.VISIBLE : View.GONE);
      dateSummary.setText((dates[0].isEmpty() ? "Any start date" : AdminUi.date(dates[0])) + " – "
          + (dates[1].isEmpty() ? "Today" : AdminUi.date(dates[1])) + " · Bangladesh time");
    };
    reload[0] = () -> {
      paintFilters.run();
      JSONObject filters = Json.obj("q", query.getText().toString().trim(), "status", STATUS_KEYS[selectedStatus[0]],
          "offset", offset[0], "limit", 25);
      if (query.getText().length() > 150) { a.toast("Search text can contain up to 150 characters."); return; }
      if (customer != null) Json.put(filters, "customer_id", customer.optString("id"));
      if (!dates[0].isEmpty()) Json.put(filters, "from", dates[0]);
      if (!dates[1].isEmpty()) Json.put(filters, "to", dates[1]);
      AdminUi.load(a, results, "orders", filters, data -> {
        List<JSONObject> orders = Json.list(data, "items");
        LinearLayout countRow = row(a);
        int total = data.optInt("total");
        countRow.addView(text(a, total + (total == 1 ? " matching order" : " matching orders"), 14, true, INK),
            new LinearLayout.LayoutParams(0, -2, 1));
        TextView refresh = link(a, "Refresh", reload[0]);
        refresh.setMinHeight(dp(a, 48));
        refresh.setPadding(dp(a, 12), 0, 0, 0);
        refresh.setFocusable(true);
        countRow.addView(refresh, new LinearLayout.LayoutParams(-2, -2));
        add(results, countRow);
        gap(results, 8);
        if (orders.isEmpty()) {
          LinearLayout empty = AdminDesign.panel(a);
          View icon = AdminDesign.icon(a, "orders", MUTED);
          empty.addView(icon, new LinearLayout.LayoutParams(dp(a, 30), dp(a, 30)));
          gap(empty, 12);
          add(empty, text(a, "No orders to show", 17, true, INK));
          gap(empty, 6);
          add(empty, text(a, "Try another search, status or date range. New customer orders will appear here.", 13, false, MUTED));
          add(results, empty);
        }
        for (JSONObject order : orders) {
          add(results, orderCard(a, order));
          gap(results, 12);
        }
        if (total > data.optInt("limit", 25) || data.optInt("offset") > 0)
          AdminUi.pager(a, results, data, next -> { offset[0] = next; reload[0].run(); });
      });
    };

    Runnable search = () -> { a.hideKeyboard(); offset[0] = 0; reload[0].run(); };
    LinearLayout searchRow = row(a), searchBox = row(a);
    searchBox.setBackground(outlined(a, SURFACE_ALT, LINE, 14));
    searchBox.addView(iconControl(a, "search", "Search orders", search),
        new LinearLayout.LayoutParams(dp(a, 48), dp(a, 52)));
    searchBox.addView(query, new LinearLayout.LayoutParams(0, -2, 1));
    searchRow.addView(searchBox, new LinearLayout.LayoutParams(0, -2, 1));
    View filter = iconControl(a, "filter", "Filter order dates", () -> {
      LinearLayout form = column(a);
      add(form, text(a, "Filter by the date an order was placed. Dates use Bangladesh time.", 13, false, MUTED));
      gap(form, 14);
      EditText from = AdminUi.dateInput(form, "From (optional)", dates[0]);
      EditText to = AdminUi.dateInput(form, "To (optional)", dates[1]);
      TextView clear = link(a, "Clear dates", () -> { from.setText(""); to.setText(""); });
      clear.setMinHeight(dp(a, 48));
      add(form, clear);
      a.showDialog("Order date filters", form, "Apply filters", () -> {
        String fromValue = from.getText().toString().trim(), toValue = to.getText().toString().trim();
        validateDates(fromValue, toValue);
        dates[0] = fromValue; dates[1] = toValue;
        offset[0] = 0;
        reload[0].run();
      });
    });
    filter.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
    LinearLayout.LayoutParams filterLp = new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52));
    filterLp.leftMargin = dp(a, 8);
    searchRow.addView(filter, filterLp);
    add(page, searchRow);
    query.setOnEditorActionListener((v, action, event) -> {
      if (action != EditorInfo.IME_ACTION_SEARCH) return false;
      search.run();
      return true;
    });
    gap(page, 12);
    HorizontalScrollView chipScroll = new HorizontalScrollView(a);
    chipScroll.setHorizontalScrollBarEnabled(false);
    chipScroll.setClipToPadding(false);
    LinearLayout chipRow = row(a);
    for (int i = 0; i < STATUS_KEYS.length; i++) {
      final int index = i;
      TextView chip = text(a, STATUS_LABELS[i], 12, true, MUTED);
      chip.setPadding(dp(a, 15), dp(a, 10), dp(a, 15), dp(a, 10));
      chip.setMinHeight(dp(a, 48));
      chip.setGravity(Gravity.CENTER);
      chip.setFocusable(true);
      chip.setOnClickListener(v -> { selectedStatus[0] = index; offset[0] = 0; reload[0].run(); });
      LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(-2, -2);
      if (i > 0) chipLp.leftMargin = dp(a, 7);
      chipRow.addView(chip, chipLp);
      chips[i] = chip;
    }
    chipScroll.addView(chipRow);
    add(page, chipScroll);
    gap(page, 6);
    dateSummary.setPadding(0, dp(a, 8), dp(a, 8), dp(a, 8));
    activeFilters.addView(dateSummary, new LinearLayout.LayoutParams(0, -2, 1));
    TextView reset = link(a, "Reset", () -> {
      query.setText(""); selectedStatus[0] = 0; dates[0] = dates[1] = "";
      offset[0] = 0; reload[0].run();
    });
    reset.setMinHeight(dp(a, 48));
    reset.setPadding(dp(a, 12), 0, dp(a, 4), 0);
    reset.setFocusable(true);
    reset.setContentDescription("Reset order search and filters");
    activeFilters.addView(reset, new LinearLayout.LayoutParams(-2, -2));
    add(page, activeFilters);
    gap(page, 12);
    add(page, results);
    reload[0].run();
    return page;
  }

  private static View iconControl(StoreActivity a, String iconName, String label, Runnable action) {
    FrameLayout control = new FrameLayout(a);
    control.setMinimumHeight(dp(a, 48));
    control.setMinimumWidth(dp(a, 48));
    control.setFocusable(true);
    control.setClickable(true);
    control.setContentDescription(label);
    control.setTooltipText(label);
    control.addView(AdminDesign.icon(a, iconName, FOREST),
        new FrameLayout.LayoutParams(dp(a, 22), dp(a, 22), Gravity.CENTER));
    control.setOnClickListener(v -> action.run());
    return control;
  }

  private static void validateDates(String from, String to) {
    LocalDate today = LocalDate.now(AdminUi.STORE_ZONE);
    LocalDate start = null, end = null;
    try {
      if (!from.isEmpty()) start = LocalDate.parse(from);
      if (!to.isEmpty()) end = LocalDate.parse(to);
    } catch (RuntimeException invalid) {
      throw new IllegalArgumentException("Choose valid order dates.");
    }
    LocalDate earliest = LocalDate.of(2000, 1, 1);
    if ((start != null && (start.isBefore(earliest) || start.isAfter(today)))
        || (end != null && (end.isBefore(earliest) || end.isAfter(today))))
      throw new IllegalArgumentException("Choose dates between 2000 and today.");
    if (start != null && end != null && start.isAfter(end))
      throw new IllegalArgumentException("From date cannot be later than To date.");
  }

  private static String statusLabel(String state) {
    for (int i = 1; i < STATUS_KEYS.length; i++) if (STATUS_KEYS[i].equals(state)) return STATUS_LABELS[i];
    return state.replace('_', ' ');
  }

  private static int statusColor(String state) {
    if ("CANCELLED".equals(state)) return DANGER;
    if ("DELIVERED".equals(state)) return FOREST;
    if ("OUT_FOR_DELIVERY".equals(state)) return 0xFF3278B9;
    if ("PACKING".equals(state)) return 0xFF7860A6;
    if ("CONFIRMED".equals(state)) return 0xFF8A641D;
    return FOREST;
  }

  private static View orderCard(StoreActivity a, JSONObject order) {
    LinearLayout card = AdminDesign.panel(a);
    String state = order.optString("status");
    LinearLayout heading = row(a);
    heading.setGravity(Gravity.TOP);
    TextView number = text(a, "Order #" + order.optLong("id"), 16, true, INK);
    number.setPadding(0, dp(a, 5), dp(a, 10), dp(a, 4));
    heading.addView(number, new LinearLayout.LayoutParams(0, -2, 1));
    TextView badge = AdminDesign.badge(a, statusLabel(state), statusColor(state));
    badge.setMaxWidth(dp(a, 144));
    heading.addView(badge, new LinearLayout.LayoutParams(-2, -2));
    add(card, heading);
    gap(card, 12);

    LinearLayout customer = row(a);
    FrameLayout avatar = new FrameLayout(a);
    avatar.setBackground(round(a, AdminDesign.mutedSurface(a), 12));
    avatar.addView(AdminDesign.icon(a, "profile", MUTED),
        new FrameLayout.LayoutParams(dp(a, 20), dp(a, 20), Gravity.CENTER));
    LinearLayout.LayoutParams avatarLp = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40));
    avatarLp.rightMargin = dp(a, 10);
    customer.addView(avatar, avatarLp);
    LinearLayout customerText = column(a);
    add(customerText, text(a, order.optString("customer", "Customer"), 14, true, INK));
    gap(customerText, 3);
    add(customerText, text(a, AdminUi.date(order.optString("created_at")), 11.5f, false, MUTED));
    customer.addView(customerText, new LinearLayout.LayoutParams(0, -2, 1));
    add(card, customer);
    gap(card, 16);

    LinearLayout amounts = row(a);
    amounts.setGravity(Gravity.TOP);
    LinearLayout total = column(a), balance = column(a);
    add(total, text(a, "Order total", 11.5f, false, MUTED));
    gap(total, 4);
    add(total, text(a, money(order.optDouble("total")), 22, true, INK));
    String dueKey = "CANCELLED".equals(state) ? "refund_due" : "balance_due";
    add(balance, text(a, "CANCELLED".equals(state) ? "Refund due" : "Amount due", 11.5f, false, MUTED));
    gap(balance, 5);
    add(balance, text(a, money(order.optDouble(dueKey)), 17, true,
        amount(order, dueKey).signum() > 0 ? statusColor("CONFIRMED") : FOREST));
    LinearLayout.LayoutParams totalLp = new LinearLayout.LayoutParams(0, -2, 1);
    totalLp.rightMargin = dp(a, 12);
    amounts.addView(total, totalLp);
    amounts.addView(balance, new LinearLayout.LayoutParams(0, -2, 1));
    add(card, amounts);
    gap(card, 9);
    String recorded = "Received " + money(order.optDouble("paid_total"));
    if (amount(order, "refunded_total").signum() > 0) recorded += " · Refunded " + money(order.optDouble("refunded_total"));
    add(card, text(a, recorded, 12, false, MUTED));
    gap(card, 12);
    add(card, AdminDesign.action(a, "View order", "chevron", false, () -> details(a, order)));
    return card;
  }

  private static void details(StoreActivity a, JSONObject order) {
    LinearLayout form = column(a);
    String state = order.optString("status");
    LinearLayout summary = AdminDesign.panel(a);
    LinearLayout current = row(a);
    current.addView(AdminDesign.icon(a, "orders", FOREST), new LinearLayout.LayoutParams(dp(a, 24), dp(a, 24)));
    TextView label = text(a, "Fulfilment status", 13, true, MUTED);
    label.setPadding(dp(a, 10), 0, 0, 0);
    current.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
    add(summary, current);
    gap(summary, 12);
    LinearLayout statusRow = row(a);
    statusRow.addView(AdminDesign.badge(a, statusLabel(state), statusColor(state)), new LinearLayout.LayoutParams(-2, -2));
    add(summary, statusRow);
    gap(summary, 12);
    add(summary, text(a, "Placed " + AdminUi.date(order.optString("created_at")), 12, false, MUTED));
    if (!order.isNull("delivered_at") && !order.optString("delivered_at").isEmpty()) {
      gap(summary, 5);
      add(summary, text(a, "Delivered " + AdminUi.date(order.optString("delivered_at")), 12, false, MUTED));
    }
    String upcoming = nextStatus(state);
    if (!upcoming.isEmpty()) {
      gap(summary, 10);
      add(summary, text(a, "Next step: " + statusLabel(upcoming), 13, true, FOREST));
    }
    add(form, summary);
    section(form, "Customer and delivery");
    add(form, text(a, order.optString("customer", "Customer") + "\n" + order.optString("phone"), 14, true, INK));
    gap(form, 6);
    add(form, text(a, AccountScreens.formatAddress(Json.object(order, "address")), 13, false, MUTED));
    section(form, "Order items");
    for (JSONObject item : Json.list(order, "items")) {
      String description = item.optInt("quantity") + " × " + item.optString("unit") + " · " + money(item.optDouble("price"))
          + " each\nLine total " + money(item.optInt("quantity") * item.optDouble("price"));
      if (item.optInt("returned_quantity") > 0) description += " · Returned " + item.optInt("returned_quantity");
      AdminUi.item(form, item.optString("name"), description, null);
    }
    add(form, text(a, "Order total  " + money(order.optDouble("total")), 19, true, INK));
    add(form, text(a, "Payments recorded  " + money(order.optDouble("paid_total")), 14, false, INK));
    add(form, text(a, "Refunds recorded  " + money(order.optDouble("refunded_total")), 14, false, INK));
    add(form, text(a, "CANCELLED".equals(state)
        ? "Refund due  " + money(order.optDouble("refund_due"))
        : "Balance due  " + money(order.optDouble("balance_due")), 14, true, INK));
    String next = nextStatus(state);
    if (!next.isEmpty()) {
      gap(form, 16);
      add(form, button(a, "Mark " + next.toLowerCase(Locale.ROOT).replace('_', ' '), () -> changeStatus(a, order, next)));
    }
    if (state.equals("NEW") || state.equals("CONFIRMED"))
      add(form, link(a, "Cancel order", () -> changeStatus(a, order, "CANCELLED")));
    if (!state.equals("CANCELLED") && amount(order, "total").compareTo(amount(order, "paid_total")) > 0) {
      gap(form, 10);
      add(form, button(a, "Record received payment", () -> payment(a, order)));
    }
    if ((state.equals("DELIVERED") || state.equals("CANCELLED"))
        && amount(order, "paid_total").compareTo(amount(order, "refunded_total")) > 0) {
      gap(form, 10);
      add(form, button(a, state.equals("CANCELLED") ? "Record cancelled payment refund" : "Record return / refund",
          () -> refund(a, order)));
    }
    section(form, "Payment history");
    List<JSONObject> payments = Json.list(order, "payments");
    if (payments.isEmpty()) AdminUi.empty(form, "No payments have been recorded.");
    for (JSONObject p : payments)
      AdminUi.item(form, money(p.optDouble("amount")) + " · " + p.optString("method"),
          AdminUi.date(p.optString("created_at")) + "\n" + p.optString("reference") + " " + p.optString("note"), null);
    section(form, "Return / refund history");
    List<JSONObject> refunds = Json.list(order, "refunds");
    if (refunds.isEmpty()) AdminUi.empty(form, "No refunds have been recorded.");
    for (JSONObject r : refunds)
      AdminUi.item(form, money(r.optDouble("amount")) + " · " + (r.optBoolean("restock") ? "Restocked" : "No stock change"),
          AdminUi.date(r.optString("created_at")) + "\n" + r.optString("reason"), null);
    gap(form, 14);
    add(form, button(a, "Export order receipt PDF", () -> AdminReceipt.share(a, order)));
    a.showDialog("Order #" + order.optLong("id"), form, "Done", () -> {});
  }

  private static String nextStatus(String current) {
    switch (current) {
      case "NEW": return "CONFIRMED";
      case "CONFIRMED": return "PACKING";
      case "PACKING": return "OUT_FOR_DELIVERY";
      case "OUT_FOR_DELIVERY": return "DELIVERED";
      default: return "";
    }
  }

  private static void changeStatus(StoreActivity a, JSONObject order, String status) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    add(form, text(a, "Order #" + order.optLong("id") + "\n" + order.optString("status").replace('_', ' ')
        + " → " + status.replace('_', ' '), 15, true, INK));
    gap(form, 12);
    if ("CANCELLED".equals(status))
      add(form, text(a, "Available stock is restored by the order transaction. If payment was received, record the actual refund separately.", 13, false, MUTED));
    EditText reason = input(form, "CANCELLED".equals(status) ? "Cancellation reason" : "Fulfilment note (optional)", "");
    reason.setSingleLine(false);
    a.showDialog("Update order", form, "Confirm status", () -> {
      String note = reason.getText().toString().trim();
      if ("CANCELLED".equals(status)) note = Json.required(note, "Cancellation reason");
      AdminUi.submit(a, "order.status", Json.obj("id", order.optLong("id"), "status", status, "reason", note), requestId);
    });
  }

  private static BigDecimal amount(JSONObject object, String key) {
    if (!object.has(key) || object.isNull(key)) return BigDecimal.ZERO;
    return new BigDecimal(object.optString(key, "0"));
  }

  private static void payment(StoreActivity a, JSONObject order) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    BigDecimal remaining = amount(order, "total").subtract(amount(order, "paid_total"));
    add(form, text(a, "Record money already received from the customer. This entry does not charge a card or mobile wallet.", 13, false, MUTED));
    gap(form, 12);
    EditText paid = AdminUi.decimalInput(form, "Amount received (BDT)", remaining.toPlainString());
    Spinner method = select(form, "Payment method", METHODS);
    EditText reference = input(form, "Receipt / transaction reference", "");
    EditText note = input(form, "Note (optional)", "");
    a.showDialog("Record payment · #" + order.optLong("id"), form, "Record payment", () -> {
      BigDecimal value = AdminUi.decimal(paid, "Received amount", false);
      if (value.compareTo(remaining) > 0) throw new IllegalArgumentException("Amount exceeds the remaining order balance.");
      AdminUi.submit(a, "order.payment", Json.obj("order_id", order.optLong("id"), "amount", value,
          "method", METHODS[method.getSelectedItemPosition()], "reference", reference.getText().toString().trim(),
          "note", note.getText().toString().trim()), requestId);
    });
  }

  private static void refund(StoreActivity a, JSONObject order) {
    LinearLayout form = column(a);
    String requestId = AdminUi.requestId();
    boolean cancelled = "CANCELLED".equals(order.optString("status"));
    BigDecimal refundable = amount(order, "paid_total").subtract(amount(order, "refunded_total"));
    add(form, text(a, "Record a refund after arranging the actual payment. Available recorded balance: "
        + money(refundable.doubleValue()), 13, false, MUTED));
    List<JSONObject> lines = new ArrayList<>();
    List<EditText> quantities = new ArrayList<>();
    TextView preview = text(a, "", 17, true, INK);
    if (cancelled) {
      gap(form, 12);
      add(form, text(a, "The remaining recorded payment will be refunded in full. Stock has already been restored by cancellation.", 13, false, INK));
      preview.setText("Refund  " + money(refundable.doubleValue()));
    } else {
      section(form, "Returned quantities");
      for (JSONObject item : Json.list(order, "items")) {
        int available = item.optInt("quantity") - item.optInt("returned_quantity");
        if (available <= 0) continue;
        EditText quantity = input(form, item.optString("name") + " · up to " + available + " packs", "0");
        quantity.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        lines.add(item);
        quantities.add(quantity);
      }
      Runnable update = () -> {
        try {
          BigDecimal total = BigDecimal.ZERO;
          for (int i = 0; i < lines.size(); i++) {
            JSONObject item = lines.get(i);
            int quantity = AdminUi.integer(quantities.get(i), "Returned quantity", 0,
                item.optInt("quantity") - item.optInt("returned_quantity"));
            total = total.add(amount(item, "price").multiply(BigDecimal.valueOf(quantity)));
          }
          preview.setText("Refund  " + money(total.doubleValue()));
        } catch (RuntimeException error) { preview.setText("Enter valid returned quantities."); }
      };
      TextWatcher watcher = new TextWatcher() {
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        public void onTextChanged(CharSequence s, int start, int before, int count) { update.run(); }
        public void afterTextChanged(Editable editable) {}
      };
      for (EditText quantity : quantities) quantity.addTextChangedListener(watcher);
      update.run();
    }
    gap(form, 12);
    add(form, preview);
    Switch restock = new Switch(a);
    restock.setText("Returned items are sellable — add back to stock");
    restock.setTextColor(INK);
    restock.setChecked(false);
    restock.setMinHeight(dp(a, 48));
    if (!cancelled) add(form, restock);
    EditText reason = input(form, "Refund reason", "");
    reason.setSingleLine(false);
    Spinner method = select(form, "Refund payment method", METHODS);
    EditText reference = input(form, "Refund transaction reference", "");
    a.showDialog("Record refund · #" + order.optLong("id"), form, "Record refund", () -> {
      JSONArray items = new JSONArray();
      BigDecimal total = BigDecimal.ZERO;
      for (int i = 0; i < lines.size(); i++) {
        JSONObject item = lines.get(i);
        int quantity = AdminUi.integer(quantities.get(i), "Returned quantity", 0,
            item.optInt("quantity") - item.optInt("returned_quantity"));
        if (quantity > 0) {
          items.put(Json.obj("product_id", item.optLong("product_id"), "quantity", quantity));
          total = total.add(amount(item, "price").multiply(BigDecimal.valueOf(quantity)));
        }
      }
      if (!cancelled && items.length() == 0) throw new IllegalArgumentException("Enter at least one returned quantity.");
      if (!cancelled && total.compareTo(refundable) > 0) throw new IllegalArgumentException("The selected items exceed the unrefunded payment balance.");
      AdminUi.submit(a, "order.refund", Json.obj("order_id", order.optLong("id"), "items", items,
          "restock", !cancelled && restock.isChecked(), "reason", Json.required(reason.getText().toString(), "Refund reason"),
          "method", METHODS[method.getSelectedItemPosition()], "reference", reference.getText().toString().trim()), requestId);
    });
  }
}
