/*
 * @author Member 1 (Project Head)
 */
package member1backend;


import member2account.DemoStore;
import android.content.Context;
import android.content.SharedPreferences;
import bd.edu.smartstore.BuildConfig;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Auth, catalog, account and mutations. Screens only read a cached immutable snapshot. */
public final class StoreRepository {
  public static final String OAUTH_REDIRECT = "bd.edu.smartstore://login-callback";

  @FunctionalInterface
  interface Transport {
    String request(String url, String method, Map<String, String> headers, byte[] body, String type)
        throws Exception;
  }

  private final Context context;
  private final Transport transport;
  private final SharedPreferences config;
  private final SecureSession secure;
  private volatile JSONObject tokens;
  private volatile JSONObject state = new JSONObject();
  private volatile DemoStore preview;
  private boolean refreshRequired;
  private String url, key;

  public StoreRepository(Context c) {
    this(c, Http::request);
  }

  StoreRepository(Context c, Transport transport) {
    this(c, transport, new SecureSession(c));
  }

  StoreRepository(Context c, Transport transport, SecureSession secure) {
    context = c.getApplicationContext();
    this.transport = transport;
    config = context.getSharedPreferences("store-config", 0);
    this.secure = secure;
    url = config.getString("url", BuildConfig.STORE_URL);
    key = config.getString("key", BuildConfig.STORE_PUBLISHABLE_KEY);
    tokens = Json.parse(secure.load());
  }

  public boolean configured() {
    return !url.isEmpty() && !key.isEmpty();
  }

  public boolean demo() {
    return preview != null;
  }

  public boolean signedIn() {
    return demo() || !tokens.optString("access_token").isEmpty();
  }

  public JSONObject snapshot() {
    return state;
  }

  public String projectUrl() {
    return url;
  }

  public static void validateConfig(String url, String key) {
    URI u = URI.create(url);
    if (!"https".equals(u.getScheme())
        || u.getHost() == null
        || !u.getHost().matches("[a-z0-9]+\\.supabase\\.co")
        || u.getPort() != -1
        || u.getRawQuery() != null
        || u.getUserInfo() != null
        || u.getFragment() != null
        || (!u.getPath().isEmpty() && !u.getPath().equals("/")))
      throw new IllegalArgumentException("Use your https://PROJECT.supabase.co project URL.");
    if (!key.matches("sb_publishable_[A-Za-z0-9_-]{10,}"))
      throw new IllegalArgumentException(
          "Use the Publishable key starting with sb_publishable_. Never use a secret key.");
  }

  public synchronized void configure(String nextUrl, String nextKey) {
    nextUrl = nextUrl.trim().replaceAll("/+$", "");
    nextKey = nextKey.trim();
    validateConfig(nextUrl, nextKey);
    clearSession();
    url = nextUrl;
    key = nextKey;
    config.edit().putString("url", url).putString("key", key).apply();
  }

  /** Validates the public project configuration against Supabase before saving it. */
  public synchronized void configureVerified(String nextUrl, String nextKey) throws Exception {
    nextUrl = nextUrl.trim().replaceAll("/+$", "");
    nextKey = nextKey.trim();
    validateConfig(nextUrl, nextKey);
    Map<String, String> checkHeaders = new HashMap<>();
    checkHeaders.put("apikey", nextKey);
    // /auth/v1/settings is a harmless public Auth settings request and proves the URL/key pair
    // reaches a real Supabase Auth service. No password or privileged credential is sent.
    Json.parse(
        transport.request(
            nextUrl + "/auth/v1/settings",
            "GET",
            checkHeaders,
            null,
            "application/json"));
    configure(nextUrl, nextKey);
  }

  private Map<String, String> headers(boolean auth) {
    Map<String, String> h = new HashMap<>();
    h.put("apikey", key);
    if (auth) h.put("Authorization", "Bearer " + tokens.optString("access_token"));
    return h;
  }

  private JSONObject request(String path, String method, JSONObject body, boolean auth)
      throws Exception {
    if (!configured()) throw new IllegalStateException("Connect your store first.");
    if (auth) ensureToken();
    try {
      return Json.parse(
          transport.request(
              url + path,
              method,
              headers(auth),
              body == null ? null : body.toString().getBytes(StandardCharsets.UTF_8),
              "application/json"));
    } catch (Http.Failure e) {
      if (e.status == 401 && auth) {
        renewToken();
        return Json.parse(
            transport.request(
                url + path,
                method,
                headers(true),
                body == null ? null : body.toString().getBytes(StandardCharsets.UTF_8),
                "application/json"));
      }
      throw e;
    }
  }

