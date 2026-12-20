package com.maor.recipebook;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
 private final String[] categories={"הכול","ארוחות עיקריות","סלטים","מרקים","מאפים","קינוחים","אחר"};
 private RecipeStore store; private LinearLayout list; private EditText search; private Spinner category;
 private CheckBox favorites; private TextView count; private String pantry="";
 private final ExecutorService worker=Executors.newSingleThreadExecutor();
 private CloudClient cloud;
 private String selectedImage=""; private ImageView editPreview; private AlertDialog editor;
 private EditText eTitle,eIngredients,eSteps,eMinutes,eUrl; private Spinner eCategory;
 private Recipe editing; private boolean busy=false;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);setContentView(R.layout.activity_main);
  store=new RecipeStore(this);list=findViewById(R.id.list);search=findViewById(R.id.search);category=findViewById(R.id.category);favorites=findViewById(R.id.favorites);count=findViewById(R.id.count);
  category.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,categories));
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){} public void onTextChanged(CharSequence s,int st,int before,int c){refresh();} public void afterTextChanged(Editable e){}});
  category.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> p,View v,int pos,long id){refresh();} public void onNothingSelected(AdapterView<?> p){}});
  favorites.setOnCheckedChangeListener((v,b)->refresh());
  findViewById(R.id.add).setOnClickListener(v->edit(new Recipe()));
  findViewById(R.id.pantry).setOnClickListener(v->pantryDialog());
  findViewById(R.id.web).setOnClickListener(v->webDialog());
  findViewById(R.id.cloud).setOnClickListener(v->cloudDialog());
  if(!getPreferences(0).getBoolean("seeded",false)){
   seed("שקשוקה ביתית","ארוחות עיקריות","עגבנייה\nביצה\nבצל\nשמן זית\nמלח","קוצצים את הבצל והעגבניות.\nמטגנים את הבצל במעט שמן, מוסיפים עגבניות ומבשלים.\nמוסיפים ביצים ומבשלים עד למידת העשייה הרצויה.",25);
   seed("סלט ירקות","סלטים","עגבנייה\nמלפפון\nבצל\nלימון\nשמן זית","קוצצים את הירקות.\nמתבלים בלימון ושמן זית ומערבבים.",10);
   seed("פנקייק פשוט","קינוחים","קמח\nביצה\nחלב\nסוכר\nאבקת אפייה","מערבבים לבלילה חלקה.\nמחממים מחבת משומנת ויוצקים מעט בלילה.\nהופכים כאשר מופיעות בועות וממשיכים עד שהפנקייק מוכן.",20);
   getPreferences(0).edit().putBoolean("seeded",true).apply();
  }
  if(state!=null){pantry=state.getString("pantry","");search.setText(state.getString("query",""));category.setSelection(state.getInt("category",0));favorites.setChecked(state.getBoolean("favorites",false));
   if(state.containsKey("draft"))try{Recipe draft=Recipe.from(new JSONObject(state.getString("draft")));new Handler(Looper.getMainLooper()).post(()->edit(draft));}catch(JSONException ignored){}
  }
  refresh();
 }
 private void seed(String title,String cat,String ingredients,String steps,int minutes){Recipe r=new Recipe();r.title=title;r.category=cat;r.ingredients=ingredients;r.steps=steps;r.minutes=minutes;store.save(r);}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(31,58,49));t.setPadding(0,dp(5),0,dp(5));return t;}
 private Button button(LinearLayout parent,String label,Runnable action){Button b=new Button(this);b.setText(label);parent.addView(b);b.setOnClickListener(v->action.run());return b;}
 private LinearLayout column(){LinearLayout c=new LinearLayout(this);c.setOrientation(LinearLayout.VERTICAL);c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);c.setPadding(dp(18),dp(8),dp(18),dp(8));return c;}
 private ScrollView scroll(LinearLayout c){ScrollView s=new ScrollView(this);s.addView(c);return s;}
 private EditText field(LinearLayout c,String label,String value,boolean multiline){c.addView(text(label,14));EditText e=new EditText(this);e.setText(value);e.setSingleLine(!multiline);if(multiline){e.setMinLines(3);e.setGravity(Gravity.TOP|Gravity.START);e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);}c.addView(e);return e;}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private void refresh(){
  if(list==null)return;list.removeAllViews();String q=search.getText().toString().trim().toLowerCase(Locale.ROOT);
  int cat=category.getSelectedItemPosition();List<Recipe> rows=store.all();
  if(!pantry.isEmpty())rows.sort((a,b)->Double.compare(IngredientMatcher.score(b.ingredients,pantry),IngredientMatcher.score(a.ingredients,pantry)));
  int shown=0;
  for(Recipe r:rows){
   if(favorites.isChecked()&&!r.favorite)continue;
   if(cat>0&&!categories[cat].equals(r.category))continue;
   if(!q.isEmpty()&&!(r.title+" "+r.ingredients).toLowerCase(Locale.ROOT).contains(q))continue;
   shown++;LinearLayout card=column();card.setBackgroundResource(R.drawable.card);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);list.addView(card,lp);
   card.addView(text((r.favorite?"★  ":"")+r.title,21));card.addView(text(r.category+(r.minutes>0?"  •  "+r.minutes+" דקות":""),14));
   if(!pantry.isEmpty()){
    List<String> missing=IngredientMatcher.missing(r.ingredients,pantry);
    card.addView(text(r.ingredients.trim().isEmpty()?"לא הוזנו מצרכים":missing.isEmpty()?"כל המצרכים זמינים ✓":"חסר: "+String.join(", ",missing),14));
   }
   button(card,"למתכון ←",()->details(r));
  }
  count.setText(getString(pantry.isEmpty()?R.string.recipe_count:R.string.recipe_count_pantry,shown));
  if(shown==0)list.addView(text("לא נמצאו מתכונים. אפשר לשנות את הסינון או להוסיף מתכון חדש.",17));
 }
 private void details(Recipe r){
  LinearLayout c=column();c.addView(text(r.title,25));c.addView(text(r.category+(r.minutes>0?" • "+r.minutes+" דקות":""),15));
  if(!r.image.isEmpty()){ImageView im=new ImageView(this);c.addView(im,new LinearLayout.LayoutParams(-1,dp(220)));showImage(im,r.image);}
  c.addView(text("מצרכים",20));c.addView(text(r.ingredients.isEmpty()?"המתכון נשמר כתמונה או כקישור.":r.ingredients,17));
  c.addView(text("אופן ההכנה",20));c.addView(text(r.steps.isEmpty()?"ראו תמונה או קישור למקור.":r.steps,17));
  if(!r.url.isEmpty())button(c,"פתיחת המקור ברשת",()->openUrl(r.url));
  AlertDialog d=new AlertDialog.Builder(this).setView(scroll(c)).setNegativeButton("סגירה",null).create();
  button(c,r.favorite?"★ הסרה ממועדפים":"☆ הוספה למועדפים",()->{r.favorite=!r.favorite;store.save(r);refresh();d.dismiss();details(r);});
  button(c,"עריכת המתכון",()->{d.dismiss();edit(r);});
  button(c,"שיתוף המתכון",()->{Intent i=new Intent(Intent.ACTION_SEND);i.setType("text/plain");i.putExtra(Intent.EXTRA_TEXT,r.title+"\n\n"+r.ingredients+"\n\n"+r.steps+"\n"+r.url);startActivity(Intent.createChooser(i,"שיתוף מתכון"));});
  button(c,"מחיקת המתכון",()->new AlertDialog.Builder(this).setTitle("למחוק את המתכון?").setMessage(r.title).setNegativeButton("ביטול",null).setPositiveButton("מחיקה",(a,b)->{store.delete(r.id);refresh();d.dismiss();}).show());
  d.show();
 }
 private void showImage(ImageView im,String name){
  try{
   File f=new File(getFilesDir(),name);
   if(!f.getCanonicalPath().startsWith(getFilesDir().getCanonicalPath()+File.separator))return;
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);o.inSampleSize=1;while(o.outWidth/o.inSampleSize>1200||o.outHeight/o.inSampleSize>1200)o.inSampleSize*=2;o.inJustDecodeBounds=false;
   im.setImageBitmap(BitmapFactory.decodeFile(f.getPath(),o));im.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
  }catch(IOException e){toast("התמונה אינה זמינה");}
 }
 private void edit(Recipe r){
  editing=r;selectedImage=r.image;
  LinearLayout c=column();eTitle=field(c,"שם המתכון *",r.title,false);
  c.addView(text("קטגוריה",14));eCategory=new Spinner(this);String[] options=Arrays.copyOfRange(categories,1,categories.length);eCategory.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,options));c.addView(eCategory);for(int i=0;i<options.length;i++)if(options[i].equals(r.category))eCategory.setSelection(i);
  eMinutes=field(c,"זמן הכנה בדקות",r.minutes==0?"":String.valueOf(r.minutes),false);eMinutes.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
  eIngredients=field(c,"מצרכים — שם אחד בכל שורה, ללא כמויות",r.ingredients,true);
  c.addView(text("למשל: קמח, חלב, ביצה. כמויות אפשר לציין בהוראות ההכנה. אפשר להזין כל מצרך אישי.",13));
  button(c,"בחירה מרשימת מצרכים",()->{
   String[] names={"עגבנייה","מלפפון","בצל","תפוח אדמה","גזר","פלפל","שום","לימון","ביצה","חלב","גבינה","קמח","סוכר","מלח","שמן זית","אורז","פסטה","עדשים","עוף","טונה","אבקת אפייה"};
   Set<String> existing=IngredientMatcher.parse(eIngredients.getText().toString());boolean[] checked=new boolean[names.length];for(int i=0;i<names.length;i++)checked[i]=existing.contains(names[i]);
   new AlertDialog.Builder(this).setTitle("מצרכים מובנים").setMultiChoiceItems(names,checked,(d,i,b)->checked[i]=b).setNegativeButton("ביטול",null).setPositiveButton("עדכון הרשימה",(d,w)->{
    Set<String> merged=IngredientMatcher.parse(eIngredients.getText().toString());for(int i=0;i<names.length;i++){if(checked[i])merged.add(names[i]);else merged.remove(names[i]);}eIngredients.setText(String.join("\n",merged));
   }).show();
  });
  eSteps=field(c,"אופן ההכנה והכמויות",r.steps,true);
  eUrl=field(c,"קישור למתכון באינטרנט (לא חובה)",r.url,false);eUrl.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
  editPreview=new ImageView(this);c.addView(editPreview,new LinearLayout.LayoutParams(-1,dp(150)));if(!selectedImage.isEmpty())showImage(editPreview,selectedImage);
  button(c,"בחירת צילום / תמונת מתכון",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,21);});
  button(c,"הסרת תמונה",()->{selectedImage="";editPreview.setImageDrawable(null);});
  editor=new AlertDialog.Builder(this).setTitle(r.title.isEmpty()?"מתכון חדש":"עריכת מתכון").setView(scroll(c)).setNegativeButton("ביטול",null).setPositiveButton("שמירה",null).create();
  editor.setOnDismissListener(x->{editor=null;editPreview=null;editing=null;});
  editor.setOnShowListener(x->editor.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->saveEditor()));editor.show();
 }
 private Recipe draft(){
  Recipe r=Recipe.from(safeJson(editing));r.title=eTitle.getText().toString().trim();r.ingredients=eIngredients.getText().toString().trim();r.steps=eSteps.getText().toString().trim();r.url=eUrl.getText().toString().trim();r.category=eCategory.getSelectedItem().toString();r.image=selectedImage;
  try{r.minutes=Integer.parseInt(eMinutes.getText().toString());}catch(NumberFormatException e){r.minutes=0;}return r;
 }
 private JSONObject safeJson(Recipe r){try{return r.json();}catch(JSONException e){throw new IllegalStateException(e);}}
 private void saveEditor(){
  Recipe r=draft();if(r.title.isEmpty()){eTitle.setError("יש להזין שם");return;}
  String mins=eMinutes.getText().toString().trim();if(!mins.isEmpty())try{int n=Integer.parseInt(mins);if(n<0||n>10080)throw new NumberFormatException();}catch(NumberFormatException ex){eMinutes.setError("יש להזין מספר בין 0 ל־10080");return;}
  if(!r.url.isEmpty()&&!validUrl(r.url)){eUrl.setError("יש להזין קישור שמתחיל ב־https:// או http://");return;}
  if(r.image.isEmpty()&&r.url.isEmpty()&&(r.ingredients.isEmpty()||r.steps.isEmpty())){toast("יש להוסיף מצרכים והוראות, או תמונת מתכון, או קישור למקור");return;}
  store.save(r);editor.dismiss();refresh();toast("המתכון נשמר");
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);if(request!=21||result!=RESULT_OK||data==null||data.getData()==null||editPreview==null)return;
  String name="recipe_"+UUID.randomUUID()+".img";File f=new File(getFilesDir(),name);
  try(InputStream in=getContentResolver().openInputStream(data.getData());OutputStream out=new FileOutputStream(f)){
   if(in==null)throw new IOException();byte[] b=new byte[8192];int n,total=0;while((n=in.read(b))!=-1){total+=n;if(total>15*1024*1024)throw new IOException("התמונה גדולה מ־15MB");out.write(b,0,n);}
   BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);if(o.outWidth<=0)throw new IOException("קובץ התמונה אינו תקין");
   selectedImage=name;showImage(editPreview,name);
  }catch(Exception e){f.delete();toast("לא ניתן לטעון תמונה: "+e.getMessage());}
 }
 private void pantryDialog(){LinearLayout c=column();EditText e=field(c,"מה יש בבית? שם מצרך בכל שורה או מופרד בפסיק",pantry,true);c.addView(text("ההתאמה היא לפי שם מדויק: השתמשו באותו שם במתכון ובמלאי, למשל ביצה. מתכוני תמונה וקישורים דורשים הזנת מצרכים כדי להשתתף בהתאמה.",14));new AlertDialog.Builder(this).setTitle("מה אפשר להכין?").setView(c).setPositiveButton("מציאת מתכונים",(d,w)->{pantry=e.getText().toString().trim();refresh();}).setNeutralButton("ניקוי",(d,w)->{pantry="";refresh();}).setNegativeButton("ביטול",null).show();}
 private boolean validUrl(String s){Uri u=Uri.parse(s);return ("https".equals(u.getScheme())||"http".equals(u.getScheme()))&&u.getHost()!=null&&!u.getHost().isEmpty();}
 private void openUrl(String url){if(!validUrl(url)){toast("קישור לא תקין");return;}try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){toast("לא נמצא דפדפן במכשיר");}}
 private void webDialog(){LinearLayout c=column();EditText q=field(c,"מה מחפשים?","",false);c.addView(text("החיפוש ייפתח בדפדפן. לשמירת תוצאה חזרו לכאן ובחרו שמירת קישור, והדביקו את כתובת המתכון. אין העתקה אוטומטית של תוכן האתר.",15));new AlertDialog.Builder(this).setTitle("מתכונים מהאינטרנט").setView(c).setPositiveButton("חיפוש",(d,w)->openUrl("https://www.google.com/search?q="+Uri.encode("מתכון "+q.getText()))).setNeutralButton("שמירת קישור",(d,w)->{Recipe r=new Recipe();r.favorite=true;edit(r);}).setNegativeButton("סגירה",null).show();}
 private void cloudDialog(){
  if(busy){toast("פעולת גיבוי מתבצעת, יש להמתין");return;}
  if(cloud!=null){new AlertDialog.Builder(this).setTitle("גיבוי לחשבון שלך").setItems(new String[]{"העלאת גיבוי — מחליף את הגיבוי בענן","שחזור — מיזוג עם המתכונים במכשיר","התנתקות"},(d,n)->{
   if(n==2){cloud=null;toast("התנתקת. המתכונים המקומיים נשארו במכשיר.");return;}
   new AlertDialog.Builder(this).setTitle(n==0?"להחליף את הגיבוי בענן?":"למזג את הגיבוי עם המכשיר?").setMessage("הגיבוי כולל טקסט וקישורים, ללא קובצי תמונה. בשחזור מתכון בעל אותו מזהה יוחלף בגרסת הענן והתמונה המקומית שלו תוסר. מתכונים אחרים נשארים. המכשיר משתמש בספר מתכונים מקומי משותף לכל החשבונות; זהו גיבוי ידני, ללא סנכרון אוטומטי.").setNegativeButton("ביטול",null).setPositiveButton("המשך",(a,b)->backup(n==0)).show();
  }).setNegativeButton("סגירה",null).show();return;}
  LinearLayout c=column();c.addView(text("יש להגדיר Firebase לפי ההוראות המצורפות. אפשר להשתמש בכל יתר האפליקציה ללא חשבון. הגיבוי פרטי לחשבון; הספר המקומי שייך למכשיר.",14));
  EditText key=field(c,"Firebase Web API Key",getPreferences(0).getString("key",""),false);
  EditText base=field(c,"Realtime Database URL",getPreferences(0).getString("base",""),false);
  EditText email=field(c,"דוא״ל","",false);email.setInputType(33);
  EditText pass=field(c,"סיסמה — לפחות 8 תווים","",false);pass.setInputType(129);
  CheckBox register=new CheckBox(this);register.setText("יצירת חשבון חדש");c.addView(register);
  AlertDialog d=new AlertDialog.Builder(this).setTitle("כניסה וגיבוי").setView(scroll(c)).setNegativeButton("ביטול",null).setPositiveButton("התחברות",null).create();
  d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{
   String k=key.getText().toString().trim(),db=base.getText().toString().trim(),em=email.getText().toString().trim(),pw=pass.getText().toString();boolean reg=register.isChecked();
   if(k.isEmpty()||!android.util.Patterns.EMAIL_ADDRESS.matcher(em).matches()||pw.length()<8){toast("יש להזין הגדרות, דוא״ל תקין וסיסמה של 8 תווים לפחות");return;}
   final CloudClient client;try{client=new CloudClient(k,db);}catch(Exception e){toast(e.getMessage());return;}
   if(busy)return;busy=true;d.getButton(-1).setEnabled(false);
   worker.execute(()->{try{client.login(em,pw,reg);runOnUiThread(()->{busy=false;cloud=client;getPreferences(0).edit().putString("key",k).putString("base",db).apply();d.dismiss();toast("התחברת. פתח חשבון וגיבוי לביצוע גיבוי או שחזור.");});}catch(Exception e){runOnUiThread(()->{busy=false;if(d.isShowing())d.getButton(-1).setEnabled(true);toast("הכניסה נכשלה: "+e.getMessage());});}});
  }));d.show();
 }
 private void backup(boolean upload){
  if(busy)return;final CloudClient client=cloud;if(client==null)return;final JSONArray rows=new JSONArray();
  if(upload)for(Recipe r:store.all()){JSONObject j=safeJson(r);try{j.put("image","");}catch(JSONException ignored){}rows.put(j);}
  busy=true;toast(upload?"מעלה גיבוי…":"מוריד גיבוי…");
  worker.execute(()->{try{if(upload)client.upload(rows);else store.merge(client.download());runOnUiThread(()->{busy=false;refresh();toast(upload?"הגיבוי נשמר בענן":"הגיבוי מוזג למכשיר");});}catch(Exception e){runOnUiThread(()->{busy=false;toast("הפעולה נכשלה: "+e.getMessage()+". במקרה של פקיעת החיבור, התחבר מחדש.");});}});
 }
 @Override protected void onSaveInstanceState(Bundle out){super.onSaveInstanceState(out);out.putString("pantry",pantry);out.putString("query",search.getText().toString());out.putInt("category",category.getSelectedItemPosition());out.putBoolean("favorites",favorites.isChecked());if(editor!=null&&editing!=null)out.putString("draft",safeJson(draft()).toString());}
 @Override protected void onDestroy(){super.onDestroy();worker.shutdown();/* Do not close the store while an in-flight restore may be using it. */}
}
