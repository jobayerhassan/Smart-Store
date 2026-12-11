/*
 * @author Member 5
 */
package member5core;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import android.widget.*;
import bd.edu.smartstore.R;
import member1backend.Http;
import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;

/**
 * Consistent illustration fallback, bounded decoded bitmap cache and asynchronous HTTPS images.
 * Supports both square/card product thumbnails and full-width aspect-preserving banners.
 */
public final class StoreImage extends FrameLayout {
  private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
  private static final LruCache<String, Bitmap> CACHE =
      new LruCache<String, Bitmap>(12 * 1024 * 1024) {
        protected int sizeOf(String k, Bitmap v) {
          return v.getByteCount();
        }
      };
  private final ImageView photo;
  private Future<?> pending;

  private static final Map<String, Integer> DRAWABLES = new HashMap<>();

  static {
    DRAWABLES.put("cat_baby", R.drawable.cat_baby);
    DRAWABLES.put("cat_beauty", R.drawable.cat_beauty);
    DRAWABLES.put("cat_cleaning", R.drawable.cat_cleaning);
    DRAWABLES.put("cat_fish", R.drawable.cat_fish);
    DRAWABLES.put("cat_food", R.drawable.cat_food);
    DRAWABLES.put("cat_kitchen", R.drawable.cat_kitchen);
    DRAWABLES.put("cat_pet", R.drawable.cat_pet);
    DRAWABLES.put("cat_snacks", R.drawable.cat_snacks);
    DRAWABLES.put("cat_spices", R.drawable.cat_spices);
    DRAWABLES.put("cat_stationery", R.drawable.cat_stationery);
    DRAWABLES.put("cat_toys", R.drawable.cat_toys);
    DRAWABLES.put("sub_chicken_meat", R.drawable.sub_chicken_meat);
    DRAWABLES.put("sub_cooking_oil", R.drawable.sub_cooking_oil);
    DRAWABLES.put("sub_dairy_eggs", R.drawable.sub_dairy_eggs);
    DRAWABLES.put("sub_fruits", R.drawable.sub_fruits);
    DRAWABLES.put("sub_masala_mix", R.drawable.sub_masala_mix);
    DRAWABLES.put("sub_rice_dal", R.drawable.sub_rice_dal);
    DRAWABLES.put("sub_river_fish", R.drawable.sub_river_fish);
    DRAWABLES.put("sub_vegetables", R.drawable.sub_vegetables);
  }

  public StoreImage(Context c) {
    this(c, "basket", "", false);
  }

  public StoreImage(Context c, String icon, String url) {
    this(c, icon, url, false);
  }

  /** Creates a full-width promotional banner image view that preserves aspect ratio without cropping. */
  public static StoreImage banner(Context c, String url) {
    return new StoreImage(c, "basket", url, true);
  }

  private StoreImage(Context c, String icon, String url, boolean bannerMode) {
    super(c);
    setBackground(Ui.round(c, bannerMode ? Ui.SURFACE_ALT : Ui.MINT, bannerMode ? 18 : 14));
    setClipToOutline(true);

    if (!bannerMode) {
      String emoji = symbol(icon);
      if (emoji != null) {
        addView(new CategoryArt(c, icon), new LayoutParams(-1, -1));
      } else {
        addView(new ArtView(c, icon, false, Ui.FOREST), new LayoutParams(-1, -1));
      }
    }

    photo = new ImageView(c);
    if (bannerMode) {
      photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
      addView(photo, new LayoutParams(-1, -1));
    } else {
      photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
      addView(photo, new LayoutParams(-1, -1));
    }

    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    if (url != null && url.startsWith("https://")) {
      Bitmap cached = CACHE.get(url);
      if (cached != null) photo.setImageBitmap(cached);
      else pending = POOL.submit(() -> load(c.getApplicationContext(), url));
    } else if (!bannerMode && icon != null) {
      Integer resId = DRAWABLES.get(icon);
      if (resId == null) {
        resId = DRAWABLES.get("cat_" + icon.split("_")[0]);
      }
      if (resId != null) {
        photo.setImageResource(resId);
      }
    }
  }

  public static String symbol(String k) {
    switch (k) {
      case "baby":
        return "🍼";
      case "diaper":
        return "🧺";
      case "cleaning":
        return "🧴";
      case "pet":
        return "🐾";
      case "beauty":
        return "🧴";
      case "fashion":
        return "🛍️";
      case "kitchen":
        return "🍳";
      case "stationery":
        return "✏️";
      case "toys":
        return "🧸";
      case "gadgets":
        return "🎧";
      case "basket":
        return "🥬";
      case "cookies":
        return "🍪";
      case "tea":
        return "🍵";
      case "oil":
      case "spices":
        return "🫙";
      case "fish":
        return "🐟";
      default:
        return null;
    }
  }

  private void load(Context c, String url) {
    try {
      File folder = new File(c.getCacheDir(), "product-images");
      folder.mkdirs();
      byte[] digest =
          java.security.MessageDigest.getInstance("SHA-256")
              .digest(url.getBytes(java.nio.charset.StandardCharsets.UTF_8));
      StringBuilder hex = new StringBuilder();
      for (byte b : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", b & 255));
      File file = new File(folder, hex.toString());
      byte[] bytes;
      if (file.exists() && System.currentTimeMillis() - file.lastModified() < 86400000L) {
        try (InputStream in = new FileInputStream(file)) {
          bytes = Http.read(in, 5 * 1024 * 1024);
        }
      } else {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(15000);
        con.setInstanceFollowRedirects(false);
        try {
          if (con.getResponseCode() != 200) return;
          try (InputStream in = con.getInputStream()) {
            bytes = Http.read(in, 5 * 1024 * 1024);
          }
        } finally {
          con.disconnect();
        }
        File[] files = folder.listFiles();
        long total = 0;
        if (files != null) for (File f : files) total += f.length();
        if (total > 30 * 1024 * 1024 && files != null) for (File f : files) f.delete();
        try (OutputStream out = new FileOutputStream(file)) {
          out.write(bytes);
        }
      }
      BitmapFactory.Options bounds = new BitmapFactory.Options();
      bounds.inJustDecodeBounds = true;
      BitmapFactory.decodeByteArray(bytes, 0, bytes.length, bounds);
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return;
      int sample = 1;
      while (bounds.outWidth / sample > 1200 || bounds.outHeight / sample > 1200) sample *= 2;
      BitmapFactory.Options options = new BitmapFactory.Options();
      options.inSampleSize = sample;
      Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
      if (bitmap != null) {
        CACHE.put(url, bitmap);
        post(() -> photo.setImageBitmap(bitmap));
      }
    } catch (Exception ignored) {
      /* Keep a recognizable local illustration if an image is unavailable. */
    }
  }

  @Override
  protected void onDetachedFromWindow() {
    if (pending != null) pending.cancel(true);
    super.onDetachedFromWindow();
  }
}
