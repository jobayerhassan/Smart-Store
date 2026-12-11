package member4shopping;
import java.time.LocalDate;
import java.util.*;
import static member4shopping.PlannerEngine.*;
public class PlannerSmoke {
  static int count;
  static void check(boolean b,String message){if(!b)throw new AssertionError(message);count++;System.out.println("PASS "+message);}
  static boolean eq(double a,double b){return Math.abs(a-b)<1e-6;}
  static Product p(long id,String name,String category,String unit,double price,int stock,int cart){return new Product(id,name,category,unit,cents(price),stock,cart);}
  public static void main(String[] args){
    LocalDate today=LocalDate.of(2026,12,11);
    List<Product> products=Arrays.asList(p(1,"Miniket Rice","food","5 kg",390,10,0),p(2,"Rice Bran Cooking Oil","spices_oil","1 L",200,10,0),p(3,"Chira Puffed Rice","food","500 g",45,20,0),p(4,"Rice","food","1 kg",85,3,1),p(5,"Farm Eggs","food","12 pcs",145,10,0),p(6,"Fresh Milk","food","1 L",95,10,0),p(7,"Fresh Milk","food","500 ml",55,10,0),p(8,"Dog Food Chicken","pets","1 kg",120,10,0),p(9,"Chicken Breast","fish_meat","500 g",150,1,0),p(10,"Hand Wash","beauty","250 ml",110,20,0),p(11,"Vim Dishwashing Bar","cleaning","300 g",45,20,0));
    check(eq(packAmount("0.5 kg","g"),500)&&eq(packAmount("1 L","ml"),1000)&&eq(packAmount("2 x 250 ml","ml"),500)&&eq(packAmount("2 dozen","pc"),24),"compatible units and multipacks");
    check(packAmount("1 L","g")==0&&packAmount("pack","pc")==0,"incompatible or unknown units are rejected");
    check(!matches("rice","Rice Bran Cooking Oil")&&!matches("rice","Chira Puffed Rice")&&!matches("milk","Milk Chocolate Bar"),"avoid misleading ingredient matches");
    Result r=plan(Arrays.asList(new Need("rice",3,"kg")),products,Arrays.asList(new Pantry("rice",1000,"g","")),today);
    check(eq(r.rows().get(0).pantry(),1000)&&r.rows().get(0).lines().get(0).product().id()==4&&r.rows().get(0).lines().get(0).packs()==2&&r.nowCents()==17000,"pantry deduction and pack cost with existing cart limit");
    r=plan(Arrays.asList(new Need("chicken",1500,"g")),products,Collections.emptyList(),today);
    check(eq(r.rows().get(0).shortage(),1000)&&r.rows().get(0).lines().size()==1&&r.rows().get(0).lines().get(0).product().id()==9,"partial stock explicitly reported; pet food excluded");
    r=plan(Arrays.asList(new Need("rice",2,"kg",0,7),new Need("rice",1,"kg",7,7)),products,Arrays.asList(new Pantry("rice",2500,"g","")),today);
    check(eq(r.rows().get(0).pantry(),2000)&&eq(r.rows().get(1).pantry(),500),"pantry quantity cannot be reused across batches");
    r=plan(Arrays.asList(new Need("milk",500,"ml",0,2),new Need("milk",500,"ml",2,2)),products,Arrays.asList(new Pantry("milk",1000,"ml",today.plusDays(1).toString())),today);
    check(eq(r.rows().get(0).pantry(),500)&&eq(r.rows().get(1).pantry(),0)&&r.laterCents()==5500,"expiry-aware future batches and smaller fresh pack");
    r=plan(Arrays.asList(new Need("milk",250,"ml")),products,Arrays.asList(new Pantry("milk",1000,"ml",today.minusDays(1).toString())),today);
    check(eq(r.rows().get(0).pantry(),0)&&r.rows().get(0).lines().get(0).product().id()==7,"past-date pantry excluded; avoid large fresh pack");
    r=plan(Arrays.asList(new Need("egg",6,"pc"),new Need("egg",7,"pc")),Arrays.asList(p(5,"Farm Eggs","food","12 pcs",145,1,0)),Collections.emptyList(),today);
    check(r.rows().size()==1&&r.rows().get(0).lines().get(0).packs()==1&&eq(r.rows().get(0).shortage(),1),"duplicate same-day requirements combined before rounding and stock allocation");
    List<Need> h=new HouseholdPlanner(5,30,1,true,true,true,true,true,true,true,false,false).generate();
    check(h.stream().anyMatch(n->n.key().equals("hand wash"))&&h.stream().anyMatch(n->n.key().equals("soap"))&&h.stream().anyMatch(n->n.key().equals("dishwashing bar"))&&h.stream().anyMatch(n->n.key().equals("detergent")),"household and hygiene essentials included");
    check(h.stream().anyMatch(n->n.day()>0&&n.key().equals("milk"))&&h.stream().filter(n->n.key().equals("rice")).count()==1,"fresh purchases split; rice purchased once");
    List<Need> noFridge=new HouseholdPlanner(5,7,0,false,true,true,false,false,false,false,false,false).generate();
    List<Need> fridge=new HouseholdPlanner(5,7,2,false,true,true,false,false,false,false,false,false).generate();
    check(noFridge.stream().filter(n->n.key().equals("milk")).count()==7&&fridge.stream().filter(n->n.key().equals("milk")).count()==3,"storage preference changes batch frequency");
    check(new HouseholdPlanner(20,60,0,true,true,true,true,true,true,true,true,true).generate().size()<=800,"maximum household input fits saved-list limit");
    List<Need> kacchi=new RecipePlanner(5,RecipePlanner.preset("Kacchi Biryani")).generate();
    check(kacchi.stream().anyMatch(n->n.key().equals("mutton")&&eq(n.amount(),1100))&&kacchi.stream().anyMatch(n->n.key().equals("aromatic rice")&&eq(n.amount(),600)),"five-person Kacchi serving scaling");
    check(RecipePlanner.preset("unlisted dish").isEmpty(),"unlisted dishes use AI or manual rather than invented preset");
    check(cents(19.99)==1999&&cents(0.1+0.2)==30,"money rounded to paisa");
    try{new Need("rice",Double.NaN,"g");throw new AssertionError("invalid amount accepted");}catch(IllegalArgumentException ok){check(true,"invalid amount rejected");}
    r=plan(Arrays.asList(new Need("hand wash",250,"ml"),new Need("dishwashing bar",250,"g")),products,Collections.emptyList(),today);
    check(r.rows().get(0).lines().get(0).product().id()==10&&r.rows().get(1).lines().get(0).product().id()==11,"non-food products match compatible household catalog items");
    List<Product> packs=Arrays.asList(p(50,"Onion (500 g)","food","pack",65,4,0),p(51,"Red Onion","food","kg",55,2,0));
    List<Need> onion=Arrays.asList(new Need("onion",450,"g"));
    check(plan(onion,packs,Collections.emptyList(),today).nowCents()==6500,"explicit pack size in SKU title");
    check(plan(onion,packs,Collections.emptyList(),today,true).nowCents()==5500,"budget mode favors cheaper available pack");
    check(!matches("salt","Salt Chips")&&!matches("onion","Spring Onion"),"exclude misleading snack and produce names");
    check(plan(onion,Collections.emptyList(),Collections.emptyList(),today).rows().get(0).shortage()==450,"no stock leaves the full requirement uncovered");
    System.out.println("TOTAL "+count+" checks passed");
  }
}
