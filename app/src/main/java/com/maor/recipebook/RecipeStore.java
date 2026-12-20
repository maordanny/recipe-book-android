package com.maor.recipebook;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import org.json.*;
import java.util.*;
public class RecipeStore extends SQLiteOpenHelper {
 public RecipeStore(Context c){super(c,"recipes.db",null,1);}
 public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE recipes(id TEXT PRIMARY KEY, payload TEXT NOT NULL)");}
 public void onUpgrade(SQLiteDatabase d,int old,int next){throw new IllegalStateException("Migration required");}
 public List<Recipe> all(){
  List<Recipe> out=new ArrayList<>();
  try(Cursor c=getReadableDatabase().rawQuery("SELECT payload FROM recipes ORDER BY rowid DESC",null)){
   while(c.moveToNext())try{out.add(Recipe.from(new JSONObject(c.getString(0))));}catch(JSONException e){throw new IllegalStateException("Invalid recipe data",e);}
  } return out;
 }
 public void save(Recipe r){try{ContentValues v=new ContentValues();v.put("id",r.id);v.put("payload",r.json().toString());getWritableDatabase().insertWithOnConflict("recipes",null,v,SQLiteDatabase.CONFLICT_REPLACE);}catch(JSONException e){throw new IllegalStateException(e);}}
 public void delete(String id){getWritableDatabase().delete("recipes","id=?",new String[]{id});}
 public void merge(JSONArray rows) throws JSONException {
  List<Recipe> validated=new ArrayList<>();
  for(int i=0;i<rows.length();i++){Recipe r=Recipe.from(rows.getJSONObject(i));if(r.title.trim().isEmpty())throw new JSONException("Missing title");validated.add(r);}
  SQLiteDatabase d=getWritableDatabase();d.beginTransaction();try{for(Recipe r:validated){r.image="";save(r);}d.setTransactionSuccessful();}finally{d.endTransaction();}
 }
}
