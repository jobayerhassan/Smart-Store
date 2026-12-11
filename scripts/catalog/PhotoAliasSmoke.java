import java.nio.file.*;
import java.util.*;
import member3catalog.ProductSearch;
public class PhotoAliasSmoke {
  static List<String[]> rows;
  static List<String[]> find(String q) {
    return rows.stream().filter(x->ProductSearch.score(q,x[0],x[1],x[2],x[3],x[4],x[5],x[6])>=0).toList();
  }
  static void check(String query,int expected) {
    var result=find(query);
    if(result.size()!=expected) throw new AssertionError(query+" expected="+expected+" actual="+result.size());
    System.out.println("PASS "+query+" -> "+result.size());
  }
  public static void main(String[] args) throws Exception {
    rows=Files.readAllLines(Path.of(args[0])).stream().map(x->x.split("\t",-1)).toList();
    for(String q:List.of("shampoo","sampo","sampoo","shampo","shampu","শ্যাম্পু"))check(q,9);
    for(String q:List.of("saban","soap","সাবান","sabun"))check(q,13);
    for(String q:List.of("hair oil","heair oil","চুলের তেল"))check(q,2);
    for(String q:List.of("facewash","fashwash","face wash","ফেসওয়াশ"))check(q,1);
    for(String q:List.of("vajline","vaseline","ভ্যাসলিন","petroleum jelly"))check(q,1);
    for(String q:List.of("tometo sos","tomato sos","tomato sauce","টমেটো সস","tomato ketchup"))check(q,1);
    for(String q:List.of("chips","chip","চিপস"))check(q,4);
    check("cream",5); check("egg",10);
    if(find("cream").stream().anyMatch(x->!Set.of("beauty","baby").contains(x[5]))) throw new AssertionError("food creams in cosmetics search");
    System.out.println("PASS no food creams in generic skin cream query");
  }
}
