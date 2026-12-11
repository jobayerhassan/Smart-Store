package member3catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import member1backend.Json;
import org.json.JSONArray;
import org.json.JSONObject;

/** Pure selection helpers for the live customer snapshot. Never manufactures store or account data. */
public final class HomeContent {
  private HomeContent() {}

  /** Only call a section personalised when its returned products have actual account signals. */
  public static final class Selection {
    public final List<JSONObject> items;
    public final boolean personalized;

    private Selection(List<JSONObject> items, boolean personalized) {
      this.items = Collections.unmodifiableList(new ArrayList<>(items));
      this.personalized = personalized;
    }
  }

  public static boolean published(JSONObject p) {
    if (!p.optBoolean("active",true)) return false;
    for (String flag:new String[]{"sample_price","sample_stock"})
      if (p.has(flag) && !p.isNull(flag) && !"false".equalsIgnoreCase(p.optString(flag).trim())) return false;
    return true;
  }

  public static List<JSONObject> activeProducts(JSONObject snapshot) {
    LinkedHashMap<Long, JSONObject> products = new LinkedHashMap<>();
    for (JSONObject product : list(snapshot, "products")) {
      long id = positiveId(product, "id");
      if (id <= 0 || !published(product)
          || product.optString("name").trim().isEmpty() || priceCents(product, "price") <= 0) continue;
      products.putIfAbsent(id, product);
    }
    return new ArrayList<>(products.values());
  }

  /** Most recent delivered purchases, resolved to today's active, available catalog records. */
  public static List<JSONObject> buyAgain(JSONObject snapshot, int limit) {
    if (limit <= 0 || isAdmin(snapshot)) return new ArrayList<>();
    Map<Long, JSONObject> catalog = index(activeProducts(snapshot));
    LinkedHashMap<Long, JSONObject> result = new LinkedHashMap<>();
    for (JSONObject order : deliveredOrders(snapshot)) {
      for (JSONObject line : list(order, "items")) {
        long id = positiveId(line, "product_id");
        JSONObject product = catalog.get(id);
        if (product == null || !available(product) || line.optInt("quantity") <= 0) continue;
        result.putIfAbsent(id, product);
        if (result.size() >= limit) return new ArrayList<>(result.values());
      }
    }
    return new ArrayList<>(result.values());
  }

  /** Real wishlist/purchase signals first; otherwise a diverse, plainly labelled catalog selection. */
  public static Selection recommendations(JSONObject snapshot, int limit) {
    List<JSONObject> products = activeProducts(snapshot);
    products.removeIf(product -> !available(product));
    if (limit <= 0) return new Selection(Collections.emptyList(), false);
    Map<Long, JSONObject> catalog = index(products);
    Set<Long> favorites = favorites(snapshot);
    Set<Long> purchased = new HashSet<>();
    Set<String> groups = new HashSet<>();
    for (Long id : favorites) {
      JSONObject product = catalog.get(id);
      if (product != null) groups.add(group(product));
    }
    if (!isAdmin(snapshot)) for (JSONObject order : deliveredOrders(snapshot)) {
      for (JSONObject line : list(order, "items")) {
        if (line.optInt("quantity") <= 0) continue;
        long id = positiveId(line, "product_id");
        JSONObject product = catalog.get(id);
        if (product == null) continue;
        purchased.add(id);
        groups.add(group(product));
      }
    }
    groups.remove("");
    Map<Long, Integer> rank = new HashMap<>();
    List<JSONObject> related = new ArrayList<>();
    for (JSONObject product : products) {
      long id = positiveId(product, "id");
      int score = (favorites.contains(id) ? 6 : 0) + (purchased.contains(id) ? 3 : 0)
          + (!group(product).isEmpty() && groups.contains(group(product)) ? 1 : 0);
      if (score > 0) { rank.put(id, score); related.add(product); }
    }
    Comparator<JSONObject> stable = Comparator.comparing(
        (JSONObject product) -> product.optString("name").toLowerCase(Locale.ROOT))
        .thenComparingLong(product -> positiveId(product, "id"));
    if (!related.isEmpty()) {
      related.sort(Comparator.comparingInt((JSONObject product) -> rank.get(positiveId(product, "id")))
          .reversed().thenComparing(stable));
      return new Selection(diverse(related, limit), true);
    }
    products.sort(stable);
    return new Selection(diverse(products, limit), false);
  }

