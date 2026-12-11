/*
 * @author Member 2
 * Logical team ownership; existing physical package location is intentionally retained.
 */
package member2account;

import static org.junit.Assert.*;

import android.animation.ObjectAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Looper;
import android.os.Parcel;
import android.provider.Settings;
import android.text.method.PasswordTransformationMethod;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import member5core.StoreActivity;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowChoreographer;

/** Exercises the customer sign-in flow without a live service or any real credentials. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35, qualifiers = "w360dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@LooperMode(LooperMode.Mode.PAUSED)
public class LoginFlowTest {
  private ActivityController<StoreActivity> controller;
  private StoreActivity app;

  @Before
  public void openUnconfiguredStore() {
    Context context = RuntimeEnvironment.getApplication();
    context.getSharedPreferences("secure-session", 0).edit().clear().commit();
    // Explicit empty values prevent a developer's optional build config from contacting a server.
    context
        .getSharedPreferences("store-config", 0)
        .edit()
        .clear()
        .putString("url", "")
        .putString("key", "")
        .commit();
    Settings.Global.putFloat(
        context.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 0);
    controller = Robolectric.buildActivity(StoreActivity.class).setup().visible();
    app = controller.get();
  }

  @After
  public void closeStore() {
    controller.pause().stop().destroy();
  }

  @Test
  public void missingOrInvalidCredentialsShowInlineErrorsWithoutClearingInput() throws Exception {
    EditText email = email();
    EditText password = password();
    tagged("v2_login_submit").performClick();
    assertTrue("Missing credentials need an inline explanation", !inlineError().isEmpty());

    email.setText("not-an-email");
    password.setText("Keep this password");
    tagged("v2_login_submit").performClick();
    assertTrue("Invalid email should be identified", inlineError().toLowerCase().contains("email"));
    assertEquals("not-an-email", email().getText().toString());
    assertEquals("Keep this password", password().getText().toString());

    email.setText("customer@example.test");
    password.setText("");
    tagged("v2_login_submit").performClick();
    assertTrue(
        "Missing password should be identified", inlineError().toLowerCase().contains("password"));
    assertEquals("customer@example.test", email().getText().toString());
    assertSame("Validation must not recreate the form", email, email());
  }

  @Test
  public void unconfiguredLoginShowsPersistentExplanationAndRetainsCredentials() throws Exception {
    EditText email = email();
    EditText password = password();
    email.setText("customer@example.test");
    password.setText("Example password 42");
    tagged("v2_login_submit").performClick();
    waitFor(() -> !inlineError().isEmpty());
    String explanation = inlineError();
    assertTrue(
        "Explain store availability rather than silently failing",
        explanation.toLowerCase().contains("store") || explanation.toLowerCase().contains("ready"));
    Shadows.shadowOf(Looper.getMainLooper()).idleFor(5, TimeUnit.SECONDS);
    assertEquals(
        "Error remains available after a toast would disappear", explanation, inlineError());
    assertSame(email, email());
    assertSame(password, password());
    assertEquals("customer@example.test", email().getText().toString());
    assertEquals("Example password 42", password().getText().toString());
    assertTrue("Customer can retry", tagged("v2_login_submit").isEnabled());
  }

  @Test
  public void failedAsyncWorkKeepsFormAndRejectsDuplicateSubmission() throws Exception {
    EditText email = email();
    EditText password = password();
    email.setText("customer@example.test");
    password.setText("Remember my input");
    CountDownLatch started = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    AtomicInteger calls = new AtomicInteger();
    AtomicReference<Throwable> failure = new AtomicReference<>();
    try {
      app.task(
          "Signing in…",
          () -> {
            calls.incrementAndGet();
            started.countDown();
            if (!release.await(10, TimeUnit.SECONDS))
              throw new AssertionError("Test release timed out");
            throw new IllegalArgumentException("Incorrect email or password.");
          },
          result -> fail("Failed work must not report success"),
          failure::set);
      assertTrue("Worker started", started.await(5, TimeUnit.SECONDS));
      app.task("Signing in…", () -> calls.incrementAndGet(), result -> {});
      release.countDown();
      waitFor(() -> failure.get() != null);
      assertEquals("A second tap must not run another sign-in", 1, calls.get());
      assertEquals("Incorrect email or password.", failure.get().getMessage());
      assertSame("Failure must not replace the customer's form", email, email());
      assertSame(password, password());
      assertEquals("customer@example.test", email().getText().toString());
      assertEquals("Remember my input", password().getText().toString());
      assertEquals(
          "Touch interaction is restored after failure",
          0,
          app.getWindow().getAttributes().flags & WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    } finally {
      release.countDown();
    }
  }

  @Test
  public void passwordVisibilityCanToggleWithoutChangingTypedPassword() {
    EditText password = password();
    password.setText("a Visible Password!42");
    password.setSelection(password.length());
    assertTrue(password.getTransformationMethod() instanceof PasswordTransformationMethod);
    tagged("login_password_toggle").performClick();
    assertFalse(password.getTransformationMethod() instanceof PasswordTransformationMethod);
    assertEquals("a Visible Password!42", password.getText().toString());
    assertEquals(password.length(), password.getSelectionEnd());
    tagged("login_password_toggle").performClick();
    assertTrue(password.getTransformationMethod() instanceof PasswordTransformationMethod);
    assertEquals("a Visible Password!42", password.getText().toString());
  }

  @Test
  public void primaryLoginControlsFitSmallPhoneWithoutTechnicalSetupClutter() throws Exception {
    measure(360, 640);
    capture("01-login-small", 360, 640);
    android.view.ViewParent parent = email().getParent();
    while (!(parent instanceof android.widget.ScrollView)) parent = parent.getParent();
    android.widget.ScrollView scrolling = (android.widget.ScrollView) parent;
    for (String tag :
        new String[] {
          "v2_login_email", "v2_login_password", "v2_login_submit", "login_forgot", "login_create"
        }) {
      View view = tagged(tag);
      Rect inside = new Rect();
      view.getDrawingRect(inside);
      scrolling.offsetDescendantRectToMyCoords(view, inside);
      scrolling.scrollTo(0, Math.max(0, inside.bottom - scrolling.getHeight() + 16));
      Rect visible = new Rect();
      assertTrue(tag + " must be reachable by scrolling", view.getGlobalVisibleRect(visible));
      assertEquals(tag + " must not be clipped vertically", view.getHeight(), visible.height());
      assertTrue(tag + " must be inside the screen", visible.top >= 0 && visible.bottom <= 640);
      assertTrue(
          tag + " must not overflow horizontally", visible.left >= 0 && visible.right <= 360);
    }
    assertNotNull(tagged("login_hero"));
    assertNull(
        "Preview is a secondary setup action",
        app.getWindow().getDecorView().findViewWithTag("v2_preview"));
    String visibleCopy = visibleText(app.getWindow().getDecorView()).toLowerCase();
    for (String technicalCopy :
        new String[] {
          "supabase", "publishable", "connect your store", "verify email /", "owner access"
        }) {
      assertFalse(
          "The sign-in form should not expose " + technicalCopy,
          visibleCopy.contains(technicalCopy));
    }
    capture("03-login-small-scrolled", 360, 640);
  }

  @Test
  public void existingSignupAndRecoveryRoutesRemainConnected() {
    tagged("login_create").performClick();
    Shadows.shadowOf(Looper.getMainLooper()).idle();
    AlertDialog signup = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals("Create your account", Shadows.shadowOf(signup).getTitle());
    signup.dismiss();
    email().setText("customer@example.test");
    tagged("login_forgot").performClick();
    Shadows.shadowOf(Looper.getMainLooper()).idle();
    AlertDialog recovery = ShadowAlertDialog.getLatestAlertDialog();
    assertEquals("Reset password", Shadows.shadowOf(recovery).getTitle());
    assertTrue(visibleText(recovery.getWindow().getDecorView()).contains("customer@example.test"));
  }

  @Test
  public void googleButtonNeverInventsASignedInSession() {
    tagged("login_google").performClick();
    assertFalse(app.repository().signedIn());
    assertFalse(app.repository().demo());
    assertTrue(
        org.robolectric.shadows.ShadowToast.getTextOfLatestToast().contains("not available"));
  }

  @Test
  @Config(sdk = 35, qualifiers = "w411dp-h891dp-mdpi")
  public void roomyWelcomeScreenRendersOnTallPhone() throws Exception {
    measure(411, 891);
    Rect visible = new Rect();
    View create = tagged("login_create");
    assertTrue(create.getGlobalVisibleRect(visible));
    assertEquals(create.getHeight(), visible.height());
    capture("02-login-tall", 411, 891);
  }

  @Test
  public void failedDialogWorkRetainsFieldsAndAllowsSuccessfulRetry() throws Exception {
    LinearLayout form = new LinearLayout(app);
    form.setOrientation(LinearLayout.VERTICAL);
    EditText field = new EditText(app);
    field.setTag("test_account_email");
    field.setText("customer@example.test");
    form.addView(field);
    AtomicInteger attempts = new AtomicInteger();
    AtomicInteger completed = new AtomicInteger();
    app.showDialog(
        "Create your account",
        form,
        "Create account",
        () -> {
          app.task(
              "Creating account…",
              () -> {
                int attempt = attempts.incrementAndGet();
                if (attempt == 1) throw new IllegalArgumentException("Please try again shortly.");
                return attempt;
              },
              completed::set);
        });
    AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
    assertNotNull(dialog);
    // AlertDialog dispatches its OnShowListener through the main queue. Let it install
    // the custom submit listener before simulating a customer's tap.
    Shadows.shadowOf(Looper.getMainLooper()).idle();
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    assertFalse(
        "Repeated submissions should be disabled while work is running",
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
    TextView error = dialog.getWindow().getDecorView().findViewWithTag("dialog_error");
    waitFor(() -> error.getVisibility() == View.VISIBLE && error.getText().length() > 0);
    assertTrue("A failed request must keep the customer's form open", dialog.isShowing());
    assertSame(field, dialog.getWindow().getDecorView().findViewWithTag("test_account_email"));
    assertEquals("customer@example.test", field.getText().toString());
    assertEquals("Please try again shortly.", error.getText().toString());
    assertTrue(
        "The customer can correct or retry",
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).isEnabled());
    field.setText("corrected@example.test");
    dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
    waitFor(() -> completed.get() == 2);
    assertEquals(2, attempts.get());
    assertFalse("Successful completion closes the form", dialog.isShowing());
    assertEquals("corrected@example.test", field.getText().toString());
  }

  @Test
  public void welcomeCartMovesWhenAllowedAndStopsWhenScreenIsRemoved() throws Exception {
    boolean wasPaused = ShadowChoreographer.isPaused();
    Duration previousFrameDelay = ShadowChoreographer.getFrameDelay();
    // Robolectric's default unpaused Choreographer fast-forwards a complete animation
    // during one queue drain. Drive 16 ms frames explicitly to observe an intermediate pose.
    ShadowChoreographer.setPaused(true);
    ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
    try {
      Settings.Global.putFloat(
          app.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1);
      app.render();
      measure(360, 640);
      Shadows.shadowOf(Looper.getMainLooper()).idle();
      ViewGroup hero = (ViewGroup) tagged("login_hero");
      hero.onWindowFocusChanged(true);
      ImageView cart = null;
      for (int i = 0; i < hero.getChildCount(); i++)
        if (hero.getChildAt(i) instanceof ImageView) cart = (ImageView) hero.getChildAt(i);
      assertNotNull("Welcome artwork exists", cart);
      Field animationField = hero.getClass().getDeclaredField("floating");
      animationField.setAccessible(true);
      ObjectAnimator animation = (ObjectAnimator) animationField.get(hero);
      assertNotNull("Motion should run while welcome screen is visible", animation);
      org.robolectric.shadows.ShadowValueAnimator animationShadow =
          org.robolectric.shadow.api.Shadow.extract(animation);
      assertEquals(
          "Welcome motion repeats while attached",
          ObjectAnimator.INFINITE,
          animationShadow.getActualRepeatCount());
      float before = cart.getTranslationY();
      // Advance the actual animator deterministically: Robolectric limits infinite repeats
      // and can fast-forward its native frame clock during View layout.
      animation.setCurrentPlayTime(1200);
      assertNotEquals(
          "The grocery artwork should visibly float", before, cart.getTranslationY(), 0.1f);
      Settings.Global.putFloat(
          app.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 0);
      app.render();
      assertFalse(hero.isAttachedToWindow());
      assertFalse("Detached screen must not keep animating", animation.isStarted());
      assertNull(animationField.get(hero));
    } finally {
      Settings.Global.putFloat(
          app.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 0);
      ShadowChoreographer.setFrameDelay(previousFrameDelay);
      ShadowChoreographer.setPaused(wasPaused);
    }
  }

  @Test
  public void rotatingLoginKeepsEmailWithoutWritingPasswordIntoSavedState() {
    email().setText("customer@example.test");
    String secret = "Do not put this in saved state 42!";
    password().setText(secret);
    Bundle saved = new Bundle();
    controller.saveInstanceState(saved);
    assertFalse(
        "Password must not be persisted in activity saved state", containsString(saved, secret));
    Parcel parcel = Parcel.obtain();
    try {
      saved.writeToParcel(parcel, 0);
      String persisted = new String(parcel.marshall(), StandardCharsets.UTF_16LE);
      assertFalse(
          "Password must not be stored inside a view's saved Parcelable state",
          persisted.contains(secret));
    } finally {
      parcel.recycle();
    }
    controller.recreate();
    app = controller.get();
    assertEquals("customer@example.test", email().getText().toString());
  }

  private View tagged(String tag) {
    View view = app.getWindow().getDecorView().findViewWithTag(tag);
    assertNotNull("Missing control: " + tag, view);
    return view;
  }

  private EditText email() {
    return (EditText) tagged("v2_login_email");
  }

  private EditText password() {
    return (EditText) tagged("v2_login_password");
  }

  private String inlineError() {
    View error = app.getWindow().getDecorView().findViewWithTag("login_error");
    if (error instanceof TextView
        && error.getVisibility() == View.VISIBLE
        && ((TextView) error).getText().length() > 0)
      return ((TextView) error).getText().toString();
    if (email().getError() != null) return email().getError().toString();
    if (password().getError() != null) return password().getError().toString();
    return "";
  }

  private void waitFor(BooleanSupplier condition) throws Exception {
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    do {
      Shadows.shadowOf(Looper.getMainLooper()).idle();
      if (condition.getAsBoolean()) return;
      Thread.sleep(10);
    } while (System.nanoTime() < deadline);
    fail("Timed out waiting for sign-in work");
  }

  private void measure(int width, int height) {
    View decor = app.getWindow().getDecorView();
    decor.measure(
        View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
    decor.layout(0, 0, width, height);
  }

  private void capture(String name, int width, int height) throws Exception {
    measure(width, height);
    Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
    app.getWindow().getDecorView().draw(new Canvas(bitmap));
    File directory = new File("build/visual-login");
    directory.mkdirs();
    try (FileOutputStream output = new FileOutputStream(new File(directory, name + ".png"))) {
      bitmap.compress(Bitmap.CompressFormat.PNG, 100, output);
    }
    bitmap.recycle();
  }

  private String visibleText(View view) {
    if (view.getVisibility() != View.VISIBLE) return "";
    StringBuilder result = new StringBuilder();
    if (view instanceof TextView) result.append(((TextView) view).getText()).append('\n');
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++)
        result.append(visibleText(group.getChildAt(i)));
    }
    return result.toString();
  }

  private boolean containsString(Object value, String expected) {
    if (value instanceof CharSequence) return value.toString().contains(expected);
    if (value instanceof Bundle) {
      Bundle bundle = (Bundle) value;
      for (String key : bundle.keySet()) if (containsString(bundle.get(key), expected)) return true;
    } else if (value instanceof SparseArray<?>) {
      SparseArray<?> array = (SparseArray<?>) value;
      for (int i = 0; i < array.size(); i++)
        if (containsString(array.valueAt(i), expected)) return true;
    } else if (value instanceof Object[]) {
      for (Object item : (Object[]) value) if (containsString(item, expected)) return true;
    }
    return false;
  }
}
