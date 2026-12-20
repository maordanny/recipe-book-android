package com.maor.recipebook;
import java.util.*;
public class IngredientMatcher {
 // Exact canonical ingredient names prevent false substring matches (e.g. milk vs coconut milk).
 public static Set<String> parse(String text){
  Set<String> out=new LinkedHashSet<>();
  for(String s:text.split("[,\\n]")){String n=s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");if(!n.isEmpty())out.add(n);}return out;
 }
 public static List<String> missing(String recipe,String pantry){Set<String> need=parse(recipe);need.removeAll(parse(pantry));return new ArrayList<>(need);}
 public static double score(String recipe,String pantry){int n=parse(recipe).size();return n==0?0:(n-missing(recipe,pantry).size())/(double)n;}
}
