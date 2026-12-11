/*
 * @author Member 3
 */
package member3catalog;

import static member5core.Ui.*;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import bd.edu.smartstore.R;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreImage;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Industrial-Grade CategoriesScreen:
 * - Left rail department tiles use WRAP_CONTENT height with 58dp image, 5dp gap, and 5dp/7dp padding (zero empty white space).
 * - Right panel features 2x2 pastel cards (112-134dp height), 8dp vertical gaps, and Popular in <Dept> anchored cleanly with 100dp bottom padding.
 */
public final class CategoriesScreen {
  private static int selectedIndex = 0;

  private CategoriesScreen() {}

  public static final class Dept {
    public final String title;
    public final int photoRes;
    public final String categoryId;
    public final String defaultQuery;
    public final String[][] options;
    public final int[] optionPhotos;

    Dept(
        String title,
        int photoRes,
        String categoryId,
        String defaultQuery,
        String[][] options,
        int[] optionPhotos) {
      this.title = title;
      this.photoRes = photoRes;
      this.categoryId = categoryId;
      this.defaultQuery = defaultQuery;
      this.options = options;
      this.optionPhotos = optionPhotos;
    }
  }

  public static final Dept[] DEPTS = {
    new Dept(
        "Fresh Food",
        R.drawable.cat_food,
        "food",
        "",
        new String[][] {
          {"Fruits", "fruit"},
          {"Vegetables", "vegetable"},
          {"Rice & Dal", "rice"},
          {"Dairy & Eggs", "milk"}
        },
        new int[] {
          R.drawable.sub_fruits,
          R.drawable.sub_vegetables,
          R.drawable.sub_rice_dal,
          R.drawable.sub_dairy_eggs
        }),
    new Dept(
        "Fish & Meat",
        R.drawable.cat_fish,
        "fish_meat",
        "",
        new String[][] {
          {"River Fish", "fish"},
          {"Sea Fish", "sea_fish"},
          {"Chicken", "chicken"},
          {"Beef & Mutton", "meat"}
        },
        new int[] {
          R.drawable.cat_fish,
          R.drawable.cat_fish,
          R.drawable.cat_fish,
          R.drawable.cat_fish
        }),
    new Dept(
        "Spices & Oil",
        R.drawable.cat_spices,
        "spices_oil",
        "",
        new String[][] {
          {"Whole Spices", "spice"},
          {"Masala Mix", "masala"},
          {"Cooking Oil", "oil"},
          {"Ghee & Salt", "salt"}
        },
        new int[] {
          R.drawable.cat_spices,
          R.drawable.cat_spices,
          R.drawable.cat_spices,
          R.drawable.cat_spices
        }),
    new Dept(
        "Snacks & Drinks",
        R.drawable.cat_snacks,
        "snacks",
        "",
        new String[][] {
          {"Chips & Nuts", "snack"},
          {"Chocolates", "chocolate"},
          {"Juices", "juice"},
          {"Tea & Coffee", "tea"}
        },
        new int[] {
          R.drawable.cat_snacks,
          R.drawable.cat_snacks,
          R.drawable.cat_snacks,
          R.drawable.cat_snacks
        }),
    new Dept(
        "Toys & Kids",
        R.drawable.cat_toys,
        "toys",
        "",
        new String[][] {
          {"Learning Toys", "toy"},
          {"Soft Toys", "toy"},
          {"Board Games", "game"},
          {"School Items", "stationery"}
        },
        new int[] {
          R.drawable.cat_toys,
          R.drawable.cat_toys,
          R.drawable.cat_toys,
          R.drawable.cat_toys
        }),
    new Dept(
        "Baby Care",
        R.drawable.cat_baby,
        "baby",
        "",
        new String[][] {
          {"Baby Food", "baby"},
          {"Baby Milk", "milk"},
          {"Diapers", "diaper"},
          {"Bath & Lotion", "bath"}
        },
        new int[] {
          R.drawable.cat_baby,
          R.drawable.cat_baby,
          R.drawable.cat_baby,
          R.drawable.cat_baby
        }),
    new Dept(
        "Cleaning",
        R.drawable.cat_cleaning,
        "cleaning",
        "",
        new String[][] {
          {"Detergents", "laundry"},
          {"Dishwash", "dish"},
          {"Surface Clean", "clean"},
          {"Home Care", "accessories"}
        },
        new int[] {
          R.drawable.cat_cleaning,
          R.drawable.cat_cleaning,
          R.drawable.cat_cleaning,
          R.drawable.cat_cleaning
        }),
    new Dept(
        "Kitchen",
        R.drawable.cat_kitchen,
        "kitchen",
        "",
        new String[][] {
          {"Pots & Pans", "kitchenware"},
          {"Storage Jars", "storage"},
          {"Home Items", "home"},
          {"Cutlery", "kitchen"}
        },
        new int[] {
          R.drawable.cat_kitchen,
          R.drawable.cat_kitchen,
          R.drawable.cat_kitchen,
          R.drawable.cat_kitchen
        }),
    new Dept(
        "Beauty & Care",
        R.drawable.cat_beauty,
        "beauty",
        "",
        new String[][] {
          {"Skincare", "skin"},
          {"Hair Care", "hair"},
          {"Oral Care", "oral"},
          {"Personal Care", "beauty"}
        },
        new int[] {
          R.drawable.cat_beauty,
          R.drawable.cat_beauty,
          R.drawable.cat_beauty,
          R.drawable.cat_beauty
        }),
    new Dept(
        "Pet Care",
        R.drawable.cat_pet,
        "pets",
        "",
        new String[][] {
          {"Cat Food", "cat"},
          {"Dog Food", "dog"},
          {"Pet Treats", "pet"},
          {"Accessories", "accessories"}
        },
        new int[] {
          R.drawable.cat_pet,
          R.drawable.cat_pet,
          R.drawable.cat_pet,
          R.drawable.cat_pet
        }),
    new Dept(
        "Stationery",
        R.drawable.cat_stationery,
        "stationery",
        "",
        new String[][] {
          {"Notebooks", "notebook"},
          {"Pens & Art", "pen"},
          {"Tech Cables", "cable"},
          {"Office Supplies", "office"}
        },
        new int[] {
          R.drawable.cat_stationery,
          R.drawable.cat_stationery,
          R.drawable.cat_stationery,
          R.drawable.cat_stationery
        })
  };

