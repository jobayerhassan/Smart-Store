/* @author Member 4 */
package member4shopping;
import member5core.StoreActivity;
/** Legacy entry point delegates to the single shared planner implementation. */
public final class RecipeToBasket {
    private RecipeToBasket() {}
    public static void show(StoreActivity a) { PlannerScreen.recipeDialog(a); }
}
