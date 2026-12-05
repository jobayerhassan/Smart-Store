package bd.edu.smartstore.screens.account;

import static bd.edu.smartstore.ui.components.Ui.*;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import bd.edu.smartstore.data.Json;
import bd.edu.smartstore.ui.StoreActivity;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Eco Container Return & Cashback using OOP State Pattern.
 * States: ISSUED -> RETURNED -> REFUNDED (credits cashback to Wallet).
 */
public final class EcoWalletScreen {

  private EcoWalletScreen() {}

  public interface ContainerState {
    String getStatusName();
    void returnContainer(EcoContainer container);
    void approveRefund(EcoContainer container, Wallet wallet);
  }

  public static final class IssuedState implements ContainerState {
    @Override public String getStatusName() { return "ISSUED"; }
    @Override public void returnContainer(EcoContainer container) { container.setState(new ReturnedState()); }
    @Override public void approveRefund(EcoContainer container, Wallet wallet) {
      throw new IllegalStateException("Container must be returned before refunding.");
    }
  }

  public static final class ReturnedState implements ContainerState {
    @Override public String getStatusName() { return "RETURNED"; }
    @Override public void returnContainer(EcoContainer container) {
      throw new IllegalStateException("Container is already returned.");
    }
    @Override public void approveRefund(EcoContainer container, Wallet wallet) {
      wallet.addCashback(container.getCashbackAmount());
      container.setState(new RefundedState());
    }
  }

  public static final class RefundedState implements ContainerState {
    @Override public String getStatusName() { return "REFUNDED"; }
    @Override public void returnContainer(EcoContainer container) {
      throw new IllegalStateException("Container is already refunded.");
    }
    @Override public void approveRefund(EcoContainer container, Wallet wallet) {
      throw new IllegalStateException("Cashback already credited to wallet.");
    }
  }

  public static final class EcoContainer {
    private final String id, title;
    private final double cashbackAmount;
    private ContainerState state;

    public EcoContainer(String id, String title, double cashbackAmount, ContainerState initialState) {
      this.id = id;
      this.title = title;
      this.cashbackAmount = cashbackAmount;
      this.state = initialState;
    }

    public String getId() { return id; }
    public String getTitle() { return title; }
    public double getCashbackAmount() { return cashbackAmount; }
    public ContainerState getState() { return state; }
    public void setState(ContainerState nextState) { this.state = nextState; }
    public void requestReturn() { state.returnContainer(this); }
    public void processRefund(Wallet wallet) { state.approveRefund(this, wallet); }

    public static ContainerState fromString(String status) {
      if ("RETURNED".equals(status)) return new ReturnedState();
      if ("REFUNDED".equals(status)) return new RefundedState();
      return new IssuedState();
    }
  }

  public static final class Wallet {
    private double balance;
    public Wallet(double initialBalance) { this.balance = initialBalance; }
    public double getBalance() { return balance; }
    public void addCashback(double amount) { if (amount > 0) this.balance += amount; }
  }

  private static SharedPreferences prefs(Context c) {
    String accountId = c instanceof StoreActivity
        ? Json.object(((StoreActivity) c).data(), "profile").optString("id", "guest")
        : "guest";
    return c.getSharedPreferences("smartstore_eco_wallet_" + accountId, Context.MODE_PRIVATE);
  }

  public static double getWalletBalance(Context c) {
    return Double.longBitsToDouble(
        prefs(c).getLong("wallet_balance", Double.doubleToLongBits(50.0)));
  }

  private static void saveState(Context c, Wallet wallet, List<EcoContainer> containers) {
    try {
      JSONArray arr = new JSONArray();
      for (EcoContainer item : containers) {
        JSONObject obj = new JSONObject();
        obj.put("id", item.getId());
        obj.put("title", item.getTitle());
        obj.put("cashback", item.getCashbackAmount());
        obj.put("state", item.getState().getStatusName());
        arr.put(obj);
      }
      prefs(c)
          .edit()
          .putLong("wallet_balance", Double.doubleToRawLongBits(wallet.getBalance()))
          .putString("containers", arr.toString())
          .apply();
    } catch (Exception ignored) {
    }
  }

