package bd.edu.smartstore.screens.admin;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.view.*;
import android.widget.*;
import bd.edu.smartstore.data.Json;
import bd.edu.smartstore.screens.account.AccountScreens;
import bd.edu.smartstore.ui.StoreActivity;
import bd.edu.smartstore.ui.components.*;
import java.util.*;
import org.json.*;

/** Owner screens. Every mutation is additionally authorised by the database. */
public final class AdminScreens {
  public static View build(StoreActivity a) {
    LinearLayout p = column(a);
    if (!"ADMIN".equals(Json.object(a.data(), "profile").optString("role"))) {
      title(p, "Owner access required", "Sign in with the account authorised by your store.");
      return p;
    }
    title(p, "Your store, at a glance", "Keep the shelves fresh and customers informed.");
    JSONObject report = Json.object(a.data(), "report");
    LinearLayout stats = card(a);
    add(stats, text(a, "Delivered revenue", 12, false, MUTED));
    gap(stats, 8);
    add(stats, text(a, money(report.optDouble("revenue")), 30, true, FOREST));
    gap(stats, 14);
    add(
        stats,
        text(
            a,
            report.optInt("customers") + " customers   ·   " + report.optInt("orders") + " orders",
            13,
            true,
            INK));
    gap(stats, 8);
    add(stats, text(a, report.optInt("low_stock") + " products need restocking", 12, false, MUTED));
    add(p, stats);
    gap(p, 16);
    AccountScreens.menu(
        p, "Manage orders", "Confirm, pack and dispatch", () -> a.navigate("Orders"));
    AccountScreens.menu(
        p, "Home banners", "Edit campaigns and offer destinations", () -> banners(a));
    AccountScreens.menu(
        p, "Contact & store details", "The information your customers see", () -> settings(a));
    add(p, button(a, "+ Add a product", () -> product(a, new JSONObject())));
    section(p, "Products & inventory");
    EditText search = field(a, "Find a product to edit…");
    add(p, search);
    gap(p, 12);
    LinearLayout list = column(a);
    add(p, list);
    List<JSONObject> products = Json.list(a.data(), "products");
    Runnable render =
        () -> {
          list.removeAllViews();
          String q = search.getText().toString().toLowerCase(Locale.ROOT);
          int shown = 0;
          for (JSONObject product : products) {
            if (!product.optString("name").toLowerCase(Locale.ROOT).contains(q)) continue;
            if (shown++ >= 60) break;
            AccountScreens.menu(
                list,
                product.optString("name"),
                money(product.optDouble("price"))
                    + " · Stock "
                    + product.optInt("stock")
                    + (product.optBoolean("active", true) ? "" : " · Hidden"),
                () -> product(a, product));
          }
          if (shown > 60) add(list, text(a, "Search to find more products.", 12, false, MUTED));
        };
    search.addTextChangedListener(
        new android.text.TextWatcher() {
          public void beforeTextChanged(CharSequence s, int st, int count, int after) {}

          public void onTextChanged(CharSequence s, int st, int before, int count) {
            render.run();
          }

          public void afterTextChanged(android.text.Editable e) {}
        });
    render.run();
    return p;
  }

