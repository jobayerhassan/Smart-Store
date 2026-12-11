/*
 * @author Member 4
 * Logical team ownership; existing physical package location is intentionally retained.
 */
package member4shopping;

import static member5core.Ui.*;

import android.view.*;
import android.widget.*;
import member1backend.Json;
import member1backend.AccountScreens;
import member5core.ArtView;
import member5core.StoreActivity;
import java.util.*;
import org.json.*;

public final class OrderScreens {
  public static View orders(StoreActivity a) {
    LinearLayout p = column(a);
    boolean admin = "ADMIN".equals(Json.object(a.data(), "profile").optString("role"));
    title(p, admin ? "Store orders" : "Your orders", "Follow every step, from basket to doorstep.");
    add(p, link(a, "Refresh order status ↻", a::refresh));
    List<JSONObject> orders = Json.list(a.data(), "orders");
    if (orders.isEmpty()) {
      add(
          p,
          text(
              a,
              a.demo()
                  ? "Sign in to place and track real orders."
                  : "Your first order will appear here.",
              14,
              false,
              MUTED));
      return p;
    }
    for (JSONObject order : orders) {
      LinearLayout card = card(a);
      String status = order.optString("status");
      add(card, text(a, "Order #" + order.optLong("id"), 19, true, INK));
      gap(card, 8);
      pill(card, status.replace('_', ' '), MINT);
      gap(card, 10);
      add(
          card,
          text(
              a,
              order.optString("created_at").replace('T', ' ').split("\\.")[0],
              11,
              false,
              MUTED));
      gap(card, 10);
      for (JSONObject item : Json.list(order, "items")) {
        add(
            card,
            text(
                a,
                item.optInt("quantity")
                    + " × "
                    + item.optString("name")
                    + "  "
                    + money(item.optInt("quantity") * item.optDouble("price")),
                12,
                false,
                INK));
        gap(card, 5);
      }
      gap(card, 10);
      add(card, text(a, "Total  " + money(order.optDouble("total")), 18, true, FOREST));
      gap(card, 10);
      add(
          card,
          text(a, AccountScreens.formatAddress(Json.object(order, "address")), 12, false, MUTED));
      gap(card, 10);
      if (status.equals("NEW") || status.equals("CONFIRMED"))
        add(
            card,
            link(
                a,
                "Cancel order",
                () ->
                    a.confirm(
                        "Cancel order",
                        "Cancel order #" + order.optLong("id") + "?",
                        () -> a.mutate("order.cancel", Json.obj("id", order.optLong("id"))))));
      if (!admin)
        add(
            card,
            link(
                a,
                "Buy these again",
                () ->
                    a.confirm(
                        "Replace basket",
                        "Replace your current basket with this order's available items?",
                        () -> a.mutate("order.reorder", Json.obj("id", order.optLong("id"))))));
      else {
        String next =
            status.equals("NEW")
                ? "CONFIRMED"
                : status.equals("CONFIRMED")
                    ? "PACKING"
                    : status.equals("PACKING")
                        ? "OUT_FOR_DELIVERY"
                        : status.equals("OUT_FOR_DELIVERY") ? "DELIVERED" : "";
        if (!next.isEmpty())
          add(
              card,
              button(
                  a,
                  "Mark " + next.toLowerCase(Locale.ROOT).replace('_', ' '),
                  () ->
                      a.mutate(
                          "admin.order.status",
                          Json.obj("id", order.optLong("id"), "status", next))));
      }
      add(p, card);
      gap(p, 14);
    }
    return p;
  }
}
