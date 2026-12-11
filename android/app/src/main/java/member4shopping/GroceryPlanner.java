/* @author Member 4 - shopping and planning */
package member4shopping;

import java.util.*;
import static member4shopping.PlannerEngine.Need;

/** Template for deterministic, editable grocery requirements. */
public abstract class GroceryPlanner {
    protected final int people;
    protected GroceryPlanner(int people) {
        if(people<1 || people>20) throw new IllegalArgumentException("Use 1-20 people.");
        this.people=people;
    }
    public final List<Need> generate() {
        List<Need> result=new ArrayList<>();
        populate(result);
        if(result.isEmpty()) throw new IllegalArgumentException("Select at least one grocery group.");
        return result;
    }
    protected abstract void populate(List<Need> result);
}
