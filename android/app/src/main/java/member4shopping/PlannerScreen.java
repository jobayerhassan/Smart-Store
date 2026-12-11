/*
 * @author Member 4
 */
package member4shopping;

import static member5core.Ui.*;

import android.app.Dialog;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import member1backend.Json;
import member5core.ArtView;
import member5core.StoreActivity;
import member5core.StoreImage;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/**  Dashboard Planner  live catalog, pantry and AI assistant. */
public final class PlannerScreen {
  private PlannerScreen() {}

  // Palette extracted from Categories screenshot
  private static final int SCREEN_BG = 0xfff4faf6;
  private static final int EMERALD_LIGHT = 0xff228b57;
  private static final int EMERALD_MID = 0xff197348;
  private static final int EMERALD_DARK = 0xff115836;
  private static final int MINT_SOFT = 0xffe7f6ec;
  private static final int MINT_STROKE = 0xffc6e8d4;
  private static final int SURFACE_SOFT = 0xfff3f8f5;
  private static final int BORDER_SOFT = 0xffdce8e1;

  record Need(String key, double amount, String unit) {}
  private record RecipeDef(String name, Need[] needs) {}
  private record PlanItem(JSONObject product, int quantity, String reason) {}

  private static Dialog activeSheet;

  private static final RecipeDef[] RECIPES = {
          new RecipeDef(
                  "Khichuri",
                  new Need[] {
                          new Need("rice", 125, "g"), new Need("lentils", 50, "g"),
                          new Need("potato", 50, "g"), new Need("onion", 25, "g"),
                          new Need("oil", 10, "ml"), new Need("salt", 2, "g")
                  }),
          new RecipeDef(
                  "Egg Fried Rice",
                  new Need[] {
                          new Need("rice", 100, "g"), new Need("egg", 1, "pc"),
                          new Need("carrot", 30, "g"), new Need("onion", 20, "g"),
                          new Need("oil", 10, "ml"), new Need("salt", 2, "g")
                  }),
          new RecipeDef(
                  "Chicken Roast",
                  new Need[] {
                          new Need("chicken", 250, "g"), new Need("onion", 50, "g"),
                          new Need("garlic", 10, "g"), new Need("ginger", 10, "g"),
                          new Need("yogurt", 30, "g"), new Need("oil", 15, "ml"),
                          new Need("salt", 3, "g"), new Need("spices", 5, "g")
                  }),
          new RecipeDef(
                  "Vegetable Curry",
                  new Need[] {
                          new Need("potato", 100, "g"), new Need("carrot", 60, "g"),
                          new Need("tomato", 50, "g"), new Need("onion", 30, "g"),
                          new Need("oil", 10, "ml"), new Need("salt", 2, "g")
                  }),
          new RecipeDef(
                  "Egg & Toast",
                  new Need[] {
                          new Need("egg", 2, "pc"), new Need("bread", 2, "pc"),
                          new Need("milk", 150, "ml")
                  })
  };

  public static View build(StoreActivity a) {
    LinearLayout p = column(a);
    p.setBackgroundColor(SCREEN_BG);
    title(p, "Planner", "Plan smart. Spend less. Live better.");

    // 1. Hero Gradient Banner
    View hero = heroBanner(a);
    add(p, hero);
    animateEntrance(hero, 0);
    gap(p, 12);

    // 2. Quick Action Pills Row ([ + Add Pantry ] | [ AI Meal Idea ])
    View quickRow = quickActionsRow(a);
    add(p, quickRow);
    animateEntrance(quickRow, 60);
    gap(p, 18);

    // Section Title
    add(p, text(a, "Smart Planning Tools", 16, true, INK));
    gap(p, 10);

    // 3. Bento 2x2 Grid Cards with Real Photos (Pastel palette from screenshot)
    LinearLayout first = row(a);
    first.addView(
            bentoTile(
                    a,
                    "pantry",
                    "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=300&q=80",
                    "MEALS",
                    "Recipe to Basket",
                    "Plan meals → get ingredients",
                    0xffe7f6ec,
                    0xffd0eedb,
                    0xff1e7e50,
                    () -> recipeDialog(a)),
            weighted(a, true));
    first.addView(
            bentoTile(
                    a,
                    "profile",
                    "https://images.unsplash.com/photo-1542838132-92c53300491e?w=300&q=80",
                    "FAMILY",
                    "Family Essentials",
                    "Groceries for your home",
                    0xfffdf5dc,
                    0xfff7e6b5,
                    0xffb87314,
                    () -> familyDialog(a)),
            weighted(a, false));
    add(p, first);
    animateEntrance(first, 120);
    gap(p, 12);

    LinearLayout second = row(a);
    second.addView(
            bentoTile(
                    a,
                    "wallet",
                    "https://images.unsplash.com/photo-1579621970563-ebec7560ff3e?w=300&q=80",
                    "BUDGET",
                    "Budget Rescue",
                    "Save more, spend smarter",
                    0xfffdeee8,
                    0xfff9d8cc,
                    0xffc85a32,
                    () -> budgetDialog(a)),
            weighted(a, true));
    second.addView(
            bentoTile(
                    a,
                    "leaf",
                    "https://images.unsplash.com/photo-1610832958506-aa56368176cf?w=300&q=80",
                    "EXPIRY",
                    "Freshness Basket",
                    "Use fresh items first",
                    0xffe8f3fc,
                    0xffcfe5f8,
                    0xff2168a8,
                    () -> freshnessDialog(a)),
            weighted(a, false));
    add(p, second);
    animateEntrance(second, 180);

    // 4. Saved Pantry Items Preview
    List<JSONObject> pantry = Json.list(a.data(), "pantry");
    if (!pantry.isEmpty()) {
      section(p, "Your plan (" + pantry.size() + ")");
      View pantryView = pantryPreview(a, pantry);
      add(p, pantryView);
      animateEntrance(pantryView, 240);
    }
    return p;
  }