  /** Discounts require a positive current price and a confirmed previous price. */
  public static List<JSONObject> deals(JSONObject snapshot, int limit) {
    List<JSONObject> deals = new ArrayList<>();
    if (limit <= 0) return deals;
    for (JSONObject product : activeProducts(snapshot)) if (isDeal(product)) deals.add(product);
    deals.sort(Comparator.comparingLong((JSONObject product) ->
        priceCents(product, "old_price") - priceCents(product, "price")).reversed()
        .thenComparingLong(product -> positiveId(product, "id")));
    return new ArrayList<>(deals.subList(0, Math.min(limit, deals.size())));
  }

  public static boolean isDeal(JSONObject product) {
    long price = priceCents(product, "price"), previous = priceCents(product, "old_price");
    return product.optBoolean("active", true) && available(product) && price > 0 && previous > price
        && !product.optBoolean("sample_price", false);
  }

  /** Live top-level category IDs are retained so taps browse an actual department. */
  public static List<JSONObject> categories(JSONObject snapshot, int limit) {
    Map<String, Integer> counts = new HashMap<>();
    Map<String, String> thumbnails = new HashMap<>();
    for (JSONObject product : activeProducts(snapshot)) {
      String category = product.optString("category").trim();
      if (category.isEmpty()) continue;
      counts.put(category, counts.getOrDefault(category, 0) + 1);
      String image = product.optString("image_url").trim();
      if (image.startsWith("https://")) thumbnails.putIfAbsent(category, image);
    }
    List<JSONObject> result = new ArrayList<>();
    Set<String> seen = new HashSet<>();
    if (limit <= 0) return result;
    for (JSONObject category : list(snapshot, "categories")) {
      String id = category.optString("id").trim();
      if (id.isEmpty() || !category.optString("parent_id").trim().isEmpty()
          || category.optString("name").trim().isEmpty() || !category.optBoolean("active", true)
          || counts.getOrDefault(id, 0) == 0 || !seen.add(id)) continue;
      JSONObject copy = Json.parse(category.toString());
      Json.put(copy, "product_count", counts.get(id));
      Json.put(copy, "thumbnail_url", thumbnails.getOrDefault(id, ""));
      result.add(copy);
      if (result.size() >= limit) break;
    }
    return result;
  }

  /** Current catalog-price subtotal, excluding delivery. -1 means it cannot be calculated reliably. */
  public static long cartSubtotalCents(JSONObject snapshot) {
    if (snapshot == null || snapshot.optJSONArray("cart") == null) return -1;
    Map<Long, JSONObject> catalog = index(activeProducts(snapshot));
    Map<Long, Long> quantities = new LinkedHashMap<>();
    JSONArray cart = snapshot.optJSONArray("cart");
    try {
      for (int i = 0; i < cart.length(); i++) {
        JSONObject line = cart.optJSONObject(i);
        if (line == null) return -1;
        long id = positiveId(line, "product_id"), quantity = whole(line.opt("quantity"));
        if (id <= 0 || quantity <= 0 || quantity > 99 || !catalog.containsKey(id)) return -1;
        // The canonical cart has one entry per product. Duplicate records need a refresh.
        if (quantities.put(id, quantity) != null) return -1;
      }
      long total = 0;
      for (Map.Entry<Long, Long> entry : quantities.entrySet())
        total = Math.addExact(total, Math.multiplyExact(priceCents(catalog.get(entry.getKey()), "price"), entry.getValue()));
      return total;
    } catch (RuntimeException invalid) { return -1; }
  }

