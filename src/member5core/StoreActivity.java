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
import member4shopping.CartScreen;
import member3catalog.CategoriesScreen;
import member3catalog.CatalogScreen;
import member3catalog.ProductCards;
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
    if (!page.equals(p)) {
      history.remove(p);
      history.add(page);
    }
    page = p;
    render();
  }

  public void render() {
    if (root == null) {
      root = new FrameLayout(this);
      root.setBackground(screenBackground());
      root.setFitsSystemWindows(true);
      setContentView(root);
    }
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
    if (page.equals("Home") || page.equals("Categories")) {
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
    View content;
    try {
      switch (page) {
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
    if (OnboardingScreen.shouldShow(this)) showOnboarding();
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

    NestedScrollView sc = new NestedScrollView(this);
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
    nav.setPadding(dp(this, 6), dp(this, 6), dp(this, 6), dp(this, 6));
    nav.setBackground(outlined(this, NAV_BG, NAV_BORDER, 32));
    nav.setElevation(dp(this, 10));
    String active =
        page.equals("Catalog")
            ? "Categories"
            : Arrays.asList("Addresses", "Orders", "Contact", "Admin", "EcoWallet").contains(page)
                ? "Profile"
                : page.equals("Notifications") ? "Home" : page;
    String[] names = {"Home", "Categories", "Planner", "Cart", "Profile"},
        icons = {"home", "shop", "planner", "cart", "profile"};
    String[] displayNames = {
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
      if (chosen) {
        tab.setBackground(round(this, FOREST, 26));
        tab.setScaleX(0.94f);
        tab.setScaleY(0.94f);
        tab.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(180)
            .setInterpolator(new OvershootInterpolator())
            .start();
      } else {
        tab.setBackground(null);
      }
      tab.setContentDescription(target);
      tab.setTag("v2_nav_" + target.toLowerCase(Locale.ROOT));

      int inactiveColor = isDark() ? MUTED : 0xFF3E5249;
      tab.addView(
          new ArtView(this, icons[i], true, chosen ? WHITE : inactiveColor),
          new LinearLayout.LayoutParams(dp(this, 22), dp(this, 22)));
      gap(tab, 3);
      TextView label = text(this, displayNames[i], 10.5f, chosen, chosen ? WHITE : inactiveColor);
      label.setSingleLine(true);
      label.setGravity(Gravity.CENTER);
      tab.addView(label, new LinearLayout.LayoutParams(-1, -2));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(this, 56), 1);
      p.setMargins(dp(this, 2), 0, dp(this, 2), 0);
      nav.addView(tab, p);
      attachPressScale(tab);
      tab.setOnClickListener(v -> navigate(target));
    }
    FrameLayout.LayoutParams dock =
        new FrameLayout.LayoutParams(-1, dp(this, 68), Gravity.BOTTOM);
    dock.setMargins(dp(this, 14), 0, dp(this, 14), dp(this, 14));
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
    titleRow.addView(closeBtn, new LinearLayout.LayoutParams(dp(this, 32), dp(this, 32)));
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
    StoreImage img = new StoreImage(c, p.optString("drawableKey", p.optString("icon", "basket")), p.optString("image_url"));
    mediaBox.addView(img, new FrameLayout.LayoutParams(-1, dp(c, 190)));

    double mrp = p.optDouble("mrp", p.optDouble("old_price", 0));
    double price = p.optDouble("price", 0);
    if (mrp > price) {
        int pct = (int) Math.round((mrp - price) / mrp * 100);
        TextView offBadge = text(c, pct + "% OFF", 11, true, WHITE);
        offBadge.setBackground(round(c, DANGER, 12));
        offBadge.setPadding(dp(c, 10), dp(c, 6), dp(c, 10), dp(c, 6));
        FrameLayout.LayoutParams obp = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        obp.setMargins(dp(c, 12), dp(c, 12), 0, 0);
        mediaBox.addView(offBadge, obp);
    }

    TextView topEco = text(c, p.optBoolean("isEcoEligible", false) ? "🌿 Eco" : "⭐ Most Picked", 11, true, FOREST);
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
    brandStockRow.addView(text(c, p.optString("brand", "Fresh Market") + " · " + p.optString("unit", "1 pc"), 12, true, MUTED), new LinearLayout.LayoutParams(0, -2, 1));
    int stock = p.optInt("stockQty", p.optInt("stock", 0));
    brandStockRow.addView(text(c, stock > 10 ? "● In Stock" : "● Only " + stock + " left!", 11, true, stock > 10 ? FOREST : 0xFFE65100));
    add(form, brandStockRow);
    gap(form, 10);

    // Urgency Countdown (if discounted or daysToExpiry <= 7)
    int days = p.optInt("daysToExpiry", 99);
    Handler[] countdownRef = new Handler[1];
    Runnable[] countdownTaskRef = new Runnable[1];
    if (mrp > price || days <= 7) {
        LinearLayout countdownRow = row(c);
        countdownRow.setBackground(round(c, isDark() ? 0xFF33201E : PEACH_BG, 12));
        countdownRow.setPadding(dp(c, 10), dp(c, 8), dp(c, 10), dp(c, 8));
        countdownRow.addView(text(c, Lang.tr(c, "⚡ Hurry Up! Offer Ends In", "⚡ দ্রুত করুন! অফার শেষ"), 11.5f, true, PEACH_TEXT), new LinearLayout.LayoutParams(0, -2, 1));

        Handler countdownHandler = new Handler(Looper.getMainLooper());
        final long[] endTime = {System.currentTimeMillis() + 3600000 * 5};
        TextView cdBadge = text(c, "04 : 59 : 59 LEFT", 10.5f, true, WHITE);
        cdBadge.setBackground(round(c, DANGER, 10));
        cdBadge.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        Runnable cdRunnable = new Runnable() {
            @Override public void run() {
                long diff = Math.max(0, endTime[0] - System.currentTimeMillis());
                long hMs = diff / (1000 * 60 * 60);
                long mMs = (diff / (1000 * 60)) % 60;
                long sMs = (diff / 1000) % 60;
                cdBadge.setText(String.format(Locale.ROOT, "%02d : %02d : %02d LEFT", hMs, mMs, sMs));
                countdownHandler.postDelayed(this, 1000);
            }
        };
        countdownHandler.post(cdRunnable);
        countdownRef[0] = countdownHandler;
        countdownTaskRef[0] = cdRunnable;
        countdownRow.addView(cdBadge);
        add(form, countdownRow);
        gap(form, 12);
    }

    // SKU, Weight & Tag Block
    LinearLayout skuTagRow = row(c);
    skuTagRow.addView(text(c, "SKU: " + p.optString("sku", "SS-1001"), 11, false, MUTED), new LinearLayout.LayoutParams(0, -2, 1));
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
    String sizeOpts = p.optString("sizeOptions");
    final double[] currentUnitPrice = { price > 0 ? price : mrp };
    final double[] currentUnitMrp = { mrp > 0 ? mrp : currentUnitPrice[0] * 1.08 };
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
                currentUnitMrp[0] = Math.round(sPrice * (mrp > price && price > 0 ? (mrp / price) : 1.08));
            }
            pills[i] = text(c, sLabel, 12, true, active ? WHITE : INK);
            pills[i].setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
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
                currentUnitMrp[0] = Math.round(sPrice * (mrp > price && price > 0 ? (mrp / price) : 1.08));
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

    // 3. Wishlist & Share Row
    LinearLayout actionRow = row(c);
    long pid = p.optLong("id");
    TextView wishlistBtn = text(c, ProductCards.favorite(this, pid) ? "♥ Wishlisted" : "♡ Add to wishlist", 12, true, INK);
    wishlistBtn.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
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
    LinearLayout.LayoutParams wLp = new LinearLayout.LayoutParams(0, dp(c, 40), 1);
    wLp.rightMargin = dp(c, 6);
    actionRow.addView(wishlistBtn, wLp);

    TextView shareBtn = text(c, "↗ Share", 12, true, INK);
    shareBtn.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
    shareBtn.setBackground(outlined(c, SURFACE_SOLID, LINE, 12));
    shareBtn.setGravity(Gravity.CENTER);
    attachPressScale(shareBtn);
    shareBtn.setOnClickListener(v -> {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, p.optString("name"));
        shareIntent.putExtra(Intent.EXTRA_TEXT, "Check out " + p.optString("name") + " (" + p.optString("brand") + ") for " + money(p.optDouble("price")) + " on Smart Store!");
        startActivity(Intent.createChooser(shareIntent, "Share Product"));
    });
    LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, dp(c, 40), 1);
    sLp.leftMargin = dp(c, 6);
    actionRow.addView(shareBtn, sLp);

    add(form, actionRow);
    gap(form, 16);

    // 4. Delivery, Location & Payment Badges Card
    LinearLayout badgeCard = column(c);
    badgeCard.setBackground(round(c, isDark() ? SURFACE_SOLID : SURFACE_ALT, 16));
    badgeCard.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    badgeCard.addView(text(c, "🚚 Delivery: 45m – 1-2 hours", 12, true, INK));
    gap(badgeCard, 6);
    badgeCard.addView(text(c, "📍 Location: " + deliveryLabel(data()) + " (Ashulia, Dhaka)", 11.5f, false, MUTED));
    gap(badgeCard, 8);

    LinearLayout payRow = row(c);
    String[] pays = {"Cash on Delivery", "bKash", "Online Banking", "Eco Wallet"};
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
    rateRow.addView(text(c, Lang.tr(c, "Details & Reviews", "বিবরণ ও রিভিউ"), 13, true, INK), new LinearLayout.LayoutParams(0, -2, 1));
    rateRow.addView(text(c, "★ " + p.optString("rating", "4.8"), 12, true, 0xFFE65100));
    add(infoCard, rateRow);
    gap(infoCard, 8);
    infoCard.addView(text(c, p.optString("description", "Premium quality grocery product."), 12.5f, false, INK));
    gap(infoCard, 8);
    infoCard.addView(text(c, "💡 Tip: " + p.optString("storageTip", "Keep refrigerated."), 11.5f, false, MUTED));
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
    for (JSONObject other : Json.list(data(), "products")) {
        if (other.optLong("id") == pid) continue;
        if (!targetSub.isEmpty() && !other.optString("subcategory").equals(targetSub)) continue;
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
        if (other.optLong("id") == pid) continue;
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

    // Frequently Bought Together
    add(form, text(c, Lang.tr(c, "Frequently Bought Together", "সাথে যা বেশি কেনা হয়"), 14, true, INK));
    gap(form, 8);
    HorizontalScrollView togScroll = new HorizontalScrollView(c);
    togScroll.setHorizontalScrollBarEnabled(false);
    LinearLayout togRow = row(c);
    int togCount = 0;
    for (JSONObject other : Json.list(data(), "products")) {
        if (other.optLong("id") == pid) continue;
        if (togCount++ >= 6) break;
        View mini = ProductCards.buyAgainMiniCard(this, other);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(dp(c, 118), -2);
        mlp.rightMargin = dp(c, 8);
        togRow.addView(mini, mlp);
    }
    togScroll.addView(togRow);
    add(form, togScroll);

    sc.addView(form);
    LinearLayout.LayoutParams scLp = new LinearLayout.LayoutParams(-1, 0, 1f);
    sheet.addView(sc, scLp);

    // Sticky Bottom Bar
    LinearLayout stickyBar = row(c);
    stickyBar.setBackground(outlined(c, isDark() ? SURFACE_SOLID : WHITE, LINE, 0));
    stickyBar.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
    stickyBar.setElevation(dp(c, 8));

    LinearLayout priceCol = column(c);
    TextView stickyPrice = text(c, money(currentUnitPrice[0] * currentQty[0]), 20f, true, FOREST);
    TextView stickyStrike = text(c, currentUnitMrp[0] > currentUnitPrice[0] ? money(currentUnitMrp[0] * currentQty[0]) : "", 11f, false, MUTED);
    stickyStrike.setPaintFlags(stickyStrike.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
    stickyStrike.setVisibility(currentUnitMrp[0] > currentUnitPrice[0] ? View.VISIBLE : View.GONE);
    stickyPriceRef[0] = stickyPrice;
    stickyStrikeRef[0] = stickyStrike;

    priceCol.addView(stickyPrice);
    priceCol.addView(stickyStrike);
    stickyBar.addView(priceCol, new LinearLayout.LayoutParams(0, -2, 1));

    LinearLayout stepper = row(c);
    stepper.setBackground(round(c, isDark() ? SURFACE_ALT : 0xFFF2F8F5, 18));
    stepper.setPadding(dp(c, 4), dp(c, 2), dp(c, 4), dp(c, 2));

    TextView minusBtn = text(c, "−", 14, true, FOREST);
    minusBtn.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
    TextView countTxt = text(c, String.valueOf(currentQty[0]), 14, true, INK);
    countTxt.setGravity(Gravity.CENTER);
    TextView plusBtn = text(c, "+", 14, true, FOREST);
    plusBtn.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));

    int maxQty = Math.min(99, Math.max(1, stock));
    minusBtn.setOnClickListener(v -> {
        if (currentQty[0] > 1) {
            currentQty[0]--;
            countTxt.setText(String.valueOf(currentQty[0]));
            stickyPrice.setText(money(currentUnitPrice[0] * currentQty[0]));
            boolean hasDiscount = currentUnitMrp[0] > currentUnitPrice[0];
            stickyStrike.setText(hasDiscount ? money(currentUnitMrp[0] * currentQty[0]) : "");
            stickyStrike.setVisibility(hasDiscount ? View.VISIBLE : View.GONE);
        }
    });
    plusBtn.setOnClickListener(v -> {
        if (currentQty[0] < maxQty) {
            currentQty[0]++;
            countTxt.setText(String.valueOf(currentQty[0]));
            stickyPrice.setText(money(currentUnitPrice[0] * currentQty[0]));
            boolean hasDiscount = currentUnitMrp[0] > currentUnitPrice[0];
            stickyStrike.setText(hasDiscount ? money(currentUnitMrp[0] * currentQty[0]) : "");
            stickyStrike.setVisibility(hasDiscount ? View.VISIBLE : View.GONE);
        }
    });

    stepper.addView(minusBtn);
    stepper.addView(countTxt);
    stepper.addView(plusBtn);
    stickyBar.addView(stepper);

    gap(stickyBar, 12);

    Button addBagBtn = button(c, Lang.tr(c, "Add to Bag", "ব্যাগে যোগ করুন"), () -> {
        if (stock <= 0) {
            toast("This item is currently out of stock.");
            return;
        }
        JSONObject payload = Json.obj("product_id", pid, "quantity", currentQty[0]);
        if (demo() && !selectedVariantLabel[0].isEmpty()) {
            Json.put(payload, "variant_label", selectedVariantLabel[0]);
            Json.put(payload, "variant_price", currentUnitPrice[0]);
        }
        task("Adding to bag…", () -> repo.mutate("cart.set", payload), ignored -> {
            d.dismiss();
            render();
            toast(Lang.tr(c, "Added to bag!", "ব্যাগে যোগ করা হয়েছে!"));
        });
    });
    addBagBtn.setBackground(round(c, FOREST, 22));
    stickyBar.addView(addBagBtn, new LinearLayout.LayoutParams(-2, dp(c, 44)));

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
      if (countdownRef[0] != null && countdownTaskRef[0] != null) {
        countdownRef[0].removeCallbacks(countdownTaskRef[0]);
      }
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
