/*
 * @author Member 3
 */
package member3catalog;

import static member5core.Ui.*;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import bd.edu.smartstore.R;
import member1backend.Json;
import member5core.Lang;
import member5core.ScreenHost;
import member5core.StoreImage;
import java.util.List;
import org.json.JSONObject;

/** One contained, responsive promotion at a time, using the store's existing banner data. */
public final class HomeBannerCarousel extends LinearLayout {
  private final ScreenHost host;
  private final List<JSONObject> banners;
  private int index;
  private float down, downY;
  private boolean dragging, resumed = true;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private final Runnable next = this::advance;

  private final Application.ActivityLifecycleCallbacks lifecycle =
      new Application.ActivityLifecycleCallbacks() {
        public void onActivityCreated(Activity a, Bundle state) {}
        public void onActivityStarted(Activity a) {}
        public void onActivityResumed(Activity a) {
          if (host != null && a == host.activity()) {
            resumed = true;
            schedule();
          }
        }
        public void onActivityPaused(Activity a) {
          if (host != null && a == host.activity()) {
            resumed = false;
            handler.removeCallbacks(next);
          }
        }
        public void onActivityStopped(Activity a) {}
        public void onActivitySaveInstanceState(Activity a, Bundle state) {}
        public void onActivityDestroyed(Activity a) {}
      };

  public HomeBannerCarousel(Context c) {
    super(c);
    host = null;
    banners = java.util.Collections.emptyList();
    setOrientation(VERTICAL);
  }

  public HomeBannerCarousel(ScreenHost h) {
    super(h.activity());
    host = h;
    setTag("home_carousel");
    setOrientation(VERTICAL);
    banners = Json.list(h.data(), "banners");
    banners.removeIf(b -> !b.optBoolean("active", true));
    if (banners.isEmpty()) {
      banners.add(
          Json.obj(
              "title", "Fresh groceries,\ndelivered smart.",
              "subtitle", "Explore everyday essentials and weekly deals.",
              "category", "food"));
    }
    show(0);
  }

  private View buildSlide(Context c, JSONObject banner) {
    String imageUrl = banner.optString("image_url", "").trim();
    boolean hasImage = imageUrl.startsWith("https://");
    BannerFrame hero = new BannerFrame(c, hasImage);
    hero.setTag("home_carousel_slide");
    hero.setBackground(outlined(c, hasImage ? SURFACE_ALT : MINT, LINE, 16));
    hero.setClipToOutline(true);

    if (hasImage) {
      StoreImage fullBanner = StoreImage.banner(c, imageUrl);
      fullBanner.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      hero.addView(fullBanner, new FrameLayout.LayoutParams(-1, -1));

      if (banner.optBoolean("show_text", false) && !banner.optString("title").trim().isEmpty()) {
        LinearLayout scrim = column(c);
        scrim.setBackground(
            new GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                new int[] {0xE60D1814, 0x000D1814}));
        scrim.setPadding(dp(c, 16), dp(c, 24), dp(c, 16), dp(c, 14));
        TextView title = text(c, banner.optString("title"), 19, true, WHITE);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        add(scrim, title);
        String subtitle = banner.optString("subtitle").trim();
        if (!subtitle.isEmpty()) {
          gap(scrim, 4);
          TextView sub = text(c, subtitle, 12, false, WHITE);
          sub.setMaxLines(2);
          sub.setEllipsize(TextUtils.TruncateAt.END);
          add(scrim, sub);
        }
        hero.addView(scrim, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
      }
    } else {
      LinearLayout content = row(c);
      content.setGravity(Gravity.CENTER_VERTICAL);
      content.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
      LinearLayout copy = column(c);
      int accent = isDark() ? INK : FOREST;
      add(copy, text(c, Lang.tr(c, "SMART STORE PICKS", "স্মার্ট স্টোরের বাছাই"), 10, true, accent));
      gap(copy, 7);
      TextView title = text(c, banner.optString("title"), 20, true, INK);
      title.setMaxLines(3);
      title.setEllipsize(TextUtils.TruncateAt.END);
      add(copy, title);
      String subtitle = banner.optString("subtitle").trim();
      if (!subtitle.isEmpty()) {
        gap(copy, 5);
        TextView sub = text(c, subtitle, 12, false, MUTED);
        sub.setMaxLines(3);
        sub.setEllipsize(TextUtils.TruncateAt.END);
        add(copy, sub);
      }
      gap(copy, 10);
      add(copy, text(c, Lang.tr(c, "Shop now  →", "কেনাকাটা করুন  →"), 13, true, accent));
      content.addView(copy, new LinearLayout.LayoutParams(0, -2, 1));

      ImageView art = new ImageView(c);
      art.setImageResource(R.drawable.smart_store_cart);
      art.setScaleType(ImageView.ScaleType.FIT_CENTER);
      art.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      LinearLayout.LayoutParams artLp = new LinearLayout.LayoutParams(dp(c, 88), dp(c, 112));
      artLp.leftMargin = dp(c, 10);
      content.addView(art, artLp);
      hero.artwork = art;
      hero.addView(content, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL));
    }

