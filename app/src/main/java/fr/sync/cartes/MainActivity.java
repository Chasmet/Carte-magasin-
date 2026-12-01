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
 private Updater updater;
 private static final int SCAN=49374, PHOTO=42, EXPORT=43, IMPORT=44;
 private final String[] formats={"CODE_128","EAN_13","EAN_8","UPC_A","UPC_E","CODE_39","CODE_93","ITF","CODABAR","QR_CODE","DATA_MATRIX","AZTEC","PDF_417"};
 private final String[] stores={"Carrefour","E.Leclerc","Auchan","Intermarché","Lidl","Aldi","Super U","Monoprix","Casino","Franprix","Decathlon","Intersport","IKEA","Leroy Merlin","Castorama","Boulanger","Fnac","Darty","Sephora","Yves Rocher","Picard","Action","McDonald's","Autre"};
 @Override public void onCreate(Bundle b){
  super.onCreate(b); setContentView(R.layout.activity_main);
  list=findViewById(R.id.cards); search=findViewById(R.id.search); count=findViewById(R.id.count);
  try{cards=new JSONArray(getSharedPreferences("cards",0).getString("data","[]"));}catch(Exception e){toast("Impossible de lire les cartes.");}
  findViewById(R.id.add).setOnClickListener(v->add());
  findViewById(R.id.settings).setOnClickListener(v->settings());
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){render();} public void afterTextChanged(Editable e){}});
  updater=new Updater(this); render();
 }
 @Override protected void onResume(){super.onResume();if(updater!=null)updater.auto();}
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 private void save(){getSharedPreferences("cards",0).edit().putString("data",cards.toString()).apply();render();}
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(18));return d;}
 private void render(){
  list.removeAllViews(); String q=search.getText().toString().toLowerCase(Locale.ROOT); int shown=0;
  ArrayList<JSONObject> ordered=new ArrayList<>();for(int i=0;i<cards.length();i++){JSONObject c=cards.optJSONObject(i);if(c!=null)ordered.add(c);}
  Collections.sort(ordered,(a,b)->{int fav=Boolean.compare(b.optBoolean("favorite"),a.optBoolean("favorite"));return fav!=0?fav:a.optString("name").compareToIgnoreCase(b.optString("name"));});
  for(JSONObject c:ordered){String name=c.optString("name"),code=c.optString("code");if(!name.toLowerCase(Locale.ROOT).contains(q)&&!code.toLowerCase(Locale.ROOT).contains(q))continue;shown++;
   LinearLayout tile=new LinearLayout(this);tile.setOrientation(1);tile.setPadding(dp(18),dp(15),dp(18),dp(15));int[] colors={0xff102c35,0xff086e65,0xff36548b,0xff7a3656,0xff6e4b21};tile.setBackground(bg(colors[(name.hashCode() & 0x7fffffff)%colors.length]));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);list.addView(tile,lp);
   TextView title=text((c.optBoolean("favorite")?"★  ":"")+name,23,Color.WHITE);title.setTypeface(null,1);tile.addView(title);
   tile.addView(text("Carte de fidélité   •   "+code.substring(Math.max(0,code.length()-Math.min(4,code.length()))),14,0xffe3eeee));
   tile.setOnClickListener(v->display(c));tile.setOnLongClickListener(v->{options(c);return true;});
  }
  count.setText(shown+" carte"+(shown==1?"":"s"));if(shown==0){TextView empty=text(cards.length()==0?"Toutes vos cartes au même endroit.\nAppuyez sur Ajouter pour commencer.":"Aucun résultat",18,0xff385760);empty.setPadding(dp(12),dp(32),dp(12),dp(12));list.addView(empty);}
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
   String n=name.getText().toString().trim(),value=code.getText().toString().trim(),f=fmt.getSelectedItem().toString();if(n.isEmpty()||value.isEmpty())throw new Exception("Renseignez le magasin et le code.");encode(value,f,500,200);
   JSONObject c=old==null?new JSONObject():old;c.put("name",n).put("code",value).put("format",f);if(old==null){c.put("id",UUID.randomUUID().toString()).put("favorite",false);cards.put(c);}save();dialog.dismiss();
  }catch(Exception e){toast("Vérifiez le numéro et le format du code-barres.");}}));dialog.show();
 }
 private BitMatrix encode(String value,String f,int w,int h)throws WriterException{
  return new MultiFormatWriter().encode(value,BarcodeFormat.valueOf(f),w,h);
 }
 private Bitmap bitmap(BitMatrix matrix){int w=matrix.getWidth(),h=matrix.getHeight();int[] a=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++)a[y*w+x]=matrix.get(x,y)?Color.BLACK:Color.WHITE;return Bitmap.createBitmap(a,w,h,Bitmap.Config.ARGB_8888);}
 private void display(JSONObject c){
  LinearLayout view=new LinearLayout(this);view.setOrientation(1);view.setPadding(dp(16),dp(18),dp(16),dp(18));view.setBackgroundColor(Color.WHITE);
  try{String f=c.optString("format");boolean square=f.equals("QR_CODE")||f.equals("DATA_MATRIX")||f.equals("AZTEC");ImageView image=new ImageView(this);int w=900;image.setImageBitmap(bitmap(encode(c.optString("code"),f,w,square?w:300)));image.setScaleType(ImageView.ScaleType.FIT_CENTER);view.addView(image,new LinearLayout.LayoutParams(-1,dp(square?300:170)));}catch(Exception e){view.addView(text("Code non affichable",18,Color.BLACK));}
  TextView number=text(c.optString("code"),18,Color.BLACK);number.setGravity(Gravity.CENTER);number.setTextIsSelectable(true);view.addView(number);
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle(c.optString("name")).setView(view).setNegativeButton("Fermer",null).setNeutralButton("Options",(d,i)->options(c)).setPositiveButton("Copier",(d,i)->{((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Carte",c.optString("code")));toast("Numéro copié");}).create();dialog.show();Window w=dialog.getWindow();if(w!=null){WindowManager.LayoutParams p=w.getAttributes();p.screenBrightness=1f;w.setAttributes(p);w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);}
 }
 private void options(JSONObject c){new AlertDialog.Builder(this).setTitle(c.optString("name")).setItems(new String[]{c.optBoolean("favorite")?"Retirer des favoris":"Ajouter aux favoris","Modifier","Supprimer"},(d,i)->{if(i==0){try{c.put("favorite",!c.optBoolean("favorite"));save();}catch(Exception e){toast("Erreur");}}else if(i==1)editor(c,c.optString("code"),c.optString("format"));else new AlertDialog.Builder(this).setMessage("Supprimer cette carte ?").setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(a,b)->{JSONArray n=new JSONArray();for(int k=0;k<cards.length();k++)if(cards.optJSONObject(k)!=c)n.put(cards.optJSONObject(k));cards=n;save();}).show();}).show();}
 private void settings(){new AlertDialog.Builder(this).setTitle("Réglages · Sync").setItems(new String[]{"Sauvegarder mes cartes","Restaurer une sauvegarde","Vérifier les mises à jour","Confidentialité"},(d,i)->{if(i==0){Intent t=new Intent(Intent.ACTION_CREATE_DOCUMENT);t.setType("application/json");t.putExtra(Intent.EXTRA_TITLE,"sync-cartes.json");startActivityForResult(t,EXPORT);}else if(i==1){Intent t=new Intent(Intent.ACTION_OPEN_DOCUMENT);t.setType("application/json");startActivityForResult(t,IMPORT);}else if(i==2)updater.check(true);else new AlertDialog.Builder(this).setTitle("Confidentialité").setMessage("Vos cartes restent sur votre téléphone. Aucun compte, aucune publicité, aucun outil de suivi. Internet sert uniquement à rechercher et télécharger les mises à jour GitHub. Les sauvegardes sont des fichiers JSON non chiffrés : conservez-les en lieu sûr.").setPositiveButton("Fermer",null).show();}).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  IntentResult scan=IntentIntegrator.parseActivityResult(request,result,data);if(scan!=null){if(scan.getContents()!=null)editor(null,scan.getContents(),scan.getFormatName());return;}
  if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri uri=data.getData();
  if(request==EXPORT){try(OutputStream out=getContentResolver().openOutputStream(uri)){out.write(cards.toString().getBytes("UTF-8"));toast("Sauvegarde enregistrée");}catch(Exception e){toast("Erreur de sauvegarde");}}
  if(request==IMPORT){try(InputStream in=getContentResolver().openInputStream(uri)){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(out.size()+n>4000000)throw new IOException();out.write(buf,0,n);}JSONArray imported=new JSONArray(out.toString("UTF-8"));JSONArray valid=new JSONArray();for(int j=0;j<imported.length();j++){JSONObject c=imported.getJSONObject(j);if(c.getString("name").trim().isEmpty())throw new IOException();encode(c.getString("code"),c.getString("format"),500,200);valid.put(c);}new AlertDialog.Builder(this).setMessage("Restaurer "+valid.length()+" cartes ? Les cartes actuelles seront remplacées.").setNegativeButton("Annuler",null).setPositiveButton("Restaurer",(a,b)->{cards=valid;save();}).show();}catch(Exception e){toast("Fichier de sauvegarde invalide");}}
  if(request==PHOTO){new Thread(()->{try{BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}opt.inSampleSize=1;while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>2200)opt.inSampleSize*=2;opt.inJustDecodeBounds=false;Bitmap image;try(InputStream in=getContentResolver().openInputStream(uri)){image=BitmapFactory.decodeStream(in,null,opt);}int w=image.getWidth(),h=image.getHeight();int[] pixels=new int[w*h];image.getPixels(pixels,0,w,0,0,w,h);RGBLuminanceSource src=new RGBLuminanceSource(w,h,pixels);Map<DecodeHintType,Object> hints=new EnumMap<>(DecodeHintType.class);hints.put(DecodeHintType.TRY_HARDER,true);Result r=new MultiFormatReader().decode(new BinaryBitmap(new HybridBinarizer(src)),hints);runOnUiThread(()->editor(null,r.getText(),r.getBarcodeFormat().name()));}catch(Exception e){runOnUiThread(()->toast("Aucun code lisible dans cette image."));}}).start();}
 }
}
