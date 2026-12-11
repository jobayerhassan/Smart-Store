/*
 * @author Member 1 (Project Head)
 */
package member1backend;

import java.util.*;
import org.json.*;

/**
 * High-performance built-in Super Shop catalog (520+ Bangladeshi multi-brand, multi-size products)
 * across all 11 departments. Built lazily in memory once and merged seamlessly with Supabase data.
 */
public final class SuperShopCatalog {
  private static volatile List<JSONObject> CACHED;

  private SuperShopCatalog() {}

  public static List<JSONObject> all() {
    List<JSONObject> local = CACHED;
    if (local != null) return local;
    synchronized (SuperShopCatalog.class) {
      if (CACHED == null) {
        CACHED = buildCatalog();
      }
      return CACHED;
    }
  }

  /** Merges built-in 520+ catalog products into any Supabase/Demo snapshot without duplicates. */
  public static void mergeInto(JSONObject state) {
    if (state == null) return;
    JSONArray existing = state.optJSONArray("products");
    if (existing == null) {
      existing = new JSONArray();
      Json.put(state, "products", existing);
    }

    Set<String> seenNames = new HashSet<>();
    for (int i = 0; i < existing.length(); i++) {
      JSONObject p = existing.optJSONObject(i);
      if (p == null) continue;
      if (!"family-v1".equals(p.optString("catalog_seed"))) enrichExisting(p, i);
      seenNames.add(norm(p.optString("name")));
    }

    for (JSONObject item : all()) {
      String key = norm(item.optString("name"));
      if (!seenNames.contains(key)) {
        existing.put(Json.parse(item.toString()));
        seenNames.add(key);
      }
    }
  }

  private static String norm(String s) {
    return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
  }

  private static void enrichExisting(JSONObject p, int idx) {
    String name = p.optString("name", "");
    String low = name.toLowerCase(Locale.ROOT);
    String sub = p.optString("subcategory", "").toLowerCase(Locale.ROOT);

    if (p.optString("sku").isEmpty()) Json.put(p, "sku", "SS-DB-" + p.optLong("id", idx + 1));
    if (p.optString("nameBn").isEmpty()) Json.put(p, "nameBn", name);
    if (p.optString("brand").isEmpty()) Json.put(p, "brand", "Smart Fresh");
    if (p.optDouble("mrp", 0) <= 0)
      Json.put(p, "mrp", p.optDouble("old_price", p.optDouble("price", 0)));
    if (!p.has("stockQty")) Json.put(p, "stockQty", p.optInt("stock", 0));
    if (!p.has("stock")) Json.put(p, "stock", p.optInt("stockQty", 0));
    if (!p.has("daysToExpiry")) Json.put(p, "daysToExpiry", (idx % 6) + 2);
    if (!p.has("isEcoEligible")) Json.put(p, "isEcoEligible", idx % 2 == 0);
    if (!p.has("rating")) Json.put(p, "rating", 4.6);
    if (p.optString("description").isEmpty())
      Json.put(p, "description", "Fresh super-shop essential quality-checked daily.");
    if (p.optString("storageTip").isEmpty())
      Json.put(p, "storageTip", "Store in a cool, dry place.");

    String origCat = p.optString("category", "").trim().toLowerCase(Locale.ROOT);
    if (origCat.isEmpty() || origCat.equals("food")) {
      if (low.contains("oil") || low.contains("spice") || low.contains("masala") || low.contains("salt") || low.contains("ghee") || sub.contains("oil") || sub.contains("spice")) {
        Json.put(p, "category", "spices_oil");
        Json.put(p, "department", "Spices & Oil");
        if (p.optString("drawableKey").isEmpty()) Json.put(p, "drawableKey", "cat_spices");
        if (p.optString("sizeOptions").isEmpty() && low.contains("oil")) {
          Json.put(p, "sizeOptions", "0.5L:102|1L:198|2L:396|5L:980|10L:1940");
        }
      } else if (low.contains("fish") || low.contains("chicken") || low.contains("beef") || low.contains("mutton") || sub.contains("fish") || sub.contains("meat")) {
        Json.put(p, "category", "fish_meat");
        Json.put(p, "department", "Fish & Meat");
      }
    }

    String cat = p.optString("category", "").trim().toLowerCase(Locale.ROOT);
    if (cat.equals("fish_meat") || p.optString("department", "").equalsIgnoreCase("Fish & Meat")) {
      if (low.contains("chicken") || low.contains("beef") || low.contains("mutton") || low.contains("meat") || sub.contains("chicken") || sub.contains("beef") || sub.contains("mutton") || sub.contains("meat")) {
        Json.put(p, "drawableKey", "sub_chicken_meat");
      } else if (low.contains("fish") || sub.contains("fish")) {
        Json.put(p, "drawableKey", "sub_river_fish");
      } else {
        if (p.optString("drawableKey").isEmpty()) Json.put(p, "drawableKey", "cat_fish");
      }
    } else {
      if (p.optString("department").isEmpty()) Json.put(p, "department", p.optString("category", "food"));
      if (p.optString("drawableKey").isEmpty()) {
        if (sub.contains("fruit")) Json.put(p, "drawableKey", "sub_fruits");
        else if (sub.contains("veg")) Json.put(p, "drawableKey", "sub_vegetables");
        else if (sub.contains("rice") || sub.contains("pulse")) Json.put(p, "drawableKey", "sub_rice_dal");
        else if (sub.contains("dairy") || sub.contains("milk") || sub.contains("egg")) Json.put(p, "drawableKey", "sub_dairy_eggs");
        else Json.put(p, "drawableKey", "cat_food");
      }
    }
  }

  private static final class IdGen {
    long next = 10001;
    long get() { return next++; }
  }

  private static void addMultiBrand(
      List<JSONObject> out,
      IdGen idGen,
      String category,
      String department,
      String subcategory,
      String itemEn,
      String itemBn,
      String[] brands,
      String defaultUnit,
      double basePrice,
      String sizeOptionsTemplate,
      int expiryDays,
      boolean eco,
      String drawableKey,
      String icon,
      String desc,
      String tip) {
    for (int i = 0; i < brands.length; i++) {
      String brand = brands[i];
      double delta = (i % 4) * 4.0;
      double price = Math.max(15, Math.round(basePrice + delta));
      double mrp = Math.round(price * 1.08);
      long id = idGen.get();
      String fullName = brand.equals("Local Farm") || brand.equals("Smart Fresh")
          ? itemEn : (brand + " " + itemEn);
      String fullBn = brand + " " + itemBn;

      // Scale sizeOptions prices slightly per brand for realism
      String sizeOpts = scaleSizes(sizeOptionsTemplate, delta);

      JSONObject p = new JSONObject();
      Json.put(p, "id", id);
      Json.put(p, "local_only", true);
      Json.put(p, "sku", "SS-" + category.toUpperCase(Locale.ROOT).substring(0, Math.min(3, category.length())) + "-" + id);
      Json.put(p, "name", fullName);
      Json.put(p, "nameBn", fullBn);
      Json.put(p, "category", category);
      Json.put(p, "department", department);
      Json.put(p, "subcategory", subcategory);
      Json.put(p, "brand", brand);
      Json.put(p, "unit", defaultUnit);
      Json.put(p, "price", price);
      Json.put(p, "old_price", mrp);
      Json.put(p, "mrp", mrp);
      Json.put(p, "sizeOptions", sizeOpts);
      Json.put(p, "stock", 30 + (int) (id % 45));
      Json.put(p, "stockQty", 30 + (int) (id % 45));
      Json.put(p, "daysToExpiry", expiryDays);
      Json.put(p, "isEcoEligible", eco);
      Json.put(p, "rating", Math.round((4.4 + (id % 6) * 0.1) * 10.0) / 10.0);
      Json.put(p, "sales", 20 + (int) ((id * 7) % 180));
      Json.put(p, "active", true);
      Json.put(p, "created_at", "2026-11-15T00:00:00Z");
      Json.put(p, "description", desc);
      Json.put(p, "storageTip", tip);
      Json.put(p, "drawableKey", drawableKey);
      Json.put(p, "icon", icon);
      Json.put(p, "image_url", "");
      out.add(p);
    }
  }

