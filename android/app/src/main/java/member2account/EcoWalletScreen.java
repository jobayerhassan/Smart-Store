package member2account;

import static member5core.Ui.*;

import android.content.Context;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import member1backend.AdminDesign;
import member1backend.AdminUi;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreActivity;
import org.json.JSONObject;

/** Real container deposits, verified returns and recorded payouts; the server owns all balances. */
public final class EcoWalletScreen {
  private static final String[] METHODS = {"CASH", "BKASH", "NAGAD", "BANK", "OTHER"};
  private EcoWalletScreen() {}

  /** Navigation text only: a balance is shown only after a successful authenticated server read. */
  public static String getWalletSummary(Context c) {
    return Lang.tr(c, "View balance", "ব্যালেন্স দেখুন");
  }

  /** Compact Home navigation; the existing wallet screen loads the actual balance. */
  public static View headerEntry(ScreenHost h) {
    Context c = h.activity();
    int screenWidth = c.getResources().getConfiguration().screenWidthDp;
    boolean iconOnly = c.getResources().getConfiguration().fontScale >= 1.3f
        || (screenWidth > 0 && screenWidth < 340);
    LinearLayout entry = row(c);
    entry.setGravity(Gravity.CENTER);
    entry.setMinimumHeight(dp(c, 48));
    entry.setMinimumWidth(dp(c, iconOnly ? 48 : 80));
    entry.setPadding(dp(c, 12), 0, dp(c, 12), 0);
    entry.setBackground(outlined(c, SURFACE_SOLID, LINE, 13));
    View icon = AdminDesign.icon(c, "wallet", FOREST);
    icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    entry.addView(icon, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));
    if (!iconOnly) {
      TextView label = text(c, Lang.tr(c, "Eco", "ইকো"), 12, true, FOREST);
      label.setSingleLine(true);
      label.setMaxWidth(dp(c, 34));
      label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(-2, -2);
      labelParams.leftMargin = dp(c, 6);
      entry.addView(label, labelParams);
    }
    entry.setTag("home_eco_wallet");
    entry.setFocusable(true);
    entry.setContentDescription(Lang.tr(c, "Open Eco Wallet", "ইকো ওয়ালেট খুলুন"));
    entry.setOnClickListener(v -> h.navigate("EcoWallet"));
    attachPressScale(entry);
    return entry;
  }

  public static View homeEntry(ScreenHost h) {
    Context c = h.activity();
    LinearLayout card = row(c);
    card.setMinimumHeight(dp(c, 72));
    card.setPadding(dp(c, 14), dp(c, 12), dp(c, 14), dp(c, 12));
    card.setBackground(outlined(c, SURFACE_SOLID, LINE, 14));
    View icon = AdminDesign.icon(c, "wallet", FOREST);
    icon.setPadding(dp(c, 9), dp(c, 9), dp(c, 9), dp(c, 9));
    icon.setBackground(round(c, MINT, 12));
    card.addView(icon, new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40)));
    LinearLayout copy = column(c);
    add(copy, text(c, Lang.tr(c, "Eco Wallet", "ইকো ওয়ালেট"), 14, true, INK));
    gap(copy, 3);
    add(copy, text(c, h.demo() ? "Showcase · "+money(ShowcaseEco.balance(h.data())) : Lang.tr(c, "Container returns & verified credit", "কন্টেইনার ফেরত ও যাচাইকৃত ক্রেডিট"), 11, false, MUTED));
    LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
    cp.leftMargin = dp(c, 10); cp.rightMargin = dp(c, 8);
    card.addView(copy, cp);
    card.addView(AdminDesign.icon(c, "chevron", FOREST), new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18)));
    card.setFocusable(true);
    card.setContentDescription(Lang.tr(c, "Open Eco Wallet and container returns", "ইকো ওয়ালেট ও কন্টেইনার ফেরত খুলুন"));
    card.setOnClickListener(v -> h.navigate("EcoWallet"));
    attachPressScale(card);
    return card;
  }

  public static View build(StoreActivity a) {
    LinearLayout page = column(a);
    title(page, "Eco Wallet", "Reusable containers, verified returns and your credit");
    if (a.demo()) {
      showcase(a,page);
      return page;
    }
    add(page,text(a,"Eligible returns include issued sauce bottles, pickle jars, food boxes and milk bottles. Return each clean with its lid. The recorded deposit is refunded after store approval.",12,false,MUTED));
    if (!a.repository().signedIn()) {
      add(page, text(a, "Sign in to view your store-issued containers and verified return credit.", 14, false, MUTED));
      return page;
    }
    LinearLayout data = column(a);
    int[] offset = {0};
    Runnable[] reload = new Runnable[1];
    reload[0] = () -> EcoWalletRepository.load(a, data,
        Json.obj("scope", "own", "view", "containers", "limit", 25, "offset", offset[0]), result -> {
          add(data, balanceCard(a, result));
          gap(data, 12);
          add(data, text(a, "Return credit is paid by the store after it accepts the container. It is not applied automatically at checkout.", 12, false, MUTED));
          gap(data, 10);
          add(data, link(a, "View transaction history", () -> history(a, null)));
          section(data, "Your containers");
          List<JSONObject> containers = Json.list(result, "containers");
          if (containers.isEmpty()) {
            LinearLayout empty = card(a);
            add(empty, text(a, "No containers on this page", 16, true, INK));
            gap(empty, 7);
            add(empty, text(a, "Containers appear when the store records one against your delivered order and confirms the deposit it received.", 13, false, MUTED));
            add(data, empty);
          }
          for (JSONObject container : containers) {
            add(data, containerCard(a, container, false)); gap(data, 12);
          }
          pager(a, data, result, next -> { offset[0] = next; reload[0].run(); });
        });
    add(page, link(a, "Refresh wallet", () -> reload[0].run()));
    gap(page, 12); add(page, data);
    reload[0].run();
    return page;
  }

  private static void showcase(StoreActivity a,LinearLayout page){
    JSONObject state=a.data();
    int balance=ShowcaseEco.balance(state);
    LinearLayout wallet=card(a);
    wallet.setBackground(round(a,FOREST,18));
    add(wallet,text(a,"SHOWCASE • ECO BALANCE",11,true,WHITE));
    add(wallet,text(a,money(balance),30,true,WHITE));
    add(wallet,text(a,"Opening "+money(ShowcaseEco.OPENING)+"  ·  Returns +"+money(balance-ShowcaseEco.OPENING),13,false,WHITE));
    add(page,wallet);
    gap(page,10);
    add(page,text(a,"Sample containers from previous deliveries. Request a return, then simulate store acceptance. Each deposit is credited once. Demo credit has no cash value.",13,false,MUTED));
    section(page,"Your containers");
    for(JSONObject item:Json.list(state,"eco_demo")){
      String status=item.optString("status"), id=item.optString("id");
      LinearLayout box=card(a);
      add(box,text(a,item.optString("label")+"  ·  "+money(item.optInt("deposit")),15,true,INK));
      gap(box,8);
      if("CREDITED".equals(status)){
        add(box,text(a,"Returned and credited",13,true,FOREST));
      }else{
        boolean pending="RETURN_REQUESTED".equals(status);
        add(box,text(a,pending?"Awaiting store acceptance":"Issued • Return clean with lid",12,false,MUTED));
        gap(box,8);
        add(box,button(a,pending?"Simulate store acceptance":"Request return",
            ()->a.mutate(pending?"demo.eco.accept":"demo.eco.request",Json.obj("id",id))));
      }
      add(page,box);gap(page,10);
    }
    section(page,"Credit history");
    add(page,text(a,"Starting credit  +"+money(ShowcaseEco.OPENING),13,false,INK));
    for(JSONObject row:Json.list(state,"eco_demo"))if("CREDITED".equals(row.optString("status")))
      add(page,text(a,row.optString("label")+"  +"+money(row.optInt("deposit"))+"  ·  "+
          java.text.DateFormat.getDateTimeInstance(3,3).format(new java.util.Date(row.optLong("credited_at"))),12,false,FOREST));
    gap(page,80);
  }

  /** Root Manage calls this dialog; authorization is checked again by the server. */
  public static void admin(StoreActivity a) {
    if (!AdminUi.authorized(a)) { a.toast("Administrator access is required."); return; }
    LinearLayout page = column(a);
    add(page, text(a, "Issue containers only after delivery and deposit receipt. Verify physical returns before adding credit.", 13, false, MUTED));
    gap(page, 12);
    add(page, button(a, "Record issued container", () -> issue(a)));
    gap(page, 12);
    EditText query = field(a, "Container, order or customer");
    query.setFilters(new InputFilter[] {new InputFilter.LengthFilter(120)});
    query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    add(page, query);
    LinearLayout records = column(a); int[] offset = {0}; Runnable[] reload = new Runnable[1];
    reload[0] = () -> EcoWalletRepository.load(a, records,
        Json.obj("scope", "admin", "view", "containers", "q", query.getText().toString().trim(), "offset", offset[0], "limit", 25), result -> {
          add(records, text(a, result.optInt("total") + " matching containers", 14, true, INK)); gap(records, 12);
          List<JSONObject> containers = Json.list(result, "containers");
          if (containers.isEmpty()) add(records, text(a, "No matching containers. Use a delivered order number to record an issued container.", 13, false, MUTED));
          for (JSONObject item : containers) { add(records, containerCard(a, item, true)); gap(records, 12); }
          pager(a, records, result, next -> { offset[0] = next; reload[0].run(); });
        });
    Runnable search = () -> { a.hideKeyboard(); offset[0] = 0; reload[0].run(); };
    add(page, button(a, "Search / refresh", search));
    query.setOnEditorActionListener((v, actionId, event) -> { if (actionId != EditorInfo.IME_ACTION_SEARCH) return false; search.run(); return true; });
    gap(page, 14); add(page, records);
    a.showDialog("Eco container management", page, "", null);
    reload[0].run();
  }

  private static View balanceCard(StoreActivity a, JSONObject result) {
    LinearLayout card = card(a);
    card.setBackground(round(a, FOREST, 18));
    add(card, text(a, "AVAILABLE RETURN CREDIT", 11, true, WHITE));
    gap(card, 8);
    add(card, text(a, money(result.optDouble("balance")), 29, true, WHITE));
    gap(card, 12);
    add(card, text(a, "Verified returns " + money(result.optDouble("credited_total"))
        + "  ·  Paid out " + money(result.optDouble("paid_total")), 12, false, WHITE));
    gap(card, 6);
    add(card, text(a, result.optInt("outstanding_containers") + " outstanding containers · "
        + money(result.optDouble("pending_deposit")) + " in recorded deposits", 12, false, WHITE));
    return card;
  }

  private static View containerCard(StoreActivity a, JSONObject item, boolean administrator) {
    LinearLayout card = card(a);
    add(card, text(a, item.optString("label"), 16, true, INK));
    gap(card, 5);
    add(card, text(a, "Container #" + item.optLong("id") + " · Order #" + item.optLong("order_id"), 12, false, MUTED));
    if (administrator) {
      gap(card, 4);
      add(card, text(a, item.optString("customer_name", "Customer"), 13, true, INK));
    }
    gap(card, 10);
    String state = item.optString("status");
    String label = "CREDITED".equals(state) ? "Return verified · credited"
        : "RETURN_REQUESTED".equals(state) ? "Return requested · awaiting store" : "Issued · return to store";
    add(card, AdminDesign.badge(a, label, "CREDITED".equals(state) ? FOREST : AdminDesign.AMBER));
    gap(card, 10);
    add(card, text(a, "Recorded deposit " + money(item.optDouble("deposit")), 14, true, INK));
    gap(card, 4);
    add(card, text(a, "Issued " + AdminUi.date(item.optString("issued_at")), 12, false, MUTED));
    if (!item.isNull("verified_at") && !item.optString("verified_at").isEmpty())
      add(card, text(a, "Verified " + AdminUi.date(item.optString("verified_at")), 12, false, MUTED));
    String note = item.optString("return_note");
    if (!note.isEmpty()) { gap(card, 5); add(card, text(a, note, 12, false, MUTED)); }
    gap(card, 10);
    if (administrator) {
      if (!"CREDITED".equals(state)) add(card, button(a, "Verify received container", () -> verify(a, item)));
      add(card, link(a, "Customer wallet & payout history", () -> history(a, item)));
    } else if ("ISSUED".equals(state)) {
      add(card, button(a, "Request a return", () -> requestReturn(a, item)));
    } else if ("RETURN_REQUESTED".equals(state)) {
      add(card, text(a, "Bring this container to the store. Credit is added after staff accepts the physical return.", 12, false, MUTED));
    }
    return card;
  }

  private static void requestReturn(StoreActivity a, JSONObject item) {
    LinearLayout form = column(a);
    add(form, text(a, "Request to return " + item.optString("label") + ". The store will verify the physical container before crediting your deposit.", 14, false, INK));
    EditText note = limited(form, "Note (optional)", 500);
    String request = UUID.randomUUID().toString();
    a.showDialog("Request container return", form, "Send request", () -> EcoWalletRepository.submit(a,
        "container.request_return", Json.obj("container_id", item.optLong("id"), "note", note.getText().toString().trim()), request, a::render));
  }

  private static void issue(StoreActivity a) {
    LinearLayout form = column(a);
    add(form, text(a, "Record one physical container and the refundable deposit already collected. This entry does not collect money or alter the order total.", 13, false, MUTED));
    EditText order = limited(form, "Delivered order number", 18); order.setInputType(InputType.TYPE_CLASS_NUMBER);
    EditText label = limited(form, "Container label", 120);
    EditText deposit = AdminUi.decimalInput(form, "Deposit already received (BDT)", "");
    add(form,text(a,"Choose a container type or enter a custom label. Record only the actual deposit paid.",12,false,MUTED));
    for(ShowcaseEco.Kind kind:ShowcaseEco.Kind.values())
      add(form,link(a,kind.label,()->label.setText(kind.label)));
    EditText reference = limited(form, "Deposit receipt reference", 120);
    CheckBox received = check(a, "The deposit was actually received from the customer"); add(form, received);
    String request = UUID.randomUUID().toString();
    a.showDialog("Record issued container", form, "Record container", () -> {
      String orderText = order.getText().toString().trim();
      if (!orderText.matches("[1-9][0-9]{0,17}")) throw new IllegalArgumentException("Enter a valid delivered order number.");
      String title = label.getText().toString().trim(), receipt = reference.getText().toString().trim();
      if (title.isEmpty() || receipt.isEmpty()) throw new IllegalArgumentException("Container label and deposit receipt reference are required.");
      if (!received.isChecked()) throw new IllegalArgumentException("Confirm the deposit was received.");
      BigDecimal amount = AdminUi.decimal(deposit, "Deposit", false);
      if (amount.compareTo(new BigDecimal("100000")) > 0) throw new IllegalArgumentException("Deposit cannot exceed 100,000 BDT.");
      EcoWalletRepository.submit(a, "container.issue", Json.obj("order_id", orderText, "label", title,
          "amount", amount.toPlainString(), "reference", receipt, "deposit_received", true), request, () -> admin(a));
    });
  }

  private static void verify(StoreActivity a, JSONObject item) {
    LinearLayout form = column(a);
    add(form, text(a, "Accepting container #" + item.optLong("id") + " credits its recorded deposit of "
        + money(item.optDouble("deposit")) + " to this customer exactly once.", 14, false, INK));
    EditText note = limited(form, "Verification note (optional)", 500);
    CheckBox accepted = check(a, "I physically received and accepted this container"); add(form, accepted);
    String request = UUID.randomUUID().toString();
    a.showDialog("Verify physical return", form, "Verify & credit", () -> {
      if (!accepted.isChecked()) throw new IllegalArgumentException("Confirm the physical container was received and accepted.");
      EcoWalletRepository.submit(a, "container.verify", Json.obj("container_id", item.optLong("id"),
          "physically_received", true, "note", note.getText().toString().trim()), request, () -> admin(a));
    });
  }

  private static void history(StoreActivity a, JSONObject container) {
    boolean administrator = container != null;
    LinearLayout page = column(a), records = column(a);
    int[] offset = {0}; Runnable[] reload = new Runnable[1];
    reload[0] = () -> {
      JSONObject filters = Json.obj("scope", administrator ? "admin" : "own", "view", "ledger", "limit", 25, "offset", offset[0]);
      if (administrator) Json.put(filters, "customer_id", container.optString("customer_id"));
      EcoWalletRepository.load(a, records, filters, result -> {
        add(records, balanceCard(a, result)); gap(records, 14);
        if (administrator) {
          add(records, button(a, "Record payout already made", () -> payout(a, container, result)));
          gap(records, 14);
        }
        add(records, text(a, result.optInt("total") + " recorded transactions", 14, true, INK)); gap(records, 12);
        List<JSONObject> entries = Json.list(result, "entries");
        if (entries.isEmpty()) add(records, text(a, "No verified return credits or recorded payouts yet.", 13, false, MUTED));
        for (JSONObject entry : entries) {
          LinearLayout card = card(a);
          boolean credit = "RETURN_CREDIT".equals(entry.optString("kind"));
          add(card, text(a, (credit ? "+ " : "− ") + money(entry.optDouble("amount")), 19, true, credit ? FOREST : INK));
          gap(card, 4);
          add(card, text(a, credit ? "Verified return · Container #" + entry.optLong("container_id")
              : "Payout · " + entry.optString("method"), 13, true, INK));
          add(card, text(a, AdminUi.date(entry.optString("created_at")), 12, false, MUTED));
          if (!entry.optString("reference").isEmpty()) add(card, text(a, "Reference: " + entry.optString("reference"), 12, false, MUTED));
          if (!entry.optString("note").isEmpty()) add(card, text(a, entry.optString("note"), 12, false, MUTED));
          add(records, card); gap(records, 10);
        }
        pager(a, records, result, next -> { offset[0] = next; reload[0].run(); });
      });
    };
    add(page, records);
    a.showDialog(administrator ? container.optString("customer_name", "Customer") + " · Eco Wallet" : "Eco Wallet history", page, "", null);
    reload[0].run();
  }

  private static void payout(StoreActivity a, JSONObject container, JSONObject wallet) {
    LinearLayout form = column(a);
    add(form, text(a, "Available credit: " + money(wallet.optDouble("balance")), 17, true, INK));
    gap(form, 8);
    add(form, text(a, "Record a refund already paid to this customer. No bank or mobile-wallet transfer is made by this button.", 13, false, MUTED));
    EditText amount = AdminUi.decimalInput(form, "Amount already paid (BDT)", "");
    Spinner method = select(form, "Payment method", METHODS);
    EditText reference = limited(form, "Unique receipt / transaction reference", 120);
    EditText note = limited(form, "Note (optional)", 500);
    CheckBox paid = check(a, "I have already paid this amount to the customer"); add(form, paid);
    String request = UUID.randomUUID().toString();
    a.showDialog("Record Eco Wallet payout", form, "Record payout", () -> {
      BigDecimal value = AdminUi.decimal(amount, "Amount paid", false);
      if (value.compareTo(new BigDecimal("100000")) > 0) throw new IllegalArgumentException("Payout cannot exceed 100,000 BDT.");
      String receipt = reference.getText().toString().trim();
      if (!paid.isChecked() || receipt.isEmpty()) throw new IllegalArgumentException("Confirm payment and enter its unique receipt reference.");
      EcoWalletRepository.submit(a, "wallet.payout", Json.obj("customer_id", container.optString("customer_id"),
          "amount", value.toPlainString(), "method", METHODS[method.getSelectedItemPosition()], "reference", receipt,
          "note", note.getText().toString().trim(), "already_paid", true), request, () -> admin(a));
    });
  }

  private static EditText limited(LinearLayout form, String label, int length) {
    EditText field = input(form, label, "");
    field.setFilters(new InputFilter[] {new InputFilter.LengthFilter(length)});
    return field;
  }

  private static CheckBox check(StoreActivity a, String label) {
    CheckBox view = new CheckBox(a); view.setText(label); view.setTextColor(INK);
    view.setMinimumHeight(dp(a, 48)); return view;
  }

  private static void pager(StoreActivity a, LinearLayout parent, JSONObject data, java.util.function.IntConsumer load) {
    int total = data.optInt("total"), offset = data.optInt("offset"), limit = data.optInt("limit", 25);
    if (total <= limit && offset == 0) return;
    gap(parent, 12);
    LinearLayout row = row(a);
    Button previous = button(a, "Previous", () -> load.accept(Math.max(0, offset - limit)));
    Button next = button(a, "Next", () -> load.accept(offset + limit));
    previous.setEnabled(offset > 0); next.setEnabled(offset + limit < total);
    row.addView(previous, new LinearLayout.LayoutParams(0, -2, 1));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.leftMargin = dp(a, 8); row.addView(next, lp);
    add(parent, row);
  }
}
