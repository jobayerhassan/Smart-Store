package bd.edu.smartstore.screens.account;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import bd.edu.smartstore.ui.ArtView;
import bd.edu.smartstore.ui.components.Ui;

/** XML adapter for the existing logo. Artwork and its existing colour are unchanged. */
public final class LoginLogoView extends FrameLayout {
  public LoginLogoView(Context context, AttributeSet attrs) {
    super(context, attrs);
    addView(new ArtView(context, "leaf", true, Ui.FOREST), new LayoutParams(-1, -1));
  }
}
