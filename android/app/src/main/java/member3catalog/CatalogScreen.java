/*
 * @author Member 3
 */
package member3catalog;

import static member5core.Ui.*;

import android.app.AlertDialog;
import android.content.Context;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import java.util.*;
import org.json.JSONObject;

/**
 * Compact live catalog with complete three-column cards and explicit collection filters.
 */
public final class CatalogScreen {
  public static View build(ScreenHost h, String category, String query, String filter) {
    return new Page(h, category == null ? "" : category,
        query == null ? "" : query, filter == null ? "" : filter).root;
  }

  private static final class Page {
    final ScreenHost h;
    final Context c;
    final String category, baseFilter;
    private static final java.util.concurrent.ExecutorService worker =
        java.util.concurrent.Executors.newSingleThreadExecutor();
    final LinearLayout root, list;
    boolean loading;
    final List<JSONObject> products;
    final String searchTerm;
    String sub = "", sort = "Featured", brand = "";
    double minimum = 0, maximum = Double.MAX_VALUE;
    int shown = 12;

    Page(ScreenHost host, String category, String query, String filter) {
      h = host;
      c = h.activity();
      this.category = category;
      baseFilter = filter;
      root = column(c);
      JSONObject snapshot = h.data();
      // Unknown home: collections deliberately remain empty instead of exposing the whole catalog.
      final boolean homeCollection = HomeMerchandising.isCollection(filter);
      List<JSONObject> rawProducts = homeCollection
          ? HomeMerchandising.collection(snapshot, filter)
          : filter.equals("buy-again")
              ? HomeContent.buyAgain(snapshot, Integer.MAX_VALUE) : HomeContent.activeProducts(snapshot);

      CategoriesScreen.Dept dept = null;
      for (CategoriesScreen.Dept d : CategoriesScreen.DEPTS) {
          if (d.categoryId.equals(category)) { dept = d; break; }
      }
      
      String name =
          homeCollection
              ? Lang.tr(c, HomeMerchandising.title(filter), HomeMerchandising.titleBn(filter))
              : dept != null
              ? Lang.tr(c, dept.title, dept.title)
              : filter.equals("buy-again")
                  ? Lang.tr(c, "Buy again", "আবার কিনুন")
              : filter.equals("wishlist")
                  ? "Saved Favourites"
                  : filter.equals("unilever")
                      ? "Unilever"
                      : filter.equals("women")
                          ? "For Women"
                          : filter.equals("offers") || filter.equals("big-sale")
                              ? "Today's Offers"
                              : filter.equals("all-brands")
                                  ? "All Brands"
                                  : "Everyday Essentials";

      // Home collections return through the real navigation history, including after a search.
      LinearLayout topRow = row(c);
      TextView back = text(c, homeCollection
          ? Lang.tr(c, "← Back", "← ফিরে যান")
          : Lang.tr(c, "← Categories", "← ক্যাটাগরি"), 13, true, FOREST);
      back.setPadding(dp(c, 10), dp(c, 6), dp(c, 12), dp(c, 6));
      back.setMinHeight(dp(c, 48)); back.setGravity(Gravity.CENTER);
      back.setBackground(outlined(c, SURFACE_SOLID, LINE, 14));
      attachPressScale(back);
      back.setOnClickListener(v -> {
        if (homeCollection) h.activity().onBackPressed();
        else h.navigate("Categories");
      });
      topRow.addView(back);

      TextView pageTitle = text(c, "  " + name, 20, true, INK);
      topRow.addView(pageTitle, new LinearLayout.LayoutParams(0, -2, 1));
      add(root, topRow);

      gap(root, 10);

      // Unified Frosted Search + Filter Bar
      LinearLayout searchRow = row(c);
      searchRow.setBackground(outlined(c, SURFACE_SOLID, LINE, 16));
      searchRow.setElevation(0);
      searchRow.setPadding(dp(c, 6), dp(c, 4), dp(c, 6), dp(c, 4));

      EditText q = new EditText(c);
      q.setHint(Lang.tr(c, "Search in " + name + "…", name + " এ খুঁজুন..."));
      q.setText(query);
      q.setTextSize(13);
      q.setTextColor(INK);
      q.setHintTextColor(MUTED);
      q.setBackground(null);
      q.setSingleLine(true);
      q.setPadding(dp(c, 10), dp(c, 8), dp(c, 8), dp(c, 8));
      q.setTag("catalog_search");
      q.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
      q.setOnEditorActionListener(
          (v, action, event) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
              h.browse(category, q.getText().toString(), baseFilter);
              return true;
            }
            return false;
          });
      searchRow.addView(q, new LinearLayout.LayoutParams(0, dp(c, 48), 1));

