package ru.demakov.egecalc;
import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import android.text.InputType;
import org.json.JSONArray;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
 private static final String[] KEYS={"math","rus","inform","social","chemistry","physics","eng","geo"};
 private static final String[] LABELS={"Математика *","Русский язык *","Информатика","Обществознание","Химия","Физика","Иностранный язык","География"};
 private final EditText[] fields=new EditText[KEYS.length];
 private LinearLayout content, results;
 private TextView status;
 private Button submit;
 private final int accent=Color.parseColor("#244D78");
 private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 private GradientDrawable shape(int color, int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
 private TextView label(String s,int size,int color){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);return v;}
 private void gap(LinearLayout parent,int h){android.view.View v=new android.view.View(this);parent.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
 @Override public void onCreate(Bundle saved){super.onCreate(saved);
  getWindow().setStatusBarColor(Color.parseColor("#244D78")); getWindow().setNavigationBarColor(Color.parseColor("#244D78"));
  ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(Color.parseColor("#F3F6FB"));
  content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setPadding(dp(22),dp(26),dp(22),dp(36));scroll.addView(content);setContentView(scroll);
  TextView overline=label("НТИ УРФУ  /  ПОСТУПЛЕНИЕ",13,accent);overline.setTypeface(null,Typeface.BOLD);content.addView(overline);gap(content,12);
  TextView title=label("ЕГЭ · Навигатор",30,accent);title.setTypeface(null,Typeface.BOLD);content.addView(title);gap(content,8);
  TextView intro=label("Введите баллы от 0 до 100. Русский язык и математика обязательны; остальные предметы можно оставить пустыми.",16,Color.rgb(76,84,95));content.addView(intro);gap(content,20);
  TextView who=label("Демаков Дмитрий Максимович\nТ-433901-НТ",14,accent);content.addView(who);gap(content,22);
  for(int i=0;i<KEYS.length;i++){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(14),dp(5),dp(8),dp(5));row.setBackground(shape(Color.WHITE,14));
   TextView caption=label(LABELS[i],16,Color.rgb(36,43,53));row.addView(caption,new LinearLayout.LayoutParams(0,-2,1));
   EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_NUMBER);input.setTextSize(18);input.setGravity(Gravity.CENTER);input.setHint("0–100");input.setContentDescription(LABELS[i]);input.setSelectAllOnFocus(true); fields[i]=input;row.addView(input,new LinearLayout.LayoutParams(dp(96),dp(55)));content.addView(row);gap(content,8);
  }
  gap(content,12);submit=new Button(this);submit.setText("Показать направления");submit.setAllCaps(false);submit.setTextSize(17);submit.setTextColor(Color.WHITE);submit.setBackgroundTintList(android.content.res.ColorStateList.valueOf(accent));content.addView(submit,new LinearLayout.LayoutParams(-1,dp(54)));
  gap(content,18);status=label("Результаты появятся здесь после запроса.",15,Color.rgb(76,84,95));content.addView(status);gap(content,10);results=new LinearLayout(this);results.setOrientation(LinearLayout.VERTICAL);content.addView(results);
  submit.setOnClickListener(v -> calculate());
 }
 private void calculate(){
  JSONObject scores=new JSONObject(); boolean valid=true; EditText first=null;
  for(int i=0;i<fields.length;i++){
   String raw=fields[i].getText().toString().trim();fields[i].setError(null);
   if(raw.isEmpty() && i<2){fields[i].setError("Обязательное поле");if(first==null)first=fields[i];valid=false;continue;}
   int number=0;
   if(!raw.isEmpty()){try { number=Integer.parseInt(raw); if(number<0||number>100)throw new NumberFormatException(); } catch(NumberFormatException e){fields[i].setError("Введите целое число от 0 до 100");if(first==null)first=fields[i];valid=false;continue;}}
   try{scores.put(KEYS[i],number);}catch(Exception e){throw new IllegalStateException(e);}
  }
  if(!valid){if(first!=null)first.requestFocus();return;}
  ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(submit.getWindowToken(),0);
  submit.setEnabled(false);results.removeAllViews();status.setText("Загружаем направления…");
  new Thread(() -> request(scores)).start();
 }
 private void request(JSONObject scores){HttpURLConnection connection=null;
  try{
   connection=(HttpURLConnection)new URL("https://nti.urfu.ru/ege-calc/json").openConnection();connection.setRequestMethod("POST");connection.setConnectTimeout(15000);connection.setReadTimeout(20000);connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json; charset=utf-8");connection.setRequestProperty("Accept","application/json");
   byte[] body=scores.toString().getBytes(StandardCharsets.UTF_8);connection.setFixedLengthStreamingMode(body.length);try(java.io.OutputStream out=connection.getOutputStream()){out.write(body);}
   int code=connection.getResponseCode();if(code<200||code>=300)throw new java.io.IOException("HTTP "+code);
   ByteArrayOutputStream bytes=new ByteArrayOutputStream();try(InputStream in=connection.getInputStream()){byte[] buffer=new byte[8192];int count;while((count=in.read(buffer))!=-1)bytes.write(buffer,0,count);}
   JSONArray data=new JSONArray(bytes.toString("UTF-8"));java.util.ArrayList<String> names=new java.util.ArrayList<>();
   for(int i=0;i<data.length();i++){JSONObject item=data.getJSONObject(i);String n=item.optString("specialty_name","").trim();if(!n.isEmpty())names.add(n);}
   runOnUiThread(() -> showResults(names));
  }catch(Exception e){runOnUiThread(() -> {if(isFinishing()||isDestroyed())return;submit.setEnabled(true);status.setText("Не удалось получить результаты. Проверьте интернет и повторите попытку.");});}
  finally{if(connection!=null)connection.disconnect();}
 }
 private void showResults(java.util.List<String> names){if(isFinishing()||isDestroyed())return;submit.setEnabled(true);results.removeAllViews();
  if(names.isEmpty()){status.setText("Подходящих направлений не найдено.");return;}
  status.setText("Подходящие направления: "+names.size());
  for(String name:names){TextView item=label(name,16,Color.rgb(36,43,53));item.setPadding(dp(16),dp(16),dp(16),dp(16));item.setBackground(shape(Color.WHITE,14));results.addView(item,new LinearLayout.LayoutParams(-1,-2));gap(results,8);}
 }
}