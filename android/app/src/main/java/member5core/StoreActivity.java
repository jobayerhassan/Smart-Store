/*
 * @author Member 5
 */
package member5core;

import static member5core.Ui.*;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.view.animation.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.widget.NestedScrollView;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import bd.edu.smartstore.R;
import member1backend.Json;
import member1backend.Http;
import member1backend.StoreRepository;
import member1backend.AccountScreens;
import member2account.EcoWalletScreen;
import member3catalog.NotificationsScreen;
import member2account.OnboardingScreen;
import member1backend.AdminScreens;
import member1backend.AdminDesign;
import member1backend.AdminUi;
import member4shopping.CartScreen;
import member3catalog.CategoriesScreen;
import member3catalog.CatalogScreen;
import member3catalog.ProductCards;
import member3catalog.ProductSearch;
import member4shopping.ShoppingListScreen;
import member3catalog.HomeScreen;
import member4shopping.OrderScreens;
import member4shopping.PlannerScreen;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

import org.json.*;

public final class StoreActivity extends Activity implements ScreenHost {
  private FrameLayout root;
  private ScrollView scroll;
  private LinearLayout body;
  private ProgressBar progress;
  private String page = "Home";
  private String catCategory = "", catQuery = "", catFilter = "";
  private StoreRepository repo;
  private final List<Dialog> activeDialogs = new ArrayList<>();
  private boolean busy;
  private Dialog submittingDialog;
  private File cameraOutput;
  private final ArrayList<String> history = new ArrayList<>();
  private java.util.concurrent.ExecutorService worker;
  private boolean checkingUpdate;
  private boolean destroyed;
  private Consumer<String> imageCallback;
  private final JSONArray scannedItems = new JSONArray();
  private final JSONArray scannedUnmatched = new JSONArray();

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    Object[] retained = (Object[]) getLastNonConfigurationInstance();
    repo = retained == null ? new StoreRepository(this) : (StoreRepository) retained[0];
    worker = retained == null ? java.util.concurrent.Executors.newSingleThreadExecutor()
        : (java.util.concurrent.ExecutorService) retained[1];
    if (state != null) {
      page = state.getString("page", "Home");
      catCategory = state.getString("category", "");
      catQuery = state.getString("query", "");
      catFilter = state.getString("filter", "");
      ArrayList<String> previous = state.getStringArrayList("history");
      if (previous != null) history.addAll(previous);
      if (retained == null && state.getBoolean("preview") && !repo.signedIn()) {
        try { repo.enterDemo(); } catch (Exception ignored) { page = "Home"; }
      }
      String cameraName = state.getString("camera");
      if (cameraName != null && cameraName.matches("list-[0-9]+\\.jpg"))
        cameraOutput = new File(new File(getCacheDir(), "scan"), cameraName);
      try {
        JSONArray restored = new JSONArray(state.getString("scanned", "[]"));
        for (int i = 0; i < restored.length(); i++) scannedItems.put(restored.get(i));
        restored = new JSONArray(state.getString("unmatched", "[]"));
        for (int i = 0; i < restored.length(); i++) scannedUnmatched.put(restored.get(i));
      } catch (JSONException ignored) { }
    }
    ThemeManager.apply(this);
    ThemeManager.applyWindowBars(this);
    render();
    if (Build.VERSION.SDK_INT >= 33)
      getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
          android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::goBack);
    if (handleOAuth(getIntent())) return;
    if (retained != null && (boolean) retained[2]) {
      // Reconcile the visible activity after the previous instance's queued write finishes.
      task("Restoring store…", () -> repo.signedIn(), signed -> {
        if (signed && (boolean) retained[3]) routeAfterSignIn();
        else render();
      });
    } else if (repo.signedIn() && data().length() == 0) refresh();
  }

  @Override public Object onRetainNonConfigurationInstance() {
    return new Object[] { repo, worker, busy, findViewById(R.id.auth_email) != null };
  }

  @Override protected void onSaveInstanceState(Bundle out) {
    super.onSaveInstanceState(out);
    out.putString("page", page);
    out.putString("category", catCategory);
    out.putString("query", catQuery);
    out.putString("filter", catFilter);
    out.putStringArrayList("history", history);
    out.putBoolean("preview", demo());
    out.putString("scanned", scannedItems.toString());
    out.putString("unmatched", scannedUnmatched.toString());
    if (cameraOutput != null) out.putString("camera", cameraOutput.getName());
  }

  @Override protected void onDestroy() {
    destroyed = true;
    dismissDialogs();
    imageCallback = null;
    if (!isChangingConfigurations()) worker.shutdown();
    super.onDestroy();
  }

  @Override protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    handleOAuth(intent);
  }

  private boolean handleOAuth(Intent intent) {
    if (intent == null || !Intent.ACTION_VIEW.equals(intent.getAction()) || intent.getData() == null) return false;
    String redirect = intent.getDataString();
    intent.setData(null);
    if (repo.signedIn()) return false;
    task("Signing in…", () -> { repo.completeOAuthRedirect(redirect); return true; },
        result -> { routeAfterSignIn(); checkUpdate(false); },
        error -> member2account.LoginScreen.showFailure(this, error));
    return true;
  }

  @Override public void onBackPressed() { goBack(); }

  private void goBack() {
    View overlay = root.findViewWithTag("onboarding_overlay");
    if (overlay != null) {
      OnboardingScreen.markDone(this);
      root.removeView(overlay);
    } else if (!busy && !history.isEmpty() && repo.signedIn()) {
      page = history.remove(history.size() - 1);
      render();
    } else if (!busy) finish();
  }

  @Override
  public Activity activity() {
    return this;
  }

  public JSONObject data() {
    return repo.snapshot();
  }

  public StoreRepository repository() {
    return repo;
  }

  public File avatarFile() {
    String accountId = Json.object(data(), "profile").optString("id", "guest");
    return new File(getFilesDir(), "profile_avatar_" + accountId.replaceAll("[^a-zA-Z0-9_-]", "_") + ".jpg");
  }

  @Override
  public void navigate(String p) {
    dismissDialogs();
    p = permittedPage(p);
    if (!page.equals(p)) {
      history.remove(p);
      history.add(page);
    }
    page = p;
    render();
  }

  private String permittedPage(String requested) {
    if (AdminUi.authorized(this)) {
      if (requested.startsWith("Admin")) return requested;
      if (requested.equals("Orders")) return "AdminOrders";
      if (requested.equals("Catalog") || requested.equals("Categories")) return "AdminProducts";
      if (requested.equals("Profile")) return "AdminAccount";
      return "Admin";
    }
    return requested.startsWith("Admin") ? "Home" : requested;
  }

  public void render() {
    if (root == null) {
      root = new FrameLayout(this);
      root.setFitsSystemWindows(true);
      setContentView(root);
    }
    root.setBackground(screenBackground());
    ThemeManager.applyWindowBars(this);
    View overlay = root.findViewWithTag("onboarding_overlay");
    
    root.removeAllViews();
    scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setClipToPadding(false);
    scroll.setClipChildren(false);
    root.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
    body = column(this);
    body.setClipToPadding(false);
    body.setClipChildren(false);
    body.setPadding(dp(this, 16), dp(this, 14), dp(this, 16), dp(this, 96));
    if (page.equals("Home")) {
      body.setPadding(dp(this, 16), dp(this, 12), dp(this, 16), dp(this, 104));
    } else if (page.equals("Categories")) {
      body.setPadding(dp(this, 8), dp(this, 10), dp(this, 8), dp(this, 96));
    } else if (page.equals("Planner")) {
      body.setPadding(0, 0, 0, dp(this, 96));
    }
    progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
    progress.setIndeterminate(true);

    progress.setVisibility(busy ? View.VISIBLE : View.GONE);
    root.addView(progress, new FrameLayout.LayoutParams(-1, dp(this, 3), Gravity.TOP));
    if (busy)
      getWindow()
          .setFlags(
              WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
              WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    else
      getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);

    scroll.addView(body);
    if (!repository().signedIn()) {
      body.setPadding(0, 0, 0, 0);
      body.setBackgroundResource(R.drawable.login_background);
      add(body, AccountScreens.login(this));
      return;
    }
    if (Json.object(data(), "profile").length() == 0) {
      title(body, "Loading your store…", "Checking your account access.");
      add(body, button(this, "Retry loading store", this::refresh));
      add(body, link(this, "Sign out", this::signOut));
      return;
    }
    page = permittedPage(page);
    View content;
    try {
      if (AdminUi.authorized(this)) {
        content = AdminScreens.build(this, page);
      } else switch (page) {
        case "Categories":
          content = CategoriesScreen.build(this);
          break;
        case "Catalog":
          content = CatalogScreen.build(this, catCategory, catQuery, catFilter);
          break;
        case "Planner":
          content = PlannerScreen.build(this);
          break;
        case "Cart":
          content = CartScreen.build(this);
          break;
        case "Profile":
          content = AccountScreens.profile(this);
          break;
        case "ScanList":
        case "ShoppingList":
          content = ShoppingListScreen.build(this);
          break;
        case "Notifications":
          content = NotificationsScreen.build(this);
          break;
        case "Orders":
          content = OrderScreens.orders(this);
          break;
        case "Addresses":
          content = AccountScreens.addresses(this);
          break;
        case "EcoWallet":
          content = EcoWalletScreen.build(this);
          break;
        case "Contact":
          content = AccountScreens.contact(this);
          break;
        case "Admin":
          content = AdminScreens.build(this);
          break;
        default:
          content = HomeScreen.build(this);
          break;
      }
    } catch (Exception e) {
      LinearLayout err = column(this);
      err.setPadding(dp(this, 20), dp(this, 40), dp(this, 20), dp(this, 40));
      err.addView(text(this, "Error loading screen", 18, true, DANGER));
      gap(err, 8);
      err.addView(text(this, e.getMessage() != null ? e.getMessage() : e.toString(), 13, false, INK));
      content = err;
    }
    body.addView(content);
    nav();
    if (overlay != null) root.addView(overlay);
  }

  @Override
  public void toast(String text) {
    Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
  }

  @Override
  public void browse(String category, String query, String filter) {
    dismissDialogs();
    catCategory = category;
    catQuery = query;
    catFilter = filter;
    navigate("Catalog");
  }

  public void signOut() {
    dismissDialogs();
    task("Signing out…", () -> { repo.logout(); return true; }, ignored -> {
      imageCallback = null;
      history.clear();
      while (scannedItems.length() > 0) scannedItems.remove(scannedItems.length() - 1);
      while (scannedUnmatched.length() > 0) scannedUnmatched.remove(scannedUnmatched.length() - 1);
      catCategory = catQuery = catFilter = "";
      page = "Home";
      render();
    });
  }

  public boolean demo() {
    return repo.demo();
  }

  public void registerDialog(Dialog d) {
    if (d != null && !activeDialogs.contains(d)) {
      activeDialogs.add(d);
    }
  }

  public void unregisterDialog(Dialog d) {
    activeDialogs.remove(d);
  }

  public void dismissDialogs() {
    for (Dialog d : new ArrayList<>(activeDialogs)) {
      try { d.dismiss(); } catch (Exception ignored) {}
    }
    activeDialogs.clear();
  }

  public void refresh() {
    task("Refreshing store…", repo::refresh, ignored -> render(),
        error -> { render(); toast(friendlyError(error)); });
  }

  public void confirm(String title, String message, Runnable onConfirm) {
    LinearLayout d = column(this);
    d.addView(text(this, message, 13, false, INK));
    showDialog(title, d, "Confirm", onConfirm);
  }

  @Override
  public void mutate(String action, JSONObject payload) {
    task("Updating store…", () -> repo.mutate(action, payload), ignored -> render());
  }

  @Override
  public void addManyToCart(List<JSONObject> items, String toastMessage, String nextPage) {
    if (items == null || items.isEmpty()) {
      toast("No available items to add.");
      return;
    }
    task(
        "Updating cart…",
        () -> {
          int added = 0;
          for (JSONObject item : items) {
            long id = item.optLong("product_id");
            int qty = item.optInt("quantity", 1);
            if (id <= 0 || qty <= 0) continue;
            repo.mutate("cart.set", Json.obj("product_id", id, "quantity", qty));
            added++;
          }
          return added;
        },
        added -> {
          if (nextPage != null && !nextPage.isEmpty()) navigate(nextPage);
          else render();
          if (toastMessage != null && !toastMessage.isEmpty()) toast(toastMessage);
        });
  }

  public boolean taskRunning() { return busy; }

  private void setBusy(boolean value) {
    busy = value;
    if (progress != null) progress.setVisibility(value ? View.VISIBLE : View.GONE);
    if (value) getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
    else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
  }

  public <T> void task(String message, Callable<T> backgroundTask, Consumer<T> onSuccess, Consumer<Throwable> onFailure) {
    if (busy || destroyed) return;
    setBusy(true);
    Dialog form = submittingDialog;
    Button submit = form == null ? null : form.getWindow().getDecorView().findViewWithTag("dialog_submit");
    TextView error = form == null ? null : form.getWindow().getDecorView().findViewWithTag("dialog_error");
    if (form != null) {
      form.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
      form.setCancelable(false);
      submit.setEnabled(false);
      error.setVisibility(View.GONE);
    }
    worker.execute(() -> {
      try {
        T result = backgroundTask.call();
        runOnUiThread(() -> {
          if (destroyed || isFinishing()) return;
          setBusy(false);
          if (form != null) form.dismiss();
          if (onSuccess != null) onSuccess.accept(result);
          else render();
        });
      } catch (Exception t) {
        runOnUiThread(() -> {
          if (destroyed || isFinishing()) return;
          setBusy(false);
          if (form != null) {
            form.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            form.setCancelable(true);
            submit.setEnabled(true);
            error.setText(friendlyError(t));
            error.setVisibility(View.VISIBLE);
          }
          if (onFailure != null) onFailure.accept(t);
          else if (!repo.signedIn() && findViewById(R.id.auth_email) == null) {
            dismissDialogs();
            render();
            toast(friendlyError(t));
          } else if (form == null) toast(friendlyError(t));
        });
      }
    });
  }

  public <T> void task(String message, Callable<T> backgroundTask, Consumer<T> onSuccess) {
    task(message, backgroundTask, onSuccess, null);
  }

  public void task(String message, Runnable backgroundTask, Runnable onSuccess) {
    task(message, () -> { backgroundTask.run(); return true; }, res -> { if (onSuccess != null) onSuccess.run(); }, null);
  }

  public void task(String message, Runnable backgroundTask) {
    task(message, backgroundTask, null);
  }

  public void hideKeyboard() {
    View view = getCurrentFocus();
    if (view != null) {
      InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
      imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
    }
  }

  public void routeAfterSignIn() {
    history.clear();
    page = "ADMIN".equals(Json.object(data(), "profile").optString("role")) ? "Admin" : "Home";
    render();
    if (!AdminUi.authorized(this) && OnboardingScreen.shouldShow(this)) showOnboarding();
  }

  public void checkUpdate(boolean force) {
    if (checkingUpdate || destroyed || demo()) return;
    checkingUpdate = true;
    worker.execute(() -> {
      try {
        JSONObject release = member3catalog.UpdateChecker.check(getApplicationContext());
        runOnUiThread(() -> {
          checkingUpdate = false;
          if (destroyed || isFinishing() || !repo.signedIn()) return;
          if (release != null) confirm("Store update", release.optString("name"),
              () -> member3catalog.UpdateChecker.open(this, release));
          else if (force) toast("No update available.");
        });
      } catch (Exception e) {
        runOnUiThread(() -> { checkingUpdate = false; if (force && !destroyed) toast(friendlyError(e)); });
      }
    });
  }

  public void startGoogleSignIn() {
    try {
      startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(repo.googleOAuthUrl())));
    } catch (ActivityNotFoundException e) {
      toast("Install a browser to sign in with Google.");
    } catch (IllegalStateException e) { toast(e.getMessage()); }
  }

  public String friendlyError(Throwable t) {
    return t.getMessage() != null ? t.getMessage() : t.toString();
  }

  public void pickImage(Consumer<String> cb) {
    imageCallback = cb;
    Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
    intent.setType("image/*");
    startActivityForResult(intent, 2003);
  }

  public void captureShoppingList() {
    dismissDialogs();
    try {
      Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
      File dir = new File(getCacheDir(), "scan");
      dir.mkdirs();
      cameraOutput = new File(dir, "list-" + System.currentTimeMillis() + ".jpg");
      try {
        Uri uri =
            androidx.core.content.FileProvider.getUriForFile(
                this, getPackageName() + ".fileprovider", cameraOutput);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uri);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
      } catch (Exception ignored) {
        cameraOutput = null;
      }
      startActivityForResult(intent, 3001);
    } catch (android.content.ActivityNotFoundException e) {
      chooseShoppingListImage();
    }
  }

  public void chooseShoppingListImage() {
    dismissDialogs();
    Intent intent = new Intent(Intent.ACTION_PICK);
    intent.setType("image/*");
    startActivityForResult(intent, 3002);
  }

  public void readShoppingList(byte[] imageBytes, String mime) {
    if (imageBytes == null) return;
    try {
      BitmapFactory.Options options = new BitmapFactory.Options();
      options.inJustDecodeBounds = true;
      BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, options);
      if (options.outWidth <= 0 || options.outHeight <= 0)
        throw new IllegalArgumentException("This image could not be opened.");
      options.inSampleSize = 1;
      while (options.outWidth / options.inSampleSize > 1600
          || options.outHeight / options.inSampleSize > 1600) options.inSampleSize *= 2;
      options.inJustDecodeBounds = false;
      Bitmap bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, options);
      if (bitmap == null) throw new IllegalArgumentException("This image could not be opened.");
      InputImage image = InputImage.fromBitmap(bitmap, 0);
      TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
      recognizer.process(image)
          .addOnSuccessListener(result -> {
            String text = result.getText();
            ShoppingListScreen.ScanResult sr = ShoppingListScreen.match(data(), text);
            if (sr.matched.length() < 2 && repository().signedIn() && !demo()) {
              task("AI Cloud OCR (Gemini Vision)…", () -> {
                String cloudText = repository().scanShoppingListCloud(imageBytes, mime);
                return ShoppingListScreen.match(data(), cloudText);
              }, cloudSr -> {
                while (scannedItems.length() > 0) scannedItems.remove(0);
                for (int i = 0; i < cloudSr.matched.length(); i++) scannedItems.put(cloudSr.matched.optJSONObject(i));
                while (scannedUnmatched.length() > 0) scannedUnmatched.remove(0);
                for (int i = 0; i < cloudSr.unmatched.length(); i++) scannedUnmatched.put(cloudSr.unmatched.optString(i));
                navigate("ScanList");
              }, t -> {
                populateScanned(sr);
                navigate("ScanList");
              });
            } else {
              populateScanned(sr);
              navigate("ScanList");
            }
          })
          .addOnFailureListener(e -> {
            if (repository().signedIn() && !demo()) {
              task("AI Cloud OCR (Gemini Vision)…", () -> {
                String cloudText = repository().scanShoppingListCloud(imageBytes, mime);
                return ShoppingListScreen.match(data(), cloudText);
              }, cloudSr -> {
                populateScanned(cloudSr);
                navigate("ScanList");
              }, t2 -> toast("OCR failed: " + t2.getMessage()));
            } else {
              toast("OCR failed: " + e.getMessage());
            }
          })
          .addOnCompleteListener(result -> recognizer.close());
    } catch (Exception e) {
      toast("Error processing image.");
    }
  }

  private void populateScanned(ShoppingListScreen.ScanResult sr) {
    while (scannedItems.length() > 0) scannedItems.remove(0);
    for (int i = 0; i < sr.matched.length(); i++) scannedItems.put(sr.matched.optJSONObject(i));
    while (scannedUnmatched.length() > 0) scannedUnmatched.remove(0);
    for (int i = 0; i < sr.unmatched.length(); i++) scannedUnmatched.put(sr.unmatched.optString(i));
  }

  public JSONArray scannedItems() {
    return scannedItems;
  }

  public JSONArray scannedUnmatched() {
    return scannedUnmatched;
  }

  public void addScannedToCart() {
    List<JSONObject> selections = new ArrayList<>();
    for (int i = 0; i < scannedItems.length(); i++) {
      JSONObject item = scannedItems.optJSONObject(i);
      if (item != null) selections.add(item);
    }
    task("Adding selected items…", () -> {
      int added = 0;
      for (JSONObject item : selections) {
        long id = item.optLong("product_id");
        JSONObject product = Json.find(repo.snapshot(), "products", "id", id);
        int current = Json.find(repo.snapshot(), "cart", "product_id", id).optInt("quantity");
        int next = current + item.optInt("quantity", 1);
        if (next > Math.min(99, product.optInt("stock", 0)))
          throw new IllegalArgumentException("Selected quantity exceeds stock for " + product.optString("name") + ".");
        repo.mutate("cart.set", Json.obj("product_id", id, "quantity", next));
        added += next - current;
      }
      return added;
    }, added -> {
      navigate("Cart");
      toast("Added " + added + " items to cart.");
    });
  }

  public void changeScannedQuantity(int index, int delta) {
    JSONObject item = scannedItems.optJSONObject(index);
    if (item != null) {
      int q = Math.max(1, item.optInt("quantity", 1) + delta);
      try { item.put("quantity", q); } catch (Exception ignored) {}
      render();
    }
  }

  public void removeScannedItem(int index) {
    if (index >= 0 && index < scannedItems.length()) {
      JSONArray next = new JSONArray();
      for (int i = 0; i < scannedItems.length(); i++) {
        if (i != index) next.put(scannedItems.optJSONObject(i));
      }
      while (scannedItems.length() > 0) scannedItems.remove(0);
      for (int i = 0; i < next.length(); i++) scannedItems.put(next.optJSONObject(i));
      render();
    }
  }

  public void showDialog(String title, View content, String action, Runnable submit) {
    Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar_TranslucentDecor);
    d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    d.getWindow().setGravity(Gravity.BOTTOM);
    d.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
    d.getWindow().getAttributes().windowAnimations = android.R.style.Animation_InputMethod;
    d.setCancelable(true);
    d.setCanceledOnTouchOutside(true);

    LinearLayout sheet = column(this);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(isDark() ? SURFACE_SOLID : 0xF7FFFFFF);
    float cr = dp(this, 28);
    bg.setCornerRadii(new float[]{cr, cr, cr, cr, 0, 0, 0, 0});
    sheet.setBackground(bg);
    sheet.setPadding(dp(this, 16), dp(this, 12), dp(this, 16), dp(this, 24));

    View handle = new View(this);
    handle.setBackground(round(this, isDark() ? 0xFF3D4B46 : 0xFFCBD8D2, 2));
    LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(this, 36), dp(this, 4));
    hLp.gravity = Gravity.CENTER_HORIZONTAL;
    hLp.bottomMargin = dp(this, 12);
    sheet.addView(handle, hLp);

    LinearLayout titleRow = row(this);
    TextView titleView = text(this, title, 19, true, INK);
    titleRow.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1f));

    TextView closeBtn = text(this, "✕", 18, false, MUTED);
    closeBtn.setGravity(Gravity.CENTER);
    closeBtn.setBackground(round(this, isDark() ? 0xFF1B3028 : 0xFFE0ECE7, 16));
    attachPressScale(closeBtn);
    closeBtn.setOnClickListener(v -> d.dismiss());
    titleRow.addView(closeBtn, new LinearLayout.LayoutParams(dp(this, 32), dp(this, 32)));
    sheet.addView(titleRow);

    gap(sheet, 16);

    NestedScrollView sc = new NestedScrollView(this) {
      @Override protected void onMeasure(int widthSpec, int heightSpec) {
        Rect visible = new Rect();
        StoreActivity.this.getWindow().getDecorView().getWindowVisibleDisplayFrame(visible);
        int height = visible.height() > 0 ? visible.height() : getResources().getDisplayMetrics().heightPixels;
        int maximum = Math.max(dp(getContext(), 96), height - dp(getContext(), 230));
        int requested = View.MeasureSpec.getSize(heightSpec);
        if (requested > 0) maximum = Math.min(maximum, requested);
        super.onMeasure(widthSpec, View.MeasureSpec.makeMeasureSpec(maximum, View.MeasureSpec.AT_MOST));
      }
    };
    sc.setFillViewport(true);
    sc.setVerticalScrollBarEnabled(false);
    sc.setNestedScrollingEnabled(true);
    sc.addView(content);
    sheet.addView(sc, new LinearLayout.LayoutParams(-1, -2));

    if (!action.isEmpty()) {
      gap(sheet, 16);
      TextView error = text(this, "", 13, false, DANGER);
      error.setTag("dialog_error");
      error.setVisibility(View.GONE);
      sheet.addView(error);
      Button btn = button(this, action, () -> {
        if (busy) return;
        try {
          submittingDialog = d;
          if (submit != null) submit.run();
          if (!busy) d.dismiss();
        } catch (RuntimeException problem) {
          ((TextView) sheet.findViewWithTag("dialog_error")).setText(friendlyError(problem));
          sheet.findViewWithTag("dialog_error").setVisibility(View.VISIBLE);
        } finally { submittingDialog = null; }
      });
      btn.setTag("dialog_submit");
      sheet.addView(btn);
    }

    d.setOnDismissListener(dialog -> activeDialogs.remove(d));
    d.setContentView(sheet);
    activeDialogs.add(d);
    d.show();
    d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    d.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
  }

  @Override
  public void scanShoppingList() {
    captureShoppingList();
  }

  public void showOnboarding() {
    if (root == null || root.findViewWithTag("onboarding_overlay") != null) return;
    Runnable close = () -> root.removeView(root.findViewWithTag("onboarding_overlay"));
    View v = OnboardingScreen.build(this, close, () -> { close.run(); navigate("Home"); });
    v.setTag("onboarding_overlay");
    if (root != null) {
      root.addView(v, new FrameLayout.LayoutParams(-1, -1));
    }
  }

  public void pickProfilePhoto() {
    Intent intent = new Intent(Intent.ACTION_PICK);
    intent.setType("image/*");
    startActivityForResult(intent, 2002);
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent data) {
    super.onActivityResult(requestCode, resultCode, data);
    if (resultCode == RESULT_OK) {
      if (requestCode == 2003 && data != null && data.getData() != null && imageCallback != null) {
        Consumer<String> callback = imageCallback;
        imageCallback = null;
        Uri uri = data.getData();
        task("Uploading image…", () -> {
          String mime = getContentResolver().getType(uri);
          try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot open this image.");
            return repo.uploadImage(Http.read(in, 5 * 1024 * 1024), mime);
          }
        }, callback);
      } else if (requestCode == 2002 && data != null && data.getData() != null) {
        Uri uri = data.getData();
        File file = avatarFile();
        try (InputStream inputStream = getContentResolver().openInputStream(uri);
            OutputStream outputStream = new FileOutputStream(file)) {
          if (inputStream == null) throw new IOException("Cannot open image.");
          byte[] buffer = new byte[4096];
          int length;
          while ((length = inputStream.read(buffer)) > 0) {
            outputStream.write(buffer, 0, length);
          }
          toast("Profile picture updated!");
          render();
        } catch (Exception e) {
          toast("Failed to update profile picture.");
        }
      } else if (requestCode == 3001 || requestCode == 3002) {
        try {
          if (requestCode == 3001 && cameraOutput != null && cameraOutput.exists() && cameraOutput.length() > 0) {
            final File captured = cameraOutput;
            cameraOutput = null;
            task("Reading image…", () -> {
              try (InputStream in = new FileInputStream(captured)) {
                return Http.read(in, 2_500_000);
              } finally {
                captured.delete();
              }
            }, bytes -> readShoppingList(bytes, "image/jpeg"));
          } else {
            Uri uri = data == null ? null : data.getData();
            if (uri != null) {
              task("Reading image…", () -> {
                try (InputStream in = getContentResolver().openInputStream(uri)) {
                  if (in == null) throw new IOException("Cannot open this image.");
                  return Http.read(in, 2_500_000);
                }
              }, bytes -> readShoppingList(bytes, getContentResolver().getType(uri)));
            } else if (data != null && data.getExtras() != null) {
              Object obj = data.getExtras().get("data");
              if (obj instanceof Bitmap) {
                ByteArrayOutputStream stream = new ByteArrayOutputStream();
                ((Bitmap) obj).compress(Bitmap.CompressFormat.JPEG, 85, stream);
                readShoppingList(stream.toByteArray(), "image/jpeg");
              } else {
                toast("No image captured.");
              }
            } else {
              toast("No image captured.");
            }
          }
        } catch (Exception e) {
          toast("Failed to read image.");
        }
      }
    }
  }

  private void nav() {
    LinearLayout nav = row(this);
    nav.setPadding(dp(this, 8), dp(this, 8), dp(this, 8), dp(this, 10));
    nav.setBackground(outlined(this, NAV_BG, NAV_BORDER, 0));
    nav.setElevation(dp(this, 2));
    boolean administrator = AdminUi.authorized(this);
    String active =
        page.equals("Catalog")
            ? "Categories"
            : Arrays.asList("Addresses", "Orders", "Contact", "Admin", "EcoWallet").contains(page)
                ? "Profile"
                : page.equals("Notifications") ? "Home" : page;
    if (administrator) active = Arrays.asList("Admin", "AdminProducts", "AdminOrders", "AdminReports").contains(page) ? page : "AdminMore";
    String[] names = administrator
        ? new String[] {"Admin", "AdminProducts", "AdminOrders", "AdminReports", "AdminMore"}
        : new String[] {"Home", "Categories", "Planner", "Cart", "Profile"};
    String[] icons = administrator
        ? new String[] {"dashboard", "products", "orders", "reports", "manage"}
        : new String[] {"home", "shop", "planner", "cart", "profile"};
    String[] displayNames = administrator ? new String[] {
        Lang.tr(this, "Dashboard", "ড্যাশবোর্ড"),
        Lang.tr(this, "Products", "পণ্য"),
        Lang.tr(this, "Orders", "অর্ডার"),
        Lang.tr(this, "Reports", "রিপোর্ট"),
        Lang.tr(this, "Manage", "ম্যানেজ")
    } : new String[] {
        Lang.tr(this, "Home", "হোম"),
        Lang.tr(this, "Categories", "ক্যাটাগরি"),
        Lang.tr(this, "Planner", "প্ল্যানার"),
        Lang.tr(this, "Cart", "কার্ট"),
        Lang.tr(this, "Profile", "প্রোফাইল")
    };
    for (int i = 0; i < names.length; i++) {
      String target = names[i];
      boolean chosen = target.equals(active);
      LinearLayout tab = column(this);
      tab.setGravity(Gravity.CENTER);
      tab.setMinimumHeight(dp(this, 58));
      tab.setPadding(dp(this, 2), dp(this, 6), dp(this, 2), dp(this, 6));
      tab.setBackground(chosen ? round(this, MINT, 12) : null);
      tab.setSelected(chosen);
      tab.setContentDescription(displayNames[i] + (chosen ? ", selected" : ""));
      tab.setFocusable(true);
      tab.setTag("v2_nav_" + target.toLowerCase(Locale.ROOT));

      int inactiveColor = MUTED;
      int activeColor = isDark() ? INK : FOREST;
      View navigationIcon = administrator
          ? AdminDesign.icon(this, icons[i], chosen ? activeColor : inactiveColor)
          : new ArtView(this, icons[i], true, chosen ? activeColor : inactiveColor);
      tab.addView(
          navigationIcon,
          new LinearLayout.LayoutParams(dp(this, 24), dp(this, 24)));
      gap(tab, 4);
      TextView label = text(this, displayNames[i], 11, chosen, chosen ? activeColor : inactiveColor);
      label.setMaxLines(2);
      label.setGravity(Gravity.CENTER);
      tab.addView(label, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
      p.setMargins(dp(this, 2), 0, dp(this, 2), 0);
      nav.addView(tab, p);
      attachPressScale(tab);
      tab.setOnClickListener(v -> navigate(target));
    }
    FrameLayout.LayoutParams dock =
        new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
    // Keep the final content reachable even when large text makes the dock taller.
    final LinearLayout currentBody = body;
    nav.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
      int bottomSpace = bottom - top + dp(this, 16);
      if (currentBody.getPaddingBottom() != bottomSpace) {
        currentBody.setPadding(currentBody.getPaddingLeft(), currentBody.getPaddingTop(),
            currentBody.getPaddingRight(), bottomSpace);
      }
    });
    root.addView(nav, dock);
  }

  @Override
  @android.annotation.SuppressLint("ClickableViewAccessibility")
  public void showProduct(JSONObject p) {
    Context c = this;
    Dialog d = new Dialog(this, android.R.style.Theme_DeviceDefault_Light_NoActionBar_TranslucentDecor);
    d.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
    d.getWindow().setGravity(Gravity.BOTTOM);
    d.getWindow().setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
    d.setCancelable(true);
    d.setCanceledOnTouchOutside(true);

    LinearLayout sheet = column(this);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(isDark() ? SURFACE_SOLID : 0xF7FFFFFF);
    float cr = dp(this, 28);
    bg.setCornerRadii(new float[]{cr, cr, cr, cr, 0, 0, 0, 0});
    sheet.setBackground(bg);

    int topPad = dp(this, 36);
    sheet.setPadding(dp(this, 16), topPad, dp(this, 16), 0);

    // Handle (pull down to dismiss)
    View handle = new View(this);
    handle.setBackground(round(this, isDark() ? 0xFF3D4B46 : 0xFFCBD8D2, 2));
    LinearLayout.LayoutParams hLp = new LinearLayout.LayoutParams(dp(this, 36), dp(this, 4));
    hLp.gravity = Gravity.CENTER_HORIZONTAL;
    hLp.bottomMargin = dp(this, 12);
    sheet.addView(handle, hLp);

    // Title Row
    LinearLayout titleRow = row(this);
    TextView titleView = text(this, p.optString("name", "Product Details"), 19, true, INK);
    titleView.setSingleLine(true);
    titleView.setEllipsize(TextUtils.TruncateAt.END);
    titleRow.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1f));

    TextView closeBtn = text(this, "✕", 18, false, MUTED);
    closeBtn.setGravity(Gravity.CENTER);
    closeBtn.setBackground(round(this, isDark() ? 0xFF1B3028 : 0xFFE0ECE7, 16));
    attachPressScale(closeBtn);
    closeBtn.setOnClickListener(v -> d.dismiss());
    closeBtn.setContentDescription(Lang.tr(c, "Close product details", "পণ্যের বিস্তারিত বন্ধ করুন"));
    closeBtn.setFocusable(true);
    titleRow.addView(closeBtn, new LinearLayout.LayoutParams(dp(this, 48), dp(this, 48)));
    sheet.addView(titleRow);

    gap(sheet, 16);

    // NestedScrollView instead of ScrollView
    NestedScrollView sc = new NestedScrollView(this);
    sc.setFillViewport(true);
    sc.setVerticalScrollBarEnabled(false);
    sc.setClipToPadding(false);
    sc.setClipChildren(false);
    sc.setNestedScrollingEnabled(true);

    LinearLayout form = column(this);
    form.setPadding(0, 0, 0, dp(this, 20));

    // 1. Top Media
    FrameLayout mediaBox = new FrameLayout(c);
    mediaBox.setBackground(round(c, 0xFFF2F8F5, 20));
    mediaBox.setClipToOutline(true);
    StoreImage img = StoreImage.product(c, p);
    mediaBox.addView(img, new FrameLayout.LayoutParams(-1, dp(c, 190)));

    double mrp = p.optDouble("old_price", 0);
    double price = p.optDouble("price", Double.NaN);
    boolean pricePending = p.optBoolean("sample_price");
    boolean stockPending = p.optBoolean("sample_stock");
    boolean reviewPending = pricePending || stockPending;
    boolean validPrice = Double.isFinite(price) && price > 0;
    boolean showDiscount = validPrice && !pricePending && Double.isFinite(mrp) && mrp > price;
    if (showDiscount) {
        int pct = (int) Math.round((mrp - price) / mrp * 100);
        TextView offBadge = text(c, pct + "% OFF", 11, true, WHITE);
        offBadge.setBackground(round(c, DANGER, 12));
        offBadge.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        FrameLayout.LayoutParams obp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        obp.setMargins(dp(c, 12), dp(c, 12), 0, 0);
        mediaBox.addView(offBadge, obp);
    }

    TextView topEco = text(c, p.optBoolean("isEcoEligible", false) ? "Eco eligible" : "Product", 11, true, FOREST);
    topEco.setBackground(round(c, 0xFFE2F6EC, 12));
    topEco.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
    FrameLayout.LayoutParams tebp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.END);
    tebp.setMargins(0, dp(c, 12), dp(c, 12), 0);
    mediaBox.addView(topEco, tebp);

    add(form, mediaBox);
    gap(form, 12);

    // 2. Product Name, Brand & Stock
    add(form, text(c, Lang.tr(c, p.optString("name", "Product"), p.optString("nameBn", p.optString("name"))), 18, true, INK));
    gap(form, 4);

    LinearLayout brandStockRow = row(c);
    brandStockRow.addView(text(c, p.optString("brand", "Brand not specified") + " · " + p.optString("unit", "Pack not specified"), 12, true, MUTED), new LinearLayout.LayoutParams(0, -2, 1));
    int stock = p.optInt("stock", 0);
    boolean activeProduct = p.optBoolean("active", true) && p.optLong("id") > 0;
    String stockLabel = stockPending ? "Stock awaiting review"
        : !activeProduct ? "Unavailable" : stock <= 0 ? "Out of stock" : "In stock";
    brandStockRow.addView(text(c, stockLabel, 11, true,
        !stockPending && activeProduct && stock > 0 ? FOREST : MUTED));
    add(form, brandStockRow);
    gap(form, 10);

    // Display the stored selling price for this SKU, not an invented MRP or offer timer.
    add(form, text(c, validPrice ? money(price) + " / " + p.optString("unit", "pack")
        : "Price unavailable", 21, true, FOREST));
    if (reviewPending) {
      gap(form, 5);
      add(form, text(c, "Store confirming price/stock. Ordering is paused until this product has been reviewed.", 12, false, MUTED));
    } else if (!validPrice) {
      gap(form, 5);
      add(form, text(c, "A selling price has not been confirmed. Ordering is currently unavailable.", 12, false, MUTED));
    }
    if (p.optString("image_url").isEmpty() && ProductArt.type(p)!=0)
      add(form,text(c,"Illustrative image. Check the product name and pack size.",11,false,MUTED));
    if (p.optBoolean("reference_photo") || !p.optString("image_credit").isEmpty()
        || !p.optString("image_source").isEmpty()) {
      if (p.optBoolean("reference_photo"))
        add(form, text(c, "Reference photo; actual pack and supplier may differ.", 11, false, MUTED));
      String photoNote = p.optString("image_note");
      if (!photoNote.isEmpty()) add(form, text(c, photoNote, 10, false, MUTED));
      String credit = p.optString("image_credit");
      if (!credit.isEmpty()) add(form, text(c, credit, 10, false, MUTED));
      String photoSource = p.optString("image_source");
      if (photoSource.startsWith("https://")) add(form, link(c, "Photo source and license", () -> {
        try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(photoSource))); }
        catch (Exception e) { toast("Photo source unavailable."); }
      }));
    }
    gap(form, 12);

    // SKU, Weight & Tag Block
    LinearLayout skuTagRow = row(c);
    skuTagRow.addView(text(c, "SKU: " + p.optString("sku", "ID-" + p.optLong("id")), 11, false, MUTED), new LinearLayout.LayoutParams(0, -2, 1));
    String subcat = p.optString("subcategory", "");
    if (!subcat.isEmpty()) {
        TextView tagPill = text(c, subcat.replace('_', ' '), 10.5f, true, FOREST);
        tagPill.setBackground(round(c, MINT, 10));
        tagPill.setPadding(dp(c, 8), dp(c, 3), dp(c, 8), dp(c, 3));
        skuTagRow.addView(tagPill);
    }
    add(form, skuTagRow);
    gap(form, 10);

    // Weight / Pack Size Selector & Live Price Binding
    String sizeOpts = demo() ? p.optString("sizeOptions") : ""; // live pack sizes have their own SKU and stock
    final double[] currentUnitPrice = { price };
    final double[] currentUnitMrp = { showDiscount ? mrp : currentUnitPrice[0] };
    final String[] selectedVariantLabel = { p.optString("unit", "") };

    // References for sticky price update
    final TextView[] stickyPriceRef = new TextView[1];
    final TextView[] stickyStrikeRef = new TextView[1];
    final int[] currentQty = { Math.max(1, ProductCards.quantity(this, p.optLong("id"))) };

    if (!sizeOpts.isEmpty()) {
        add(form, text(c, Lang.tr(c, "Weight / Pack Size", "প্যাক সাইজ"), 12, true, INK));
        gap(form, 6);
        HorizontalScrollView hsv = new HorizontalScrollView(c);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout sizesRow = row(c);
        String[] opts = sizeOpts.split("\\|");
        TextView[] pills = new TextView[opts.length];
        int defIdx = 0;
        String defUnitNorm = p.optString("unit", "").replace(" ", "").toLowerCase(Locale.ROOT);
        for (int i = 0; i < opts.length; i++) {
            String[] parts = opts[i].split(":");
            if (parts.length == 2 && parts[0].replace(" ", "").toLowerCase(Locale.ROOT).equals(defUnitNorm)) {
                defIdx = i;
                break;
            }
        }
        for (int i = 0; i < opts.length; i++) {
            String[] parts = opts[i].split(":");
            if (parts.length != 2) continue;
            final String sLabel = parts[0];
            final double sPrice = Double.parseDouble(parts[1]);
            boolean active = (i == defIdx);
            if (active) {
                selectedVariantLabel[0] = sLabel;
                currentUnitPrice[0] = sPrice;
                currentUnitMrp[0] = (showDiscount ? Math.round(sPrice * (mrp / price)) : sPrice);
            }
            pills[i] = text(c, sLabel, 12, true, active ? WHITE : INK);
            pills[i].setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
            pills[i].setMinHeight(dp(c, 48));
            pills[i].setGravity(Gravity.CENTER);
            pills[i].setFocusable(true);
            pills[i].setBackground(round(c, active ? FOREST : (isDark() ? SURFACE_SOLID : 0xFFE6EFEA), 16));
            attachPressScale(pills[i]);

            final int idx = i;
            pills[i].setOnClickListener(v -> {
                for (int j = 0; j < pills.length; j++) {
                    if (pills[j] == null) continue;
                    pills[j].setTextColor(j == idx ? WHITE : INK);
                    pills[j].setBackground(round(c, j == idx ? FOREST : (isDark() ? SURFACE_SOLID : 0xFFE6EFEA), 16));
                }
                selectedVariantLabel[0] = sLabel;
                currentUnitPrice[0] = sPrice;
                currentUnitMrp[0] = (showDiscount ? Math.round(sPrice * (mrp / price)) : sPrice);
                if (stickyPriceRef[0] != null) {
                    stickyPriceRef[0].setText(money(currentUnitPrice[0] * currentQty[0]));
                }
                if (stickyStrikeRef[0] != null) {
                    stickyStrikeRef[0].setText(currentUnitMrp[0] > currentUnitPrice[0] ? money(currentUnitMrp[0] * currentQty[0]) : "");
                    stickyStrikeRef[0].setVisibility(currentUnitMrp[0] > currentUnitPrice[0] ? View.VISIBLE : View.GONE);
                }
            });
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.rightMargin = dp(c, 8);
            sizesRow.addView(pills[i], plp);
        }
        hsv.addView(sizesRow);
        add(form, hsv);
        gap(form, 14);
    }

    // Live pack options are distinct product IDs with their own prices and stock.
    boolean bulkRice = ProductSearch.bulkRice(p.optString("name"));
    if (!demo() || bulkRice) {
      String family = ProductSearch.familyKey(p.optString("name"), p.optString("product_name"),
          p.optString("brand"), p.optString("category"), p.optString("subcategory"), p.optString("unit"));
      List<JSONObject> variants = new ArrayList<>();
      for (JSONObject other : Json.list(data(), "products")) {
        if (!member3catalog.HomeContent.published(other) || other.optLong("id") == p.optLong("id")) continue;
        if (bulkRice && ProductSearch.sameRice(p.optString("name"),other.optString("name"))) {
          if(!p.optString("unit").equals(other.optString("unit"))) variants.add(other);
          continue;
        }
        String otherFamily = ProductSearch.familyKey(other.optString("name"), other.optString("product_name"),
            other.optString("brand"), other.optString("category"), other.optString("subcategory"), other.optString("unit"));
        if (family.equals(otherFamily) && !p.optString("unit").equals(other.optString("unit"))) variants.add(other);
      }
      if (!variants.isEmpty()) {
        add(form, text(c, "Other pack sizes", 12, true, INK));
        for (JSONObject variant : variants) {
          boolean pending = variant.optBoolean("sample_price") || variant.optBoolean("sample_stock");
          double variantPrice = variant.optDouble("price", Double.NaN);
          String priceLabel = pending ? "Awaiting review"
              : Double.isFinite(variantPrice) && variantPrice > 0 ? money(variantPrice) : "Price unavailable";
          String label = variant.optString("unit") + " · " + priceLabel
              + (!pending && variant.optInt("stock") <= 0 ? " · Sold out" : "");
          TextView option = link(c, label, () -> { d.dismiss(); showProduct(variant); });
          option.setMinHeight(dp(c, 48));
          add(form, option);
        }
        gap(form, 10);
      }
    }

    // 3. Wishlist & Share Row
    LinearLayout actionRow = row(c);
    long pid = p.optLong("id");
    TextView wishlistBtn = text(c, ProductCards.favorite(this, pid) ? "♥ Wishlisted" : "♡ Add to wishlist", 12, true, INK);
    wishlistBtn.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
    wishlistBtn.setMinHeight(dp(c, 48));
    wishlistBtn.setBackground(outlined(c, SURFACE_SOLID, LINE, 12));
    wishlistBtn.setGravity(Gravity.CENTER);
    attachPressScale(wishlistBtn);
    wishlistBtn.setOnClickListener(v ->
        task("Updating wishlist…", () -> {
          repo.mutate("wishlist.toggle", Json.obj("product_id", pid));
          return ProductCards.favorite(this, pid);
        }, nowFav -> {
          wishlistBtn.setText(nowFav ? "♥ Wishlisted" : "♡ Add to wishlist");
          toast(nowFav ? "Added to wishlist" : "Removed from wishlist");
          render();
        }));
    LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, -2, 1);
    wLp.rightMargin = dp(c, 6);
    actionRow.addView(wishlistBtn, wLp);

    TextView shareBtn = text(c, "↗ Share", 12, true, INK);
    shareBtn.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
    shareBtn.setMinHeight(dp(c, 48));
    shareBtn.setBackground(outlined(c, SURFACE_SOLID, LINE, 12));
    shareBtn.setGravity(Gravity.CENTER);
    attachPressScale(shareBtn);
    shareBtn.setOnClickListener(v -> {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, p.optString("name"));
        String storeName = Json.object(data(), "settings").optString("shop_name", "Smart Store");
        String sharedText = p.optString("name") + " · " + p.optString("unit") + " · " + storeName;
        if (reviewPending || !validPrice) sharedText += "\nPrice/stock awaiting store confirmation.";
        else sharedText += "\nListed price: " + money(price)
            + (activeProduct && stock > 0 ? ". Check current availability in the app." : ". Currently unavailable.");
        shareIntent.putExtra(Intent.EXTRA_TEXT, sharedText);
        try { startActivity(Intent.createChooser(shareIntent, "Share product")); }
        catch (ActivityNotFoundException unavailable) { toast("No sharing app is available."); }
    });
    LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, -2, 1);
    sLp.leftMargin = dp(c, 6);
    actionRow.addView(shareBtn, sLp);

    add(form, actionRow);
    gap(form, 16);

    // 4. Delivery, Location & Payment Badges Card
    LinearLayout badgeCard = column(c);
    badgeCard.setBackground(round(c, isDark() ? SURFACE_SOLID : SURFACE_ALT, 16));
    badgeCard.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    badgeCard.addView(text(c, "Delivery options are confirmed at checkout", 12, true, INK));
    gap(badgeCard, 6);
    badgeCard.addView(text(c, "Delivery location: " + deliveryLabel(data()), 11.5f, false, MUTED));
    gap(badgeCard, 8);

    LinearLayout payRow = row(c);
    String[] pays = {"Payment options at checkout"};
    for (String pay : pays) {
        TextView pp = text(c, pay, 10, true, FOREST);
        pp.setBackground(round(c, MINT, 10));
        pp.setPadding(dp(c, 6), dp(c, 3), dp(c, 6), dp(c, 3));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
        plp.rightMargin = dp(c, 6);
        payRow.addView(pp, plp);
    }
    badgeCard.addView(payRow);
    add(form, badgeCard);
    gap(form, 14);

    // Details & Reviews Card
    LinearLayout infoCard = column(c);
    infoCard.setBackground(round(c, isDark() ? SURFACE_SOLID : 0xFFF2F8F5, 16));
    infoCard.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
    LinearLayout rateRow = row(c);
    long reviewCount = 0;
    for (String key : new String[] {"review_count", "rating_count"}) {
      try {
        long count = new java.math.BigDecimal(p.optString(key, "0")).longValueExact();
        if (count > 0) { reviewCount = count; break; }
      } catch (RuntimeException invalidCount) { /* No trustworthy count: do not display a rating. */ }
    }
    double rating = p.optDouble("rating", Double.NaN);
    boolean hasRatings = reviewCount > 0 && Double.isFinite(rating) && rating > 0 && rating <= 5;
    rateRow.addView(text(c, hasRatings ? Lang.tr(c, "Details & ratings", "বিবরণ ও রেটিং")
        : Lang.tr(c, "Details", "বিবরণ"), 13, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    if (hasRatings) {
      TextView ratingLabel = text(c, String.format(Locale.US, "★ %.1f (%d)", rating, reviewCount), 12, true, 0xFF936021);
      ratingLabel.setContentDescription(rating + " out of 5 from " + reviewCount + " ratings");
      rateRow.addView(ratingLabel);
    }
    add(infoCard, rateRow);
    gap(infoCard, 8);
    String description = p.optString("description", "").trim();
    if (description.isEmpty()) description = p.optString("name") + ". Pack: " + p.optString("unit", "not specified") + ". Further product details have not been provided.";
    infoCard.addView(text(c, description, 12.5f, false, INK));
    String storage = p.optString("storageTip", "").trim();
    if (!storage.isEmpty()) {
      gap(infoCard, 8);
      infoCard.addView(text(c, "Storage: " + storage, 11.5f, false, MUTED));
    }
    add(form, infoCard);
    gap(form, 20);

    // 5. 3 Cross-Sell Horizontal Strips (4-Card Compact Style)
    // Similar Products
    add(form, text(c, Lang.tr(c, "Similar Products", "একই ধরণের পণ্য"), 14, true, INK));
    gap(form, 8);
    HorizontalScrollView simScroll = new HorizontalScrollView(c);
    simScroll.setHorizontalScrollBarEnabled(false);
    LinearLayout simRow = row(c);
    String targetSub = p.optString("subcategory", "");
    int simCount = 0;
    for (JSONObject other : Json.list(data(), "products")) {
        if (other.optLong("id") == pid || !other.optBoolean("active", true)) continue;
        if (!targetSub.isEmpty() && !other.optString("subcategory").equals(targetSub)) continue;
        if (simCount++ >= 8) break;
        View mini = ProductCards.buyAgainMiniCard(this, other);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(c, 118), -2);
        mlp.rightMargin = dp(c, 8);
        simRow.addView(mini, mlp);
    }
    simScroll.addView(simRow);
    add(form, simScroll);
    gap(form, 16);

    // Related Products
    add(form, text(c, Lang.tr(c, "Related Products", "সম্পর্কিত পণ্য"), 14, true, INK));
    gap(form, 8);
    HorizontalScrollView relScroll = new HorizontalScrollView(c);
    relScroll.setHorizontalScrollBarEnabled(false);
    LinearLayout relRow = row(c);
    String targetCat = p.optString("category", "");
    int relCount = 0;
    for (JSONObject other : Json.list(data(), "products")) {
        if (other.optLong("id") == pid || !other.optBoolean("active", true)) continue;
        if (!targetCat.isEmpty() && !other.optString("category").equals(targetCat)) continue;
        if (relCount++ >= 6) break;
        View mini = ProductCards.buyAgainMiniCard(this, other);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(c, 118), -2);
        mlp.rightMargin = dp(c, 8);
        relRow.addView(mini, mlp);
    }
    relScroll.addView(relRow);
    add(form, relScroll);
    gap(form, 16);

    sc.addView(form);
    LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, 0, 1f);
    sheet.addView(sc, scLp);

    // A summary row and a full-width action keep the controls usable on small phones.
    LinearLayout stickyBar = column(c);
    stickyBar.setBackground(outlined(c, isDark() ? SURFACE_SOLID : WHITE, LINE, 0));
    stickyBar.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    stickyBar.setElevation(dp(c, 4));
    LinearLayout purchaseSummary = row(c);
    LinearLayout priceCol = column(c);
    TextView stickyPrice = text(c, validPrice ? money(currentUnitPrice[0] * currentQty[0]) : "Price unavailable",
        20f, true, FOREST);
    stickyPrice.setMaxLines(1);
    stickyPrice.setAutoSizeTextTypeUniformWithConfiguration(12, 20, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    TextView stickyStrike = text(c, "", 11f, false, MUTED);
    stickyStrike.setPaintFlags(stickyStrike.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    stickyPriceRef[0] = stickyPrice;
    stickyStrikeRef[0] = stickyStrike;
    add(priceCol, stickyPrice);
    add(priceCol, stickyStrike);
    if (reviewPending) add(priceCol, text(c, "Awaiting review", 11, false, MUTED));
    purchaseSummary.addView(priceCol, new LinearLayout.LayoutParams(0, -2, 1));

    LinearLayout stepper = row(c);
    stepper.setBackground(round(c, SURFACE_ALT, 14));
    stepper.setPadding(dp(c, 4), 0, dp(c, 4), 0);
    TextView minusBtn = text(c, "−", 21, true, isDark() ? INK : FOREST);
    minusBtn.setGravity(Gravity.CENTER);
    minusBtn.setFocusable(true);
    minusBtn.setContentDescription(Lang.tr(c, "Decrease quantity", "পরিমাণ কমান"));
    TextView countTxt = text(c, String.valueOf(currentQty[0]), 15, true, INK);
    countTxt.setGravity(Gravity.CENTER);
    countTxt.setMinWidth(dp(c, 32));
    countTxt.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
    TextView plusBtn = text(c, "+", 21, true, isDark() ? INK : FOREST);
    plusBtn.setGravity(Gravity.CENTER);
    plusBtn.setFocusable(true);
    plusBtn.setContentDescription(Lang.tr(c, "Increase quantity", "পরিমাণ বাড়ান"));

    int maxQty = Math.min(99, Math.max(0, stock));
    boolean purchaseReady = activeProduct && !reviewPending && validPrice && stock > 0;
    Runnable updateSummary = () -> {
      countTxt.setText(String.valueOf(currentQty[0]));
      countTxt.setContentDescription(currentQty[0] + " packs selected");
      boolean validUnitPrice = Double.isFinite(currentUnitPrice[0]) && currentUnitPrice[0] > 0;
      stickyPrice.setText(validUnitPrice ? money(currentUnitPrice[0] * currentQty[0]) : "Price unavailable");
      boolean hasDiscount = !pricePending && validUnitPrice && Double.isFinite(currentUnitMrp[0])
          && currentUnitMrp[0] > currentUnitPrice[0];
      stickyStrike.setText(hasDiscount ? money(currentUnitMrp[0] * currentQty[0]) : "");
      stickyStrike.setVisibility(hasDiscount ? View.VISIBLE : View.GONE);
      minusBtn.setEnabled(purchaseReady && currentQty[0] > 1);
      plusBtn.setEnabled(purchaseReady && currentQty[0] < maxQty);
      minusBtn.setAlpha(minusBtn.isEnabled() ? 1f : .35f);
      plusBtn.setAlpha(plusBtn.isEnabled() ? 1f : .35f);
    };
    minusBtn.setOnClickListener(v -> {
      if (taskRunning()) return;
      if (currentQty[0] > 1) currentQty[0]--;
      updateSummary.run();
    });
    plusBtn.setOnClickListener(v -> {
      if (taskRunning()) return;
      if (currentQty[0] < maxQty) currentQty[0]++;
      updateSummary.run();
    });
    updateSummary.run();
    stepper.addView(minusBtn, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
    stepper.addView(countTxt, new LinearLayout.LayoutParams(dp(c, 32), -2));
    stepper.addView(plusBtn, new LinearLayout.LayoutParams(dp(c, 48), dp(c, 48)));
    LinearLayout.LayoutParams stepperParams = new LinearLayout.LayoutParams(-2, -2);
    stepperParams.leftMargin = dp(c, 8);
    purchaseSummary.addView(stepper, stepperParams);
    add(stickyBar, purchaseSummary);
    gap(stickyBar, 10);

    String actionLabel = reviewPending ? Lang.tr(c, "Awaiting review", "যাচাই বাকি")
        : !validPrice || !activeProduct ? Lang.tr(c, "Unavailable", "পাওয়া যাচ্ছে না")
        : stock <= 0 ? Lang.tr(c, "Sold out", "স্টক নেই")
        : ProductCards.quantity(this, pid) > 0 ? Lang.tr(c, "Update cart", "কার্ট আপডেট করুন")
        : Lang.tr(c, "Add to cart", "কার্টে যোগ করুন");
    Button addBagBtn = button(c, actionLabel, () -> {
      if (taskRunning()) return;
      JSONObject latest = Json.find(data(), "products", "id", pid);
      if (latest.length() == 0) { toast("This product is no longer available. Refresh the catalog."); return; }
      if (latest.optBoolean("sample_price") || latest.optBoolean("sample_stock")) {
        toast("The store is confirming this product's price or stock. Ordering is paused.");
        return;
      }
      double latestPrice = latest.optDouble("price", Double.NaN);
      if (!latest.optBoolean("active", true) || !Double.isFinite(latestPrice) || latestPrice <= 0
          || currentQty[0] < 1 || currentQty[0] > Math.min(99, Math.max(0, latest.optInt("stock")))) {
        toast("This quantity is not available. Review the current price and stock.");
        return;
      }
      if (!demo() && (Double.compare(latestPrice, currentUnitPrice[0]) != 0
          || !latest.optString("unit").equals(selectedVariantLabel[0]))) {
        toast("The price or pack changed. Open the product again to review it.");
        return;
      }
      JSONObject payload = Json.obj("product_id", pid, "quantity", currentQty[0]);
      if (demo() && !sizeOpts.isEmpty() && !selectedVariantLabel[0].isEmpty()) {
        Json.put(payload, "variant_label", selectedVariantLabel[0]);
        Json.put(payload, "variant_price", currentUnitPrice[0]);
      }
      task("Updating cart…", () -> repo.mutate("cart.set", payload), ignored -> {
        d.dismiss(); render();
        toast(Lang.tr(c, "Cart updated", "কার্ট আপডেট হয়েছে"));
      });
    });
    addBagBtn.setEnabled(purchaseReady);
    addBagBtn.setTextColor(purchaseReady ? WHITE : MUTED);
    addBagBtn.setBackground(purchaseReady ? round(c, FOREST, 13) : outlined(c, SURFACE_ALT, LINE, 13));
    addBagBtn.setMinHeight(dp(c, 48));
    addBagBtn.setContentDescription(actionLabel + ": " + p.optString("name"));
    add(stickyBar, addBagBtn);
    sheet.addView(stickyBar, new LinearLayout.LayoutParams(-1, -2));

    // Drag down to dismiss gesture on sheet
    final float[] startY = {0f};
    sheet.setOnTouchListener((v, event) -> {
      switch (event.getAction()) {
        case MotionEvent.ACTION_DOWN:
          startY[0] = event.getRawY();
          break;
        case MotionEvent.ACTION_MOVE:
          float dy = event.getRawY() - startY[0];
          if (dy > 0 && sc.getScrollY() == 0) {
            sheet.setTranslationY(dy);
          }
          break;
        case MotionEvent.ACTION_UP:
        case MotionEvent.ACTION_CANCEL:
          v.performClick();
          if (sheet.getTranslationY() > dp(this, 80)) {
            d.dismiss();
          } else {
            sheet.animate().translationY(0f).setDuration(150).start();
          }
          break;
      }
      return false;
    });

    d.setOnDismissListener(dialog -> {
      unregisterDialog(d);
    });
    d.setContentView(sheet);
    registerDialog(d);
    d.show();
  }

  private String deliveryLabel(JSONObject data) {
    List<JSONObject> addresses = Json.list(data, "addresses");
    JSONObject selected = null;
    for (JSONObject a : addresses) if (a.optBoolean("is_default")) selected = a;
    if (selected == null && !addresses.isEmpty()) selected = addresses.get(0);
    if (selected == null) return "Ashulia, Dhaka";
    String label = selected.optString("label", "Home");
    String address = selected.optString("address", "").trim();
    if (address.isEmpty()) return label;
    if (address.length() > 18) address = address.substring(0, 18).trim() + "…";
    return address;
  }
}
