/*
 * @author Member 4
 * Logical team ownership; existing physical package location is intentionally retained.
 */
package member4shopping;

import static member5core.Ui.*;

import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import member1backend.Json;
import member1backend.AccountScreens;
import member5core.ArtView;
import member5core.StoreActivity;
import member5core.Lang;
import member5core.StoreImage;
import java.util.*;
import org.json.*;

/** Shopping cart, quantity adjustments, address selection, and idempotent checkout. */
public final class CartScreen {
  private CartScreen() {}

  public static View build(StoreActivity a) {
    LinearLayout p = column(a);
    List<JSONObject> lines = Json.list(a.data(), "cart");
    int itemCount = 0;
    for (JSONObject line : lines) itemCount += Math.max(0, line.optInt("quantity"));
    

    title(
        p,
        Lang.tr(a, "Your Cart", "আপনার কার্ট"),
        itemCount == 0
            ? Lang.tr(a, "Your cart is ready for something good.", "আপনার কার্ট কিছু ভালো পণ্যের জন্য প্রস্তুত।")
            : itemCount + Lang.tr(a, " item" + (itemCount == 1 ? "" : "s") + " in your cart", " টি পণ্য কার্টে আছে"));

    if (lines.isEmpty()) {
      LinearLayout empty = card(a);
      empty.setGravity(Gravity.CENTER_HORIZONTAL);
      empty.addView(
          new ArtView(a, "cart", true, FOREST),
          new LinearLayout.LayoutParams(dp(a, 72), dp(a, 72)));
      gap(empty, 14);
      TextView heading = text(a, Lang.tr(a, "Your cart is empty", "আপনার কার্ট খালি"), 20, true, INK);
      heading.setGravity(Gravity.CENTER);
      add(empty, heading);
      gap(empty, 7);
      TextView copy = text(a, Lang.tr(a, "Browse everyday essentials and add what you need.", "প্রয়োজনীয় পণ্য খুঁজুন এবং কার্টে যোগ করুন।"), 12, false, MUTED);
      copy.setGravity(Gravity.CENTER);
      add(empty, copy);
      gap(empty, 18);
      add(empty, button(a, "Start shopping", () -> a.navigate("Categories")));
      add(p, empty);
      return p;
    }

    double subtotal = 0;
    double savings = 0;
    for (JSONObject line : lines) {
      JSONObject product = Json.find(a.data(), "products", "id", line.optLong("product_id"));
      long id = line.optLong("product_id");
      int qty = line.optInt("quantity");
      double price = line.optDouble("variant_price", product.optDouble("price"));
      if (price <= 0) price = product.optDouble("price");
      double oldPrice = product.optDouble("old_price");
      subtotal += qty * price;
      if (oldPrice > price) savings += qty * (oldPrice - price);

      LinearLayout item = card(a);
      item.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
      LinearLayout top = row(a);
      StoreImage image =
          StoreImage.product(a, product);
      LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(dp(a, 96), dp(a, 102));
      top.addView(image, imageParams);

      LinearLayout info = column(a);
      info.setPadding(dp(a, 14), 0, 0, 0);
      add(info, text(a, product.optString("name", "Unavailable product"), 17, true, INK));
      gap(info, 5);
      String unitShown = line.optString("variant_label", "").isEmpty() ? product.optString("unit") : line.optString("variant_label");
      String brandShown = product.optString("brand", "");
      add(info, text(a, (brandShown.isEmpty() ? "" : brandShown + " · ") + unitShown, 12, false, MUTED));
      gap(info, 9);
      LinearLayout priceLine = row(a);
      priceLine.addView(text(a, money(price), 18, true, FOREST), new LinearLayout.LayoutParams(0, -2, 1));
      TextView stock =
          text(
              a,
              product.optInt("stock") > 0 ? "● In Stock" : "Out of Stock",
              10,
              true,
              product.optInt("stock") > 0 ? FOREST : 0xffb4483e);
      stock.setPadding(dp(a, 9), dp(a, 6), dp(a, 9), dp(a, 6));
      stock.setBackground(round(a, product.optInt("stock") > 0 ? 0xffedf7e9 : 0xffffeeee, 18));
      priceLine.addView(stock);
      add(info, priceLine);
      top.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
      add(item, top);

      gap(item, 13);
      LinearLayout controls = row(a);
      LinearLayout qtyBox = row(a);
      qtyBox.setBackground(round(a, 0xfff3f8f0, 18));
      Button minus =
          button(
              a,
              "−",
              () -> a.mutate("cart.set", Json.obj("product_id", id, "quantity", qty - 1)));
      minus.setTextSize(19);
      minus.setTextColor(FOREST);
      minus.setBackground(round(a, 0xffe6f2e1, 18));
      qtyBox.addView(minus, new LinearLayout.LayoutParams(dp(a, 46), dp(a, 46)));
      TextView count = text(a, String.valueOf(qty), 16, true, INK);
      count.setGravity(Gravity.CENTER);
      qtyBox.addView(count, new LinearLayout.LayoutParams(dp(a, 52), dp(a, 46)));
      Button plus =
          button(
              a,
              "+",
              () -> a.mutate("cart.set", Json.obj("product_id", id, "quantity", qty + 1)));
      plus.setTextSize(20);
      plus.setEnabled(qty < product.optInt("stock") && qty < 99);
      qtyBox.addView(plus, new LinearLayout.LayoutParams(dp(a, 46), dp(a, 46)));
      controls.addView(qtyBox);
      controls.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));

