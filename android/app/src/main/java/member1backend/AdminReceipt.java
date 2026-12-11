package member1backend;

import android.content.ClipData;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextUtils;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import member5core.StoreActivity;
import org.json.JSONArray;
import org.json.JSONObject;

/** Generates an order receipt only in response to an explicit admin share action. */
public final class AdminReceipt {
  private static final int PAGE_WIDTH = 595;
  private static final int PAGE_HEIGHT = 842;
  private static final int MARGIN = 40;
  private static final int TEXT_WIDTH = PAGE_WIDTH - MARGIN * 2;
  private static final int CONTENT_BOTTOM = 779;
  private static final int INK = 0xFF17241D;
  private static final int GREEN = 0xFF246347;
  private static final int MUTED = 0xFF59675F;
  private static final int LINE = 0xFFDDE5DF;

  private AdminReceipt() {}

  public static void share(StoreActivity a, JSONObject order) {
    if (!AdminUi.authorized(a)) {
      a.toast("Administrator access is required.");
      return;
    }
    if (order == null || order.optLong("id") <= 0) {
      a.toast("Open an existing order before creating its receipt.");
      return;
    }
    // Snapshot on the UI thread: a later account/catalog refresh cannot change this receipt halfway.
    JSONObject orderCopy = Json.parse(order.toString());
    JSONObject settings = Json.parse(Json.object(a.data(), "settings").toString());
    a.task("Preparing order receipt…", () -> create(a.getCacheDir(), settings, orderCopy), file -> {
      try {
        Uri uri = FileProvider.getUriForFile(a, a.getPackageName() + ".fileprovider", file);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/pdf");
        send.putExtra(Intent.EXTRA_STREAM, uri);
        send.putExtra(Intent.EXTRA_SUBJECT, "Order receipt #" + orderCopy.optLong("id"));
        send.setClipData(ClipData.newRawUri("Order receipt", uri));
        send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.startActivity(Intent.createChooser(send, "Save or share order receipt"));
      } catch (Exception unavailable) {
        a.toast("Could not open receipt sharing. Please try again.");
      }
    }, error -> a.toast("Could not create the order receipt. Check storage and try again."));
  }