  private static final int[] LIGHT_SUB_TINTS = {
    0xFFFFECE5, // soft peach
    0xFFE5F6EC, // soft mint
    0xFFFFF4D6, // soft warm cream
    0xFFE8F1FF  // soft sky blue
  };

  private static final int[] DARK_SUB_TINTS = {
    0xFF20342C, 0xFF1B3028, 0xFF22332B, 0xFF192D26
  };

  @android.annotation.SuppressLint("ClickableViewAccessibility")
  public static View build(ScreenHost h) {
    Context c = h.activity();
    LinearLayout root = column(c);
    root.setClipChildren(false);
    root.setClipToPadding(false);

    List<JSONObject> allProducts = Json.list(h.data(), "products");
    allProducts.removeIf(p -> !p.optBoolean("active", true));

    int screenW = c.getResources().getDisplayMetrics().widthPixels;
    int screenH = c.getResources().getDisplayMetrics().heightPixels;
    int availH = Math.max(dp(c, 420), screenH - dp(c, 215));
    int leftRailW = Math.round(screenW * 0.28f);
    int rightPanelW = screenW - dp(c, 16) - leftRailW - dp(c, 10);
    int subCardW = (rightPanelW - dp(c, 10)) / 2;
    int subCardH = Math.max(dp(c, 112), Math.min(dp(c, 134), Math.round(screenH * 0.14f)));

    // 1. Title
    add(root, text(c, Lang.tr(c, "Categories", "ক্যাটাগরি"), 26, true, INK));
    gap(root, 8);

    // 2. Translucent Frosted Search Pill
    LinearLayout search = row(c);
    GradientDrawable searchBg = round(c, isDark() ? SURFACE : 0xC8FFFFFF, 22);
    searchBg.setStroke(dp(c, 1.5f), isDark() ? LINE : 0xF0FFFFFF);
    search.setBackground(searchBg);
    search.setElevation(dp(c, 2));
    search.setPadding(dp(c, 14), dp(c, 2), dp(c, 14), dp(c, 2));

    search.addView(text(c, "🔍", 14, false, MUTED));
    EditText q = new EditText(c);
    q.setHint(Lang.tr(c, "Search aisles or items…", "পণ্য বা ক্যাটাগরি খুঁজুন…"));
    q.setTextSize(14);
    q.setTextColor(INK);
    q.setHintTextColor(MUTED);
    q.setBackground(null);
    q.setSingleLine(true);
    q.setPadding(dp(c, 10), dp(c, 8), dp(c, 8), dp(c, 8));
    q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    q.setOnEditorActionListener(
        (v, action, event) -> {
          if (action == EditorInfo.IME_ACTION_SEARCH) {
            h.browse("", q.getText().toString().trim(), "");
            return true;
          }
          return false;
        });
    search.addView(q, new LinearLayout.LayoutParams(0, dp(c, 40), 1));
    add(root, search);

    gap(root, 8);

    // 3. Slim Emerald Top Fresh Deals Banner (~68dp tall)
    root.addView(buildDealsBanner(h), new LinearLayout.LayoutParams(-1, dp(c, 68)));

    gap(root, 8);

    // 4. Split Layout: 28% Left Rail + Wider Right Panel spanning full viewport height
    LinearLayout split = row(c);
    split.setGravity(Gravity.TOP);
    split.setClipChildren(false);
    split.setClipToPadding(false);
    
    LinearLayout.LayoutParams splitLp = new LinearLayout.LayoutParams(-1, availH);
    split.setLayoutParams(splitLp);

    LinearLayout railShell = column(c);
    GradientDrawable railBg = new GradientDrawable();
    railBg.setColor(isDark() ? SURFACE : 0xFFEFF4F1);
    float cr = dp(c, 18);
    railBg.setCornerRadii(new float[] {0, 0, cr, cr, cr, cr, 0, 0});
    railBg.setStroke(dp(c, 1.0f), LINE);
    railShell.setBackground(railBg);
    railShell.setPadding(dp(c, 8), dp(c, 7), dp(c, 5), dp(c, 7));

    ScrollView railScroll = new ScrollView(c);
    railScroll.setVerticalScrollBarEnabled(true);
    railScroll.setNestedScrollingEnabled(true);
    railScroll.setClipToPadding(false);
    railScroll.setOnTouchListener(
        (v, event) -> {
          if (v.getParent() != null) {
            v.getParent().requestDisallowInterceptTouchEvent(true);
          }
          return false;
        });

    LinearLayout railList = column(c);
    railList.setPadding(0, 0, 0, dp(c, 110));
    int tileGap = dp(c, 6);

    FrameLayout rightHolder = new FrameLayout(c);
    rightHolder.setClipChildren(false);
    rightHolder.setClipToPadding(false);

    List<LinearLayout> railTiles = new ArrayList<>();
    for (int i = 0; i < DEPTS.length; i++) {
      final int idx = i;
      Dept dept = DEPTS[i];
      LinearLayout tile = buildRailTile(c, dept, idx == selectedIndex);
      railTiles.add(tile);

      tile.setOnClickListener(
          v -> {
            if (selectedIndex == idx) return;
            selectedIndex = idx;
            for (int j = 0; j < railTiles.size(); j++) {
              styleRailTile(c, railTiles.get(j), DEPTS[j], j == selectedIndex);
            }
            tile.setScaleX(0.92f);
            tile.setScaleY(0.92f);
            tile.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(200)
                .setInterpolator(new OvershootInterpolator(1.8f))
                .start();

            rightHolder
                .animate()
                .alpha(0.22f)
                .translationY(dp(c, 6))
                .setDuration(90)
                .withEndAction(
                    () -> {
                      renderRightGrid(
                          h,
                          rightHolder,
                          DEPTS[selectedIndex],
                          allProducts,
                          subCardH,
                          availH);
                      rightHolder.setTranslationY(dp(c, 12));
                      rightHolder.setScaleX(0.98f);
                      rightHolder.setScaleY(0.98f);
                      rightHolder
                          .animate()
                          .alpha(1f)
                          .translationY(0f)
                          .scaleX(1f)
                          .scaleY(1f)
                          .setDuration(190)
                          .setInterpolator(new DecelerateInterpolator(1.6f))
                          .start();
                    })
                .start();
          });

      LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(-1, -2); // WRAP_CONTENT height
      if (i < DEPTS.length - 1) tlp.bottomMargin = tileGap;
      railList.addView(tile, tlp);
    }

    railScroll.addView(railList);
    railShell.addView(railScroll, new LinearLayout.LayoutParams(-1, -1));

    LinearLayout.LayoutParams leftLp = new LinearLayout.LayoutParams(leftRailW, availH);
    leftLp.leftMargin = -dp(c, 8);
    leftLp.rightMargin = dp(c, 10);
    split.addView(railShell, leftLp);

    LinearLayout.LayoutParams rightLp = new LinearLayout.LayoutParams(0, availH, 1f);
    rightLp.rightMargin = -dp(c, 8);
    split.addView(rightHolder, rightLp);

    renderRightGrid(
        h, rightHolder, DEPTS[selectedIndex], allProducts, subCardH, availH);
    add(root, split);
    return root;
  }

