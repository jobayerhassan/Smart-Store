/*
 * @author Member 1 (Project Head)
 * Logical team ownership; existing physical package location is intentionally retained.
 */
package member1backend;

import static org.junit.Assert.*;

import android.content.Context;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** Exercises real repository auth transitions with deterministic, offline HTTP responses. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public class AuthRepositoryTest {
  private Context context;
  private StoreRepository repository;
  private final javax.crypto.SecretKey key = new javax.crypto.spec.SecretKeySpec(new byte[32], "AES");

  private StoreRepository open() {
    return new StoreRepository(context, this::request, new SecureSession(context, () -> key));
  }
  private final Deque<Object> replies = new ArrayDeque<>();
  private final List<Request> requests = new ArrayList<>();

  private static final class Request {
    String url;
    Map<String, String> headers;
    JSONObject body;
  }

  @Before
  public void setup() {
    context = RuntimeEnvironment.getApplication();
    context.getSharedPreferences("store-config", 0).edit().clear().commit();
    context.getSharedPreferences("secure-session", 0).edit().clear().commit();
    repository = open();
    repository.configure("https://example.supabase.co", "sb_publishable_testfixture123456");
  }

  private String request(
      String url, String method, Map<String, String> headers, byte[] body, String type)
      throws Exception {
    assertEquals("application/json", type);
    Request request = new Request();
    request.url = url;
    request.headers = new HashMap<>(headers);
    request.body = body == null ? new JSONObject() : new JSONObject(new String(body, StandardCharsets.UTF_8));
    requests.add(request);
    if (replies.isEmpty()) throw new AssertionError("Unexpected HTTP request: " + url);
    Object response = replies.removeFirst();
    if (response instanceof Exception) throw (Exception) response;
    return response.toString();
  }

  private static JSONObject token() {
    return Json.obj(
        "access_token", "fixture-access", "refresh_token", "fixture-refresh", "expires_in", 3600);
  }

  private static JSONObject snapshot() {
    return Json.obj(
        "profile", Json.obj("name", "Customer", "role", "CUSTOMER"),
        "products", new org.json.JSONArray(),
        "cart", new org.json.JSONArray());
  }

  private void assertSignedOut() {
    assertFalse(repository.signedIn());
    assertFalse(repository.demo());
    assertEquals(0, repository.snapshot().length());
    assertTrue(context.getSharedPreferences("secure-session", 0).getAll().isEmpty());
  }

  @Test
  public void verifiedConfigurationMakesARealSupabaseSettingsRequestBeforeSaving() throws Exception {
    context.getSharedPreferences("store-config", 0).edit().clear().commit();
    repository = open();
    replies.add(Json.obj("external", Json.obj("google", true)));
    repository.configureVerified(
        "https://verified.supabase.co", "sb_publishable_verifiedfixture123456");
    assertTrue(repository.configured());
    assertEquals("https://verified.supabase.co", repository.projectUrl());
    assertEquals(1, requests.size());
    assertTrue(requests.get(0).url.endsWith("/auth/v1/settings"));
    assertEquals(
        "sb_publishable_verifiedfixture123456", requests.get(0).headers.get("apikey"));
  }

  @Test
  public void invalidCredentialsAreRejectedBeforeAnyNetworkRequest() throws Exception {
    for (String email : new String[] {"", "not-an-email", "customer@"}) {
      assertThrows(IllegalArgumentException.class, () -> repository.login(email, "password"));
    }
    assertThrows(
        IllegalArgumentException.class, () -> repository.login("customer@example.com", ""));
    assertThrows(
        IllegalArgumentException.class,
        () -> repository.register("Customer", "customer@example.com", "", "short"));
    assertThrows(
        IllegalArgumentException.class,
        () -> repository.verify("customer@example.com", "", "email"));
    assertThrows(IllegalArgumentException.class, () -> repository.resendConfirmation("bad"));
    assertTrue(requests.isEmpty());
    assertSignedOut();
  }

  @Test
  public void unconfiguredStoreCannotPretendToSignIn() throws Exception {
    context
        .getSharedPreferences("store-config", 0)
        .edit()
        .putString("url", "")
        .putString("key", "")
        .commit();
    repository = open();
    assertFalse(repository.configured());
    assertThrows(
        IllegalStateException.class, () -> repository.login("customer@example.com", "password"));
    assertTrue(requests.isEmpty());
    assertSignedOut();
  }

  @Test
  public void wrongPasswordNeverCreatesOrFallsBackToAnAccount() throws Exception {
    replies.add(new Http.Failure(400, "invalid_credentials", "Incorrect email or password."));
    Http.Failure failure =
        assertThrows(
            Http.Failure.class, () -> repository.login("customer@example.com", "wrong-password"));
    assertEquals("invalid_credentials", failure.code);
    assertEquals(1, requests.size());
    assertSignedOut();
  }

  @Test
  public void failedInitialSnapshotRollsBackLoginSession() throws Exception {
    replies.add(token());
    replies.add(new Http.Failure(404, "Store setup is not complete."));
    assertThrows(Http.Failure.class, () -> repository.login("customer@example.com", "password"));
    assertEquals(2, requests.size());
    assertEquals("Bearer fixture-access", requests.get(1).headers.get("Authorization"));
    assertSignedOut();
  }

  @Test
  public void failedInitialSnapshotRollsBackEmailVerificationSession() throws Exception {
    replies.add(token());
    replies.add(new java.io.IOException("Offline"));
    assertThrows(
        java.io.IOException.class,
        () -> repository.verify("customer@example.com", "123456", "email"));
    assertEquals(2, requests.size());
    assertSignedOut();
  }

  @Test
  public void successfulSignInLoadsTheAccountAndPreservesPasswordCharacters() throws Exception {
    replies.add(token());
    replies.add(snapshot());
    repository.login(" customer@example.com ", " password with spaces ");
    assertTrue(repository.signedIn());
    assertFalse(repository.demo());
    assertEquals("CUSTOMER", Json.object(repository.snapshot(), "profile").optString("role"));
    assertEquals("customer@example.com", requests.get(0).body.optString("email"));
    assertEquals(" password with spaces ", requests.get(0).body.optString("password"));
    assertTrue(requests.get(0).url.endsWith("/auth/v1/token?grant_type=password"));
    assertFalse(requests.get(0).headers.containsKey("Authorization"));
    assertTrue(replies.isEmpty());
  }


  @Test
  public void googleOAuthUrlUsesSupabaseAndRegisteredDeepLink() {
    String oauth = repository.googleOAuthUrl();
    assertTrue(oauth.startsWith("https://example.supabase.co/auth/v1/authorize?provider=google"));
    assertTrue(oauth.contains("redirect_to=bd.edu.smartstore%3A%2F%2Flogin-callback"));
  }

  @Test
  public void googleOAuthCallbackCreatesPersistentSupabaseSession() throws Exception {
    String challenge = android.net.Uri.parse(repository.googleOAuthUrl()).getQueryParameter("code_challenge");
    repository = open();
    replies.add(token());
    replies.add(
        Json.obj(
            "profile", Json.obj("name", "Owner", "role", "ADMIN"),
            "products", new org.json.JSONArray(),
            "cart", new org.json.JSONArray()));
    String redirect = StoreRepository.OAUTH_REDIRECT + "?code=example-code";
    repository.completeOAuthRedirect(redirect);
    String verifier = requests.get(0).body.getString("code_verifier");
    assertEquals(challenge, java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
        java.security.MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII))));
    assertTrue(requests.get(0).url.endsWith("/token?grant_type=pkce"));
    assertEquals("example-code", requests.get(0).body.getString("auth_code"));
    assertEquals("ADMIN", Json.object(repository.snapshot(), "profile").optString("role"));
    assertEquals("Bearer fixture-access", requests.get(1).headers.get("Authorization"));
    assertTrue(open().signedIn());
    assertFalse(context.getSharedPreferences("secure-session", 0).getString("value", "").contains("fixture-access"));
    assertThrows(IllegalStateException.class, () -> repository.completeOAuthRedirect(redirect));
  }

  @Test
  public void googleOAuthCallbackRejectsMissingSessionWithoutNetworkRequest() {
    assertThrows(
        IllegalStateException.class,
        () -> repository.completeOAuthRedirect("bd.edu.smartstore://login-callback#error=access_denied"));
    assertTrue(requests.isEmpty());
    assertSignedOut();
  }

  @Test
  public void recoveryVerificationRetainsSessionForPasswordUpdate() throws Exception {
    replies.add(token());
    replies.add(snapshot());
    replies.add(new JSONObject());
    repository.verify("customer@example.com", " 123456 ", "recovery");
    repository.updateCredentials("", "new-password", "");
    assertTrue(repository.signedIn());
    assertEquals("recovery", requests.get(0).body.optString("type"));
    assertEquals("123456", requests.get(0).body.optString("token"));
    assertTrue(requests.get(2).url.endsWith("/auth/v1/user"));
    assertEquals("Bearer fixture-access", requests.get(2).headers.get("Authorization"));
    assertEquals("new-password", requests.get(2).body.optString("password"));
  }

  @Test
  public void signupWithoutConfirmationDoesNotCreateLocalSessionAndCanResend() throws Exception {
    replies.add(Json.obj("id", "pending-account"));
    replies.add(new JSONObject());
    String message = repository.register("Customer", "customer@example.com", "", "password");
    assertTrue(message.contains("confirmation code"));
    repository.resendConfirmation(" customer@example.com ");
    assertTrue(requests.get(1).url.endsWith("/auth/v1/resend"));
    assertEquals("signup", requests.get(1).body.optString("type"));
    assertEquals("customer@example.com", requests.get(1).body.optString("email"));
    assertFalse(requests.get(1).headers.containsKey("Authorization"));
    assertSignedOut();
  }

  @Test
  public void authErrorCodeSurvivesFriendlyMessageMapping() {
    Http.Failure unconfirmed =
        Http.failure(
            400, "{\"error_code\":\"email_not_confirmed\",\"msg\":\"Email not confirmed\"}");
    assertEquals("email_not_confirmed", unconfirmed.code);
    assertEquals("Confirm your email before signing in.", unconfirmed.getMessage());
    Http.Failure incorrect = Http.failure(400, "{\"code\":\"invalid_credentials\"}");
    assertEquals("invalid_credentials", incorrect.code);
    assertEquals("Incorrect email or password.", incorrect.getMessage());
  }

  @Test public void legacyPlannerAddsToExistingQuantityAndRefreshesOnce() throws Exception {
    JSONObject store=snapshot();
    store.getJSONArray("products").put(Json.obj("id",1,"price",90,"stock",8));
    store.getJSONArray("cart").put(Json.obj("product_id",1,"quantity",2));
    replies.add(token());
    replies.add(store);
    repository.login("customer@example.com","password");
    replies.add(new Http.Failure(400,"P0001","Unknown action."));
    replies.add(Json.obj("ok",true));
    JSONObject updated=new JSONObject(store.toString());
    updated.getJSONArray("cart").getJSONObject(0).put("quantity",5);
    replies.add(updated);
    org.json.JSONArray items=new org.json.JSONArray().put(Json.obj("product_id",1,"quantity",3));
    assertTrue(repository.addPlannerCart(items,UUID.randomUUID().toString()).getBoolean("ok"));
    assertEquals(5,requests.size());
    assertEquals("cart.set",requests.get(3).body.getString("action"));
    assertEquals(5,requests.get(3).body.getJSONObject("payload").getInt("quantity"));
  }

  @Test public void uncertainBatchNeverFallsBackToIndividualWrites() throws Exception {
    JSONObject store=snapshot();
    store.getJSONArray("products").put(Json.obj("id",1,"price",90,"stock",8));
    replies.add(token());
    replies.add(store);
    repository.login("customer@example.com","password");
    replies.add(new java.net.SocketTimeoutException());
    org.json.JSONArray items=new org.json.JSONArray().put(Json.obj("product_id",1,"quantity",3));
    assertThrows(java.net.SocketTimeoutException.class,
        ()->repository.addPlannerCart(items,UUID.randomUUID().toString()));
    assertEquals(3,requests.size());
  }
}
