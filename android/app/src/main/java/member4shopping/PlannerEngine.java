/* @author Member 4 - shopping and planning */
package member4shopping;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.*;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Pure Java planner: no Android views, network calls, or mutations. */
public final class PlannerEngine {
    private PlannerEngine() {}
    public record Measure(double amount, String unit) {}
    public record Need(String key, double amount, String unit, int day, int span) {
        public Need {
            key = key == null ? "" : key.trim();
            if (key.isEmpty() || key.length() > 100 || key.contains("|") || key.contains("\n") || key.contains("\r") || !Double.isFinite(amount) || amount <= 0
                    || amount > 1000000 || day < 0 || day > 60 || span < 1 || span > 60)
                throw new IllegalArgumentException("Invalid shopping requirement.");
            Measure m = normalize(amount, unit);
            amount = m.amount(); unit = m.unit();
            if (amount > 1000000) throw new IllegalArgumentException("Quantity is too large.");
        }
        public Need(String key, double amount, String unit) { this(key, amount, unit, 0, 1); }
    }
    public record Product(long id, String name, String category, String pack, long priceCents, int stock, int inCart) {}
    public record Pantry(String name, double amount, String unit, String expiry) {}
    public record Line(Need need, Product product, int packs, double covered, double packAmount) {
        public long cost() { return product.priceCents() * packs; }
    }
    public record Coverage(Need need, double pantry, double shortage, List<Line> lines) {}
    public record Result(List<Coverage> rows, long nowCents, long laterCents) {}
    private record Candidate(Product product, double amount, int available) {}
    private record Pack(Product product, double amount) {}
    private static final Map<String, List<String>> ALIASES = new LinkedHashMap<>();
    static {
        aliases("rice", "rice", "chal", "miniket", "nazirshail", "চাল");
        aliases("aromatic rice", "chinigura", "kalijira", "basmati", "polao rice", "aromatic rice", "পোলাও চাল", "চিনিগুড়া");
        aliases("lentils", "lentil", "lentils", "dal", "daal", "mosur", "moshur", "masoor", "ডাল");
        aliases("oil", "cooking oil", "soybean oil", "soyabean oil", "soybean", "soyabean", "sunflower oil", "mustard oil", "rice bran cooking oil", "তেল");
        aliases("potato", "potato", "potatoes", "alu", "aloo", "আলু");
        aliases("onion", "onion", "onions", "peyaj", "piaj", "পেঁয়াজ");
        aliases("salt", "salt", "lobon", "লবণ");
        aliases("egg", "egg", "eggs", "dim", "ডিম");
        aliases("milk", "milk", "dudh", "দুধ");
        aliases("chicken", "chicken", "broiler", "sonali", "মুরগি");
        aliases("beef", "beef", "গরুর মাংস");
        aliases("mutton", "mutton", "goat meat", "খাসির মাংস");
        aliases("fish", "fish", "hilsa", "ilish", "rui", "rohu", "katla", "tilapia", "pangash", "মাছ");
        aliases("carrot", "carrot", "carrots", "gajor", "গাজর");
        aliases("garlic", "garlic", "roshun", "রসুন");
        aliases("ginger", "ginger", "ada", "আদা");
        aliases("yogurt", "yogurt", "yoghurt", "doi", "curd", "দই");
        aliases("tomato", "tomato", "tomatoes", "টমেটো");
        aliases("bread", "bread", "loaf", "pauruti", "পাউরুটি");
        aliases("banana", "banana", "bananas", "কলা");
        aliases("apple", "apple", "apples", "আপেল");
        aliases("green chili", "green chili", "green chilli", "green chillies", "green chilies", "কাঁচা মরিচ");
        aliases("leafy vegetables", "spinach", "red amaranth", "lal shak", "palong", "leafy vegetables", "শাক");
        aliases("turmeric", "turmeric", "holud", "হলুদ");
        aliases("chili powder", "chili powder", "chilli powder", "red chili powder", "মরিচ গুঁড়া");
        aliases("cumin", "cumin", "jeera", "জিরা");
        aliases("coriander powder", "coriander powder", "ধনে গুঁড়া");
        aliases("biryani masala", "biryani masala", "biriyani masala", "kacchi masala", "বিরিয়ানি মসলা");
        aliases("garam masala", "garam masala", "গরম মসলা");
        aliases("ghee", "ghee", "ঘি");
        aliases("hand wash", "hand wash", "handwash", "hand soap", "হ্যান্ডওয়াশ");
        aliases("body wash", "body wash", "shower gel", "বডি ওয়াশ");
        aliases("soap", "soap", "beauty bar", "bathing bar", "bath bar", "সাবান");
        aliases("dishwashing bar", "dishwashing bar", "dishwash bar", "dish cleaner bar", "vim bar", "ডিশওয়াশ বার");
        aliases("dishwash liquid", "dishwash liquid", "dishwashing liquid", "dish washing liquid", "dish cleaner liquid", "vim dishwash liquid");
        aliases("detergent", "detergent powder", "laundry powder", "detergent", "ডিটারজেন্ট");
        aliases("floor cleaner", "floor cleaner", "floor cleaning liquid");
        aliases("toilet cleaner", "toilet cleaner", "toilet cleaning liquid");
        aliases("toothpaste", "toothpaste", "tooth paste", "টুথপেস্ট");
        aliases("shampoo", "shampoo", "শ্যাম্পু");
        aliases("toilet tissue", "toilet tissue", "toilet paper", "toilet roll");
        aliases("garbage bag", "garbage bag", "garbage bags", "trash bag", "trash bags", "bin bags");
        aliases("diapers", "diaper", "diapers", "ডায়াপার");
        aliases("sanitary pads", "sanitary pad", "sanitary pads", "sanitary napkin", "sanitary napkins");
        aliases("sugar", "sugar", "চিনি");
    }
    private static void aliases(String key, String... values) { ALIASES.put(key, Arrays.asList(values)); }
    private static final Pattern SEPARATORS=Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");
    private static final Map<String,String> KEYS=new HashMap<>();
    static {
        for (Map.Entry<String,List<String>> entry:ALIASES.entrySet()) {
            KEYS.put(entry.getKey(),entry.getKey());
            for (String alias:entry.getValue()) KEYS.put(norm(alias),entry.getKey());
        }
    }
    private static String norm(String s) {
        return s == null ? "" : SEPARATORS.matcher(s.toLowerCase(Locale.ROOT)).replaceAll(" ").trim();
    }
    private static boolean contains(String text, String word) {
        int pos=text.indexOf(word);
        while(pos>=0 && !word.isEmpty()){
            int end=pos+word.length();
            if((pos==0||text.charAt(pos-1)==' ')&&(end==text.length()||text.charAt(end)==' '))return true;
            pos=text.indexOf(word,pos+1);
        }
        return false;
    }
    private static String canonical(String key) {
        String n=norm(key);
        return KEYS.getOrDefault(n,n);
    }
    /** Exact ingredient words; deliberately no broad subcategory fallback. */
    static boolean matches(String key, String name) {
        return normalizedMatch(canonical(key),norm(name));
    }
    private static boolean normalizedMatch(String k, String n) {
        if (k.isEmpty() || n.isEmpty()) return false;
        if (k.equals("salt") && any(n,"salted","snack","chips","biscuit","cracker","bath","soap","nuts","peanuts")) return false;
        if (k.equals("rice") && any(n,"oil","flour","noodles","puffed","flattened","chira","muri","cracker","cereal","cooked","biscuit")) return false;
        if (k.equals("milk") && any(n,"powder","bread","chocolate","butter","cookie","biscuit","baby","formula","condensed","evaporated","shake","soap","coconut","almond","soy","oat","cleansing","drink","lassi")) return false;
        if (k.equals("oil") && any(n,"hair","body","baby","massage","essential","shampoo","soap")) return false;
        if (k.equals("egg") && any(n,"noodles","biscuit","cake","powder","roll","quail","duck")) return false;
        if (k.equals("soap") && any(n,"dish","dishwash","dishwashing","laundry","detergent","hand","handwash","baby")) return false;
        if (k.equals("chicken") || k.equals("beef") || k.equals("mutton") || k.equals("fish"))
            if (any(n,"food","feed","pet","flavour","flavor","masala","noodles","sauce","stock","cube","nuggets","sausage","chips","fingers","burger","pickle","cracker")) return false;
        if (k.equals("potato") && any(n,"chips","cracker","fries","powder","sweet potato","sticks","wedges","snack")) return false;
        if (k.equals("onion") && any(n,"spring onion","green onion")) return false;
        if (k.equals("cumin") && any(n,"nigella","kalo jeera","black cumin")) return false;
        if (k.equals("turmeric") && any(n,"fresh turmeric","turmeric root")) return false;
        if (k.equals("chicken") && any(n,"liver","gizzard","egg","eggs","wing","wings","mince")) return false;
        if (k.equals("beef") && any(n,"liver","mince")) return false;
        if (k.equals("mutton") && any(n,"liver","mince")) return false;
        if (k.equals("fish") && any(n,"canned","dried","fish balls")) return false;
        if (k.equals("yogurt") && any(n,"sweet yogurt","mishti doi","flavored","flavoured")) return false;
        if (k.equals("apple") && any(n,"juice","puree","wood apple","custard apple","candy","jam")) return false;
        if (k.equals("banana") && any(n,"raw banana","cake","chips","puree","cereal")) return false;
        if (k.equals("hand wash") && any(n,"laundry","detergent")) return false;
        if (k.equals("tomato") && any(n,"sauce","ketchup","paste","puree")) return false;
        if (k.equals("onion") || k.equals("garlic") || k.equals("ginger"))
            if (any(n,"paste","powder","sauce","pickle","chips","oil")) return false;
        if (k.equals("lentils") && any(n,"snack","chips","fried","mix")) return false;
        if (k.equals("aromatic rice") && any(n,"oil","flour","noodles","cooked")) return false;
        if (k.equals("oil") && n.equals("oil")) return true;
        for (String alias : ALIASES.getOrDefault(k, Collections.singletonList(k)))
            if (contains(n,alias)) return true;
        return false;
    }
    private static boolean any(String text, String... words) {
        for (String word : words) if (contains(text,word)) return true;
        return false;
    }
    public static Measure normalize(double amount, String unit) {
        if (!Double.isFinite(amount) || amount <= 0) throw new IllegalArgumentException("Use a positive quantity.");
        String u = unit == null ? "" : unit.trim().toLowerCase(Locale.ROOT);
        switch (u) {
            case "kg": case "kilogram": case "kilograms": amount *= 1000; u = "g"; break;
            case "g": case "gm": case "gram": case "grams": u = "g"; break;
            case "l": case "litre": case "liter": case "litres": case "liters": amount *= 1000; u = "ml"; break;
            case "ml": case "millilitre": case "milliliter": case "millilitres": case "milliliters": u = "ml"; break;
            case "dozen": amount *= 12; u = "pc"; break;
            case "pc": case "pcs": case "piece": case "pieces": case "roll": case "rolls": u = "pc"; break;
            default: throw new IllegalArgumentException("Use g, kg, ml, L, pc or dozen.");
        }
        if (!Double.isFinite(amount)) throw new IllegalArgumentException("Quantity is too large.");
        return new Measure(amount,u);
    }
    private static final Pattern PACK = Pattern.compile("^(?:(\\d+)\\s*[x×]\\s*)?(\\d+(?:\\.\\d+)?)\\s*(kilograms?|kg|grams?|gm|g|millilitres?|milliliters?|ml|litres?|liters?|l|pieces?|pcs?|dozen|rolls?)$", Pattern.CASE_INSENSITIVE);
    static double packAmount(String label, String unit) {
        Measure parsed=parsePack(label);
        return parsed!=null && parsed.unit().equals(unit)?parsed.amount():0;
    }
    private static Measure parsePack(String label) {
        if (label == null) return null;
        String s = label.trim().toLowerCase(Locale.ROOT);
        if (s.equals("dozen") || s.equals("kg") || s.equals("pc") || s.equals("piece") || s.equals("l")) s="1 "+s;
        Matcher m=PACK.matcher(s);
        if (!m.matches()) return null;
        try {
            double n=Double.parseDouble(m.group(2))*(m.group(1)==null?1:Integer.parseInt(m.group(1)));
            Measure value=normalize(n,m.group(3));
            return value.amount() <= 1000000 ? value : null;
        } catch (RuntimeException e) { return null; }
    }
    static boolean allowedCategory(String category) {
        String c=norm(category);
        return !any(c,"pets","pet","fashion","gadgets","toys","stationery","kitchen");
    }
    private static boolean compatible(String k, String name, String c) {
        if (!normalizedMatch(k,name)) return false;
        boolean household=any(k,"hand wash","body wash","soap","dishwashing bar","dishwash liquid","detergent","floor cleaner","toilet cleaner","toothpaste","shampoo","toilet tissue","garbage bag","diapers","sanitary pads");
        if (any(c,"pets","pet","fashion","gadgets","toys","stationery","kitchen") && !(household && c.equals("kitchen"))) return false;
        if (!household && any(c,"cleaning","beauty","baby","diapers","personal care","home care")) return false;
        if (!household && c.equals("snacks") && any(k,"rice","aromatic rice","potato","onion","garlic","ginger","chicken","beef","mutton","fish","milk","egg","yogurt","tomato","carrot","apple","banana","turmeric","cumin","salt","oil")) return false;
        return true;
    }
    public static long cents(double value) {
        if (!Double.isFinite(value) || value < 0 || value > 1000000000) throw new IllegalArgumentException("Invalid amount in BDT.");
        return BigDecimal.valueOf(value).setScale(2,RoundingMode.HALF_UP).movePointRight(2).longValueExact();
    }
    public static Result plan(List<Need> needs, List<Product> products, List<Pantry> pantry, LocalDate today) {
        return plan(needs,products,pantry,today,false);
    }
    public static Result plan(List<Need> needs,List<Product> products,List<Pantry> pantry,LocalDate today,boolean prioritizeCost) {
        // Parse every SKU once, even for a 60-day schedule.
        Map<Product,String> names=new IdentityHashMap<>(), categories=new IdentityHashMap<>();
        Map<String,List<Pack>> byUnit=new HashMap<>();
        for(Product p:products) {
            if(p.id()<=0 || p.priceCents()<=0 || p.stock()<=0)continue;
            String label=p.pack();
            if(label==null || label.trim().isEmpty() || "pack".equalsIgnoreCase(label.trim())){
                String name=p.name();
                if(name!=null && name.endsWith(")") && name.contains("("))
                    label=name.substring(name.lastIndexOf('(')+1,name.length()-1);
            }
            Measure m=parsePack(label);
            if(m==null)continue;
            names.put(p,norm(p.name()));
            categories.put(p,norm(p.category()));
            byUnit.computeIfAbsent(m.unit(),u->new ArrayList<>()).add(new Pack(p,m.amount()));
        }
        // Coalesce the same ingredient/unit/day before pack rounding. This prevents duplicate packs
        // and makes shared pantry consumption and shortage calculations consistent.
        Map<String,Need> merged=new LinkedHashMap<>();
        for(Need n:needs){
            String key=canonical(n.key())+"|"+n.unit()+"|"+n.day();
            Need prior=merged.get(key);
            merged.put(key,prior==null?n:new Need(prior.key(),prior.amount()+n.amount(),n.unit(),n.day(),Math.max(prior.span(),n.span())));
        }
        List<Need> sorted=new ArrayList<>(merged.values());
        sorted.sort(Comparator.comparingInt(Need::day));
        double[] left=new double[pantry.size()];
        List<Integer> pantryOrder=new ArrayList<>();
        for(int i=0;i<pantry.size();i++){ left[i]=pantry.get(i).amount(); pantryOrder.add(i); }
        pantryOrder.sort(Comparator.comparing(i -> expiry(pantry.get(i).expiry())));
        Map<Integer,Map<Long,Integer>> usedByDay=new HashMap<>();
        Map<String,List<Pack>> packCache=new HashMap<>();
        List<Coverage> rows=new ArrayList<>(); long now=0,later=0;
        for(Need n:sorted) {
            double remaining=n.amount(), fromPantry=0;
            LocalDate end=today.plusDays(n.day()+n.span()-1L);
            for(int i:pantryOrder) {
                Pantry p=pantry.get(i);
                if(left[i]<=0 || !Double.isFinite(left[i]) || !n.unit().equals(p.unit()) || !matches(n.key(),p.name())) continue;
                // Unknown expiry is usable for today's needs only, not promised for future batches.
                if(p.expiry()==null || p.expiry().isBlank()) {
                    if((n.day()>0 || n.span()>1) && !shelfStable(n.key())) continue;
                } else if(expiry(p.expiry()).isBefore(end)) continue;
                double take=Math.min(left[i],remaining); left[i]-=take; remaining-=take; fromPantry+=take;
                if(remaining<1e-8) break;
            }
            Map<Long,Integer> used=usedByDay.computeIfAbsent(n.day(),d->new HashMap<>());
            List<Line> lines=new ArrayList<>();
            List<Pack> compatiblePacks=packCache.computeIfAbsent(canonical(n.key())+"|"+n.unit(),key->{
                List<Pack> packs=new ArrayList<>();
                String ingredient=canonical(n.key());
                for(Pack pack:byUnit.getOrDefault(n.unit(),Collections.emptyList())){
                    Product p=pack.product();
                    if(compatible(ingredient,names.get(p),categories.get(p)))packs.add(pack);
                }
                return packs;
            });
            boolean stable=prioritizeCost || shelfStable(n.key());
            while(remaining>1e-8) {
                Candidate best=null; boolean bestFull=false; long bestCost=Long.MAX_VALUE; double bestExcess=Double.MAX_VALUE, bestRate=Double.MAX_VALUE;
                for(Pack candidate:compatiblePacks) {
                    Product p=candidate.product();double pack=candidate.amount();
                    int available=Math.max(0,Math.min(99,p.stock())-(n.day()==0?Math.max(0,p.inCart()):0)-used.getOrDefault(p.id(),0));
                    if(available==0) continue;
                    int wanted=(int)Math.ceil(remaining/pack-1e-10);
                    boolean full=wanted<=available;
                    long cost=p.priceCents()*Math.min(wanted,available);
                    double excess=Math.max(0,wanted*pack-remaining), rate=p.priceCents()/pack;
                    boolean better=best==null || (full&&!bestFull) || (full==bestFull && (full
                        ? (stable ? cost<bestCost || (cost==bestCost && excess<bestExcess)
                                  : excess<bestExcess-1e-8 || (Math.abs(excess-bestExcess)<1e-8 && cost<bestCost))
                        : rate<bestRate));
                    if(better){best=new Candidate(p,pack,available);bestFull=full;bestCost=cost;bestExcess=excess;bestRate=rate;}
                }
                if(best==null) break;
                int packs=Math.min(best.available(),Math.max(1,(int)Math.ceil(remaining/best.amount()-1e-10)));
                double covered=Math.min(remaining,packs*best.amount());
                Line line=new Line(n,best.product(),packs,covered,best.amount()); lines.add(line);
                used.merge(best.product().id(),packs,Integer::sum);
                if(n.day()==0) now+=line.cost(); else later+=line.cost();
                remaining-=covered;
            }
            rows.add(new Coverage(n,fromPantry,Math.max(0,remaining),Collections.unmodifiableList(lines)));
        }
        return new Result(Collections.unmodifiableList(rows),now,later);
    }
    private static boolean shelfStable(String key) {
        return any(canonical(key),"rice","aromatic rice","lentils","oil","salt","sugar","turmeric","chili powder","cumin","coriander powder","biryani masala","garam masala","hand wash","body wash","soap","dishwashing bar","dishwash liquid","detergent","floor cleaner","toilet cleaner","toothpaste","shampoo","toilet tissue","garbage bag","diapers","sanitary pads");
    }
    private static LocalDate expiry(String text) {
        if(text==null || text.isBlank()) return LocalDate.MAX;
        try { return LocalDate.parse(text); } catch(RuntimeException ex) { return LocalDate.MIN; }
    }
    public static String format(double amount,String unit) {
        if(unit.equals("g") && amount>=1000){amount/=1000;unit="kg";}
        if(unit.equals("ml") && amount>=1000){amount/=1000;unit="L";}
        return BigDecimal.valueOf(amount).setScale(2,RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()+" "+unit;
    }
}
