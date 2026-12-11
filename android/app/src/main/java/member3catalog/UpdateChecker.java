/*
 * @author Member 3
 */
package member3catalog;


import member1backend.Http;
import member1backend.Json;
import android.content.*;
import android.net.Uri;
import bd.edu.smartstore.BuildConfig;
import java.util.*;
import java.util.regex.*;
import org.json.*;

/** Checks public GitHub releases. Android still asks the user before installing an APK. */
public final class UpdateChecker {
  private UpdateChecker() {}

  public static int compare(String a, String b) {
    int[] left = version(a), right = version(b);
    for (int i = 0; i < 3; i++) {
      int d = Integer.compare(left[i], right[i]);
      if (d != 0) return d;
    }
    return 0;
  }

  private static int[] version(String s) {
    Matcher m = Pattern.compile("^v?(\\d+)\\.(\\d+)\\.(\\d+)$").matcher(s);
    if (!m.matches()) throw new IllegalArgumentException("Use vMAJOR.MINOR.PATCH release tags.");
    return new int[] {
      Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))
    };
  }

  public static JSONObject check(Context c) throws Exception {
    String repository = BuildConfig.UPDATE_REPOSITORY;
    if (!repository.matches("[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+")) return null;
    android.content.SharedPreferences prefs = c.getSharedPreferences("update-check", 0);
    String content;
    if (System.currentTimeMillis() - prefs.getLong("time", 0) < 3600000
        && prefs.contains("release")) content = prefs.getString("release", "{}");
    else {
      try {
        content =
            Http.request(
                "https://api.github.com/repos/" + repository + "/releases/latest",
                "GET",
                Map.of("Accept", "application/vnd.github+json", "User-Agent", "SmartStore-Android"),
                null,
                "application/json");
      } catch (Http.Failure e) {
        if (e.status == 404) return null;
        throw e;
      }
      prefs
          .edit()
          .putString("release", content)
          .putLong("time", System.currentTimeMillis())
          .apply();
    }
    JSONObject release = Json.parse(content);
    if (release.optBoolean("draft") || release.optBoolean("prerelease")) return null;
    try {
      if (compare(release.optString("tag_name"), BuildConfig.VERSION_NAME) <= 0) return null;
    } catch (IllegalArgumentException e) {
      return null;
    }
    for (JSONObject asset : Json.list(release, "assets")) {
      String download = asset.optString("browser_download_url");
      if (asset.optString("name").equals("Smart-Store-Android.apk")
          && download.startsWith("https://github.com/" + repository + "/releases/download/"))
        return Json.obj(
            "name", release.optString("name", release.optString("tag_name")), "download", download);
    }
    return null;
  }

  public static void open(Context c, JSONObject release) {
    try {
      c.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(release.optString("download"))));
    } catch (ActivityNotFoundException e) {
      android.widget.Toast.makeText(
              c, "Install a browser to download the update.", android.widget.Toast.LENGTH_LONG)
          .show();
    }
  }
}
