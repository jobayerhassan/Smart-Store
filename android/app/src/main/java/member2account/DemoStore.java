/*
 * @author Member 2
 */
package member2account;


import member1backend.Http;
import member1backend.Json;
import member1backend.SuperShopCatalog;
import android.content.Context;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.*;

/** Explicit local preview backed by the full 520+ SuperShopCatalog. */
public final class DemoStore {
  private final Context context;
  private final JSONObject state;
  private static final String[] SAVED_LISTS = {"cart", "wishlist", "addresses", "pantry", "orders", "eco_demo"};

  public DemoStore(Context c) throws Exception {
    context = c;
    try (InputStream in = c.getAssets().open("catalog.json")) {
      state = Json.parse(new String(Http.read(in, 2 * 1024 * 1024), StandardCharsets.UTF_8));
    }
    prepareCatalog(state);
    restoreAccount(c);
  }

  static void prepareCatalog(JSONObject state) {
    SuperShopCatalog.mergeInto(state);
    // Only this private, offline copy is for classroom simulation. No live flags are changed.
    for(JSONObject product:Json.list(state,"products")){
      if(product.optDouble("price",0)>0 && product.optInt("stock",0)>0){
        product.remove("sample_price");
        product.remove("sample_stock");
      }
      if(member5core.ProductArt.type(product)!=0){
        Json.put(product,"showcase_art",true);
        for(String field:new String[]{"image_url","image_source","image_credit","image_note","image_license","reference_photo"})
          product.remove(field);
      }
    }

  }

  private void restoreAccount(Context c) {
    JSONObject saved =
        Json.parse(c.getSharedPreferences("store-preview-v2", 0).getString("state", "{}"));
    for (String k : SAVED_LISTS)
      Json.put(state, k, Json.array(saved, k));
    Json.put(
        state,
        "profile",
        Json.obj("id", "preview", "name", "Guest", "email", "", "phone", "", "role", "CUSTOMER"));
    ShowcaseEco.restore(state,saved);
    Json.put(state, "notices", new JSONArray());
  }

  public JSONObject snapshot() {
    return Json.parse(state.toString());
  }

  private void save() {
    JSONObject saved = new JSONObject();
    for (String key : SAVED_LISTS) Json.put(saved, key, Json.array(state, key));
    context
        .getSharedPreferences("store-preview-v2", 0)
        .edit()
        .putString("state", saved.toString())
        .apply();
  }

