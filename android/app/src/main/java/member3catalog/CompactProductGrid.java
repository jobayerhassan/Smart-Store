package member3catalog;

import static member5core.Ui.*;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import member5core.ScreenHost;
import org.json.JSONObject;

/** Reflows complete cards within the measured window; never clips a third product offscreen. */
public final class CompactProductGrid extends LinearLayout {
  private final ScreenHost host;
  private final List<JSONObject> items = new ArrayList<>();
  private int drawnColumns;

  public CompactProductGrid(ScreenHost host, List<JSONObject> products, int limit) {
    super(host.activity());
    this.host = host;
    setOrientation(VERTICAL);
    int maximum = Math.max(0, limit);
    if (products != null) for (JSONObject product : products) {
      if (items.size() >= maximum) break;
      if (product != null) items.add(product);
    }
  }

  @Override protected void onMeasure(int widthSpec, int heightSpec) {
    int width = View.MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
    int columns = width > 0
        ? ProductCards.columnsForWidth(Math.round(width / getResources().getDisplayMetrics().density),
            getResources().getConfiguration().fontScale)
        : ProductCards.gridColumns(getContext());
    if (drawnColumns != columns) rebuild(columns);
    super.onMeasure(widthSpec, heightSpec);
  }

  private void rebuild(int columns) {
    drawnColumns = columns;
    removeAllViews();
    for (int start = 0; start < items.size(); start += columns) {
      LinearLayout row = row(getContext());
      row.setGravity(Gravity.TOP);
      for (int index = 0; index < columns; index++) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
        if (index > 0) lp.leftMargin = dp(getContext(), 8);
        if (start + index < items.size()) row.addView(ProductCards.compactCard(host, items.get(start + index)), lp);
        else {
          lp.height = 0;
          row.addView(new View(getContext()), lp);
        }
      }
      LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
      if (start > 0) rowParams.topMargin = dp(getContext(), 10);
      addView(row, rowParams);
    }
  }
}