  /** No inferred weekly budget. A saved-plan budget is not a general household spending limit. */
  public static Long savedBudgetCents(JSONObject snapshot) {
    if (snapshot == null || !snapshot.has("shopping_budget_cents")) return null;
    try {
      long value = whole(snapshot.opt("shopping_budget_cents"));
      return value > 0 && value <= 100000000000L ? value : null;
    } catch (RuntimeException invalid) { return null; }
  }

  /** Review suggestions only: lack of a pantry entry does not prove an item has run out. */
  public static List<JSONObject> refillCandidates(JSONObject snapshot, LocalDate today, int limit) {
    List<JSONObject> result = new ArrayList<>();
    if (limit <= 0 || today == null) return result;
    Set<Long> cartIds = new HashSet<>();
    for (JSONObject line : list(snapshot, "cart"))
      if (line.optInt("quantity") > 0) cartIds.add(positiveId(line, "product_id"));
    for (JSONObject product : buyAgain(snapshot, Integer.MAX_VALUE)) {
      if (cartIds.contains(positiveId(product, "id")) || hasPantryRecord(snapshot, product, today)) continue;
      result.add(product);
      if (result.size() >= limit) break;
    }
    return result;
  }

  /** Counts only valid, recorded dates; this is a reminder, not a food-safety guarantee. */
  public static int expiringPantryCount(JSONObject snapshot, LocalDate today, int days) {
    if (today == null || days < 0 || days > 366) return 0;
    int count = 0;
    LocalDate through = today.plusDays(days);
    for (JSONObject item : list(snapshot, "pantry")) {
      if (!(item.optDouble("quantity", 0) > 0)) continue;
      try {
        LocalDate date = LocalDate.parse(item.optString("expiry").trim());
        if (!date.isBefore(today) && !date.isAfter(through)) count++;
      } catch (RuntimeException invalid) { /* Unknown dates remain visible in Pantry. */ }
    }
    return count;
  }

  /** Exact department/subcategory filters avoid confusing hair oil with cooking oil or pet food with meat. */
  public static List<JSONObject> filter(List<JSONObject> products, String chip) {
    List<JSONObject> result = new ArrayList<>();
    if (products == null) return result;
    for (JSONObject product : products) {
      String category = product.optString("category"), subcategory = product.optString("subcategory");
      boolean match;
      switch (chip == null ? "All" : chip) {
        case "Offers": match = isDeal(product); break;
        case "Cooking": match = "spices_oil".equals(category)
            || "food-rice-pulses".equals(subcategory) || "food-pantry".equals(subcategory); break;
        case "Fruits & Veg": match = "food-fruits".equals(subcategory) || "food-vegetables".equals(subcategory); break;
        case "Fish & Meat": match = "fish_meat".equals(category); break;
        case "Dairy & Eggs": match = "food-dairy-eggs".equals(subcategory); break;
        default: match = true; break;
      }
      if (match) result.add(product);
    }
    return result;
  }

  private static boolean hasPantryRecord(JSONObject snapshot, JSONObject product, LocalDate today) {
    String name = words(product.optString("name"));
    String localName = words(product.optString("nameBn", product.optString("name_bn")));
    for (JSONObject item : list(snapshot, "pantry")) {
      double quantity = item.optDouble("quantity", 0);
      if (!Double.isFinite(quantity) || quantity <= 0) continue;
      String itemName = words(item.optString("name"));
      if (itemName.isEmpty() || (!phrase(name, itemName) && !phrase(localName, itemName)
          && !phrase(itemName, name))) continue;
      String expiry = item.optString("expiry").trim();
      if (expiry.isEmpty() || "null".equals(expiry)) return true;
      try { if (!LocalDate.parse(expiry).isBefore(today)) return true; }
      catch (RuntimeException unknownDate) { return true; }
    }
    return false;
  }