  private void accept(JSONObject t) {
    accept(t, true);
  }

  private void accept(JSONObject t, boolean persist) {
    if (t.optString("access_token").isEmpty()) return;
    Json.put(t, "expires_at", System.currentTimeMillis() / 1000 + t.optLong("expires_in", 3600));
    tokens = t;
    if (persist) secure.save(t.toString());
  }

  private void completeSignIn(JSONObject result) throws Exception {
    if (result.optString("access_token").isEmpty())
      throw new IllegalStateException("Sign-in could not be completed. Please try again.");
    preview = null;
    accept(result, false);
    try {
      refresh();
      secure.save(tokens.toString());
    } catch (Exception e) {
      clearSession();
      throw e;
    }
  }

  private static String validEmail(String email) {
    String value = email == null ? "" : email.trim();
    if (!android.util.Patterns.EMAIL_ADDRESS.matcher(value).matches())
      throw new IllegalArgumentException("Enter a valid email address.");
    return value;
  }

  private static void validPassword(String password, boolean creating) {
    if (password == null || password.isEmpty())
      throw new IllegalArgumentException("Enter your password.");
    if (creating && (password.length() < 8 || password.trim().isEmpty()))
      throw new IllegalArgumentException("Use a password with at least 8 characters.");
  }

  private void ensureToken() throws Exception {
    if (tokens.optString("access_token").isEmpty())
      throw new IllegalStateException("Please sign in.");
    if (System.currentTimeMillis() / 1000 + 60 >= tokens.optLong("expires_at")) renewToken();
  }

  private void renewToken() throws Exception {
    try {
      accept(
          Json.parse(
              transport.request(
                  url + "/auth/v1/token?grant_type=refresh_token",
                  "POST",
                  headers(false),
                  Json.obj("refresh_token", tokens.optString("refresh_token"))
                      .toString()
                      .getBytes(StandardCharsets.UTF_8),
                  "application/json")));
    } catch (Http.Failure e) {
      if (e.status == 400 || e.status == 401) clearSession();
      throw e;
    }
  }

  public synchronized void login(String email, String password) throws Exception {
    String address = validEmail(email);
    validPassword(password, false);
    completeSignIn(
        request(
            "/auth/v1/token?grant_type=password",
            "POST",
            Json.obj("email", address, "password", password),
            false));
  }

