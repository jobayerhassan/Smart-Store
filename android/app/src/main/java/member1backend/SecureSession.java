/*
 * @author Member 1 (Project Head)
 */
package member1backend;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

/** Session tokens are encrypted by a device-held key, never written to logs or source files. */
final class SecureSession {
  private final Context context;

  interface KeyProvider { javax.crypto.SecretKey get() throws Exception; }
  private final KeyProvider keys;

  SecureSession(Context c) { this(c, SecureSession::deviceKey); }

  SecureSession(Context c, KeyProvider keys) {
    this.keys = keys;
    context = c.getApplicationContext();
  }

  private static synchronized javax.crypto.SecretKey deviceKey() throws Exception {
    KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
    ks.load(null);
    String alias = "smartstore.session.v2";
    if (!ks.containsAlias(alias)) {
      KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
      g.init(
          new KeyGenParameterSpec.Builder(
                  alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
              .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
              .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
              .build());
      g.generateKey();
    }
    return (javax.crypto.SecretKey) ks.getKey(alias, null);
  }

  void save(String value) {
    try {
      Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
      c.init(Cipher.ENCRYPT_MODE, keys.get());
      String packed =
          Base64.encodeToString(c.getIV(), Base64.NO_WRAP)
              + ":"
              + Base64.encodeToString(
                  c.doFinal(value.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
      if (!context.getSharedPreferences("secure-session", 0).edit().putString("value", packed).commit())
        throw new java.io.IOException("Session write failed.");
    } catch (Exception e) {
      throw new IllegalStateException("Could not securely save your sign-in. Please try again.", e);
    }
  }

  String load() {
    try {
      String s = context.getSharedPreferences("secure-session", 0).getString("value", "");
      if (s.isEmpty()) return "{}";
      String[] p = s.split(":");
      Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
      c.init(
          Cipher.DECRYPT_MODE,
          keys.get(),
          new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
      return new String(c.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), StandardCharsets.UTF_8);
    } catch (Exception e) {
      clear();
      return "{}";
    }
  }

  void clear() {
    context.getSharedPreferences("secure-session", 0).edit().clear().apply();
  }
}
