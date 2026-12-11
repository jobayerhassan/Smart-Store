package member1backend;

import static member5core.Ui.*;

import android.app.DatePickerDialog;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.function.Consumer;
import member5core.StoreActivity;
import org.json.JSONObject;

/** Shared admin presentation and validation; authorization is enforced again by each RPC. */
public final class AdminUi {
  private AdminUi() {}
  public static final ZoneId STORE_ZONE = ZoneId.of("Asia/Dhaka");

  public static boolean authorized(StoreActivity a) {
    return !a.demo() && "ADMIN".equals(Json.object(a.data(), "profile").optString("role"));
  }

  public static String requestId() { return UUID.randomUUID().toString(); }
  public static String today() { return LocalDate.now(STORE_ZONE).toString(); }

  public static void load(StoreActivity a, LinearLayout target, String section,
      JSONObject filters, Consumer<JSONObject> render) {
    Object generation = new Object();
    target.setTag(generation);
    target.removeAllViews();
    if (!authorized(a)) { empty(target, "Administrator access is required."); return; }
    add(target, text(a, "Loading store records…", 13, false, MUTED));
    // Dialog windows can still receive taps while the activity has another task.
    // Queue reads until it finishes; a newer filter or a detached view cancels this read.
    target.post(new Runnable() {
      @Override public void run() {
        if (!target.isAttachedToWindow() || target.getTag() != generation || a.isFinishing() || a.isDestroyed()) return;
        if (a.taskRunning()) { target.postDelayed(this, 150); return; }
        a.task("Loading admin records…", () -> a.repository().adminQuery(section, filters), result -> {
          if (!target.isAttachedToWindow() || target.getTag() != generation) return;
          target.removeAllViews();
          render.accept(result);
        }, error -> {
          if (!a.repository().signedIn()) { a.dismissDialogs(); a.render(); a.toast(message(error)); return; }
          if (!target.isAttachedToWindow() || target.getTag() != generation) return;
          target.removeAllViews();
          failureCard(a, target, error, () -> load(a, target, section, filters, render));
        });
      }
    });
  }

  public static void submit(StoreActivity a, String action, JSONObject payload, String requestId) {
    if (!authorized(a)) throw new IllegalStateException("Administrator access is required.");
    UUID.fromString(requestId);
    JSONObject request = Json.parse(payload.toString());
    Json.put(request, "request_id", requestId);
    a.task("Saving store record…", () -> a.repository().adminMutate(action, request), receipt -> {
      a.dismissDialogs();
      a.render();
      a.toast(receipt.optBoolean("refresh_pending")
          ? "Saved. Refresh again to update the catalog snapshot." : "Store record saved.");
    });
  }

  public static String message(Throwable error) {
    if (error instanceof StoreRepository.AdminApiFailure) return error.getMessage();
    if (error instanceof Http.Failure) {
      Http.Failure failure = (Http.Failure) error;
      if ("PGRST202".equals(failure.code))
        return "A requested database function is unavailable. Check the database deployment and API schema cache.";
      if ("42883".equals(failure.code) || "42P01".equals(failure.code) || "42703".equals(failure.code))
        return "A required database object is unavailable. Check the database update and its error result.";
      if (failure.status == 401)
        return "Your sign-in could not be verified. Sign out, then sign in again.";
      if (failure.status == 403 || "42501".equals(failure.code))
        return "Admin access was not approved. Refresh account access or sign in with the approved store account.";
      if (failure.status == 404)
        return "The requested store API address was not found. Check the connected project.";
    }
    if (error instanceof java.net.UnknownHostException || error instanceof java.net.ConnectException)
      return "Could not reach the store. Check your internet connection and try again.";
    if (error instanceof java.net.SocketTimeoutException)
      return "The store took too long to respond. Try again.";
    String value = error.getMessage();
    return value == null || value.trim().isEmpty() ? "Could not load store records. Try again." : value;
  }