  private static List<JSONObject> diverse(List<JSONObject> products, int limit) {
    List<JSONObject> result = new ArrayList<>();
    Set<String> groups = new HashSet<>();
    Set<Long> ids = new HashSet<>();
    for (JSONObject product : products) {
      if (groups.add(group(product))) {
        result.add(product); ids.add(positiveId(product, "id"));
        if (result.size() >= limit) return result;
      }
    }
    for (JSONObject product : products) {
      if (ids.add(positiveId(product, "id"))) result.add(product);
      if (result.size() >= limit) break;
    }
    return result;
  }

  private static String group(JSONObject product) {
    String sub = product.optString("subcategory").trim();
    return sub.isEmpty() ? product.optString("category").trim() : sub;
  }

  private static List<JSONObject> deliveredOrders(JSONObject snapshot) {
    List<JSONObject> orders = list(snapshot, "orders");
    orders.removeIf(order -> !"DELIVERED".equals(order.optString("status")));
    orders.sort(Comparator.comparingLong(HomeContent::orderTime).reversed()
        .thenComparing(Comparator.comparingLong((JSONObject order) -> positiveId(order, "id")).reversed()));
    return orders;
  }

  private static long orderTime(JSONObject order) {
    String value = order.optString("delivered_at").trim();
    if (value.isEmpty() || "null".equals(value)) value = order.optString("created_at");
    try { return OffsetDateTime.parse(value).toInstant().toEpochMilli(); }
    catch (RuntimeException invalid) {
      try { return Instant.parse(value).toEpochMilli(); }
      catch (RuntimeException alsoInvalid) { return 0; }
    }
  }

  private static Set<Long> favorites(JSONObject snapshot) {
    Set<Long> result = new LinkedHashSet<>();
    if (snapshot == null || isAdmin(snapshot)) return result;
    JSONArray favorites = snapshot.optJSONArray("wishlist");
    if (favorites != null) for (int i = 0; i < favorites.length(); i++) {
      try { long id = whole(favorites.opt(i)); if (id > 0) result.add(id); }
      catch (RuntimeException ignored) { }
    }
    return result;
  }

  private static boolean isAdmin(JSONObject snapshot) {
    return snapshot != null && "ADMIN".equals(Json.object(snapshot, "profile").optString("role"));
  }

  private static boolean available(JSONObject product) {
    double price = product.optDouble("price", Double.NaN);
    return product.optInt("stock", 0) > 0 && Double.isFinite(price) && price > 0
        && priceCents(product, "price") > 0
        && !product.optBoolean("sample_price", false)
        && !product.optBoolean("sample_stock", false);
  }

  private static Map<Long, JSONObject> index(List<JSONObject> products) {
    Map<Long, JSONObject> result = new LinkedHashMap<>();
    for (JSONObject product : products) result.put(positiveId(product, "id"), product);
    return result;
  }

  private static List<JSONObject> list(JSONObject source, String key) {
    return source == null ? new ArrayList<>() : Json.list(source, key);
  }

  private static long positiveId(JSONObject object, String key) {
    try { long id = whole(object.opt(key)); return id > 0 ? id : -1; }
    catch (RuntimeException invalid) { return -1; }
  }

  private static long whole(Object value) { return new BigDecimal(String.valueOf(value)).longValueExact(); }

  private static long priceCents(JSONObject object, String key) {
    try {
      BigDecimal value = new BigDecimal(object.optString(key));
      if (value.signum() < 0 || value.compareTo(new BigDecimal("10000000")) > 0) return -1;
      return value.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact();
    } catch (RuntimeException invalid) { return -1; }
  }

  private static String words(String input) {
    return Normalizer.normalize(input, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ").trim().replaceAll("\\s+", " ");
  }

  private static boolean phrase(String haystack, String needle) {
    return !needle.isEmpty() && (" " + haystack + " ").contains(" " + needle + " ");
  }
}
