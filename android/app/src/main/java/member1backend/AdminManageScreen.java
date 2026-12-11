package member1backend;

import static member5core.Ui.*;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import bd.edu.smartstore.BuildConfig;
import member5core.StoreActivity;
import org.json.JSONObject;

/** Grouped, phone-sized management hub with a visible session exit and connection check. */
public final class AdminManageScreen {
  private AdminManageScreen() {}

  public static View build(StoreActivity a) {
    LinearLayout page = column(a);
    add(page, AdminDesign.header(a, "Manage", "Your store, team records and preferences"));
    if (!AdminUi.authorized(a)) { AdminUi.empty(page, "Administrator access is required."); return page; }
    JSONObject profile = Json.object(a.data(), "profile");
    LinearLayout identity = AdminDesign.panel(a);
    LinearLayout identityRow = row(a);
    View avatar = AdminDesign.icon(a, "profile", FOREST);
    avatar.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
    avatar.setBackground(round(a, MINT, 18));
    identityRow.addView(avatar, new LinearLayout.LayoutParams(dp(a, 52), dp(a, 52)));
    LinearLayout contact = column(a);
    add(contact, text(a, profile.optString("name", "Store administrator"), 17, true, INK));
    gap(contact, 4);
    add(contact, text(a, profile.optString("email"), 12, false, MUTED));
    LinearLayout.LayoutParams contactParams = new LinearLayout.LayoutParams(0, -2, 1);
    contactParams.leftMargin = dp(a, 12);
    identityRow.addView(contact, contactParams);
    add(identity, identityRow);
    gap(identity, 14);
    LinearLayout roleRow = row(a);
    roleRow.addView(AdminDesign.badge(a, "Administrator", FOREST), new LinearLayout.LayoutParams(-2, -2));
    TextView edition = text(a, AdminDesign.EDITION + " · " + BuildConfig.VERSION_NAME, 11, false, MUTED);
    edition.setGravity(Gravity.RIGHT);
    roleRow.addView(edition, new LinearLayout.LayoutParams(0, -2, 1));
    add(identity, roleRow);
    add(page, identity);

    AdminDesign.section(page, "Store operations", "", null);
    LinearLayout operations = group(a);
    entry(a, operations, "Purchases & payments", "Receive goods and track supplier dues", "cart", AdminDesign.BLUE, () -> a.navigate("AdminPurchases"), true);
    entry(a, operations, "Suppliers", "Contacts and supply partners", "suppliers", AdminDesign.PURPLE, () -> a.navigate("AdminSuppliers"), true);
    entry(a, operations, "Operating expenses", "Bills, delivery and store costs", "expense", AdminDesign.AMBER, () -> a.navigate("AdminExpenses"), false);
    add(page, operations);

    AdminDesign.section(page, "Catalog & customers", "", null);
    LinearLayout catalog = group(a);
    entry(a, catalog, "Categories", "Product departments and subcategories", "category", AdminDesign.PURPLE, () -> AdminInventoryScreens.categories(a), true);
    entry(a, catalog, "Customers", "Contacts and purchase history", "customers", AdminDesign.BLUE, () -> a.navigate("AdminCustomers"), true);
    entry(a, catalog, "Home banners", "Store promotions and product links", "banner", AdminDesign.TEAL, () -> AdminScreens.banners(a), false);
    add(page, catalog);
    gap(page, 10);
    LinearLayout returns = group(a);
    entry(a, returns, "Eco containers & returns", "Verify returns and record deposit payouts", "wallet", AdminDesign.TEAL,
        () -> member2account.EcoWalletScreen.admin(a), false);
    add(page, returns);

    AdminDesign.section(page, "History & settings", "", null);
    LinearLayout settings = group(a);
    entry(a, settings, "Stock history", "Receipts, adjustments and returns", "stock", AdminDesign.TEAL, () -> a.navigate("AdminStockHistory"), true);
    entry(a, settings, "Activity log", "Recorded changes and actions", "clock", AdminDesign.AMBER, () -> a.navigate("AdminAudit"), true);
    entry(a, settings, "Store details", "Contact, address and opening hours", "settings", FOREST, () -> AdminScreens.settings(a), true);
    entry(a, settings, "My account", "Profile, appearance and access", "profile", AdminDesign.BLUE, () -> a.navigate("AdminAccount"), false);
    add(page, settings);

    AdminDesign.section(page, "Connection", "", null);
    LinearLayout connection = AdminDesign.panel(a);
    add(connection, text(a, "Check the admin service", 15, true, INK));
    gap(connection, 5);
    add(connection, text(a, "Uses your current signed-in account to check whether store records can load.", 12, false, MUTED));
    gap(connection, 12);
    LinearLayout status = column(a);
    add(connection, AdminDesign.action(a, "Check connection", "refresh", false, () ->
        AdminUi.load(a, status, "products", Json.obj("limit", 1, "offset", 0), result -> {
          add(status, AdminDesign.badge(a, "Admin service connected", FOREST));
          gap(status, 8);
          add(status, text(a, result.optInt("total") + " products available in this store.", 13, false, MUTED));
        })));
    gap(connection, 12);
    add(connection, status);
    add(page, connection);
    gap(page, 22);
    add(page, AdminDesign.action(a, "Logout", "logout", false, () -> AdminDesign.logout(a)));
    gap(page, 8);
    return page;
  }

  private static LinearLayout group(Context context) {
    LinearLayout view = AdminDesign.panel(context);
    view.setPadding(dp(context, 14), dp(context, 3), dp(context, 14), dp(context, 3));
    return view;
  }

  private static void entry(StoreActivity a, LinearLayout parent, String name, String subtitle,
      String glyph, int color, Runnable action, boolean divider) {
    LinearLayout row = row(a);
    row.setMinimumHeight(dp(a, 76));
    row.setPadding(0, dp(a, 13), 0, dp(a, 13));
    View icon = AdminDesign.icon(a, glyph, color);
    icon.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
    icon.setBackground(round(a, AdminDesign.tint(color), 12));
    row.addView(icon, new LinearLayout.LayoutParams(dp(a, 40), dp(a, 40)));
    LinearLayout text = column(a);
    add(text, text(a, name, 14, true, INK)); gap(text, 4);
    add(text, text(a, subtitle, 12, false, MUTED));
    LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, -2, 1);
    textParams.leftMargin = dp(a, 12); textParams.rightMargin = dp(a, 6);
    row.addView(text, textParams);
    row.addView(AdminDesign.icon(a, "chevron", MUTED), new LinearLayout.LayoutParams(dp(a, 16), dp(a, 16)));
    row.setFocusable(true); row.setContentDescription(name + ". " + subtitle);
    row.setOnClickListener(v -> action.run()); attachPressScale(row);
    add(parent, row);
    if (divider) {
      View line = new View(a); line.setBackgroundColor(LINE);
      LinearLayout.LayoutParams lineParams = new LinearLayout.LayoutParams(-1, dp(a, 1));
      lineParams.leftMargin = dp(a, 52); parent.addView(line, lineParams);
    }
  }
}