  private static void product(StoreActivity a, JSONObject product) {
    LinearLayout f = card(a);
    EditText name = input(f, "Product name", product.optString("name"));
    List<JSONObject> categories = Json.list(a.data(), "categories");
    categories.removeIf(c -> !c.optString("parent_id").isEmpty());
    String[] labels = categories.stream().map(c -> c.optString("name")).toArray(String[]::new);
    Spinner category = select(f, "Category", labels);
    for (int i = 0; i < categories.size(); i++)
      if (categories.get(i).optString("id").equals(product.optString("category")))
        category.setSelection(i);
    List<JSONObject> subcategories = new ArrayList<>();
    Spinner sub = select(f, "Subcategory", new String[] {"None"});
    Runnable populate =
        () -> {
          subcategories.clear();
          subcategories.add(Json.obj("id", "", "name", "None"));
          String cat = categories.get(category.getSelectedItemPosition()).optString("id");
          for (JSONObject c : Json.list(a.data(), "categories"))
            if (c.optString("parent_id").equals(cat)) subcategories.add(c);
          sub.setAdapter(
              new ArrayAdapter<>(
                  a,
                  android.R.layout.simple_spinner_dropdown_item,
                  subcategories.stream().map(c -> c.optString("name")).toArray(String[]::new)));
          for (int i = 0; i < subcategories.size(); i++)
            if (subcategories.get(i).optString("id").equals(product.optString("subcategory")))
              sub.setSelection(i);
        };
    category.setOnItemSelectedListener(
        new AdapterView.OnItemSelectedListener() {
          public void onNothingSelected(AdapterView<?> v) {}

          public void onItemSelected(AdapterView<?> v, View view, int position, long id) {
            populate.run();
          }
        });
    populate.run();
    EditText brand = input(f, "Brand", product.optString("brand"));
    EditText unit = input(f, "Pack / unit", product.optString("unit", "1 pc"));
    EditText price = input(f, "Selling price (BDT)", product.optString("price"));
    price.setInputType(8194);
    EditText old = input(f, "Original price (0 = no offer)", product.optString("old_price", "0"));
    old.setInputType(8194);
    EditText stock = input(f, "Stock quantity", product.optString("stock", "0"));
    stock.setInputType(2);
    EditText image = input(f, "Product image URL", product.optString("image_url"));
    add(f, link(a, "Upload a photo from your phone", () -> a.pickImage(image::setText)));
    Switch active = new Switch(a);
    active.setText("Visible to customers");
    active.setChecked(product.optBoolean("active", true));
    active.setMinHeight(dp(a, 48));
    add(f, active);
    a.showDialog(
        product.has("id") ? "Edit product" : "New product",
        f,
        "Save product",
        () -> {
          double amount = Double.parseDouble(price.getText().toString()),
              original = Double.parseDouble(old.getText().toString());
          int count = Integer.parseInt(stock.getText().toString());
          if (!Double.isFinite(amount)
              || amount <= 0
              || count < 0
              || original < 0
              || (original > 0 && original < amount))
            throw new IllegalArgumentException(
                "Enter a positive price, stock and a valid original price.");
          JSONObject cat = categories.get(category.getSelectedItemPosition());
          a.mutate(
              "admin.product.save",
              Json.obj(
                  "id",
                  product.optLong("id"),
                  "name",
                  Json.required(name.getText().toString(), "Name"),
                  "category",
                  cat.optString("id"),
                  "subcategory",
                  subcategories.get(sub.getSelectedItemPosition()).optString("id"),
                  "brand",
                  brand.getText().toString(),
                  "unit",
                  Json.required(unit.getText().toString(), "Unit"),
                  "price",
                  amount,
                  "old_price",
                  original,
                  "stock",
                  count,
                  "image_url",
                  image.getText().toString().trim(),
                  "active",
                  active.isChecked(),
                  "icon",
                  product.optString("icon", cat.optString("icon", "basket"))));
        });
  }

  private static void banners(StoreActivity a) {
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
            f, "Open category", cats.stream().map(c -> c.optString("name")).toArray(String[]::new));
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
                          a.mutate(
                              "admin.banner.delete", Json.obj("id", banner.optString("id"))))));
    a.showDialog(
        "Banner details",
        f,
        "Save banner",
        () ->
            a.mutate(
                "admin.banner.save",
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
                    active.isChecked())));
  }

  private static void settings(StoreActivity a) {
    JSONObject settings = Json.object(a.data(), "settings");
    LinearLayout f = card(a);
    EditText name = input(f, "Store name", settings.optString("shop_name", "Smart Store"));
    EditText email = input(f, "Support email", settings.optString("support_email"));
    email.setInputType(33);
    EditText phone = input(f, "Support phone", settings.optString("support_phone"));
    phone.setInputType(3);
    a.showDialog(
        "Store details",
        f,
        "Save",
        () ->
            a.mutate(
                "admin.settings.save",
                Json.obj(
                    "shop_name",
                    name.getText().toString(),
                    "support_email",
                    email.getText().toString(),
                    "support_phone",
                    phone.getText().toString())));
  }
}
