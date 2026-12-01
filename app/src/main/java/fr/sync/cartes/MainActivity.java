package fr.sync.cartes;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import com.google.zxing.*;
import com.google.zxing.common.*;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import org.json.*;
import java.util.*;
import java.io.*;

public class MainActivity extends Activity {
 private JSONArray cards=new JSONArray();
 private LinearLayout list;
 private EditText search;
 private TextView count;
 private boolean historyMode=false;
 private int themeMode=0;
 private final HashMap<String,Bitmap> logos=new HashMap<>();
 private TextView homeTab,historyTab;
 private static final int SCAN=49374, PHOTO=42, EXPORT=43, IMPORT=44;
 private final String[] formats={"CODE_128","EAN_13","EAN_8","UPC_A","UPC_E","CODE_39","CODE_93","ITF","CODABAR","QR_CODE","DATA_MATRIX","AZTEC","PDF_417"};
 private final String[] stores={"Carrefour","E.Leclerc","Auchan","Intermarché","Lidl","Aldi","Super U","Monoprix","Casino","Franprix","Decathlon","Intersport","IKEA","Leroy Merlin","Castorama","Boulanger","Fnac","Darty","Sephora","Yves Rocher","Picard","Action","McDonald's","Autre"};
 @Override public void onCreate(Bundle b){
  themeMode=getSharedPreferences("appearance",0).getInt("theme",0);
  if(themeMode==2)setTheme(R.style.AppThemeDark);else if(themeMode==1)setTheme(R.style.AppThemeClear);
  super.onCreate(b); setContentView(R.layout.activity_main);
  applySystemInsets(findViewById(R.id.root));
  list=findViewById(R.id.cards); search=findViewById(R.id.search); count=findViewById(R.id.count);
  try{cards=new JSONArray(getSharedPreferences("cards",0).getString("data","[]"));}catch(Exception e){toast("Impossible de lire les cartes.");}
  findViewById(R.id.add).setOnClickListener(v->add());
  findViewById(R.id.settings).setOnClickListener(v->settings());
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){render();} public void afterTextChanged(Editable e){}});
  homeTab=findViewById(R.id.home);historyTab=findViewById(R.id.history);
  homeTab.setOnClickListener(v->{historyMode=false;render();});
  historyTab.setOnClickListener(v->{historyMode=true;render();});
  findViewById(R.id.menu).setOnClickListener(v->settings());
  applyAppearance(); render();
 }
 private void applySystemInsets(View view){
  if(Build.VERSION.SDK_INT<35)return;
  final int l=view.getPaddingLeft(),t=view.getPaddingTop(),r=view.getPaddingRight(),b=view.getPaddingBottom();
  androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(view,(v,insets)->{
   androidx.core.graphics.Insets bars=insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars()|androidx.core.view.WindowInsetsCompat.Type.displayCutout());
   v.setPadding(l+bars.left,t+bars.top,r+bars.right,b+bars.bottom);
   return insets;
  });
  androidx.core.view.ViewCompat.requestApplyInsets(view);
 }
 private int surface(){return themeMode==2?0xff202c31:Color.WHITE;}
 private int page(){return themeMode==2?0xff10191d:themeMode==1?0xfff7f8fa:0xffedf5f5;}
 private int ink(){return themeMode==2?0xffedf7f8:themeMode==1?0xff172832:0xff073c48;}
 private int muted(){return themeMode==2?0xffaec4ca:0xff506773;}
 private int selected(){return themeMode==2?0xff23564f:themeMode==1?0xffe1f1f0:0xffc7efeb;}
 private int top(){return themeMode==2?0xff17262b:themeMode==1?0xffeef6f6:0xff03434d;}
 private int topInk(){return themeMode==1?0xff073c48:Color.WHITE;}
 private void applyAppearance(){
  if(themeMode==0)return;
  View root=findViewById(R.id.root),header=findViewById(R.id.header),nav=findViewById(R.id.nav);
  root.setBackgroundColor(page());header.setBackgroundColor(top());nav.setBackgroundColor(surface());
  ((TextView)findViewById(R.id.brand_title)).setTextColor(topInk());((TextView)findViewById(R.id.brand_subtitle)).setTextColor(topInk());((TextView)findViewById(R.id.menu)).setTextColor(topInk());
  TextView info=findViewById(R.id.info);info.setBackground(bg(selected()));info.setTextColor(ink());
  search.setBackground(bg(surface()));search.setTextColor(ink());search.setHintTextColor(muted());count.setTextColor(muted());
  homeTab.setTextColor(ink());historyTab.setTextColor(ink());((TextView)findViewById(R.id.settings)).setTextColor(ink());
  getWindow().setStatusBarColor(top());getWindow().setNavigationBarColor(top());
  if(themeMode==1){int flags=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;if(Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;if(Build.VERSION.SDK_INT>=23)getWindow().getDecorView().setSystemUiVisibility(flags);}
 }
 private void chooseTheme(){new AlertDialog.Builder(this).setTitle("Apparence").setSingleChoiceItems(new String[]{"Original · turquoise","Clair","Sombre"},themeMode,(d,i)->{getSharedPreferences("appearance",0).edit().putInt("theme",i).apply();d.dismiss();recreate();}).setNegativeButton("Annuler",null).show();}
 private String logoKey(String n){String k=java.text.Normalizer.normalize(n,java.text.Normalizer.Form.NFD).replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]","");
  if(k.startsWith("intermarche"))return "intermarche";if(k.startsWith("carrefour"))return "carrefour";if(k.startsWith("eleclerc")||k.equals("leclerc"))return "leclerc";if(k.startsWith("auchan"))return "auchan";if(k.equals("magasinsu")||k.equals("u")||k.equals("hyperu")||k.equals("uexpress"))return "superu";return k;
 }
 private void storeLogo(ImageView view,String name){String key=logoKey(name);Bitmap b=logos.get(key);if(!logos.containsKey(key)){try(InputStream in=getAssets().open("logos/"+key+".png")){b=BitmapFactory.decodeStream(in);}catch(Exception ignored){}logos.put(key,b);}
  if(b==null){view.setImageResource(R.drawable.ic_card);view.setContentDescription("Carte "+name);}else{view.setImageBitmap(b);view.setScaleType(ImageView.ScaleType.FIT_CENTER);view.setBackground(bg(Color.WHITE));view.setPadding(dp(6),dp(6),dp(6),dp(6));view.setContentDescription("Logo "+name);}
 }
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private void save(){getSharedPreferences("cards",0).edit().putString("data",cards.toString()).apply();render();}
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;}
 private GradientDrawable gradient(){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff00bba6,0xff007e79,0xff033947});d.setCornerRadius(dp(20));return d;}
 private TextView action(String label,int color,int fill,Runnable run){TextView v=text(label,15,color);v.setGravity(Gravity.CENTER);v.setTypeface(null,1);v.setPadding(dp(12),dp(13),dp(12),dp(13));v.setBackground(bg(fill));v.setMinHeight(dp(48));v.setOnClickListener(w->run.run());return v;}
 private void favorite(JSONObject c){try{c.put("favorite",!c.optBoolean("favorite"));save();}catch(Exception e){toast("Erreur");}}
 private void render(){
  list.removeAllViews(); if(homeTab!=null){homeTab.setBackground(bg(historyMode?surface():selected()));historyTab.setBackground(bg(historyMode?selected():surface()));} String q=search.getText().toString().toLowerCase(Locale.ROOT); int shown=0;
  ArrayList<JSONObject> ordered=new ArrayList<>();for(int i=0;i<cards.length();i++){JSONObject c=cards.optJSONObject(i);if(c!=null)ordered.add(c);}
  Collections.sort(ordered,(a,b)->{if(historyMode)return Long.compare(b.optLong("lastOpened"),a.optLong("lastOpened"));int fav=Boolean.compare(b.optBoolean("favorite"),a.optBoolean("favorite"));return fav!=0?fav:a.optString("name").compareToIgnoreCase(b.optString("name"));});
  for(JSONObject c:ordered){if(historyMode&&c.optLong("lastOpened")==0)continue;String name=c.optString("name"),code=c.optString("code");if(!name.toLowerCase(Locale.ROOT).contains(q)&&!code.toLowerCase(Locale.ROOT).contains(q))continue;shown++;
   LinearLayout tile=new LinearLayout(this);tile.setOrientation(0);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(12),dp(12),dp(8),dp(12));tile.setBackground(bg(surface()));tile.setElevation(dp(2));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(10);lp.topMargin=dp(2);list.addView(tile,lp);
   ImageView icon=new ImageView(this);storeLogo(icon,name);tile.addView(icon,new LinearLayout.LayoutParams(dp(80),dp(52)));
   LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.setPadding(dp(12),0,0,0);tile.addView(words,new LinearLayout.LayoutParams(0,-2,1));
   TextView title=text(name,18,ink());title.setTypeface(null,1);words.addView(title);
   words.addView(text("Carte de fidélité",13,muted()));
   TextView star=text(c.optBoolean("favorite")?"★":"☆",26,c.optBoolean("favorite")?0xff008e83:muted());star.setGravity(Gravity.CENTER);star.setContentDescription(c.optBoolean("favorite")?"Retirer des favoris":"Ajouter aux favoris");tile.addView(star,new LinearLayout.LayoutParams(dp(48),dp(48)));star.setOnClickListener(v->favorite(c));
   TextView next=text("›",24,ink());next.setGravity(Gravity.CENTER);tile.addView(next,new LinearLayout.LayoutParams(dp(18),-2));
   tile.setOnClickListener(v->display(c));tile.setOnLongClickListener(v->{options(c);return true;});

  }
  count.setText((historyMode?"Historique · ":"Mes cartes · ")+shown+" carte"+(shown==1?"":"s"));if(shown==0){TextView empty=text(historyMode?"Aucune carte consultée":cards.length()==0?"Toutes vos cartes au même endroit.\nAppuyez sur Ajouter pour commencer.":"Aucun résultat",18,muted());empty.setPadding(dp(12),dp(32),dp(12),dp(12));list.addView(empty);}
 }
 private void add(){new AlertDialog.Builder(this).setTitle("Ajouter une carte").setItems(new String[]{"Scanner avec la caméra","Importer une image ou capture","Saisir le numéro manuellement"},(d,i)->{if(i==0){new IntentIntegrator(this).setPrompt("Placez le code dans le cadre").setBeepEnabled(false).setOrientationLocked(false).initiateScan();}else if(i==1){Intent t=new Intent(Intent.ACTION_OPEN_DOCUMENT);t.setType("image/*");t.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(t,PHOTO);}else editor(null,"","CODE_128");}).show();}
 private void editor(JSONObject old,String scanned,String type){
  LinearLayout fields=new LinearLayout(this);fields.setOrientation(1);fields.setPadding(dp(20),dp(8),dp(20),dp(8));
  Spinner brands=new Spinner(this);brands.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,stores));fields.addView(brands);
  EditText name=new EditText(this);name.setHint("Nom de l'enseigne");if(old!=null)name.setText(old.optString("name"));fields.addView(name);
  brands.setSelection(stores.length-1);brands.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,View v,int pos,long id){if(pos<stores.length-1)name.setText(stores[pos]);}});
  EditText code=new EditText(this);code.setHint("Numéro ou contenu du code");code.setText(scanned);fields.addView(code);
  Spinner fmt=new Spinner(this);fmt.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,formats));int fi=Arrays.asList(formats).indexOf(type);fmt.setSelection(Math.max(0,fi));fields.addView(fmt);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(old==null?"Nouvelle carte":"Modifier la carte").setView(fields).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",null).create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(b->{try{
   String n=name.getText().toString().trim(),value=code.getText().toString(),f=fmt.getSelectedItem().toString();if(n.isEmpty()||value.isEmpty())throw new Exception("Renseignez le magasin et le code.");encode(value,f,500,200);
   JSONObject c=old==null?new JSONObject():old;c.put("name",n).put("code",value).put("format",f);if(old==null){c.put("id",UUID.randomUUID().toString()).put("favorite",false);cards.put(c);}save();dialog.dismiss();
  }catch(Exception e){toast("Vérifiez le numéro et le format du code-barres.");}}));dialog.show();
 }
 private BitMatrix encode(String value,String f,int w,int h)throws WriterException{
  return new MultiFormatWriter().encode(value,BarcodeFormat.valueOf(f),w,h);
 }
 private Bitmap bitmap(BitMatrix matrix){int w=matrix.getWidth(),h=matrix.getHeight();int[] a=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++)a[y*w+x]=matrix.get(x,y)?Color.BLACK:Color.WHITE;return Bitmap.createBitmap(a,w,h,Bitmap.Config.ARGB_8888);}
 private void display(JSONObject c){
  try{c.put("lastOpened",System.currentTimeMillis());save();}catch(Exception ignored){}
  Dialog dialog=new Dialog(this,themeMode==2?android.R.style.Theme_Material_NoActionBar:android.R.style.Theme_Material_Light_NoActionBar);
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(page());
  TextView back=action("‹   Carte de fidélité",topInk(),top(),()->dialog.dismiss());back.setGravity(Gravity.CENTER_VERTICAL);root.addView(back,new LinearLayout.LayoutParams(-1,dp(60)));
  ScrollView scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(16),dp(14),dp(16),dp(20));scroll.addView(body);
  LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setBackground(gradient());hero.setPadding(dp(22),dp(26),dp(22),dp(22));body.addView(hero,new LinearLayout.LayoutParams(-1,dp(150)));
  TextView heading=text(c.optString("name"),30,Color.WHITE);heading.setTypeface(null,1);hero.addView(heading);hero.addView(text("Carte de fidélité",17,Color.WHITE));
  ImageView symbol=new ImageView(this);storeLogo(symbol,c.optString("name"));LinearLayout.LayoutParams sym=new LinearLayout.LayoutParams(dp(74),dp(44));sym.gravity=Gravity.END;hero.addView(symbol,sym);
  LinearLayout scan=new LinearLayout(this);scan.setOrientation(1);scan.setPadding(dp(16),dp(18),dp(16),dp(18));scan.setBackground(bg(surface()));scan.setElevation(dp(2));LinearLayout.LayoutParams panel=new LinearLayout.LayoutParams(-1,-2);panel.topMargin=dp(14);body.addView(scan,panel);
  try{String f=c.optString("format");boolean square=f.equals("QR_CODE")||f.equals("DATA_MATRIX")||f.equals("AZTEC");ImageView image=new ImageView(this);int w=900;image.setImageBitmap(bitmap(encode(c.optString("code"),f,w,square?w:300)));image.setScaleType(ImageView.ScaleType.FIT_CENTER);image.setBackgroundColor(Color.WHITE);image.setContentDescription("Code à présenter en caisse");scan.addView(image,new LinearLayout.LayoutParams(-1,dp(square?280:155)));image.setOnClickListener(v->showCode(c));}catch(Exception e){scan.addView(text("Code non affichable",18,ink()));}
  scan.addView(text("N° d’adhérent",14,muted()));TextView number=text(c.optString("code"),20,ink());number.setTypeface(null,1);number.setTextIsSelectable(true);scan.addView(number);
  LinearLayout actions=new LinearLayout(this);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,-2);ap.topMargin=dp(16);body.addView(actions,ap);
  TextView copy=action("Copier",ink(),selected(),()->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Carte",c.optString("code")));toast("Numéro copié");});LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,-2,1);cp.rightMargin=dp(8);actions.addView(copy,cp);
  TextView fav=action(c.optBoolean("favorite")?"★ Favori":"☆ Favori",Color.WHITE,0xff00877e,()->favorite(c));fav.setOnClickListener(v->{favorite(c);fav.setText(c.optBoolean("favorite")?"★ Favori":"☆ Favori");});actions.addView(fav,new LinearLayout.LayoutParams(0,-2,1));
  addDetailAction(body,"Détails de la carte",ink(),()->new AlertDialog.Builder(this).setTitle(c.optString("name")).setMessage("Format : "+c.optString("format")+"\nNuméro : "+c.optString("code")).setPositiveButton("Fermer",null).show());
  addDetailAction(body,"Renommer / modifier",ink(),()->{dialog.dismiss();editor(c,c.optString("code"),c.optString("format"));});
  addDetailAction(body,"Supprimer la carte",themeMode==2?0xffffa69f:0xffb3261e,()->{dialog.dismiss();confirmDelete(c);});
  dialog.setContentView(root);dialog.show();applySystemInsets(root);Window w=dialog.getWindow();if(w!=null){w.setLayout(-1,-1);w.setStatusBarColor(top());w.setNavigationBarColor(top());if(themeMode==1&&Build.VERSION.SDK_INT>=23)w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|(Build.VERSION.SDK_INT>=26?View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR:0));WindowManager.LayoutParams a=w.getAttributes();a.screenBrightness=1f;w.setAttributes(a);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
 }
 private void addDetailAction(LinearLayout body,String label,int color,Runnable r){TextView t=action(label,color,surface(),r);t.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(10);body.addView(t,p);}
 private void showCode(JSONObject c){try{Dialog d=new Dialog(this,android.R.style.Theme_Material_Light_NoActionBar);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setPadding(dp(12),dp(18),dp(12),dp(18));l.setBackgroundColor(Color.WHITE);TextView title=text(c.optString("name"),24,0xff073c48);title.setGravity(Gravity.CENTER);l.addView(title);String f=c.optString("format");boolean sq=f.equals("QR_CODE")||f.equals("DATA_MATRIX")||f.equals("AZTEC");ImageView im=new ImageView(this);im.setImageBitmap(bitmap(encode(c.optString("code"),f,1000,sq?1000:350)));im.setScaleType(ImageView.ScaleType.FIT_CENTER);l.addView(im,new LinearLayout.LayoutParams(-1,dp(sq?320:210)));TextView n=text(c.optString("code"),20,Color.BLACK);n.setGravity(Gravity.CENTER);l.addView(n);l.addView(action("Fermer",Color.WHITE,0xff007e79,()->d.dismiss()),new LinearLayout.LayoutParams(-1,-2));d.setContentView(l);d.show();applySystemInsets(l);Window w=d.getWindow();if(w!=null){w.setLayout(-1,-1);WindowManager.LayoutParams a=w.getAttributes();a.screenBrightness=1;w.setAttributes(a);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}}catch(Exception e){toast("Code non affichable");}}
 private void confirmDelete(JSONObject c){new AlertDialog.Builder(this).setMessage("Supprimer cette carte ?").setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(a,b)->{JSONArray n=new JSONArray();for(int k=0;k<cards.length();k++)if(cards.optJSONObject(k)!=c)n.put(cards.optJSONObject(k));cards=n;save();}).show();}
 private void options(JSONObject c){new AlertDialog.Builder(this).setTitle(c.optString("name")).setItems(new String[]{c.optBoolean("favorite")?"Retirer des favoris":"Ajouter aux favoris","Modifier","Supprimer"},(d,i)->{if(i==0){try{c.put("favorite",!c.optBoolean("favorite"));save();}catch(Exception e){toast("Erreur");}}else if(i==1)editor(c,c.optString("code"),c.optString("format"));else new AlertDialog.Builder(this).setMessage("Supprimer cette carte ?").setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(a,b)->{JSONArray n=new JSONArray();for(int k=0;k<cards.length();k++)if(cards.optJSONObject(k)!=c)n.put(cards.optJSONObject(k));cards=n;save();}).show();}).show();}
 private void settings(){new AlertDialog.Builder(this).setTitle("Réglages · Sync").setItems(new String[]{"Sauvegarder mes cartes","Restaurer une sauvegarde","Mises à jour Google Play","Apparence : original, clair, sombre","Crédits des logos","Confidentialité"},(d,i)->{if(i==0){Intent t=new Intent(Intent.ACTION_CREATE_DOCUMENT);t.setType("application/json");t.putExtra(Intent.EXTRA_TITLE,"sync-cartes.json");startActivityForResult(t,EXPORT);}else if(i==1){Intent t=new Intent(Intent.ACTION_OPEN_DOCUMENT);t.setType("application/json");startActivityForResult(t,IMPORT);}else if(i==2)new AlertDialog.Builder(this).setTitle("Mises à jour").setMessage("Les mises à jour sont distribuées uniquement par Google Play.").setPositiveButton("Fermer",null).show();else if(i==3)chooseTheme();else if(i==4)showCredits();else new AlertDialog.Builder(this).setTitle("Confidentialité").setMessage("Vos cartes restent sur votre téléphone. Aucun compte, aucune publicité, aucun outil de suivi. L’application ne nécessite pas Internet. Les mises à jour sont gérées par Google Play. Les sauvegardes sont des fichiers JSON non chiffrés : conservez-les en lieu sûr.").setPositiveButton("Fermer",null).setNeutralButton("Politique en ligne",(a,z)->{try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://sync30.pntr.dev/confidentialite/cartes-fidelite.html")));}catch(ActivityNotFoundException e){toast("Aucun navigateur disponible");}}).show();}).show();}
 private void showCredits(){StringBuilder b=new StringBuilder("Les marques appartiennent à leurs propriétaires. Sync est indépendant des enseignes.\n\n");try(InputStream in=getAssets().open("logos/credits.txt")){byte[] a=new byte[4096];int n;while((n=in.read(a))!=-1)b.append(new String(a,0,n,"UTF-8"));}catch(Exception ignored){}new AlertDialog.Builder(this).setTitle("Crédits des logos").setMessage(b.toString()).setPositiveButton("Fermer",null).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  IntentResult scan=IntentIntegrator.parseActivityResult(request,result,data);if(scan!=null){if(scan.getContents()!=null)editor(null,scan.getContents(),scan.getFormatName());return;}
  if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();
  if(request==EXPORT){try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(cards.toString().getBytes("UTF-8"));toast("Sauvegarde enregistrée");}catch(Exception e){toast("Erreur de sauvegarde");}}
  if(request==IMPORT){try(InputStream in=getContentResolver().openInputStream(uri)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>4000000)throw new IOException();out.write(buf,0,n);}JSONArray imported=new JSONArray(out.toString("UTF-8"));JSONArray valid=new JSONArray();for(int j=0;j<imported.length();j++){JSONObject c=imported.getJSONObject(j);if(c.getString("name").trim().isEmpty())throw new IOException();encode(c.getString("code"),c.getString("format"),500,200);valid.put(c);}new AlertDialog.Builder(this).setMessage("Restaurer "+valid.length()+" cartes ? Les cartes actuelles seront remplacées.").setNegativeButton("Annuler",null).setPositiveButton("Restaurer",(a,b)->{cards=valid;save();}).show();}catch(Exception e){toast("Fichier de sauvegarde invalide");}}
  if(request==PHOTO){new Thread(()->{try{BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>2200)opt.inSampleSize*=2;opt.inJustDecodeBounds=false;Bitmap image;try(InputStream in=getContentResolver().openInputStream(uri)){image=BitmapFactory.decodeStream(in,null,opt);}int w=image.getWidth(),h=image.getHeight();int[] pixels=new int[w*h];image.getPixels(pixels,0,w,0,0,w,h);RGBLuminanceSource src=new RGBLuminanceSource(w,h,pixels);Map<DecodeHintType,Object> hints=new EnumMap<>(DecodeHintType.class);hints.put(DecodeHintType.TRY_HARDER,true);Result r=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(src)),hints);runOnUiThread(()->editor(null,r.getText(),r.getBarcodeFormat().name()));}catch(Exception e){runOnUiThread(()->toast("Aucun code lisible dans cette image."));}}).start();}
 }
}
