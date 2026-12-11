package member2account;

import static member5core.Ui.*;

import android.widget.LinearLayout;
import java.util.UUID;
import java.util.function.Consumer;
import member1backend.Http;
import member1backend.Json;
import member5core.StoreActivity;
import org.json.JSONObject;

/** Uses the signed-in store session; never reads old local demonstration balances. */
public final class EcoWalletRepository {
  private EcoWalletRepository() {}

  public static void load(StoreActivity a, LinearLayout target, JSONObject filters,
      Consumer<JSONObject> render) {
    Object generation = new Object();
    target.setTag(generation);
    target.removeAllViews();
    add(target, text(a, "Loading verified return records…", 13, false, MUTED));
    target.post(new Runnable() {
      @Override public void run() {
        if (!target.isAttachedToWindow() || target.getTag() != generation
            || a.isFinishing() || a.isDestroyed()) return;
        if (a.taskRunning()) { target.postDelayed(this, 150); return; }
        a.task("Loading Eco Wallet…", () -> a.repository().ecoQuery(filters), result -> {
          if (!target.isAttachedToWindow() || target.getTag() != generation) return;
          target.removeAllViews();
          render.accept(result);
        }, error -> {
          if (!a.repository().signedIn()) { a.dismissDialogs(); a.render(); return; }
          if (!target.isAttachedToWindow() || target.getTag() != generation) return;
          target.removeAllViews();
          LinearLayout panel = card(a);
          add(panel, text(a, "Eco Wallet unavailable", 17, true, INK));
          gap(panel, 8);
          add(panel, text(a, message(error, "admin".equals(filters.optString("scope"))), 13, false, MUTED));
          gap(panel, 12);
          add(panel, button(a, "Retry", () -> load(a, target, filters, render)));
          add(target, panel);
        });
      }
    });
  }

  public static void submit(StoreActivity a, String action, JSONObject values,
      String requestId, Runnable onSaved) {
    UUID.fromString(requestId);
    JSONObject payload = Json.parse(values.toString());
    Json.put(payload, "request_id", requestId);
    a.task("Saving return record…", () -> a.repository().ecoMutate(action, payload), receipt -> {
      a.dismissDialogs();
      if (onSaved != null) onSaved.run(); else a.render();
      a.toast("Return record saved.");
    }, error -> a.toast(message(error, !"container.request_return".equals(action))));
  }

  public static String message(Throwable error, boolean administrator) {
    if (error instanceof Http.Failure) {
      Http.Failure failure = (Http.Failure) error;
      if ("PGRST202".equals(failure.code) || "42883".equals(failure.code)
          || "42P01".equals(failure.code) || "42703".equals(failure.code))
        return administrator
            ? "Eco Wallet is not installed on this store. Review and apply the supplied Eco-Wallet.sql, then retry."
            : "Container returns are not available from the store yet. Please contact the store; no wallet balance has been loaded.";
      if (failure.status == 401) return "Please sign out and sign in again.";
      if (failure.status == 403 || "42501".equals(failure.code))
        return "This action is not permitted for your account.";
      if (failure.status == 429) return "The store is receiving too many requests. Please retry shortly.";
      if (failure.status >= 500)
        return "The store could not confirm this change. Check history, then retry the same form if needed.";
      String validation = failure.getMessage();
      return validation == null || validation.isEmpty()
          ? "The store could not accept this return record. Please check the form." : validation;
    }
    if (error instanceof java.io.IOException)
      return "The store could not confirm this request. Check your connection and retry the same form; it keeps the same request reference.";
    String value = error.getMessage();
    return value == null || value.isEmpty() ? "The store could not load return records. Please retry." : value;
  }
}
