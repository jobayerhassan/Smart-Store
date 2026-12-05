package bd.edu.smartstore.screens.account;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.provider.Settings;
import android.view.*;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.*;
import bd.edu.smartstore.R;

/** The original welcome artwork, with gentle motion only while the screen is visible. */
public final class LoginHero extends FrameLayout {
  private final ImageView cart;
  private ObjectAnimator floating;

  public LoginHero(Context c, android.util.AttributeSet attrs) {
    super(c, attrs);
    setClipChildren(false);
    cart = new ImageView(c);
    cart.setImageResource(R.drawable.login_grocery_basket);
    cart.setScaleType(ImageView.ScaleType.FIT_CENTER);
    cart.setContentDescription("A green basket of fresh groceries");
    addView(cart, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
  }

  private void updateMotion() {
    if (cart == null) return;
    boolean allowed =
        Settings.Global.getFloat(
                getContext().getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1)
            > 0;
    if (!allowed || !isAttachedToWindow() || getWindowVisibility() != VISIBLE) {
      if (floating != null) {
        floating.cancel();
        floating = null;
      }
      cart.setTranslationY(0);
      return;
    }
    if (floating == null) {
      floating = ObjectAnimator.ofFloat(cart, View.TRANSLATION_Y, 0, -dp(getContext(), 6), 0);
      floating.setDuration(3900);
      floating.setRepeatCount(ObjectAnimator.INFINITE);
      floating.setInterpolator(new AccelerateDecelerateInterpolator());
      floating.start();
    } else if (floating.isPaused()) floating.resume();
  }

  @Override
  protected void onAttachedToWindow() {
    super.onAttachedToWindow();
    updateMotion();
  }

  @Override
  protected void onDetachedFromWindow() {
    if (floating != null) {
      floating.cancel();
      floating = null;
    }
    super.onDetachedFromWindow();
  }

  @Override
  protected void onWindowVisibilityChanged(int visibility) {
    super.onWindowVisibilityChanged(visibility);
    updateMotion();
  }

  @Override
  public void onWindowFocusChanged(boolean focus) {
    super.onWindowFocusChanged(focus);
    if (focus) updateMotion();
    else if (floating != null) floating.pause();
  }
}