  private static LinearLayout.LayoutParams weighted(StoreActivity a, boolean left) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(a, 160), 1);
    if (left) lp.rightMargin = dp(a, 6);
    else lp.leftMargin = dp(a, 6);
    return lp;
  }

  /** Smooth Entrance Animation */
  private static void animateEntrance(View v, long delayMs) {
    v.setAlpha(0f);
    v.setTranslationY(24f);
    v.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(380)
            .setStartDelay(delayMs)
            .start();
  }

  /** Spring Bounce Click Effect */
  private static void attachBounceClick(View v, Runnable action) {
    v.setOnTouchListener(
            (view, event) -> {
              switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                  view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(100).start();
                  break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                  view.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                  break;
              }
              return false;
            });
    v.setOnClickListener(view -> action.run());
  }

  /** 1. Top Hero Gradient Banner (Matches "Today's Fresh Deals" Emerald Banner) */
  private static View heroBanner(StoreActivity a) {
    FrameLayout wrapper = new FrameLayout(a);
    GradientDrawable bg =
            new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    new int[] {EMERALD_LIGHT, EMERALD_MID, EMERALD_DARK});
    bg.setCornerRadius(dp(a, 24));
    wrapper.setBackground(bg);
    wrapper.setElevation(dp(a, 3));

    View circle = new View(a);
    circle.setBackground(round(a, 0x16ffffff, 90));
    FrameLayout.LayoutParams circleLp = new FrameLayout.LayoutParams(dp(a, 140), dp(a, 140));
    circleLp.gravity = Gravity.END | Gravity.BOTTOM;
    circleLp.rightMargin = -dp(a, 24);
    circleLp.bottomMargin = -dp(a, 30);
    wrapper.addView(circle, circleLp);

    LinearLayout banner = row(a);
    banner.setPadding(dp(a, 18), dp(a, 18), dp(a, 16), dp(a, 18));

    LinearLayout left = column(a);
    TextView badge = text(a, "✦ AI GROCERY ASSISTANT", 9, true, 0xffd4f5e2);
    badge.setBackground(round(a, 0x2bffffff, 10));
    badge.setPadding(dp(a, 9), dp(a, 4), dp(a, 9), dp(a, 4));
    left.addView(badge, new LinearLayout.LayoutParams(-2, -2));

    gap(left, 10);
    add(left, text(a, "Plan smarter,\nspend less today", 19, true, WHITE));
    gap(left, 5);
    TextView sub =
            text(a, "Smart choices today, bigger savings tomorrow.", 11, false, 0xffe3f6ec);
    sub.setMaxLines(2);
    add(left, sub);

    gap(left, 13);
    TextView cta = text(a, "Ask Assistant  ›", 12, true, EMERALD_DARK);
    cta.setBackground(round(a, WHITE, 14));
    cta.setPadding(dp(a, 14), dp(a, 7), dp(a, 14), dp(a, 7));
    left.addView(cta, new LinearLayout.LayoutParams(-2, -2));

    banner.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

    FrameLayout artWrap = new FrameLayout(a);
    artWrap.setBackground(round(a, 0x24ffffff, 22));
    ArtView art = new ArtView(a, "planner", true, WHITE);
    artWrap.addView(art, new FrameLayout.LayoutParams(dp(a, 40), dp(a, 40), Gravity.CENTER));
    LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(a, 68), dp(a, 68));
    artLp.gravity = Gravity.CENTER_VERTICAL;
    artLp.leftMargin = dp(a, 10);
    banner.addView(artWrap, artLp);

    wrapper.addView(banner);
    attachBounceClick(wrapper, () -> aiDialog(a));
    return wrapper;
  }

  /** 2. Horizontal Quick Action Chips */
  private static View quickActionsRow(StoreActivity a) {
    LinearLayout row = row(a);

    View addBtn =
            actionChip(
                    a,
                    "plus",
                    "Add Pantry",
                    0xffe8f3fc,
                    0xff2168a8,
                    () -> editPantry(a, new JSONObject()));
    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1);
    lp1.rightMargin = dp(a, 6);
    row.addView(addBtn, lp1);

    View aiBtn =
            actionChip(a, "assistant", "AI Meal Idea", MINT_SOFT, EMERALD_MID, () -> aiDialog(a));
    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1);
    lp2.leftMargin = dp(a, 6);
    row.addView(aiBtn, lp2);

    return row;
  }

  private static View actionChip(
          StoreActivity a, String icon, String label, int iconBg, int tint, Runnable action) {
    LinearLayout chip = row(a);
    GradientDrawable bg = round(a, WHITE, 16);
    bg.setStroke(dp(a, 1), BORDER_SOFT);
    chip.setBackground(bg);
    chip.setElevation(dp(a, 1));
    chip.setPadding(dp(a, 10), dp(a, 10), dp(a, 12), dp(a, 10));
    chip.setGravity(Gravity.CENTER_VERTICAL);

    chip.addView(
            iconBubble(a, icon, iconBg, tint, 34), new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34)));
    TextView tv = text(a, label, 12, true, INK);
    tv.setPadding(dp(a, 9), 0, 0, 0);
    tv.setMaxLines(1);
    tv.setEllipsize(TextUtils.TruncateAt.END);
    chip.addView(tv, new LinearLayout.LayoutParams(0, -2, 1));

    attachBounceClick(chip, action);
    return chip;
  }

  /** 3. Bento Grid Card with Soft Pastel Fill & Tag Badge */
  private static View bentoTile(
          StoreActivity a,
          String fallbackIcon,
          String imageUrl,
          String tag,
          String title,
          String subtitle,
          int cardBg,
          int tagBg,
          int accentColor,
          Runnable action) {
    LinearLayout card = column(a);
    GradientDrawable bg = round(a, cardBg, 22);
    bg.setStroke(dp(a, 1), tagBg);
    card.setBackground(bg);
    card.setElevation(dp(a, 2));
    card.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));

    LinearLayout topRow = row(a);
    topRow.setGravity(Gravity.CENTER_VERTICAL);
    topRow.addView(
            photoBubble(a, fallbackIcon, imageUrl, 50),
            new LinearLayout.LayoutParams(dp(a, 50), dp(a, 50)));

    topRow.addView(new View(a), new LinearLayout.LayoutParams(0, 1, 1));

    TextView pill = text(a, tag, 9, true, accentColor);
    pill.setBackground(round(a, WHITE, 10));
    pill.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4));
    topRow.addView(pill);

    add(card, topRow);
    gap(card, 12);

    LinearLayout titleRow = row(a);
    titleRow.setGravity(Gravity.CENTER_VERTICAL);
    TextView label = text(a, title, 14, true, INK);
    label.setMaxLines(1);
    label.setEllipsize(TextUtils.TruncateAt.END);
    titleRow.addView(label, new LinearLayout.LayoutParams(0, -2, 1));

    TextView arrow = text(a, "›", 22, true, accentColor);
    arrow.setPadding(dp(a, 4), 0, 0, 0);
    titleRow.addView(arrow);
    add(card, titleRow);

    gap(card, 4);
    TextView sub = text(a, subtitle, 10, false, MUTED);
    sub.setMaxLines(2);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    add(card, sub);

    attachBounceClick(card, action);
    return card;
  }

  /** Rounded Real Photo Frame */
  private static FrameLayout photoBubble(
          StoreActivity a, String fallbackIcon, String imageUrl, int size) {
    FrameLayout frame = new FrameLayout(a);
    frame.setBackground(round(a, WHITE, Math.max(12, size / 3)));
    frame.setClipToOutline(true);
    frame.setOutlineProvider(
            new ViewOutlineProvider() {
              @Override
              public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(a, 14));
              }
            });

    StoreImage img = new StoreImage(a, fallbackIcon, imageUrl);
    frame.addView(img, new FrameLayout.LayoutParams(-1, -1));
    return frame;
  }

  private static FrameLayout iconBubble(
          StoreActivity a, String icon, int background, int tint, int size) {
    FrameLayout frame = new FrameLayout(a);
    frame.setBackground(round(a, background, Math.max(11, size / 3)));
    int art = Math.max(18, size - 20);
    ArtView view = new ArtView(a, icon, true, tint);
    frame.addView(view, new FrameLayout.LayoutParams(dp(a, art), dp(a, art), Gravity.CENTER));
    return frame;
  }

  private static View pantryPreview(StoreActivity a, List<JSONObject> pantry) {
    LinearLayout wrap = card(a);
    int shown = 0;
    for (JSONObject item : pantry) {
      if (shown++ >= 4) break;
      LinearLayout line = row(a);
      ArtView leaf = new ArtView(a, "leaf", true, EMERALD_MID);
      line.addView(leaf, new LinearLayout.LayoutParams(dp(a, 28), dp(a, 28)));
      LinearLayout copy = column(a);
      copy.setPadding(dp(a, 10), 0, 0, 0);
      add(copy, text(a, item.optString("name", "Ingredient"), 13, true, INK));
      String meta = item.optString("quantity") + " " + item.optString("unit");
      if (!item.optString("expiry").isEmpty()) meta += " · Best before " + item.optString("expiry");
      gap(copy, 3);
      add(copy, text(a, meta, 10, false, MUTED));
      line.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      TextView edit = link(a, "Edit", () -> editPantry(a, item));
      edit.setMinHeight(dp(a, 36));
      line.addView(edit);
      add(wrap, line);
      if (shown < Math.min(4, pantry.size())) {
        gap(wrap, 10);
        View divider = new View(a);
        divider.setBackgroundColor(BORDER_SOFT);
        wrap.addView(divider, new LinearLayout.LayoutParams(-1, dp(a, 1)));
        gap(wrap, 10);
      }
    }
    if (pantry.size() > 4) {
      gap(wrap, 10);
      add(wrap, text(a, "+ " + (pantry.size() - 4) + " more planned items", 11, true, EMERALD_MID));
    }
    return wrap;
  }

  // =========================================================================
  // MODERN BOTTOM-SHEET MODAL ENGINE
  // =========================================================================

  private static void showModernSheet(
          StoreActivity a,
          String icon,
          int iconBg,
          int accentColor,
          String title,
          String subtitle,
          LinearLayout body,
          String primaryText,
          Runnable onPrimary) {
    if (activeSheet != null && activeSheet.isShowing()) {
      activeSheet.dismiss();
    }

    Dialog dialog = new Dialog(a);
    dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

    LinearLayout root = column(a);
    GradientDrawable sheetBg = new GradientDrawable();
    sheetBg.setColor(WHITE);
    float r = dp(a, 28);
    sheetBg.setCornerRadii(new float[] {r, r, r, r, 0, 0, 0, 0});
    root.setBackground(sheetBg);
    root.setPadding(dp(a, 20), dp(a, 12), dp(a, 20), dp(a, 22));

    View handle = new View(a);
    handle.setBackground(round(a, 0xffd1dfd7, 4));
    LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(a, 42), dp(a, 5));
    hLp.gravity = Gravity.CENTER_HORIZONTAL;
    hLp.bottomMargin = dp(a, 16);
    root.addView(handle, hLp);

    LinearLayout header = row(a);
    header.setGravity(Gravity.CENTER_VERTICAL);
    header.addView(
            iconBubble(a, icon, iconBg, accentColor, 46),
            new LinearLayout.LayoutParams(dp(a, 46), dp(a, 46)));

    LinearLayout titleCol = column(a);
    titleCol.setPadding(dp(a, 12), 0, dp(a, 8), 0);
    add(titleCol, text(a, title, 18, true, INK));
    if (subtitle != null && !subtitle.isEmpty()) {
      gap(titleCol, 2);
      TextView sub = text(a, subtitle, 11, false, MUTED);
      sub.setMaxLines(2);
      add(titleCol, sub);
    }
    header.addView(titleCol, new LinearLayout.LayoutParams(0, -2, 1));

    TextView closeX = text(a, "✕", 14, true, MUTED);
    closeX.setGravity(Gravity.CENTER);
    closeX.setBackground(round(a, SURFACE_SOFT, 18));
    closeX.setOnClickListener(v -> dialog.dismiss());
    header.addView(closeX, new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34)));

    add(root, header);
    gap(root, 14);

    View line = new View(a);
    line.setBackgroundColor(BORDER_SOFT);
    root.addView(line, new LinearLayout.LayoutParams(-1, dp(a, 1)));
    gap(root, 14);

    ScrollView scroll = new ScrollView(a);
    scroll.setVerticalScrollBarEnabled(false);
    scroll.addView(body);
    LinearLayout.LayoutParams scrollLp = new LinearLayout.LayoutParams(-1, -2, 1f);
    root.addView(scroll, scrollLp);

    gap(root, 16);

    LinearLayout footer = row(a);
    if (onPrimary != null && primaryText != null) {
      TextView cancelBtn = text(a, "Cancel", 13, true, MUTED);
      cancelBtn.setGravity(Gravity.CENTER);
      cancelBtn.setBackground(round(a, SURFACE_SOFT, 15));
      cancelBtn.setPadding(dp(a, 16), dp(a, 13), dp(a, 16), dp(a, 13));
      attachBounceClick(cancelBtn, dialog::dismiss);
      LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, -2, 0.36f);
      cLp.rightMargin = dp(a, 10);
      footer.addView(cancelBtn, cLp);

      TextView primaryBtn = text(a, primaryText, 14, true, WHITE);
      primaryBtn.setGravity(Gravity.CENTER);
      GradientDrawable btnBg =
              new GradientDrawable(
                      GradientDrawable.Orientation.LEFT_RIGHT,
                      new int[] {EMERALD_LIGHT, EMERALD_MID});
      btnBg.setCornerRadius(dp(a, 15));
      primaryBtn.setBackground(btnBg);
      primaryBtn.setPadding(dp(a, 16), dp(a, 13), dp(a, 16), dp(a, 13));
      attachBounceClick(
              primaryBtn,
              () -> {
                try {
                  onPrimary.run();
                } catch (Exception ex) {
                  a.toast(ex.getMessage() != null ? ex.getMessage() : "Invalid input");
                }
              });
      footer.addView(primaryBtn, new LinearLayout.LayoutParams(0, -2, 0.64f));
    } else {
      TextView doneBtn = text(a, "Done", 14, true, WHITE);
      doneBtn.setGravity(Gravity.CENTER);
      doneBtn.setBackground(round(a, EMERALD_MID, 15));
      doneBtn.setPadding(dp(a, 16), dp(a, 13), dp(a, 16), dp(a, 13));
      attachBounceClick(doneBtn, dialog::dismiss);
      footer.addView(doneBtn, new LinearLayout.LayoutParams(-1, -2));
    }
    add(root, footer);

    dialog.setContentView(root);
    if (dialog.getWindow() != null) {
      dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
      dialog
              .getWindow()
              .setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
      dialog.getWindow().setGravity(Gravity.BOTTOM);
    }

    root.setTranslationY(350f);
    root.setAlpha(0f);
    dialog.show();
    root.animate().translationY(0f).alpha(1f).setDuration(280).start();
    activeSheet = dialog;
  }

  private static View budgetPresetRow(StoreActivity a, EditText target, String... presets) {
    LinearLayout row = row(a);
    for (int i = 0; i < presets.length; i++) {
      String val = presets[i];
      TextView chip = text(a, "৳" + val, 11, true, EMERALD_MID);
      chip.setGravity(Gravity.CENTER);
      GradientDrawable bg = round(a, MINT_SOFT, 10);
      bg.setStroke(dp(a, 1), MINT_STROKE);
      chip.setBackground(bg);
      chip.setPadding(dp(a, 8), dp(a, 7), dp(a, 8), dp(a, 7));
      attachBounceClick(chip, () -> target.setText(val));

      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i < presets.length - 1) lp.rightMargin = dp(a, 6);
      row.addView(chip, lp);
    }
    return row;
  }

  // =========================================================================
  // DIALOG ACTIONS
  // =========================================================================

  private static void aiDialog(StoreActivity a) {
    LinearLayout f = column(a);
    EditText question = field(a, "e.g. What can I cook for ৳500?");
    question.setSingleLine(false);
    question.setMinLines(2);
    add(f, question);
    gap(f, 8);

    LinearLayout chips = row(a);
    String[] prompts = {"Meal for ৳500", "Healthy breakfast", "Low-cost dinner"};
    for (int i = 0; i < prompts.length; i++) {
      String qText = prompts[i];
      TextView chip = text(a, qText, 10, true, EMERALD_MID);
      chip.setGravity(Gravity.CENTER);
      chip.setBackground(round(a, MINT_SOFT, 10));
      chip.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 6));
      attachBounceClick(chip, () -> question.setText(qText));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i < prompts.length - 1) lp.rightMargin = dp(a, 6);
      chips.addView(chip, lp);
    }
    add(f, chips);
    gap(f, 12);

    LinearLayout replyBox = column(a);
    replyBox.setBackground(round(a, SURFACE_SOFT, 16));
    replyBox.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
    replyBox.setVisibility(View.GONE);
    TextView answer = text(a, "", 13, false, INK);
    add(replyBox, answer);
    add(f, replyBox);

    showModernSheet(
            a,
            "assistant",
            MINT_SOFT,
            EMERALD_MID,
            "Smart Assistant",
            "Ask in বাংলা or English for meal & budget ideas",
            f,
            "Ask AI  ✦",
            () -> {
              String message = question.getText().toString().trim();
              if (message.isEmpty()) throw new IllegalArgumentException("Please type a question first.");
              a.task(
                      "Thinking…",
                      () -> a.repository().askAi(message),
                      reply -> {
                        answer.setText(reply);
                        replyBox.setVisibility(View.VISIBLE);
                      });
            });
  }

  private static void recipeDialog(StoreActivity a) {
    LinearLayout f = column(a);
    String[] names = Arrays.stream(RECIPES).map(RecipeDef::name).toArray(String[]::new);
    Spinner recipe = select(f, "Choose Dish", names);
    gap(f, 4);
    EditText people = input(f, "Number of People", "4");
    people.setInputType(InputType.TYPE_CLASS_NUMBER);
    gap(f, 4);
    EditText budget = input(f, "Budget Limit in BDT (optional)", "");
    budget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    gap(f, 6);
    add(f, budgetPresetRow(a, budget, "300", "500", "1000", "2000"));
    gap(f, 10);
    add(f, text(a, "Uses live store packs, stock & current prices.", 11, false, MUTED));

    showModernSheet(
            a,
            "pantry",
            0xffe7f6ec,
            0xff1e7e50,
            "Recipe to Basket",
            "Auto-calculate exact ingredients for your meal",
            f,
            "Build Plan  ›",
            () -> {
              String pStr = people.getText().toString().trim();
              if (pStr.isEmpty()) throw new IllegalArgumentException("Enter number of people.");
              int n = Integer.parseInt(pStr);
              if (n < 1 || n > 20) throw new IllegalArgumentException("People must be between 1 and 20.");
              double limit =
                      budget.getText().toString().trim().isEmpty()
                              ? 0
                              : Double.parseDouble(budget.getText().toString().trim());
              RecipeDef def = RECIPES[recipe.getSelectedItemPosition()];
              List<Need> scaled = new ArrayList<>();
              for (Need need : def.needs())
                scaled.add(new Need(need.key(), need.amount() * n, need.unit()));
              if (activeSheet != null) activeSheet.dismiss();
              showIngredientPlan(a, def.name() + " · " + n + " people", scaled, limit);
            });
  }

  private static void familyDialog(StoreActivity a) {
    LinearLayout f = column(a);
    EditText people = input(f, "Family Size (Members)", "4");
    people.setInputType(InputType.TYPE_CLASS_NUMBER);
    gap(f, 4);
    EditText days = input(f, "Duration (Days)", "30");
    days.setInputType(InputType.TYPE_CLASS_NUMBER);
    gap(f, 4);
    EditText budget = input(f, "Target Budget (BDT)", "8000");
    budget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    gap(f, 6);
    add(f, budgetPresetRow(a, budget, "3000", "5000", "8000", "12000"));
    gap(f, 10);
    add(
            f,
            text(
                    a,
                    "Estimates rice, dal, oil, egg, milk & daily staples based on household size.",
                    11,
                    false,
                    MUTED));

    showModernSheet(
            a,
            "profile",
            0xfffdf5dc,
            0xffb87314,
            "Family Essentials",
            "Smart monthly & weekly grocery estimator",
            f,
            "Calculate List  ›",
            () -> {
              String pStr = people.getText().toString().trim();
              String dStr = days.getText().toString().trim();
              String bStr = budget.getText().toString().trim();
              if (pStr.isEmpty() || dStr.isEmpty() || bStr.isEmpty())
                throw new IllegalArgumentException("Please fill in all fields.");

              int family = Integer.parseInt(pStr);
              int d = Integer.parseInt(dStr);
              double limit = Double.parseDouble(bStr);

              if (family < 1 || family > 20 || d < 1 || d > 60 || limit <= 0)
                throw new IllegalArgumentException("Use 1–20 people, 1–60 days & positive budget.");

              double scale = family * d;
              List<Need> needs =
                      Arrays.asList(
                              new Need("rice", 300 * scale, "g"),
                              new Need("lentils", 60 * scale, "g"),
                              new Need("potato", 100 * scale, "g"),
                              new Need("onion", 40 * scale, "g"),
                              new Need("oil", 25 * scale, "ml"),
                              new Need("salt", 5 * scale, "g"),
                              new Need("egg", 1 * scale, "pc"),
                              new Need("milk", 100 * scale, "ml"));

              if (activeSheet != null) activeSheet.dismiss();
              showIngredientPlan(
                      a, "Family staples · " + family + " people / " + d + " days", needs, limit);
            });
  }

  private static void budgetDialog(StoreActivity a) {
    LinearLayout f = column(a);
    EditText amount = input(f, "Maximum Budget (BDT)", "1000");
    amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    gap(f, 6);
    add(f, budgetPresetRow(a, amount, "500", "1000", "2000", "3000"));
    gap(f, 10);
    add(
            f,
            text(
                    a,
                    "We will build a balanced basket with maximum variety within your budget.",
                    11,
                    false,
                    MUTED));

    showModernSheet(
            a,
            "wallet",
            0xfffdeee8,
            0xffc85a32,
            "Budget Rescue",
            "Get the most essentials within your limit",
            f,
            "Build Basket  ›",
            () -> {
              String valStr = amount.getText().toString().trim();
              if (valStr.isEmpty()) throw new IllegalArgumentException("Enter a budget amount.");
              double value = Double.parseDouble(valStr);
              if (value <= 0 || !Double.isFinite(value))
                throw new IllegalArgumentException("Enter a positive budget.");
              if (activeSheet != null) activeSheet.dismiss();
              suggestBudgetBasket(a, value);
            });
  }

  private static void freshnessDialog(StoreActivity a) {
    List<JSONObject> pantry = Json.list(a.data(), "pantry");
    pantry.sort(
            Comparator.comparing(
                    x -> {
                      try {
                        return LocalDate.parse(x.optString("expiry"));
                      } catch (Exception e) {
                        return LocalDate.MAX;
                      }
                    }));

    LinearLayout f = column(a);
    if (pantry.isEmpty()) {
      add(
              f,
              text(
                      a,
                      "No pantry items tracked yet. Add items with expiry dates to avoid food waste.",
                      12,
                      false,
                      MUTED));
      showModernSheet(
              a,
              "leaf",
              0xffe8f3fc,
              0xff2168a8,
              "Freshness Basket",
              "Track best-before dates & use fresh first",
              f,
              "+ Add Ingredient",
              () -> {
                if (activeSheet != null) activeSheet.dismiss();
                editPantry(a, new JSONObject());
              });
      return;
    }

    int shown = 0;
    for (JSONObject item : pantry) {
      String expiry = item.optString("expiry");
      if (expiry.isEmpty() || shown++ >= 8) continue;
      long days;
      try {
        days = ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(expiry));
      } catch (Exception e) {
        continue;
      }
      boolean urgent = days <= 3;
      String state =
              days < 0
                      ? "Expired — check before use"
                      : days == 0
                        ? "Use today!"
                        : days <= 3 ? "Use within " + days + " days" : "Best before " + expiry;

      LinearLayout cardRow = row(a);
      cardRow.setGravity(Gravity.CENTER_VERTICAL);
      cardRow.setBackground(round(a, urgent ? 0xfffdeee8 : SURFACE_SOFT, 14));
      cardRow.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
      cardRow.addView(
              iconBubble(
                      a,
                      "leaf",
                      urgent ? 0xfff9d8cc : MINT_SOFT,
                      urgent ? 0xffc85a32 : EMERALD_MID,
                      34),
              new LinearLayout.LayoutParams(dp(a, 34), dp(a, 34)));

      LinearLayout copy = column(a);
      copy.setPadding(dp(a, 10), 0, 0, 0);
      add(copy, text(a, item.optString("name"), 13, true, INK));
      add(copy, text(a, state, 11, true, urgent ? 0xffc85a32 : MUTED));
      cardRow.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      add(f, cardRow);
      gap(f, 8);
    }

    if (shown == 0) {
      add(
              f,
              text(a, "Add best-before dates to your pantry items to see expiry alerts.", 12, false, MUTED));
    }

    showModernSheet(
            a,
            "leaf",
            0xffe8f3fc,
            0xff2168a8,
            "Freshness Basket",
            "Prioritize items nearing expiry",
            f,
            null,
            null);
  }

  private static void editPantry(StoreActivity a, JSONObject item) {
    LinearLayout f = column(a);
    EditText name = input(f, "Ingredient Name", item.optString("name"));
    gap(f, 4);
    EditText amount = input(f, "Quantity", item.optString("quantity", "1"));
    amount.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    gap(f, 4);
    Spinner units = select(f, "Unit", new String[] {"g", "ml", "pc"});
    units.setSelection(
            Math.max(0, Arrays.asList("g", "ml", "pc").indexOf(item.optString("unit"))));
    gap(f, 4);
    EditText expiry = input(f, "Best Before YYYY-MM-DD (optional)", item.optString("expiry"));

    showModernSheet(
            a,
            "plus",
            0xffe8f3fc,
            0xff2168a8,
            "Pantry Item",
            "Save what you already have in your kitchen",
            f,
            "Save Item",
            () -> {
              String n = Json.required(name.getText().toString(), "Ingredient");
              String date = expiry.getText().toString().trim();
              if (!date.isEmpty()) LocalDate.parse(date);
              double qty = Double.parseDouble(amount.getText().toString().trim());
              if (qty <= 0 || !Double.isFinite(qty))
                throw new IllegalArgumentException("Enter a positive quantity.");
              a.mutate(
                      "pantry.save",
                      Json.obj(
                              "id", item.optString("id"),
                              "name", n,
                              "quantity", qty,
                              "unit", units.getSelectedItem().toString(),
                              "expiry", date));
              if (activeSheet != null) activeSheet.dismiss();
              a.toast(n + " saved to pantry!");
            });
  }

  static void showIngredientPlan(
          StoreActivity a, String title, List<Need> needs, double budget) {
    List<PlanItem> plan = new ArrayList<>();
    List<String> missing = new ArrayList<>();
    double total = 0;
    for (Need need : needs) {
      JSONObject product = findProduct(a.data(), need.key());
      if (product.length() == 0) {
        missing.add(capitalize(need.key()) + " · " + formatNeed(need));
        continue;
      }
      double pack = packAmount(product.optString("unit"), need.unit());
      int qty = Math.max(1, (int) Math.ceil(need.amount() / Math.max(0.0001, pack)));
      qty = Math.min(qty, Math.max(0, product.optInt("stock", 0)));
      if (qty <= 0) {
        missing.add(capitalize(need.key()) + " · out of stock");
        continue;
      }
      total += qty * product.optDouble("price");
      plan.add(new PlanItem(product, qty, formatNeed(need)));
    }

    LinearLayout f = column(a);
    for (PlanItem item : plan) {
      LinearLayout line = row(a);
      line.setGravity(Gravity.CENTER_VERTICAL);
      line.setBackground(round(a, SURFACE_SOFT, 14));
      line.setPadding(dp(a, 10), dp(a, 9), dp(a, 12), dp(a, 9));

      StoreImage image =
              new StoreImage(
                      a, item.product().optString("icon", "basket"), item.product().optString("image_url"));
      line.addView(image, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));

      LinearLayout copy = column(a);
      copy.setPadding(dp(a, 10), 0, 0, 0);
      add(copy, text(a, item.product().optString("name"), 12, true, INK));
      gap(copy, 2);
      add(
              copy,
              text(
                      a,
                      "Need " + item.reason() + " · " + item.quantity() + " × " + item.product().optString("unit"),
                      10,
                      false,
                      MUTED));
      line.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      line.addView(
              text(a, money(item.quantity() * item.product().optDouble("price")), 12, true, EMERALD_MID));
      add(f, line);
      gap(f, 8);
    }

    if (!missing.isEmpty()) {
      add(f, text(a, "Not matched in catalog: " + String.join(", ", missing), 10, false, MUTED));
      gap(f, 10);
    }

    LinearLayout summary = column(a);
    summary.setBackground(round(a, MINT_SOFT, 16));
    summary.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
    add(summary, text(a, "Estimated Total:  " + money(total), 16, true, EMERALD_DARK));
    if (budget > 0) {
      gap(summary, 3);
      add(
              summary,
              text(
                      a,
                      total <= budget
                              ? "✓ Budget remaining: " + money(budget - total)
                              : "⚠ Over budget by: " + money(total - budget),
                      11,
                      true,
                      total <= budget ? EMERALD_MID : 0xffc85a32));
    }
    add(f, summary);

    if (plan.isEmpty()) {
      showModernSheet(a, "pantry", MINT_SOFT, EMERALD_MID, title, "No matching items found", f, null, null);
      return;
    }

    final List<PlanItem> items = new ArrayList<>(plan);
    showModernSheet(
            a,
            "pantry",
            MINT_SOFT,
            EMERALD_MID,
            title,
            items.size() + " matched packs ready for cart",
            f,
            "Add All to Cart  🛒",
            () -> {
              if (activeSheet != null) activeSheet.dismiss();
              a.task(
                      "Adding plan to cart…",
                      () -> {
                        int added = 0;
                        for (PlanItem item : items) {
                          long id = item.product().optLong("id");
                          int current =
                                  Json.find(a.repository().snapshot(), "cart", "product_id", id)
                                          .optInt("quantity");
                          int stock = item.product().optInt("stock", 0);
                          int next = Math.min(Math.min(99, stock), current + item.quantity());
                          if (next <= current) continue;
                          a.repository().mutate("cart.set", Json.obj("product_id", id, "quantity", next));
                          added++;
                        }
                        return added;
                      },
                      added -> {
                        a.navigate("Cart");
                        a.toast(
                                added
                                        + " planned item"
                                        + (added == 1 ? "" : "s")
                                        + " added to your cart.");
                      });
            });
  }

  // =========================================================================
  // EXACT PRODUCT MATCHING & UNIT CONVERSION ENGINE
  // =========================================================================

  private static JSONObject findProduct(JSONObject data, String key) {
    JSONObject bestNameMatch = new JSONObject();
    double bestNamePrice = Double.MAX_VALUE;

    JSONObject bestSubMatch = new JSONObject();
    double bestSubPrice = Double.MAX_VALUE;

    for (JSONObject p : Json.list(data, "products")) {
      if (!p.optBoolean("active", true) || p.optInt("stock", 0) <= 0) continue;

      String name = p.optString("name").toLowerCase(Locale.ROOT);
      String sub = p.optString("subcategory").toLowerCase(Locale.ROOT);
      double price = p.optDouble("price", Double.MAX_VALUE);

      if (matchesIngredient(name, key)) {
        if (price < bestNamePrice) {
          bestNameMatch = p;
          bestNamePrice = price;
        }
      } else if (matchesIngredient(sub, key)) {
        if (price < bestSubPrice) {
          bestSubMatch = p;
          bestSubPrice = price;
        }
      }
    }
    return bestNameMatch.length() > 0 ? bestNameMatch : bestSubMatch;
  }

  private static boolean matchesIngredient(String text, String key) {
    if (text == null || text.isEmpty()) return false;

    Map<String, String[]> aliases = new HashMap<>();
    aliases.put(
            "rice", new String[] {"rice", "chal", "miniket", "nazirshail", "chinigura", "basmati"});
    aliases.put("lentils", new String[] {"lentil", "lentils", "dal", "daal", "mosur", "moshur"});
    aliases.put("potato", new String[] {"potato", "potatoes", "aloo", "alu"});
    aliases.put("onion", new String[] {"onion", "onions", "peyaj", "piaj"});
    aliases.put("oil", new String[] {"oil", "soyabean", "soybean", "mustard oil"});
    aliases.put("salt", new String[] {"salt", "lobon"});
    aliases.put("egg", new String[] {"egg", "eggs", "dim"});
    aliases.put("milk", new String[] {"milk", "dudh"});
    aliases.put("chicken", new String[] {"chicken", "broiler", "sonali"});
    aliases.put("carrot", new String[] {"carrot", "carrots", "gajor"});
    aliases.put("garlic", new String[] {"garlic", "roshun"});
    aliases.put("ginger", new String[] {"ginger", "ada"});
    aliases.put("yogurt", new String[] {"yogurt", "yoghurt", "doi", "curd"});
    aliases.put("spices", new String[] {"spice", "spices", "masala", "moshla"});
    aliases.put("tomato", new String[] {"tomato", "tomatoes"});
    aliases.put("bread", new String[] {"bread", "loaf", "pauruti"});

    for (String alias : aliases.getOrDefault(key, new String[] {key})) {
      Pattern pattern = Pattern.compile("\\b" + Pattern.quote(alias) + "\\b");
      if (pattern.matcher(text).find()) {
        return true;
      }
    }
    return false;
  }

  private static double packAmount(String label, String needUnit) {
    if (label == null || label.isEmpty()) return 1;
    String value =
            label
                    .toLowerCase(Locale.ROOT)
                    .replace("litre", "l")
                    .replace("liter", "l")
                    .replace("pcs", "pc")
                    .replace("pieces", "pc")
                    .replace("piece", "pc");

    if (needUnit.equals("pc") && value.contains("dozen")) {
      Matcher dm = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*dozen").matcher(value);
      return dm.find() ? Double.parseDouble(dm.group(1)) * 12 : 12;
    }

    Matcher m = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*(kg|g|ml|l|pc)").matcher(value);
    if (!m.find()) return 1;

    double n = Double.parseDouble(m.group(1));
    String unit = m.group(2);

    if (needUnit.equals("g")) return unit.equals("kg") ? n * 1000 : unit.equals("g") ? n : 1;
    if (needUnit.equals("ml")) return unit.equals("l") ? n * 1000 : unit.equals("ml") ? n : 1;
    if (needUnit.equals("pc")) return unit.equals("pc") ? n : 1;
    return n;
  }

  private static String formatNeed(Need n) {
    double amount = n.amount();
    if (n.unit().equals("g") && amount >= 1000) return clean(amount / 1000) + " kg";
    if (n.unit().equals("ml") && amount >= 1000) return clean(amount / 1000) + " L";
    return clean(amount) + " " + n.unit();
  }

  private static String clean(double n) {
    return Math.abs(n - Math.rint(n)) < 0.0001
            ? String.valueOf((long) Math.rint(n))
            : String.format(Locale.US, "%.1f", n);
  }

  private static String capitalize(String s) {
    return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
  }

  private static void suggestBudgetBasket(StoreActivity a, double budget) {
    List<JSONObject> products = Json.list(a.data(), "products");
    products.removeIf(
            p ->
                    !p.optString("category").equals("food")
                            || p.optInt("stock") == 0
                            || !p.optBoolean("active", true));
    products.sort(Comparator.comparingDouble(p -> p.optDouble("price")));
    Set<String> used = new HashSet<>();
    LinearLayout f = column(a);
    double total = 0;
    int n = 0;
    for (JSONObject p : products) {
      if (used.contains(p.optString("subcategory"))
              || total + p.optDouble("price") > budget
              || n >= 6) continue;
      used.add(p.optString("subcategory"));
      total += p.optDouble("price");
      n++;
      LinearLayout line = row(a);
      line.setGravity(Gravity.CENTER_VERTICAL);
      line.setBackground(round(a, SURFACE_SOFT, 14));
      line.setPadding(dp(a, 10), dp(a, 9), dp(a, 12), dp(a, 9));
      line.addView(
              new StoreImage(a, p.optString("icon", "basket"), p.optString("image_url")),
              new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
      LinearLayout copy = column(a);
      copy.setPadding(dp(a, 10), 0, 0, 0);
      add(copy, text(a, p.optString("name"), 12, true, INK));
      gap(copy, 2);
      add(copy, text(a, p.optString("unit"), 10, false, MUTED));
      line.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
      line.addView(text(a, money(p.optDouble("price")), 12, true, EMERALD_MID));
      add(f, line);
      gap(f, 8);
    }

    LinearLayout summary = column(a);
    summary.setBackground(round(a, MINT_SOFT, 16));
    summary.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
    add(
            summary,
            text(
                    a,
                    n == 0
                            ? "No available food fits this budget."
                            : "Suggested Total:  "
                              + money(total)
                              + "\nBudget Remaining:  "
                              + money(budget - total),
                    14,
                    true,
                    EMERALD_DARK));
    add(f, summary);

    showModernSheet(
            a,
            "wallet",
            0xfffdeee8,
            0xffc85a32,
            "Budget Rescue Basket",
            n + " essentials selected within your limit",
            f,
            null,
            null);
  }
}