  private static File create(File cache, JSONObject settings, JSONObject order) throws IOException {
    File directory = new File(cache, "admin-reports");
    if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Receipt folder unavailable.");
    File file = File.createTempFile("SmartStore-Order-" + order.optLong("id") + "-", ".pdf", directory);
    PdfDocument document = new PdfDocument();
    String shop = value(settings, "shop_name");
    if (shop.isEmpty()) shop = "Store name not configured";
    ReceiptWriter writer = new ReceiptWriter(document, shop, order.optLong("id"));
    boolean written = false;
    try {
      writer.paragraph(shop, 21, true, GREEN, 7);
      String contact = shopContact(settings);
      if (!contact.isEmpty()) writer.paragraph(contact, 10, false, MUTED, 9);
      writer.paragraph("Order receipt", 18, true, INK, 9);
      writer.paragraph("Order #" + order.optLong("id") + "  ·  "
          + value(order, "status").replace('_', ' '), 12, true, INK, 6);
      String placed = value(order, "created_at");
      writer.paragraph("Order date: " + (placed.isEmpty() ? "Not recorded" : AdminUi.date(placed)),
          10, false, MUTED, 4);
      String delivered = value(order, "delivered_at");
      if (!delivered.isEmpty()) writer.paragraph("Delivered: " + AdminUi.date(delivered), 10, false, MUTED, 4);
      else if ("DELIVERED".equals(value(order, "status")))
        writer.paragraph("Delivery date was not recorded for this order.", 10, false, MUTED, 4);
      writer.paragraph("Generated: " + ZonedDateTime.now(AdminUi.STORE_ZONE)
          .format(DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm", Locale.US)) + " (Asia/Dhaka)",
          9, false, MUTED, 10);

      writer.heading("Customer & delivery");
      String customer = value(order, "customer");
      if (!customer.isEmpty()) writer.paragraph(customer, 11, true, INK, 4);
      String customerPhone = value(order, "phone");
      if (!customerPhone.isEmpty()) writer.paragraph("Customer phone: " + customerPhone, 10, false, INK, 4);
      String address = deliveryAddress(Json.object(order, "address"));
      writer.paragraph(address.isEmpty() ? "No delivery address recorded." : address, 10, false, INK, 10);

      writer.heading("Order items");
      JSONArray items = Json.array(order, "items");
      if (items.length() == 0) writer.paragraph("No item details recorded.", 11, false, MUTED, 10);
      for (int i = 0; i < items.length(); i++) {
        JSONObject item = items.optJSONObject(i);
        if (item == null) continue;
        String name = value(item, "name");
        if (name.isEmpty()) name = "Product #" + value(item, "product_id");
        String unit = value(item, "unit");
        String quantity = value(item, "quantity");
        String description = (quantity.isEmpty() ? "Quantity not recorded" : quantity + " pack(s)")
            + (unit.isEmpty() ? "" : " · " + unit)
            + "\nUnit price " + amount(item, "price") + "  ·  Line total " + lineTotal(item);
        if (item.optInt("returned_quantity") > 0)
          description += "\nReturned quantity: " + item.optInt("returned_quantity") + " pack(s)";
        writer.ensureSpace(writer.height(name, 11, true) + writer.height(description, 10, false) + 20);
        writer.paragraph((i + 1) + ". " + name, 11, true, INK, 4);
        writer.paragraph(description, 10, false, MUTED, 9);
        writer.rule();
      }

      writer.heading("Amounts (BDT)");
      writer.paragraph("Original order total: " + amount(order, "total"), 14, true, INK, 6);
      writer.paragraph("Recorded payments: " + amount(order, "paid_total"), 11, false, INK, 5);
      writer.paragraph("Recorded refunds: " + amount(order, "refunded_total"), 11, false, INK, 5);
      writer.paragraph("Recorded balance due: " + amount(order, "balance_due"), 12, true, INK, 6);
      BigDecimal refundDue = decimal(order, "refund_due");
      if (refundDue != null && refundDue.signum() > 0)
        writer.paragraph("Refund still owed: " + format(refundDue), 12, true, INK, 6);

      ledger(writer, "Recorded payment history", Json.array(order, "payments"), false);
      ledger(writer, "Recorded refund history", Json.array(order, "refunds"), true);
      writer.heading("Receipt notes");
      writer.paragraph("Amounts and order details reflect the store records available when this receipt was generated. "
          + "Payment entries are manually recorded bookkeeping; this document is not payment-gateway confirmation or a tax invoice.",
          9, false, MUTED, 5);
      writer.finish();
      try (FileOutputStream output = new FileOutputStream(file)) {
        document.writeTo(output);
        output.flush();
      }
      written = true;
      return file;
    } finally {
      try { writer.finish(); }
      finally {
        document.close();
        if (!written) file.delete();
      }
    }
  }

  private static void ledger(ReceiptWriter writer, String heading, JSONArray entries, boolean refund) {
    if (entries.length() == 0) return;
    writer.heading(heading);
    for (int i = 0; i < entries.length(); i++) {
      JSONObject entry = entries.optJSONObject(i);
      if (entry == null) continue;
      String method = value(entry, "method");
      String text = amount(entry, "amount") + (method.isEmpty() ? "" : " · " + method)
          + "\n" + AdminUi.date(value(entry, "created_at"));
      String reference = value(entry, "reference");
      if (!reference.isEmpty()) text += "\nReference: " + reference;
      if (refund && !value(entry, "reason").isEmpty()) text += "\nReason: " + value(entry, "reason");
      writer.paragraph(text, 10, false, INK, 10);
    }
    // Query responses may cap transaction detail, while the supplied totals cover all records.
    if (entries.length() >= 100)
      writer.paragraph("Latest 100 entries shown. Recorded totals above include the complete ledger.", 9, false, MUTED, 8);
  }

  private static String shopContact(JSONObject settings) {
    StringBuilder result = new StringBuilder();
    append(result, "", value(settings, "address"));
    append(result, "Phone: ", value(settings, "support_phone"));
    append(result, "Email: ", value(settings, "support_email"));
    return result.toString();
  }

  private static String deliveryAddress(JSONObject address) {
    StringBuilder result = new StringBuilder();
    append(result, "Recipient: ", value(address, "name"));
    append(result, "Phone: ", value(address, "phone"));
    append(result, "", value(address, "address"));
    append(result, "Area: ", value(address, "area"));
    append(result, "District: ", value(address, "district"));
    append(result, "Floor: ", value(address, "floor"));
    append(result, "Apartment: ", value(address, "apartment"));
    return result.toString();
  }

  private static void append(StringBuilder text, String label, String value) {
    if (value.isEmpty()) return;
    if (text.length() > 0) text.append('\n');
    text.append(label).append(value);
  }

  private static String value(JSONObject object, String key) {
    return object == null || object.isNull(key) ? "" : object.optString(key, "").trim();
  }

  private static BigDecimal decimal(JSONObject object, String key) {
    try {
      String raw = value(object, key);
      return raw.isEmpty() ? null : new BigDecimal(raw);
    } catch (NumberFormatException invalid) { return null; }
  }

  private static String format(BigDecimal amount) {
    return "BDT " + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(amount);
  }

  private static String amount(JSONObject object, String key) {
    BigDecimal value = decimal(object, key);
    return value == null ? "Not recorded" : format(value);
  }

  private static String lineTotal(JSONObject item) {
    BigDecimal quantity = decimal(item, "quantity"), price = decimal(item, "price");
    return quantity == null || price == null ? "Not recorded" : format(quantity.multiply(price));
  }

  /** A4 pages use PDF points; text is wrapped and can continue on the next page. */
  private static final class ReceiptWriter {
    private final PdfDocument document;
    private final String shop;
    private final long orderId;
    private PdfDocument.Page page;
    private Canvas canvas;
    private float y;
    private int number;

    ReceiptWriter(PdfDocument document, String shop, long orderId) {
      this.document = document;
      this.shop = shop;
      this.orderId = orderId;
      beginPage();
    }

    private TextPaint paint(float size, boolean bold, int color) {
      TextPaint result = new TextPaint(Paint.ANTI_ALIAS_FLAG);
      result.setColor(color);
      result.setTextSize(size);
      result.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
      return result;
    }

    private StaticLayout layout(String text, float size, boolean bold, int color) {
      String content = text == null ? "" : text;
      return StaticLayout.Builder.obtain(content, 0, content.length(), paint(size, bold, color), TEXT_WIDTH)
          .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false).setLineSpacing(2f, 1f)
          .setBreakStrategy(Layout.BREAK_STRATEGY_HIGH_QUALITY).build();
    }

    int height(String text, float size, boolean bold) {
      return layout(text, size, bold, INK).getHeight();
    }

    void ensureSpace(float needed) {
      if (needed <= CONTENT_BOTTOM - MARGIN && y + needed > CONTENT_BOTTOM) nextPage();
    }

    void paragraph(String text, float size, boolean bold, int color, float after) {
      if (text == null || text.isEmpty()) return;
      StaticLayout layout = layout(text, size, bold, color);
      int line = 0;
      while (line < layout.getLineCount()) {
        int firstTop = layout.getLineTop(line);
        int firstHeight = layout.getLineBottom(line) - firstTop;
        if (y + firstHeight > CONTENT_BOTTOM) nextPage();
        int last = line;
        while (last + 1 < layout.getLineCount()
            && layout.getLineBottom(last + 1) - firstTop <= CONTENT_BOTTOM - y) last++;
        int visibleHeight = layout.getLineBottom(last) - firstTop;
        canvas.save();
        canvas.clipRect(MARGIN, y, MARGIN + TEXT_WIDTH, y + visibleHeight);
        canvas.translate(MARGIN, y - firstTop);
        layout.draw(canvas);
        canvas.restore();
        y += visibleHeight;
        line = last + 1;
        if (line < layout.getLineCount()) nextPage();
      }
      y += after;
    }

    void heading(String text) {
      ensureSpace(52);
      y += 7;
      paragraph(text, 12, true, GREEN, 7);
    }

    void rule() {
      ensureSpace(9);
      Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
      paint.setColor(LINE);
      paint.setStrokeWidth(0.6f);
      canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint);
      y += 9;
    }

    private void beginPage() {
      number++;
      page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create());
      canvas = page.getCanvas();
      canvas.drawColor(Color.WHITE);
      y = MARGIN;
      if (number > 1) {
        paragraph("Order receipt #" + orderId + " · Continued", 11, true, GREEN, 6);
        rule();
      }
    }

    private void nextPage() {
      finish();
      beginPage();
    }

    void finish() {
      if (page == null) return;
      TextPaint footer = paint(8, false, MUTED);
      String label = TextUtils.ellipsize(shop.replaceAll("\\s+", " ") + " · Order #" + orderId,
          footer, TEXT_WIDTH - 65, TextUtils.TruncateAt.END).toString();
      canvas.drawText(label, MARGIN, PAGE_HEIGHT - 27, footer);
      String pageNumber = "Page " + number;
      canvas.drawText(pageNumber, PAGE_WIDTH - MARGIN - footer.measureText(pageNumber), PAGE_HEIGHT - 27, footer);
      document.finishPage(page);
      page = null;
      canvas = null;
    }
  }
}