      Button goBtn = button(c, "Search", () -> h.browse(category, q.getText().toString(), baseFilter));
      goBtn.setTextSize(12);
      goBtn.setMinHeight(dp(c, 48));
      searchRow.addView(goBtn, new LinearLayout.LayoutParams(-2, dp(c, 48)));
      add(root, searchRow);

      // Use the backend's complete category tree, including new and future subcategories.
      final List<String[]> options = new ArrayList<>();
      for (JSONObject cat : Json.list(snapshot, "categories")) {
          if (!category.isEmpty() && category.equals(cat.optString("parent_id")))
              options.add(new String[]{cat.optString("name"), cat.optString("id")});
      }
      if (options.isEmpty() && dept != null && dept.options != null)
          Collections.addAll(options, dept.options);
      if (!query.isEmpty()) {
          for (String[] opt : options) {
              if (opt[1].equals(query)) {
                  sub = opt[1];
                  query = "";
                  q.setText("");
                  break;
              }
          }
      }
      // Slim Horizontal Subcategory Pills (no giant wasted banner!)
      if (!options.isEmpty()) {
          gap(root, 10);
          HorizontalScrollView scroll = new HorizontalScrollView(c);
          scroll.setHorizontalScrollBarEnabled(false);
          LinearLayout subsRow = row(c);
          List<TextView> pillViews = new ArrayList<>();

          TextView allPill = text(c, Lang.tr(c, "All", "সব"), 12, true, sub.isEmpty() ? WHITE : INK);
          allPill.setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
          allPill.setBackground(sub.isEmpty() ? round(c, FOREST, 18) : outlined(c, SURFACE_SOLID, LINE, 18));
          attachPressScale(allPill);
          LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-2, -2);
          alp.rightMargin = dp(c, 8);
          subsRow.addView(allPill, alp);
          pillViews.add(allPill);

          for (String[] opt : options) {
            final String optLabel = opt[0];
            final String optQuery = opt[1];
            boolean active = sub.equals(optQuery);
            TextView chip = text(c, Lang.tr(c, optLabel, optLabel), 12, true, active ? WHITE : INK);
            chip.setPadding(dp(c, 13), dp(c, 7), dp(c, 13), dp(c, 7));
            chip.setBackground(active ? round(c, FOREST, 18) : outlined(c, SURFACE_SOLID, LINE, 18));
            attachPressScale(chip);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-2, -2);
            cp.rightMargin = dp(c, 8);
            pillViews.add(chip);

