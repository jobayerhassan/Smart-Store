/*
 * @author Member 5
 */
package member5core;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import android.widget.*;
import android.view.Gravity;
import android.view.View;
import org.json.JSONObject;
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
  private TextView categoryLabel, referenceLabel;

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

  /** Product photography is distinct from category artwork. */
  public static StoreImage product(Context c, JSONObject item) {
    StoreImage view=new StoreImage(c,"",item.optString("image_url"),false,true,item.optBoolean("reference_photo"));
    // A cached photo can already be present. Network callbacks run on the UI thread.
    if(view.photo.getDrawable()==null){
      int artwork=ProductArt.type(item);
      view.photo.setImageResource(artwork!=0?artwork:ProductArt.group(item));
      if(artwork==0){
        view.categoryLabel=new TextView(c);
        view.categoryLabel.setText(Lang.tr(c,"Category image","বিভাগের ছবি"));
        view.categoryLabel.setTextSize(9);
        view.categoryLabel.setTextColor(0xff365447);
        view.categoryLabel.setBackgroundColor(0xeeffffff);
        view.categoryLabel.setGravity(Gravity.CENTER);
        view.addView(view.categoryLabel,new LayoutParams(-1,-2,Gravity.BOTTOM));
      }
    }
    return view;
  }

  private StoreImage(Context c, String icon, String url, boolean bannerMode) {
    this(c, icon, url, bannerMode, false, false);
  }

  private StoreImage(Context c, String icon, String url, boolean bannerMode, boolean productMode, boolean referencePhoto) {
    super(c);
    setBackground(Ui.round(c, productMode ? Ui.SURFACE_SOLID : (bannerMode ? Ui.SURFACE_ALT : Ui.MINT), bannerMode ? 18 : 14));
    setClipToOutline(true);

    if (!productMode && !bannerMode) {
      String emoji = symbol(icon);
      if (emoji != null) {
        addView(new CategoryArt(c, icon), new LayoutParams(-1, -1));
      } else {
        addView(new ArtView(c, icon, false, Ui.FOREST), new LayoutParams(-1, -1));
      }
    }

    photo = new ImageView(c);
    photo.setBackgroundColor(Color.TRANSPARENT);
    if (bannerMode) {
      photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
      addView(photo, new LayoutParams(-1, -1));
    } else {
      photo.setScaleType(productMode ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
      addView(photo, new LayoutParams(-1, -1));
    }

    if (productMode && referencePhoto) {
      referenceLabel = new TextView(c);
      referenceLabel.setText("Reference photo");
      referenceLabel.setTextSize(9);
      referenceLabel.setTextColor(Color.WHITE);
      referenceLabel.setBackgroundColor(0xCC27332D);
      referenceLabel.setGravity(Gravity.CENTER);
      referenceLabel.setPadding(Ui.dp(c, 2), Ui.dp(c, 2), Ui.dp(c, 2), Ui.dp(c, 2));
      referenceLabel.setVisibility(View.GONE);
      LayoutParams labelParams = new LayoutParams(-1, -2, Gravity.BOTTOM);
      addView(referenceLabel, labelParams);
    }
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    if (url != null && url.startsWith("https://")) {
      Bitmap cached = CACHE.get(url);
      if (cached != null) showBitmap(cached);
      else pending = POOL.submit(() -> load(c.getApplicationContext(), url));
    } else if (!productMode && !bannerMode && icon != null) {
      Integer resId = DRAWABLES.get(icon);
      if (resId == null) {
        resId = DRAWABLES.get("cat_" + icon.split("_")[0]);
      }
      if (resId != null) {
        photo.setImageResource(resId);
      }
    }
  }

  private void showBitmap(Bitmap bitmap) {
    photo.setImageBitmap(bitmap);
    if (categoryLabel != null) categoryLabel.setVisibility(View.GONE);
    if (referenceLabel != null) referenceLabel.setVisibility(View.VISIBLE);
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
        con.setRequestProperty("User-Agent", "SmartStoreAndroid/2.3 (educational product catalog)");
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
        post(() -> showBitmap(bitmap));
      }
    } catch (Exception ignored) {
      /* The local image stays visible offline. */
    }
  }

  @Override
  protected void onDetachedFromWindow() {
    if (pending != null) pending.cancel(true);
    super.onDetachedFromWindow();
  }
}
