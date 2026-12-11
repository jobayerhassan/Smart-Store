import java.nio.file.*;
import java.util.*;
import member3catalog.ProductSearch;
public class SmartSearchSmoke {
 static void ck(boolean pass,String name){if(!pass)throw new AssertionError(name);System.out.println("PASS " + name);}
 static List<String[]> rows;
 static int score(String q,String[] x){return ProductSearch.score(q,x[0],x[1],x[2],x[3],x[4],x[5],x[6]);}
 static List<String[]> find(String q){return rows.stream().filter(r->score(q,r)>=0).toList();}
 public static void main(String[] args)throws Exception{
 rows=Files.readAllLines(Path.of(args[0])).stream().map(x->x.split("\t",-1)).toList();
 ck(rows.size()==1132,"catalog input = 1132");
 List<String[]> eggs=find("egg");
 System.out.println("EGG RESULTS:");eggs.forEach(r->System.out.println(r[0]+" | "+r[4]));
 ck(eggs.size()==10,"egg returns 10 edible egg SKUs only");
 ck(eggs.stream().allMatch(r->r[6].equals("food-dairy-eggs")&&r[0].toLowerCase().matches(".*\\beggs?\\b.*")),"no leggings, milk, eggplant or storage boxes");
 ck(find("eggs").size()==eggs.size(),"plural eggs");
 ck(find("ডিম").size()==eggs.size(),"Bangla egg alias");
 ck(find("brown eggs 12 pcs").size()==1,"exact 12 piece brown egg pack");
 ck(find("egg box").stream().anyMatch(r->r[0].contains("Egg Storage Box")),"explicit egg box search");
 ck(find("eggplant").stream().allMatch(r->r[0].contains("Eggplant"))&&!find("eggplant").isEmpty(),"eggplant separate");
 ck(!find("handwash").isEmpty()&&find("handwash").size()==find("hand wash").size(),"hand wash alias");
 ck(find("vim dishwash").size()>=3,"Vim dishwash alias");
 ck(find("milk").stream().allMatch(r->r[6].equals("food-dairy-eggs")),"milk excludes bath soap/coconut milk/chocolate");
 ck(find("rice").stream().allMatch(r->r[6].equals("food-rice-pulses")),"rice excludes storage and unrelated departments");
 ck(find("fish").stream().noneMatch(r->r[5].equals("pets")),"fish excludes pet food");
 ck(find("chicken").stream().noneMatch(r->r[5].equals("pets")),"chicken excludes pet food");
 ck(find("rice container").size()>0,"explicit rice container search");
 ck(find("nonsensexyz").isEmpty(),"no-result search");
 ck(find("!!!").isEmpty(),"punctuation does not show the whole catalog");
 ck(find("egg").size()==10,"search recovers after no results");
 ck(ProductSearch.familyKey("Brown Farm Eggs (6 pcs)","Brown Farm Eggs","Farm","food","food-dairy-eggs","6 pcs").equals(ProductSearch.familyKey("Brown Farm Eggs (12 pcs)","Brown Farm Eggs","Farm","food","food-dairy-eggs","12 pcs")),"SKU family mapping");
 ck(find("").size()==1132,"empty search preserves full catalog");
 }
}
