package member5core;

import bd.edu.smartstore.R;
import java.util.*;
import java.util.regex.Pattern;
import org.json.JSONObject;

/** Offline illustrations of product types. Pack details always come from the catalog. */
public final class ProductArt {
  private ProductArt() {}
  private static final Map<String,Integer> TYPES=new HashMap<>();
  private static final Pattern PACK=Pattern.compile(" *\\([0-9][^)]*\\)$");
  private static void use(int resource,String names){
    for(String name:names.split("[|]")) TYPES.put(name,resource);
  }
  static {
    use(R.drawable.sku_canned,"canned button mushrooms|canned sliced mushrooms");
    use(R.drawable.sku_chilisauce,"chili sauce|tomato sauce|hot sauce");
    use(R.drawable.sku_soy,"soy sauce");
    use(R.drawable.sku_pickle,"pickle");
    use(R.drawable.sku_box,"reusable food box");
    use(R.drawable.sku_sack,"rice sack");
    use(R.drawable.sku_cardamom,"green cardamom");
    use(R.drawable.sku_pepper,"black peppercorn");
    use(R.drawable.sku_cloves,"cloves");
    use(R.drawable.sku_star,"star anise");
    use(R.drawable.sku_nutmeg,"nutmeg");
    use(R.drawable.sku_coriander,"coriander seeds");
    use(R.drawable.sku_drychili,"dried red chili");
    use(R.drawable.sku_mustard,"mustard seeds");
    use(R.drawable.sku_fennel,"fennel seeds");
    use(R.drawable.sku_leaves,"coriander leaves");
    use(R.drawable.sku_mint,"mint leaves");
    use(R.drawable.sku_curry,"fresh curry leaves");
    use(R.drawable.sku_dragon,"dragon fruit");
    use(R.drawable.sku_kiwi,"kiwi");
    use(R.drawable.sku_blackgrapes,"black grapes|red grapes");
    use(R.drawable.sku_blueberry,"blueberries");
    use(R.drawable.sku_litchi,"litchi");
    use(R.drawable.sku_pear,"pears");
    use(R.drawable.sku_coconut,"coconut");
    use(R.drawable.sku_jackfruit,"jackfruit (peeled)");
    use(R.drawable.sku_peach,"peaches");
    use(R.drawable.sku_plums,"plums");
    use(R.drawable.sku_avocado,"avocado");
    use(R.drawable.sku_cherries,"cherries");
    use(R.drawable.sku_bitter,"bitter gourd");
    use(R.drawable.sku_bottlegourd,"bottle gourd");
    use(R.drawable.sku_beet,"beetroot");
    use(R.drawable.sku_radish,"radish");
    use(R.drawable.sku_bell,"bell pepper green");
    use(R.drawable.sku_beans,"green beans|french beans");
    use(R.drawable.sku_shrimp, "shrimp|prawns|chingri|prawn|bagda & golda chingri (prawns)");
    use(R.drawable.sku_baim, "baim fish");
    use(R.drawable.sku_brisket, "beef brisket|beef steak");
    use(R.drawable.sku_oil, "cooking oil|soybean oil|sunflower oil|mustard oil|rice bran oil|soyabean oil|canola oil");
    use(R.drawable.sku_rice, "miniket rice|atop rice|br28 rice|basmati rice|chinigura polao rice|kalijira aromatic rice|kataribhog rice|nazirshail rice|pajam rice|parboiled rice|sticky rice|white rice");
    use(R.drawable.sku_almonds, "almonds|almond");
    use(R.drawable.sku_fish, "hilsa|hilsa fish|ilish|ilish fish");
    use(R.drawable.sku_breast, "chicken breast|chicken fillet");
    use(R.drawable.sku_mutton, "mutton|mutton curry cut|goat meat");
    use(R.drawable.sku_earbuds, "earbuds|earbuds pro");
    use(R.drawable.sku_pan, "frying pan|fry pan");
    use(R.drawable.sku_scarf, "scarf");
    use(R.drawable.sku_amla, "amla");
    use(R.drawable.sku_gourd, "ash gourd");
    use(R.drawable.sku_apple, "apple|apples");
    use(R.drawable.sku_bay, "bay leaf|bay leaves");
    use(R.drawable.sku_cake, "banana cake|pound cake");
    use(R.drawable.sku_eggs, "eggs|farm egg");
    use(R.drawable.sku_detergent, "detergent powder|washing powder|surf excel detergent");
    use(R.drawable.sku_puree, "baby puree");
    use(R.drawable.sku_sponge, "bath sponge|baby sponge");
    use(R.drawable.sku_lotion, "lotion|moisturiser|moisturizer");
    use(R.drawable.sku_wash, "hand wash|handwash|body wash|shower gel|baby wash");
    use(R.drawable.sku_gel, "aloe vera gel|aloe gel");
    use(R.drawable.sku_shampoo, "shampoo");
    use(R.drawable.sku_pads, "sanitary pads|sanitary napkin|sanitary napkins|pads");
    use(R.drawable.sku_floss, "dental floss");
    use(R.drawable.sku_bottlebrush, "bottle brush");
    use(R.drawable.sku_dishpowder, "dish cleaner powder");
    use(R.drawable.sku_floor, "floor cleaner");
    use(R.drawable.sku_conditioner, "conditioner|fabric softener");
    use(R.drawable.sku_wipes, "wipes");
    use(R.drawable.sku_diaper, "diapers|diaper|diapers m|diapers l|diapers s|diapers xl");
    use(R.drawable.sku_tote, "tote|tote bag");
    use(R.drawable.sku_shirt, "t-shirt|t shirt");
    use(R.drawable.sku_beef, "beef curry cut|beef cubes|boneless beef|beef boneless");
    use(R.drawable.sku_banana, "banana|bananas");
    use(R.drawable.sku_orange, "oranges|orange");
    use(R.drawable.sku_tomato, "tomato|tomatoes");
    use(R.drawable.sku_potato, "potato|potatoes");
    use(R.drawable.sku_carrot, "carrots|carrot");
    use(R.drawable.sku_lentil, "red lentils|red lentils (masoor dal)|masoor dal|mosur dal");
    use(R.drawable.sku_milk, "fresh milk|cow milk|goat milk|whole milk|low fat milk|lactose free milk");
    use(R.drawable.sku_onion, "red onion|onion");
    use(R.drawable.sku_garlic, "garlic");
    use(R.drawable.sku_bread, "bread");
    use(R.drawable.sku_cookies, "cookies|biscuits");
    use(R.drawable.sku_tea, "green tea");
    use(R.drawable.sku_applejuice, "apple juice");
    use(R.drawable.sku_mouthwash, "mouthwash");
    use(R.drawable.sku_hairoil, "hair oil|massage oil");
    use(R.drawable.sku_soap, "soap|beauty bar|bathing bar");
    use(R.drawable.sku_bathroom, "bathroom cleaner|cleaner spray|glass cleaner|kitchen cleaner");
    use(R.drawable.sku_trash, "garbage bags|trash bags");
    use(R.drawable.sku_powder, "laundry powder|colour care detergent powder");
    use(R.drawable.sku_cooker, "pressure cooker");
    use(R.drawable.sku_cereal, "baby cereal");
    use(R.drawable.sku_cucumber, "cucumber");
    use(R.drawable.sku_mango, "mango|mangoes");
    use(R.drawable.sku_grapes, "green grapes");
    use(R.drawable.sku_lemon, "lemon|lemons");
    use(R.drawable.sku_yogurt, "yogurt|yoghurt|sweet yogurt (mishti doi)|sour yogurt (tok doi)");
    use(R.drawable.sku_butter, "salted butter|unsalted butter");
    use(R.drawable.sku_paste, "toothpaste|tooth paste");
    use(R.drawable.sku_brush, "toothbrush");
    use(R.drawable.sku_liquid, "dishwash liquid|dishwashing liquid|dish washing liquid|dish cleaner liquid");
    use(R.drawable.sku_bar, "dishwashing bar|dishwash bar|dishwashing bar & scrubber");
    use(R.drawable.sku_tissue, "toilet tissue|toilet tissue pack|toilet roll");
    use(R.drawable.sku_laundry, "liquid detergent|laundry liquid|laundry detergent");
    use(R.drawable.sku_turmeric, "turmeric powder");
    use(R.drawable.sku_chili, "chili powder|chilli powder");
    use(R.drawable.sku_cinnamon, "cinnamon|cinnamon sticks");
    use(R.drawable.sku_salt, "salt");
    use(R.drawable.sku_sugar, "white sugar|sugar cubes");
    use(R.drawable.sku_cumin, "cumin seeds|whole cumin");
    use(R.drawable.sku_flour, "flour|gram flour (besan)|wheat atta|maida|atta");
    use(R.drawable.sku_peanuts, "peanuts");
    use(R.drawable.sku_cashews, "cashews|cashew nuts");
    use(R.drawable.sku_formula, "formula milk tin|milk powder|infant formula");
    use(R.drawable.sku_bottle, "feeding bottle|baby bottle");
    use(R.drawable.sku_kibble, "cat food|dog food|cat food tuna|dog food chicken");
    use(R.drawable.sku_ginger, "ginger");
    use(R.drawable.sku_greenchili, "green chili|green chilli");
    use(R.drawable.sku_spinach, "spinach");
    use(R.drawable.sku_broccoli, "broccoli");
    use(R.drawable.sku_eggplant, "eggplant|brinjal");
    use(R.drawable.sku_cauliflower, "cauliflower");
    use(R.drawable.sku_cabbage, "cabbage");
    use(R.drawable.sku_mushrooms, "mushrooms|mushroom");
    use(R.drawable.sku_pumpkin, "pumpkin");
    use(R.drawable.sku_peas, "green peas");
    use(R.drawable.sku_corn, "sweet corn");
    use(R.drawable.sku_okra, "okra");
    use(R.drawable.sku_watermelon, "watermelon");
    use(R.drawable.sku_pineapple, "pineapple");
    use(R.drawable.sku_strawberry, "strawberry|strawberries");
    use(R.drawable.sku_guava, "guava");
    use(R.drawable.sku_pomegranate, "pomegranate");
    use(R.drawable.sku_papaya, "papaya");
    use(R.drawable.sku_chickpeas, "dried chickpeas|roasted chickpeas");
    use(R.drawable.sku_dal, "chana dal|toor dal|yellow mung dal");
    use(R.drawable.sku_oats, "oats");
    use(R.drawable.sku_cheese, "cheddar cheese|processed cheese");
    use(R.drawable.sku_ghee, "ghee");
    use(R.drawable.sku_honey, "honey");
    use(R.drawable.sku_chips, "potato chips");
    use(R.drawable.sku_orangejuice, "orange juice");
    use(R.drawable.sku_chocolate, "chocolate|chocolate bar");
    use(R.drawable.sku_chocchip, "chocolate chip cookies");
    use(R.drawable.sku_croissant, "croissant");
    use(R.drawable.sku_ketchup, "ketchup");
  }
  public static int type(JSONObject item){
    String name=item.optString("product_name").trim();
    if(name.isEmpty())name=item.optString("name");
    String key=PACK.matcher(name.toLowerCase(Locale.ROOT).trim()).replaceFirst("");
    if(item.optString("unit").equals("50 kg") && key.endsWith(" rice"))return R.drawable.sku_sack;
    if(key.equals("green coconut") || key.equals("desiccated coconut") || key.equals("green apples") || key.equals("raw banana") || key.equals("sweet potato")
        || key.equals("green papaya") || key.equals("spring onion") || key.equals("white onion")
        || key.equals("red cabbage") || key.equals("green mango") || key.equals("custard apple")
        || key.equals("wood apple") || key.equals("black salt") || key.equals("pink salt")
        || key.equals("naan bread") || key.equals("pita bread") || key.equals("white farm eggs"))return 0;
    while(!key.isEmpty()){
      Integer id=TYPES.get(key);
      if(id!=null)return id;
      int space=key.indexOf(' ');
      if(space<0)break;
      key=key.substring(space+1);
    }
    return 0;
  }
  static int group(JSONObject item){
    switch(item.optString("subcategory")){
      case "food-fruits":return R.drawable.sub_fruits;
      case "food-vegetables":return R.drawable.sub_vegetables;
      case "food-rice-pulses":return R.drawable.sub_rice_dal;
      case "food-dairy-eggs":return R.drawable.sub_dairy_eggs;
      case "fish_meat-meat":case "fish_meat-chicken":return R.drawable.sub_chicken_meat;
      case "fish_meat-river-fish":return R.drawable.sub_river_fish;
      case "spices_oil-masala":return R.drawable.sub_masala_mix;
      case "spices_oil-oil":return R.drawable.sub_cooking_oil;
    }
    switch(item.optString("category")){
      case "baby":return R.drawable.cat_baby;
      case "diapers":return R.drawable.cat_diapers;
      case "beauty":return R.drawable.cat_beauty;
      case "cleaning":return R.drawable.cat_cleaning;
      case "fish_meat":return R.drawable.cat_fish;
      case "fashion":return R.drawable.cat_fashion;
      case "gadgets":return R.drawable.cat_gadgets;
      case "kitchen":return R.drawable.cat_kitchen;
      case "pets":return R.drawable.cat_pet;
      case "snacks":return R.drawable.cat_snacks;
      case "spices_oil":return R.drawable.cat_spices;
      case "stationery":return R.drawable.cat_stationery;
      case "toys":return R.drawable.cat_toys;
      case "food":return R.drawable.cat_food;
      default:return R.drawable.smart_store_cart;
    }
  }
}
