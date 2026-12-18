package jp.genba.picklist;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;

public class MainActivity extends Activity {
    private ValueCallback<Uri[]> chooser;
    private WebView web;
    private File pending() { return new File(getCacheDir(), "pending-export"); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.addView(web);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            container.setOnApplyWindowInsetsListener((v,insets)->{
                android.graphics.Insets bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout() | android.view.WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,bars.bottom);
                return android.view.WindowInsets.CONSUMED;
            });
        }
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) { return true; }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = callback;
                startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), 2);
                return true;
            }
        });
        web.addJavascriptInterface(new Export(), "AndroidFiles");
        setContentView(container);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override public void onBackPressed() {
        web.evaluateJavascript("window.appBack && window.appBack()", null);
    }

    private WebView reportView;
    @Override protected void onDestroy() {
        if (reportView != null) reportView.destroy();
        super.onDestroy();
    }
    public class Export {
        @JavascriptInterface public void printReport(String title,String html) {
            runOnUiThread(()->{
                WebView report=new WebView(MainActivity.this);
                reportView=report;
                report.getSettings().setAllowFileAccess(false);
                report.getSettings().setAllowContentAccess(false);
                report.setWebViewClient(new WebViewClient(){
                    @Override public void onPageFinished(WebView view,String url){
                        android.print.PrintManager printer=(android.print.PrintManager)getSystemService(PRINT_SERVICE);
                        android.print.PrintAttributes attrs=new android.print.PrintAttributes.Builder()
                            .setMediaSize(android.print.PrintAttributes.MediaSize.ISO_A4.asLandscape()).build();
                        printer.print(title,view.createPrintDocumentAdapter(title),attrs);
                    }
                });
                report.loadDataWithBaseURL(null,html,"text/html","UTF-8",null);
            });
        }
        @JavascriptInterface public void save(String name, String mime, String data) {
            try (FileOutputStream out = new FileOutputStream(pending())) {
                out.write(Base64.decode(data,Base64.DEFAULT));
            } catch (Exception err) { message("書き出し準備に失敗しました"); return; }
            runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name), 1));
        }
    }
    private void message(String s) { runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show()); }
    @Override protected void onActivityResult(int req,int result,Intent intent) {
        super.onActivityResult(req,result,intent);
        Uri uri = result == RESULT_OK && intent != null ? intent.getData() : null;
        if (req == 2 && chooser != null) {
            chooser.onReceiveValue(uri == null ? null : new Uri[]{uri});
            chooser = null;
        }
        if (req == 1) {
            if (uri != null) {
                try (InputStream in = new FileInputStream(pending()); OutputStream out = getContentResolver().openOutputStream(uri,"wt")) {
                    byte[] buf = new byte[8192]; int n;
                    while ((n=in.read(buf))!=-1) out.write(buf,0,n);
                } catch(Exception err) {message("保存に失敗しました");pending().delete();return;}
                message("保存しました");
            }
            pending().delete();
        }
    }
}
