package bd.edu.smartstore.screens.account;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import bd.edu.smartstore.data.Json;
import bd.edu.smartstore.ui.StoreActivity;
import bd.edu.smartstore.ui.components.Lang;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Order updates and store activity notifications screen with status-coded badges. */
public final class NotificationsScreen {
  private NotificationsScreen() {}

  private static int statusColor(String status) {
    String s = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
    if (s.contains("CANCEL") || s.contains("FAIL")) return 0xFFD32F2F;
    if (s.contains("NEW") || s.contains("PEND")) return 0xFFD97706;
    if (s.contains("PACK") || s.contains("SHIP") || s.contains("WAY")) return 0xFF0284C7;
    return FOREST;
  }

  private static int statusBg(String status) {
    if (isDark()) return SURFACE_ALT;
    String s = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
    if (s.contains("CANCEL") || s.contains("FAIL")) return 0xFFFFEBEE;
    if (s.contains("NEW") || s.contains("PEND")) return 0xFFFFF3E0;
    if (s.contains("PACK") || s.contains("SHIP") || s.contains("WAY")) return 0xFFE3F2FD;
    return 0xFFE8F5E9;
  }

  public static View build(StoreActivity a) {
    LinearLayout p = column(a);

    // Compact header with ← Back pill
    LinearLayout topRow = row(a);
    TextView back = text(a, Lang.tr(a, "← Home", "← হোম"), 13, true, FOREST);
    back.setPadding(dp(a, 12), dp(a, 7), dp(a, 14), dp(a, 7));
    back.setBackground(outlined(a, SURFACE_SOLID, LINE, 16));
    attachPressScale(back);
    back.setOnClickListener(v -> a.navigate("Home"));
    topRow.addView(back);
    add(p, topRow);
    gap(p, 10);

    title(
        p,
        Lang.tr(a, "Notifications", "নোটিফিকেশন"),
        Lang.tr(a, "Order updates and important store activity.", "অর্ডার আপডেট ও স্টোরের জরুরি তথ্য।"));

    List<JSONObject> orders = Json.list(a.data(), "orders");
    int shown = 0;
    for (JSONObject order : orders) {
      if (shown++ >= 12) break;
      LinearLayout card = card(a);
      attachPressScale(card);
      String rawStatus = order.optString("status", "NEW").replace('_', ' ');
      int sCol = statusColor(rawStatus);
      int sBg = statusBg(rawStatus);

      LinearLayout head = row(a);
      head.addView(
          text(a, Lang.tr(a, "Order #", "অর্ডার #") + order.optLong("id"), 15, true, INK),
          new LinearLayout.LayoutParams(0, -2, 1f));

      TextView badge = text(a, rawStatus.toUpperCase(Locale.ROOT), 10.5f, true, sCol);
      badge.setPadding(dp(a, 10), dp(a, 4), dp(a, 10), dp(a, 4));
      badge.setBackground(round(a, sBg, 12));
      badge.setGravity(Gravity.CENTER);
      head.addView(badge);
      add(card, head);

      gap(card, 7);
      LinearLayout foot = row(a);
      String dateStr = order.optString("created_at", "");
      if (dateStr.length() > 10) dateStr = dateStr.substring(0, 10);
      foot.addView(
          text(a, Lang.tr(a, "Total: ", "মোট: ") + money(order.optDouble("total")), 13, true, FOREST),
          new LinearLayout.LayoutParams(0, -2, 1f));
      if (!dateStr.isEmpty()) {
        foot.addView(text(a, dateStr + "  ›", 11.5f, false, MUTED));
      } else {
        foot.addView(text(a, Lang.tr(a, "View ›", "দেখুন ›"), 11.5f, true, MUTED));
      }
      add(card, foot);

      card.setOnClickListener(v -> a.navigate("Orders"));
      add(p, card);
      gap(p, 9);
    }

    if (shown == 0) {
      LinearLayout empty = card(a);
      empty.setBackground(round(a, MINT, 18));
      add(empty, text(a, Lang.tr(a, "You're all caught up", "কোনো নতুন আপডেট নেই"), 17, true, INK));
      gap(empty, 6);
      add(empty, text(a, Lang.tr(a, "New order updates will appear here.", "নতুন অর্ডার আপডেট এখানে দেখাবে।"), 12, false, MUTED));
      add(p, empty);
    }
    return p;
  }
}
