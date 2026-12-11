/* @author Member 4 - shopping and planning */
package member4shopping;
import java.util.*;
import static member4shopping.PlannerEngine.Need;

/** Offline recipes are per-serving estimates; custom dishes use validated AI or manual entries. */
public final class RecipePlanner extends GroceryPlanner {
    private final List<Need> perServing;
    public RecipePlanner(int people,List<Need> perServing){super(people);this.perServing=new ArrayList<>(perServing);}
    @Override protected void populate(List<Need> out){for(Need n:perServing)out.add(new Need(n.key(),n.amount()*people,n.unit()));}
    private static Need n(String key,double qty,String unit){return new Need(key,qty,unit);}
    public static List<Need> preset(String dish){
        String d=dish.trim().toLowerCase(Locale.ROOT).replaceAll(" +"," ");
        if(Arrays.asList("kacchi","kachi","kacchi biryani","kacchi biriyani","kachi biryani","কাচ্চি","কাচ্চি বিরিয়ানি","কাচ্চি বিরিয়ানি").contains(d))return Arrays.asList(n("aromatic rice",120,"g"),n("mutton",220,"g"),n("potato",100,"g"),n("onion",45,"g"),n("yogurt",50,"g"),n("ghee",15,"g"),n("oil",12,"ml"),n("ginger",8,"g"),n("garlic",8,"g"),n("biryani masala",6,"g"),n("salt",3,"g"),n("milk",25,"ml"));
        if(d.equals("chicken biryani")||d.equals("chicken biriyani"))return Arrays.asList(n("aromatic rice",120,"g"),n("chicken",200,"g"),n("onion",45,"g"),n("yogurt",30,"g"),n("oil",15,"ml"),n("ghee",8,"g"),n("ginger",5,"g"),n("garlic",5,"g"),n("biryani masala",5,"g"),n("salt",3,"g"));
        if(d.equals("khichuri")||d.equals("খিচুড়ি"))return Arrays.asList(n("rice",100,"g"),n("lentils",50,"g"),n("potato",50,"g"),n("onion",25,"g"),n("oil",10,"ml"),n("salt",2,"g"),n("turmeric",1,"g"),n("ginger",3,"g"));
        if(d.equals("egg fried rice"))return Arrays.asList(n("rice",100,"g"),n("egg",1,"pc"),n("carrot",30,"g"),n("onion",20,"g"),n("oil",10,"ml"),n("salt",2,"g"));
        if(d.equals("chicken roast"))return Arrays.asList(n("chicken",250,"g"),n("onion",50,"g"),n("garlic",10,"g"),n("ginger",10,"g"),n("yogurt",30,"g"),n("oil",15,"ml"),n("salt",3,"g"),n("garam masala",4,"g"));
        if(d.equals("vegetable curry"))return Arrays.asList(n("potato",100,"g"),n("carrot",60,"g"),n("tomato",50,"g"),n("onion",30,"g"),n("oil",10,"ml"),n("salt",2,"g"),n("turmeric",1,"g"));
        if(d.equals("egg & toast"))return Arrays.asList(n("egg",2,"pc"),n("bread",60,"g"),n("milk",150,"ml"));
        return Collections.emptyList();
    }
}
