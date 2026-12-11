/*
 * @author Member 5
 */
package member5core;

import android.app.Activity;
import org.json.JSONObject;

public interface ScreenHost {
  Activity activity();

  JSONObject data();

  void navigate(String page);

  void browse(String category, String query, String filter);

  void mutate(String action, JSONObject payload);

  void addManyToCart(java.util.List<JSONObject> items, String toastMessage, String nextPage);

  void scanShoppingList();

  void showProduct(JSONObject product);

  void toast(String text);

  boolean demo();
}