  private static void failureCard(StoreActivity a, LinearLayout target, Throwable error, Runnable retry) {
    StoreRepository.AdminApiFailure failure = error instanceof StoreRepository.AdminApiFailure
        ? (StoreRepository.AdminApiFailure) error : null;
    StoreRepository.AdminApiFailure.Kind kind = failure == null ? null : failure.kind;
    String heading = "Unable to load records";
    if (kind != null) switch (kind) {
      case SETUP_REQUIRED: heading = "Admin setup required"; break;
      case SCHEMA_MISMATCH: heading = "Admin update needs checking"; break;
      case AUTH_REQUIRED: heading = "Sign in again"; break;
      case ACCESS_DENIED: heading = "Admin access required"; break;
      case API_ROUTE: heading = "Check store connection"; break;
      case NETWORK: heading = "Connection interrupted"; break;
      case SERVICE: heading = "Service unavailable"; break;
      default: break;
    }
    LinearLayout panel = card(a);
    add(panel, text(a, heading, 18, true, INK));
    gap(panel, 8);
    add(panel, text(a, message(error), 14, false, MUTED));
    gap(panel, 16);
    boolean setup = kind == StoreRepository.AdminApiFailure.Kind.SETUP_REQUIRED
        || kind == StoreRepository.AdminApiFailure.Kind.SCHEMA_MISMATCH;
    if (setup) {
      add(panel, button(a, "View setup steps", () -> setupSteps(a, failure)));
      add(panel, link(a, "Retry after setup", retry));
    } else {
      add(panel, button(a, "Retry", retry));
      if (kind == StoreRepository.AdminApiFailure.Kind.ACCESS_DENIED)
        add(panel, link(a, "Refresh account access", a::refresh));
      if (kind == StoreRepository.AdminApiFailure.Kind.AUTH_REQUIRED)
        add(panel, link(a, "Sign out", a::signOut));
    }
    add(panel, link(a, "Connection details", () -> connectionDetails(a, error)));
    add(target, panel);
  }

  private static String connectedProject(StoreActivity a) {
    try {
      String host = java.net.URI.create(a.repository().projectUrl()).getHost();
      if (host != null && host.matches("[A-Za-z0-9.-]+")) return host;
    } catch (IllegalArgumentException ignored) {}
    return "Project address unavailable";
  }

  private static void setupSteps(StoreActivity a, StoreRepository.AdminApiFailure failure) {
    LinearLayout content = column(a);
    add(content, text(a, "Use the existing Supabase project connected to this app.", 15, true, INK));
    gap(content, 8);
    TextView project = text(a, connectedProject(a), 13, false, FOREST);
    project.setTextIsSelectable(true);
    add(content, project);
    gap(content, 16);
    add(content, text(a, "1. Open this project in Supabase and choose SQL Editor.", 14, false, INK));
    gap(content, 10);
    boolean missingHelper = failure != null && "42883".equals(failure.code);
    boolean missingService = failure != null
        && failure.kind == StoreRepository.AdminApiFailure.Kind.SETUP_REQUIRED;
    String instruction = missingHelper
        ? "2. This error reports a missing database function. If the admin service is already installed, run the supplied Admin-Repair.sql to restore its missing compatibility helpers. Check the SQL result for errors."
        : missingService
            ? "2. If the admin service has not been installed, run the complete Admin.sql supplied with this update. If it is installed, check the API schema cache and the connection details first."
            : "2. Check Connection details and the supplied Modern-Admin.md guide. A missing table or column needs the matching database update; do not reset the database.";
    add(content, text(a, instruction, 14, false, INK));
    gap(content, 10);
    add(content, text(a, "3. Return to the app and tap Retry after setup.", 14, false, INK));
    gap(content, 16);
    add(content, text(a, "If the update has already completed and the same error remains, compare the error code with the server logs. This app keeps your existing store connection; no second database is needed.", 13, false, MUTED));
    a.showDialog("Complete admin setup", content, "Done", () -> {});
  }

  private static void connectionDetails(StoreActivity a, Throwable error) {
    String endpoint = "Admin service";
    String code = "";
    int status = 0;
    if (error instanceof StoreRepository.AdminApiFailure) {
      StoreRepository.AdminApiFailure failure = (StoreRepository.AdminApiFailure) error;
      endpoint = failure.endpoint.isEmpty() ? endpoint : failure.endpoint;
      code = failure.code;
      status = failure.status;
    } else if (error instanceof Http.Failure) {
      code = ((Http.Failure) error).code;
      status = ((Http.Failure) error).status;
    }
    // Diagnostics deliberately omit response bodies, API keys, tokens and request payloads.
    String details = "App: " + AdminDesign.EDITION + " · " + bd.edu.smartstore.BuildConfig.VERSION_NAME
        + "\nProject: " + connectedProject(a) + "\nService: " + endpoint;
    if (status > 0) details += "\nHTTP status: " + status;
    if (code.matches("[A-Za-z0-9_]{1,40}")) details += "\nError code: " + code;
    LinearLayout content = column(a);
    TextView display = text(a, details, 14, false, INK);
    display.setTextIsSelectable(true);
    add(content, display);
    gap(content, 12);
    add(content, text(a, "Use these details to match the app to the correct project when checking its setup.", 13, false, MUTED));
    a.showDialog("Connection details", content, "Done", () -> {});
  }

