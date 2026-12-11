/* @author Member 3 */
package member3catalog;

import java.text.Normalizer;
import java.util.*;

/** Token-based product search; taxonomy is never a free-text substring match. */
public final class ProductSearch {
  private ProductSearch() {}

  public static String normalize(String value) {
    if (value == null) return "";
    String s =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^\\p{L}\\p{M}\\p{N}]+", " ")
            .trim()
            .replaceAll(" +", " ");
    if (s.equals("সাবান")) return "soap";
    if (s.equals("শ্যাম্পু")) return "shampoo";
    if (s.equals("ফেসওয়াশ") || s.equals("ফেস ওয়াশ") || s.equals("ফেসওয়াশ")) return "face wash";
    if (s.equals("চুলের তেল")) return "hair oil";
    if (s.equals("ভ্যাসলিন") || s.equals("ভেসলিন")) return "petroleum jelly";
    if (s.equals("টমেটো সস")) return "tomato ketchup";
    if (s.equals("চিপস")) return "chips";
    if (s.equals("ক্রিম")) return "cream";
    return s.replaceAll("\\bhandwash\\b", "hand wash")
        .replaceAll("\\bdishwash(?:ing)?\\b", "dish wash")
        .replaceAll("\\bbodywash\\b", "body wash")
        .replaceAll("\\bfacewash\\b", "face wash")
        .replaceAll("\\bface wash\\b", "face wash")
        .replaceAll("\\bhair ?oil\\b", "hair oil")
        .replaceAll("\\bshampo\\b", "shampoo")
        .replaceAll("\\b(?:sampo|sampoo|shampu)\\b", "shampoo")
        .replaceAll("\\b(?:fashwash|facewash|fash wash|facewashh)\\b", "face wash")
        .replaceAll("\\bheair ?oil\\b", "hair oil")
        .replaceAll("\\btometo (?:sos|sauce)\\b", "tomato ketchup")
        .replaceAll("\\b(?:vaslin|vaselin|vasline|vajlin|vazline)\\b", "petroleum jelly")
        .replaceAll("\\b(?:sabun|shaban)\\b", "soap")
        .replaceAll("\\bsaban\\b", "soap")
        .replaceAll("\\bsoap bar\\b", "soap")
        .replaceAll("\\bvajline\\b", "vaseline")
        .replaceAll("\\bvaseline\\b", "petroleum jelly")
        .replaceAll("\\btomato sos\\b", "tomato sauce")
        .replaceAll("\\btomato sauce\\b", "tomato ketchup")
        .replaceAll("\\bmoisturiser\\b", "moisturizer")
        .replaceAll("\\bchilli(?:es)?\\b", "chili");
  }

  private static String singular(String t) {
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

  private static List<String> tokens(String s) {
    String n = normalize(s);
    List<String> out = new ArrayList<>();
    if (!n.isEmpty()) for (String t : n.split(" ")) out.add(singular(t));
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
    if (q.isEmpty()) return 0;
    List<String> title = tokens(name + " " + productName + " " + nameBn);
    List<String> searchable = new ArrayList<>(title);
    searchable.addAll(tokens(brand));
    searchable.addAll(tokens(unit));
    String phrase = String.join(" ", q);

    // A search for eggs means edible eggs, not dairy, clothes, eggplant or egg boxes.
    if (phrase.equals("egg")) {
      boolean edible = "food-dairy-eggs".equals(subcategory) && title.contains("egg");
      return edible ? 100 : -1;
    }

    // Everyday personal-care and pantry aliases.
    switch (phrase) {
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
