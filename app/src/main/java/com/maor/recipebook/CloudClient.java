package com.maor.recipebook;
import org.json.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
public class CloudClient {
 private String key,base,token="",uid="";
 public CloudClient(String key,String base){
  this.key=key.trim(); this.base=base.trim().replaceAll("/+$","");
  URI uri=URI.create(this.base);
  String host=uri.getHost();
  if(!"https".equals(uri.getScheme())||host==null||!(host.endsWith(".firebaseio.com")||host.endsWith(".firebasedatabase.app"))||uri.getRawQuery()!=null||uri.getUserInfo()!=null||!(uri.getPath()==null||uri.getPath().isEmpty()))throw new IllegalArgumentException("יש להזין כתובת בסיס HTTPS של Firebase Realtime Database");
 }
 public void login(String email,String password,boolean register) throws Exception {
  JSONObject body=new JSONObject().put("email",email).put("password",password).put("returnSecureToken",true);
  String method=register?"signUp":"signInWithPassword";
  JSONObject j=request("POST","https://identitytoolkit.googleapis.com/v1/accounts:"+method+"?key="+URLEncoder.encode(key,"UTF-8"),body.toString());
  token=j.getString("idToken");uid=j.getString("localId");
 }
 public void upload(JSONArray recipes) throws Exception {request("PUT",address(),new JSONObject().put("recipes",recipes).put("savedAt",System.currentTimeMillis()).toString());}
 public JSONArray download() throws Exception {JSONObject j=request("GET",address(),null);if(!j.has("savedAt"))throw new IOException("לא נמצא גיבוי בחשבון הזה");return j.has("recipes")?j.getJSONArray("recipes"):new JSONArray();}
 private String address() throws Exception {if(token.isEmpty())throw new IOException("יש להתחבר מחדש");return base+"/users/"+uid+"/backup.json?auth="+URLEncoder.encode(token,"UTF-8");}
 private JSONObject request(String method,String address,String body) throws Exception {
  HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setRequestMethod(method);c.setConnectTimeout(15000);c.setReadTimeout(20000);c.setInstanceFollowRedirects(false);
  try{
   if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json; charset=UTF-8");try(OutputStream o=c.getOutputStream()){o.write(body.getBytes(StandardCharsets.UTF_8));}}
   int status=c.getResponseCode();InputStream stream=status>=200&&status<300?c.getInputStream():c.getErrorStream();
   if(stream==null)throw new IOException("שגיאת שרת: "+status);
   String response;try(InputStream in=stream;ByteArrayOutputStream bytes=new ByteArrayOutputStream()){byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1){if(bytes.size()+n>5_000_000)throw new IOException("הגיבוי גדול מדי");bytes.write(b,0,n);}response=bytes.toString("UTF-8");}
   if(status<200||status>=300){String message="שגיאת שרת "+status;try{message=new JSONObject(response).getJSONObject("error").optString("message",message);}catch(JSONException ignored){}throw new IOException(message);}
   return "null".equals(response)?new JSONObject():new JSONObject(response);
  }finally{c.disconnect();}
 }
}