  /** Each external browser sign-in gets a one-use PKCE verifier, including across process restart. */
  public synchronized String googleOAuthUrl() {
    if (!configured()) throw new IllegalStateException("Google sign-in is not available until the store is connected.");
    byte[] random = new byte[32];
    new java.security.SecureRandom().nextBytes(random);
    int flags = android.util.Base64.URL_SAFE | android.util.Base64.NO_PADDING | android.util.Base64.NO_WRAP;
    String verifier = android.util.Base64.encodeToString(random, flags);
    byte[] digest;
    try {
      digest = java.security.MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII));
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
    config.edit().putString("oauth_verifier", verifier)
        .putLong("oauth_started", System.currentTimeMillis()).apply();
    return url + "/auth/v1/authorize?provider=google&prompt=select_account&redirect_to="
        + urlEncode(OAUTH_REDIRECT) + "&code_challenge_method=s256&code_challenge="
        + android.util.Base64.encodeToString(digest, flags);
  }

  public synchronized void completeOAuthRedirect(String callback) throws Exception {
    if (callback == null) throw new IllegalArgumentException("Invalid sign-in callback.");
    URI uri = URI.create(callback);
    if (!"bd.edu.smartstore".equals(uri.getScheme())
        || !"login-callback".equals(uri.getRawAuthority()) || !uri.getRawPath().isEmpty())
      throw new IllegalArgumentException("Invalid sign-in callback.");
    String verifier = config.getString("oauth_verifier", "");
    long age = System.currentTimeMillis() - config.getLong("oauth_started", 0);
    if (verifier.isEmpty() || age < 0 || age > 15 * 60_000)
      throw new IllegalStateException("Start Google sign-in again.");
    Map<String, String> params = new HashMap<>();
    parseParams(uri.getRawQuery(), params);
    String code = params.getOrDefault("code", "");
    if (code.isEmpty() || uri.getRawFragment() != null)
      throw new IllegalStateException("Google sign-in did not return an authorization code.");
    config.edit().remove("oauth_verifier").remove("oauth_started").apply();
    completeSignIn(request("/auth/v1/token?grant_type=pkce", "POST",
        Json.obj("auth_code", code, "code_verifier", verifier), false));
  }

  private static String urlEncode(String value) {
    try {
      return URLEncoder.encode(value, "UTF-8");
    } catch (Exception impossible) {
      throw new IllegalStateException("UTF-8 is unavailable.", impossible);
    }
  }

  private static void parseParams(String encoded, Map<String, String> target) {
    if (encoded == null || encoded.isEmpty()) return;
    for (String pair : encoded.split("&")) {
      int split = pair.indexOf('=');
      String k = split < 0 ? pair : pair.substring(0, split);
      String v = split < 0 ? "" : pair.substring(split + 1);
      try {
        target.put(URLDecoder.decode(k, "UTF-8"), URLDecoder.decode(v, "UTF-8"));
      } catch (Exception ignored) {
      }
    }
  }

  public synchronized String register(String name, String email, String phone, String password)
      throws Exception {
    String address = validEmail(email);
    validPassword(password, true);
    Json.required(name, "Name");
    preview = null;
    JSONObject result =
        request(
            "/auth/v1/signup",
            "POST",
            Json.obj(
                "email",
                address,
                "password",
                password,
                "data",
                Json.obj("name", name.trim(), "phone", phone.trim())),
            false);
    if (!result.optString("access_token").isEmpty()) completeSignIn(result);
    return signedIn()
        ? "Welcome to Smart Store."
        : "Check your email for a confirmation code. Then verify your account.";
  }

  public synchronized void verify(String email, String code, String type) throws Exception {
    String address = validEmail(email);
    String confirmation = Json.required(code == null ? "" : code.trim(), "Confirmation code");
    if (!Arrays.asList("email", "signup", "recovery").contains(type))
      throw new IllegalArgumentException("Choose a valid email confirmation request.");
    completeSignIn(
        request(
            "/auth/v1/verify",
            "POST",
            Json.obj("email", address, "token", confirmation, "type", type),
            false));
  }

  public synchronized void resendConfirmation(String email) throws Exception {
    request(
        "/auth/v1/resend", "POST", Json.obj("email", validEmail(email), "type", "signup"), false);
  }

  public synchronized void resetPassword(String email) throws Exception {
    request("/auth/v1/recover", "POST", Json.obj("email", validEmail(email)), false);
  }

  public synchronized void updateCredentials(String email, String password, String currentPassword)
      throws Exception {
    JSONObject change = new JSONObject();
    if (!email.trim().isEmpty()) Json.put(change, "email", validEmail(email));
    if (!password.isEmpty()) {
      validPassword(password, true);
      Json.put(change, "password", password);
      if (!currentPassword.isEmpty()) Json.put(change, "current_password", currentPassword);
    }
    request("/auth/v1/user", "PUT", change, true);
  }

  public synchronized void logout() {
    try {
      if (configured() && !demo() && signedIn())
        request("/auth/v1/logout", "POST", new JSONObject(), true);
    } catch (Exception ignored) {
    } finally {
      clearSession();
    }
  }

  private void clearSession() {
    config.edit().remove("oauth_verifier").remove("oauth_started").apply();
    tokens = new JSONObject();
    state = new JSONObject();
    refreshRequired = false;
    preview = null;
    secure.clear();
    if (context != null) {
      context.getSharedPreferences("store-extended-cart-v1", Context.MODE_PRIVATE).edit().clear().apply();
    }
  }

  public synchronized void enterDemo() throws Exception {
    clearSession();
    preview = new DemoStore(context);
    state = preview.snapshot();
  }

  public synchronized JSONObject refresh() throws Exception {
    JSONObject next = demo() ? preview.snapshot()
        : request("/rest/v1/rpc/store_snapshot", "POST", new JSONObject(), true);
    if (next.optJSONObject("profile") == null || next.optJSONArray("products") == null
        || next.optJSONArray("cart") == null)
      throw new IllegalStateException("Incomplete store data. Refresh and try again.");
    state = next;
    refreshRequired = false;
    return state;
  }

  // Older stores reject the batch verb before writing anything. Never replay a
  // timed-out batch as separate writes. A partial legacy submission requires review.
  private String legacyCartUrl;
  private final Set<String> legacyAttempts = new HashSet<>();

  public synchronized JSONObject addPlannerCart(JSONArray items, String reference) throws Exception {
    JSONObject payload = Json.obj("items",items,"request_id",reference);
    if (legacyAttempts.contains(reference))
      throw new IllegalStateException("Review your cart before creating another plan.");
    if (demo() || !url.equals(legacyCartUrl)) {
      try { return mutate("cart.add_many", payload); }
      catch (Http.Failure error) {
        if (!"P0001".equals(error.code) || !error.getMessage().trim().matches("(?i)Unknown action[.]?"))
          throw error;
        legacyCartUrl = url;
        refreshRequired = false;
      }
    }
    if (refreshRequired) throw new IllegalStateException("Refresh your cart first.");
    validatePurchaseReadiness("cart.add_many",payload);
    Map<Long,Integer> quantities = new LinkedHashMap<>();
    for (JSONObject row : Json.list(state,"cart"))
      quantities.put(row.optLong("product_id"), row.optInt("quantity"));
    Map<Long,Integer> targets = new LinkedHashMap<>();
    for (JSONObject item : Json.list(payload,"items")) {
      long id = item.optLong("product_id");
      int total = quantities.merge(id,item.optInt("quantity"),Integer::sum);
      if (total > Math.min(99,Json.find(state,"products","id",id).optInt("stock")) || quantities.size()>100)
        throw new IllegalArgumentException("Review stock and cart limits.");
      targets.put(id,total);
    }
    legacyAttempts.add(reference);
    int confirmed = 0;
    try {
      for (Map.Entry<Long,Integer> entry : targets.entrySet()) {
        JSONObject receipt = request("/rest/v1/rpc/store_mutate","POST",
            Json.obj("action","cart.set","payload",Json.obj("product_id",entry.getKey(),"quantity",entry.getValue())),true);
        if (!receipt.optBoolean("ok")) throw new IllegalStateException("Missing receipt.");
        confirmed++;
      }
    } catch (Exception error) {
      refreshRequired = true;
      try { refresh(); } catch (Exception ignored) {}
      throw new IllegalStateException(confirmed+" of "+targets.size()+" confirmed. Check Cart before replanning.",error);
    }
    refreshRequired = true;
    JSONObject latest = refresh();
    for (Map.Entry<Long,Integer> entry : targets.entrySet())
      if (Json.find(latest,"cart","product_id",entry.getKey()).optInt("quantity") != entry.getValue())
        throw new IllegalStateException("Cart changed. Check Cart before replanning.");
    return Json.obj("ok",true);
  }

  public synchronized JSONObject mutate(String action, JSONObject payload) throws Exception {
    if (demo()) {
      JSONObject result = preview.mutate(action, payload);
      refresh();
      return result;
    }
    if (refreshRequired) {
      refresh();
      throw new IllegalStateException("Store data refreshed. Review your changes and try again.");
    }
    if (action.equals("cart.set") && !payload.optString("variant_label").isEmpty())
      throw new IllegalArgumentException("Choose the pack listed in the store.");
    validatePurchaseReadiness(action, payload);
    boolean checkout = action.equals("order.place");
    if (checkout && (state.optInt("checkout_version") < 2 || !payload.has("expected_total")
        || payload.optJSONArray("expected_items") == null))
      throw new IllegalStateException("Checkout needs the current store database setup. Contact the store.");
    JSONObject receipt;
    try {
      receipt = request("/rest/v1/rpc/store_mutate", "POST",
          Json.obj("action", action, "payload", payload), true);
      if (!receipt.optBoolean("ok") || (checkout &&
          (receipt.optLong("order_id") <= 0 || receipt.isNull("total"))))
        throw new IllegalStateException("No confirmation received. Refresh to check your changes.");
    } catch (Exception e) {
      // A lost response can follow a committed transaction. Reconcile before another write.
      refreshRequired = true;
      throw e;
    }
    try {
      refresh();
    } catch (Exception e) {
      refreshRequired = true;
      Json.put(receipt, "refresh_pending", true);
    }
    return receipt;
  }

  /** All customer purchase entry points use the same cached readiness check.
   * The database checks current catalog flags again when creating a new order. */
  private void validatePurchaseReadiness(String action, JSONObject payload) {
    if ("cart.set".equals(action)) {
      // Removing a retired/unreviewed item must remain possible.
      if (payload.optInt("quantity") > 0) requireReadyProduct(payload.optLong("product_id"));
    } else if ("cart.add_many".equals(action)) {
      JSONArray items = payload.optJSONArray("items");
      if (items == null || items.length() == 0)
        throw new IllegalArgumentException("Choose at least one available product.");
      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.optJSONObject(i);
        if (item == null || item.optInt("quantity") <= 0)
          throw new IllegalArgumentException("Choose a valid product quantity.");
        requireReadyProduct(item.optLong("product_id"));
      }
    } else if ("order.place".equals(action)) {
      for (JSONObject item : Json.list(state, "cart"))
        if (item.optInt("quantity") > 0) requireReadyProduct(item.optLong("product_id"));
    } else if ("order.reorder".equals(action)) {
      JSONObject order = Json.find(state, "orders", "id", payload.optLong("id"));
      if (order.length() == 0)
        throw new IllegalStateException("This order is not in your current history. Refresh and try again.");
      for (JSONObject item : Json.list(order, "items"))
        requireReadyProduct(item.optLong("product_id"));
    }
  }

  private void requireReadyProduct(long id) {
    JSONObject product = null;
    for (JSONObject candidate : Json.list(state, "products"))
      if (candidate.optLong("id") == id && id > 0) { product = candidate; break; }
    if (product == null || !product.optBoolean("active", true))
      throw new IllegalStateException("This product is no longer available. Refresh your cart.");
    double price = product.optDouble("price", Double.NaN);
    if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0
        || needsVerification(product, "sample_price") || needsVerification(product, "sample_stock"))
      throw new IllegalStateException(product.optString("name", "This product")
          + " is awaiting store price or stock verification. Please contact the store or remove it from your cart.");
  }

  private static boolean needsVerification(JSONObject product, String flag) {
    return product.has(flag) && !product.isNull(flag)
        && !"false".equalsIgnoreCase(product.optString(flag).trim());
  }

  /** Eco data is server-owned and separate from the ordinary shopping snapshot. */
  public synchronized JSONObject ecoQuery(JSONObject filters) throws Exception {
    requireLiveAccount();
    JSONObject result = request("/rest/v1/rpc/store_eco_query", "POST",
        Json.obj("filters", filters == null ? new JSONObject() : filters), true);
    double balance = result.optDouble("balance", Double.NaN);
    if (result.optInt("schema_version") != 1 || !"BDT".equals(result.optString("currency"))
        || Double.isNaN(balance) || Double.isInfinite(balance) || balance < 0
        || result.optJSONArray("containers") == null || result.optJSONArray("entries") == null)
      throw new IllegalStateException("The store returned incomplete Eco Wallet data. No balance was loaded. Please retry or contact the store.");
    return result;
  }

  public synchronized JSONObject ecoMutate(String action, JSONObject payload) throws Exception {
    requireLiveAccount();
    if (payload == null || action == null || action.trim().isEmpty())
      throw new IllegalArgumentException("Choose a valid container-return action.");
    UUID.fromString(payload.optString("request_id"));
    JSONObject receipt = request("/rest/v1/rpc/store_eco_mutate", "POST",
        Json.obj("action", action, "payload", payload), true);
    if (!receipt.optBoolean("ok"))
      throw new IllegalStateException("No confirmation received. Check wallet history, then retry this unchanged form.");
    return receipt;
  }

  private void requireLiveAccount() {
    if (demo() || !signedIn())
      throw new IllegalStateException("Sign in to your connected store to use Eco Wallet.");
  }

  public synchronized String askAi(String message) throws Exception {
    if (demo())
      throw new IllegalStateException(
          "Sign in to your connected store to use AI. The planner below works in preview.");
    if (message.trim().isEmpty() || message.length() > 1500)
      throw new IllegalArgumentException("Write a question of 1–1500 characters.");
    return request("/functions/v1/smart-assistant", "POST", Json.obj("message", message), true)
        .optString("reply", "The assistant is unavailable. Please try again.");
  }

  /** Admin records stay separate from the customer snapshot; RPC checks the current server role. */
  public synchronized JSONObject adminQuery(String section, JSONObject filters) throws Exception {
    requireAdmin();
    JSONObject result;
    try {
      result = request("/rest/v1/rpc/store_admin_query", "POST",
          Json.obj("section", section, "filters", filters == null ? new JSONObject() : filters), true);
    } catch (Http.Failure error) {
      AdminApiFailure classified = adminFailure("store_admin_query", error);
      if (classified != null) throw classified;
      throw error;
    } catch (java.io.IOException error) {
      throw new AdminApiFailure(AdminApiFailure.Kind.NETWORK, "store_admin_query", 0, "",
          "Could not reach the store. Check your internet connection and try again.", error);
    }
    if (result.optInt("schema_version") != 1)
      throw new AdminApiFailure(AdminApiFailure.Kind.SCHEMA_MISMATCH, "store_admin_query", 0,
          "SCHEMA_VERSION", "The admin service returned a different data version. Check that the app and admin database update belong to the same project version.", null);
    return result;
  }

  public synchronized JSONObject adminMutate(String action, JSONObject payload) throws Exception {
    requireAdmin();
    UUID.fromString(payload.optString("request_id"));
    JSONObject receipt;
    try {
      receipt = request("/rest/v1/rpc/store_admin_mutate", "POST",
          Json.obj("action", action, "payload", payload), true);
    } catch (Http.Failure error) {
      AdminApiFailure classified = adminFailure("store_admin_mutate", error);
      if (classified != null) throw classified;
      throw error;
    } catch (java.io.IOException error) {
      throw new IllegalStateException("Confirmation was interrupted. Check the history before creating another entry. Retry this unchanged form to reuse its safe request reference.", error);
    }
    if (!receipt.optBoolean("ok"))
      throw new IllegalStateException("No confirmation received. Check history before creating another entry.");
    try { refresh(); }
    catch (Exception error) { refreshRequired = true; Json.put(receipt, "refresh_pending", true); }
    return receipt;
  }

  private void requireAdmin() {
    if (demo() || !signedIn())
      throw new AdminApiFailure(AdminApiFailure.Kind.AUTH_REQUIRED, "", 0, "",
          "Sign in with the approved store account to open administration.", null);
    if (!"ADMIN".equals(Json.object(state, "profile").optString("role")))
      throw new AdminApiFailure(AdminApiFailure.Kind.ACCESS_DENIED, "", 0, "",
          "This account does not have administrator access. Refresh access or use the approved store account.", null);
  }

  /** Safe presentation details only: no response body, access token, key or request payload. */
  public static final class AdminApiFailure extends IllegalStateException {
    public enum Kind { SETUP_REQUIRED, SCHEMA_MISMATCH, AUTH_REQUIRED, ACCESS_DENIED, API_ROUTE, NETWORK, SERVICE }
    public final Kind kind;
    public final String endpoint;
    public final int status;
    public final String code;

    AdminApiFailure(Kind kind, String endpoint, int status, String code, String message, Throwable cause) {
      super(message, cause);
      this.kind = kind;
      this.endpoint = endpoint;
      this.status = status;
      this.code = code == null ? "" : code;
    }
  }

  private static AdminApiFailure adminFailure(String endpoint, Http.Failure error) {
    AdminApiFailure.Kind kind;
    String message;
    if ("PGRST202".equals(error.code)) {
      // These call sites know the requested RPC. A generic 404 does not prove a missing migration.
      kind = AdminApiFailure.Kind.SETUP_REQUIRED;
      message = "The connected project has not exposed the new admin service yet. Its database update may be missing, or the API schema cache may need to refresh.";
    } else if ("42883".equals(error.code) || "42P01".equals(error.code)
        || "42703".equals(error.code) || "PGRST203".equals(error.code)) {
      kind = AdminApiFailure.Kind.SCHEMA_MISMATCH;
      message = "The admin database is incomplete or incompatible with this app. Check the database update and its error result before trying again.";
    } else if (error.status == 401 || "PGRST301".equals(error.code)
        || "PGRST302".equals(error.code) || "PGRST303".equals(error.code)) {
      kind = AdminApiFailure.Kind.AUTH_REQUIRED;
      message = "Your sign-in could not be verified. Sign out, then sign in with the approved store account.";
    } else if (error.status == 403 || "42501".equals(error.code)) {
      kind = AdminApiFailure.Kind.ACCESS_DENIED;
      message = "Administrator access was not approved by the store. Refresh account access or use the approved store account.";
    } else if (error.status == 404 || "PGRST125".equals(error.code)) {
      kind = AdminApiFailure.Kind.API_ROUTE;
      message = "The admin API address was not found. Check that this app is connected to the intended Supabase project.";
    } else if (error.status == 429 || error.status >= 500) {
      kind = AdminApiFailure.Kind.SERVICE;
      message = error.status == 429 ? "The store is receiving too many requests. Wait a moment, then retry."
          : "store_admin_mutate".equals(endpoint)
              ? "The store could not confirm this change. Check history before creating another entry. Retry this unchanged form to reuse its safe request reference."
              : "The admin service could not complete this request. Try again shortly; if it continues, check the service logs.";
    } else {
      return null; // Preserve specific server validation messages such as duplicate invoice / stale stock.
    }
    return new AdminApiFailure(kind, endpoint, error.status, error.code, message, error);
  }

  /** Structured, ingredient-only AI request. The existing edge function holds the secret. */
  public synchronized JSONObject recipeIngredients(String dish) throws Exception {
    if (demo()) throw new IllegalStateException("Connect and sign in for custom AI recipes, or use the manual list.");
    String name = dish.trim();
    if (name.isEmpty() || name.length() > 120) throw new IllegalArgumentException("Enter a dish name (1-120 characters).");
    JSONObject result = request("/functions/v1/smart-assistant", "POST",
        Json.obj("mode", "recipe", "dish", name, "message", "Estimate ingredients for one serving of " + name
            + ". Return JSON object only: {ingredients:[{name,amount,unit}]} with g, ml or pc units."), true);
    if (result.optJSONArray("ingredients") != null) return result;
    // Older edge versions may return JSON inside the ordinary reply field.
    String reply = result.optString("reply", "").trim();
    if (reply.startsWith("```")) reply = reply.replaceFirst("(?s)^```(?:json)?\\s*", "").replaceFirst("(?s)\\s*```$", "").trim();
    if (reply.startsWith("{")) {
      JSONObject parsed = Json.parse(reply);
      if (parsed.optJSONArray("ingredients") != null) return parsed;
    }
    throw new IllegalStateException("Recipe AI unavailable or returned an invalid recipe. Use a preset/manual list, or update smart-assistant.");
  }

  // Independent planner RPCs: no changes to auth, store_snapshot, checkout, or existing tables.
  private SharedPreferences previewPlans() {
    if (demo()) return context.getSharedPreferences("store-preview-planner-v1",0);
    String id = Json.object(state,"profile").optString("id");
    if (id.isEmpty()) id=Json.object(tokens,"user").optString("id");
    if (!signedIn() || id.isEmpty()) throw new IllegalStateException("Sign in to open saved lists.");
    return context.getSharedPreferences("plans-"+UUID.nameUUIDFromBytes((url+"|"+id).getBytes(StandardCharsets.UTF_8)),0);
  }
  private String localPlansUrl;
  private JSONObject planRequest(String rpc, JSONObject payload) throws Exception {
    if (demo() || url.equals(localPlansUrl)) return null;
    try { return request("/rest/v1/rpc/"+rpc,"POST",payload,true); }
    catch (Http.Failure e) {
      if (e.status!=404 || !"PGRST202".equals(e.code)) throw e;
      localPlansUrl=url;
      return null;
    }
  }
  private JSONObject previewPlanData() { return Json.parse(previewPlans().getString("lists", "{}")); }
  private void writePreviewPlans(JSONObject data) {
    if (!previewPlans().edit().putString("lists", data.toString()).commit())
      throw new IllegalStateException("Could not save list on this device.");
  }
  public synchronized JSONObject plannerLists() throws Exception {
    JSONObject remote = planRequest("planner_list",new JSONObject());
    if (remote != null) return remote;
    JSONObject data = previewPlanData(); JSONArray list = new JSONArray();
    for (Iterator<String> i = data.keys(); i.hasNext();) { String id = i.next(); JSONObject plan = data.optJSONObject(id);
      if (plan != null) list.put(Json.obj("id", id, "title", plan.optString("title"), "anchor", plan.optString("anchor"))); }
    return Json.obj("lists", list,"local",true);
  }
  public synchronized JSONObject plannerGet(String id) throws Exception {
    UUID.fromString(id);
    JSONObject remote = planRequest("planner_get",Json.obj("p_id",id));
    if (remote != null) return remote;
    JSONObject plan = previewPlanData().optJSONObject(id);
    if (plan == null) throw new IllegalArgumentException("List not found.");
    return Json.obj("plan", plan);
  }
  public synchronized JSONObject plannerSave(String id, JSONObject plan) throws Exception {
    UUID.fromString(id);
    JSONObject remote = planRequest("planner_save",Json.obj("p_id",id,"p_plan",plan));
    if (remote != null) return remote;
    JSONObject data = previewPlanData();
    if (!data.has(id) && data.length() >= 50) throw new IllegalArgumentException("Save up to 50 local lists.");
    Json.put(data,id,plan); writePreviewPlans(data); return Json.obj("ok",true,"id",id);
  }
  public synchronized JSONObject plannerDelete(String id) throws Exception {
    UUID.fromString(id);
    JSONObject remote = planRequest("planner_delete",Json.obj("p_id",id));
    if (remote != null) return remote;
    JSONObject data = previewPlanData(); data.remove(id); writePreviewPlans(data); return Json.obj("ok",true);
  }

  /** Optional Gemini OCR fallback for Bangla/handwritten shopping lists. The API key stays server-side. */
  public synchronized String scanShoppingListCloud(byte[] image, String mimeType) throws Exception {
    if (demo()) return "";
    if (image == null || image.length == 0 || image.length > 2500000)
      throw new IllegalArgumentException("Use a shopping-list image smaller than 2.5 MB.");
    String mime = mimeType == null || mimeType.isEmpty() ? "image/jpeg" : mimeType;
    String encoded = java.util.Base64.getEncoder().encodeToString(image);
    return request(
            "/functions/v1/scan-shopping-list",
            "POST",
            Json.obj("mime_type", mime, "image_base64", encoded),
            true)
        .optString("text", "");
  }

  /** Performs real, non-destructive service checks for the in-app System Status screen. */
  public synchronized JSONObject systemHealth() {
    JSONObject result =
        Json.obj(
            "internet", "Unknown",
            "supabase", "Offline",
            "authentication", signedIn() ? "Session check failed" : "Signed out",
            "database", "Unavailable",
            "google", "Not configured",
            "gemini", "Unavailable");
    if (!configured()) {
      Json.put(result, "supabase", "Not configured");
      return result;
    }
    try {
      String raw =
          transport.request(
              url + "/auth/v1/settings",
              "GET",
              headers(false),
              null,
              "application/json");
      JSONObject settings = Json.parse(raw);
      Json.put(result, "internet", "Online");
      Json.put(result, "supabase", "Connected");
      JSONObject external = settings.optJSONObject("external");
      Json.put(
          result,
          "google",
          external != null && external.optBoolean("google") ? "Ready" : "Not configured");
    } catch (Exception e) {
      Json.put(result, "internet", "Offline / unreachable");
      Json.put(result, "supabase", healthMessage(e));
      return result;
    }
    if (!signedIn() || demo()) return result;
    try {
      ensureToken();
      transport.request(
          url + "/auth/v1/user", "GET", headers(true), null, "application/json");
      Json.put(result, "authentication", "Connected");
    } catch (Exception e) {
      Json.put(result, "authentication", healthMessage(e));
      return result;
    }
    try {
      transport.request(
          url + "/rest/v1/rpc/is_store_admin",
          "POST",
          headers(true),
          "{}".getBytes(StandardCharsets.UTF_8),
          "application/json");
      Json.put(result, "database", "Connected");
    } catch (Exception e) {
      Json.put(result, "database", healthMessage(e));
    }
    try {
      JSONObject ai =
          Json.parse(
              transport.request(
                  url + "/functions/v1/smart-assistant",
                  "GET",
                  headers(true),
                  null,
                  "application/json"));
      Json.put(result, "gemini", ai.optBoolean("available") ? "Configured" : "Not configured");
    } catch (Exception e) {
      Json.put(result, "gemini", healthMessage(e));
    }
    return result;
  }

  private static String healthMessage(Exception e) {
    if (e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException)
      return "Offline";
    if (e instanceof java.net.SocketTimeoutException) return "Timed out";
    if (e instanceof Http.Failure) {
      int status = ((Http.Failure) e).status;
      if (status == 401) return "Session expired";
      if (status == 404) return "Not deployed";
      return "Error " + status;
    }
    return "Unavailable";
  }

  public synchronized String uploadImage(byte[] bytes, String mime) throws Exception {
    if (demo() || !"ADMIN".equals(Json.object(state, "profile").optString("role")))
      throw new IllegalStateException("Owner access required.");
    if (bytes == null || bytes.length == 0 || bytes.length > 5 * 1024 * 1024
        || !Arrays.asList("image/jpeg", "image/png", "image/webp").contains(mime))
      throw new IllegalArgumentException("Choose a JPG, PNG or WebP image under 5 MB.");
    ensureToken();
    String path =
        "product-images/"
            + UUID.randomUUID()
            + (mime.equals("image/png") ? ".png" : mime.equals("image/webp") ? ".webp" : ".jpg");
    transport.request(url + "/storage/v1/object/" + path, "POST", headers(true), bytes, mime);
    return url + "/storage/v1/object/public/" + path;
  }
}
