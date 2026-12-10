/*
 * @author Member 5
 */
package member5core;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

public final class Lang {
  private static final String PREFS = "smartstore_prefs";
  private static final String KEY_LANG = "lang_bn";

  private Lang() {}

  public static boolean isBn(Context c) {
    if (c == null) return false;
    return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_LANG, false);
  }

  public static String tr(Context c, String en, String bn) {
    return isBn(c) ? bn : en;
  }

  public static void toggle(Activity a) {
    SharedPreferences prefs = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    boolean current = prefs.getBoolean(KEY_LANG, false);
    prefs.edit().putBoolean(KEY_LANG, !current).apply();
    a.recreate();
  }
}
