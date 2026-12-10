/*
 * @author Member 5
 */
package member5core;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.view.View;
import android.view.Window;

/** Centralized Light / Dark / System theme manager. Persists user preference across restarts. */
public final class ThemeManager {
  public static final String MODE_LIGHT = "light";
  public static final String MODE_DARK = "dark";
  public static final String MODE_SYSTEM = "system";

  private static final String PREFS = "smartstore_theme";
  private static final String KEY_MODE = "appearance_mode";

  private ThemeManager() {}

  public static String getMode(Context c) {
    SharedPreferences prefs = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    return prefs.getString(KEY_MODE, MODE_SYSTEM);
  }

  public static void setMode(Context c, String mode) {
    String normalized = MODE_DARK.equals(mode) ? MODE_DARK : MODE_LIGHT.equals(mode) ? MODE_LIGHT : MODE_SYSTEM;
    c.getApplicationContext()
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_MODE, normalized)
        .apply();
    apply(c);
  }

  public static boolean isDark(Context c) {
    String mode = getMode(c);
    if (MODE_DARK.equals(mode)) return true;
    if (MODE_LIGHT.equals(mode)) return false;
    int night = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
    return night == Configuration.UI_MODE_NIGHT_YES;
  }

  public static String label(Context c) {
    String mode = getMode(c);
    if (MODE_DARK.equals(mode)) return "Dark";
    if (MODE_LIGHT.equals(mode)) return "Light";
    return "System Default";
  }

  public static void apply(Context c) {
    Ui.applyPalette(isDark(c));
  }

  public static void applyWindowBars(Activity a) {
    if (a == null) return;
    boolean dark = isDark(a);
    Window w = a.getWindow();
    w.setStatusBarColor(Ui.BG);
    w.setNavigationBarColor(Ui.SURFACE);
    View decor = w.getDecorView();
    int flags = decor.getSystemUiVisibility();
    if (dark) {
      flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    } else {
      flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
    }
    decor.setSystemUiVisibility(flags);
  }
}
