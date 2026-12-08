/*
 * @author Member 1 (Project Head)
 */
package member1backend;

import java.util.*;
import org.json.*;

/** Small JSON boundary shared by the native screens and the Supabase API. */
public final class Json {
  private Json() {}

  public static JSONObject obj(Object... pairs) {
    JSONObject result = new JSONObject();
    try {
      for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
    } catch (JSONException e) {
      throw new IllegalArgumentException(e);
    }
    return result;
  }

  public static JSONObject parse(String s) {
    try {
      return new JSONObject(s);
    } catch (JSONException e) {
      throw new IllegalArgumentException("Invalid response. Please retry.", e);
    }
  }

  public static void put(JSONObject o, String k, Object v) {
    try {
      o.put(k, v);
    } catch (JSONException e) {
      throw new IllegalArgumentException(e);
    }
  }

  public static JSONArray array(JSONObject o, String k) {
    JSONArray a = o.optJSONArray(k);
    return a == null ? new JSONArray() : a;
  }

  public static JSONObject object(JSONObject o, String k) {
    JSONObject v = o.optJSONObject(k);
    return v == null ? new JSONObject() : v;
  }

  public static List<JSONObject> list(JSONObject o, String k) {
    List<JSONObject> out = new ArrayList<>();
    JSONArray a = array(o, k);
    for (int i = 0; i < a.length(); i++) {
      JSONObject v = a.optJSONObject(i);
      if (v != null) out.add(v);
    }
    return out;
  }

  public static JSONObject find(JSONObject o, String array, String key, Object value) {
    for (JSONObject v : list(o, array))
      if (String.valueOf(value).equals(v.optString(key))) return v;
    return new JSONObject();
  }

  public static String required(String v, String label) {
    v = v.trim();
    if (v.isEmpty()) throw new IllegalArgumentException(label + " is required.");
    return v;
  }
}
