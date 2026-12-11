package member4shopping;
import java.time.LocalDate;
import java.util.*;
import java.nio.file.*;
import static member4shopping.PlannerEngine.*;
public class CatalogPlannerSmoke {
 static int checks;
 static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
 public static void main(String[] args)throws Exception{
  List<Product> products=new ArrayList<>();
  for(String l:Files.readAllLines(Path.of(args[0]))){String[] p=l.split("\t",-1);products.add(new Product(Long.parseLong(p[0]),p[1],p[2],p[3],cents(Double.parseDouble(p[4])),Integer.parseInt(p[5]),0));}
  check(products.size()>=600,"600+ independent catalog SKUs");
  check(products.stream().map(Product::id).distinct().count()==products.size(),"Unique IDs in demo catalog fixture");
  for(int storage=0;storage<3;storage++)for(boolean soap:new boolean[]{true,false})for(boolean dishBar:new boolean[]{true,false}){
   Result r=plan(new HouseholdPlanner(5,30,storage,true,true,true,true,true,soap,dishBar,true,true).generate(),products,List.of(),LocalDate.of(2026,12,11));
   List<String> missing=new ArrayList<>(); for(Coverage row:r.rows())if(row.shortage()>0.0001)missing.add(row.need().key()+":"+row.shortage());
   check(missing.isEmpty(),"Family 5x30 storage="+storage+" soap="+soap+" bar="+dishBar+" shortages="+missing);
  }
  for(String dish:List.of("kacchi biryani","chicken biryani","khichuri","egg fried rice","chicken roast","vegetable curry","egg & toast")){
   Result r=plan(new RecipePlanner(5,RecipePlanner.preset(dish)).generate(),products,List.of(),LocalDate.of(2026,12,11));
   List<String> missing=new ArrayList<>(); for(Coverage row:r.rows()){if(row.shortage()>0.0001)missing.add(row.need().key()+":"+row.shortage());System.out.println("  "+dish+" / "+row.need().key()+" -> "+row.lines().stream().map(x->x.product().name()).toList());}
   check(missing.isEmpty(),"Recipe "+dish+" for 5: no missing ingredients "+missing);
  }
  check(!matches("milk","Coconut Milk (200 ml)"),"Animal milk does not match coconut milk");
  check(!matches("cumin","Nigella Seeds (Kalo Jeera) (100 g)"),"Cumin does not match nigella");
  check(!matches("potato","Sweet Potato (500 g)"),"Regular potatoes do not match sweet potatoes");
  check(!matches("onion","Spring Onion (250 g)"),"Regular onions do not match spring onions");
  check(!matches("rice","Rice Baby Cereal (200 g)"),"Rice does not match cereal");
  System.out.println("TOTAL "+checks+" checks passed");
 }
}
