package member3catalog;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.json.JSONObject;

/** Live Home collections. A product family appears once on Home; its packs remain browsable. */
public final class HomeMerchandising {
  private HomeMerchandising() {}

  private static final int PREVIEW_SIZE = 3;
  private static final String PREFIX = "home:";
  private static final String[][] SECTIONS = {
      {"buy-again", "Buy again", "আবার কিনুন", "From your delivered orders", "আপনার ডেলিভারি হওয়া অর্ডার থেকে"},
      {"deals", "Store deals", "স্টোরের অফার", "Available products with lower listed prices", "আগের তালিকাভুক্ত দামের চেয়ে কম দামে পাওয়া পণ্য"},
      {"for-you", "Picked for you", "আপনার পছন্দ অনুযায়ী", "Based on your favourites and delivered purchases", "আপনার পছন্দ ও ডেলিভারি হওয়া কেনাকাটা অনুযায়ী"},
      {"fresh-produce", "Fruit & vegetables", "ফল ও সবজি", "Explore the produce selection", "ফল ও সবজির সংগ্রহ দেখুন"},
      {"fish-meat", "Fish & meat", "মাছ ও মাংস", "Explore the store's fish and meat selection", "স্টোরের মাছ ও মাংসের সংগ্রহ দেখুন"},
      {"cooking-staples", "Cooking essentials", "রান্নার প্রয়োজন", "Rice, pulses, oil and pantry staples", "চাল, ডাল, তেল ও রান্নাঘরের প্রয়োজন"},
      {"dairy-breakfast", "Dairy & breakfast", "ডেইরি ও নাশতা", "Milk, eggs and bakery products", "দুধ, ডিম ও বেকারির পণ্য"},
      {"snacks-drinks", "Snacks & drinks", "স্ন্যাকস ও পানীয়", "Snacks, tea, juice and more", "স্ন্যাকস, চা, জুস ও আরও অনেক কিছু"},
      {"personal-care", "Personal care", "ব্যক্তিগত পরিচর্যা", "Bath, hair, skin and everyday care", "গোসল, চুল, ত্বক ও দৈনন্দিন যত্ন"},
      {"home-cleaning", "Home cleaning", "ঘর পরিষ্কার", "Laundry, dishes and household cleaning", "কাপড়, বাসন ও ঘর পরিষ্কারের প্রয়োজন"}
  };

