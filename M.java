package app.wb;
import android.content.ClipData;import android.app.Activity;import android.content.Intent;import android.net.Uri;import android.os.*;import android.webkit.*;
import android.graphics.*;import android.graphics.pdf.PdfRenderer;import android.util.Base64;import java.io.*;
public class M extends Activity{
 WebView w;ValueCallback<Uri[]> cb;byte[] pending;
 public void onCreate(Bundle b){super.onCreate(b);w=new WebView(this);setContentView(w);WebSettings s=w.getSettings();
  s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setDatabaseEnabled(true);s.setAllowFileAccess(true);s.setMediaPlaybackRequiresUserGesture(false);
  w.addJavascriptInterface(new Bridge(),"Android");w.addJavascriptInterface(new InkBridge(this),"AndroidInk");w.setWebViewClient(new WebViewClient());
  w.setWebChromeClient(new WebChromeClient(){public void onPermissionRequest(PermissionRequest q){ask=q;String[] need={"android.permission.CAMERA","android.permission.RECORD_AUDIO"};
   java.util.ArrayList<String> l=new java.util.ArrayList<String>();for(String r:q.getResources()){String n=r.equals(PermissionRequest.RESOURCE_VIDEO_CAPTURE)?need[0]:need[1];if(checkSelfPermission(n)!=0)l.add(n);}
   if(l.isEmpty())q.grant(q.getResources());else requestPermissions(l.toArray(new String[0]),9);}
  public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){
   if(cb!=null)cb.onReceiveValue(null);cb=c;try{Intent in=p.createIntent();if(p.getMode()==FileChooserParams.MODE_OPEN_MULTIPLE)in.putExtra(Intent.EXTRA_ALLOW_MULTIPLE,true);startActivityForResult(in,1);}catch(Exception e){cb=null;return false;}return true;}});
  final boolean pick=getIntent().getBooleanExtra("pdf",false);
  if(pick)w.setWebViewClient(new WebViewClient(){boolean done;public void onPageFinished(WebView v,String u){if(!done){done=true;new Bridge().pickPdf();}}});
  w.loadUrl("file:///android_asset/index.html");}
 protected void onNewIntent(Intent i){super.onNewIntent(i);if(i.getBooleanExtra("pdf",false))new Bridge().pickPdf();}
 PermissionRequest ask;
 public void onRequestPermissionsResult(int c,String[] p,int[] g){if(c!=9||ask==null)return;boolean ok=g.length>0;for(int x:g)ok&=x==0;if(ok)ask.grant(ask.getResources());else ask.deny();ask=null;}
 public void onBackPressed(){w.evaluateJavascript("(function(){if(!document.body.classList.contains('home')){closeBoard();return 1}return 0})()",new ValueCallback<String>(){public void onReceiveValue(String v){if(!"1".equals(v))M.super.onBackPressed();}});}
 public void onConfigurationChanged(android.content.res.Configuration c){super.onConfigurationChanged(c);js("window.Android&&applyTheme()");}
 protected void onResume(){super.onResume();if(w!=null)js("try{applyTheme()}catch(e){}");}
 void js(final String x){runOnUiThread(new Runnable(){public void run(){w.evaluateJavascript(x,null);}});}
 public class Bridge{
  @JavascriptInterface public void floatButton(){if(Build.VERSION.SDK_INT>=23&&!android.provider.Settings.canDrawOverlays(M.this)){startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}startService(new Intent(M.this,F.class));runOnUiThread(new Runnable(){public void run(){moveTaskToBack(true);}});}
  @JavascriptInterface public void pickPdf(){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/pdf");startActivityForResult(i,2);}
  @JavascriptInterface public void saveFile(String n,String mime,String b64){pending=Base64.decode(b64,Base64.DEFAULT);Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(mime);i.putExtra(Intent.EXTRA_TITLE,n);startActivityForResult(i,3);}
  @JavascriptInterface public void shareFile(String n,String mime,String b64){if(Build.VERSION.SDK_INT>=29){android.net.Uri u=Out.store(M.this,n,mime,b64);if(u!=null)Out.file(M.this,u,mime);}else saveFile(n,mime,b64);}
  @JavascriptInterface public boolean isDark(){return (getResources().getConfiguration().uiMode&48)==32;}
  @JavascriptInterface public void shareApp(String t){Out.app(M.this,t);}
  @JavascriptInterface public void shareText(String t){Out.text(M.this,t);}
 }
 protected void onActivityResult(int q,int r,final Intent d){
  if(q==1){Uri[] res=WebChromeClient.FileChooserParams.parseResult(r,d);
   if(r==RESULT_OK&&d!=null&&d.getClipData()!=null){ClipData cd=d.getClipData();res=new Uri[cd.getItemCount()];for(int k=0;k<res.length;k++)res[k]=cd.getItemAt(k).getUri();}
   if(cb!=null)cb.onReceiveValue(res);cb=null;return;}
  if(r!=RESULT_OK||d==null||d.getData()==null)return;
  if(q==3){try{OutputStream o=getContentResolver().openOutputStream(d.getData());o.write(pending);o.close();Out.toast(this,"تم الحفظ");}catch(Exception e){Out.toast(this,"تعذر حفظ الملف");}pending=null;return;}
  if(q==2)new Thread(new Runnable(){public void run(){try{
   PdfRenderer pr=new PdfRenderer(getContentResolver().openFileDescriptor(d.getData(),"r"));
   int N=pr.getPageCount();js("window.onPdfStart('PDF',"+N+","+N+")");
   for(int n=0;n<N;n++){PdfRenderer.Page p=pr.openPage(n);int W=1200,H=W*p.getHeight()/p.getWidth();
    Bitmap bm=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);bm.eraseColor(Color.WHITE);p.render(bm,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);p.close();
    ByteArrayOutputStream o=new ByteArrayOutputStream();bm.compress(Bitmap.CompressFormat.JPEG,75,o);bm.recycle();
    final String x="window.onPdfPage("+W+","+H+",'"+Base64.encodeToString(o.toByteArray(),Base64.NO_WRAP)+"')";final java.util.concurrent.CountDownLatch l=new java.util.concurrent.CountDownLatch(1);
    runOnUiThread(new Runnable(){public void run(){w.evaluateJavascript(x,new ValueCallback<String>(){public void onReceiveValue(String r){l.countDown();}});}});l.await(10,java.util.concurrent.TimeUnit.SECONDS);}
   pr.close();js("window.onPdfDone()");}catch(Exception e){js("toast('تعذر فتح ملف PDF')");}}}).start();
 }
}
