/* @author Member 4 */
package member4shopping;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;
import member1backend.Json;
import org.json.*;
import static member4shopping.PlannerEngine.Need;

/** A named list stores intended quantities and shopping dates, not stale SKU prices. */
final class PlannerDraft {
    final String id,title;
    final LocalDate anchor;
    final long budget;
    final List<Need> needs;
    PlannerDraft(String id,String title,LocalDate anchor,long budget,List<Need> needs){
        this.id=id;this.title=title.trim();this.anchor=anchor;this.budget=budget;
        if(this.title.isEmpty()||this.title.length()>100||budget<0||budget>100000000000L||needs.isEmpty()||needs.size()>800)
            throw new IllegalArgumentException("Enter a list name and 1-800 valid requirements.");
        this.needs=Collections.unmodifiableList(new ArrayList<>(needs));
    }
    PlannerDraft(String title,long budget,List<Need> needs){this("",title,LocalDate.now(),budget,needs);}
    PlannerDraft renamed(String id,String title){return new PlannerDraft(id,title,anchor,budget,needs);}
    PlannerDraft changed(List<Need> n,long budget){return new PlannerDraft(id,title,anchor,budget,n);}
    PlannerDraft current(){
        LocalDate now=LocalDate.now();if(anchor.equals(now))return this;
        List<Need> out=new ArrayList<>();
        for(Need n:needs){long delta=ChronoUnit.DAYS.between(now,anchor.plusDays(n.day()));
            if(delta>60)throw new IllegalArgumentException("This list is scheduled too far in the future.");
            out.add(new Need(n.key(),n.amount(),n.unit(),(int)Math.max(0,delta),n.span()));}
        return new PlannerDraft(id,title,now,budget,out);
    }
    JSONObject json(){
        JSONArray a=new JSONArray();for(Need n:needs)a.put(Json.obj("name",n.key(),"amount",n.amount(),"unit",n.unit(),"day",n.day(),"span",n.span()));
        return Json.obj("title",title,"anchor",anchor.toString(),"budget_cents",budget,"needs",a);
    }
    static PlannerDraft parse(String id,JSONObject obj){
        List<Need> needs=new ArrayList<>();JSONArray a=obj.optJSONArray("needs");
        if(a==null||a.length()>800)throw new IllegalArgumentException("Invalid saved list.");
        for(int i=0;i<a.length();i++){JSONObject n=a.optJSONObject(i);if(n==null)throw new IllegalArgumentException("Invalid saved requirement.");
            needs.add(new Need(n.optString("name"),n.optDouble("amount",Double.NaN),n.optString("unit"),n.optInt("day",-1),n.optInt("span",-1)));}
        return new PlannerDraft(id,obj.optString("title"),LocalDate.parse(obj.optString("anchor")),obj.optLong("budget_cents",-1),needs);
    }
}
