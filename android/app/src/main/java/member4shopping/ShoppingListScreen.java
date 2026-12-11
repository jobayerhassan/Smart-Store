/*
 * @author Member 4
 */
package member4shopping;

import static member5core.Ui.*;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import member1backend.Json;
import member5core.StoreActivity;
import member5core.Lang;
import member5core.StoreImage;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.*;

/**
 * Clean Scan Shopping List UI Design matching image_22f8e9.jpg exactly
 * with zero overlap ScannerHeroView and rich emerald gradient hero card.
 */
public final class ShoppingListScreen {
  private ShoppingListScreen() {}

  public static final class ScanResult {
    public final JSONArray matched;
    public final JSONArray unmatched;

    ScanResult(JSONArray matched, JSONArray unmatched) {
      this.matched = matched;
      this.unmatched = unmatched;
    }
  }

  public static final class SubstitutionPolicy {
    public static JSONObject findSubstitute(List<JSONObject> products, String requestedName, String category) {
      String q = normalize(requestedName);
      JSONObject best = null;
      int bestScore = 0;
      for (JSONObject p : products) {
        if (!p.optBoolean("active", true) || p.optInt("stock", 0) <= 0) continue;
        if (!category.isEmpty() && !p.optString("category").equals(category)) continue;
        int s = score(q, p);
        if (s > bestScore) {
          bestScore = s;
          best = p;
        }
      }
      return bestScore >= 30 ? best : null;
    }
  }

  private static final Pattern END_QTY =
      Pattern.compile(
          "(?i)^(.*?)(?:\\s+|^)(\\d+(?:[.,]\\d+)?)\\s*(kg|kgs|g|gm|gram|grams|l|ltr|litre|liter|ml|pcs?|pieces?|piece|dozen|dz|packs?|pack|bottles?|bottle|bags?|bag)?\\s*$");
  private static final Pattern START_QTY =
      Pattern.compile(
          "(?i)^\\s*(\\d+(?:[.,]\\d+)?)\\s*(kg|kgs|g|gm|gram|grams|l|ltr|litre|liter|ml|pcs?|pieces?|piece|dozen|dz|packs?|pack|bottles?|bottle|bags?|bag)?\\s+(.+)$");
  private static final Pattern PACK_UNIT =
      Pattern.compile("(?i)(\\d+(?:[.,]\\d+)?)\\s*(kg|g|l|ml|pcs?|pieces?|bags?|rolls?|pages?|pair|set|m|w)?");

  private static final Map<String, String> BANGLA_ALIASES = new LinkedHashMap<>();

  static {
    BANGLA_ALIASES.put("মিনিকেট চাল", "miniket rice");
    BANGLA_ALIASES.put("চাল", "rice");
    BANGLA_ALIASES.put("দুধ", "milk");
    BANGLA_ALIASES.put("ডিম", "egg");
    BANGLA_ALIASES.put("কলা", "banana");
    BANGLA_ALIASES.put("আপেল", "apple");
    BANGLA_ALIASES.put("কমলা", "orange");
    BANGLA_ALIASES.put("টমেটো", "tomato");
    BANGLA_ALIASES.put("আলু", "potato");
    BANGLA_ALIASES.put("গাজর", "carrot");
    BANGLA_ALIASES.put("ডাল", "lentil");
    BANGLA_ALIASES.put("তেল", "cooking oil");
    BANGLA_ALIASES.put("রান্নার তেল", "cooking oil");
    BANGLA_ALIASES.put("শ্যাম্পু", "shampoo");
    BANGLA_ALIASES.put("টুথপেস্ট", "toothpaste");
    BANGLA_ALIASES.put("ডায়াপার", "diaper");
    BANGLA_ALIASES.put("ডায়াপার", "diaper");
    BANGLA_ALIASES.put("বেবি ওয়াইপ", "baby wipes");
    BANGLA_ALIASES.put("বেবি ওয়াইপ", "baby wipes");
    BANGLA_ALIASES.put("সয়াবিন তেল", "soyabean oil");
    BANGLA_ALIASES.put("সরিষার তেল", "mustard oil");
    BANGLA_ALIASES.put("পেঁয়াজ", "onion");
    BANGLA_ALIASES.put("পেয়াজ", "onion");
    BANGLA_ALIASES.put("রসুন", "garlic");
    BANGLA_ALIASES.put("আদা", "ginger");
    BANGLA_ALIASES.put("হলুদ", "turmeric");
    BANGLA_ALIASES.put("মরিচ", "chili");
    BANGLA_ALIASES.put("জিরা", "cumin");
    BANGLA_ALIASES.put("ধনিয়া", "coriander");
    BANGLA_ALIASES.put("ধনিয়া", "coriander");
    BANGLA_ALIASES.put("পাঁচফোড়ন", "panchforon");
    BANGLA_ALIASES.put("এলাচ", "cardamom");
    BANGLA_ALIASES.put("লবঙ্গ", "cloves");
    BANGLA_ALIASES.put("গোল মরিচ", "black pepper");
    BANGLA_ALIASES.put("ঘি", "ghee");
    BANGLA_ALIASES.put("লবণ", "salt");
    BANGLA_ALIASES.put("চিনি", "sugar");
    BANGLA_ALIASES.put("আটা", "atta");
    BANGLA_ALIASES.put("ময়দা", "maida");
    BANGLA_ALIASES.put("রুই মাছ", "rui fish");
    BANGLA_ALIASES.put("মাছ", "fish");
    BANGLA_ALIASES.put("মুরগি", "chicken");
    BANGLA_ALIASES.put("গরুর মাংস", "beef");
    BANGLA_ALIASES.put("খাসির মাংস", "mutton");
    BANGLA_ALIASES.put("সাবান", "soap");
    BANGLA_ALIASES.put("ডিটারজেন্ট", "detergent");
    BANGLA_ALIASES.put("চা পাতা", "tea");
    BANGLA_ALIASES.put("কফি", "coffee");
    // English synonyms
    BANGLA_ALIASES.put("basmati rice", "chinigura");
    BANGLA_ALIASES.put("green chili", "green chili");
    BANGLA_ALIASES.put("ginger paste", "ginger");
    BANGLA_ALIASES.put("garlic paste", "garlic");
    BANGLA_ALIASES.put("yogurt", "sour curd");
    BANGLA_ALIASES.put("biryani masala", "biryani");
    BANGLA_ALIASES.put("cinnamon", "cinnamon");
    BANGLA_ALIASES.put("bay leaves", "bay leaf");
    BANGLA_ALIASES.put("cumin powder", "cumin");
    BANGLA_ALIASES.put("coriander powder", "coriander");
    BANGLA_ALIASES.put("turmeric powder", "turmeric");
    BANGLA_ALIASES.put("red chili powder", "chili");
    BANGLA_ALIASES.put("lemon", "lemon");
  }

