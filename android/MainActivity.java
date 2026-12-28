package br.com.villaeuropa.rebeca;
import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.*;
import android.widget.Toast;
import java.io.IOException;
import java.util.Collections;

public class MainActivity extends Activity {
  private static final String HOME="https://appassets.androidplatform.net/assets/index.html";
  private WebView web;
  private PermissionRequest pending;
  private boolean isAppOrigin(Uri uri) {
    return "https".equals(uri.getScheme()) && "appassets.androidplatform.net".equals(uri.getHost());
  }
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    web=new WebView(this);
    setContentView(web);
    WebSettings settings=web.getSettings();
    settings.setJavaScriptEnabled(true);
    settings.setDomStorageEnabled(true);
    settings.setAllowFileAccess(false);
    settings.setAllowContentAccess(false);
    settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
    settings.setMediaPlaybackRequiresUserGesture(false);
    web.setWebViewClient(new WebViewClient(){
      @Override public WebResourceResponse shouldInterceptRequest(WebView w,WebResourceRequest r){
        Uri uri=r.getUrl();
        if(isAppOrigin(uri)&&"/assets/index.html".equals(uri.getPath())){
          try {
            return new WebResourceResponse("text/html","UTF-8",200,"OK",
              Collections.singletonMap("Cache-Control","no-store"),getAssets().open("index.html"));
          }catch(IOException e){return null;}
        }
        return null;
      }
      @Override public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
        Uri uri=r.getUrl();
        if(isAppOrigin(uri))return false;
        if(!r.isForMainFrame())return true;
        if("https".equals(uri.getScheme())||"tel".equals(uri.getScheme())){
          try {startActivity(new Intent(Intent.ACTION_VIEW,uri));}
          catch(Exception e){Toast.makeText(MainActivity.this,"Não foi possível abrir o link.",Toast.LENGTH_SHORT).show();}
        }
        return true;
      }
    });
    web.setWebChromeClient(new WebChromeClient(){
      @Override public void onPermissionRequest(PermissionRequest request){
        runOnUiThread(new Runnable(){ @Override public void run(){
          if(!isAppOrigin(request.getOrigin())){request.deny();return;}
          boolean audio=false;
          for(String resource:request.getResources())if(PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource))audio=true;
          if(!audio){request.deny();return;}
          if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){
            request.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
          }else{
            if(pending!=null)pending.deny();
            pending=request;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},10);
          }
        }});
      }
      @Override public void onPermissionRequestCanceled(PermissionRequest r){if(pending==r)pending=null;}
    });
    web.loadUrl(HOME);
  }
  @Override public void onRequestPermissionsResult(int code,String[] perms,int[] grants){
    super.onRequestPermissionsResult(code,perms,grants);
    if(code==10&&pending!=null){
      if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)pending.grant(new String[]{PermissionRequest.RESOURCE_AUDIO_CAPTURE});
      else pending.deny();
      pending=null;
    }
  }
  @Override public void onBackPressed(){if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
  @Override public void onDestroy(){if(pending!=null)pending.deny();if(web!=null)web.destroy();super.onDestroy();}
}
