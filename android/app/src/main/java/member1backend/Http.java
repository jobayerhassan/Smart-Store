/*
 * @author Member 1 (Project Head)
 */
package member1backend;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.json.JSONObject;

/** Bounded HTTPS transport. All callers use a worker thread. */
public final class Http {
  private Http() {}

  public static final class Failure extends IOException {
    public final int status;
    public final String code;

    public Failure(int s, String m) {
      this(s, "", m);
    }

    public Failure(int s, String code, String m) {
      super(m);
      status = s;
      this.code = code == null ? "" : code;
    }
  }

  public static String request(
      String url, String method, Map<String, String> headers, byte[] body, String type)
      throws IOException {
    URL u = new URL(url);
    if (!"https".equals(u.getProtocol()))
      throw new IOException("A secure HTTPS address is required.");
    HttpURLConnection c = (HttpURLConnection) u.openConnection();
    boolean assistant = url.endsWith("/functions/v1/smart-assistant");
    c.setConnectTimeout(assistant ? 5000 : 15000);
    c.setReadTimeout(assistant ? 12000 : 30000);
    c.setInstanceFollowRedirects(false);
    c.setRequestMethod(method);
    for (Map.Entry<String, String> h : headers.entrySet())
      c.setRequestProperty(h.getKey(), h.getValue());
    try {
      if (body != null) {
        c.setDoOutput(true);
        c.setRequestProperty("Content-Type", type);
        c.setFixedLengthStreamingMode(body.length);
        try (OutputStream out = c.getOutputStream()) {
          out.write(body);
        }
      }
      int status = c.getResponseCode();
      String text = "";
      InputStream stream = status >= 400 ? c.getErrorStream() : c.getInputStream();
      if (stream != null)
        try (InputStream in = stream) {
          text = new String(read(in, 6 * 1024 * 1024), StandardCharsets.UTF_8);
        }
      if (status < 200 || status >= 300) throw failure(status, text);
      return text.isEmpty() ? "{}" : text;
    } finally {
      c.disconnect();
    }
  }

  static Failure failure(int status, String text) {
    String message =
        status == 401
            ? "Your session expired. Please sign in again."
            : status == 429
                ? "Too many requests. Please try again shortly."
                : "Could not connect to the store. Please retry.";
    String code = "";
    try {
      JSONObject error = Json.parse(text);
      code = error.optString("code", error.optString("error_code"));
      if ("invalid_credentials".equals(code)) message = "Incorrect email or password.";
      else if ("email_not_confirmed".equals(code))
        message = "Confirm your email before signing in.";
      else if ("P0001".equals(code)) message = error.optString("message", message);
      else if (error.has("reply")) message = error.optString("reply", message);
      else if (status == 400 || status == 422)
        message = error.optString("msg", error.optString("message", message));
      else if (status == 404)
        message = "Store setup is not complete. Follow the database setup guide.";
    } catch (Exception ignored) {
    }
    return new Failure(
        status,
        code,
        message.length() > 250 ? "The request failed. Please check your details." : message);
  }

  public static byte[] read(InputStream in, int limit) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] buf = new byte[8192];
    int n;
    while ((n = in.read(buf)) != -1) {
      if (out.size() + n > limit) throw new IOException("This file is too large.");
      out.write(buf, 0, n);
    }
    return out.toByteArray();
  }
}