      FrameLayout remove = new FrameLayout(a);
      remove.setBackground(round(a, 0xfffff1f0, 20));
      remove.addView(
          new ArtView(a, "trash", true, 0xffe14943),
          new FrameLayout.LayoutParams(dp(a, 25), dp(a, 25), Gravity.CENTER));
      remove.setContentDescription("Remove " + product.optString("name") + " from cart");
      remove.setOnClickListener(
          v -> a.mutate("cart.set", Json.obj("product_id", id, "quantity", 0)));
      controls.addView(remove, new LinearLayout.LayoutParams(dp(a, 46), dp(a, 46)));
      add(item, controls);
      add(p, item);
      gap(p, 12);
    }
    
    LinearLayout totals = card(a);
    totals.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 16));
    add(totals, summaryRow(a, "Subtotal (" + itemCount + " items)", money(subtotal), false));
    if (savings > 0) {
      gap(totals, 12);
      add(totals, summaryRow(a, "You save", money(savings), true));
    }
    gap(totals, 12);
    add(totals, summaryRow(a, "Delivery", "Free", true));
    gap(totals, 16);
    add(totals, summaryRow(a, "Estimated total", money(subtotal), true));
    add(p, totals);
    gap(p, 16);
    if(a.demo()){
      add(p,text(a,"Showcase basket · Sample totals only. Sign in to the store to place a real order.",12,false,MUTED));
      gap(p,12);
      add(p,button(a,"Continue shopping",()->a.navigate("Home")));
      gap(p,96);
      return p;
    }
    add(p, button(a, "Review cash-on-delivery order", () -> checkout(a)));
    gap(p, 8);
    add(p, text(a, "Final prices and stock are checked when the order is placed.", 12, false, MUTED));
    gap(p, 96);
    return p;
  }

  private static View summaryRow(StoreActivity a, String label, String value, boolean accent) {
    LinearLayout line = row(a);
    line.addView(text(a, label, 13, false, MUTED), new LinearLayout.LayoutParams(0, -2, 1));
    line.addView(text(a, value, 13, true, accent ? FOREST : INK));
    return line;
  }

  private static void checkout(StoreActivity a) {
    if (a.demo()) {
      a.toast("Preview baskets are local. Sign in to your connected store to place an order.");
      return;
    }
    for (JSONObject line : Json.list(a.data(), "cart")) {
      JSONObject product = Json.find(a.data(), "products", "id", line.optLong("product_id"));
      if (product.optBoolean("local_only") || !line.optString("variant_label").isEmpty()) {
        a.toast("Some basket items are preview-only. Remove them before placing an order.");
        return;
      }
    }
    List<JSONObject> addresses = Json.list(a.data(), "addresses");
    if (addresses.isEmpty()) {
      a.navigate("Addresses");
      a.toast("Add a delivery address first.");
      return;
    }
    LinearLayout f = card(a);
    String[] labels = new String[addresses.size()];
    int selected = 0;
    for (int i = 0; i < labels.length; i++) {
      JSONObject address = addresses.get(i);
      labels[i] = address.optString("label") + " · " + address.optString("address");
      if (address.optBoolean("is_default")) selected = i;
    }
    Spinner choose = select(f, "Deliver to", labels);
    choose.setSelection(selected);
    TextView detail = text(a, "", 13, false, INK);
    add(f, detail);
    choose.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> p) {}

          public void onItemSelected(AdapterView<?> p, View v, int index, long id) {
            detail.setText(AccountScreens.formatAddress(addresses.get(index)));
          }
        });
    gap(f, 20);
    double total = 0;
    for (JSONObject line : Json.list(a.data(), "cart"))
      total +=
          line.optInt("quantity")
              * Json.find(a.data(), "products", "id", line.optLong("product_id"))
                  .optDouble("price");
    add(f, text(a, "Estimated total  " + money(total), 23, true, FOREST));
    gap(f, 10);
    add(f, text(a, "Cash on delivery. The store confirms the final price and availability.", 13, false, MUTED));
    a.showDialog(
        "Review your order",
        f,
        "Place order",
        () -> {
          String user = Json.object(a.data(), "profile").optString("id"),
              address = addresses.get(choose.getSelectedItemPosition()).optString("id");
          String fingerprint = user + ":" + address + ":" + Json.array(a.data(), "cart").toString();
          SharedPreferences prefs = a.getSharedPreferences("checkout-request", 0);
          String request =
              prefs.getString("fingerprint", "").equals(fingerprint)
                  ? prefs.getString("id", "")
                  : "";
          if (request.isEmpty()) {
            request = UUID.randomUUID().toString();
            prefs.edit().putString("fingerprint", fingerprint).putString("id", request).apply();
          }
          final String key = request;
          JSONArray expectedItems = new JSONArray();
          double expectedTotal = 0;
          for (JSONObject line : Json.list(a.data(), "cart")) {
            long pid = line.optLong("product_id");
            int q = line.optInt("quantity");
            expectedItems.put(Json.obj("product_id", pid, "quantity", q));
            expectedTotal +=
                q * Json.find(a.data(), "products", "id", pid).optDouble("price");
          }
          final double serverTotal = Math.round(expectedTotal * 100.0) / 100.0;
          a.task(
              "Placing your order…",
              () ->
                  a.repository()
                      .mutate(
                          "order.place",
                          Json.obj(
                              "address_id", address,
                              "idempotency_key", key,
                              "expected_total", serverTotal,
                              "expected_items", expectedItems)),
              result -> {
                prefs.edit().clear().apply();
                a.navigate("Orders");
                a.toast("Order #" + result.optLong("order_id") + " placed. Thank you!");
              });
        });
  }


}
