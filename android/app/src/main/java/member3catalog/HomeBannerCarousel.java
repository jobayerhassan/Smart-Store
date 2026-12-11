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
import member5core.ScreenHost;
import member5core.StoreImage;
import java.util.List;
import org.json.JSONObject;

/**
 * Shwapno-style side-peeking 3-card banner strip symmetrically positioned inside
 * a FrameLayout of exact screen width with zero asymmetric left/right gaps.
 */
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
          if (a == host.activity()) {
            resumed = true;
            schedule();
          }
        }
        public void onActivityPaused(Activity a) {
          if (a == host.activity()) {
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
    this.host = null;
    this.banners = java.util.Collections.emptyList();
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
              "title",
              "Fresh groceries,\ndelivered smart.",
              "subtitle",
              "Explore everyday essentials and weekly deals.",
              "category",
              "food"));
    }
    show(0);
  }

  private View buildSlide(Context c, JSONObject banner, int widthPx, int heightPx) {
    FrameLayout hero = new FrameLayout(c);
    hero.setTag("home_carousel_slide");
    hero.setBackground(outlined(c, SURFACE_ALT, LINE, 20));
    hero.setClipToOutline(true);

    String imageUrl = banner.optString("image_url", "").trim();
    boolean hasImage = imageUrl.startsWith("https://");
    boolean showTextOverlay = banner.optBoolean("show_text", false);

    if (hasImage) {
      StoreImage fullBanner = StoreImage.banner(c, imageUrl);
      hero.addView(fullBanner, new FrameLayout.LayoutParams(-1, -1));

      if (showTextOverlay && !banner.optString("title").trim().isEmpty()) {
        LinearLayout scrim = column(c);
        GradientDrawable grad =
            new GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                new int[] {0xCC0D1814, 0x000D1814});
        scrim.setBackground(grad);
        scrim.setPadding(dp(c, 16), dp(c, 24), dp(c, 16), dp(c, 14));
        TextView title = text(c, banner.optString("title"), 18, true, WHITE);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        add(scrim, title);
        if (!banner.optString("subtitle").trim().isEmpty()) {
          gap(scrim, 4);
          TextView sub = text(c, banner.optString("subtitle"), 11, false, 0xFFE3F0DF);
          sub.setMaxLines(1);
          add(scrim, sub);
        }
        hero.addView(scrim, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
      }
    } else {
      hero.setBackground(round(c, FOREST, 20));

      int contentWidth = widthPx - dp(c, 36);
      int artWidth = Math.max(dp(c, 72), Math.min(dp(c, 116), contentWidth / 3));

      LinearLayout copy = column(c);
      copy.setPadding(dp(c, 16), dp(c, 12), artWidth, dp(c, 12));
      add(copy, text(c, "SMART STORE PICKS", 8.5f, true, 0xFFC7DCB0));
      gap(copy, 6);
      TextView title = text(c, banner.optString("title"), 18, true, WHITE);
      title.setMaxLines(2);
      title.setEllipsize(TextUtils.TruncateAt.END);
      add(copy, title);
      gap(copy, 4);
      TextView subtitle = text(c, banner.optString("subtitle"), 10.5f, false, 0xFFD7E7D3);
      subtitle.setMaxLines(1);
      add(copy, subtitle);
      gap(copy, 6);
      add(copy, text(c, "Shop now  →", 10.5f, true, GOLD));
      hero.addView(copy, new FrameLayout.LayoutParams(-1, -1, Gravity.START));

      ImageView img = new ImageView(c);
      img.setImageResource(R.drawable.smart_store_cart);
      img.setScaleType(ImageView.ScaleType.FIT_CENTER);
      img.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
      hero.addView(
          img,
          new FrameLayout.LayoutParams(artWidth, dp(c, 112), Gravity.END | Gravity.BOTTOM));
    }

    hero.setContentDescription(
        banner.optString("title", "Promotion") + ". Swipe for more offers.");
    return hero;
  }

  private void show(int n) {
    index = n;
    removeAllViews();
    Context c = getContext();
    setClipChildren(false);
    setClipToPadding(false);
    setPadding(0, 0, 0, 0);

    int screenW = c.getResources().getDisplayMetrics().widthPixels;
    int mainW = Math.round(screenW * 0.86f);
    int bannerH = Math.round(mainW * 0.38f);
    bannerH = Math.max(dp(c, 126), Math.min(dp(c, 140), bannerH));

    FrameLayout track = new FrameLayout(c);
    track.setClipChildren(true);
    track.setClipToPadding(true);
    LayoutParams trackLp = new LayoutParams(screenW, bannerH);
    trackLp.leftMargin = 0;
    trackLp.rightMargin = 0;

    int gapPx = dp(c, 8);
    int peekW = (screenW - mainW) / 2 - gapPx;

    if (banners.size() == 1) {
      JSONObject banner = banners.get(0);
      View slide = buildSlide(c, banner, screenW - dp(c, 20), bannerH);
      slide.setElevation(dp(c, 4));
      slide.setOnClickListener(
          v -> host.browse(banner.optString("category"), "", banner.optString("target")));
      FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(screenW - dp(c, 20), bannerH, Gravity.CENTER);
      track.addView(slide, lp);
    } else {
      // Left Peek
      JSONObject leftBanner = banners.get((index - 1 + banners.size()) % banners.size());
      View slideLeft = buildSlide(c, leftBanner, mainW, bannerH);
      slideLeft.setScaleY(0.92f);
      slideLeft.setAlpha(0.85f);
      FrameLayout.LayoutParams lpLeft = new FrameLayout.LayoutParams(mainW, bannerH, Gravity.START | Gravity.TOP);
      lpLeft.leftMargin = -(mainW - peekW);
      slideLeft.setOnClickListener(v -> {
        show((index - 1 + banners.size()) % banners.size());
        schedule();
      });
      track.addView(slideLeft, lpLeft);

      // Center Active Banner
      JSONObject banner = banners.get(index);
      View slideCenter = buildSlide(c, banner, mainW, bannerH);
      slideCenter.setElevation(dp(c, 4));
      FrameLayout.LayoutParams lpCenter = new FrameLayout.LayoutParams(mainW, bannerH, Gravity.START | Gravity.TOP);
      lpCenter.leftMargin = peekW + gapPx;
      slideCenter.setOnClickListener(
          v -> host.browse(banner.optString("category"), "", banner.optString("target")));
      slideCenter.setOnTouchListener(
          (v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
              down = e.getX();
              downY = e.getY();
              dragging = false;
              handler.removeCallbacks(next);
              return true;
            }
            if (e.getAction() == MotionEvent.ACTION_MOVE) {
              float dx = Math.abs(e.getX() - down), dy = Math.abs(e.getY() - downY);
              if (dx > dp(c, 12) && dx > dy) {
                dragging = true;
                v.getParent().requestDisallowInterceptTouchEvent(true);
              }
              return true;
            }
            if (e.getAction() == MotionEvent.ACTION_CANCEL) {
              v.getParent().requestDisallowInterceptTouchEvent(false);
              schedule();
              return true;
            }
            if (e.getAction() == MotionEvent.ACTION_UP) {
              float d = e.getX() - down;
              v.getParent().requestDisallowInterceptTouchEvent(false);
              if (Math.abs(d) > dp(c, 36))
                show((index + (d < 0 ? 1 : banners.size() - 1)) % banners.size());
              else if (!dragging && Math.abs(e.getY() - downY) < dp(c, 12)) v.performClick();
              schedule();
              return true;
            }
            return true;
          });
      track.addView(slideCenter, lpCenter);

      // Right Peek
      JSONObject rightBanner = banners.get((index + 1) % banners.size());
      View slideRight = buildSlide(c, rightBanner, mainW, bannerH);
      slideRight.setScaleY(0.92f);
      slideRight.setAlpha(0.85f);
      FrameLayout.LayoutParams lpRight = new FrameLayout.LayoutParams(mainW, bannerH, Gravity.START | Gravity.TOP);
      lpRight.leftMargin = peekW + gapPx + mainW + gapPx;
      slideRight.setOnClickListener(v -> {
        show((index + 1) % banners.size());
        schedule();
      });
      track.addView(slideRight, lpRight);
    }

    addView(track, trackLp);

    if (banners.size() > 1) {
      LinearLayout dots = row(c);
      dots.setGravity(Gravity.CENTER);
      LayoutParams dotsLp = new LayoutParams(-1, -2);
      dotsLp.topMargin = dp(c, 6);
      for (int i = 0; i < banners.size(); i++) {
        final int j = i;
        TextView dot = text(c, i == index ? "━" : "•", 15, true, i == index ? FOREST : LINE);
        dot.setGravity(Gravity.CENTER);
        dot.setContentDescription("Banner " + (i + 1) + (i == index ? ", selected" : ""));
        dot.setSelected(i == index);
        dot.setOnClickListener(
            v -> {
              show(j);
              schedule();
            });
        dots.addView(dot, new LayoutParams(dp(c, 26), dp(c, 26)));
      }
      addView(dots, dotsLp);
    }
  }

  private void advance() {
    show((index + 1) % Math.max(1, banners.size()));
    schedule();
  }

  private void schedule() {
    handler.removeCallbacks(next);
    if (isAttachedToWindow()
        && resumed
        && getWindowVisibility() == View.VISIBLE
        && Settings.Global.getFloat(
                getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1)
            > 0
        && banners.size() > 1) handler.postDelayed(next, 3500);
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
