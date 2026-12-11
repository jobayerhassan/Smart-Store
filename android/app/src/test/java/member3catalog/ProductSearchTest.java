package member3catalog;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProductSearchTest {
    private int score(String query, String name, String unit, String category, String subcategory) {
        return ProductSearch.score(query,name,"","","",unit,category,subcategory);
    }
    @Test public void eggSearchDoesNotReturnUnrelatedProducts() {
        assertTrue(score("egg","Farm Eggs","12 pcs","food","food-dairy-eggs")>=0);
        assertTrue(score("eggs","Duck Eggs","6 pcs","food","food-dairy-eggs")>=0);
        assertTrue(score("ডিম","Farm Eggs","12 pcs","food","food-dairy-eggs")>=0);
        assertEquals(-1,score("egg","Fresh Milk","1 L","food","food-dairy-eggs"));
        assertEquals(-1,score("egg","Women's Leggings","1 pc","fashion","fashion-women"));
        assertEquals(-1,score("egg","Eggplant","500 g","food","food-vegetables"));
        assertEquals(-1,score("egg","Egg Storage Box","1 pc","kitchen","kitchen-storage"));
        assertTrue(score("egg box","Egg Storage Box","1 pc","kitchen","kitchen-storage")>=0);
        assertTrue(score("eggplant","Eggplant","500 g","food","food-vegetables")>=0);
    }
    @Test public void matchesRealPacksAndHygieneTerms() {
        assertTrue(score("brown eggs 12 pcs","Brown Farm Eggs","12 pcs","food","food-dairy-eggs")>=0);
        assertEquals(-1,score("brown eggs 12 pcs","Brown Farm Eggs","6 pcs","food","food-dairy-eggs"));
        assertTrue(score("handwash","Regular Hand Wash","250 ml","beauty","beauty-personal-care")>=0);
        assertTrue(score("dishwash","Vim Dishwashing Bar","200 g","cleaning","cleaning-dish-cleaner")>=0);
    }
    @Test public void plainStaplesAreNotPetFoodOrToiletries() {
        assertTrue(score("milk","Fresh Cow Milk","1 L","food","food-dairy-eggs")>=0);
        assertEquals(-1,score("milk","Milk Bath Soap","100 g","beauty","beauty-personal-care"));
        assertEquals(-1,score("fish","Dry Cat Food Fish","500 g","pets","pets-cat-food"));
        assertEquals(-1,score("rice","Airtight Rice Container","1 pc","kitchen","kitchen-storage"));
        assertTrue(score("rice container","Airtight Rice Container","1 pc","kitchen","kitchen-storage")>=0);
        assertTrue(score("rice","Miniket Rice","1 kg","food","food-rice-pulses")>=0);
    }
    @Test public void packFamiliesRespectBrandAndProduct() {
        assertEquals(ProductSearch.familyKey("Brown Farm Eggs (6 pcs)","Brown Farm Eggs","Farm","food","food-dairy-eggs","6 pcs"),
          ProductSearch.familyKey("Brown Farm Eggs (12 pcs)","Brown Farm Eggs","Farm","food","food-dairy-eggs","12 pcs"));
        assertNotEquals(ProductSearch.familyKey("Eggs","","Farm A","food","food-dairy-eggs","6 pcs"),
          ProductSearch.familyKey("Eggs","","Farm B","food","food-dairy-eggs","12 pcs"));
    }
}