  private static String scaleSizes(String template, double delta) {
    if (template == null || template.isEmpty()) return "";
    String[] parts = template.split("\\|");
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < parts.length; i++) {
      String[] kv = parts[i].split(":");
      if (kv.length != 2) continue;
      double val = Double.parseDouble(kv[1]) + (delta * (i + 1) * 0.5);
      if (sb.length() > 0) sb.append("|");
      sb.append(kv[0]).append(":").append(Math.round(val));
    }
    return sb.toString();
  }

  private static List<JSONObject> buildCatalog() {
    List<JSONObject> out = new ArrayList<>(560);
    IdGen id = new IdGen();

    // =========================================================================
    // 1. SPICES & OIL (category = "spices_oil") — Oils 0.5L..10L + All Spices
    // =========================================================================
    String[] oilBrands = {"Fresh", "Rupchanda", "Teer", "Pusti", "Bashundhara", "ACI Pure"};
    String[] mustardBrands = {"Radhuni", "Teer", "Pran", "ACI Pure", "Suresh", "Fresh"};
    String[] sunBrands = {"Fresh", "Rupchanda", "Fortune", "Teer", "Olio"};
    String[] spiceBrands = {"Radhuni", "ACI Pure", "Pran", "Fresh", "BD Foods", "Arku"};
    String[] wholeBrands = {"Smart Fresh", "Radhuni", "ACI Pure", "Pran"};
    String[] gheeBrands = {"Aarong Dairy", "Baghabari", "Pran", "Radhuni", "Milk Vita"};
    String[] saltBrands = {"ACI Pure", "Fresh", "Confidence", "Molla Super", "Teer"};

    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "oil",
        "Fortified Soyabean Oil", "ফর্টিফাইড সয়াবিন তেল", oilBrands, "1 L", 198,
        "0.5L:102|1L:198|2L:396|5L:980|10L:1940", 240, false, "sub_cooking_oil", "oil",
        "Vitamin A & D fortified pure refined soyabean oil for everyday cooking.",
        "Keep bottle tightly sealed away from direct heat.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "oil",
        "Pure Mustard Oil (Sorisha Tel)", "খাঁটি সরিষার তেল", mustardBrands, "500 ml", 175,
        "0.5L:175|1L:340|2L:670|5L:1640|10L:3250", 300, false, "sub_cooking_oil", "oil",
        "Traditional cold-pressed ghani mustard oil with authentic pungency.",
        "Store in a cool dry place away from moisture.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "oil",
        "Refined Sunflower Oil", "সানফ্লাওয়ার অয়েল", sunBrands, "1 L", 315,
        "0.5L:165|1L:315|2L:620|5L:1520|10L:2990", 240, false, "sub_cooking_oil", "oil",
        "Heart-friendly light sunflower oil rich in natural Vitamin E.",
        "Store away from direct sunlight.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "oil",
        "Rice Bran Cooking Oil", "রাইস ব্র্যান অয়েল", new String[]{"Fresh", "Rupchanda", "Teer", "ACI Pure"}, "1 L", 265,
        "0.5L:138|1L:265|2L:525|5L:1290|10L:2550", 240, false, "sub_cooking_oil", "oil",
        "High smoke-point heart-healthy rice bran oil with Oryzanol.",
        "Store in cool kitchen cabinet.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "oil",
        "Extra Virgin Olive Oil", "এক্সট্রা ভার্জিন অলিভ অয়েল", new String[]{"Borges", "Olitalia", "RS", "Figaro"}, "500 ml", 790,
        "0.25L:420|0.5L:790|1L:1520", 365, false, "sub_cooking_oil", "oil",
        "Cold-pressed Mediterranean extra virgin olive oil for salads & light sauteing.",
        "Keep in dark bottle away from light.");

    // Ground Spices (Jira, Moris, Dhonia, Holud, Panchforon, Mixes)
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Cumin (Jeera) Powder", "জিরার গুঁড়া", spiceBrands, "100 g", 168,
        "50g:88|100g:168|200g:330|500g:810", 180, false, "sub_masala_mix", "spices",
        "Aromatic roasted cumin powder packed to lock in fresh fragrance.",
        "Keep jar or pack tightly sealed.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Red Chili (Morich) Powder", "মরিচের গুঁড়া", spiceBrands, "200 g", 145,
        "50g:40|100g:75|200g:145|500g:355", 180, false, "sub_masala_mix", "spices",
        "Sun-dried selected red chilies finely ground for rich color and heat.",
        "Store in airtight dry container.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Coriander (Dhonia) Powder", "ধনিয়া গুঁড়া", spiceBrands, "200 g", 105,
        "50g:30|100g:55|200g:105|500g:255", 180, false, "sub_masala_mix", "spices",
        "Freshly milled pure coriander powder for curries and bhuna.",
        "Keep away from damp air.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Turmeric (Holud) Powder", "হলুদের গুঁড়া", spiceBrands, "200 g", 102,
        "50g:28|100g:52|200g:102|500g:248", 180, false, "sub_masala_mix", "spices",
        "High-curcumin pure golden turmeric powder with natural aroma.",
        "Store in dry airtight jar.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Panchforon Powder (5-Spice)", "পাঁচফোড়ন গুঁড়া", spiceBrands, "50 g", 30,
        "50g:30|100g:58|200g:112", 180, false, "sub_masala_mix", "spices",
        "Traditional Bengali five-spice blend for dal, pickles, and vegetables.",
        "Seal tightly after every use.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Garam Masala Powder", "গরম মসলা গুঁড়া", spiceBrands, "50 g", 68,
        "50g:68|100g:130|200g:255", 180, false, "sub_masala_mix", "spices",
        "Balanced blend of cardamom, cinnamon, cloves, and nutmeg.",
        "Keep in airtight container.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Biryani & Kacchi Masala", "বিরিয়ানি মসলা", spiceBrands, "50 g", 65,
        "50g:65|100g:125", 180, false, "sub_masala_mix", "spices",
        "Authentic Dhaka-style aromatic biryani spice mix.",
        "Store in cool dry place.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala",
        "Chicken Roast & Curry Masala", "রোস্ট ও কারি মসলা", spiceBrands, "50 g", 58,
        "50g:58|100g:112", 180, false, "sub_masala_mix", "spices",
        "Ready spice blend for rich festive roast and meat curries.",
        "Keep sealed away from humidity.");

    // Whole Spices
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Green Cardamom (Elachi)", "সাদা এলাচ", wholeBrands, "25 g", 234,
        "25g:234|50g:455|100g:890", 240, false, "cat_spices", "spices",
        "Bold aromatic whole green cardamom pods.", "Keep in airtight glass jar.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Black Cardamom (Kalo Elach)", "কালো এলাচ", wholeBrands, "50 g", 243,
        "25g:125|50g:243|100g:475", 240, false, "cat_spices", "spices",
        "Smoky whole black cardamom ideal for beef curry and pulao.", "Store in dry jar.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Whole Cloves (Labongo)", "লবঙ্গ", wholeBrands, "25 g", 86,
        "25g:86|50g:168|100g:330", 240, false, "cat_spices", "spices",
        "Hand-picked oil-rich whole cloves.", "Keep tightly sealed.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Black Pepper (Gol Morich)", "গোল মরিচ", wholeBrands, "50 g", 113,
        "50g:113|100g:220|200g:430", 240, false, "cat_spices", "spices",
        "Sharp whole black peppercorns for soups, roasts, and curries.", "Store in dry place.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Cinnamon Sticks (Daruchini)", "দারুচিনি", wholeBrands, "50 g", 62,
        "50g:62|100g:120|200g:235", 240, false, "cat_spices", "spices",
        "Sweet fragrant rolled cinnamon bark.", "Store in airtight jar.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Shahi Cumin (Shahi Jeera)", "শাহী জিরা", wholeBrands, "50 g", 132,
        "50g:132|100g:258", 240, false, "cat_spices", "spices",
        "Fine royal cumin seeds for kacchi biryani and rezala.", "Keep sealed.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Whole Nutmeg (Joyfal) & Mace", "জয়ফল ও জয়ত্রী", wholeBrands, "25 g", 55,
        "25g:55|50g:105", 240, false, "cat_spices", "spices",
        "Whole aromatic nutmeg and mace for traditional recipes.", "Keep in dry jar.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Fenugreek (Methi) & Kalojira", "মেথি ও কালোজিরা", wholeBrands, "100 g", 48,
        "50g:26|100g:48|200g:92", 240, false, "cat_spices", "spices",
        "Clean whole fenugreek and black cumin seeds.", "Keep dry.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Whole Bay Leaf (Tejpata)", "তেজপাতা", wholeBrands, "50 g", 35,
        "50g:35|100g:65", 240, false, "cat_spices", "spices",
        "Sun-dried aromatic whole bay leaves.", "Store in dry cabinet.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "spice",
        "Whole Panchforon Mix", "আস্ত পাঁচফোড়ন", wholeBrands, "100 g", 48,
        "50g:26|100g:48|200g:92", 240, false, "cat_spices", "spices",
        "Whole five-spice tempering blend.", "Store in dry jar.");

    // Ghee & Salt
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "salt",
        "Pure Cow Ghee", "খাঁটি গাওয়া ঘি", gheeBrands, "400 g", 740,
        "200g:385|400g:740|900g:1620", 180, true, "cat_spices", "oil",
        "Granular aromatic pure cow milk ghee.", "Keep lid closed at room temperature.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "salt",
        "Vacuum Iodized Salt", "আয়োডিনযুক্ত লবণ", saltBrands, "1 kg", 38,
        "500g:20|1kg:38|2kg:74", 365, false, "cat_spices", "spices",
        "Free-flowing vacuum-evaporated iodized table salt.", "Keep in moisture-proof jar.");

    // =========================================================================
    // 2. FRESH FOOD (category = "food") — Fruits, Vegetables, Rice & Dal, Dairy & Eggs
    // =========================================================================
    String[] farmBrands = {"Local Farm", "Agro Fresh", "Smart Fresh", "Organic Valley"};
    String[] riceBrands = {"ACI Pure", "Teer", "Pran", "Bashundhara", "Fresh", "Chashi"};
    String[] dairyBrands = {"Aarong Dairy", "Milk Vita", "Pran Dairy", "Farm Fresh", "Arla"};

    // Fruits
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Red Fuji Apples", "রেড ফুজি আপেল", new String[]{"Fresh Import", "Smart Fresh", "Agro Fresh"}, "1 kg", 320, "500g:165|1kg:320|2kg:625", 6, true, "sub_fruits", "apple", "Crisp, naturally sweet imported Fuji apples.", "Refrigerate in crisper drawer.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Green Granny Apples", "সবুজ আপেল", new String[]{"Fresh Import", "Smart Fresh"}, "1 kg", 340, "500g:175|1kg:340|2kg:665", 6, true, "sub_fruits", "apple", "Tangy crisp green apples.", "Keep refrigerated.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Sagor Bananas", "সাগর কলা", farmBrands, "4 pcs", 30, "4pcs:30|8pcs:58|12pcs:85", 2, false, "sub_fruits", "banana", "Ripe farm-fresh potassium-rich Sagor bananas.", "Keep at room temperature.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Sabri Bananas", "সবরি কলা", new String[]{"Local Farm", "Agro Fresh", "Smart Fresh"}, "4 pcs", 38, "4pcs:38|12pcs:110", 2, false, "sub_fruits", "banana", "Sweet aromatic local Sabri bananas.", "Store in cool ventilated spot.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Malta Oranges", "মাল্টা কমলা", new String[]{"Citrus Co.", "Fresh Import", "Smart Fresh"}, "500 g", 150, "500g:150|1kg:290|2kg:565", 5, true, "sub_fruits", "orange", "Juicy Vitamin-C rich sweet oranges.", "Keep cool or chilled.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Fresh Pomegranate (Dalim)", "তাজা ডালিম", new String[]{"Fresh Import", "Smart Fresh", "Agro Fresh"}, "500 g", 240, "500g:240|1kg:470", 7, true, "sub_fruits", "apple", "Ruby-red sweet pomegranate seeds.", "Refrigerate up to 10 days.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Seedless Red Grapes", "লাল আঙুর", new String[]{"Fresh Import", "Smart Fresh"}, "500 g", 260, "250g:135|500g:260|1kg:510", 4, true, "sub_fruits", "apple", "Sweet crunchy seedless grapes.", "Keep chilled.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Fresh Papaya (Pepe)", "পাকা পেঁপে", new String[]{"Local Farm", "Agro Fresh"}, "1 kg", 120, "1kg:120|2kg:230", 3, true, "sub_fruits", "banana", "Naturally ripened sweet papaya.", "Refrigerate once cut.");
    addMultiBrand(out, id, "food", "Fresh Food", "fruit", "Sweet Guava (Peyara)", "থাই পেয়ারা", new String[]{"Local Farm", "Agro Fresh", "Organic Valley"}, "1 kg", 95, "500g:50|1kg:95", 4, true, "sub_fruits", "apple", "Crunchy Thai guava rich in Vitamin C.", "Keep cool.");

    // Vegetables & Dry Veg
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Deshi Piyaj (Local Onion)", "দেশি পেঁয়াজ", farmBrands, "1 kg", 45, "500g:24|1kg:45|2kg:88|5kg:215", 14, true, "sub_vegetables", "tomato", "Fresh local red onions for daily cooking.", "Store in airy basket.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Indian Piyaj (Onion)", "ইন্ডিয়ান পেঁয়াজ", new String[]{"Imported", "Smart Fresh"}, "1 kg", 42, "1kg:42|2kg:82|5kg:200", 14, true, "sub_vegetables", "tomato", "Large dry red onions.", "Store in cool dry basket.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Deshi Rosun (Garlic)", "দেশি রসুন", farmBrands, "500 g", 110, "250g:58|500g:110|1kg:215", 14, true, "sub_vegetables", "tomato", "Aromatic local garlic bulbs.", "Keep dry and ventilated.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Ginger (Ada)", "তাজা আদা", new String[]{"Local Farm", "Imported", "Agro Fresh"}, "500 g", 145, "250g:75|500g:145|1kg:280", 10, true, "sub_vegetables", "tomato", "Juicy fresh ginger roots.", "Keep in refrigerator crisper.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Deshi Tomatoes", "দেশি টমেটো", farmBrands, "500 g", 45, "500g:45|1kg:85|2kg:165", 3, true, "sub_vegetables", "tomato", "Vine-ripened juicy red tomatoes.", "Refrigerate up to 5 days.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Diamond Potatoes (Alu)", "ডায়মন্ড আলু", farmBrands, "1 kg", 48, "1kg:48|2kg:92|5kg:225", 15, true, "sub_vegetables", "tomato", "Clean farm-fresh yellow potatoes.", "Store in cool dark basket.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Carrots (Gajor)", "তাজা গাজর", new String[]{"Local Farm", "Agro Fresh", "Organic Valley"}, "500 g", 65, "500g:65|1kg:125", 5, true, "sub_vegetables", "tomato", "Sweet crunchy orange carrots.", "Refrigerate in bag.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Green Chili (Kacha Morich)", "কাঁচা মরিচ", new String[]{"Local Farm", "Agro Fresh"}, "250 g", 45, "100g:20|250g:45|500g:85", 3, false, "sub_vegetables", "tomato", "Spicy fresh green chilies.", "Remove stems and chill.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Cucumber (Shosha)", "তাজা শসা", new String[]{"Local Farm", "Agro Fresh"}, "500 g", 40, "500g:40|1kg:75", 3, true, "sub_vegetables", "tomato", "Crisp salad cucumbers.", "Keep chilled.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Eggplant (Begun)", "তাজা বেগুন", new String[]{"Local Farm", "Agro Fresh"}, "500 g", 48, "500g:48|1kg:92", 3, true, "sub_vegetables", "tomato", "Tender purple eggplants.", "Refrigerate.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Okra (Dherosh)", "তাজা ঢেঁড়স", new String[]{"Local Farm", "Agro Fresh"}, "500 g", 45, "500g:45|1kg:88", 2, true, "sub_vegetables", "tomato", "Tender green okra pods.", "Cook within 2 days.");
    addMultiBrand(out, id, "food", "Fresh Food", "vegetable", "Fresh Broccoli & Cauliflower", "ব্রকলি ও ফুলকপি", new String[]{"Local Farm", "Organic Valley"}, "1 pc", 65, "1pc:65|2pcs:125", 3, true, "sub_vegetables", "tomato", "Farm-fresh crisp florets.", "Keep refrigerated.");

    // Rice, Dal, Atta & Sugar
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Miniket Premium Rice", "মিনিকেট চাল", riceBrands, "5 kg", 385, "1kg:80|2kg:158|5kg:385|10kg:760|25kg:1880", 180, true, "sub_rice_dal", "rice", "Aged fine-grain Miniket rice for fluffy daily meals.", "Keep in airtight dry bin.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Nazirshail Rice", "নাজিরশাইল চাল", riceBrands, "5 kg", 420, "1kg:88|2kg:172|5kg:420|10kg:830", 180, true, "sub_rice_dal", "rice", "Slender premium Nazirshail rice.", "Store in dry airtight container.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Chinigura Polao Rice", "চিনিগুঁড়া পোলাও চাল", riceBrands, "1 kg", 148, "1kg:148|2kg:290|5kg:715", 180, true, "sub_rice_dal", "rice", "Aromatic short-grain Chinigura rice for polao and biryani.", "Keep sealed away from insects.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Deshi Moshur Dal", "দেশি মসুর ডাল", riceBrands, "1 kg", 140, "500g:72|1kg:140|2kg:275|5kg:680", 150, true, "sub_rice_dal", "rice", "Clean unpolished red lentils rich in protein.", "Store in moisture-free jar.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Mug Dal (Yellow Lentils)", "মুগ ডাল", new String[]{"ACI Pure", "Teer", "Pran", "Fresh"}, "500 g", 95, "500g:95|1kg:185", 150, true, "sub_rice_dal", "rice", "Golden split mung dal for khichuri and bhuna dal.", "Keep dry.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Whole Wheat Atta", "হোল হুইট আটা", riceBrands, "2 kg", 120, "1kg:62|2kg:120|5kg:295", 90, false, "sub_rice_dal", "rice", "Soft stone-ground whole wheat flour for rotis.", "Seal tightly after opening.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Refined Maida Flour", "ময়দা", new String[]{"Teer", "Bashundhara", "Fresh", "ACI Pure"}, "2 kg", 142, "1kg:73|2kg:142", 90, false, "sub_rice_dal", "rice", "Fine white flour for parathas and baking.", "Keep sealed.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Refined White Sugar", "চিনি", new String[]{"Fresh", "Teer", "Igloo", "ACI Pure"}, "1 kg", 132, "1kg:132|2kg:260|5kg:640", 365, false, "sub_rice_dal", "rice", "Pure sparkling refined sugar.", "Keep in dry jar.");

    // Dairy & Eggs
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Pasteurized Liquid Milk", "তরল দুধ", dairyBrands, "1 L", 95, "500ml:50|1L:95", 2, false, "sub_dairy_eggs", "milk", "100% pure pasteurized fresh cow milk.", "Keep refrigerated below 4°C.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "UHT Full Cream Milk", "ইউএইচটি ফুল ক্রিম দুধ", dairyBrands, "1 L", 115, "200ml:28|500ml:60|1L:115", 90, false, "sub_dairy_eggs", "milk", "Long-life UHT full cream milk.", "Chill after opening.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Full Cream Milk Powder", "গুঁড়া দুধ", new String[]{"Dano", "Marks", "Diploma", "Aarong Dairy", "Fresh"}, "500 g", 445, "200g:185|500g:445|1kg:875", 240, false, "sub_dairy_eggs", "milk", "Rich instant full cream milk powder.", "Keep airtight.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Fresh Farm Brown Eggs", "ফার্মের লাল ডিম", new String[]{"Paragon", "Kazi Farms", "Aarong Dairy", "Local Farm"}, "12 pcs", 148, "6pcs:76|12pcs:148|30pcs:360", 3, false, "sub_dairy_eggs", "egg", "Grade-A clean protein-rich brown eggs.", "Refrigerate for longer freshness.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Sour Curd (Tok Doi)", "টক দই", new String[]{"Aarong Dairy", "Pran Dairy", "Farm Fresh"}, "500 g", 110, "250g:60|500g:110|1kg:210", 3, true, "sub_dairy_eggs", "milk", "Natural probiotic creamy sour yogurt.", "Keep chilled at 2-4°C.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Salted Dairy Butter", "মাখন (বাটার)", new String[]{"Aarong Dairy", "Milk Vita", "Arla", "Pran Dairy"}, "200 g", 260, "100g:135|200g:260", 30, false, "sub_dairy_eggs", "milk", "Creamy table butter for toast and baking.", "Keep refrigerated.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Mozzarella & Cheddar Cheese", "চিজ", new String[]{"Aarong Dairy", "Arla", "Pran Dairy"}, "200 g", 295, "200g:295|500g:710", 25, false, "sub_dairy_eggs", "milk", "Melty pizza & sandwich cheese block.", "Keep refrigerated.");

    // =========================================================================
    // 3. FISH & MEAT (category = "fish_meat")
    // =========================================================================
    String[] fishBrands = {"Padma Catch", "Smart Fresh", "Bengal Fish", "Local Catch"};
    String[] chickenBrands = {"Kazi Farms", "Paragon", "Bengal Meat", "CP Fresh", "Local Farm"};
    String[] meatBrands = {"Bengal Meat", "Smart Fresh", "Halal Butcher", "Deshi Agro"};

    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "fish", "Padma Rui Fish (Cut)", "পদ্মার রুই মাছ (কাটা)", fishBrands, "1 kg", 440, "500g:225|1kg:440|2kg:860", 2, true, "sub_river_fish", "fish", "Cleaned, descaled river Rui steaks ready to cook.", "Keep frozen at -18°C or cook within 24h.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "fish", "Katla River Fish (Cut)", "কাতলা মাছ (কাটা)", fishBrands, "1 kg", 460, "500g:235|1kg:460|2kg:900", 2, true, "sub_river_fish", "fish", "Fresh river Katla curry cuts.", "Freeze immediately.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "fish", "Chandpur Hilsa (Ilish)", "চাঁদপুরের ইলিশ মাছ", new String[]{"Padma Catch", "Smart Fresh", "Bengal Fish"}, "1 kg", 1450, "750g:1100|1kg:1450", 2, true, "sub_river_fish", "fish", "Authentic silver Chandpur Hilsa fish.", "Keep iced or frozen.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "fish", "Pangas & Tilapia (Cleaned)", "পাঙ্গাস ও তেলাপিয়া", fishBrands, "1 kg", 230, "500g:120|1kg:230", 2, true, "sub_river_fish", "fish", "Cleaned and gutted fresh pond fish.", "Keep chilled.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "fish", "Pabda & Tengra River Fish", "পাবদা ও টেংরা মাছ", new String[]{"Padma Catch", "Smart Fresh", "Local Catch"}, "500 g", 340, "250g:175|500g:340|1kg:660", 2, true, "sub_river_fish", "fish", "Delicate local river Pabda and Tengra.", "Keep frozen.");

    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "sea_fish", "Rupchanda Sea Fish", "রূপচাঁদা মাছ", new String[]{"Bay Fresh", "Bengal Fish", "Smart Fresh"}, "500 g", 580, "500g:580|1kg:1140", 2, true, "cat_fish", "fish", "Fresh coastal silver pomfret cleaned and packed.", "Store in freezer immediately.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "sea_fish", "Bagda & Golda Chingri (Prawns)", "বাগদা ও গলদা চিংড়ি", new String[]{"Bay Fresh", "Padma Catch", "Bengal Fish", "Smart Fresh"}, "500 g", 490, "250g:250|500g:490|1kg:960", 2, true, "cat_fish", "fish", "Fresh jumbo prawns cleaned and deveined.", "Keep frozen.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "sea_fish", "Koral / Vetki Sea Fillet", "কোরাল মাছের ফিলে", new String[]{"Bay Fresh", "Bengal Fish"}, "500 g", 520, "500g:520|1kg:1020", 2, true, "cat_fish", "fish", "Boneless coastal Koral fish fillets.", "Keep frozen.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "sea_fish", "Tuna & Loitta Sea Fish", "টুনা ও লইট্টা মাছ", new String[]{"Bay Fresh", "Smart Fresh"}, "500 g", 240, "500g:240|1kg:470", 2, true, "cat_fish", "fish", "Fresh sea catch cleaned and ready to fry.", "Store in freezer.");

    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "chicken", "Broiler Chicken (Skinless)", "ব্রয়লার মুরগি (স্কিনলেস)", chickenBrands, "1 kg", 215, "500g:112|1kg:215|2kg:420", 2, true, "sub_chicken_meat", "chicken", "Hygienically processed skinless broiler curry cuts.", "Keep chilled at 0-4°C.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "chicken", "Sonali / Cock Chicken", "সোনালী মুরগি", chickenBrands, "1 kg", 335, "750g:255|1kg:335", 2, true, "sub_chicken_meat", "chicken", "Flavorful dressed Sonali chicken for roast & curry.", "Keep refrigerated.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "chicken", "Chicken Breast Boneless", "চিকেন ব্রেস্ট বোনলেস", new String[]{"Kazi Farms", "Paragon", "Bengal Meat", "CP Fresh"}, "500 g", 230, "500g:230|1kg:450", 2, true, "sub_chicken_meat", "chicken", "Lean boneless chicken breast fillets.", "Keep chilled or frozen.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "chicken", "Deshi Chicken (Dressed)", "দেশি মুরগি", new String[]{"Local Farm", "Smart Fresh", "Bengal Meat"}, "1 kg", 590, "750g:450|1kg:590", 2, true, "sub_chicken_meat", "chicken", "Free-range authentic deshi chicken.", "Keep frozen.");

    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "meat", "Premium Beef (Bone-In)", "গরুর মাংস (হাড়সহ)", meatBrands, "1 kg", 750, "500g:380|1kg:750|2kg:1480", 2, true, "sub_chicken_meat", "meat", "Halal-certified fresh bone-in beef curry cuts.", "Freeze if not cooking today.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "meat", "Boneless Beef & Tehari Cut", "হাড়ছাড়া গরুর মাংস", meatBrands, "1 kg", 890, "500g:450|1kg:890|2kg:1760", 2, true, "sub_chicken_meat", "meat", "Tender lean boneless beef cubes.", "Keep frozen at -18°C.");
    addMultiBrand(out, id, "fish_meat", "Fish & Meat", "meat", "Fresh Mutton (Khashi)", "খাসির মাংস", meatBrands, "1 kg", 1120, "500g:565|1kg:1120|2kg:2200", 2, true, "sub_chicken_meat", "meat", "Fresh halal goat meat cuts for kacchi & rezala.", "Freeze immediately.");

    // =========================================================================
    // 4. SNACKS & DRINKS (category = "snacks")
    // =========================================================================
    String[] snackBrands = {"Bombay Sweets", "Pran", "Ruchi", "Olympic", "Meridian", "Danish"};
    String[] chocoBrands = {"Cadbury", "KitKat", "Snickers", "Pran", "Mars"};
    String[] juiceBrands = {"Pran Frooto", "Shezan", "Aarong", "Frutika", "Tropicana", "Fresh"};
    String[] teaBrands = {"Ispahani Mirzapore", "Taaza", "Seylon", "Finlay", "Nescafe", "Kazi & Kazi"};

    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Classic Potato Chips", "পটেটো চিপস", snackBrands, "75 g", 30, "35g:15|75g:30|150g:58", 120, false, "cat_snacks", "cookies", "Crispy lightly salted golden potato chips.", "Keep sealed in dry place.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Jhal Chanachur Mix", "ঝাল চানাচুর", snackBrands, "300 g", 85, "150g:45|300g:85|600g:165", 120, false, "cat_snacks", "cookies", "Crunchy spicy Bengali tea-time chanachur.", "Keep in airtight jar.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Instant Masala Noodles (8 Pack)", "ইনস্ট্যান্ট নুডলস", new String[]{"Maggi", "Mr. Noodles", "Cocola", "Doodles", "Pran"}, "8 Pack", 165, "4Pack:88|8Pack:165|12Pack:240", 180, false, "cat_snacks", "cookies", "2-minute masala instant noodles family pack.", "Store in dry cabinet.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Energy & Butter Biscuits", "এনার্জি ও বাটার বিস্কুট", new String[]{"Olympic", "Danish", "Pran", "Nabisco", "Haque"}, "250 g", 65, "120g:35|250g:65|400g:105", 150, false, "cat_snacks", "cookies", "Crisp tea-time bakery biscuits.", "Keep sealed.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Roasted Salted Peanuts & Almonds", "ভাজা বাদাম ও কাজু", new String[]{"Ruchi", "Bombay Sweets", "Pran", "Smart Fresh"}, "150 g", 85, "150g:85|300g:165", 120, false, "cat_snacks", "cookies", "Crunchy roasted nuts snack pack.", "Reseal after opening.");

    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "chocolate", "Milk Chocolate Bar", "মিল্ক চকলেট", chocoBrands, "60 g", 110, "35g:65|60g:110|150g:260", 180, false, "cat_snacks", "cookies", "Smooth creamy milk chocolate bar.", "Store below 22°C.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "chocolate", "Wafer & Hazelnut Chocolate", "ওয়েফার চকলেট", chocoBrands, "45 g", 65, "45g:65|4Pack:245", 180, false, "cat_snacks", "cookies", "Crispy wafer layered with rich chocolate.", "Keep cool.");

    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "juice", "Mango Fruit Drink", "ম্যাঙ্গো জুস", juiceBrands, "1 L", 95, "250ml:28|500ml:52|1L:95", 120, false, "cat_snacks", "tea", "Refreshing real mango pulp drink.", "Serve chilled.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "juice", "Orange & Apple Nectar", "অরেঞ্জ ও অ্যাপেল জুস", juiceBrands, "1 L", 140, "250ml:38|1L:140", 120, false, "cat_snacks", "tea", "Vitamin-enriched chilled fruit juice.", "Refrigerate after opening.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "juice", "Mineral Drinking Water", "মিনারেল ওয়াটার", new String[]{"Mum", "Fresh", "Spa", "Kin", "Pran"}, "2 L", 35, "500ml:20|1L:25|2L:35|5L:85", 365, false, "cat_snacks", "tea", "Pure balanced mineral drinking water.", "Store away from sunlight.");

    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "tea", "Premium Black Tea Leaf", "চা পাতা", teaBrands, "400 g", 230, "200g:120|400g:230|1kg:560", 300, false, "cat_snacks", "tea", "Strong aromatic Sylhet tea leaves.", "Store in airtight tin.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "tea", "Classic Instant Coffee Jar", "ইনস্ট্যান্ট কফি", new String[]{"Nescafe", "Davidoff", "Bru", "MacCoffee"}, "100 g", 340, "50g:180|100g:340|200g:640", 365, false, "cat_snacks", "tea", "Rich roasted instant coffee granules.", "Keep lid tightly closed.");

    // =========================================================================
    // 5. TOYS & KIDS (category = "toys")
    // =========================================================================
    String[] toyBrands = {"KidZone", "RFL Playtime", "Lego Style", "FunSkool", "Smart Kids"};
    addMultiBrand(out, id, "toys", "Toys & Kids", "toy", "Wooden Alphabet Building Blocks", "কাঠের বিল্ডিং ব্লকস", toyBrands, "40 pcs", 550, "40pcs:550|80pcs:980", 999, true, "cat_toys", "toys", "Non-toxic smooth wooden educational blocks.", "Wipe with dry cloth.");
    addMultiBrand(out, id, "toys", "Toys & Kids", "toy", "Plush Teddy Bear Soft Toy", "টেডি বিয়ার সফট টয়", toyBrands, "1 pc", 480, "Small:320|Medium:480|Large:850", 999, false, "cat_toys", "toys", "Ultra-soft washable plush teddy bear.", "Gentle hand wash.");
    addMultiBrand(out, id, "toys", "Toys & Kids", "toy", "Die-Cast Racing Car Set", "রেসিং কার সেট", toyBrands, "5 pcs", 420, "3pcs:260|5pcs:420", 999, false, "cat_toys", "toys", "Durable metal mini racing cars.", "Keep dry.");
    addMultiBrand(out, id, "toys", "Toys & Kids", "game", "Ludo, Chess & Snakes Board Game", "লুডু ও দাবা বোর্ড গেম", new String[]{"FunSkool", "KidZone", "RFL Playtime", "Smart Kids"}, "1 set", 290, "Standard:290|Magnetic:540", 999, true, "cat_toys", "toys", "Classic family indoor board game set.", "Store pieces in box.");
    addMultiBrand(out, id, "toys", "Toys & Kids", "game", "Jigsaw Puzzle 100 Pieces", "জিগস পাজল", toyBrands, "100 pcs", 240, "60pcs:180|100pcs:240|300pcs:450", 999, true, "cat_toys", "toys", "Brain-building colorful puzzle set.", "Keep pieces dry.");
    addMultiBrand(out, id, "toys", "Toys & Kids", "stationery", "Kids Drawing Color Box Set", "ড্রইং কালার বক্স", new String[]{"Faber-Castell", "Matador", "Deli", "KidZone"}, "24 colors", 280, "12colors:150|24colors:280|36colors:420", 999, false, "cat_toys", "toys", "Washable crayons, color pencils & pastels.", "Keep caps closed.");

    // =========================================================================
    // 6. BABY CARE (category = "baby")
    // =========================================================================
    String[] diaperBrands = {"Pampers", "MamyPoko", "Huggies", "Twinkle", "NeoCare", "Bashundhara Baby"};
    String[] babyFoodBrands = {"Nestle Cerelac", "Lactogen", "Nido", "Biomil", "Aptamil"};
    String[] babyLotionBrands = {"Johnson's Baby", "Meril Baby", "Kodomo", "Himalaya Baby", "Sebamed"};

    addMultiBrand(out, id, "baby", "Baby Care", "diaper", "Pant Style Baby Diapers", "বেবি ডায়াপার প্যান্ট", diaperBrands, "34 pcs", 840, "Small-20:490|Medium-34:840|Large-44:1120|XL-38:1150", 730, false, "cat_baby", "diaper", "12-hour dryness soft breathable baby diaper pants.", "Store in dry place.");
    addMultiBrand(out, id, "baby", "Baby Care", "diaper", "Alcohol-Free Baby Wet Wipes", "বেবি ওয়েট ওয়াইপস", diaperBrands, "80 pcs", 175, "80pcs:175|2x80pcs:335", 365, false, "cat_baby", "baby", "Aloe-enriched gentle wipes for newborn skin.", "Reseal lid tightly.");
    addMultiBrand(out, id, "baby", "Baby Care", "baby", "Wheat & Honey Baby Cereal", "বেবি সিরিয়াল ফুড", babyFoodBrands, "400 g", 460, "350g:410|400g:460", 240, false, "cat_baby", "baby", "Iron-fortified nutritious infant cereal.", "Use within 4 weeks of opening.");
    addMultiBrand(out, id, "baby", "Baby Care", "milk", "Infant Formula Milk Tin", "ইনফ্যান্ট ফর্মুলা মিল্ক", babyFoodBrands, "400 g", 690, "400g:690|800g:1340", 300, false, "cat_baby", "baby", "Balanced infant follow-up nutrition formula.", "Keep tin tightly sealed.");
    addMultiBrand(out, id, "baby", "Baby Care", "bath", "Tear-Free Baby Lotion & Shampoo", "বেবি লোশন ও শ্যাম্পু", babyLotionBrands, "200 ml", 285, "100ml:155|200ml:285|400ml:540", 365, false, "cat_baby", "baby", "pH-balanced hypoallergenic baby skincare.", "Store at room temperature.");
    addMultiBrand(out, id, "baby", "Baby Care", "bath", "Baby Olive Massage Oil", "বেবি অলিভ অয়েল", babyLotionBrands, "200 ml", 240, "100ml:130|200ml:240", 365, false, "cat_baby", "baby", "Gentle nourishing oil for baby massage.", "Keep tightly closed.");

    // =========================================================================
    // 7. CLEANING (category = "cleaning")
    // =========================================================================
    String[] laundryBrands = {"Surf Excel", "Wheel", "Rin", "Tide", "ACI Smart", "Chaka"};
    String[] dishBrands = {"Vim", "Trix", "Pril", "ACI Dishwash", "Fresh Clean"};
    String[] surfaceBrands = {"Harpic", "Lizol", "Dettol", "Savlon", "Mr. Brasso", "ACI Aerosol"};

    addMultiBrand(out, id, "cleaning", "Cleaning", "laundry", "Matic Liquid Laundry Detergent", "লিকুইড ডিটারজেন্ট", laundryBrands, "1 L", 310, "500ml:165|1L:310|2L:595", 365, true, "cat_cleaning", "cleaning", "Tough stain removal for machine and hand wash.", "Keep out of reach of children.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "laundry", "Washing Powder Detergent", "ওয়াশিং পাউডার", laundryBrands, "1 kg", 165, "500g:85|1kg:165|2kg:320", 365, false, "cat_cleaning", "cleaning", "Bright-clean daily laundry powder.", "Store in dry place.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "dish", "Lemon Dishwash Liquid", "লেমন ডিশওয়াশ লিকুইড", dishBrands, "500 ml", 145, "250ml:78|500ml:145|1L:275", 365, true, "cat_cleaning", "cleaning", "Concentrated grease-cutting lemon dishwash.", "Keep cap closed.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "dish", "Dishwashing Bar & Scrubber", "ডিশওয়াশ বার", dishBrands, "300 g", 48, "150g:26|300g:48", 365, false, "cat_cleaning", "cleaning", "Long-lasting grease-fighting dish bar.", "Keep dry after use.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "clean", "Disinfectant Floor & Toilet Cleaner", "ফ্লোর ও টয়লেট ক্লিনার", surfaceBrands, "750 ml", 185, "500ml:130|750ml:185|1L:235", 365, true, "cat_cleaning", "cleaning", "Kills 99.9% germs with fresh citrus scent.", "Store upright tightly capped.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "clean", "Glass & Multipurpose Surface Spray", "গ্লাস ক্লিনার স্প্রে", new String[]{"Colin", "Mr. Brasso", "ACI Clean", "Lizol"}, "500 ml", 155, "500ml:155|1L:290", 365, false, "cat_cleaning", "cleaning", "Streak-free shine for glass and appliances.", "Keep away from eyes.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "accessories", "Facial & Toilet Tissue Pack", "টিস্যু পেপার প্যাক", new String[]{"Bashundhara", "Fresh Tissue", "Fay", "Kleenex"}, "4 Rolls", 140, "2Rolls:75|4Rolls:140|12Rolls:395", 999, false, "cat_cleaning", "cleaning", "Soft absorbent 2-ply hygienic tissue.", "Keep dry.");

    // =========================================================================
    // 8. KITCHEN (category = "kitchen")
    // =========================================================================
    String[] kitchenBrands = {"RFL", "Kiam", "Miyako", "Vision", "Prestige", "Smart Home"};
    addMultiBrand(out, id, "kitchen", "Kitchen", "kitchenware", "Non-Stick Frying Pan (24cm)", "নন-স্টিক ফ্রাইপ্যান", kitchenBrands, "1 pc", 780, "20cm:620|24cm:780|28cm:990", 999, true, "cat_kitchen", "kitchen", "Scratch-resistant PFOA-free non-stick frypan.", "Use wooden or silicone spatula.");
    addMultiBrand(out, id, "kitchen", "Kitchen", "kitchenware", "Stainless Steel Pressure Cooker", "প্রেশার কুকার", kitchenBrands, "5 L", 1850, "3L:1450|5L:1850|6.5L:2250", 999, true, "cat_kitchen", "kitchen", "Heavy-bottom safety-valve pressure cooker.", "Clean gasket after use.");
    addMultiBrand(out, id, "kitchen", "Kitchen", "storage", "Airtight Food Storage Container Set", "এয়ারটাইট ফুড কন্টেইনার", kitchenBrands, "4 pcs", 420, "3pcs:320|4pcs:420|6pcs:610", 999, true, "cat_kitchen", "kitchen", "BPA-free microwave-safe airtight spice & food jars.", "Dishwasher safe.");
    addMultiBrand(out, id, "kitchen", "Kitchen", "storage", "Insulated Steel Water Flask", "স্টেইনলেস স্টিল ফ্লাস্ক", kitchenBrands, "1 L", 650, "500ml:420|1L:650", 999, true, "cat_kitchen", "kitchen", "Double-wall vacuum flask keeps drinks hot/cold 12h.", "Hand wash warm.");
    addMultiBrand(out, id, "kitchen", "Kitchen", "home", "Aluminum Foil & Cling Wrap", "অ্যালুমিনিয়াম ফয়েল ও র‍্যাপ", new String[]{"Diamond", "Fresh Wrap", "RFL", "Smart Home"}, "1 Roll", 165, "1Roll:165|2Rolls:310", 999, false, "cat_kitchen", "kitchen", "Heavy-duty kitchen food wrap and baking foil.", "Store in dry drawer.");
    addMultiBrand(out, id, "kitchen", "Kitchen", "kitchen", "Chef Knife & Cutting Board Set", "ছুরি ও চপিং বোর্ড", kitchenBrands, "1 set", 490, "Standard:490|ProSet:850", 999, true, "cat_kitchen", "kitchen", "Stainless steel chef knife with anti-slip board.", "Wash and dry immediately.");

    // =========================================================================
    // 9. BEAUTY & CARE (category = "beauty")
    // =========================================================================
    String[] skinBrands = {"Unilever", "Dove", "Pond's", "Nivea", "Vaseline", "Himalaya"};
    String[] hairBrands = {"Sunsilk", "Dove", "Head & Shoulders", "Pantene", "Parachute", "Clear"};
    String[] oralBrands = {"Pepsodent", "Colgate", "Sensodyne", "Close-Up", "Mediplus"};
    String[] soapBrands = {"Dettol", "Lux", "Dove", "Lifebuoy", "Savlon", "Meril"};

    addMultiBrand(out, id, "beauty", "Beauty & Care", "skin", "Deep Moisture Face Wash & Cream", "ফেসওয়াশ ও ময়েশ্চারাইজার", skinBrands, "100 ml", 245, "50ml:135|100ml:245|200ml:460", 365, false, "cat_beauty", "beauty", "Gentle daily hydration and oil-control skincare.", "Store away from direct sun.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "skin", "Cocoa & Aloe Body Lotion", "বডি লোশন", skinBrands, "200 ml", 310, "100ml:165|200ml:310|400ml:580", 365, false, "cat_beauty", "beauty", "24-hour non-greasy smooth skin lotion.", "Keep cap closed.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "hair", "Anti-Hairfall & Smooth Shampoo", "শ্যাম্পু", hairBrands, "340 ml", 380, "180ml:215|340ml:380|650ml:690", 365, false, "cat_beauty", "beauty", "Nourishing daily shampoo for silky strong hair.", "Store at room temperature.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "hair", "Pure Coconut & Herbal Hair Oil", "নারিকেল ও হার্বাল তেল", hairBrands, "200 ml", 195, "100ml:105|200ml:195|500ml:450", 365, false, "cat_beauty", "beauty", "100% pure nourishing hair oil.", "Keep tightly capped.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "oral", "Germicheck & Whitening Toothpaste", "টুথপেস্ট", oralBrands, "200 g", 145, "100g:80|200g:145", 365, false, "cat_beauty", "beauty", "Cavity protection and fresh breath fluoride toothpaste.", "Keep cap closed.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "beauty", "Antibacterial Bath Soap (3 Pack)", "বাথ সাবান (৩ প্যাক)", soapBrands, "3x100 g", 175, "1pc:62|3Pack:175|6Pack:340", 365, false, "cat_beauty", "beauty", "Trusted daily skin hygiene soap bars.", "Store on dry soap dish.");
    addMultiBrand(out, id, "beauty", "Beauty & Care", "beauty", "Handwash Liquid Pump & Refill", "হ্যান্ডওয়াশ লিকুইড", soapBrands, "200 ml", 115, "170mlRefill:80|200mlPump:115|500ml:250", 365, true, "cat_beauty", "beauty", "pH-balanced germ-protection liquid handwash.", "Keep upright.");

    // =========================================================================
    // 10. PET CARE (category = "pets")
    // =========================================================================
    String[] catBrands = {"Whiskas", "Me-O", "Lara", "Reflex", "Smart Pet"};
    String[] dogBrands = {"Pedigree", "Drools", "SmartHeart", "Royal Canin"};

    addMultiBrand(out, id, "pets", "Pet Care", "cat", "Ocean Fish Adult Cat Food", "ক্যাট ফুড (ফিশ)", catBrands, "1.2 kg", 620, "450g:260|1.2kg:620|3kg:1450", 240, false, "cat_pet", "pet", "Complete balanced nutrition with Omega-3 for glossy coat.", "Reseal pouch tightly.");
    addMultiBrand(out, id, "pets", "Pet Care", "cat", "Tuna & Salmon Wet Cat Pouch", "ওয়েট ক্যাট ফুড পাউচ", catBrands, "85 g", 95, "1Pouch:95|6Pack:540", 240, false, "cat_pet", "pet", "Juicy real tuna jelly pouch cats love.", "Refrigerate unused portion.");
    addMultiBrand(out, id, "pets", "Pet Care", "dog", "Chicken & Rice Adult Dog Food", "ডগ ফুড", dogBrands, "1.5 kg", 740, "1.5kg:740|3kg:1420", 240, false, "cat_pet", "pet", "High-protein crunchy kibble for active dogs.", "Store in cool dry bin.");
    addMultiBrand(out, id, "pets", "Pet Care", "pet", "Creamy Cat & Dog Treats", "পেট ট্রিটস", catBrands, "60 g", 180, "60g:180|120g:340", 240, false, "cat_pet", "pet", "Delicious training and reward pet treats.", "Keep sealed.");
    addMultiBrand(out, id, "pets", "Pet Care", "accessories", "Clumping Bentonite Cat Litter", "ক্যাট লিটার", new String[]{"Me-O", "Kit Cat", "Smart Pet", "Sanicat"}, "5 L", 490, "5L:490|10L:920", 999, true, "cat_pet", "pet", "Odor-control fast-clumping lavender cat litter.", "Keep bag dry.");

    // =========================================================================
    // 11. STATIONERY (category = "stationery")
    // =========================================================================
    String[] stBrands = {"Matador", "Good Luck", "Bashundhara Paper", "Faber-Castell", "Deli", "Casio"};
    addMultiBrand(out, id, "stationery", "Stationery", "notebook", "A4 Spiral & Ruled Notebook", "স্পাইরাল ও রুলড খাতা", stBrands, "200 pages", 95, "120pg:60|200pg:95|3Pack:270", 999, true, "cat_stationery", "stationery", "Smooth 80gsm bright white notebook for students.", "Keep dry.");
    addMultiBrand(out, id, "stationery", "Stationery", "notebook", "A4 80gsm Printing Paper Ream", "এ৪ প্রিন্টিং পেপার", new String[]{"Bashundhara Paper", "Double A", "Fresh Paper", "PaperOne"}, "500 sheets", 540, "100sheets:125|500sheets:540", 999, true, "cat_stationery", "stationery", "Jam-free crisp white laser & inkjet paper.", "Keep wrapped.");
    addMultiBrand(out, id, "stationery", "Stationery", "pen", "Smooth Ballpoint & Gel Pen Pack", "বলপয়েন্ট ও জেল পেন", stBrands, "10 pcs", 110, "5pcs:58|10pcs:110|24pcs:250", 999, false, "cat_stationery", "stationery", "Skip-free quick-dry ink pens for exams & office.", "Keep capped.");
    addMultiBrand(out, id, "stationery", "Stationery", "cable", "USB-C Fast Charging Cable (1.5m)", "টাইপ-সি ফাস্ট চার্জিং ক্যাবল", new String[]{"Baseus", "Anker", "Remax", "Oraimo", "UGreen"}, "1.5 m", 290, "1m:240|1.5m:290|2m:350", 999, false, "cat_stationery", "gadgets", "Braided 60W fast-charge and data sync cable.", "Avoid sharp bends.");
    addMultiBrand(out, id, "stationery", "Stationery", "office", "Highlighter, Sticky Notes & Stapler", "হাইলাইটার ও অফিস সেট", stBrands, "1 set", 195, "Basic:195|FullDesk:440", 999, false, "cat_stationery", "stationery", "Essential study & office desk organizer kit.", "Store in desk pouch.");


    // Additional Everyday Staples, Bakery, Frozen & Beverages (brings catalog to 520+ items)
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Chira & Muri (Flattened & Puffed Rice)", "চিড়া ও মুড়ি", new String[]{"Pran", "ACI Pure", "Fresh", "Teer", "Smart Fresh"}, "500 g", 68, "500g:68|1kg:132", 120, true, "sub_rice_dal", "rice", "Crispy clean traditional chira and muri.", "Store in airtight jar.");
    addMultiBrand(out, id, "food", "Fresh Food", "rice", "Semai (Lachcha & Vermicelli)", "লাচ্ছা সেমাই", new String[]{"Bonoful", "Pran", "Kishwan", "Well Food", "Fresh"}, "200 g", 55, "200g:55|400g:105", 150, false, "sub_rice_dal", "rice", "Golden crispy festive lachcha semai.", "Keep dry.");
    addMultiBrand(out, id, "food", "Fresh Food", "milk", "Sliced Milk Bread & Buns", "মিল্ক ব্রেড ও বান", new String[]{"All Time", "Well Food", "Coopers", "Bonoful"}, "400 g", 65, "200g:35|400g:65", 3, false, "sub_dairy_eggs", "milk", "Soft freshly baked daily sandwich bread.", "Keep sealed in cool place.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "snack", "Frozen Paratha & Samosa Pack", "ফ্রোজেন পরোটা ও সমুচা", new String[]{"Kazi Farms", "Golden Harvest", "AG Food", "CP Fresh", "Brac Chicken"}, "10 pcs", 185, "5pcs:98|10pcs:185|20pcs:355", 90, false, "cat_snacks", "cookies", "Ready-to-fry flaky parathas and crispy snacks.", "Keep frozen at -18°C.");
    addMultiBrand(out, id, "snacks", "Snacks & Drinks", "juice", "Carbonated Soft Drink & Lemon", "সফট ড্রিংক", new String[]{"Mojo", "Speed", "Clemon", "7Up", "Coca-Cola", "Sprite"}, "1 L", 70, "250ml:25|500ml:40|1L:70|2L:130", 180, false, "cat_snacks", "tea", "Chilled refreshing fizzy beverage.", "Serve chilled.");
    addMultiBrand(out, id, "spices_oil", "Spices & Oil", "masala", "Tomato Ketchup & Chili Sauce", "টমেটো সস ও চিলি সস", new String[]{"Pran", "Ahmed", "BD Foods", "Heinz", "Ruchi"}, "340 g", 115, "200g:70|340g:115|500g:165", 240, false, "sub_masala_mix", "spices", "Rich tangy tomato ketchup and chili sauce.", "Refrigerate after opening.");
    addMultiBrand(out, id, "cleaning", "Cleaning", "accessories", "Mosquito Coil & Aerosol Spray", "মশার কয়েল ও স্প্রে", new String[]{"ACI Aerosol", "Eagle", "Good Knight", "Mortein", "Finis"}, "400 ml", 285, "250ml:195|400ml:285|600ml:410", 365, false, "cat_cleaning", "cleaning", "Fast-action mosquito protection spray.", "Keep away from flame.");

    return out;
  }
}
