/* @author Member 3 */
package member3catalog;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;

/** Token-based product search; taxonomy is never a free-text substring match. */
public final class ProductSearch {
  private ProductSearch() {}

  private static final Pattern PACK_UNIT=Pattern.compile("([0-9])(kg|ml|pcs|g|কেজি)\\b");
  private static final Pattern SEPARATORS = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");
  private static final Pattern[] ALIASES = {
      Pattern.compile("\\bhandwash\\b"),
      Pattern.compile("\\bdishwash(?:ing)?\\b"),
      Pattern.compile("\\bbodywash\\b"),
      Pattern.compile("\\bfacewash\\b"),
      Pattern.compile("\\bface wash\\b"),
      Pattern.compile("\\bhair ?oil\\b"),
      Pattern.compile("\\bshampo\\b"),
      Pattern.compile("\\b(?:sampo|sampoo|shampu)\\b"),
      Pattern.compile("\\b(?:fashwash|facewash|fash wash|facewashh)\\b"),
      Pattern.compile("\\bheair ?oil\\b"),
      Pattern.compile("\\btometo (?:sos|sauce)\\b"),
      Pattern.compile("\\b(?:vaslin|vaselin|vasline|vajlin|vazline)\\b"),
      Pattern.compile("\\b(?:sabun|shaban)\\b"),
      Pattern.compile("\\bsaban\\b"),
      Pattern.compile("\\bsoap bar\\b"),
      Pattern.compile("\\bvajline\\b"),
      Pattern.compile("\\bvaseline\\b"),
      Pattern.compile("\\btomato sos\\b"),
      Pattern.compile("\\btomato sauce\\b"),
      Pattern.compile("\\bmoisturiser\\b"),
      Pattern.compile("\\bchilli(?:es)?\\b")
  };
  private static final String[] REPLACEMENTS = {
      "hand wash", "dish wash", "body wash", "face wash", "face wash", "hair oil", "shampoo", "shampoo", "face wash", "hair oil", "tomato ketchup", "petroleum jelly", "soap", "soap", "soap", "vaseline", "petroleum jelly", "tomato sauce", "tomato ketchup", "moisturizer", "chili"
  };