  public static View build(StoreActivity a) {
    JSONArray matched = a.scannedItems();
    JSONArray unmatched = a.scannedUnmatched();

    if (matched.length() == 0 && unmatched.length() == 0) {
      // PART 1 — LANDING SCREEN UI (Matching image_22f8e9.jpg)
      LinearLayout root = column(a);
      root.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 100));

      // 1. Top Header Row
      LinearLayout topRow = row(a);
      TextView back = text(a, "‹", 22, true, INK);
      back.setGravity(Gravity.CENTER);
      back.setBackground(outlined(a, SURFACE_SOLID, LINE, 12));
      attachPressScale(back);
      back.setOnClickListener(v -> a.navigate("Home"));
      topRow.addView(back, new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38)));

      LinearLayout titleBox = column(a);
      titleBox.setPadding(dp(a, 12), 0, 0, 0);
      titleBox.addView(text(a, "Scan Shopping List", 16, true, INK));
      gap(titleBox, 2);
      titleBox.addView(text(a, "Snap your list. Let AI do the rest.", 11.5f, false, MUTED));
      topRow.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));
      add(root, topRow);

      gap(root, 16);

      // 2. Editorial Title Block
      TextView pillChip = text(a, "✦  AI LIST SCANNER", 10f, true, FOREST);
      pillChip.setPadding(dp(a, 10), dp(a, 5), dp(a, 10), dp(a, 5));
      pillChip.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
      LinearLayout.LayoutParams pLp = new LinearLayout.LayoutParams(-2, -2);
      pLp.bottomMargin = dp(a, 8);
      root.addView(pillChip, pLp);

      add(root, text(a, "Shopping made\nsimpler.", 26f, true, INK));
      gap(root, 4);
      add(root, text(a, "Handwritten or printed — scan your list in seconds.", 12f, false, MUTED));

      gap(root, 16);

      // 3. Animated Deep-Emerald Scanner Card (Rich diagonal gradient #0A3224 -> #14533B -> #0D3D2C, 22dp radius, dp(a, 188) height)
      FrameLayout heroCard = new FrameLayout(a);
      GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {0xFF0A3224, 0xFF14523B, 0xFF0D3D2C});
      heroBg.setCornerRadius(dp(a, 22));
      heroCard.setBackground(heroBg);
      heroCard.setElevation(dp(a, 6));

      LinearLayout overlayBar = row(a);
      overlayBar.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
      TextView leftTag = text(a, "[ ] SMART SCAN", 10f, true, 0xFFC8E6D8);
      overlayBar.addView(leftTag, new LinearLayout.LayoutParams(0, -2, 1));

      TextView readyPill = text(a, "● READY TO SCAN", 9.5f, true, WHITE);
      readyPill.setPadding(dp(a, 8), dp(a, 3), dp(a, 8), dp(a, 3));
      readyPill.setBackground(round(a, 0x24FFFFFF, 12));
      overlayBar.addView(readyPill);

      ScannerHeroView scannerView = new ScannerHeroView(a);
      heroCard.addView(scannerView, new FrameLayout.LayoutParams(-1, -1));
      heroCard.addView(overlayBar, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

      TextView cardCaption = text(a, "Center your list inside the frame", 10.5f, true, 0xFFB8D8C9);
      cardCaption.setGravity(Gravity.CENTER);
      FrameLayout.LayoutParams ccp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
      ccp.setMargins(0, 0, 0, dp(a, 10));
      heroCard.addView(cardCaption, ccp);

      root.addView(heroCard, new LinearLayout.LayoutParams(-1, dp(a, 188)));

      gap(root, 16);

      // 4. Action Buttons & Type a list instead →
      Button camera = button(a, "📷  Take Photo", a::captureShoppingList);
      camera.setBackground(round(a, FOREST, 14));
      camera.setMinHeight(dp(a, 48));
      add(root, camera);

      gap(root, 10);

      Button gallery = button(a, "🖼  Choose from Gallery", a::chooseShoppingListImage);
      gallery.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
      gallery.setTextColor(INK);
      gallery.setMinHeight(dp(a, 48));
      add(root, gallery);

      gap(root, 8);
      TextView typeLink = link(a, "📄  Type a list instead  →", () -> showPasteDialog(a));
      typeLink.setGravity(Gravity.CENTER);
      add(root, typeLink);

      gap(root, 16);

      // 5. How it works Card & English + বাংলা supported Footer
      LinearLayout helpCard = card(a);
      helpCard.setBackground(outlined(a, SURFACE_SOLID, LINE, 18));
      helpCard.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 16));

      LinearLayout helpHead = row(a);
      helpHead.addView(text(a, "How it works", 15f, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
      TextView stepsBadge = text(a, "3 EASY STEPS", 9.5f, true, MUTED);
      stepsBadge.setPadding(dp(a, 8), dp(a, 3), dp(a, 8), dp(a, 3));
      stepsBadge.setBackground(round(a, SURFACE_ALT, 12));
      helpHead.addView(stepsBadge);
      add(helpCard, helpHead);

      gap(helpCard, 12);
      add(helpCard, stepRowCustom(a, "01", "Capture your list", "Handwritten or digital, both work."));
      gap(helpCard, 10);
      add(helpCard, stepRowCustom(a, "02", "Review the matches", "Check grocery items and quantities."));
      gap(helpCard, 10);
      add(helpCard, stepRowCustom(a, "03", "Add to your cart", "Confirm items when you're ready."));
      add(root, helpCard);

      gap(root, 12);

      LinearLayout mintBanner = row(a);
      mintBanner.setBackground(round(a, isDark() ? SURFACE_ALT : 0xFFEEF6F1, 14));
      mintBanner.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
      
      FrameLayout mintIconBox = new FrameLayout(a);
      mintIconBox.setBackground(round(a, MINT, 12));
      TextView mintIcon = text(a, "✦", 12, true, FOREST);
      mintIcon.setGravity(Gravity.CENTER);
      mintIconBox.addView(mintIcon, new FrameLayout.LayoutParams(dp(a, 28), dp(a, 28), Gravity.CENTER));
      mintBanner.addView(mintIconBox, new LinearLayout.LayoutParams(dp(a, 28), dp(a, 28)));

      gap(mintBanner, 10);

      LinearLayout bannerText = column(a);
      bannerText.addView(text(a, "English + বাংলা supported", 12f, true, INK));
      gap(bannerText, 2);
      bannerText.addView(text(a, "Works with handwritten or printed grocery lists.", 11f, false, MUTED));
      mintBanner.addView(bannerText, new LinearLayout.LayoutParams(0, -2, 1));
      add(root, mintBanner);

      return root;
    }

    // PART 2 — SCAN RESULTS UI (After Scanning / Pasting)
    LinearLayout root = column(a);
    root.setPadding(dp(a, 16), dp(a, 16), dp(a, 16), dp(a, 100));

    LinearLayout topRow = row(a);
    TextView back = text(a, "‹", 22, true, INK);
    back.setGravity(Gravity.CENTER);
    back.setBackground(outlined(a, SURFACE_SOLID, LINE, 14));
    attachPressScale(back);
    back.setOnClickListener(v -> a.navigate("Home"));
    topRow.addView(back, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));

    LinearLayout titleBox = column(a);
    titleBox.setPadding(dp(a, 12), 0, 0, 0);
    titleBox.addView(text(a, "Scan Results", 20, true, INK));
    topRow.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

    TextView rescanPill = text(a, "Rescan", 11.5f, true, FOREST);
    rescanPill.setPadding(dp(a, 10), dp(a, 6), dp(a, 10), dp(a, 6));
    rescanPill.setBackground(round(a, MINT, 14));
    attachPressScale(rescanPill);
    rescanPill.setOnClickListener(v -> a.captureShoppingList());
    topRow.addView(rescanPill);
    add(root, topRow);

    gap(root, 14);

    List<JSONObject> allProds = Json.list(a.data(), "products");
    List<JSONObject> subCandidates = new ArrayList<>();
    for (int i = 0; i < unmatched.length(); i++) {
      subCandidates.add(SubstitutionPolicy.findSubstitute(allProds, unmatched.optString(i), ""));
    }
    int swapCount = 0;
    for (JSONObject sub : subCandidates) if (sub != null) swapCount++;

    LinearLayout sumBanner = row(a);
    sumBanner.setBackground(round(a, FOREST, 16));
    sumBanner.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
    sumBanner.addView(text(a, "✨ " + matched.length() + " Matched · " + swapCount + " Smart Swaps · " + unmatched.length() + " Missing", 12f, true, WHITE), new LinearLayout.LayoutParams(0, -2, 1));
    add(root, sumBanner);

    gap(root, 14);

    add(root, text(a, Lang.tr(a, "Matched Items", "ম্যাচ হওয়া পণ্যসমূহ"), 15, true, INK));
    gap(root, 8);

    for (int i = 0; i < matched.length(); i++) {
      JSONObject item = matched.optJSONObject(i);
      if (item == null) continue;
      add(root, matchedRow(a, item, i));
      gap(root, 8);
    }

    for (int i = 0; i < unmatched.length(); i++) {
      String rawLine = unmatched.optString(i);
      JSONObject sub = subCandidates.get(i);
      if (sub != null) {
        gap(root, 4);
        LinearLayout subCard = column(a);
        subCard.setBackground(outlined(a, isDark() ? SURFACE_SOLID : 0xFFFFF8E1, 0xFFF9A825, 16));
        subCard.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
        subCard.addView(text(a, Lang.tr(a, "✨ Smart Substitution for \"" + rawLine + "\"", "✨ স্মার্ট সাবস্টিটিউশন: \"" + rawLine + "\""), 12f, true, 0xFFE65100));
        gap(subCard, 6);
        LinearLayout subRow = row(a);
        StoreImage subImg = new StoreImage(a, sub.optString("drawableKey", sub.optString("icon", "basket")), sub.optString("image_url"));
        subRow.addView(subImg, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
        LinearLayout subCopy = column(a);
        subCopy.setPadding(dp(a, 8), 0, dp(a, 8), 0);
        subCopy.addView(text(a, sub.optString("name"), 12, true, INK));
        subCopy.addView(text(a, money(sub.optDouble("price")) + " · " + sub.optString("unit"), 11, false, MUTED));
        subRow.addView(subCopy, new LinearLayout.LayoutParams(0, -2, 1));

        final JSONObject targetSub = sub;
        final int fIdx = i;
        Button swapBtn = button(a, "+ Swap", () -> {
          try {
            matched.put(Json.obj("product_id", targetSub.optLong("id"), "requested", rawLine, "quantity", 1, "score", 90));
            JSONArray nextUnm = new JSONArray();
            for (int k = 0; k < unmatched.length(); k++) {
              if (k != fIdx) nextUnm.put(unmatched.optString(k));
            }
            while (unmatched.length() > 0) unmatched.remove(0);
            for (int k = 0; k < nextUnm.length(); k++) unmatched.put(nextUnm.optString(k));
            a.render();
          } catch (Exception ignored) {}
        });
        swapBtn.setMinHeight(dp(a, 32));
        subRow.addView(swapBtn);
        subCard.addView(subRow);
        add(root, subCard);
      }
    }

    if (unmatched.length() > 0) {
      gap(root, 10);
      add(root, text(a, Lang.tr(a, "Missing / Unmatched", "অনুপস্থিত বা অমিল"), 14, true, INK));
      gap(root, 6);
      HorizontalScrollView chipScroll = new HorizontalScrollView(a);
      chipScroll.setHorizontalScrollBarEnabled(false);
      LinearLayout chipRow = row(a);
      for (int i = 0; i < unmatched.length(); i++) {
        final String line = unmatched.optString(i);
        TextView chip = text(a, line + " · Search ›", 11.5f, true, INK);
        chip.setPadding(dp(a, 12), dp(a, 6), dp(a, 12), dp(a, 6));
        chip.setBackground(outlined(a, SURFACE_SOLID, LINE, 16));
        attachPressScale(chip);
        chip.setOnClickListener(v -> a.browse("", line, ""));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.rightMargin = dp(a, 6);
        chipRow.addView(chip, clp);
      }
      chipScroll.addView(chipRow);
      add(root, chipScroll);
    }

    gap(root, 24);
    Button addAll = button(a, Lang.tr(a, "Add All to Cart (" + matched.length() + " items) →", "সব কার্টে যোগ করুন (" + matched.length() + " টি) →"), a::addScannedToCart);
    addAll.setEnabled(matched.length() > 0);
    addAll.setMinHeight(dp(a, 48));
    add(root, addAll);

    return root;
  }

  private static LinearLayout stepRowCustom(StoreActivity a, String num, String title, String subtitle) {
    LinearLayout r = row(a);
    FrameLayout numBox = new FrameLayout(a);
    numBox.setBackground(round(a, MINT, 16));
    TextView numTxt = text(a, num, 10f, true, FOREST);
    numTxt.setGravity(Gravity.CENTER);
    numBox.addView(numTxt, new FrameLayout.LayoutParams(dp(a, 26), dp(a, 26), Gravity.CENTER));
    r.addView(numBox, new LinearLayout.LayoutParams(dp(a, 26), dp(a, 26)));

    gap(r, 10);

    LinearLayout copy = column(a);
    LinearLayout titleLine = row(a);
    titleLine.addView(text(a, title, 12.5f, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    TextView check = text(a, "✓", 12f, true, FOREST);
    titleLine.addView(check);
    copy.addView(titleLine);
    gap(copy, 2);
    copy.addView(text(a, subtitle, 11f, false, MUTED));
    r.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
    return r;
  }

  private static View matchedRow(StoreActivity a, JSONObject item, int index) {
    JSONObject product = Json.find(a.data(), "products", "id", item.optLong("product_id"));
    LinearLayout card = card(a);
    card.setBackground(outlined(a, SURFACE_SOLID, LINE, 16));
    card.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
    LinearLayout row = row(a);
    StoreImage image =
        new StoreImage(a, product.optString("drawableKey", product.optString("icon", "basket")), product.optString("image_url"));
    row.addView(image, new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)));

    LinearLayout copy = column(a);
    copy.setPadding(dp(a, 10), 0, dp(a, 8), 0);
    TextView name = text(a, product.optString("name", item.optString("requested")), 13, true, INK);
    name.setSingleLine(true);
    name.setEllipsize(TextUtils.TruncateAt.END);
    add(copy, name);
    gap(copy, 4);
    add(copy, text(a, product.optString("unit") + " · " + money(product.optDouble("price")), 11, false, FOREST));
    row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));

    LinearLayout controls = row(a);
    controls.setGravity(Gravity.CENTER);
    Button minus = miniButton(a, "−", () -> a.changeScannedQuantity(index, -1));
    TextView qty = text(a, String.valueOf(Math.max(1, item.optInt("quantity", 1))), 14, true, INK);
    qty.setGravity(Gravity.CENTER);
    Button plus = miniButton(a, "+", () -> a.changeScannedQuantity(index, 1));
    controls.addView(minus, new LinearLayout.LayoutParams(dp(a, 32), dp(a, 36)));
    controls.addView(qty, new LinearLayout.LayoutParams(dp(a, 28), dp(a, 36)));
    controls.addView(plus, new LinearLayout.LayoutParams(dp(a, 32), dp(a, 36)));
    row.addView(controls);

    TextView remove = link(a, "×", () -> a.removeScannedItem(index));
    remove.setTextSize(20);
    remove.setContentDescription("Remove " + product.optString("name"));
    row.addView(remove, new LinearLayout.LayoutParams(dp(a, 36), dp(a, 40)));
    add(card, row);
    return card;
  }

  private static Button miniButton(StoreActivity a, String label, Runnable action) {
    Button b = new Button(a);
    b.setText(label);
    b.setTextSize(15);
    b.setTextColor(FOREST);
    b.setTypeface(Typeface.DEFAULT_BOLD);
    b.setAllCaps(false);
    b.setPadding(0, 0, 0, 0);
    b.setBackground(round(a, MINT, 12));
    b.setOnClickListener(v -> action.run());
    return b;
  }

  private static void showPasteDialog(StoreActivity a) {
    LinearLayout form = column(a);
    EditText inputField = field(a, "Paste your WhatsApp or ChatGPT grocery list here…");
    inputField.setMinHeight(dp(a, 120));
    inputField.setGravity(Gravity.TOP | Gravity.START);
    inputField.setSingleLine(false);
    form.addView(inputField);
    a.showDialog("Paste Shopping List", form, "Match & Review", () -> {
      String text = inputField.getText().toString().trim();
      if (!text.isEmpty()) {
        ScanResult sr = match(a.data(), text);
        JSONArray matched = a.scannedItems();
        JSONArray unmatched = a.scannedUnmatched();
        while (matched.length() > 0) matched.remove(0);
        for (int i = 0; i < sr.matched.length(); i++) matched.put(sr.matched.optJSONObject(i));
        while (unmatched.length() > 0) unmatched.remove(0);
        for (int i = 0; i < sr.unmatched.length(); i++) unmatched.put(sr.unmatched.optString(i));
        a.navigate("ScanList");
        a.toast("Matched " + sr.matched.length() + " items from pasted list!");
      }
    });
  }

  private static final class ScannerHeroView extends View {
    private final Paint boxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint clipPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint laserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint laserGlow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF paperRect = new RectF();
    private final RectF clipRect = new RectF();
    private float laserY = 0f;
    private final ValueAnimator animator;

    public ScannerHeroView(Context context) {
      super(context);
      boxPaint.setColor(0xCCFFFFFF);
      boxPaint.setStyle(Paint.Style.STROKE);
      boxPaint.setStrokeWidth(dp(context, 2f));
      boxPaint.setStrokeCap(Paint.Cap.ROUND);

      cardPaint.setColor(0xFFFAFBF9);
      cardPaint.setStyle(Paint.Style.FILL);

      clipPaint.setColor(0xFF34A876);
      clipPaint.setStyle(Paint.Style.FILL);

      cbPaint.setColor(0xFF1E8A5E);
      cbPaint.setStyle(Paint.Style.STROKE);
      cbPaint.setStrokeWidth(dp(context, 1.5f));

      checkPaint.setColor(0xFF1E8A5E);
      checkPaint.setTextSize(dp(context, 10));
      checkPaint.setTypeface(Typeface.DEFAULT_BOLD);

      linePaint.setColor(0xFFDCE3DF);
      linePaint.setStrokeWidth(dp(context, 2));
      linePaint.setStrokeCap(Paint.Cap.ROUND);

      laserPaint.setColor(0xFF34D399);
      laserPaint.setStyle(Paint.Style.FILL);
      laserPaint.setShadowLayer(dp(context, 8), 0, 0, 0xFF34D399);

      laserGlow.setColor(0x4034D399);
      laserGlow.setStyle(Paint.Style.FILL);

      animator = ValueAnimator.ofFloat(0.2f, 0.8f);
      animator.setDuration(1900);
      animator.setRepeatMode(ValueAnimator.REVERSE);
      animator.setRepeatCount(ValueAnimator.INFINITE);
      animator.addUpdateListener(anim -> {
        laserY = (float) anim.getAnimatedValue();
        invalidate();
      });
      animator.start();
    }

    @Override protected void onDetachedFromWindow() {
      super.onDetachedFromWindow();
      if (animator != null) animator.cancel();
    }

    @Override protected void onDraw(Canvas canvas) {
      super.onDraw(canvas);
      int w = getWidth();
      int h = getHeight();
      if (w <= 0 || h <= 0) return;

      int t = dp(getContext(), 42);
      int b = h - dp(getContext(), 30);
      int l = dp(getContext(), 22);
      int r = w - dp(getContext(), 22);

      // Draw paper card slightly tilted (-3.5°)
      canvas.save();
      canvas.rotate(-3.5f, w * 0.5f, h * 0.5f);
      float cw = dp(getContext(), 118);
      float ch = dp(getContext(), 94);
      float cx = (w - cw) * 0.5f;
      float cy = (h - ch) * 0.5f + dp(getContext(), 6);
      paperRect.set(cx, cy, cx + cw, cy + ch);
      canvas.drawRoundRect(paperRect, dp(getContext(), 12), dp(getContext(), 12), cardPaint);

      // Clipboard clip tab at top-center edge of paper
      float clipW = dp(getContext(), 40);
      float clipH = dp(getContext(), 8);
      clipRect.set(cx + (cw - clipW) * 0.5f, cy - clipH * 0.5f, cx + (cw + clipW) * 0.5f, cy + clipH * 0.5f);
      canvas.drawRoundRect(clipRect, dp(getContext(), 4), dp(getContext(), 4), clipPaint);

      // 4 checkboxes and lines
      float startY = cy + dp(getContext(), 16);
      for (int i = 0; i < 4; i++) {
        float itemY = startY + i * dp(getContext(), 18);
        canvas.drawRect(cx + dp(getContext(), 12), itemY, cx + dp(getContext(), 22), itemY + dp(getContext(), 10), cbPaint);
        canvas.drawText("✓", cx + dp(getContext(), 13), itemY + dp(getContext(), 9), checkPaint);
        canvas.drawLine(cx + dp(getContext(), 30), itemY + dp(getContext(), 5), cx + cw - dp(getContext(), 12), itemY + dp(getContext(), 5), linePaint);
      }
      canvas.restore();

      // 4 crisp white L-brackets
      float bLen = dp(getContext(), 18);
      // Top-left
      canvas.drawLine(l, t, l + bLen, t, boxPaint);
      canvas.drawLine(l, t, l, t + bLen, boxPaint);
      // Top-right
      canvas.drawLine(r, t, r - bLen, t, boxPaint);
      canvas.drawLine(r, t, r, t + bLen, boxPaint);
      // Bottom-left
      canvas.drawLine(l, b, l + bLen, b, boxPaint);
      canvas.drawLine(l, b, l, b - bLen, boxPaint);
      // Bottom-right
      canvas.drawLine(r, b, r - bLen, b, boxPaint);
      canvas.drawLine(r, b, r, b - bLen, boxPaint);

      // Laser scan line
      float ly = t + (b - t) * laserY;
      canvas.drawRect(l, ly - dp(getContext(), 4), r, ly + dp(getContext(), 4), laserGlow);
      canvas.drawRect(l, ly - dp(getContext(), 1), r, ly + dp(getContext(), 1), laserPaint);
    }
  }

  public static ScanResult match(JSONObject data, String rawText) {
    JSONArray matched = new JSONArray();
    JSONArray unmatched = new JSONArray();
    List<JSONObject> products = Json.list(data, "products");
    LinkedHashMap<Long, JSONObject> merged = new LinkedHashMap<>();

    String normalizedText = banglaDigits(rawText == null ? "" : rawText);
    for (String rawLine : normalizedText.split("\\r?\\n")) {
      String line = cleanupLine(rawLine);
      if (line.isEmpty() || line.length() < 2) continue;
      
      String[] alternatives = line.split("/");
      for (String alt : alternatives) {
        String subLine = cleanupLine(alt);
        if (subLine.isEmpty()) continue;
        Parsed parsed = parse(subLine);
        JSONObject best = null;
        int bestScore = 0;
        for (JSONObject product : products) {
          if (!product.optBoolean("active", true) || product.optInt("stock", 0) <= 0) continue;
          int score = score(parsed.name, product);
          if (score > bestScore) {
            bestScore = score;
            best = product;
          }
        }
        if (best != null && bestScore >= 42) {
          int packs = packsFor(parsed.quantity, parsed.unit, best.optString("unit"));
          packs = Math.max(1, Math.min(packs, Math.min(99, Math.max(1, best.optInt("stock", 1)))));
          long id = best.optLong("id");
          JSONObject existing = merged.get(id);
          if (existing == null) {
            existing =
                Json.obj(
                    "product_id",
                    id,
                    "requested",
                    subLine,
                    "quantity",
                    packs,
                    "score",
                    bestScore);
            merged.put(id, existing);
          } else {
            Json.put(existing, "quantity", existing.optInt("quantity", 1) + packs);
            Json.put(existing, "requested", existing.optString("requested") + "; " + subLine);
          }
          break;
        } else if (alt.equals(alternatives[alternatives.length - 1])) {
          unmatched.put(line);
        }
      }
    }
    for (JSONObject value : merged.values()) matched.put(value);
    return new ScanResult(matched, unmatched);
  }

  private static final class Parsed {
    final String name;
    final double quantity;
    final String unit;

    Parsed(String name, double quantity, String unit) {
      this.name = name;
      this.quantity = quantity;
      this.unit = unit == null ? "" : unit.toLowerCase(Locale.ROOT);
    }
  }

  private static Parsed parse(String line) {
    Matcher end = END_QTY.matcher(line);
    if (end.matches() && !end.group(1).trim().isEmpty())
      return new Parsed(alias(end.group(1)), number(end.group(2)), unit(end.group(3)));
    Matcher start = START_QTY.matcher(line);
    if (start.matches())
      return new Parsed(alias(start.group(3)), number(start.group(1)), unit(start.group(2)));
    return new Parsed(alias(line), 1, "");
  }

  private static double number(String value) {
    try {
      return Double.parseDouble(value.replace(',', '.'));
    } catch (Exception ignored) {
      return 1;
    }
  }

  private static String unit(String value) {
    if (value == null) return "";
    value = value.toLowerCase(Locale.ROOT);
    if (value.startsWith("kg")) return "kg";
    if (Arrays.asList("g", "gm", "gram", "grams").contains(value)) return "g";
    if (Arrays.asList("l", "ltr", "litre", "liter").contains(value)) return "l";
    if (value.equals("ml")) return "ml";
    if (value.startsWith("pc") || value.startsWith("piece")) return "pcs";
    if (value.equals("dozen") || value.equals("dz")) return "dozen";
    if (value.startsWith("pack")) return "pack";
    if (value.startsWith("bottle")) return "bottle";
    if (value.startsWith("bag")) return "bag";
    return value;
  }

  private static int packsFor(double requested, String requestedUnit, String productUnit) {
    if (requested <= 0) return 1;
    Matcher m = PACK_UNIT.matcher(productUnit == null ? "" : productUnit.trim());
    if (!m.find()) return (int) Math.max(1, Math.ceil(requested));
    double pack = number(m.group(1));
    String packUnit = unit(m.group(2));
    if (requestedUnit.equals("dozen")) {
      requested *= 12;
      requestedUnit = "pcs";
    }
    if (requestedUnit.isEmpty()) {
      if ("pcs".equals(packUnit) && pack > 1 && requested > pack) return (int) Math.ceil(requested / pack);
      return (int) Math.max(1, Math.ceil(requested));
    }
    double reqBase = toBase(requested, requestedUnit);
    double packBase = toBase(pack, packUnit);
    if (reqBase > 0 && packBase > 0 && compatible(requestedUnit, packUnit))
      return (int) Math.max(1, Math.ceil(reqBase / packBase));
    return (int) Math.max(1, Math.ceil(requested));
  }

  private static boolean compatible(String a, String b) {
    if (a.equals(b)) return true;
    return (a.equals("kg") || a.equals("g")) && (b.equals("kg") || b.equals("g"))
        || (a.equals("l") || a.equals("ml")) && (b.equals("l") || b.equals("ml"));
  }

  private static double toBase(double value, String u) {
    switch (u) {
      case "kg":
        return value * 1000;
      case "g":
        return value;
      case "l":
        return value * 1000;
      case "ml":
        return value;
      case "pcs":
        return value;
      default:
        return -1;
    }
  }

  private static int score(String requestedName, JSONObject p) {
    String q = normalize(requestedName);
    if (q.isEmpty()) return 0;
    String name = normalize(p.optString("name"));
    String hay =
        name
            + " "
            + normalize(p.optString("brand"))
            + " "
            + normalize(p.optString("category"))
            + " "
            + normalize(p.optString("subcategory"))
            + " "
            + normalize(p.optString("icon"));
    if (name.equals(q)) return 120;
    if (name.contains(q) || q.contains(name)) return 96;
    Set<String> qTokens = tokens(q);
    Set<String> nameTokens = tokens(name);
    Set<String> hayTokens = tokens(hay);
    int nameHits = 0, allHits = 0, exactMultiWord = 0;
    for (String token : qTokens) {
      if (nameTokens.contains(token)) nameHits++;
      if (hayTokens.contains(token)) allHits++;
      else {
        for (String candidate : hayTokens) {
          if (candidate.startsWith(token) || token.startsWith(candidate)) {
            allHits++;
            break;
          }
        }
      }
    }
    if (qTokens.size() >= 2 && nameTokens.size() >= 2) {
      boolean allMatch = true;
      for (String qt : qTokens) {
        if (!nameTokens.contains(qt)) {
          allMatch = false;
          break;
        }
      }
      if (allMatch) exactMultiWord = 40;
    }
    if (qTokens.isEmpty()) return 0;
    int ratio = (int) Math.round(70.0 * nameHits / qTokens.size());
    int support = (int) Math.round(28.0 * allHits / qTokens.size());
    if (qTokens.size() == 1 && nameHits == 1) ratio += 20;
    return ratio + support + exactMultiWord;
  }

  private static Set<String> tokens(String value) {
    LinkedHashSet<String> out = new LinkedHashSet<>();
    for (String t : value.split("\\s+")) {
      t = singular(t);
      if (t.length() >= 2 && !Arrays.asList("the", "and", "for", "of").contains(t)) out.add(t);
    }
    return out;
  }

  private static String singular(String t) {
    if (t.endsWith("ies") && t.length() > 4) return t.substring(0, t.length() - 3) + "y";
    if (t.endsWith("es") && t.length() > 4) return t.substring(0, t.length() - 2);
    if (t.endsWith("s") && t.length() > 3) return t.substring(0, t.length() - 1);
    return t;
  }

  private static String alias(String input) {
    String value = input.trim();
    for (Map.Entry<String, String> e : BANGLA_ALIASES.entrySet())
      if (value.contains(e.getKey())) return e.getValue();
    return value;
  }

  private static String cleanupLine(String line) {
    if (line == null) return "";
    String upper = line.toUpperCase(Locale.ROOT);
    if (upper.contains("AM") || upper.contains("PM") || upper.contains("KB/S") || upper.contains("CHATGPT") || upper.contains("BIRYANI COOKING") || upper.contains("OPTIONAL:")) {
      return "";
    }
    if (line.matches("^\\s*\\d+\\s*(ml|g|kg|l)?\\s*$")) return "";
    line = line.replace('•', ' ').replace('✓', ' ').replace('✔', ' ').replace('–', '-').trim();
    line = line.replaceFirst("^\\s*\\d+[.)\\-:]+\\s*", "");
    line = line.replaceFirst("^[\\-–—*□▪◦]+\\s*", "");
    return line.replaceAll("\\s+", " ").trim();
  }

  private static String normalize(String value) {
    String n = Normalizer.normalize(alias(value), Normalizer.Form.NFKD).toLowerCase(Locale.ROOT);
    n = n.replace('&', ' ');
    n = n.replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    return n.replaceAll("\\s+", " ");
  }

  private static String banglaDigits(String value) {
    String from = "০১২৩৪৫৬৭৮৯";
    String to = "0123456789";
    StringBuilder b = new StringBuilder(value.length());
    for (int i = 0; i < value.length(); i++) {
      char ch = value.charAt(i);
      int p = from.indexOf(ch);
      b.append(p >= 0 ? to.charAt(p) : ch);
    }
    return b.toString();
  }
}
