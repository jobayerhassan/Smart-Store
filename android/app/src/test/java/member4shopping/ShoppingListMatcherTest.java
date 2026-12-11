/*
 * @author Member 4
 * Logical team ownership; existing physical package location is intentionally retained.
 */
package member4shopping;

import static org.junit.Assert.*;

import member1backend.StoreRepository;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class ShoppingListMatcherTest {
  @Test
  public void matchesEnglishAndCommonBanglaGroceriesAndQuantities() throws Exception {
    StoreRepository repository = new StoreRepository(RuntimeEnvironment.getApplication());
    repository.enterDemo();
    JSONObject catalog = new JSONObject(repository.snapshot().toString());
    JSONArray withoutOnions = new JSONArray();
    for (JSONObject product : member1backend.Json.list(catalog, "products")) {
      if (!product.optString("name").toLowerCase(java.util.Locale.ROOT).contains("onion"))
        withoutOnions.put(product);
    }
    catalog.put("products", withoutOnions);
    String list = "Rice 5 kg\nMilk 2\nEgg 12 pcs\nBanana 6\nSurf Excel 500g\nOnion 2 kg\nআলু ৩ kg";
    ShoppingListScreen.ScanResult result = ShoppingListScreen.match(catalog, list);
    assertTrue(result.matched.length() >= 6);
    assertTrue(result.unmatched.toString().toLowerCase().contains("onion"));

    boolean bananaTwoPacks = false;
    for (int i = 0; i < result.matched.length(); i++) {
      JSONObject item = result.matched.optJSONObject(i);
      JSONObject product = member1backend.Json.find(catalog, "products", "id", item.optLong("product_id"));
      if ("Bananas".equals(product.optString("name"))) bananaTwoPacks = item.optInt("quantity") == 2;
    }
    assertTrue("Six bananas should map to two 4-piece packs", bananaTwoPacks);
  }
}
