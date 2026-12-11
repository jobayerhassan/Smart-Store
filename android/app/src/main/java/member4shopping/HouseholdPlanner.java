/* @author Member 4 - shopping and planning */
package member4shopping;
import java.util.*;
import static member4shopping.PlannerEngine.Need;

/** Consumption estimates, not a nutrition prescription or verified shelf-life. */
public final class HouseholdPlanner extends GroceryPlanner {
    private final int days, freshInterval, coldInterval;
    private final boolean food, animal, dairy, care, cleaning, soap, dishBar, baby, sanitary;
    public HouseholdPlanner(int people,int days,int storage,boolean food,boolean animal,boolean dairy,
        boolean care,boolean cleaning,boolean soap,boolean dishBar,boolean baby,boolean sanitary) {
        super(people);
        if(days<1 || days>60 || storage<0 || storage>2) throw new IllegalArgumentException("Use 1-60 days and select storage.");
        this.days=days; this.food=food;this.animal=animal;this.dairy=dairy;this.care=care;
        this.cleaning=cleaning;this.soap=soap;this.dishBar=dishBar;this.baby=baby;this.sanitary=sanitary;
        // Conservative shopping intervals, not guarantees about safety. Follow actual labels and cold chain.
        freshInterval=storage==0?2:storage==1?3:5;
        coldInterval=storage==0?1:storage==1?2:3;
    }
    private void staple(List<Need> r,String key,double rate,String unit) {r.add(new Need(key,rate*people*days,unit,0,days));}
    private void batches(List<Need> r,String key,double rate,String unit,int interval) {
        for(int day=0;day<days;day+=interval){int span=Math.min(interval,days-day);r.add(new Need(key,rate*people*span,unit,day,span));}
    }
    private void household(List<Need> r,String key,double perPerson,double perHome,String unit) {
        r.add(new Need(key,(perPerson*people+perHome)*days,unit,0,days));
    }
    @Override protected void populate(List<Need> r) {
        if(food){
            staple(r,"rice",220,"g");staple(r,"lentils",40,"g");staple(r,"oil",18,"ml");
            staple(r,"salt",3,"g");staple(r,"sugar",5,"g");staple(r,"turmeric",1,"g");
            staple(r,"chili powder",0.8,"g");staple(r,"cumin",0.7,"g");staple(r,"coriander powder",0.7,"g");
            batches(r,"potato",60,"g",7);batches(r,"onion",30,"g",7);
            batches(r,"garlic",4,"g",7);batches(r,"ginger",3,"g",7);
            batches(r,"tomato",40,"g",freshInterval);batches(r,"carrot",40,"g",freshInterval);
            batches(r,"leafy vegetables",50,"g",freshInterval);batches(r,"green chili",2,"g",freshInterval);
            batches(r,"banana",0.5,"pc",freshInterval);batches(r,"apple",60,"g",freshInterval);
        }
        if(animal){batches(r,"chicken",45,"g",coldInterval);batches(r,"fish",45,"g",coldInterval);batches(r,"egg",0.5,"pc",coldInterval);}
        if(dairy){batches(r,"milk",100,"ml",coldInterval);batches(r,"yogurt",25,"g",coldInterval);}
        if(care){household(r,"hand wash",4,4,"ml");household(r,soap?"soap":"body wash",soap?3:6,0,soap?"g":"ml");
            household(r,"shampoo",2,0,"ml");household(r,"toothpaste",1.5,0,"g");household(r,"toilet tissue",0.04,0.02,"pc");}
        if(cleaning){household(r,dishBar?"dishwashing bar":"dishwash liquid",2,5,dishBar?"g":"ml");
            household(r,"detergent",6,5,"g");household(r,"floor cleaner",0,10,"ml");household(r,"toilet cleaner",0,5,"ml");household(r,"garbage bag",0,1,"pc");}
        if(baby)r.add(new Need("diapers",5.0*days,"pc",0,days));
        if(sanitary)r.add(new Need("sanitary pads",Math.max(1,days/30.0*12),"pc",0,days));
    }
}