  public JSONObject mutate(String action, JSONObject p) {
    if (action.startsWith("admin.") || action.startsWith("profile."))
      throw new IllegalArgumentException(
          "Please connect and sign in to your store for this action.");
    if (action.equals("demo.eco.request") || action.equals("demo.eco.accept")) {
      ShowcaseEco.change(state,p.optString("id"),action.equals("demo.eco.accept"));
    } else if (action.equals("cart.set") || action.equals("cart.add_many")) {
      boolean increment = action.equals("cart.add_many");
      JSONArray changes = increment ? Json.array(p, "items") : new JSONArray().put(p);
      if (changes.length() == 0) throw new IllegalArgumentException("Choose at least one item.");
      JSONArray cart = Json.array(state, "cart");
      for (int i = 0; i < changes.length(); i++) {
        JSONObject change = changes.optJSONObject(i);
        if (change == null) throw new IllegalArgumentException("Invalid cart item.");
        cart = updateLine(cart, change, increment);
      }
      Json.put(state, "cart", cart);
    } else if (action.equals("cart.clear")) {
      Json.put(state, "cart", new JSONArray());
    } else if (action.startsWith("order.")) {
      throw new IllegalArgumentException("Sign in to the connected store to place an order.");
    } else if (action.equals("wishlist.toggle")) {
      long id = p.optLong("product_id");
      JSONArray old = Json.array(state, "wishlist"), next = new JSONArray();
      boolean found = false;
      for (int i = 0; i < old.length(); i++)
        if (old.optLong(i) == id) found = true;
        else next.put(old.optLong(i));
      if (!found) next.put(id);
      Json.put(state, "wishlist", next);
    } else if (action.startsWith("address.") || action.startsWith("pantry.")) {
      String k = action.startsWith("address") ? "addresses" : "pantry";
      JSONArray next = new JSONArray();
      String id = p.optString("id");
      if (id.isEmpty() || id.equals("0")) id = java.util.UUID.randomUUID().toString();
      if (action.endsWith("save")) {
        if (k.equals("addresses")) {
          Json.required(p.optString("address"), "Address");
          Json.required(p.optString("name"), "Recipient");
          Json.required(p.optString("phone"), "Phone");
        } else Json.required(p.optString("name"), "Ingredient");
      }
      boolean addresses = k.equals("addresses");
      JSONObject old = Json.find(state, k, "id", id);
      if (action.endsWith("default") && old.length() == 0)
        throw new IllegalArgumentException("Address not found.");
      boolean makeDefault = addresses && action.endsWith("save")
          && (Json.array(state, k).length() == 0 || p.optBoolean("is_default", old.optBoolean("is_default")));
      for (JSONObject saved : Json.list(state, k)) {
        JSONObject item = Json.parse(saved.toString());
        if (makeDefault) Json.put(item, "is_default", false);
        if (action.endsWith("default"))
          Json.put(item, "is_default", item.optString("id").equals(id));
        if (!item.optString("id").equals(id) || action.endsWith("default")) next.put(item);
      }
      if (action.endsWith("save")) {
        if (addresses) Json.put(p, "is_default", makeDefault);
        Json.put(p, "id", id);
        next.put(p);
      }
      if (addresses && next.length() > 0) {
        boolean hasDefault = false;
        for (int i = 0; i < next.length(); i++) hasDefault |= next.optJSONObject(i).optBoolean("is_default");
        if (!hasDefault) Json.put(next.optJSONObject(0), "is_default", true);
      }
      Json.put(state, k, next);
    } else throw new IllegalArgumentException("This action needs a connected store.");
    save();
    return Json.obj("ok", true);
  }

  private JSONArray updateLine(JSONArray cart, JSONObject change, boolean increment) {
    long id = change.optLong("product_id", -1);
    JSONObject product = Json.find(state, "products", "id", id);
    int requested = change.optInt("quantity", -1);
    if (requested < (increment ? 1 : 0) || requested > 99 || requested != change.optDouble("quantity"))
      throw new IllegalArgumentException("Choose a whole quantity up to 99.");
    String label = change.optString("variant_label");
    JSONArray next = new JSONArray();
    JSONObject previous = new JSONObject();
    int otherPacks = 0;
    for (int i = 0; i < cart.length(); i++) {
      JSONObject line = cart.optJSONObject(i);
      if (line == null) continue;
      if (line.optLong("product_id") == id && line.optString("variant_label").equals(label)) {
        previous = line;
      } else {
        next.put(line);
        if (line.optLong("product_id") == id) otherPacks += line.optInt("quantity");
      }
    }
    int quantity = requested + (increment ? previous.optInt("quantity") : 0);
    if (quantity == 0) return next;
    if (product.length() == 0 || !product.optBoolean("active", true)
        || quantity + otherPacks > Math.min(99, product.optInt("stock", 0)))
      throw new IllegalArgumentException("Quantity exceeds available stock for " + product.optString("name", "this item") + ".");
    JSONObject entry = Json.obj("product_id", id, "quantity", quantity,
        "required", change.optBoolean("required", previous.optBoolean("required", true)));
    if (!label.isEmpty()) {
      Json.put(entry, "variant_label", label);
      Json.put(entry, "variant_price", change.optDouble("variant_price",
          previous.optDouble("variant_price", product.optDouble("price"))));
    }
    return next.put(entry);
  }
}