  public static EditText decimalInput(LinearLayout parent, String label, String value) {
    EditText field = input(parent, label, value);
    field.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
    return field;
  }

  private static String latin(String value) {
    String result = value.trim();
    for (int i = 0; i < 10; i++) result = result.replace((char) ('০' + i), (char) ('0' + i));
    return result;
  }

  public static BigDecimal decimal(EditText field, String label, boolean allowZero) {
    try {
      String raw = latin(field.getText().toString());
      if (!raw.matches("[0-9]+(?:\\.[0-9]{1,2})?")) throw new NumberFormatException();
      BigDecimal amount = new BigDecimal(raw);
      if (amount.signum() < 0 || (!allowZero && amount.signum() == 0)
          || amount.compareTo(new BigDecimal("10000000")) > 0) throw new NumberFormatException();
      return amount;
    } catch (NumberFormatException error) {
      throw new IllegalArgumentException(label + " must be " + (allowZero ? "zero or positive" : "positive")
          + ", up to 10,000,000, with at most two decimal places.");
    }
  }

  public static int integer(EditText field, String label, int min, int max) {
    try {
      String value = latin(field.getText().toString());
      if (!value.matches("[+-]?[0-9]+")) throw new NumberFormatException();
      int number = Integer.parseInt(value);
      if (number < min || number > max) throw new NumberFormatException();
      return number;
    } catch (NumberFormatException error) {
      throw new IllegalArgumentException(label + " must be a whole number from " + min + " to " + max + ".");
    }
  }

  public static EditText dateInput(LinearLayout parent, String label, String value) {
    EditText field = input(parent, label, value);
    field.setFocusable(false);
    field.setOnClickListener(v -> {
      LocalDate initial;
      try { initial = LocalDate.parse(field.getText().toString()); }
      catch (Exception ignored) { initial = LocalDate.now(STORE_ZONE); }
      DatePickerDialog picker = new DatePickerDialog(parent.getContext(), (view, year, month, day) ->
          field.setText(LocalDate.of(year, month + 1, day).toString()),
          initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth());
      if (parent.getContext() instanceof StoreActivity) {
        StoreActivity activity = (StoreActivity) parent.getContext();
        activity.registerDialog(picker);
        picker.setOnDismissListener(dialog -> activity.unregisterDialog(picker));
      }
      picker.show();
    });
    return field;
  }

  public static String date(String value) {
    if (value == null || value.isEmpty() || "null".equals(value)) return "—";
    try {
      return OffsetDateTime.parse(value.replace(' ', 'T')).atZoneSameInstant(STORE_ZONE)
          .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm"));
    } catch (Exception ignored) {
      try { return LocalDate.parse(value).format(DateTimeFormatter.ofPattern("dd MMM yyyy")); }
      catch (Exception invalid) { return value; }
    }
  }

  public static void empty(LinearLayout target, String message) {
    add(target, text(target.getContext(), message, 13, false, MUTED));
  }

  public static void item(LinearLayout parent, String heading, String subtitle, Runnable action) {
    LinearLayout item = card(parent.getContext());
    add(item, text(parent.getContext(), heading, 15, true, INK));
    gap(item, 5);
    if (subtitle != null && !subtitle.isEmpty()) add(item, text(parent.getContext(), subtitle, 12, false, MUTED));
    if (action != null) {
      item.setFocusable(true);
      item.setOnClickListener(v -> action.run());
    }
    add(parent, item);
    gap(parent, 10);
  }

  public static void pager(StoreActivity a, LinearLayout parent, JSONObject data, Consumer<Integer> page) {
    int total = data.optInt("total"), offset = data.optInt("offset"), limit = data.optInt("limit", 30);
    int count = Json.array(data, "items").length();
    gap(parent, 8);
    add(parent, text(a, total == 0 ? "No records" : (offset + 1) + "–" + (offset + count) + " of " + total,
        12, false, MUTED));
    LinearLayout buttons = row(a);
    Button previous = button(a, "Previous", () -> page.accept(Math.max(0, offset - limit)));
    previous.setEnabled(offset > 0);
    Button next = button(a, "Next", () -> page.accept(offset + limit));
    next.setEnabled(offset + count < total);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.rightMargin = dp(a, 8);
    buttons.addView(previous, lp);
    buttons.addView(next, new LinearLayout.LayoutParams(0, -2, 1));
    gap(parent, 8);
    add(parent, buttons);
  }
}