            chip.setOnClickListener(
                v -> {
                  sub = sub.equals(optQuery) ? "" : optQuery;
                  shown = 12;
                  
                  // Update styles manually
                  boolean anyActive = !sub.isEmpty();
                  pillViews.get(0).setTextColor(anyActive ? INK : WHITE);
                  pillViews.get(0).setBackground(anyActive ? outlined(c, SURFACE_SOLID, LINE, 18) : round(c, FOREST, 18));
                  for (int i = 0; i < options.size(); i++) {
                      boolean a = sub.equals(options.get(i)[1]);
                      TextView tv = pillViews.get(i + 1);
                      tv.setTextColor(a ? WHITE : INK);
                      tv.setBackground(a ? round(c, FOREST, 18) : outlined(c, SURFACE_SOLID, LINE, 18));
                  }
                  
                  render();
                });
            subsRow.addView(chip, cp);
          }

          allPill.setOnClickListener(
              v -> {
                sub = "";
                shown = 12;
                
                pillViews.get(0).setTextColor(WHITE);
                pillViews.get(0).setBackground(round(c, FOREST, 18));
                for (int i = 0; i < options.size(); i++) {
                    TextView tv = pillViews.get(i + 1);
                    tv.setTextColor(INK);
                    tv.setBackground(outlined(c, SURFACE_SOLID, LINE, 18));
                }
                
                render();
              });

          scroll.addView(subsRow);
          add(root, scroll);
      }

      // Filter & Sort compact row
      gap(root, 10);
      LinearLayout controls = row(c);
      TextView filterBtn = text(c, "⚙ Filter Price", 12, true, INK);
      filterBtn.setPadding(dp(c, 12), dp(c, 9), dp(c, 12), dp(c, 9));
      filterBtn.setBackground(outlined(c, SURFACE_SOLID, LINE, 14));
      attachPressScale(filterBtn);
      filterBtn.setOnClickListener(v -> filter());
      LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-2, -2);
      flp.rightMargin = dp(c, 8);
      controls.addView(filterBtn, flp);

      Spinner sorter = new Spinner(c);
      sorter.setAdapter(
          new ArrayAdapter<>(
              c,
              android.R.layout.simple_spinner_dropdown_item,
              new String[] {
                "Featured", "Price: low to high", "Price: high to low", "Newest", "Best selling"
              }));
      sorter.setBackground(outlined(c, SURFACE_SOLID, LINE, 14));
      controls.addView(sorter, new LinearLayout.LayoutParams(0, dp(c, 40), 1));
      add(root, controls);

      // Filter products
      searchTerm = query.trim();
      products = new ArrayList<>(rawProducts);
      products.removeIf(
          p -> !p.optBoolean("active", true)
                  || (!category.isEmpty() && !p.optString("category").equals(category))
                  || ((filter.equals("offers") || filter.equals("big-sale"))
                      && !HomeContent.isDeal(p))
                  || (filter.equals("unilever")
                      && !p.optString("brand").equalsIgnoreCase("Unilever"))
                  || (filter.equals("women") && !p.optString("subcategory").equals("fashion-women"))
                  || (filter.equals("wishlist") && !ProductCards.favorite(h, p.optLong("id"))));

      list = column(c);
      if (searchTerm.isEmpty()) {
        finishResults(sorter);
        return;
      }

      loading = true;
      TextView status = text(c, Lang.tr(c, "Searching…", "খোঁজা হচ্ছে…"), 14, false, MUTED);
      add(root, status);
      // Keep a separate result list until the main thread can publish the whole search.
      root.post(() -> {
        if (!root.isAttachedToWindow()) return;
        java.util.concurrent.Future<?> job = worker.submit(() -> {
          List<JSONObject> matches = new ArrayList<>();
          Map<JSONObject,Integer> ranks = new IdentityHashMap<>();
          try {
            for (JSONObject product : products) {
              if (Thread.currentThread().isInterrupted()) return;
              int rank = score(product);
              if (rank >= 0) {
                matches.add(product);
                ranks.put(product, rank);
              }
            }
            matches.sort((a, b) -> Integer.compare(ranks.get(b), ranks.get(a)));
          } catch (RuntimeException error) {
            android.util.Log.e("Catalog", "Search failed", error);
            h.activity().runOnUiThread(() -> {
              if (root.isAttachedToWindow())
                status.setText(Lang.tr(c, "Search failed. Try again.", "আবার খুঁজুন।"));
            });
            return;
          }
          if (Thread.currentThread().isInterrupted()) return;
          h.activity().runOnUiThread(() -> {
            if (!root.isAttachedToWindow()) return;
            products.clear();
            products.addAll(matches);
            root.removeView(status);
            loading = false;
            finishResults(sorter);
          });
        });
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
          public void onViewAttachedToWindow(View view) {}
          public void onViewDetachedFromWindow(View view) { job.cancel(true); }
        });
      });
    }

    void finishResults(Spinner sorter) {
      String filter = baseFilter;
      if (filter.equals("all-brands")) {
        Set<String> brands = new TreeSet<>();
        brands.add("All brands");
        for (JSONObject p : products) if (!p.optString("brand").trim().isEmpty()) brands.add(p.optString("brand").trim());
        Spinner choice = select(root, "Choose a brand", brands.toArray(new String[0]));
        choice.setOnItemSelectedListener(
            new AdapterView.OnItemSelectedListener() {
              public void onNothingSelected(AdapterView<?> p) {}
              public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                brand = choice.getSelectedItem().toString();
                if (list != null) render();
              }
            });
      }

      // Dynamic Brand Filter Chips (lets shoppers pick Fresh, Rupchanda, Teer, Radhuni, ACI Pure, etc.)
      if (!products.isEmpty()) {
        Set<String> brandSet = new LinkedHashSet<>();
        for (JSONObject p : products) {
          String b = p.optString("brand").trim();
          if (!b.isEmpty()) brandSet.add(b);
        }
        if (brandSet.size() > 1) {
          gap(root, 8);
          HorizontalScrollView bScroll = new HorizontalScrollView(c);
          bScroll.setHorizontalScrollBarEnabled(false);
          LinearLayout bRow = row(c);
          List<TextView> bPills = new ArrayList<>();
          List<String> bNames = new ArrayList<>();
          bNames.add("All brands");
          bNames.addAll(brandSet);
          for (int bi = 0; bi < bNames.size(); bi++) {
            final String bName = bNames.get(bi);
            boolean active = (bi == 0 && brand.isEmpty()) || bName.equals(brand);
            TextView bp = text(c, bi == 0 ? Lang.tr(c, "All Brands", "সব ব্র্যান্ড") : bName, 11.5f, true, active ? WHITE : INK);
            bp.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
            bp.setBackground(active ? round(c, FOREST, 16) : outlined(c, SURFACE_SOLID, LINE, 16));
            attachPressScale(bp);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.rightMargin = dp(c, 6);
            bPills.add(bp);
            final int fIdx = bi;
            bp.setOnClickListener(v -> {
              brand = fIdx == 0 ? "" : bName;
              shown = 12;
              for (int k = 0; k < bPills.size(); k++) {
                boolean on = (k == 0 && brand.isEmpty()) || bNames.get(k).equals(brand);
                bPills.get(k).setTextColor(on ? WHITE : INK);
                bPills.get(k).setBackground(on ? round(c, FOREST, 16) : outlined(c, SURFACE_SOLID, LINE, 16));
              }
              render();
            });
            bRow.addView(bp, blp);
          }
          bScroll.addView(bRow);
          add(root, bScroll);
        }
      }


      gap(root, 10);
      add(root, list);
      sort = sorter.getSelectedItem().toString();
      sorter.setOnItemSelectedListener(
          new AdapterView.OnItemSelectedListener() {
            public void onNothingSelected(AdapterView<?> p) {}
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
              if (sort.equals(sorter.getSelectedItem().toString())) return;
              sort = sorter.getSelectedItem().toString();
              shown = 12;
              render();
            }
          });
      render();
    }

    int score(JSONObject p) {
      return ProductSearch.score(searchTerm, p.optString("name"), p.optString("product_name"),
          p.optString("nameBn"), p.optString("brand"), p.optString("unit"),
          p.optString("category"), p.optString("subcategory"));
    }

    void render() {
      if (loading) return;
      list.removeAllViews();
      List<JSONObject> ps = new ArrayList<>(products);
      ps.removeIf(
          p ->
              (!sub.isEmpty() && !sub.equals(p.optString("subcategory")))
                  || (!brand.isEmpty()
                      && !brand.equals("All brands")
                      && !brand.equals(p.optString("brand")))
                  || p.optDouble("price") < minimum
                  || p.optDouble("price") > maximum);
      if (sort.startsWith("Price")) ps.sort(Comparator.comparingDouble(p -> p.optDouble("price")));
      if (sort.equals("Price: high to low")) Collections.reverse(ps);
      if (sort.equals("Newest"))
        ps.sort((a, b) -> b.optString("created_at").compareTo(a.optString("created_at")));
      if (sort.equals("Best selling"))
        ps.sort((a, b) -> Integer.compare(b.optInt("sales"), a.optInt("sales")));
      add(
          list,
          text(
              c,
              Lang.tr(c, ps.size() + " products", ps.size() + " টি পণ্য")
                  + (!sub.isEmpty() ? " · " + sub.replace('_', ' ') : "")
                  + (!brand.isEmpty() && !brand.equals("All brands") ? " · " + brand : ""),
              12,
              false,
              MUTED));
      gap(list, 8);
      if (ps.isEmpty()) {
        add(
            list,
            text(
                c, Lang.tr(c, "No products found. Try another search or clear filters.", "কোনো পণ্য পাওয়া যায়নি। অন্য নামে খুঁজুন বা ফিল্টার সরান।"), 14, false, MUTED));
        add(
            list,
            link(
                c,
                "Clear filters",
                () -> {
                  sub = "";
                  brand = "";
                  minimum = 0;
                  maximum = Double.MAX_VALUE;
                  h.browse(category, "", baseFilter);
                }));
      } else ProductCards.grid(h, list, ps.subList(0, Math.min(shown, ps.size())));
      if (shown < ps.size())
        add(
            list,
            button(
                c,
                "Show more",
                () -> {
                  shown += 12;
                  render();
                }));
    }

    void filter() {
      LinearLayout form = card(c);
      EditText min =
          input(form, "Minimum price (BDT)", minimum == 0 ? "" : String.valueOf(minimum));
      EditText max =
          input(
              form,
              "Maximum price (BDT)",
              maximum == Double.MAX_VALUE ? "" : String.valueOf(maximum));
      min.setInputType(8194);
      max.setInputType(8194);
      AlertDialog d =
          new AlertDialog.Builder(c)
              .setTitle("Price range")
              .setView(form)
              .setNegativeButton("Cancel", null)
              .setNeutralButton(
                  "Clear",
                  (x, y) -> {
                    minimum = 0;
                    maximum = Double.MAX_VALUE;
                    render();
                  })
              .setPositiveButton("Apply", null)
              .create();
      d.setOnShowListener(
          x ->
              d.getButton(-1)
                  .setOnClickListener(
                      v -> {
                        try {
                          double
                              low =
                                  min.getText().toString().isEmpty()
                                      ? 0
                                      : Double.parseDouble(min.getText().toString()),
                              high =
                                  max.getText().toString().isEmpty()
                                      ? Double.MAX_VALUE
                                      : Double.parseDouble(max.getText().toString());
                          if (low < 0 || high < low) throw new IllegalArgumentException();
                          minimum = low;
                          maximum = high;
                          shown = 12;
                          render();
                          d.dismiss();
                        } catch (Exception e) {
                          h.toast("Enter a valid price range.");
                        }
                      }));
      d.show();
    }
  }
}