  // Pack sizes only: retain meaningful numbers such as SPF 50 and 3-in-1 in product names.
  private static final String NUMBER = "[0-9]+(?:[.,][0-9]+)?";
  private static final String UNIT = "(?:kilograms?|kg|kgs|grams?|gm|gms|g|millilit(?:er|re)s?|ml|lit(?:er|re)s?|ltr|ltrs|l|pieces?|pcs?|packs?|packets?|sachets?|bags?|rolls?|sheets?|bottles?|কেজি|কিলোগ্রাম|গ্রাম|মিলিলিটার|মিলি|লিটার|পিস|প্যাক)";
  private static final Pattern PACK_SIZE = Pattern.compile(
      "(?<![\\p{L}\\p{N}])(?:" + NUMBER + "\\s*[x×]\\s*)?" + NUMBER
          + "\\s*" + UNIT + "(?![\\p{L}\\p{N}])(?:\\s*[x×]\\s*" + NUMBER + ")?",
      Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  private static final Pattern PACK_OF = Pattern.compile(
      "(?<![\\p{L}\\p{N}])(?:pack|packet|box|set)\\s+of\\s+" + NUMBER + "(?![\\p{L}\\p{N}])",
      Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
  private static final Pattern NON_WORD = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");
  private static final Pattern SPACES = Pattern.compile("\\s+");

  public static final class Feed {
    public final List<Section> sections;
    public final List<JSONObject> remainingProducts;

    private Feed(List<Section> sections, List<JSONObject> remainingProducts) {
      this.sections = Collections.unmodifiableList(new ArrayList<>(sections));
      this.remainingProducts = immutable(remainingProducts);
    }
  }

  public static final class Section {
    public final String id, title, titleBn, subtitle, subtitleBn;
    public final List<JSONObject> items;

    private Section(String[] labels, List<JSONObject> items) {
      id = labels[0]; title = labels[1]; titleBn = labels[2];
      subtitle = labels[3]; subtitleBn = labels[4];
      this.items = immutable(items);
    }
  }

  /** No filler: empty shelves are omitted and small genuine selections stay small. */
  public static Feed build(JSONObject snapshot) {
    Catalog catalog = new Catalog(snapshot);
    Seen seen = new Seen();
    List<Section> sections = new ArrayList<>();
    for (String[] labels : SECTIONS) {
      List<JSONObject> pool = collection(snapshot, labels[0], catalog);
      List<JSONObject> selected = takeUnique(pool, PREVIEW_SIZE, seen, catalog);
      if (!selected.isEmpty()) sections.add(new Section(labels, selected));
    }
    List<JSONObject> remaining = takeUnique(catalog.products, Integer.MAX_VALUE, seen, catalog);
    return new Feed(sections, remaining);
  }

  /** Unknown Home IDs remain scoped to an empty collection; never show unrelated products. */
  public static boolean isCollection(String filter) {
    return filter != null && filter.startsWith(PREFIX);
  }

  /** Complete matching collections deliberately do not use Home's family exclusions. */
  public static List<JSONObject> collection(JSONObject snapshot, String idOrFilter) {
    return collection(snapshot, idOrFilter, null);
  }

  private static List<JSONObject> collection(JSONObject snapshot, String idOrFilter, Catalog cached) {
    String id = key(idOrFilter);
    switch (id) {
      case "buy-again": return new ArrayList<>(HomeContent.buyAgain(snapshot, Integer.MAX_VALUE));
      case "deals": return new ArrayList<>(HomeContent.deals(snapshot, Integer.MAX_VALUE));
      case "for-you":
        HomeContent.Selection choice = HomeContent.recommendations(snapshot, Integer.MAX_VALUE);
        return choice.personalized ? new ArrayList<>(choice.items) : new ArrayList<>();
      case "fresh-produce":
      case "fish-meat":
      case "cooking-staples":
      case "dairy-breakfast":
      case "snacks-drinks":
      case "personal-care":
      case "home-cleaning":
        Catalog catalog = cached == null ? new Catalog(snapshot) : cached;
        List<JSONObject> result = new ArrayList<>();
        for (JSONObject product : catalog.products) if (matches(product, id)) result.add(product);
        return result;
      default: return new ArrayList<>();
    }
  }

  public static String title(String idOrFilter) {
    String id = key(idOrFilter);
    for (String[] labels : SECTIONS) if (labels[0].equals(id)) return labels[1];
    return "Products";
  }

  public static String titleBn(String idOrFilter) {
    String id = key(idOrFilter);
    for (String[] labels : SECTIONS) if (labels[0].equals(id)) return labels[2];
    return "পণ্য";
  }

  private static String key(String value) {
    if (value == null) return "";
    String key = value.trim();
    return key.startsWith(PREFIX) ? key.substring(PREFIX.length()) : key;
  }

  private static boolean matches(JSONObject product, String id) {
    String category = product.optString("category"), sub = product.optString("subcategory");
    switch (id) {
      case "fresh-produce": return "food".equals(category)
          && ("food-fruits".equals(sub) || "food-vegetables".equals(sub));
      case "fish-meat": return "fish_meat".equals(category);
      case "cooking-staples": return "spices_oil".equals(category) || ("food".equals(category)
          && ("food-rice-pulses".equals(sub) || "food-pantry".equals(sub)));
      case "dairy-breakfast": return "food".equals(category)
          && ("food-dairy-eggs".equals(sub) || "food-bakery".equals(sub));
      case "snacks-drinks": return "snacks".equals(category) || ("food".equals(category)
          && ("food-snacks".equals(sub) || "food-beverages".equals(sub)));
      case "personal-care": return "beauty".equals(category);
      case "home-cleaning": return "cleaning".equals(category);
      default: return false;
    }
  }

  /** One index per build: no regex work inside comparators or repeated shelf selection loops. */
  private static final class Catalog {
    final List<JSONObject> products = new ArrayList<>();
    final Map<Long, ProductInfo> byId = new HashMap<>();

    Catalog(JSONObject snapshot) {
      List<ProductInfo> ordered = new ArrayList<>();
      for (JSONObject product : HomeContent.activeProducts(snapshot)) {
        ProductInfo info = new ProductInfo(product);
        ordered.add(info); byId.put(info.id, info);
      }
      ordered.sort(Comparator.comparingInt((ProductInfo info) -> info.ready ? 0 : 1)
          .thenComparingInt(info -> info.product.optBoolean("showcase_art") ? 0 : 1)
          .thenComparing(info -> info.family).thenComparing(info -> info.name)
          .thenComparingLong(info -> info.id));
      for (ProductInfo info : ordered) products.add(info.product);
    }
  }

  private static final class ProductInfo {
    final JSONObject product;
    final long id;
    final boolean ready;
    final String family, name, group;

    ProductInfo(JSONObject product) {
      this.product = product; id = product.optLong("id");
      ready = ready(product); family = familyKey(product);
      name = words(product.optString("name")); group = group(product);
    }
  }

  /** Prefer confirmed stock/prices, then show pending catalog rows with their original flags. */
  private static boolean ready(JSONObject product) {
    double price = product.optDouble("price", Double.NaN);
    return product.optBoolean("active", true) && product.optInt("stock", 0) > 0
        && Double.isFinite(price) && price > 0
        && !needsReview(product, "sample_price") && !needsReview(product, "sample_stock");
  }

  private static boolean needsReview(JSONObject product, String key) {
    return product.has(key) && !product.isNull(key)
        && !"false".equalsIgnoreCase(product.optString(key).trim());
  }

  private static final class Seen {
    final Set<Long> ids = new HashSet<>();
    final Set<String> families = new HashSet<>();
  }

  private static List<JSONObject> takeUnique(List<JSONObject> products, int limit, Seen seen, Catalog catalog) {
    List<JSONObject> chosen = new ArrayList<>();
    if (limit <= 0) return chosen;
    Set<String> groups = new HashSet<>();
    // Within each readiness tier, give different departments/subcategories the first slots.
    for (int tier = 0; tier < 2; tier++) {
      for (int pass = 0; pass < 2; pass++) {
        for (JSONObject product : products) {
          ProductInfo info = catalog.byId.get(product.optLong("id"));
          if (info == null || info.ready != (tier == 0)) continue;
          long id = info.id;
          String family = info.family, group = info.group;
          if (id <= 0 || seen.ids.contains(id) || seen.families.contains(family)
              || (pass == 0 && groups.contains(group))) continue;
          seen.ids.add(id); seen.families.add(family); groups.add(group); chosen.add(product);
          if (chosen.size() >= limit) return chosen;
        }
      }
    }
    return chosen;
  }

  private static String group(JSONObject product) {
    String sub = product.optString("subcategory").trim();
    return sub.isEmpty() ? product.optString("category").trim() : sub;
  }

  /** Existing seeds expose product_name as the base name and name as base + pack size. */
  private static String familyKey(JSONObject product) {
    String name = product.optString("product_name").trim();
    if (name.isEmpty() || "null".equalsIgnoreCase(name)) name = product.optString("name");
    name = Normalizer.normalize(name, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    for (int i = 0; i < 10; i++) name = name.replace((char) ('০' + i), (char) ('0' + i));
    name = PACK_OF.matcher(name).replaceAll(" ");
    name = PACK_SIZE.matcher(name).replaceAll(" ");
    name = words(name);
    String brand = words(product.optString("brand"));
    if (!brand.isEmpty() && name.startsWith(brand + " ")) name = name.substring(brand.length()).trim();
    if (name.equals("bagda golda chingri prawns")) name = "bagda shrimp";
    StringBuilder canonical = new StringBuilder();
    for (String word : name.split(" ")) {
      switch (word) {
        case "apples": word = "apple"; break;
        case "bananas": word = "banana"; break;
        case "oranges": word = "orange"; break;
        case "tomatoes": case "tomatos": word = "tomato"; break;
        case "potatoes": word = "potato"; break;
        case "mangoes": case "mangos": word = "mango"; break;
        case "grapes": word = "grape"; break;
        case "carrots": word = "carrot"; break;
        case "eggs": word = "egg"; break;
        case "lentils": word = "lentil"; break;
        default: break;
      }
      if (canonical.length() > 0) canonical.append(' ');
      canonical.append(word);
    }
    name = canonical.toString();
    if (name.isEmpty()) name = "product " + product.optLong("id");
    return words(product.optString("category")) + ":" + name;
  }

  private static String words(String value) {
    String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    return SPACES.matcher(NON_WORD.matcher(normalized).replaceAll(" ").trim()).replaceAll(" ");
  }

  private static List<JSONObject> immutable(List<JSONObject> products) {
    return Collections.unmodifiableList(new ArrayList<>(products));
  }
}
