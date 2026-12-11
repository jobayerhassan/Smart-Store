/*
 * @author Member 4
 */
package member4shopping;

import static member5core.Ui.*;

import android.text.InputType;
import android.widget.*;
import member5core.StoreActivity;
import java.util.*;

/** Recipe-to-Basket planner: scales recipe ingredients by household count and matches live catalog packs. */
public final class RecipeToBasket {
    private RecipeToBasket() {}

    private record RecipeDef(String name, PlannerScreen.Need[] needs) {}

    // Ingredients inside each recipe are ordered by most essential first
    private static final RecipeDef[] RECIPES = {
            new RecipeDef(
                    "Khichuri",
                    new PlannerScreen.Need[] {
                            new PlannerScreen.Need("rice", 125, "g"),
                            new PlannerScreen.Need("lentils", 50, "g"),
                            new PlannerScreen.Need("oil", 10, "ml"),
                            new PlannerScreen.Need("salt", 2, "g"),
                            new PlannerScreen.Need("onion", 25, "g"),
                            new PlannerScreen.Need("potato", 50, "g")
                    }),
            new RecipeDef(
                    "Egg Fried Rice",
                    new PlannerScreen.Need[] {
                            new PlannerScreen.Need("rice", 100, "g"),
                            new PlannerScreen.Need("egg", 1, "pc"),
                            new PlannerScreen.Need("oil", 10, "ml"),
                            new PlannerScreen.Need("salt", 2, "g"),
                            new PlannerScreen.Need("onion", 20, "g"),
                            new PlannerScreen.Need("carrot", 30, "g")
                    }),
            new RecipeDef(
                    "Chicken Roast",
                    new PlannerScreen.Need[] {
                            new PlannerScreen.Need("chicken", 250, "g"),
                            new PlannerScreen.Need("oil", 15, "ml"),
                            new PlannerScreen.Need("onion", 50, "g"),
                            new PlannerScreen.Need("spices", 5, "g"),
                            new PlannerScreen.Need("salt", 3, "g"),
                            new PlannerScreen.Need("garlic", 10, "g"),
                            new PlannerScreen.Need("ginger", 10, "g"),
                            new PlannerScreen.Need("yogurt", 30, "g")
                    }),
            new RecipeDef(
                    "Vegetable Curry",
                    new PlannerScreen.Need[] {
                            new PlannerScreen.Need("potato", 100, "g"),
                            new PlannerScreen.Need("oil", 10, "ml"),
                            new PlannerScreen.Need("salt", 2, "g"),
                            new PlannerScreen.Need("onion", 30, "g"),
                            new PlannerScreen.Need("tomato", 50, "g"),
                            new PlannerScreen.Need("carrot", 60, "g")
                    }),
            new RecipeDef(
                    "Egg & Toast",
                    new PlannerScreen.Need[] {
                            new PlannerScreen.Need("egg", 2, "pc"),
                            new PlannerScreen.Need("bread", 2, "pc"),
                            new PlannerScreen.Need("milk", 150, "ml")
                    })
    };

    public static void show(StoreActivity a) {
        LinearLayout f = card(a);
        String[] names = Arrays.stream(RECIPES).map(RecipeDef::name).toArray(String[]::new);
        Spinner recipe = select(f, "Recipe", names);
        EditText people = input(f, "People", "4");
        people.setInputType(InputType.TYPE_CLASS_NUMBER);
        EditText budget = input(f, "Budget in BDT (optional)", "");
        budget.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        add(f, text(a, "The plan uses current store packs, stock and prices.", 10, false, MUTED));
        a.showDialog(
                "Recipe to Basket",
                f,
                "Build plan",
                () -> {
                    String pStr = people.getText().toString().trim();
                    if (pStr.isEmpty()) throw new IllegalArgumentException("Enter number of people.");
                    int n = Integer.parseInt(pStr);
                    if (n < 1 || n > 20)
                        throw new IllegalArgumentException("People must be between 1 and 20.");

                    String bStr = budget.getText().toString().trim();
                    double limit = bStr.isEmpty() ? 0 : Double.parseDouble(bStr);
                    if (limit < 0 || !Double.isFinite(limit))
                        throw new IllegalArgumentException("Enter a valid budget.");

                    RecipeDef def = RECIPES[recipe.getSelectedItemPosition()];
                    List<PlannerScreen.Need> scaled = new ArrayList<>();
                    for (PlannerScreen.Need need : def.needs()) {
                        scaled.add(new PlannerScreen.Need(need.key(), Math.ceil(need.amount() * n), need.unit()));
                    }
                    a.dismissDialogs();
                    PlannerScreen.showIngredientPlan(a, def.name() + " for " + n + " people", scaled, limit);
                });
    }
}