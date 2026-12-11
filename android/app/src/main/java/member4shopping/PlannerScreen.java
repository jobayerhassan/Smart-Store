/*
 * @author Member 4
 * Logical team ownership; existing physical package location is intentionally retained.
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
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import static member4shopping.PlannerEngine.Need;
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

  private static Dialog activeSheet;

  /** Direct, labelled Home/Profile entry points into the existing planner workflows. */
  public static void openTool(StoreActivity a, String tool) {
    if (a.taskRunning()) { a.toast("Wait for the current action to finish."); return; }
    switch (tool) {
      case "pantry": pantryDialog(a); break;
      case "recipe": recipeDialog(a); break;
      case "family": familyDialog(a); break;
      case "freshness": freshnessDialog(a); break;
      case "budget": budgetDialog(a); break;
      case "saved": savedLists(a); break;
      default: a.toast("Choose a planning tool."); break;
    }
  }

  public static View build(StoreActivity a) {
    LinearLayout p = column(a);
    p.setBackgroundColor(isDark()?BG:SCREEN_BG);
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
    gap(p, 8);
    LinearLayout more = row(a);
    LinearLayout.LayoutParams m1 = new LinearLayout.LayoutParams(0,-2,1); m1.rightMargin=dp(a,6);
    LinearLayout.LayoutParams m2 = new LinearLayout.LayoutParams(0,-2,1); m2.leftMargin=dp(a,6);
    more.addView(actionChip(a,"pantry","My Pantry",MINT_SOFT,EMERALD_MID,()->pantryDialog(a)),m1);
    more.addView(actionChip(a,"orders","Saved Lists",MINT_SOFT,EMERALD_MID,()->savedLists(a)),m2);
    add(p,more);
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
      section(p, "My Pantry (" + pantry.size() + ")");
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
    GradientDrawable bg = round(a, isDark()?SURFACE_SOLID:WHITE, 16);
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
    GradientDrawable bg = round(a, isDark()?SURFACE_SOLID:cardBg, 22);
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
      add(wrap, text(a, "+ " + (pantry.size() - 4) + " more pantry items", 11, true, EMERALD_MID));
    }
    add(wrap, link(a,"View all pantry items",()->pantryDialog(a)));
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
    sheetBg.setColor(SURFACE_SOLID);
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
    closeX.setBackground(round(a, isDark()?SURFACE_ALT:SURFACE_SOFT, 18));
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
      cancelBtn.setBackground(round(a, isDark()?SURFACE_ALT:SURFACE_SOFT, 15));
      cancelBtn.setPadding(dp(a, 16), dp(a, 13), dp(a, 16), dp(a, 13));
      attachBounceClick(cancelBtn, dialog::dismiss);
      LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(0, -2, 0.36f);
      cLp.rightMargin = dp(a, 10);
      footer.addView(cancelBtn, cLp);

      TextView primaryBtn = text(a, primaryText, 14, true, WHITE);
      primaryBtn.setTag("planner_submit");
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
    a.registerDialog(dialog);
    dialog.setOnDismissListener(d -> {
      a.unregisterDialog(dialog);
      if (activeSheet == dialog) activeSheet = null;
    });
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
    if (dialog.getWindow()!=null) {
      int maxHeight=(int)(a.getResources().getDisplayMetrics().heightPixels*0.88f);
      int width=a.getResources().getDisplayMetrics().widthPixels;
      root.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
      int desired=Math.min(maxHeight,Math.max(dp(a,180),root.getMeasuredHeight()));
      dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT,desired);
      dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
      scroll.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
    }
    root.animate().translationY(0f).alpha(1f).setDuration(280).start();
    activeSheet = dialog;
  }

  private static View budgetPresetRow(StoreActivity a, EditText target, String... presets) {
    LinearLayout row = row(a);
    for (int i = 0; i < presets.length; i++) {
      String val = presets[i];
      TextView chip = text(a, "৳" + val, 11, true, EMERALD_MID);
      chip.setGravity(Gravity.CENTER);
      GradientDrawable bg = round(a, isDark()?MINT:MINT_SOFT, 10);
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
      chip.setBackground(round(a, isDark()?MINT:MINT_SOFT, 10));
      chip.setPadding(dp(a, 8), dp(a, 6), dp(a, 8), dp(a, 6));
      attachBounceClick(chip, () -> question.setText(qText));
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
      if (i < prompts.length - 1) lp.rightMargin = dp(a, 6);
      chips.addView(chip, lp);
    }
    add(f, chips);
    gap(f, 12);

    LinearLayout replyBox = column(a);
    replyBox.setBackground(round(a, isDark()?SURFACE_ALT:SURFACE_SOFT, 16));
    replyBox.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
    TextView answer = text(a,"Quick ideas use your store prices. Other questions use online AI.",13,false,INK);
    answer.setMinLines(3);
    add(replyBox,answer);
    add(f,replyBox);
    PlannerDraft[] suggestion = new PlannerDraft[1];
    Button review = button(a,"Review suggested basket",()->{
      if(suggestion[0]!=null)showPlan(a,suggestion[0],0);
    });
    review.setVisibility(View.GONE);
    add(f,review);
    question.addTextChangedListener(new android.text.TextWatcher(){
      public void beforeTextChanged(CharSequence s,int start,int count,int after){}
      public void onTextChanged(CharSequence s,int start,int before,int count){
        suggestion[0]=null;
        review.setVisibility(View.GONE);
        answer.setText("Ask for a meal, breakfast or dinner idea.");
      }
      public void afterTextChanged(android.text.Editable e){}
    });
    showModernSheet(a,"assistant",MINT_SOFT,EMERALD_MID,"Smart Assistant",
        "Ask in বাংলা or English for meal & budget ideas",f,"Ask Assistant",()->{
      String message=Json.required(question.getText().toString(),"Question");
      if(message.length()>1500)throw new IllegalArgumentException("Use up to 1500 characters.");
      if(a.taskRunning()){a.toast("Please wait for the current task.");return;}
      Dialog owner=activeSheet;
      JSONObject snapshot=a.data();
      answer.setText("Checking meal ideas…");
      review.setVisibility(View.GONE);
      question.clearFocus();
      if(owner!=null && owner.getWindow()!=null)
        owner.getWindow().setLayout(-1,(int)(a.getResources().getDisplayMetrics().heightPixels*0.78f));
      a.task("Finding ideas…",()->{
        MealIdea idea=quickIdea(message,snapshot);
        if(idea!=null)return idea;
        try {
          String reply=a.repository().askAi(message).trim();
          if(!reply.isEmpty())return new MealIdea(reply,null);
        } catch(Exception unavailable) { /* Show actionable guidance in the sheet. */ }
        return new MealIdea("Online AI unavailable. Try Meal for ৳500, Healthy breakfast or Low-cost dinner for local suggestions.",null);
      },idea->{
        if(owner!=activeSheet || !message.equals(question.getText().toString().trim()))return;
        answer.setText(idea.reply());
        suggestion[0]=idea.draft();
        if(suggestion[0]!=null)review.setVisibility(View.VISIBLE);
        answer.post(()->answer.requestRectangleOnScreen(new android.graphics.Rect(0,0,1,answer.getLineHeight())));
      },error->{if(owner==activeSheet)answer.setText(a.friendlyError(error));});
    });
  }

  private record MealIdea(String reply,PlannerDraft draft){}
  private static MealIdea quickIdea(String message,JSONObject snapshot){
    String q=message.toLowerCase(Locale.ROOT).trim();
    for(int i=0;i<10;i++)q=q.replace((char)('০'+i),(char)('0'+i));
    boolean breakfast=q.equals("healthy breakfast")||q.equals("breakfast")||q.equals("সকালের নাস্তা");
    boolean dinner=q.equals("low-cost dinner")||q.equals("রাতের খাবার");
    java.util.regex.Matcher amount=java.util.regex.Pattern.compile("(?:৳|bdt *) *([0-9]{1,7})|([0-9]{1,7}) *(?:টাকা|tk|bdt)").matcher(q);
    boolean priced=amount.find() && q.matches("(?:meal for|what can i cook for|খাবার) *(?:৳|bdt *)? *[0-9]+ *(?:টাকা|tk|bdt)?[?]?|[0-9]+ *টাকা(?:য়|য়|য)? *(?:খাবার|কি রান্না করব)[?]?");
    if(!breakfast&&!dinner&&!priced){
      List<Need> recipe=RecipePlanner.preset(q);
      if(recipe.isEmpty())return null;
      PlannerDraft draft=new PlannerDraft(q+" · 1 person",0,recipe);
      PlannerEngine.Result r=calculate(snapshot,draft.needs,draft.anchor,false);
      int gaps=0;
      for(PlannerEngine.Coverage row:r.rows())if(row.shortage()>1e-7)gaps++;
      return new MealIdea("Local recipe · "+draft.title+"\nMatched packs: "+cost(r.nowCents())
          +(gaps>0?" · "+gaps+" ingredients missing or incomplete.":" · All ingredients covered."),draft);
    }
    long limit=priced?100L*Long.parseLong(amount.group(1)!=null?amount.group(1):amount.group(2)):0;
    if(priced&&limit==0)return new MealIdea("Enter a positive meal budget.",null);
    String[] dishes=breakfast?new String[]{"egg & toast","egg fried rice"}:
        new String[]{"khichuri","egg fried rice","vegetable curry"};
    PlannerDraft best=null;
    long price=Long.MAX_VALUE;
    int missing=Integer.MAX_VALUE;
    for(String dish:dishes){
      PlannerDraft draft=new PlannerDraft(dish+" · 1 person",limit,RecipePlanner.preset(dish));
      PlannerEngine.Result r=calculate(snapshot,draft.needs,draft.anchor,true);
      int gaps=0;
      for(PlannerEngine.Coverage row:r.rows())if(row.shortage()>1e-7)gaps++;
      if(gaps==r.rows().size() || (limit>0 && r.nowCents()>limit))continue;
      if(gaps<missing || (gaps==missing && r.nowCents()<price)){
        missing=gaps;price=r.nowCents();best=draft;
      }
    }
    if(best==null)return new MealIdea("No matching basket within these limits. Try Budget Rescue or edit the ingredients.",null);
    return new MealIdea("Local suggestion · "+best.title+"\nMatched packs: "+cost(price)
        +(missing>0?" · "+missing+" ingredients not fully covered. Their missing cost is excluded.":" · All ingredients covered.")
        +" Delivery excluded.",best);
  }

  /** Keep the active bottom sheet alive on errors; never report a write before confirmation. */
  private static <T> void sheetTask(StoreActivity a,String message,Callable<T> work,Consumer<T> success) {
    if(a.taskRunning()){a.toast("Please wait for the current task.");return;}
    Dialog sheet=activeSheet!=null && activeSheet.isShowing()?activeSheet:null;
    if(sheet!=null && sheet.getWindow()!=null){
      TextView button=sheet.getWindow().getDecorView().findViewWithTag("planner_submit");
      if(button!=null){button.setContentDescription(button.getText());button.setText(message);}
      sheet.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);sheet.setCancelable(false);
    }
    a.task(message,work,result->{
      unlock(sheet);
      if(sheet==null || (sheet.isShowing() && activeSheet==sheet)) {
        try{success.accept(result);}catch(RuntimeException e){a.toast(a.friendlyError(e));}
      }
    },error->{unlock(sheet);if(!a.repository().signedIn()){closeSheet();a.navigate("Planner");}a.toast(a.friendlyError(error));});
  }
  private static void unlock(Dialog sheet){
    if(sheet==null || sheet.getWindow()==null)return;
    TextView button=sheet.getWindow().getDecorView().findViewWithTag("planner_submit");
    if(button!=null && button.getContentDescription()!=null){button.setText(button.getContentDescription());button.setContentDescription(null);}
    sheet.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);sheet.setCancelable(true);
  }
  private static void closeSheet(){if(activeSheet!=null)activeSheet.dismiss();}
  private static void action(LinearLayout parent,String label,Runnable r){
    StoreActivity a=(StoreActivity)parent.getContext();
    add(parent,button(a,label,()->{try{r.run();}catch(RuntimeException e){a.toast(a.friendlyError(e));}}));gap(parent,6);
  }
  private static CheckBox check(LinearLayout f,String title,boolean enabled){
    CheckBox c=new CheckBox(f.getContext());c.setText(title);c.setTextColor(INK);c.setChecked(enabled);add(f,c);return c;
  }
  private static EditText numeric(LinearLayout f,String label,String value,boolean decimal){
    EditText e=input(f,label,value);e.setInputType(InputType.TYPE_CLASS_NUMBER|(decimal?InputType.TYPE_NUMBER_FLAG_DECIMAL:0));return e;
  }
  private static int integer(EditText e,int min,int max,String label){
    try{int n=Integer.parseInt(e.getText().toString().trim());if(n>=min&&n<=max)return n;}catch(NumberFormatException ignored){}
    throw new IllegalArgumentException(label+" must be between "+min+" and "+max+".");
  }
  private static double number(EditText e,String label){
    try{double n=Double.parseDouble(e.getText().toString().trim());if(Double.isFinite(n)&&n>0)return n;}catch(NumberFormatException ignored){}
    throw new IllegalArgumentException("Enter a positive "+label+".");
  }
  private static long budget(EditText e){String s=e.getText().toString().trim();if(s.isEmpty())return 0;return PlannerEngine.cents(Double.parseDouble(s));}
  private static String cost(long cents){return money(cents/100.0);}
  private static String dayLabel(LocalDate base,int day){return day==0?"Buy today":"Buy on "+base.plusDays(day);}
  private static String label(Need n){return n.key()+" · "+PlannerEngine.format(n.amount(),n.unit());}
  private static String expiry(JSONObject item){String s=item.optString("expiry","");return s.equals("null")?"":s;}

  public static void recipeDialog(StoreActivity a) {
    LinearLayout f=column(a);
    EditText dish=input(f,"Dish name (Bangla or English)","Kacchi Biryani");
    Spinner preset=select(f,"Quick recipe (optional)",new String[]{"Type any dish","Kacchi Biryani","Chicken Biryani","Khichuri","Egg Fried Rice","Chicken Roast","Vegetable Curry","Egg & Toast"});
    preset.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
      public void onItemSelected(AdapterView<?> parent,View view,int pos,long id){if(pos>0)dish.setText(parent.getItemAtPosition(pos).toString());}
      public void onNothingSelected(AdapterView<?> parent){}
    });
    EditText people=numeric(f,"Number of people","4",false);
    EditText limit=numeric(f,"Budget in BDT (optional)","",true);
    CheckBox ai=check(f,"Use AI even for a built-in recipe",false);
    add(f,text(a,"Quantities are editable estimates. AI suggests ingredients only; real prices and stock come from your store. No automatic order.",11,false,MUTED));
    action(f,"Enter ingredients manually",()->manualList(a,dish.getText().toString().trim(),budget(limit)));
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Recipe to Basket","Any dish, any family size",f,"Build plan",()->{
      String name=Json.required(dish.getText().toString(),"Dish name");if(name.length()>120)throw new IllegalArgumentException("Use a shorter dish name.");
      int n=integer(people,1,20,"People");long b=budget(limit);
      String title=name+" for "+n+" people";if(title.length()>100)title=title.substring(0,100);
      final String planTitle=title;
      List<Need> offline=RecipePlanner.preset(name);
      if(!ai.isChecked()&&!offline.isEmpty()){
        showPlan(a,new PlannerDraft(planTitle,b,new RecipePlanner(n,offline).generate()),0);return;
      }
      sheetTask(a,"Generating recipe...",()->{
        JSONObject response=a.repository().recipeIngredients(name);
        JSONArray entries=response.optJSONArray("ingredients");
        if(entries==null||entries.length()<1||entries.length()>24)throw new IllegalArgumentException("AI returned invalid ingredients. Try manual entry.");
        List<Need> needs=new ArrayList<>();
        for(int i=0;i<entries.length();i++){
          JSONObject item=entries.optJSONObject(i);
          if(item==null||!(item.opt("amount") instanceof Number))throw new IllegalArgumentException("AI returned an invalid ingredient amount.");
          Need need=new Need(item.optString("name"),item.optDouble("amount",Double.NaN),item.optString("unit"));
          if(need.amount()>5000)throw new IllegalArgumentException("AI amount is too large for one serving; enter it manually.");
          needs.add(need);
        }
        return new PlannerDraft(planTitle,b,new RecipePlanner(n,needs).generate());
      },draft->showPlan(a,draft,0));
    });
  }

  public static void familyDialog(StoreActivity a) {
    LinearLayout f=column(a);
    EditText people=numeric(f,"Family members","4",false);
    EditText days=numeric(f,"Number of days","30",false);
    LinearLayout durations=row(a);for(String d:new String[]{"7","15","30"})durations.addView(link(a,d+" days",()->days.setText(d)),new LinearLayout.LayoutParams(0,-2,1));add(f,durations);
    EditText limit=numeric(f,"Total budget in BDT (optional)","8000",true);
    Spinner storage=select(f,"Storage / shopping frequency",new String[]{"No refrigerator / shop daily","Small refrigerator / small batches","Larger refrigerator / frequent shopping"});storage.setSelection(1);
    CheckBox food=check(f,"Rice, dal, spices, vegetables and fruit",true);
    CheckBox animal=check(f,"Fish, chicken and eggs",true);
    CheckBox dairy=check(f,"Milk and yogurt",true);
    CheckBox care=check(f,"Hand wash and personal care",true);
    Spinner wash=select(f,"Bathing preference",new String[]{"Soap / bathing bar","Body wash"});
    CheckBox cleaning=check(f,"Dishwashing, laundry and household cleaning",true);
    Spinner dish=select(f,"Dishwashing preference",new String[]{"Vim / dishwashing bar","Dishwashing liquid"});
    CheckBox baby=check(f,"Baby diapers (one child; edit as needed)",false);
    CheckBox sanitary=check(f,"Sanitary pads (optional; edit as needed)",false);
    add(f,text(a,"Editable average-use estimates, not a dietary prescription. Household supplies use separate consumption rates. Fresh purchases are split into smaller batches; follow actual expiry labels and refrigeration instructions.",11,false,MUTED));
    showModernSheet(a,"profile",MINT_SOFT,EMERALD_MID,"Family Essentials","Food and everyday household needs",f,"Calculate list",()->{
      int n=integer(people,1,20,"Family size"),d=integer(days,1,60,"Days");long b=budget(limit);
      GroceryPlanner planner=new HouseholdPlanner(n,d,storage.getSelectedItemPosition(),food.isChecked(),animal.isChecked(),dairy.isChecked(),care.isChecked(),cleaning.isChecked(),wash.getSelectedItemPosition()==0,dish.getSelectedItemPosition()==0,baby.isChecked(),sanitary.isChecked());
      showPlan(a,new PlannerDraft("Family Essentials · "+n+" people / "+d+" days",b,planner.generate()),0);
    });
  }

  private static void budgetDialog(StoreActivity a) {
    LinearLayout f=column(a);EditText max=numeric(f,"Maximum grocery budget (BDT)","1000",true);
    add(f,budgetPresetRow(a,max,"500","1000","2000","3000"));
    EditText people=numeric(f,"People","4",false),days=numeric(f,"Days of essentials","2",false);
    add(f,text(a,"Prioritizes rice, dal, oil, vegetables and protein. Select the quantities that fit the budget; unavailable and unaffordable needs remain visible.",11,false,MUTED));
    showModernSheet(a,"wallet",MINT_SOFT,EMERALD_MID,"Budget Rescue","Build an affordable basket",f,"Build basket",()->{
      long b=PlannerEngine.cents(number(max,"budget"));int n=integer(people,1,20,"People"),d=integer(days,1,7,"Days");double scale=n*d;
      List<Need> needs=Arrays.asList(new Need("rice",220*scale,"g"),new Need("lentils",40*scale,"g"),new Need("oil",18*scale,"ml"),new Need("salt",3*scale,"g"),new Need("egg",0.5*scale,"pc"),new Need("potato",60*scale,"g"),new Need("onion",30*scale,"g"),new Need("carrot",40*scale,"g"),new Need("tomato",40*scale,"g"),new Need("banana",0.5*scale,"pc"));
      showPlan(a,new PlannerDraft("Budget Rescue · "+n+" people / "+d+" days",b,needs),0);
    });
  }

  private static void pantryDialog(StoreActivity a){
    LinearLayout f=column(a);List<JSONObject> items=Json.list(a.data(),"pantry");
    add(f,text(a,"Track what you already have. Only usable, matching quantities are deducted from plans. Pantry changes are saved to your current account.",11,false,MUTED));gap(f,8);
    if(items.isEmpty())add(f,text(a,"Your pantry is empty. Add groceries or household items.",13,false,MUTED));
    for(JSONObject item:items){
      LinearLayout c=card(a);add(c,text(a,item.optString("name"),14,true,INK));
      add(c,text(a,item.optString("quantity")+" "+item.optString("unit")+(expiry(item).isEmpty()?" · No expiry recorded":" · Best before "+expiry(item)),12,false,MUTED));
      LinearLayout buttons=row(a);buttons.addView(link(a,"Edit / consume",()->editPantry(a,item)),new LinearLayout.LayoutParams(0,-2,1));
      buttons.addView(link(a,"Remove",()->confirmPantryDelete(a,item)),new LinearLayout.LayoutParams(0,-2,1));add(c,buttons);add(f,c);gap(f,8);
    }
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"My Pantry",items.size()+" recorded items",f,"Add item",()->editPantry(a,new JSONObject()));
  }
  private static void confirmPantryDelete(StoreActivity a,JSONObject item){
    LinearLayout f=column(a);add(f,text(a,"Remove "+item.optString("name")+" from your pantry?",14,false,INK));
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Remove pantry item","This does not affect store inventory",f,"Remove",()->sheetTask(a,"Removing item...",()->a.repository().mutate("pantry.delete",Json.obj("id",item.optString("id"))),receipt->{closeSheet();a.navigate("Planner");pantryDialog(a);a.toast(receipt.optBoolean("refresh_pending")?"Removed; refresh pending.":"Pantry item removed.");}));
  }
  private static void editPantry(StoreActivity a,JSONObject item){
    LinearLayout f=column(a);EditText name=input(f,"Ingredient or household product",item.optString("name"));
    EditText qty=numeric(f,"Quantity remaining",item.optString("quantity","1"),true);
    String[] choices={"g","kg","ml","L","pc","dozen"};Spinner units=select(f,"Unit",choices);
    units.setSelection(Math.max(0,Arrays.asList(choices).indexOf(item.optString("unit"))));
    EditText exp=input(f,"Best before YYYY-MM-DD (optional)",expiry(item));
    final String pantryId=item.optString("id").isEmpty()?UUID.randomUUID().toString():item.optString("id");
    add(f,text(a,"Use Edit to record consumption, or Remove when finished. Items past their recorded date will not be counted in plans.",11,false,MUTED));
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Pantry item","Record what is at home",f,"Save item",()->{
      String n=Json.required(name.getText().toString(),"Name");if(n.length()>100)throw new IllegalArgumentException("Use a shorter name.");
      PlannerEngine.Measure m=PlannerEngine.normalize(number(qty,"quantity"),units.getSelectedItem().toString());
      if(m.amount()>100000)throw new IllegalArgumentException("Maximum pantry quantity is 100,000 base units.");
      String date=exp.getText().toString().trim();if(!date.isEmpty())LocalDate.parse(date);
      JSONObject payload=Json.obj("id",pantryId,"name",n,"quantity",m.amount(),"unit",m.unit(),"expiry",date);
      sheetTask(a,"Saving pantry item...",()->a.repository().mutate("pantry.save",payload),receipt->{closeSheet();a.navigate("Planner");pantryDialog(a);a.toast(receipt.optBoolean("refresh_pending")?"Saved; refresh pending.":"Pantry item saved.");});
    });
  }
  private static LocalDate expiryDate(JSONObject item){try{return LocalDate.parse(expiry(item));}catch(RuntimeException e){return LocalDate.MAX;}}
  private static void freshnessDialog(StoreActivity a){
    List<JSONObject> items=Json.list(a.data(),"pantry");items.sort(Comparator.comparing(PlannerScreen::expiryDate));
    LinearLayout f=column(a);add(f,text(a,"Recorded dates are reminders, not guarantees of food safety. Follow product labels and storage instructions; do not use spoiled items.",11,false,MUTED));gap(f,10);
    if(items.isEmpty())add(f,text(a,"No pantry items yet.",13,false,MUTED));
    for(JSONObject item:items){
      LocalDate date=expiryDate(item);long d=date.equals(LocalDate.MAX)?Long.MAX_VALUE:ChronoUnit.DAYS.between(LocalDate.now(),date);
      String status=d==Long.MAX_VALUE?"No valid date recorded":d<0?"Past recorded date — excluded from plan":d==0?"Recorded date is today":d<=3?"Due in "+d+" days":"Best before "+date;
      LinearLayout c=card(a);add(c,text(a,item.optString("name")+" · "+item.optString("quantity")+" "+item.optString("unit"),13,true,INK));
      add(c,text(a,status,11,true,d<=3?0xffc85a32:MUTED));add(c,link(a,"Edit pantry item",()->editPantry(a,item)));add(f,c);gap(f,6);
    }
    action(f,"Plan smaller fresh purchases",()->familyDialog(a));
    action(f,"Manage my pantry",()->pantryDialog(a));
    showModernSheet(a,"leaf",MINT_SOFT,EMERALD_MID,"Freshness Basket","Expiry reminders and shopping schedule",f,null,null);
  }

  private static PlannerEngine.Result calculate(JSONObject data,List<Need> needs,LocalDate today,boolean prioritizeCost){
    Map<Long,Integer> cart=new HashMap<>();for(JSONObject c:Json.list(data,"cart"))cart.merge(c.optLong("product_id"),c.optInt("quantity"),Integer::sum);
    List<PlannerEngine.Product> products=new ArrayList<>();
    for(JSONObject p:Json.list(data,"products")){
      if(!p.optBoolean("active",true)||p.optInt("stock")<=0
          ||p.optBoolean("sample_price")||p.optBoolean("sample_stock"))continue;
      try{long id=p.optLong("id");products.add(new PlannerEngine.Product(id,p.optString("name"),p.optString("category"),p.optString("unit"),PlannerEngine.cents(p.optDouble("price",Double.NaN)),p.optInt("stock"),cart.getOrDefault(id,0)));}catch(RuntimeException ignored){}
    }
    List<PlannerEngine.Pantry> pantry=new ArrayList<>();
    for(JSONObject p:Json.list(data,"pantry"))try{
      PlannerEngine.Measure m=PlannerEngine.normalize(p.optDouble("quantity",Double.NaN),p.optString("unit"));
      pantry.add(new PlannerEngine.Pantry(p.optString("name"),m.amount(),m.unit(),expiry(p)));
    }catch(RuntimeException ignored){}
    return PlannerEngine.plan(needs,products,pantry,today,prioritizeCost);
  }
  private record Selection(PlannerEngine.Line line,CheckBox check,EditText quantity){}
  private record CartEntry(long id,int quantity,long price,String unit){}
  private static final class CartSubmission {
    final String requestId=UUID.randomUUID().toString();
    String signature="";volatile boolean attempted;
  }
  private static List<CartEntry> selection(List<Selection> rows){
    Map<Long,CartEntry> entries=new LinkedHashMap<>();
    for(Selection s:rows){if(!s.check().isChecked())continue;
      int q=integer(s.quantity(),1,s.line().packs(),"Packs");PlannerEngine.Product p=s.line().product();CartEntry old=entries.get(p.id());
      entries.put(p.id(),new CartEntry(p.id(),q+(old==null?0:old.quantity()),p.priceCents(),p.pack()));
    }
    return new ArrayList<>(entries.values());
  }
  private static long selectedCost(List<CartEntry> entries){long total=0;for(CartEntry e:entries)total+=e.price()*e.quantity();return total;}

  private static void showPlan(StoreActivity a,PlannerDraft draft,int day){
    PlannerDraft current=draft.current();JSONObject snapshot=a.data();
    // Calculate large lists off the UI thread, using an immutable snapshot.
    sheetTask(a,"Matching pantry and store packs...",()->calculate(snapshot,current.needs,current.anchor,current.budget>0),result->renderPlan(a,current,result,day));
  }
  private static void renderPlan(StoreActivity a,PlannerDraft draft,PlannerEngine.Result result,int day){
    LinearLayout f=column(a);
    add(f,text(a,"Matched packs only: "+cost(result.nowCents()+result.laterCents()),15,true,isDark()?INK:EMERALD_DARK));
    add(f,text(a,"Today: "+cost(result.nowCents())+" · Later: "+cost(result.laterCents()),12,false,MUTED));
    if(draft.budget>0)add(f,text(a,"Budget: "+cost(draft.budget)+(result.nowCents()+result.laterCents()>draft.budget?" · Full plan exceeds budget":" · Matched packs within budget"),12,true,result.nowCents()+result.laterCents()>draft.budget?0xffc85a32:EMERALD_MID));
    add(f,text(a,"Estimate excludes delivery, unavailable items and catalog items awaiting price/stock review. Current cart is not treated as pantry. Future stock/price is not guaranteed; only today's selected packs can be added.",11,false,MUTED));
    gap(f,8);
    TreeMap<Integer,List<PlannerEngine.Coverage>> groups=new TreeMap<>();
    for(PlannerEngine.Coverage c:result.rows())groups.computeIfAbsent(c.need().day(),d->new ArrayList<>()).add(c);
    int shortageCount=0;for(PlannerEngine.Coverage c:result.rows())if(c.shortage()>1e-7)shortageCount++;
    if(shortageCount>0)add(f,text(a,shortageCount+" requirements are partly or fully unavailable. Review shortages before buying.",12,true,0xffc85a32));
    final int reviewDay=groups.containsKey(day)?day:groups.firstKey();
    if(shortageCount>0){
      add(f,text(a,"Missing quantities are excluded from the total. Add them to your shopping list or edit the ingredient names and units.",12,false,MUTED));
      action(f,"Review missing ingredients",()->{
        LinearLayout missing=column(a);
        for(PlannerEngine.Coverage row:result.rows())if(row.shortage()>1e-7){
          Need need=row.need();
          add(missing,text(a,dayLabel(draft.anchor,need.day())+" · "+need.key()+" · "+PlannerEngine.format(row.shortage(),need.unit()),13,false,INK));
        }
        showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Missing ingredients","Not included in your cart",missing,"Back to plan",()->renderPlan(a,draft,result,reviewDay));
      });
    }
    if(!groups.containsKey(day))day=groups.keySet().iterator().next();
    final int selectedDay=day;
    if(groups.size()>1){
      List<Integer> dates=new ArrayList<>(groups.keySet());String[] values=new String[dates.size()];
      for(int i=0;i<dates.size();i++)values[i]=dayLabel(draft.anchor,dates.get(i));
      Spinner batch=select(f,"Shopping schedule",values);batch.setSelection(dates.indexOf(day));
      batch.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){int next=dates.get(pos);if(next!=selectedDay)renderPlan(a,draft,result,next);}public void onNothingSelected(AdapterView<?> p){}});
    }
    add(f,text(a,dayLabel(draft.anchor,day),15,true,INK));gap(f,6);
    List<Selection> selections=new ArrayList<>();long remaining=draft.budget==0?Long.MAX_VALUE:draft.budget;
    for(PlannerEngine.Coverage c:groups.get(day)){
      LinearLayout box=card(a);Need n=c.need();add(box,text(a,label(n),13,true,INK));
      if(c.pantry()>1e-7)add(box,text(a,"From pantry: "+PlannerEngine.format(c.pantry(),n.unit()),11,true,EMERALD_MID));
      if(c.shortage()>1e-7){
        String reason=c.lines().isEmpty()?"No eligible pack in stock for this unit.":"Available stock covers only part of this amount.";
        add(box,text(a,"Missing: "+PlannerEngine.format(c.shortage(),n.unit())+" · "+reason,11,true,0xffc85a32));
      }
      for(PlannerEngine.Line line:c.lines()){
        PlannerEngine.Product p=line.product();
        add(box,text(a,p.name()+" · "+line.packs()+" × "+p.pack()+" · "+cost(line.cost()),12,false,INK));
        double extra=line.packAmount()*line.packs()-line.covered();if(extra>1e-7)add(box,text(a,"Pack rounding: "+PlannerEngine.format(extra,n.unit())+" extra; check storage before buying.",10,false,MUTED));
        if(day==0){
          int q=(int)Math.min(line.packs(),remaining/p.priceCents());
          LinearLayout pick=row(a);CheckBox selected=new CheckBox(a);selected.setText("Add packs");selected.setTextColor(INK);selected.setChecked(q>0);pick.addView(selected,new LinearLayout.LayoutParams(0,-2,1));
          EditText count=field(a,"Packs");count.setInputType(InputType.TYPE_CLASS_NUMBER);count.setText(String.valueOf(Math.max(1,q)));pick.addView(count,new LinearLayout.LayoutParams(dp(a,70),-2));
          add(box,pick);selections.add(new Selection(line,selected,count));remaining-=q*p.priceCents();
        }
      }
      if(c.lines().isEmpty()&&c.shortage()<1e-7)add(box,text(a,"Already covered by pantry",11,true,EMERALD_MID));
      add(f,box);gap(f,6);
    }
    TextView selectedTotal=text(a,"",13,true,isDark()?INK:EMERALD_DARK);if(day==0)add(f,selectedTotal);
    Runnable update=()->{try{long sum=selectedCost(selection(selections));selectedTotal.setText("Selected today: "+cost(sum)+(draft.budget>0&&sum>draft.budget?" · Over budget":""));}catch(RuntimeException ex){selectedTotal.setText("Enter valid selected pack quantities.");}};
    for(Selection s:selections){s.check().setOnCheckedChangeListener((v,c)->update.run());s.quantity().addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){}public void onTextChanged(CharSequence s,int start,int before,int count){update.run();}public void afterTextChanged(android.text.Editable e){}});}
    update.run();
    action(f,"Edit requirements for this day",()->editNeeds(a,draft,selectedDay));
    action(f,"Save shopping list",()->saveList(a,draft,false));
    if(!draft.id.isEmpty())action(f,"Save as a new copy",()->saveList(a,draft,true));
    action(f,"View current cart",()->{closeSheet();a.navigate("Cart");});
    action(f,"Refresh store and replan",()->sheetTask(a,"Refreshing prices and stock...",()->a.repository().refresh(),snapshot->showPlan(a,draft,selectedDay)));
    if(day>0)add(f,text(a,"Save this schedule and reopen on the planned date. Future batches are never ordered automatically.",11,true,MUTED));
    boolean canAdd=day==0&&!selections.isEmpty();
    CartSubmission submission=new CartSubmission();
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,draft.title,"Review quantities, stock and budget",f,canAdd?"Add selected to cart":null,canAdd?()->addSelected(a,draft,selections,submission):null);
  }
  private static void addSelected(StoreActivity a,PlannerDraft draft,List<Selection> selections,CartSubmission submission){
    List<CartEntry> chosen=selection(selections);if(chosen.isEmpty())throw new IllegalArgumentException("Select at least one pack.");
    if(chosen.size()>100)throw new IllegalArgumentException("The cart supports up to 100 different products.");
    long total=selectedCost(chosen);if(draft.budget>0&&total>draft.budget)throw new IllegalArgumentException("Selected packs exceed the budget. Reduce quantities or edit the budget.");
    String signature=chosen.toString();
    if(submission.attempted&&!submission.signature.equals(signature))throw new IllegalStateException("A prior submission may have succeeded. Check Cart before changing your selection.");
    submission.signature=signature;
    sheetTask(a,"Checking stock and adding to cart...",()->{
      JSONObject latest=a.repository().refresh();Map<Long,Integer> already=new HashMap<>();
      for(JSONObject c:Json.list(latest,"cart"))already.merge(c.optLong("product_id"),c.optInt("quantity"),Integer::sum);
      JSONArray items=new JSONArray();
      for(CartEntry e:chosen){JSONObject product=Json.find(latest,"products","id",e.id());
        // Only preflight a new attempt. A retry must reach the existing server receipt
        // lookup even if the earlier committed request changed the current cart.
        if(!submission.attempted){
          if(product.length()==0||!product.optBoolean("active",true)||already.getOrDefault(e.id(),0)+e.quantity()>Math.min(99,product.optInt("stock")))throw new IllegalStateException("Stock changed. Refresh and replan before adding.");
          if(e.price()!=PlannerEngine.cents(product.optDouble("price",Double.NaN))||!e.unit().equals(product.optString("unit")))throw new IllegalStateException("A price or pack changed. Refresh and review your plan.");
        }
        items.put(Json.obj("product_id",e.id(),"quantity",e.quantity()));
      }
      submission.attempted=true;
      try{return a.repository().addPlannerCart(items,submission.requestId);}
      catch(Exception e){throw new IllegalStateException("Cart update not confirmed. Check Cart before retrying. "+a.friendlyError(e),e);}
    },receipt->{closeSheet();a.navigate("Cart");a.toast(receipt.optBoolean("refresh_pending")?"Cart update confirmed; refresh the cart.":chosen.size()+" selected products added to your cart.");});
  }

  private static EditText multiline(LinearLayout f,String label,String value){
    EditText e=input(f,label,value);e.setSingleLine(false);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);e.setMinLines(4);e.setGravity(Gravity.TOP);return e;
  }
  private static List<Need> parseManual(String lines,int day){
    List<Need> out=new ArrayList<>();for(String line:lines.split("\\r?\\n")){
      if(line.trim().isEmpty())continue;String[] p=line.split("\\|",-1);
      if(p.length<3||p.length>4)throw new IllegalArgumentException("Each line: name | quantity | unit | optional days covered.");
      out.add(new Need(p[0].trim(),Double.parseDouble(p[1].trim()),p[2].trim(),day,p.length==4?Integer.parseInt(p[3].trim()):1));
    }return out;
  }
  private static void appendRequirementForm(StoreActivity a,LinearLayout f,EditText list){
    LinearLayout editor=card(a);add(editor,text(a,"Add a requirement",13,true,INK));
    EditText name=input(editor,"Item name","");EditText quantity=numeric(editor,"Quantity","1",true);
    Spinner unit=select(editor,"Unit",new String[]{"g","kg","ml","L","pc","dozen"});
    action(editor,"Add item to list",()->{
      Need n=new Need(Json.required(name.getText().toString(),"Item name"),number(quantity,"quantity"),unit.getSelectedItem().toString());
      String current=list.getText().toString().trim();
      list.setText((current.isEmpty()?"":current+"\n")+n.key()+" | "+java.math.BigDecimal.valueOf(n.amount()).stripTrailingZeros().toPlainString()+" | "+n.unit());
      name.setText("");quantity.setText("1");a.toast("Requirement added.");
    });add(f,editor);
  }
  private static void manualList(StoreActivity a,String title,long budget){
    LinearLayout f=column(a);EditText name=input(f,"List name",title.isEmpty()?"My shopping list":title.length()>100?title.substring(0,100):title);
    EditText max=numeric(f,"Budget BDT (optional)",budget==0?"":String.valueOf(budget/100.0),true);
    EditText lines=multiline(f,"One item per line","");
    add(f,text(a,"Use the item form below, or edit the lines directly. Example: rice | 2 | kg",11,false,MUTED));
    appendRequirementForm(a,f,lines);
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Manual shopping list","Add your own requirements",f,"Review list",()->showPlan(a,new PlannerDraft(Json.required(name.getText().toString(),"List name"),budget(max),parseManual(lines.getText().toString(),0)),0));
  }
  private static void editNeeds(StoreActivity a,PlannerDraft draft,int day){
    LinearLayout f=column(a);StringBuilder original=new StringBuilder();List<Need> other=new ArrayList<>();
    for(Need n:draft.needs){if(n.day()!=day)other.add(n);else original.append(n.key()).append(" | ").append(java.math.BigDecimal.valueOf(n.amount()).stripTrailingZeros().toPlainString()).append(" | ").append(n.unit()).append(" | ").append(n.span()).append('\n');}
    EditText list=multiline(f,"Requirements — remove completed/unwanted lines",original.toString().trim());
    EditText due=numeric(f,"Buy in days (0 = today)",String.valueOf(day),false);
    EditText max=numeric(f,"Whole-plan budget BDT (optional)",draft.budget==0?"":String.valueOf(draft.budget/100.0),true);
    add(f,text(a,"One line per item: name | quantity | unit | days covered. You can add, remove, or adjust any requirement and move this batch to a different date.",11,false,MUTED));
    appendRequirementForm(a,f,list);
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Edit requirements",dayLabel(draft.anchor,day),f,"Recalculate",()->{
      int next=integer(due,0,60,"Shopping day");List<Need> updated=new ArrayList<>(other);updated.addAll(parseManual(list.getText().toString(),next));
      showPlan(a,draft.changed(updated,budget(max)),next);
    });
  }
  private static void saveList(StoreActivity a,PlannerDraft draft,boolean copy){
    LinearLayout f=column(a);String suggested=copy?draft.title+" copy":draft.title;if(suggested.length()>100)suggested=suggested.substring(0,100);
    EditText title=input(f,"Shopping list name",suggested);
    final String saveId=copy||draft.id.isEmpty()?UUID.randomUUID().toString():draft.id;
    add(f,text(a,"Saves the intended quantities and dates (not fixed prices or reservations). Reopening recalculates against current pantry and store stock. Lists stay on this device if cloud lists are unavailable.",11,false,MUTED));
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Save shopping list","Keep it for later",f,"Save",()->{
      String id=saveId;
      PlannerDraft saved=draft.renamed(id,Json.required(title.getText().toString(),"List name"));
      sheetTask(a,"Saving shopping list...",()->{
        JSONObject receipt=a.repository().plannerSave(id,saved.json());if(!receipt.optBoolean("ok"))throw new IllegalStateException("List save not confirmed.");return receipt;
      },receipt->{a.toast("Shopping list saved.");savedLists(a);});
    });
  }
  private static void savedLists(StoreActivity a){
    sheetTask(a,"Loading saved lists...",()->a.repository().plannerLists(),response->{
      LinearLayout f=column(a);List<JSONObject> lists=Json.list(response,"lists");
      add(f,text(a,"Reopen a list to edit quantities or remove completed requirements. Prices, pantry and stock are matched again; overdue items are not automatically marked purchased.",11,false,MUTED));gap(f,8);
      if(response.optBoolean("local"))add(f,text(a,"Saved on this device only",12,true,MUTED));
      if(lists.isEmpty())add(f,text(a,"No saved shopping lists yet.",13,false,MUTED));
      for(JSONObject item:lists){
        String id=item.optString("id");LinearLayout c=card(a);add(c,text(a,item.optString("title"),14,true,INK));add(c,text(a,"Schedule from "+item.optString("anchor"),11,false,MUTED));
        LinearLayout buttons=row(a);buttons.addView(link(a,"Open / edit",()->openList(a,id,false)),new LinearLayout.LayoutParams(0,-2,1));buttons.addView(link(a,"Duplicate",()->openList(a,id,true)),new LinearLayout.LayoutParams(0,-2,1));buttons.addView(link(a,"Delete",()->deleteList(a,id,item.optString("title"))),new LinearLayout.LayoutParams(0,-2,1));add(c,buttons);add(f,c);gap(f,6);
      }
      showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Saved shopping lists",lists.size()+" lists",f,"New list",()->manualList(a,"",0));
    });
  }
  private static void openList(StoreActivity a,String id,boolean copy){sheetTask(a,"Opening list...",()->PlannerDraft.parse(id,Json.object(a.repository().plannerGet(id),"plan")),draft->{if(copy)saveList(a,draft,true);else showPlan(a,draft,0);});}
  private static void deleteList(StoreActivity a,String id,String title){
    LinearLayout f=column(a);add(f,text(a,"Delete the saved list ‘"+title+"’? Your cart and pantry are unchanged.",13,false,INK));
    showModernSheet(a,"pantry",MINT_SOFT,EMERALD_MID,"Delete list","Remove saved plan",f,"Delete",()->sheetTask(a,"Deleting shopping list...",()->{
      JSONObject receipt=a.repository().plannerDelete(id);if(!receipt.optBoolean("ok"))throw new IllegalStateException("List deletion not confirmed.");return receipt;
    },receipt->{a.toast("List deleted.");savedLists(a);}));
  }
}
