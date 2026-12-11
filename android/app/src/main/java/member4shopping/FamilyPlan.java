/*
 * @author Member 4
 */
package member4shopping;

import static member5core.Ui.*;

import android.text.InputType;
import android.widget.*;
import member5core.StoreActivity;
import java.util.*;

/** Family Essentials planner: prioritizes core staple groceries by family size, days, and budget. */
public final class FamilyPlan {
    private FamilyPlan() {}

    public static void show(StoreActivity a) {
        LinearLayout f = card(a);
        EditText people = input(f, "Family size", "4");
        people.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText days = input(f, "Number of days", "30");
        days.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText budget = input(f, "Budget in BDT", "8000");
        budget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(
                f,
                text(
                        a,
                        "Prioritizes daily essentials (rice, oil, dal, salt, potato, onion, egg, milk) within your budget.",
                        10,
                        false,
                        MUTED));
        a.showDialog(
                "Family Essentials",
                f,
                "Build plan",
                () -> {
                    String pStr = people.getText().toString().trim();
                    String dStr = days.getText().toString().trim();
                    String bStr = budget.getText().toString().trim();
                    if (pStr.isEmpty() || dStr.isEmpty() || bStr.isEmpty()) {
                        throw new IllegalArgumentException("Please fill in family size, days, and budget.");
                    }

                    int family = Integer.parseInt(pStr);
                    int d = Integer.parseInt(dStr);
                    double limit = Double.parseDouble(bStr);
                    if (family < 1 || family > 20 || d < 1 || d > 60 || limit <= 0 || !Double.isFinite(limit)) {
                        throw new IllegalArgumentException(
                                "Use 1–20 people, 1–60 days and a positive budget.");
                    }

                    double scale = family * d;
                    // Ordered strictly by most essential staples first
                    List<PlannerScreen.Need> needs =
                            Arrays.asList(
                                    new PlannerScreen.Need("rice", 250 * scale, "g"),     // #1 Core staple
                                    new PlannerScreen.Need("oil", 20 * scale, "ml"),      // #2 Cooking oil
                                    new PlannerScreen.Need("lentils", 45 * scale, "g"),   // #3 Dal / protein
                                    new PlannerScreen.Need("salt", 5 * scale, "g"),       // #4 Salt
                                    new PlannerScreen.Need("potato", 80 * scale, "g"),    // #5 Daily veg
                                    new PlannerScreen.Need("onion", 35 * scale, "g"),     // #6 Cooking base
                                    new PlannerScreen.Need("egg", 0.75 * scale, "pc"),    // #7 Protein
                                    new PlannerScreen.Need("milk", 80 * scale, "ml"));    // #8 Dairy

                    a.dismissDialogs();
                    PlannerScreen.showIngredientPlan(
                            a, "Family staples · " + family + " people / " + d + " days", needs, limit);
                });
    }
}