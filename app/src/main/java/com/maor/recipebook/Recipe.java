package com.maor.recipebook;
import org.json.*;
import java.util.*;
public class Recipe {
 public String id=UUID.randomUUID().toString(), title="", category="אחר", ingredients="", steps="", image="", url="";
 public int minutes=0; public boolean favorite=false;
 public JSONObject json() throws JSONException {
  return new JSONObject().put("id",id).put("title",title).put("category",category).put("ingredients",ingredients).put("steps",steps).put("image",image).put("url",url).put("minutes",minutes).put("favorite",favorite);
 }
 public static Recipe from(JSONObject j) {
  Recipe r=new Recipe();r.id=j.optString("id",r.id);r.title=j.optString("title");r.category=j.optString("category","אחר");r.ingredients=j.optString("ingredients");r.steps=j.optString("steps");r.image=j.optString("image");r.url=j.optString("url");r.minutes=j.optInt("minutes");r.favorite=j.optBoolean("favorite");return r;
 }
}
