/*
 * @author Member 2
 */
package member2account;


import member1backend.AccountScreens;
import static member5core.Ui.*;

import android.graphics.Typeface;
import android.text.method.PasswordTransformationMethod;
import android.util.Patterns;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import bd.edu.smartstore.BuildConfig;
import bd.edu.smartstore.R;
import member1backend.Http;
import member5core.StoreActivity;

/** Customer welcome screen. Owner setup and preview stay in the unconfigured build menu. */
public final class LoginScreen {
  private LoginScreen() {}

  public static View build(StoreActivity a) {
    ViewGroup container = a.findViewById(android.R.id.content);
    View p = a.getLayoutInflater().inflate(R.layout.screen_login, container, false);
    View options = p.findViewById(R.id.login_options);
    options.setVisibility(BuildConfig.STORE_URL.isEmpty() ? View.VISIBLE : View.GONE);
    options.setOnClickListener(v -> buildOptions(a));
    EditText email = p.findViewById(R.id.auth_email);
    EditText password = p.findViewById(R.id.auth_password);
    password.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
    ImageButton reveal = p.findViewById(R.id.login_password_toggle);
    reveal.setOnClickListener(
        v -> {
          boolean hidden =
              password.getTransformationMethod() instanceof PasswordTransformationMethod;
          password.setTransformationMethod(
              hidden ? null : PasswordTransformationMethod.getInstance());
          password.setSelection(password.length());
          reveal.setImageResource(hidden ? R.drawable.login_eye_on : R.drawable.login_eye_off);
          reveal.setContentDescription(hidden ? "Hide password" : "Show password");
        });
    p.findViewById(R.id.login_forgot)
        .setOnClickListener(v -> AccountScreens.reset(a, email.getText().toString()));
    TextView error = p.findViewById(R.id.login_error);
    Button sign = p.findViewById(R.id.login_submit);
    sign.setOnClickListener(
        v -> {
          email.setError(null);
          password.setError(null);
          error.setVisibility(View.GONE);
          String e = email.getText().toString().trim(), pw = password.getText().toString();
          if (!Patterns.EMAIL_ADDRESS.matcher(e).matches()) {
            email.setError("Enter a valid email address.");
            email.requestFocus();
            return;
          }
          if (pw.isEmpty()) {
            password.setError("Enter your password.");
            password.requestFocus();
            return;
          }
          if (!a.repository().configured()) {
            showError(
                error,
                "Online sign-in is not set up in this build yet. Use ⋮ → Store setup, or explore"
                    + " the preview from that menu.");
            return;
          }
          sign.setEnabled(false);
          sign.setText(R.string.login_signing_in);
          a.hideKeyboard();
          a.task(
              "Signing in…",
              () -> {
                a.repository().login(e, pw);
                return true;
              },
              result -> {
                password.setText("");
                a.routeAfterSignIn();
                a.checkUpdate(false);
              },
              failure -> {
                sign.setEnabled(true);
                sign.setText(R.string.login_sign_in);
                showError(error, a.friendlyError(failure));
                if (failure instanceof Http.Failure
                    && "email_not_confirmed".equals(((Http.Failure) failure).code))
                  AccountScreens.verify(a, "email", false, e);
              });
        });
    password.setOnEditorActionListener(
        (v, action, event) -> {
          if (action == EditorInfo.IME_ACTION_DONE) {
            if (sign.isEnabled()) sign.performClick();
            return true;
          }
          return false;
        });
    p.findViewById(R.id.login_create).setOnClickListener(v -> AccountScreens.register(a));
    p.findViewById(R.id.login_google).setOnClickListener(v -> a.startGoogleSignIn());
    p.findViewById(R.id.login_connection)
        .setOnClickListener(
            v ->
                a.task(
                    "Checking cloud connection…",
                    () -> a.repository().systemHealth(),
                    health ->
                        a.toast(
                            "Supabase: "
                                + health.optString("supabase", "Unknown")
                                + " · Google: "
                                + health.optString("google", "Unknown"))));
    return p;
  }

  private static void showError(TextView view, String message) {
    view.setText(message);
    view.setVisibility(View.VISIBLE);
    view.announceForAccessibility(message);
  }

  public static void showFailure(StoreActivity a, Throwable failure) {
    View content = a.findViewById(android.R.id.content);
    TextView error = content.findViewWithTag("login_error");
    if (error != null) showError(error, a.friendlyError(failure));
    Button sign = content.findViewWithTag("v2_login_submit");
    if (sign != null) {
      sign.setEnabled(true);
      sign.setText(R.string.login_sign_in);
    }
  }

  private static void buildOptions(StoreActivity a) {
    LinearLayout options = card(a);
    add(
        options,
        text(
            a,
            "For the owner of this development build. Customer releases have the store connection"
                + " already set up.",
            13,
            false,
            MUTED));
    gap(options, 16);
    add(
        options,
        button(
            a,
            "Store setup",
            () -> {
              a.dismissDialogs();
              AccountScreens.connect(a);
            }));
    gap(options, 12);
    Button preview =
        button(
            a,
            "Explore preview",
            () ->
                a.task(
                    "Opening preview…",
                    () -> {
                      a.repository().enterDemo();
                      return true;
                    },
                    result -> {
                      a.dismissDialogs();
                      a.navigate("Home");
                    }));
    preview.setTag("v2_preview");
    add(options, preview);
    a.showDialog("Build options", options, "Done", () -> {});
  }
}
