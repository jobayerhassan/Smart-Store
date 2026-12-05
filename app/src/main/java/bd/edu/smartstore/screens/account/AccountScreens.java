package bd.edu.smartstore.screens.account;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.animation.ValueAnimator;
import android.app.DatePickerDialog;
import android.content.*;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.InputType;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;

import bd.edu.smartstore.BuildConfig;
import bd.edu.smartstore.data.Json;
import bd.edu.smartstore.data.StoreRepository;
import bd.edu.smartstore.ui.ArtView;
import bd.edu.smartstore.ui.StoreActivity;
import bd.edu.smartstore.ui.components.*;

import java.io.File;
import java.util.*;
import org.json.*;

public final class AccountScreens {
  private AccountScreens() {}

  public static View login(StoreActivity a) {
    return LoginScreen.build(a);
  }

  public static void connect(StoreActivity a) {
    LinearLayout f = card(a);
    add(
        f,
        text(
            a,
            "Use the Project URL and Publishable key from your Supabase project. The secret key is"
                + " never needed here.",
            13,
            false,
            MUTED));
    gap(f, 18);
    EditText url = input(f, "Project URL", a.repository().projectUrl());
    url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
    EditText key = input(f, "Publishable key (sb_publishable_…)", "");
    a.showDialog(
        "Connect store",
        f,
        "Save",
        () -> {
          String u = url.getText().toString(), k = key.getText().toString();
          a.task(
              "Connecting…",
              () -> {
                a.repository().configureVerified(u, k);
                return true;
              },
              v -> {
                a.dismissDialogs();
                a.render();
                a.toast("Supabase connection verified and saved. You can now sign in.");
              });
        });
  }

  static void register(StoreActivity a) {
    LinearLayout f = card(a);
    EditText name = input(f, "Full name", "");
    EditText phone = input(f, "Phone", "");
    phone.setInputType(InputType.TYPE_CLASS_PHONE);
    EditText email = input(f, "Email", "");
    email.setInputType(33);
    EditText pw = input(f, "Password (at least 8 characters)", "");
    pw.setInputType(129);
    EditText repeat = input(f, "Confirm password", "");
    repeat.setInputType(129);
    a.showDialog(
        "Create your account",
        f,
        "Create account",
        () -> {
          if (!pw.getText().toString().equals(repeat.getText().toString()))
            throw new IllegalArgumentException("Passwords do not match.");
          String n = name.getText().toString(),
              e = email.getText().toString(),
              ph = phone.getText().toString(),
              password = pw.getText().toString();
          a.task(
              "Creating account…",
              () -> a.repository().register(n, e, ph, password),
              message -> {
                if (a.repository().signedIn()) a.navigate("Home");
                else verify(a, "email", false, e);
              });
        });
  }

  static void reset(StoreActivity a, String initialEmail) {
    LinearLayout f = card(a);
    EditText email = input(f, "Account email", initialEmail);
    email.setInputType(33);
    add(
        f,
        text(
            a,
            "Enter your account email. We will send you a code to reset your password.",
            12,
            false,
            MUTED));
    add(
        f,
        link(
            a,
            "I already have a code",
            () -> {
              String e = email.getText().toString();
              a.dismissDialogs();
              verify(a, "recovery", true, e);
            }));
    a.showDialog(
        "Reset password",
        f,
        "Send code",
        () -> {
          String e = email.getText().toString();
          a.task(
              "Sending code…",
              () -> {
                a.repository().resetPassword(e);
                return true;
              },
              v -> {
                a.toast("If the account exists, check its inbox for a recovery code.");
                verify(a, "recovery", true, e);
              });
        });
  }

  static void verify(StoreActivity a, String type, boolean reset, String initialEmail) {
    LinearLayout f = card(a);
    add(f, text(a, "Enter the code sent to your email.", 13, false, MUTED));
    gap(f, 15);
    EditText email = input(f, "Email", initialEmail);
    email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    EditText code = input(f, "Email code", "");
    code.setInputType(InputType.TYPE_CLASS_NUMBER);
    EditText password = reset ? input(f, "New password (at least 8 characters)", "") : null;
    if (password != null) password.setInputType(129);
    if (!reset)
      add(
          f,
          link(
              a,
              "Send a new code",
              () -> {
                String e = email.getText().toString();
                a.task(
                    "Sending code…",
                    () -> {
                      a.repository().resendConfirmation(e);
                      return true;
                    },
                    v -> a.toast("Check your email for a new confirmation code."));
              }));
    a.showDialog(
        reset ? "Choose a new password" : "Confirm your email",
        f,
        "Verify",
        () -> {
          String e = email.getText().toString(),
              token = code.getText().toString(),
              pw = password == null ? "" : password.getText().toString();
          if (reset && pw.length() < 8)
            throw new IllegalArgumentException("Use at least 8 characters.");
          a.task(
              "Verifying…",
              () -> {
                a.repository().verify(e, token, type);
                if (reset) a.repository().updateCredentials("", pw, "");
                return true;
              },
              v -> {
                a.navigate("Home");
                a.toast("Account verified.");
              });
        });
  }

  private static View loadSavedAvatarOrInitial(Context c, String displayName) {
    File file = ((StoreActivity) c).avatarFile();
    if (file.exists()) {
      Bitmap b = BitmapFactory.decodeFile(file.getAbsolutePath());
      if (b != null) {
        ImageView iv = new ImageView(c);
        iv.setImageBitmap(b);
        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        iv.setClipToOutline(true);
        iv.setBackground(round(c, SURFACE, 60));
        return iv;
      }
    }
    TextView avatar = text(c, displayName.substring(0, 1).toUpperCase(Locale.ROOT), 27, true, FOREST);
    avatar.setGravity(Gravity.CENTER);
    avatar.setBackground(round(c, 0xFFE2F6EC, 60));
    return avatar;
  }

