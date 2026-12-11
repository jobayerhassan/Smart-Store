package member2account;
import java.util.*;
import java.nio.file.*;
import member1backend.Json;
import member3catalog.*;
import org.json.*;
public class CatalogEcoSmoke {
 static void check(boolean b){if(!b) throw new AssertionError();}
 public static void main(String[] args)throws Exception {
  JSONObject raw=Json.parse(Files.readString(Path.of("assets/catalog.json")));
  JSONObject state=Json.parse(raw.toString());DemoStore.prepareCatalog(state);
  List<JSONObject> products=HomeContent.activeProducts(state);
  System.out.println(products.size()+" showcase items");
  for(String pair:"ada:ginger|rotun:garlic|roshun:garlic|oiaj:onion|peyaj:onion|morij:chili|morich:chili|masrum cen:canned|mushroom can:canned|basmoti chal 50kg:basmati rice (50 kg)|minicate 50 kg:miniket rice (50 kg)|মিনিকেট চাল ৫০ কেজি:miniket rice (50 kg)|sos:sauce|acher:pickle|mosla:masala|dim:egg|rosun:garlic|green chili:green chili|garlic:garlic|onion:onion|আদা:ginger|পেঁয়াজ:onion|রসুন:garlic|মরিচ:chili".split("[|]")){
   String[] x=pair.split(":");int hits=0;boolean ok=false;
   for(JSONObject p:products){
    int score=ProductSearch.score(x[0],p.optString("name"),p.optString("product_name"),p.optString("nameBn"),p.optString("brand"),p.optString("unit"),p.optString("category"),p.optString("subcategory"));
    if(score>=0){hits++;if(p.optString("name").toLowerCase(Locale.ROOT).contains(x[1]))ok=true;}
   }
   System.out.println(x[0]+" "+hits+" "+ok);check(ok);
  }
  JSONArray rows=new JSONArray();rows.put(Json.obj("name","Eggs","id",1,"price",100,"stock",2));rows.put(Json.obj("name","Eggs","id",2,"price",120,"stock",4,"sample_stock",true));rows.put(Json.obj("name","Eggs","id",3,"price",100,"stock",4,"sample_price",true));
  check(HomeContent.activeProducts(Json.obj("products",rows)).size()==1);
  ShowcaseEco.restore(state,new JSONObject()); check(ShowcaseEco.balance(state)==100);
  for(ShowcaseEco.Kind k:ShowcaseEco.Kind.values()){
   int before=ShowcaseEco.balance(state);
   try{ShowcaseEco.change(state,k.name(),true);throw new AssertionError();}catch(IllegalArgumentException ok){}
   ShowcaseEco.change(state,k.name(),false);check(ShowcaseEco.balance(state)==before);
   ShowcaseEco.change(state,k.name(),true);check(ShowcaseEco.balance(state)==before+k.deposit);
   try{ShowcaseEco.change(state,k.name(),true);throw new AssertionError();}catch(IllegalArgumentException ok){}
  }
  JSONObject again=new JSONObject();ShowcaseEco.restore(again,state);check(ShowcaseEco.balance(again)==155);
  System.out.println("PASS review and Eco");
 }
}