  private static List<EcoContainer> loadContainers(Context c) {
    List<EcoContainer> list = new ArrayList<>();
    String raw = prefs(c).getString("containers", "");
    try {
      if (!raw.isEmpty()) {
        JSONArray arr = new JSONArray(raw);
        for (int i = 0; i < arr.length(); i++) {
          JSONObject o = arr.getJSONObject(i);
          list.add(
              new EcoContainer(
                  o.optString("id"),
                  o.optString("title"),
                  o.optDouble("cashback", 20.0),
                  EcoContainer.fromString(o.optString("state", "ISSUED"))));
        }
        return list;
      }
    } catch (Exception ignored) {
    }
    list.add(new EcoContainer("ECO-101", "Reusable Rice Jar (5kg)", 30.0, new IssuedState()));
    list.add(new EcoContainer("ECO-102", "Glass Milk Bottle (1L)", 20.0, new IssuedState()));
    list.add(new EcoContainer("ECO-103", "Eco Grocery Tote Box", 25.0, new ReturnedState()));
    return list;
  }

  public static View build(StoreActivity a) {
    LinearLayout p = column(a);
    title(
        p,
        "Eco Wallet & Containers",
        "Return reusable containers to earn instant wallet cashback (State Pattern).");

    Wallet wallet = new Wallet(getWalletBalance(a));
    List<EcoContainer> containers = loadContainers(a);

    LinearLayout walletCard = column(a);
    walletCard.setPadding(dp(a, 18), dp(a, 18), dp(a, 18), dp(a, 18));
    walletCard.setBackground(round(a, FOREST, 20));
    add(walletCard, text(a, "AVAILABLE WALLET BALANCE", 11, true, MINT));
    gap(walletCard, 6);
    add(walletCard, text(a, money(wallet.getBalance()), 28, true, WHITE));
    gap(walletCard, 6);
    add(walletCard, text(a, "Earned from returned eco-friendly containers", 12, false, 0xFFD7EBD1));
    add(p, walletCard);

    gap(p, 12);
    add(
        p,
        button(
            a,
            "+ Issue New Eco Container (Demo)",
            () -> {
              int nextId = 101 + containers.size();
              containers.add(
                  new EcoContainer(
                      "ECO-" + nextId,
                      "Eco Container Pack #" + nextId,
                      25.0,
                      new IssuedState()));
              saveState(a, wallet, containers);
              a.toast("New Eco Container Issued!");
              a.render();
            }));

    section(p, "Your Eco Containers");

    for (EcoContainer item : containers) {
      LinearLayout card = card(a);
      String status = item.getState().getStatusName();

      LinearLayout topRow = row(a);
      TextView itemTitle = text(a, item.getTitle(), 15, true, INK);
      topRow.addView(itemTitle, new LinearLayout.LayoutParams(0, -2, 1));
      int badgeBg =
          "REFUNDED".equals(status) ? MINT : ("RETURNED".equals(status) ? PEACH_BG : SURFACE_ALT);
      pill(topRow, status, badgeBg);
      add(card, topRow);

      gap(card, 6);
      add(
          card,
          text(
              a,
              "Container ID: " + item.getId() + "  •  Cashback: " + money(item.getCashbackAmount()),
              12,
              false,
              MUTED));

      gap(card, 10);
      if ("ISSUED".equals(status)) {
        add(
            card,
            button(
                a,
                "1. Return Container to Store",
                () -> {
                  try {
                    item.requestReturn();
                    saveState(a, wallet, containers);
                    a.toast("Container marked as RETURNED!");
                    a.render();
                  } catch (Exception e) {
                    a.toast(e.getMessage());
                  }
                }));
      } else if ("RETURNED".equals(status)) {
        add(
            card,
            button(
                a,
                "2. Verify & Claim Cashback (+" + money(item.getCashbackAmount()) + ")",
                () -> {
                  try {
                    item.processRefund(wallet);
                    saveState(a, wallet, containers);
                    a.toast(money(item.getCashbackAmount()) + " cashback added to Wallet!");
                    a.render();
                  } catch (Exception e) {
                    a.toast(e.getMessage());
                  }
                }));
      } else {
        TextView done =
            text(
                a,
                "✓ Refunded — " + money(item.getCashbackAmount()) + " credited to your wallet",
                12,
                true,
                FOREST);
        done.setGravity(Gravity.CENTER_VERTICAL);
        add(card, done);
      }

      add(p, card);
      gap(p, 10);
    }

    gap(p, 8);
    add(p, link(a, "‹ Back to Profile", () -> a.navigate("Profile")));
    return p;
  }
}
