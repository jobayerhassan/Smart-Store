/*
 * @author Member 4 (shared with Member 5)
 */
package member4shopping;


import member5core.StoreActivity;
import static org.junit.Assert.*;

import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import member1backend.Json;
import member1backend.StoreRepository;
import member3catalog.UpdateChecker;
import java.io.*;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w411dp-h891dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class StoreV2Test {
  private ActivityController<StoreActivity> controller;
  private StoreActivity app;

  @Before
  public void setup() {
    android.content.Context c = RuntimeEnvironment.getApplication();
    c.getSharedPreferences("store-preview-v2", 0).edit().clear().commit();
    c.getSharedPreferences("store-config", 0).edit().clear().commit();
    c.getSharedPreferences("secure-session", 0).edit().clear().commit();
    android.provider.Settings.Global.putFloat(
        c.getContentResolver(), android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0);
    controller = Robolectric.buildActivity(StoreActivity.class).setup().visible();
    app = controller.get();
  }

  @After
  public void finish() {
    controller.pause().stop().destroy();
  }

  private View await(String tag) throws Exception {
    long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    do {
      Shadows.shadowOf(Looper.getMainLooper()).idle();
      View v = app.getWindow().getDecorView().findViewWithTag(tag);
      if (v != null) return v;
      Thread.sleep(10);
    } while (System.nanoTime() < end);
    throw new AssertionError("Missing " + tag);
  }

  private void preview() throws Exception {
    await("login_options").performClick();
    org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog()
        .findViewById(android.R.id.content)
        .findViewWithTag("v2_preview")
        .performClick();
    await("v2_page_home");
  }

  @Test
  public void navigationSearchAndRenderedScreens() throws Exception {
    capture("01-login", 411, 891);
    preview();
    capture("02-home", 411, 891);
    capture("02-home-small", 360, 640);
    await("home_scan_list").performClick();
    await("v2_page_scanlist");
    app.navigate("Home");
    await("home_notifications").performClick();
    await("v2_page_notifications");
    app.navigate("Home");
    View nav = await("v2_nav_home");
    assertTrue(nav instanceof LinearLayout);
    LinearLayout tab = (LinearLayout) nav;
    TextView label = (TextView) tab.getChildAt(tab.getChildCount() - 1);
    assertEquals(Gravity.CENTER, label.getGravity());
    assertEquals("Home", label.getText().toString());
    await("v2_nav_categories").performClick();
    await("v2_page_categories");
    capture("03-categories", 411, 891);
    assertNull(app.getWindow().getDecorView().findViewWithTag("catalog_search"));
    app.browse("food", "", "");
    await("v2_page_catalog");
    capture("04-food", 411, 891);
    app.navigate("Home");
    EditText homeSearch = (EditText) await("home_search");
    homeSearch.setText("milk");
    homeSearch.onEditorAction(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
    await("v2_page_catalog");
    assertEquals("milk", ((EditText) await("catalog_search")).getText().toString());
    capture("05-search", 411, 891);
    app.repository().mutate("cart.set", Json.obj("product_id", 1, "quantity", 2));
    app.navigate("Cart");
    await("v2_page_cart");
    capture("06-cart", 411, 891);
    for (String screen : new String[] {"Profile", "Addresses", "Planner"}) {
      app.navigate(screen);
      await("v2_page_" + screen.toLowerCase());
      capture("07-" + screen.toLowerCase(), 411, 891);
    }
    assertEquals("CUSTOMER", Json.object(app.data(), "profile").optString("role"));
    controller.recreate();
    app = controller.get();
    await("v2_page_planner");
  }

  @Test
  public void demoHasNoAdminOrCloudOrderAndCartPersists() throws Exception {
    preview();
    app.repository().mutate("cart.set", Json.obj("product_id", 1, "quantity", 3));
    assertEquals(3, Json.find(app.data(), "cart", "product_id", 1).optInt("quantity"));
    try {
      app.repository().mutate("admin.settings.save", Json.obj("shop_name", "Other"));
      fail("Demo cannot manage store");
    } catch (IllegalArgumentException expected) {
    }
    try {
      app.repository().mutate("order.place", Json.obj("address_id", "fake"));
      fail("Demo cannot place real orders");
    } catch (IllegalArgumentException expected) {
    }
    app.repository().logout();
    app.repository().enterDemo();
    assertEquals(3, Json.find(app.data(), "cart", "product_id", 1).optInt("quantity"));
    app.repository()
        .mutate(
            "address.save",
            Json.obj(
                "label",
                "Home",
                "name",
                "Example",
                "phone",
                "01700000000",
                "address",
                "House 12, Road 3",
                "district",
                "Dhaka",
                "area",
                "Mirpur"));
    assertEquals(1, Json.array(app.data(), "addresses").length());
  }

  @Test
  public void secretKeysAndUnsafeProjectUrlsAreRejected() {
    String publicKey = "sb_publishable_123456789012345";
    StoreRepository.validateConfig("https://abcdefghijkl.supabase.co", publicKey);
    for (String u :
        new String[] {
          "http://abcdefghijkl.supabase.co",
          "https://supabase.co.evil.test",
          "https://abcdefghijkl.supabase.co/other",
          "https://user@abcdefghijkl.supabase.co",
          "https://localhost"
        }) {
      try {
        StoreRepository.validateConfig(u, publicKey);
        fail(u);
      } catch (IllegalArgumentException expected) {
      }
    }
    try {
      StoreRepository.validateConfig("https://abcdefghijkl.supabase.co", "sb_secret_1234567890123");
      fail("Secret accepted");
    } catch (IllegalArgumentException expected) {
    }
  }

  @Test
  public void ownerScreensRenderOnlyWithOwnerRole() throws Exception {
    preview();
    app.navigate("Admin");
    assertNotNull(await("v2_page_admin"));
    // Fixture-only role for rendering owner controls; mutations remain rejected by DemoStore.
    Json.put(Json.object(app.data(), "profile"), "role", "ADMIN");
    Json.put(
        app.data(),
        "report",
        Json.obj("customers", 12, "orders", 8, "revenue", 2480, "low_stock", 2));
    app.navigate("Admin");
    capture("08-owner-dashboard-fixture", 411, 891);
    app.repository()
        .mutate(
            "address.save",
            Json.obj(
                "label",
                "Home",
                "name",
                "Example Customer",
                "phone",
                "01700000000",
                "address",
                "House 12, Road 3",
                "district",
                "Dhaka",
                "area",
                "Mirpur"));
    app.navigate("Addresses");
    capture("09-saved-address", 411, 891);
  }

  @Test
  public void updateVersionsCompareNumerically() {
    assertTrue(UpdateChecker.compare("v2.10.0", "2.9.0") > 0);
    assertEquals(0, UpdateChecker.compare("v2.0.0", "2.0.0"));
    assertTrue(UpdateChecker.compare("v1.9.9", "2.0.0") < 0);
    try {
      UpdateChecker.compare("latest", "2.0.0");
      fail();
    } catch (IllegalArgumentException expected) {
    }
  }

  private void capture(String name, int w, int h) throws Exception {
    View v = app.getWindow().getDecorView();
    v.measure(
        View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
    v.layout(0, 0, w, h);
    Bitmap image = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    v.draw(new Canvas(image));
    File folder = new File("build/visual-v2");
    folder.mkdirs();
    try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) {
      image.compress(Bitmap.CompressFormat.PNG, 100, out);
    }
    image.recycle();
  }
}
