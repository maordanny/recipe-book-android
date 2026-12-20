import com.maor.recipebook.IngredientMatcher;
public class IngredientMatcherTest {
 private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
 public static void main(String[] args){
  check(IngredientMatcher.parse(" ביצה,ביצה\n חלב ").size()==2,"deduplication");
  check(IngredientMatcher.missing("ביצה\nחלב","ביצה").equals(java.util.List.of("חלב")),"missing ingredient");
  check(IngredientMatcher.score("ביצה,חלב","ביצה")==0.5,"half coverage");
  check(IngredientMatcher.score("ביצה,חלב","ביצה,חלב,קמח")==1,"full coverage");
  check(IngredientMatcher.score("","ביצה")==0,"empty recipes are not full matches");
  check(IngredientMatcher.score("חלב קוקוס","חלב")==0,"no substring false positives");
  check(IngredientMatcher.score("MILK","milk")==1,"English case normalization");
  System.out.println("7 ingredient matching tests passed");
 }
}