  public static String normalize(String value) {
    if (value == null) return "";
    String s = SEPARATORS.matcher(Normalizer.normalize(value, Normalizer.Form.NFKC)
        .toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
    for(int digit=0;digit<10;digit++)s=s.replace((char)('০'+digit),(char)('0'+digit));
    s=PACK_UNIT.matcher(s).replaceAll("$1 $2");
    if (s.equals("সাবান")) return "soap";
    if (s.equals("শ্যাম্পু")) return "shampoo";
    if (s.equals("ফেসওয়াশ") || s.equals("ফেস ওয়াশ") || s.equals("ফেসওয়াশ")) return "face wash";
    if (s.equals("চুলের তেল")) return "hair oil";
    if (s.equals("ভ্যাসলিন") || s.equals("ভেসলিন")) return "petroleum jelly";
    if (s.equals("টমেটো সস")) return "tomato ketchup";
    if (s.equals("চিপস")) return "chips";
    if (s.equals("ক্রিম")) return "cream";
    for (int i = 0; i < ALIASES.length; i++)
      s = ALIASES[i].matcher(s).replaceAll(REPLACEMENTS[i]);
    return s;
  }

  private static final Map<String,String> LOCAL=new HashMap<>();
  private static void aliases(String word,String variants){
    for(String v:variants.split(" "))LOCAL.put(normalize(v),word);
  }
  static {
    aliases("ginger","ada aada adaa আদা");
    aliases("garlic","rotun rosun roshun roshoon roson roshon rashun rason রসুন");
    aliases("onion","oiaj piaj piyaj peyaj piaz peyaz piyaz peaj peyaaj পেঁয়াজ পিয়াজ");
    aliases("chili","morij morich moric marich moris mirch lonka মরিচ লঙ্কা");
    aliases("green","kacha kachaa kancha kacca কাঁচা");
    aliases("red","lal laal লাল");
    aliases("dried","shukna sukna শুকনা");
    aliases("powder","gura guro গুঁড়া গুড়া");
    aliases("miniket","minicate miniket minikit minikat minicket মিনিকেট");
    aliases("basmati","basmoti basmotee bashmoti bashmati basmati বাসমতি বাসমতী");
    aliases("rice","chal chaal cal চাউল চাল");
    aliases("sauce","sos saus sous সস");
    aliases("pickle","achar acher achaar acchar আচার");
    aliases("mushroom","masrum masroom mashrum mashroom musroom musrum mushroom মাশরুম");
    aliases("can","cen ken canned ক্যান");
    aliases("vegetable","sobji shobji sobzi sobjee সবজি");
    aliases("fruit","fol phol fal ফল");
    aliases("spice","mosla moshla masla মসলা মশলা");
    aliases("potato","alu aloo আলু");
    aliases("tomato","tomato tometo টমেটো");
    aliases("lentil","dal daal ডাল");
    aliases("turmeric","holud halud হলুদ");
    aliases("cumin","jira jeera zira জিরা");
    aliases("coriander","dhonia dhone dhoniya ধনে ধনিয়া");
    aliases("cinnamon","daruchini দারুচিনি");
    aliases("cardamom","elach elachi এলাচ");
    aliases("clove","lobongo lobong লবঙ্গ");
    aliases("peppercorn","golmorich গোলমরিচ");
    aliases("eggplant","begun বেগুন");
    aliases("cucumber","shosha shosa শসা");
    aliases("carrot","gajor গাজর");
    aliases("okra","dherosh ঢেঁড়স");
    aliases("spinach","palong পালং");
    aliases("mango","aam am আম");
    aliases("banana","kola কলা");
    aliases("guava","peyara পেয়ারা");
    aliases("jackfruit","kathal kanthal কাঁঠাল");
    aliases("pineapple","anaros আনারস");
    aliases("watermelon","tormuj তরমুজ");
    aliases("papaya","pepe পেঁপে");
    aliases("kg","keji কেজি");
    aliases("tomato","tomatu");
    aliases("carrot","gajor gajar");
    aliases("cabbage","badhakopi badhakopy বাধাকপি বাঁধাকপি");
    aliases("cauliflower","fulkopi phulkopi ফুলকপি");
    aliases("chili","morichh moris morich");
    aliases("mustard","sorisha shorisha সরিষা");
    aliases("oil","tel তেল");
    aliases("salt","lobon labon লবণ");
    aliases("sugar","chini চিনি");
    aliases("coconut","narikel narkel নারিকেল");
    aliases("papaya","pepe papay পেপে");
    aliases("grape","angur আঙ্গুর আঙুর");
    aliases("orange","komola কমলা");
    aliases("litchi","lichu লিচু");
    aliases("milk","dudh dud দুধ");
    aliases("egg","dim ডিম");
    aliases("fish","mach maach মাছ");
    aliases("chicken","murgi murghi মুরগি");
  }
  private static String riceKind(String name){
    String n=name.toLowerCase(Locale.ROOT);
    return n.contains("miniket rice")?"miniket":n.contains("basmati rice")?"basmati":"";
  }
  public static boolean bulkRice(String name){return !riceKind(name).isEmpty();}
  public static boolean sameRice(String a,String b){return bulkRice(a)&&riceKind(a).equals(riceKind(b));}

  private static String singular(String t) {
    String local=LOCAL.get(t);
    if(local!=null)return local;
    switch (t) {
      case "potatoes":
        return "potato";
      case "tomatoes":
        return "tomato";
      case "leaves":
        return "leaf";
      case "berries":
        return "berry";
      case "pcs":
        return "pc";
      case "litres":
      case "liters":
      case "ltr":
        return "l";
      case "grams":
      case "gram":
      case "gm":
        return "g";
      case "lentils":
        return "lentil";
      case "chips":
        return "chip";
      case "cookies":
        return "cookie";
      case "eggs":
      case "ডিম":
      case "dim":
        return "egg";
      default:
        if (t.length() > 4 && t.endsWith("ies")) return t.substring(0, t.length() - 3) + "y";
        if (t.length() > 3
            && t.endsWith("s")
            && !t.endsWith("ss")
            && !t.endsWith("us")
            && !t.endsWith("is")) return t.substring(0, t.length() - 1);
        return t;
    }
  }

  // Reuse normalized titles, brands and units across queries. Never mutate cached tokens.
  private static final Map<String,List<String>> tokenCache = Collections.synchronizedMap(
      new LinkedHashMap<String,List<String>>(256, 0.75f, true) {
        private static final long serialVersionUID = 1L;
        @Override protected boolean removeEldestEntry(Map.Entry<String,List<String>> entry) {
          return size() > 8192;
        }
      });

  private static List<String> tokens(String s) {
    List<String> cached = tokenCache.get(s);
    if (cached != null) return cached;
    String n = normalize(s);
    List<String> out = new ArrayList<>();
    if (!n.isEmpty()) for (String t : n.split(" ")) out.add(singular(t));
    if (s != null && s.length() <= 512) tokenCache.put(s, Collections.unmodifiableList(out));
    return out;
  }

  private static boolean allTokens(List<String> query, List<String> words) {
    return words.containsAll(query);
  }

  /** Returns -1 for no match, otherwise a relevance score for the Featured sort. */
  public static int score(
      String query,
      String name,
      String productName,
      String nameBn,
      String brand,
      String unit,
      String category,
      String subcategory) {
    List<String> q = tokens(query);
    if (q.isEmpty()) return query == null || query.trim().isEmpty() ? 0 : -1;
    List<String> title = tokens(name + " " + productName + " " + nameBn);
    List<String> searchable = new ArrayList<>(title);
    searchable.addAll(tokens(brand));
    searchable.addAll(tokens(unit));
    String phrase = String.join(" ", q);

    if (q.size()==1 && ("ginger".equals(phrase)||"garlic".equals(phrase)||"onion".equals(phrase)||"chili".equals(phrase))
        && "food-vegetables".equals(subcategory) && title.contains(phrase))return 140;
    // A search for eggs means edible eggs, not dairy, clothes, eggplant or egg boxes.
    if (phrase.equals("egg")) {
      boolean edible = "food-dairy-eggs".equals(subcategory) && title.contains("egg");
      return edible ? 100 : -1;
    }

    // Everyday personal-care and pantry aliases.
    switch (phrase) {
      case "sauce":
        return title.contains("sauce") || title.contains("ketchup") ? 110 : -1;
      case "soap":
        if ("beauty".equals(category) && title.contains("beauty") && title.contains("bar")) return 115;
        return (title.contains("soap") || searchable.contains("soap")) ? 110 : -1;
      case "shampoo":
        return (title.contains("shampoo") || searchable.contains("shampoo")) ? 110 : -1;
      case "hair oil":
        return (title.contains("hair") && title.contains("oil")) || allTokens(q, searchable) ? 110 : -1;
      case "face wash":
        return (title.contains("face") && title.contains("wash")) || allTokens(q, searchable) ? 110 : -1;
      case "petroleum jelly":
        return (title.contains("petroleum") && title.contains("jelly")) || allTokens(q, searchable) ? 110 : -1;
      case "tomato ketchup":
        return (title.contains("tomato") && (title.contains("ketchup") || title.contains("sauce"))) || allTokens(q, searchable) ? 110 : -1;
      case "chip":
        boolean snackChip = (title.contains("chip") || searchable.contains("chip"))
            && !(title.contains("cookie") || title.contains("biscuit"))
            && ("snacks".equals(category) || "food-snacks".equals(subcategory));
        return snackChip ? 110 : -1;
      case "cream":
        if ("beauty".equals(category) || "baby".equals(category)) {
          if (title.contains("cream")) return 110;
          if (title.contains("moisturizer")) return 90;
        }
        return -1;
      default:
        break;
    }

    // Plain staple searches should not return toiletries, pet food or containers
    // that merely contain the staple's name. Explicit multi-word searches still work.
    if (q.size() == 1) {
      boolean nameMatch = title.contains(phrase);
      switch (phrase) {
        case "milk":
          return "food-dairy-eggs".equals(subcategory) && nameMatch ? 100 : -1;
        case "rice":
          return "food-rice-pulses".equals(subcategory) && nameMatch ? 100 : -1;
        case "oil":
          return "spices_oil-oil".equals(subcategory) || ("food".equals(category) && nameMatch)
              ? 100
              : -1;
        case "fish":
          return subcategory.equals("fish_meat-river-fish")
                  || subcategory.equals("fish_meat-sea-fish")
                  || ("food".equals(category) && nameMatch)
              ? 100
              : -1;
        case "chicken":
          return "fish_meat-chicken".equals(subcategory) || ("food".equals(category) && nameMatch)
              ? 100
              : -1;
        case "tea":
          return ("snacks-tea".equals(subcategory) || "food-beverages".equals(subcategory))
                  && nameMatch
              ? 100
              : -1;
        default:
          break;
      }
    }

    // The existing Home shortcuts use these explicit category terms.
    // Match the actual category ID, not arbitrary substrings of its display name.
    if (q.size() == 1) {
      boolean taxonomy = false;
      switch (phrase) {
        case "fruit":
          taxonomy = "food-fruits".equals(subcategory);
          break;
        case "vegetable":
          taxonomy = "food-vegetables".equals(subcategory);
          break;
        case "dairy":
          taxonomy = "food-dairy-eggs".equals(subcategory) && !title.contains("egg");
          break;
        case "spice":
          taxonomy = "spices_oil-spice".equals(subcategory) || "spices_oil-masala".equals(subcategory);
          break;
        case "cleaning":
          taxonomy = "cleaning".equals(category);
          break;
        case "baby":
          taxonomy = "baby".equals(category) || "diapers".equals(category);
          break;
        case "stationery":
          taxonomy = "stationery".equals(category);
          break;
        case "snack":
          taxonomy = "snacks".equals(category) || "food-snacks".equals(subcategory);
          break;
        default:
          break;
      }
      if (taxonomy) return title.contains(phrase) ? 90 : 50;
    }
    if (tokens(name).equals(q) || tokens(productName).equals(q)) return 120;
    if (allTokens(q, title)) return 100;
    if (allTokens(q, searchable)) return 80;
    return -1;
  }

  /** Stable base identity for separate live pack SKUs, never merges unrelated brands. */
  public static String familyKey(
      String name, String productName, String brand, String category, String subcategory, String unit) {
    String base = normalize(productName.isEmpty() ? name : productName);
    String suffix = normalize(unit);
    if (productName.isEmpty() && !suffix.isEmpty() && base.endsWith(" " + suffix))
      base = base.substring(0, base.length() - suffix.length() - 1);
    return normalize(brand) + "|" + category + "|" + subcategory + "|" + base;
  }
}