  public static View profile(StoreActivity a) {
    Context c = a;
    LinearLayout root = column(a);
    root.setPadding(dp(c, 16), dp(c, 24), dp(c, 16), dp(c, 96));

    JSONObject user = Json.object(a.data(), "profile");
    String displayName = user.optString("name", "Guest").trim();
    if (displayName.isEmpty()) displayName = "Guest";
    String email = user.optString("email", "").trim().toLowerCase(Locale.ROOT);
    String role = user.optString("role", "").trim().toUpperCase(Locale.ROOT);
    boolean isAdmin = "ADMIN".equals(role);

    // 1. Top Profile Card
    LinearLayout topCard = row(c);
    topCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
    GradientDrawable bgTop = outlined(c, isDark() ? SURFACE_SOLID : SURFACE, LINE, 22);
    topCard.setBackground(bgTop);
    topCard.setElevation(dp(c, 4));
    attachPressScale(topCard);

    View avatar = loadSavedAvatarOrInitial(c, displayName);
    topCard.addView(avatar, new LinearLayout.LayoutParams(dp(c, 60), dp(c, 60)));

    LinearLayout nameBox = column(c);
    nameBox.setPadding(dp(c, 16), 0, 0, 0);
    nameBox.setGravity(Gravity.CENTER_VERTICAL);
    nameBox.addView(text(c, displayName, 18, true, isDark() ? WHITE : 0xFF0F1F18));
    gap(nameBox, 4);

    String subText = user.optString("email", "").trim();
    if (subText.isEmpty()) subText = user.optString("phone", "").trim();
    if (!subText.isEmpty()) {
      nameBox.addView(text(c, subText, 11.5f, false, MUTED));
      gap(nameBox, 4);
    }
    
    LinearLayout roleCol = column(c);
    TextView rolePill = text(c, isAdmin ? Lang.tr(a, "★ Store Admin", "★ স্টোর এডমিন") : Lang.tr(a, "✓ Verified Member", "✓ ভেরিফাইড মেম্বার"), 11, true, isAdmin ? WHITE : FOREST);
    rolePill.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
    rolePill.setBackground(round(c, isAdmin ? 0xFF0E3D2C : MINT, 12));
    
    LinearLayout rpRow = row(c);
    rpRow.addView(rolePill);
    roleCol.addView(rpRow);
    
    if (isAdmin) {
        gap(roleCol, 4);
        TextView livePill = text(c, Lang.tr(a, "● Store Live ▾", "● স্টোর লাইভ ▾"), 11, true, WHITE);
        livePill.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        livePill.setBackground(round(c, FOREST, 12));
        attachPressScale(livePill);
        livePill.setOnClickListener(v -> a.toast("Store is live"));
        LinearLayout lpRow = row(c);
        lpRow.addView(livePill);
        roleCol.addView(lpRow);
    }
    nameBox.addView(roleCol);
    topCard.addView(nameBox, new LinearLayout.LayoutParams(0, -2, 1));

    TextView editPill = text(c, Lang.tr(a, "Edit ›", "এডিট ›"), 11.5f, true, FOREST);
    editPill.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
    editPill.setBackground(round(c, MINT, 14));
    attachPressScale(editPill);
    editPill.setOnClickListener(v -> personal(a));
    LinearLayout.LayoutParams epLp = new LinearLayout.LayoutParams(-2, -2);
    epLp.gravity = Gravity.CENTER_VERTICAL;
    topCard.addView(editPill, epLp);

    root.addView(topCard);

    gap(root, 24);

    if (isAdmin) {
        // ADMIN PROFILE
        JSONObject report = Json.object(a.data(), "report");
        List<JSONObject> allProds = Json.list(a.data(), "products");
        int pendingOrders = 0;
        for (JSONObject ord : Json.list(a.data(), "orders")) {
          String st = ord.optString("status", "");
          if (!"DELIVERED".equals(st) && !"CANCELLED".equals(st)) pendingOrders++;
        }
        int lowStockCount = report.has("low_stock") ? report.optInt("low_stock") : 0;
        if (!report.has("low_stock")) {
          for (JSONObject pr : allProds) if (pr.optBoolean("active", true) && pr.optInt("stock", 0) < 5) lowStockCount++;
        }

        root.addView(text(c, Lang.tr(a, "Store Overview", "স্টোর ওভারভিউ"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout adminRow = row(c);
        
        LinearLayout revCard = column(c);
        revCard.setBackground(round(c, FOREST, 20)); 
        revCard.setElevation(dp(c, 3));
        revCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        revCard.addView(text(c, Lang.tr(a, "Delivered Revenue", "মোট আয়"), 12, true, WHITE));
        gap(revCard, 6);
        revCard.addView(text(c, money(report.optDouble("revenue")), 22, true, MINT));
        gap(revCard, 4);
        revCard.addView(text(c, pendingOrders + Lang.tr(a, " Active Orders ›", " টি সক্রিয় অর্ডার ›"), 11, false, WHITE));
        revCard.setOnClickListener(v -> a.navigate("Orders"));
        LinearLayout.LayoutParams revLp = new LinearLayout.LayoutParams(0, -2, 1);
        revLp.rightMargin = dp(c, 5);
        adminRow.addView(revCard, revLp);
        
        LinearLayout invCard = column(c);
        invCard.setBackground(round(c, isDark() ? SURFACE_SOLID : 0xDCFFFFFF, 20));
        invCard.setElevation(dp(c, 3));
        invCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        invCard.addView(text(c, Lang.tr(a, "Inventory Health", "ইনভেন্টরি হেলথ"), 12, true, MUTED));
        gap(invCard, 6);
        invCard.addView(text(c, allProds.size() + Lang.tr(a, " Products", " টি পণ্য"), 22, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(invCard, 4);
        invCard.addView(text(c, lowStockCount + Lang.tr(a, " Low Stock ›", " টি কম স্টক ›"), 11, true, 0xFFE65100));
        invCard.setOnClickListener(v -> a.navigate("Admin"));
        LinearLayout.LayoutParams invLp = new LinearLayout.LayoutParams(0, -1, 1);
        invLp.leftMargin = dp(c, 5);
        adminRow.addView(invCard, invLp);
        root.addView(adminRow);
        
        gap(root, 24);
        
        root.addView(text(c, Lang.tr(a, "Quick Actions", "কুইক একশন"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout adminQuick = row(c);
        adminQuick.setBackground(round(c, isDark() ? SURFACE_SOLID : 0x40FFFFFF, 20));
        adminQuick.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
        String[] aqLabels = {
          Lang.tr(a, "Dashboard ›", "ড্যাশবোর্ড ›"),
          Lang.tr(a, "Orders (" + pendingOrders + ") ›", "অর্ডার (" + pendingOrders + ") ›"),
          Lang.tr(a, "Low (" + lowStockCount + ") ›", "কম স্টক (" + lowStockCount + ") ›")
        };
        Runnable[] aqActions = {
          () -> a.navigate("Admin"),
          () -> a.navigate("Orders"),
          () -> a.navigate("Admin")
        };
        for (int i = 0; i < 3; i++) {
            TextView p = text(c, aqLabels[i], 11, true, isDark() ? WHITE : 0xFF0F1F18);
            p.setBackground(round(c, isDark() ? 0xFF1A3028 : 0xF2FFFFFF, 18));
            p.setGravity(Gravity.CENTER);
            p.setSingleLine(true);
            p.setPadding(0, dp(c, 12), 0, dp(c, 12));
            attachPressScale(p);
            final int idx = i;
            p.setOnClickListener(v -> aqActions[idx].run());
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, dp(c, 36), 1f);
            if (i == 1) { qlp.leftMargin = dp(c, 4); qlp.rightMargin = dp(c, 4); }
            adminQuick.addView(p, qlp);
        }
        root.addView(adminQuick);
        
        gap(root, 24);
        
        root.addView(text(c, Lang.tr(a, "Store Management", "স্টোর ম্যানেজমেন্ট"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout aSet = column(c);
        aSet.setBackground(round(c, isDark() ? SURFACE_SOLID : 0x40FFFFFF, 22));
        aSet.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        
        LinearLayout r1 = row(c);
        r1.addView(buildSettingTile(c, "shop", Lang.tr(a, "Products & Expiry", "পণ্য ও মেয়াদ"), () -> a.navigate("Admin")), tileLp(c, true));
        r1.addView(buildSettingTile(c, "orders", Lang.tr(a, "Order Fulfillment", "অর্ডার ফুলফিলমেন্ট"), () -> a.navigate("Orders")), tileLp(c, false));
        aSet.addView(r1);
        gap(aSet, 8);
        LinearLayout r2 = row(c);
        r2.addView(buildSettingTile(c, "discount", Lang.tr(a, "Banners & Vouchers", "ব্যানার ও ভাউচার"), () -> a.navigate("Admin")), tileLp(c, true));
        r2.addView(buildSettingTile(c, "refresh", Lang.tr(a, "Eco Return Verify", "ইকো রিটার্ন ভেরিফাই"), () -> a.navigate("EcoWallet")), tileLp(c, false));
        aSet.addView(r2);
        gap(aSet, 8);
        LinearLayout r3 = row(c);
        r3.addView(buildSettingTile(c, "settings", Lang.tr(a, "Appearance", "থিম"), () -> appearance(a)), tileLp(c, true));
        r3.addView(buildSettingTile(c, "shield", Lang.tr(a, "Support & Status", "সাপোর্ট ও স্ট্যাটাস"), () -> systemStatus(a)), tileLp(c, false));
        aSet.addView(r3);
        root.addView(aSet);
        
    } else {
        // CUSTOMER PROFILE
        root.addView(text(c, Lang.tr(a, "Smart Insights", "স্মার্ট ইনসাইটস"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout insightsRow = row(c);
        
        LinearLayout ecoCard = row(c);
        ecoCard.setBackground(outlined(c, isDark() ? SURFACE_SOLID : SURFACE, LINE, 20));
        ecoCard.setElevation(dp(c, 3));
        ecoCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        attachPressScale(ecoCard);
        ecoCard.setOnClickListener(v -> a.navigate("EcoWallet"));
        
        int ecoBalance = (int) EcoWalletScreen.getWalletBalance(a);
        
        FrameLayout ringContainer = new FrameLayout(c);
        View ring = new View(c) {
            Paint tPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint fPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint vPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            Paint lPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            float progress = 0f;
            {
                tPaint.setStyle(Paint.Style.STROKE); tPaint.setStrokeWidth(dp(c, 7)); tPaint.setColor(isDark() ? 0xFF1B3028 : 0xFFDDECE5);
                fPaint.setStyle(Paint.Style.STROKE); fPaint.setStrokeWidth(dp(c, 7)); fPaint.setColor(FOREST); fPaint.setStrokeCap(Paint.Cap.ROUND);
                vPaint.setColor(FOREST); vPaint.setTextSize(dp(c, 16)); vPaint.setTypeface(Typeface.DEFAULT_BOLD); vPaint.setTextAlign(Paint.Align.CENTER);
                lPaint.setColor(MUTED); lPaint.setTextSize(dp(c, 11)); lPaint.setTextAlign(Paint.Align.CENTER);
                ValueAnimator anim = ValueAnimator.ofFloat(0f, 0.75f);
                anim.setDuration(750);
                anim.setInterpolator(new DecelerateInterpolator());
                anim.addUpdateListener(val -> { progress = (float) val.getAnimatedValue(); invalidate(); });
                anim.start();
            }
            @Override protected void onDraw(Canvas canvas) {
                float cx = getWidth() * 0.5f; float cy = getHeight() * 0.5f;
                float r = cx - dp(c, 4);
                canvas.drawCircle(cx, cy, r, tPaint);
                canvas.drawArc(cx - r, cy - r, cx + r, cy + r, -90f, progress * 360f, false, fPaint);
                canvas.drawText(String.valueOf(ecoBalance * 2), cx, cy - dp(c, 2), vPaint);
                canvas.drawText("pts", cx, cy + dp(c, 11), lPaint);
            }
        };
        ringContainer.addView(ring, new FrameLayout.LayoutParams(dp(c, 62), dp(c, 62)));
        ecoCard.addView(ringContainer);
        
        LinearLayout ecoTextBox = column(c);
        ecoTextBox.setPadding(dp(c, 10), 0, 0, 0);
        ecoTextBox.setGravity(Gravity.CENTER_VERTICAL);
        ecoTextBox.addView(text(c, "৳" + ecoBalance, 20, true, isDark() ? WHITE : 0xFF0F1F18));
        ecoTextBox.addView(text(c, Lang.tr(a, "Saved", "সাশ্রয়"), 11, false, MUTED));
        ecoCard.addView(ecoTextBox, new LinearLayout.LayoutParams(0, -2, 1));
        
        LinearLayout.LayoutParams ecoLp = new LinearLayout.LayoutParams(0, -2, 1);
        ecoLp.rightMargin = dp(c, 5);
        insightsRow.addView(ecoCard, ecoLp);

        LinearLayout orderCard = column(c);
        orderCard.setBackground(outlined(c, isDark() ? SURFACE_SOLID : SURFACE, LINE, 20));
        orderCard.setElevation(dp(c, 3));
        orderCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        attachPressScale(orderCard);
        orderCard.setOnClickListener(v -> a.navigate("Orders"));
        
        orderCard.addView(text(c, Lang.tr(a, "Live Order", "রানিং অর্ডার"), 13, true, MUTED));
        gap(orderCard, 6);
        
        JSONArray orders = Json.array(a.data(), "orders");
        String activeOrder = "No active orders";
        boolean hasActive = false;
        if (orders != null && orders.length() > 0) {
            for (int i = 0; i < orders.length(); i++) {
                JSONObject o = orders.optJSONObject(i);
                if (o != null && !"CANCELLED".equals(o.optString("status")) && !"DELIVERED".equals(o.optString("status"))) {
                    activeOrder = "Order #" + o.optLong("id") + " · " + o.optString("status") + " ›";
                    hasActive = true;
                    break;
                }
            }
        }
        TextView orderStatusText = text(c, activeOrder, 12, true, isDark() ? WHITE : 0xFF0F1F18);
        orderStatusText.setMaxLines(2);
        orderCard.addView(orderStatusText);
        
        if (hasActive) {
            gap(orderCard, 10);
            View pBar = new View(c) {
                Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
                Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
                float progress = 0f;
                {
                    bp.setColor(isDark() ? 0xFF1B3028 : 0xFFE0ECE7);
                    fp.setColor(FOREST);
                    ValueAnimator anim = ValueAnimator.ofFloat(0f, 0.6f);
                    anim.setDuration(700);
                    anim.addUpdateListener(val -> { progress = (float) val.getAnimatedValue(); invalidate(); });
                    anim.start();
                }
                @Override protected void onDraw(Canvas canvas) {
                    float r = getHeight() / 2f;
                    canvas.drawRoundRect(0, 0, getWidth(), getHeight(), r, r, bp);
                    canvas.drawRoundRect(0, 0, getWidth() * progress, getHeight(), r, r, fp);
                }
            };
            orderCard.addView(pBar, new LinearLayout.LayoutParams(-1, dp(c, 6)));
        } else {
            gap(orderCard, 4);
            orderCard.addView(text(c, Lang.tr(a, "Ready for fresh groceries", "তাজা পণ্যের জন্য প্রস্তুত"), 11.5f, false, MUTED));
            gap(orderCard, 8);
            TextView viewOrdersLink = text(c, Lang.tr(a, "View Orders ›", "অর্ডার দেখুন ›"), 11.5f, true, FOREST);
            viewOrdersLink.setOnClickListener(v -> a.navigate("Orders"));
            orderCard.addView(viewOrdersLink);
        }
        
        LinearLayout.LayoutParams orderLp = new LinearLayout.LayoutParams(0, -1, 1);
        orderLp.leftMargin = dp(c, 5);
        insightsRow.addView(orderCard, orderLp);
        root.addView(insightsRow);

        gap(root, 24);

        root.addView(text(c, Lang.tr(a, "Quick Links", "কুইক লিংকস"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout qContainer = row(c);
        qContainer.setBackground(outlined(c, isDark() ? SURFACE_SOLID : SURFACE, LINE, 20));
        qContainer.setPadding(dp(c, 6), dp(c, 6), dp(c, 6), dp(c, 6));
        
        Runnable[] qActions = {() -> a.navigate("Addresses"), () -> a.navigate("EcoWallet"), () -> a.browse("", "", "wishlist")};
        String[] qLabels = {Lang.tr(a, "Addresses ›", "ঠিকানা ›"), Lang.tr(a, "Reward Points ›", "রিওয়ার্ড পয়েন্ট ›"), Lang.tr(a, "Wishlist ›", "উইশলিস্ট ›")};
        for (int i = 0; i < 3; i++) {
            TextView pill = text(c, qLabels[i], 11f, true, isDark() ? WHITE : 0xFF0F1F18);
            pill.setBackground(round(c, isDark() ? 0xFF1A3028 : 0xF2FFFFFF, 18));
            pill.setGravity(Gravity.CENTER);
            pill.setSingleLine(true);
            pill.setPadding(0, dp(c, 12), 0, dp(c, 12));
            attachPressScale(pill);
            final int idx = i;
            pill.setOnClickListener(v -> qActions[idx].run());
            LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(0, dp(c, 36), 1f);
            if (i == 1) { qlp.leftMargin = dp(c, 4); qlp.rightMargin = dp(c, 4); }
            qContainer.addView(pill, qlp);
        }
        root.addView(qContainer);

        gap(root, 24);

        root.addView(text(c, Lang.tr(a, "Settings", "সেটিংস"), 15, true, isDark() ? WHITE : 0xFF0F1F18));
        gap(root, 12);
        LinearLayout setContainer = column(c);
        setContainer.setBackground(outlined(c, isDark() ? SURFACE_SOLID : SURFACE, LINE, 22));
        setContainer.setPadding(dp(c, 8), dp(c, 8), dp(c, 8), dp(c, 8));
        
        LinearLayout row1 = row(c);
        row1.addView(buildSettingTile(c, "profile", Lang.tr(a, "Personal Info", "ব্যক্তিগত তথ্য"), () -> personal(a)), tileLp(c, true));
        row1.addView(buildSettingTile(c, "settings", Lang.tr(a, "Appearance", "থিম"), () -> appearance(a)), tileLp(c, false));
        setContainer.addView(row1);
        gap(setContainer, 8);
        
        LinearLayout row2 = row(c);
        row2.addView(buildSettingTile(c, "chat", Lang.tr(a, "Language · EN/বাং", "ভাষা · বাং/EN"), () -> Lang.toggle(a)), tileLp(c, true));
        row2.addView(buildSettingTile(c, "discount", Lang.tr(a, "My Vouchers", "আমার ভাউচার"), () -> a.toast("No active vouchers.")), tileLp(c, false));
        setContainer.addView(row2);
        gap(setContainer, 8);
        
        LinearLayout row3 = row(c);
        row3.addView(buildSettingTile(c, "support", Lang.tr(a, "Help & Support", "হেল্প ও সাপোর্ট"), () -> {
            LinearLayout d = column(c);
            addProfileMenuRow(d, a, "support", "Help & Support", "", () -> a.navigate("Contact"), true);
            addProfileMenuRow(d, a, "eye", "Watch App Intro", "", () -> {
                OnboardingScreen.reset(a);
                a.showOnboarding();
            }, false);
            a.showDialog("Support", d, "Close", () -> {});
        }), tileLp(c, true));
        row3.addView(buildSettingTile(c, "shield", Lang.tr(a, "System Status", "সিস্টেম স্ট্যাটাস"), () -> systemStatus(a)), tileLp(c, false));
        setContainer.addView(row3);
        
        root.addView(setContainer);
    }

    gap(root, 32);

    // 5. Sign Out Bottom Pill
    Button sign = button(a, a.demo() ? Lang.tr(a, "Leave preview", "প্রিভিউ বন্ধ করুন") : Lang.tr(a, "Sign out", "লগ আউট"), a::signOut);
    sign.setTextSize(14);
    sign.setTextColor(PEACH_TEXT);
    sign.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
    sign.setBackground(outlined(c, isDark() ? 0xFF2D1918 : 0xFFFFF1F0, isDark() ? 0xFF4A2524 : 0xFFFFD6D3, 18));
    sign.setMinHeight(dp(c, 46));
    attachPressScale(sign);
    root.addView(sign, new LinearLayout.LayoutParams(-1, dp(c, 46)));

    gap(root, 10);
    TextView versionCaption = text(c, "Smart Store · v2.3.0", 11, false, MUTED);
    versionCaption.setGravity(Gravity.CENTER);
    root.addView(versionCaption);

    // Animate everything in staggered
    for (int i = 0; i < root.getChildCount(); i++) {
        View child = root.getChildAt(i);
        child.setAlpha(0f);
        child.setTranslationY(dp(c, 14));
        child.animate().alpha(1f).translationY(0f).setDuration(240).setStartDelay((long) i * 50).start();
    }

    return root;
  }

  private static LinearLayout.LayoutParams tileLp(Context c, boolean left) {
      LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(c, 52), 1f);
      if (left) lp.rightMargin = dp(c, 4);
      else lp.leftMargin = dp(c, 4);
      return lp;
  }

  private static LinearLayout buildSettingTile(Context c, String icon, String label, Runnable action) {
    LinearLayout tile = row(c);
    tile.setBackground(outlined(c, isDark() ? 0xFF1A3028 : SURFACE_SOLID, LINE, 16));
    tile.setPadding(dp(c, 8), dp(c, 0), dp(c, 8), dp(c, 0));
    tile.setGravity(Gravity.CENTER_VERTICAL);
    attachPressScale(tile);
    tile.setOnClickListener(v -> action.run());
    
    FrameLayout iconCircle = new FrameLayout(c);
    iconCircle.setBackground(round(c, isDark() ? 0xFF284237 : 0xFFEAF5EF, 30));
    iconCircle.addView(new ArtView(c, icon, true, FOREST), new FrameLayout.LayoutParams(dp(c, 16), dp(c, 16), Gravity.CENTER));
    tile.addView(iconCircle, new LinearLayout.LayoutParams(dp(c, 30), dp(c, 30)));
    
    gap(tile, 6);
    TextView txt = text(c, label, 12f, true, isDark() ? WHITE : 0xFF0F1F18);
    txt.setSingleLine(true);
    txt.setEllipsize(TextUtils.TruncateAt.END);
    tile.addView(txt, new LinearLayout.LayoutParams(-1, -2));
    return tile;
  }

  private static void addProfileMenuRow(
      LinearLayout parent,
      StoreActivity a,
      String icon,
      String title,
      String subtitle,
      Runnable action,
      boolean first) {
    if (!first) {
      View divider = new View(a);
      divider.setBackgroundColor(LINE);
      LinearLayout.LayoutParams dividerParams =
          new LinearLayout.LayoutParams(-1, dp(a, 1));
      dividerParams.leftMargin = dp(a, 64);
      parent.addView(divider, dividerParams);
    }
    LinearLayout line = row(a);
    line.setPadding(dp(a, 14), dp(a, 12), dp(a, 12), dp(a, 12));
    FrameLayout bubble = new FrameLayout(a);
    bubble.setBackground(round(a, 0xffeaf5e7, 28));
    bubble.addView(
        new ArtView(a, icon, true, FOREST),
        new FrameLayout.LayoutParams(dp(a, 25), dp(a, 25), Gravity.CENTER));
    line.addView(bubble, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
    LinearLayout copy = column(a);
    copy.setPadding(dp(a, 12), 0, 0, 0);
    add(copy, text(a, title, 14, true, INK));
    gap(copy, 4);
    TextView sub = text(a, subtitle, 10, false, MUTED);
    sub.setSingleLine(true);
    sub.setEllipsize(TextUtils.TruncateAt.END);
    add(copy, sub);
    line.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
    TextView arrow = text(a, "›", 24, false, INK);
    arrow.setGravity(Gravity.CENTER);
    line.addView(arrow, new LinearLayout.LayoutParams(dp(a, 30), dp(a, 48)));
    line.setOnClickListener(v -> action.run());
    add(parent, line);
  }

  private static void systemStatus(StoreActivity a) {
    a.task(
        "Checking services…",
        () -> a.repository().systemHealth(),
        health -> {
          LinearLayout f = card(a);
          add(f, statusLine(a, "Internet", health.optString("internet", "Unknown")));
          gap(f, 10);
          add(f, statusLine(a, "Supabase API", health.optString("supabase", "Unknown")));
          gap(f, 10);
          add(
              f,
              statusLine(
                  a, "Authentication", health.optString("authentication", "Unknown")));
          gap(f, 10);
          add(f, statusLine(a, "Database", health.optString("database", "Unknown")));
          gap(f, 10);
          add(f, statusLine(a, "Google Login", health.optString("google", "Unknown")));
          gap(f, 10);
          add(f, statusLine(a, "Gemini AI", health.optString("gemini", "Unknown")));
          gap(f, 16);
          add(
              f,
              text(
                  a,
                  "Project: " + a.repository().projectUrl() + "\nOAuth callback: "
                      + StoreRepository.OAUTH_REDIRECT,
                  11,
                  false,
                  MUTED));
          a.showDialog("System status", f, "Done", () -> {});
        });
  }

  private static TextView statusLine(StoreActivity a, String label, String value) {
    boolean ok =
        value.equals("Online")
            || value.equals("Connected")
            || value.equals("Ready")
            || value.equals("Available")
            || value.equals("Active");
    return text(a, (ok ? "● " : "○ ") + label + ": " + value, 14, true, ok ? FOREST : MUTED);
  }

  public static void menu(LinearLayout p, String title, String subtitle, Runnable action) {
    Context c = p.getContext();
    LinearLayout card = card(c);
    LinearLayout row = row(c);
    LinearLayout copy = column(c);
    add(copy, text(c, title, 15, true, INK));
    gap(copy, 6);
    add(copy, text(c, subtitle, 11, false, MUTED));
    row.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));
    row.addView(text(c, "›", 25, false, FOREST));
    add(card, row);
    card.setOnClickListener(v -> action.run());
    add(p, card);
    gap(p, 10);
  }

  private static void personal(StoreActivity a) {
    if (a.demo()) {
      a.toast("Sign in to manage your personal information.");
      return;
    }
    JSONObject user = Json.object(a.data(), "profile");
    String displayName = user.optString("name", "Guest").trim();
    SharedPreferences prefs = a.getSharedPreferences(
        "smartstore_profile_" + user.optString("id"), Context.MODE_PRIVATE);

    LinearLayout f = column(a);
    
    // Centered Avatar & Change Photo Button
    FrameLayout avatarContainer = new FrameLayout(a);
    View avatar = loadSavedAvatarOrInitial(a, displayName.isEmpty() ? "Guest" : displayName);
    avatarContainer.addView(avatar, new FrameLayout.LayoutParams(dp(a, 96), dp(a, 96), Gravity.CENTER));
    add(f, avatarContainer);
    
    gap(f, 12);
    TextView changePhotoBtn = text(a, "Change Photo", 13, true, FOREST);
    changePhotoBtn.setGravity(Gravity.CENTER);
    changePhotoBtn.setPadding(dp(a, 12), dp(a, 6), dp(a, 12), dp(a, 6));
    changePhotoBtn.setBackground(round(a, MINT, 18));
    changePhotoBtn.setOnClickListener(v -> a.pickProfilePhoto());
    LinearLayout photoRow = row(a);
    photoRow.setGravity(Gravity.CENTER);
    photoRow.addView(changePhotoBtn);
    add(f, photoRow);
    
    gap(f, 24);

    // Form Fields
    EditText name = input(f, "Full name", user.optString("name"));
    EditText phone = input(f, "Phone", user.optString("phone"));
    phone.setInputType(InputType.TYPE_CLASS_PHONE);
    
    // Email field with "Verified" badge
    add(f, text(a, "Email", 12, true, MUTED));
    gap(f, 6);
    LinearLayout emailRow = row(a);
    emailRow.setBackground(outlined(a, SURFACE, LINE, 14));
    emailRow.setMinimumHeight(dp(a, 48));
    
    EditText email = new EditText(a);
    email.setText(user.optString("email"));
    email.setTextSize(14);
    email.setTextColor(INK);
    email.setBackground(null);
    email.setSingleLine(true);
    email.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
    email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
    emailRow.addView(email, new LinearLayout.LayoutParams(0, -2, 1));
    
    TextView emailVerified = text(a, "✓ Verified", 11, true, FOREST);
    emailVerified.setPadding(dp(a, 8), dp(a, 4), dp(a, 8), dp(a, 4));
    emailVerified.setBackground(round(a, MINT, 12));
    LinearLayout.LayoutParams evLp = new LinearLayout.LayoutParams(-2, -2);
    evLp.rightMargin = dp(a, 14);
    emailRow.addView(emailVerified, evLp);
    add(f, emailRow);
    
    gap(f, 8);
    add(f, text(a, "Changing your email may require confirmation from both email addresses.", 11, false, MUTED));
    
    gap(f, 16);
    LinearLayout dualRow = row(a);
    
    // Gender
    LinearLayout genderCol = column(a);
    String savedGender = prefs.getString("gender", user.optString("gender", "Male"));
    String[] genders = {"Male", "Female", "Other"};
    Spinner genderSpinner = select(genderCol, "Gender", genders);
    int genderIdx = Arrays.asList(genders).indexOf(savedGender);
    if (genderIdx >= 0) genderSpinner.setSelection(genderIdx);
    LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, -2, 1f);
    glp.rightMargin = dp(a, 5);
    dualRow.addView(genderCol, glp);
    
    // Date of Birth
    LinearLayout dobCol = column(a);
    add(dobCol, text(a, "Date of Birth", 11.5f, false, MUTED));
    gap(dobCol, 6);
    LinearLayout dobBtn = row(a);
    GradientDrawable dobBg = new GradientDrawable();
    dobBg.setColor(isDark() ? SURFACE_ALT : 0xFFF7FAF8);
    dobBg.setCornerRadius(dp(a, 14));
    dobBg.setStroke(dp(a, 1.2f), 0xFFCBD8D2);
    dobBtn.setBackground(dobBg);
    dobBtn.setMinimumHeight(dp(a, 48));
    dobBtn.setPadding(dp(a, 14), 0, dp(a, 14), 0);
    attachPressScale(dobBtn);
    
    String savedDob = prefs.getString("dob", user.optString("dob", "Select date"));
    String[] currentDob = { savedDob };
    TextView dobText = text(a, savedDob, 14, false, INK);
    dobBtn.addView(dobText, new LinearLayout.LayoutParams(0, -2, 1f));
    dobBtn.addView(text(a, "📅", 16, false, FOREST));
    
    add(dobCol, dobBtn);
    
    dobBtn.setOnClickListener(v -> {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(a, (view, year, month, dayOfMonth) -> {
            String dobStr = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
            currentDob[0] = dobStr;
            dobText.setText(dobStr);
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    });
    
    LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, -2, 1f);
    dlp.leftMargin = dp(a, 5);
    dualRow.addView(dobCol, dlp);
    add(f, dualRow);
    
    gap(f, 24);
    TextView passBtn = text(a, "Change password  ›", 14, true, INK);
    passBtn.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14));
    passBtn.setBackground(outlined(a, SURFACE, LINE, 14));
    attachPressScale(passBtn);
    passBtn.setOnClickListener(v -> password(a));
    add(f, passBtn);

    a.showDialog(
        "Personal info",
        f,
        "Save changes",
        () -> {
          String n = Json.required(name.getText().toString(), "Name"),
              ph = phone.getText().toString(),
              e = email.getText().toString(),
              g = genderSpinner.getSelectedItem().toString(),
              d = currentDob[0];
          
          prefs.edit().putString("gender", g).putString("dob", d).apply();

          a.task(
              "Saving…",
              () -> {
                if (!e.equals(user.optString("email"))) a.repository().updateCredentials(e, "", "");
                return a.repository().mutate("profile.save", Json.obj("name", n, "phone", ph, "gender", g, "dob", d));
              },
              v -> {
                a.render();
                a.toast("Details saved. Check your inbox if you changed email.");
              });
        });
  }

  private static void password(StoreActivity a) {
    LinearLayout f = card(a);
    EditText old = input(f, "Current password", "");
    old.setInputType(129);
    EditText pw = input(f, "New password", "");
    pw.setInputType(129);
    EditText confirm = input(f, "Confirm new password", "");
    confirm.setInputType(129);
    a.showDialog(
        "Change password",
        f,
        "Update password",
        () -> {
          String current = old.getText().toString(), next = pw.getText().toString();
          if (current.isEmpty() || next.length() < 8 || !next.equals(confirm.getText().toString()))
            throw new IllegalArgumentException(
                "Enter the current password and matching new passwords (at least 8 characters).");
          a.task(
              "Updating…",
              () -> {
                a.repository().updateCredentials("", next, current);
                return true;
              },
              v -> a.toast("Password changed."));
        });
  }

  public static String formatAddress(JSONObject address) {
    StringBuilder b =
        new StringBuilder(address.optString("name") + " · " + address.optString("phone"));
    for (String k : new String[] {"address", "area", "district", "floor", "apartment"})
      if (!address.optString(k).isEmpty())
        b.append("\n")
            .append(k.equals("floor") ? "Floor " : k.equals("apartment") ? "Apartment " : "")
            .append(address.optString(k));
    return b.toString();
  }

  public static View addresses(StoreActivity a) {
    LinearLayout p = column(a);
    title(p, "Address book", "The right things, to the right place.");
    add(p, button(a, "+ Add a new address", () -> editAddress(a, new JSONObject())));
    gap(p, 18);
    List<JSONObject> addresses = Json.list(a.data(), "addresses");
    if (addresses.isEmpty())
      add(p, text(a, "Save your full delivery address to make checkout easier.", 14, false, MUTED));
    for (JSONObject address : addresses) {
      LinearLayout card = card(a);
      add(
          card,
          text(
              a,
              address.optString("label") + (address.optBoolean("is_default") ? " · Default" : ""),
              17,
              true,
              FOREST));
      gap(card, 10);
      add(card, text(a, formatAddress(address), 13, false, INK));
      gap(card, 10);
      LinearLayout actions = row(a);
      actions.addView(
          link(a, "Edit", () -> editAddress(a, address)), new LinearLayout.LayoutParams(0, -2, 1));
      actions.addView(
          link(
              a,
              "Set default",
              () -> a.mutate("address.default", Json.obj("id", address.optString("id")))),
          new LinearLayout.LayoutParams(0, -2, 1));
      actions.addView(
          link(
              a,
              "Delete",
              () ->
                  a.confirm(
                      "Remove address",
                      "Remove this saved address?",
                      () -> a.mutate("address.delete", Json.obj("id", address.optString("id"))))),
          new LinearLayout.LayoutParams(0, -2, 1));
      add(card, actions);
      add(p, card);
      gap(p, 12);
    }
    return p;
  }

  public static void editAddress(StoreActivity a, JSONObject address) {
    LinearLayout f = column(a);
    
    // Address Type Chips
    add(f, text(a, "Address type", 11.5f, false, MUTED));
    gap(f, 6);
    LinearLayout chips = row(a);
    String[] labels = {"Home", "Office", "Other"};
    String[] icons = {"\uD83C\uDFE0 ", "\uD83C\uDFE2 ", "\uD83D\uDCCD "}; // Home, Office, Other
    String currentLabel = address.optString("label", "Home");
    String[] selectedType = {currentLabel};
    TextView[] chipViews = new TextView[3];
    
    for (int i = 0; i < 3; i++) {
        TextView chip = text(a, icons[i] + labels[i], 13, true, INK);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(0, dp(a, 10), 0, dp(a, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        if (i > 0) lp.leftMargin = dp(a, 8);
        chips.addView(chip, lp);
        chipViews[i] = chip;
        
        final int idx = i;
        chip.setOnClickListener(v -> {
            selectedType[0] = labels[idx];
            for (int j = 0; j < 3; j++) {
                boolean active = selectedType[0].equals(labels[j]);
                chipViews[j].setTextColor(active ? WHITE : INK);
                chipViews[j].setBackground(round(a, active ? 0xFF0E3D2C : (isDark() ? SURFACE_ALT : 0xFFF7FAF8), 14));
            }
        });
    }
    for (int j = 0; j < 3; j++) {
        boolean active = selectedType[0].equals(labels[j]);
        chipViews[j].setTextColor(active ? WHITE : INK);
        chipViews[j].setBackground(round(a, active ? 0xFF0E3D2C : (isDark() ? SURFACE_ALT : 0xFFF7FAF8), 14));
    }
    add(f, chips);
    gap(f, 16);

    JSONObject user = Json.object(a.data(), "profile");
    
    // Name & Phone
    LinearLayout row1 = row(a);
    LinearLayout col1 = column(a);
    EditText name = input(col1, "Recipient name", address.optString("name", user.optString("name")));
    LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp1.rightMargin = dp(a, 6);
    row1.addView(col1, lp1);
    
    LinearLayout col2 = column(a);
    EditText phone = input(col2, "Phone", address.optString("phone", user.optString("phone")));
    phone.setInputType(3);
    LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp2.leftMargin = dp(a, 6);
    row1.addView(col2, lp2);
    add(f, row1);

    // Full Address
    EditText full = input(f, "House / road / full address", address.optString("address"));
    full.setSingleLine(false);

    // District & Area
    LinearLayout row2 = row(a);
    LinearLayout col3 = column(a);
    EditText district = input(col3, "District", address.optString("district"));
    LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp3.rightMargin = dp(a, 6);
    row2.addView(col3, lp3);
    
    LinearLayout col4 = column(a);
    EditText area = input(col4, "Area", address.optString("area"));
    LinearLayout.LayoutParams lp4 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp4.leftMargin = dp(a, 6);
    row2.addView(col4, lp4);
    add(f, row2);

    // Floor & Apartment
    LinearLayout row3 = row(a);
    LinearLayout col5 = column(a);
    EditText floor = input(col5, "Floor (optional)", address.optString("floor"));
    LinearLayout.LayoutParams lp5 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp5.rightMargin = dp(a, 6);
    row3.addView(col5, lp5);
    
    LinearLayout col6 = column(a);
    EditText apartment = input(col6, "Apartment (optional)", address.optString("apartment"));
    LinearLayout.LayoutParams lp6 = new LinearLayout.LayoutParams(0, -2, 1f);
    lp6.leftMargin = dp(a, 6);
    row3.addView(col6, lp6);
    add(f, row3);

    a.showDialog(
        "Delivery address",
        f,
        "Save address",
        () -> {
          JSONObject payload =
              Json.obj(
                  "id",
                  address.optString("id"),
                  "label",
                  selectedType[0],
                  "name",
                  Json.required(name.getText().toString(), "Recipient name"),
                  "phone",
                  Json.required(phone.getText().toString(), "Phone"),
                  "address",
                  Json.required(full.getText().toString(), "Full address"),
                  "district",
                  Json.required(district.getText().toString(), "District"),
                  "area",
                  Json.required(area.getText().toString(), "Area"),
                  "floor",
                  floor.getText().toString(),
                  "apartment",
                  apartment.getText().toString(),
                  "is_default",
                  address.optBoolean(
                      "is_default", Json.array(a.data(), "addresses").length() == 0));
          a.mutate("address.save", payload);
        });
  }

  private static void appearance(StoreActivity a) {
    LinearLayout f = card(a);
    String current = ThemeManager.getMode(a);
    String[] modes = {ThemeManager.MODE_LIGHT, ThemeManager.MODE_DARK, ThemeManager.MODE_SYSTEM};
    String[] labels = {"Light", "Dark", "System Default"};
    RadioGroup group = new RadioGroup(a);
    for (int i = 0; i < modes.length; i++) {
      RadioButton rb = new RadioButton(a);
      rb.setId(View.generateViewId());
      rb.setTag(modes[i]);
      rb.setText(labels[i]);
      rb.setTextColor(INK);
      rb.setTextSize(15);
      rb.setPadding(dp(a, 8), dp(a, 12), dp(a, 8), dp(a, 12));
      rb.setChecked(modes[i].equals(current));
      group.addView(rb);
    }
    add(f, group);
    a.showDialog(
        "Appearance",
        f,
        "Apply theme",
        () -> {
          View selected = group.findViewById(group.getCheckedRadioButtonId());
          String chosen = selected == null ? ThemeManager.MODE_SYSTEM : (String) selected.getTag();
          ThemeManager.setMode(a, chosen);
          ThemeManager.applyWindowBars(a);
          a.dismissDialogs();
          a.render();
          a.toast("Theme set to " + ThemeManager.label(a));
        });
  }

  public static View contact(StoreActivity a) {
    LinearLayout p = column(a);
    title(p, "Here to help", "A little support goes a long way.");
    JSONObject settings = Json.object(a.data(), "settings");
    String email = settings.optString("support_email"), phone = settings.optString("support_phone");
    if (email.isEmpty() && phone.isEmpty())
      add(
          p,
          text(
              a,
              "Support contact details will appear here when the store owner adds them.",
              14,
              false,
              MUTED));
    if (!email.isEmpty())
      menu(
          p,
          "Email us",
          email,
          () -> open(a, new Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))));
    if (!phone.isEmpty())
      menu(
          p,
          "Call the store",
          phone,
          () -> open(a, new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))));
    menu(p, "Live support chat", "Connect to the Java TCP server", () -> a.navigate("LiveChat"));
    menu(p, "Your orders", "Check status before contacting support", () -> a.navigate("Orders"));
    return p;
  }

  private static void open(StoreActivity a, Intent i) {
    try {
      a.startActivity(i);
    } catch (ActivityNotFoundException e) {
      a.toast("No app is installed to open this contact option.");
    }
  }
}