    hero.setContentDescription(
        banner.optString("title", "Promotion")
            + (banners.size() > 1 ? ". Swipe for more offers. Double tap to shop." : ". Double tap to shop."));
    hero.setOnClickListener(v -> {
      long productId = banner.optLong("product_id");
      if (productId > 0) {
        JSONObject product = Json.find(host.data(), "products", "id", productId);
        if (product.length() > 0 && product.optBoolean("active", true)) host.showProduct(product);
        else host.toast("This promoted product is no longer available.");
      } else host.browse(banner.optString("category"), "", banner.optString("target"));
    });
    hero.setFocusable(true);
    if (banners.size() > 1) attachSwipe(hero);
    return hero;
  }

  /** Measure against the actual parent, including split-screen and large text settings. */
  private static final class BannerFrame extends FrameLayout {
    private final boolean imageMode;
    private View artwork;

    BannerFrame(Context c, boolean imageMode) {
      super(c);
      this.imageMode = imageMode;
      setMinimumHeight(dp(c, 156));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
      Context c = getContext();
      int availableWidth = MeasureSpec.getSize(widthMeasureSpec);
      float fontScale = c.getResources().getConfiguration().fontScale;
      if (artwork != null) {
        boolean showArt = availableWidth >= dp(c, 320) && fontScale <= 1.2f;
        artwork.setVisibility(showArt ? View.VISIBLE : View.GONE);
      }
      if (imageMode) {
        int height = Math.max(dp(c, 112), Math.min(dp(c, 220), Math.round(availableWidth * 0.40f)));
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY));
      } else {
        // The copy determines height, so longer titles or large text cannot overlap the artwork.
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
      }
    }
  }

  @android.annotation.SuppressLint("ClickableViewAccessibility")
  private void attachSwipe(View slide) {
    Context c = getContext();
    slide.setOnTouchListener(
        (v, event) -> {
          switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
              down = event.getX();
              downY = event.getY();
              dragging = false;
              handler.removeCallbacks(next);
              return true;
            case MotionEvent.ACTION_MOVE:
              float dx = Math.abs(event.getX() - down);
              float dy = Math.abs(event.getY() - downY);
              if (dx > dp(c, 12) && dx > dy) {
                dragging = true;
                v.getParent().requestDisallowInterceptTouchEvent(true);
              }
              return true;
            case MotionEvent.ACTION_CANCEL:
              v.getParent().requestDisallowInterceptTouchEvent(false);
              schedule();
              return true;
            case MotionEvent.ACTION_UP:
              float distance = event.getX() - down;
              v.getParent().requestDisallowInterceptTouchEvent(false);
              if (dragging && Math.abs(distance) > dp(c, 36)) {
                show((index + (distance < 0 ? 1 : banners.size() - 1)) % banners.size());
              } else if (!dragging && Math.abs(event.getY() - downY) < dp(c, 12)) {
                v.performClick();
              }
              schedule();
              return true;
            default:
              return false;
          }
        });
  }

  private void show(int n) {
    if (banners.isEmpty() || host == null) return;
    index = Math.floorMod(n, banners.size());
    removeAllViews();
    Context c = getContext();
    addView(buildSlide(c, banners.get(index)), new LayoutParams(-1, -2));

    if (banners.size() > 1) {
      // Keep the indicators reachable without making the banner wider than its container.
      HorizontalScrollView indicatorScroll = new HorizontalScrollView(c);
      indicatorScroll.setHorizontalScrollBarEnabled(false);
      indicatorScroll.setFillViewport(true);
      LinearLayout dots = row(c);
      dots.setGravity(Gravity.CENTER);
      for (int i = 0; i < banners.size(); i++) {
        final int selectedIndex = i;
        FrameLayout target = new FrameLayout(c);
        target.setContentDescription("Banner " + (i + 1) + " of " + banners.size()
            + (i == index ? ", selected" : ""));
        target.setSelected(i == index);
        target.setFocusable(true);
        target.setOnClickListener(
            v -> {
              show(selectedIndex);
              schedule();
            });
        View marker = new View(c);
        marker.setBackground(round(c, i == index ? FOREST : LINE, 3));
        marker.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        target.addView(marker, new FrameLayout.LayoutParams(dp(c, i == index ? 18 : 6), dp(c, 6), Gravity.CENTER));
        dots.addView(target, new LayoutParams(dp(c, 44), dp(c, 40)));
      }
      indicatorScroll.addView(dots, new HorizontalScrollView.LayoutParams(-1, -2));
      addView(indicatorScroll, new LayoutParams(-1, -2));
    }
  }

  private void advance() {
    if (banners.isEmpty()) return;
    show((index + 1) % banners.size());
    schedule();
  }

  private void schedule() {
    handler.removeCallbacks(next);
    if (host != null
        && isAttachedToWindow()
        && resumed
        && getWindowVisibility() == View.VISIBLE
        && Settings.Global.getFloat(
                getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1) > 0
        && banners.size() > 1) {
      handler.postDelayed(next, 5000);
    }
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    if (host != null) host.activity().getApplication().registerActivityLifecycleCallbacks(lifecycle);
    schedule();
  }

  @Override
  protected void onWindowVisibilityChanged(int visibility) {
    super.onWindowVisibilityChanged(visibility);
    if (handler == null || banners == null) return;
    if (visibility == View.VISIBLE) schedule();
    else handler.removeCallbacks(next);
  }

  @Override
  protected void onDetachedFromWindow() {
    handler.removeCallbacksAndMessages(null);
    if (host != null) host.activity().getApplication().unregisterActivityLifecycleCallbacks(lifecycle);
    super.onDetachedFromWindow();
  }
}