  private static View buildDealsBanner(ScreenHost h) {
    Context c = h.activity();
    LinearLayout banner = row(c);
    GradientDrawable bg =
        new GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            isDark()
                ? new int[] {0xFF195E42, 0xFF124530}
                : new int[] {0xFF218C61, 0xFF186B49});
    bg.setCornerRadius(dp(c, 18));
    bg.setStroke(dp(c, 1f), isDark() ? 0xFF2FA373 : 0x55FFFFFF);
    banner.setBackground(bg);
    banner.setElevation(dp(c, 4));
    banner.setPadding(dp(c, 14), dp(c, 10), dp(c, 10), dp(c, 10));
    banner.setGravity(Gravity.CENTER_VERTICAL);
    attachPressScale(banner);

    LinearLayout copy = column(c);
    TextView line1 = text(c, Lang.tr(c, "🔥 Today's Fresh Deals", "🔥 আজকের সেরা ডিল"), 13.5f, true, WHITE);
    line1.setSingleLine(true);
    add(copy, line1);
    gap(copy, 3);
    TextView line2 = text(c, Lang.tr(c, "Up to 20% Off — View All ›", "২০% পর্যন্ত ছাড় — সব দেখুন ›"), 11.5f, false, 0xFFE6FBF2);
    line2.setSingleLine(true);
    add(copy, line2);
    banner.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));

    banner.addView(bannerThumb(c, R.drawable.cat_food), bannerThumbLp(c, true));
    banner.addView(bannerThumb(c, R.drawable.cat_spices), bannerThumbLp(c, false));

    banner.setOnClickListener(v -> h.browse("", "", "offers"));
    return banner;
  }

  private static FrameLayout bannerThumb(Context c, int resId) {
    FrameLayout frame = new FrameLayout(c);
    frame.setBackground(round(c, WHITE, 10));
    frame.setPadding(dp(c, 2), dp(c, 2), dp(c, 2), dp(c, 2));
    frame.addView(roundedPhoto(c, resId, 8), new FrameLayout.LayoutParams(-1, -1));
    return frame;
  }

  private static LinearLayout.LayoutParams bannerThumbLp(Context c, boolean first) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 44), dp(c, 44));
    if (first) lp.rightMargin = dp(c, 8);
    return lp;
  }

  private static LinearLayout buildRailTile(Context c, Dept dept, boolean active) {
    LinearLayout tile = column(c);
    tile.setGravity(Gravity.CENTER_HORIZONTAL);
    attachPressScale(tile);
    styleRailTile(c, tile, dept, active);
    return tile;
  }

  private static void styleRailTile(Context c, LinearLayout tile, Dept dept, boolean active) {
    tile.removeAllViews();
    tile.setPadding(dp(c, 5), dp(c, 5), dp(c, 5), dp(c, 7)); // 5dp padding, 7dp bottom padding
    if (active) {
      GradientDrawable bg = round(c, isDark() ? 0xFF1A382C : 0xFFE6F5EE, 14);
      bg.setStroke(dp(c, 1.5f), FOREST);
      tile.setBackground(bg);
      tile.setElevation(dp(c, 3));
    } else {
      GradientDrawable bg = round(c, SURFACE_SOLID, 14);
      bg.setStroke(dp(c, 1f), LINE);
      tile.setBackground(bg);
      tile.setElevation(dp(c, 1));
    }

    ImageView photo = roundedPhoto(c, dept.photoRes, 10); // 10dp rounded corners
    tile.addView(photo, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(c, 58))); // 58dp image height

    gap(tile, 5); // 5dp gap
    TextView label = text(c, dept.title, 10.5f, true, active ? FOREST : INK); // bold 10.5f
    label.setSingleLine(true);
    label.setGravity(Gravity.CENTER);
    label.setMaxLines(1);
    label.setEllipsize(TextUtils.TruncateAt.END);
    LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    lblLp.bottomMargin = dp(c, 0);
    tile.addView(label, lblLp);
  }

  private static void renderRightGrid(
      ScreenHost h,
      FrameLayout holder,
      Dept dept,
      List<JSONObject> allProducts,
      int subCardH,
      int targetHeight) {
    holder.removeAllViews();
    Context c = h.activity();

    LinearLayout panel = column(c);
    panel.setPadding(0, dp(c, 14), 0, dp(c, 100)); // 100dp bottom padding above bottom dock

    // Header: Department Title + Item Count Pill
    LinearLayout head = row(c);
    head.setGravity(Gravity.CENTER_VERTICAL);
    TextView title = text(c, dept.title, 19, true, INK);
    title.setSingleLine(true);
    title.setEllipsize(TextUtils.TruncateAt.END);
    head.addView(title, new LinearLayout.LayoutParams(0, -2, 1));

    int itemCount = countItems(allProducts, dept);
    TextView countBadge = text(c, itemCount + Lang.tr(c, " items", " টি পণ্য"), 10.5f, true, WHITE);
    countBadge.setPadding(dp(c, 9), dp(c, 4), dp(c, 9), dp(c, 4));
    countBadge.setBackground(round(c, FOREST, 14));
    head.addView(countBadge);
    panel.addView(head, new LinearLayout.LayoutParams(-1, dp(c, 30)));

    gap(panel, 8); // 8dp gap

    // Compact 2x2 Pastel-Tinted Subcategory Photo Grid
    Set<String> usedUrls = new HashSet<>();
    for (int r = 0; r < dept.options.length; r += 2) {
      LinearLayout rowCards = row(c);
      for (int col = r; col < Math.min(r + 2, dept.options.length); col++) {
        final String optLabel = dept.options[col][0];
        final String optQuery = dept.options[col][1];
        int tint =
            isDark()
                ? DARK_SUB_TINTS[col % DARK_SUB_TINTS.length]
                : LIGHT_SUB_TINTS[col % LIGHT_SUB_TINTS.length];

        LinearLayout subCard = column(c);
        GradientDrawable subBg = round(c, tint, 18);
        subBg.setStroke(dp(c, 1f), isDark() ? LINE : 0xFFDCE7E2);
        subCard.setBackground(subBg);
        subCard.setElevation(dp(c, 3));
        subCard.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        attachPressScale(subCard);

        if (dept.optionPhotos != null && col < dept.optionPhotos.length) {
          int resId = resolveSubPhoto(optQuery, dept.optionPhotos[col]);
          ImageView iv = roundedPhoto(c, resId, 12);
          subCard.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
        } else {
          JSONObject match = findDistinctSubMatch(allProducts, dept, optQuery, usedUrls);
          if (match != null) {
            usedUrls.add(match.optString("image_url"));
            StoreImage si =
                new StoreImage(c, match.optString("drawableKey", match.optString("icon", "basket")), match.optString("image_url"));
            subCard.addView(si, new LinearLayout.LayoutParams(-1, 0, 1f));
          } else {
            ImageView iv = roundedPhoto(c, dept.photoRes, 12);
            subCard.addView(iv, new LinearLayout.LayoutParams(-1, 0, 1f));
          }
        }

        gap(subCard, 4);
        TextView lbl = text(c, optLabel, 12f, true, INK);
        lbl.setSingleLine(true);
        lbl.setEllipsize(TextUtils.TruncateAt.END);
        add(subCard, lbl);

        subCard.setOnClickListener(v -> h.browse(dept.categoryId, optQuery, ""));

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, subCardH, 1);
        if (col == r) clp.rightMargin = dp(c, 5);
        else clp.leftMargin = dp(c, 5);
        rowCards.addView(subCard, clp);
      }
      LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, subCardH);
      if (r == 0) rlp.bottomMargin = dp(c, 8); // 8dp vertical gap between the 2 rows
      panel.addView(rowCards, rlp);
    }

    gap(panel, 8); // 8dp gap

    // Full-width Emerald CTA Button (40dp height)
    Button browseBtn =
        button(
            c,
            Lang.tr(c, "Browse ", "দেখুন ") + dept.title + "  ›",
            () -> h.browse(dept.categoryId, dept.defaultQuery, ""));
    browseBtn.setMinHeight(dp(c, 40));
    panel.addView(browseBtn, new LinearLayout.LayoutParams(-1, dp(c, 40)));

    gap(panel, 8); // 8dp gap

    // Quick Action Pills (Top Rated & Fast Reorder) (36dp height, 6dp gap)
    LinearLayout actionsRow = row(c);
    LinearLayout topRatedBtn =
        quickPill(c, "⭐", Lang.tr(c, "Top Rated", "টপ রেটেড"), () -> openTopRated(h, dept, allProducts));
    LinearLayout.LayoutParams ap1 = new LinearLayout.LayoutParams(0, dp(c, 36), 1);
    ap1.rightMargin = dp(c, 4);
    actionsRow.addView(topRatedBtn, ap1);

    LinearLayout reorderBtn =
        quickPill(c, "⚡", Lang.tr(c, "Fast Reorder", "দ্রুত রিঅর্ডার"), () -> runFastReorder(h, dept, allProducts));
    LinearLayout.LayoutParams ap2 = new LinearLayout.LayoutParams(0, dp(c, 36), 1);
    ap2.leftMargin = dp(c, 4);
    actionsRow.addView(reorderBtn, ap2);
    panel.addView(actionsRow, new LinearLayout.LayoutParams(-1, dp(c, 36)));

    // Popular in <Department> Horizontal Strip directly below Top Rated / Fast Reorder with 10dp top margin
    gap(panel, 10);

    TextView popTitle = text(c, Lang.tr(c, "Popular in " + dept.title, dept.title + " এ জনপ্রিয়"), 13f, true, INK);
    panel.addView(popTitle);
    gap(panel, 6);

    HorizontalScrollView popScroll = new HorizontalScrollView(c);
    popScroll.setHorizontalScrollBarEnabled(false);
    LinearLayout popRow = row(c);

    List<JSONObject> popProducts = new ArrayList<>();
    for (JSONObject p : allProducts) {
      if (dept.categoryId.equals(p.optString("category")) && p.optInt("stock", 0) > 0) {
        popProducts.add(p);
      }
    }
    popProducts.sort((a, b) -> Integer.compare(b.optInt("sales", 0), a.optInt("sales", 0)));
    if (popProducts.isEmpty()) popProducts = allProducts.subList(0, Math.min(6, allProducts.size()));

    int popCardW = Math.max(dp(c, 82), Math.min(dp(c, 96), Math.round((c.getResources().getDisplayMetrics().widthPixels * 0.69f - dp(c, 16)) / 3f)));

    for (int i = 0; i < Math.min(6, popProducts.size()); i++) {
      JSONObject p = popProducts.get(i);
      long id = p.optLong("id");
      double price = p.optDouble("price", 0);
      int qty = ProductCards.quantity(h, id);

      LinearLayout pCard = column(c);
      pCard.setBackground(outlined(c, SURFACE_SOLID, LINE, 14));
      pCard.setElevation(dp(c, 2));
      pCard.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
      attachPressScale(pCard);

      StoreImage pImg = new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url"));
      pImg.setBackground(round(c, 0xFFF4F8F6, 8));
      pImg.setClipToOutline(true);
      pCard.addView(pImg, new LinearLayout.LayoutParams(-1, dp(c, 50)));

      gap(pCard, 3);
      TextView pName = text(c, p.optString("name"), 10.5f, true, INK);
      pName.setSingleLine(true);
      pName.setEllipsize(TextUtils.TruncateAt.END);
      add(pCard, pName);

      gap(pCard, 3);
      LinearLayout pBottom = row(c);
      pBottom.addView(text(c, money(price), 11.5f, true, INK), new LinearLayout.LayoutParams(0, -2, 1));

      TextView plusBtn = text(c, "+", 11.5f, true, WHITE);
      plusBtn.setGravity(Gravity.CENTER);
      plusBtn.setBackground(round(c, FOREST, 11));
      plusBtn.setOnClickListener(v -> h.mutate("cart.set", Json.obj("product_id", id, "quantity", qty + 1)));
      pBottom.addView(plusBtn, new LinearLayout.LayoutParams(dp(c, 22), dp(c, 22)));

      add(pCard, pBottom);

      pCard.setOnClickListener(v -> h.showProduct(p));

      LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(popCardW, -2);
      if (i < Math.min(6, popProducts.size()) - 1) plp.rightMargin = dp(c, 6);
      popRow.addView(pCard, plp);
    }

    popScroll.addView(popRow);
    panel.addView(popScroll);

    holder.addView(panel, new FrameLayout.LayoutParams(-1, -2)); // WRAP_CONTENT height (no ScrollView / no spacer / no setFillViewport)
  }

  private static LinearLayout quickPill(
      Context c, String emoji, String labelText, Runnable action) {
    LinearLayout pill = row(c);
    GradientDrawable bg = round(c, isDark() ? SURFACE : 0xEBFFFFFF, 16);
    bg.setStroke(dp(c, 1f), isDark() ? LINE : 0xFFFFFFFF);
    pill.setBackground(bg);
    pill.setElevation(dp(c, 2));
    pill.setGravity(Gravity.CENTER);
    pill.setPadding(dp(c, 8), dp(c, 2), dp(c, 8), dp(c, 2));
    attachPressScale(pill);

    pill.addView(text(c, emoji, 14, true, 0xFFF59E0B));
    gap(pill, 4);
    TextView label = text(c, labelText, 12f, true, INK);
    label.setSingleLine(true);
    label.setEllipsize(TextUtils.TruncateAt.END);
    pill.addView(label);

    pill.setOnClickListener(v -> action.run());
    return pill;
  }

  private static void openTopRated(
      ScreenHost h, Dept dept, List<JSONObject> allProducts) {
    JSONObject best = null;
    double bestScore = -1;
    for (JSONObject p : allProducts) {
      if (!dept.categoryId.equals(p.optString("category"))) continue;
      if (p.optInt("stock", 0) <= 0) continue;
      if (!dept.defaultQuery.isEmpty()) {
        String hay =
            (p.optString("name") + " " + p.optString("subcategory")).toLowerCase(Locale.ROOT);
        if (!hay.contains(dept.defaultQuery.toLowerCase(Locale.ROOT))) continue;
      }
      double price = p.optDouble("price", 0);
      double compare = p.optDouble("compare_at", price);
      double score = Math.max(0, compare - price) + (p.optBoolean("featured", false) ? 25 : 0);
      if (score > bestScore) {
        bestScore = score;
        best = p;
      }
    }
    if (best != null && bestScore > 0) {
      h.toast("Top rated in " + dept.title + ": " + best.optString("name"));
    } else {
      h.toast("Showing top items in " + dept.title);
    }
    h.browse(dept.categoryId, dept.defaultQuery, "");
  }

  private static void runFastReorder(
      ScreenHost h, Dept dept, List<JSONObject> allProducts) {
    Map<String, JSONObject> byId = new HashMap<>();
    for (JSONObject p : allProducts) {
      if (p.optInt("stock", 0) > 0) byId.put(p.optString("id"), p);
    }

    List<JSONObject> candidates = new ArrayList<>();
    for (JSONObject order : Json.list(h.data(), "orders")) {
      JSONArray items = order.optJSONArray("items");
      if (items == null) continue;
      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.optJSONObject(i);
        if (item == null) continue;
        JSONObject prod = byId.get(item.optString("product_id"));
        if (prod != null
            && dept.categoryId.equals(prod.optString("category"))
            && !candidates.contains(prod)) {
          candidates.add(prod);
          if (candidates.size() >= 2) break;
        }
      }
      if (candidates.size() >= 2) break;
    }

    if (candidates.isEmpty()) {
      for (JSONObject p : allProducts) {
        if (!dept.categoryId.equals(p.optString("category")) || p.optInt("stock", 0) <= 0) continue;
        if (!dept.defaultQuery.isEmpty()) {
          String hay =
              (p.optString("name") + " " + p.optString("subcategory")).toLowerCase(Locale.ROOT);
          if (!hay.contains(dept.defaultQuery.toLowerCase(Locale.ROOT))) continue;
        }
        candidates.add(p);
        if (candidates.size() >= 2) break;
      }
    }

    List<JSONObject> batch = new ArrayList<>();
    for (JSONObject p : candidates) {
      long id = p.optLong("id");
      int stock = p.optInt("stock", 0);
      int current = Json.find(h.data(), "cart", "product_id", id).optInt("quantity");
      int next = Math.min(Math.min(99, stock), current + 1);
      if (next > current) {
        batch.add(Json.obj("product_id", id, "quantity", next));
      }
    }

    if (!batch.isEmpty()) {
      h.addManyToCart(
          batch,
          "Fast Reorder: Added " + batch.size() + " " + dept.title + " item(s) to Cart",
          "Cart");
    } else {
      h.toast("No available items to reorder in " + dept.title);
      h.browse(dept.categoryId, dept.defaultQuery, "");
    }
  }

  private static int resolveSubPhoto(String optQuery, int fallbackResId) {
    if ("oil".equals(optQuery)) return R.drawable.sub_cooking_oil;
    if ("masala".equals(optQuery)) return R.drawable.sub_masala_mix;
    if ("fish".equals(optQuery)) return R.drawable.sub_river_fish;
    if ("chicken".equals(optQuery) || "meat".equals(optQuery)) return R.drawable.sub_chicken_meat;
    return fallbackResId;
  }

  private static JSONObject findDistinctSubMatch(
      List<JSONObject> products, Dept dept, String optQuery, Set<String> usedUrls) {
    String q = optQuery.toLowerCase(Locale.ROOT);
    for (JSONObject p : products) {
      if (!dept.categoryId.equals(p.optString("category"))) continue;
      String img = p.optString("image_url");
      if (img.isEmpty() || usedUrls.contains(img)) continue;
      String hay = (p.optString("name") + " " + p.optString("subcategory")).toLowerCase(Locale.ROOT);
      if (hay.contains(q)) return p;
    }
    for (JSONObject p : products) {
      if (!dept.categoryId.equals(p.optString("category"))) continue;
      String img = p.optString("image_url");
      if (!img.isEmpty() && !usedUrls.contains(img)) return p;
    }
    return null;
  }

  private static ImageView roundedPhoto(Context c, int resId, int radiusDp) {
    ImageView iv = new ImageView(c);
    iv.setImageResource(resId);
    iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
    iv.setBackground(round(c, 0x00000000, radiusDp));
    iv.setClipToOutline(true);
    return iv;
  }

  private static int countItems(List<JSONObject> products, Dept dept) {
    int count = 0;
    for (JSONObject p : products) {
      if (dept.categoryId.equals(p.optString("category"))) count++;
    }
    return count > 0 ? count : 10;
  }
}
