package com.ron.livevr;
import android.app.Activity;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import android.graphics.drawable.GradientDrawable;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
  WebView main, web; View dot; long down;

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    FrameLayout root = new FrameLayout(this);
    main = make(); web = make(); dot = new View(this);
    final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
      .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
    main.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        return loader.shouldInterceptRequest(r.getUrl());
      }
    });
    main.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(PermissionRequest r) { r.grant(r.getResources()); }
    });
    web.setWebViewClient(new WebViewClient() {
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        return !"https".equals(r.getUrl().getScheme());
      }
    });
    web.setWebChromeClient(new WebChromeClient() {
      @Override public void onPermissionRequest(PermissionRequest r) {
        for (String s : r.getResources())
          if (s.equals(PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID)) { r.grant(new String[]{s}); return; }
        r.deny();
      }
    });
    main.addJavascriptInterface(this, "App");
    GradientDrawable g = new GradientDrawable();
    g.setShape(GradientDrawable.OVAL); g.setColor(0xFF33E0FF); g.setStroke(4, -1);
    dot.setBackground(g);
    root.addView(main);
    int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
    root.addView(web, new FrameLayout.LayoutParams(w * 3 / 4, h * 4 / 5, Gravity.CENTER));
    root.addView(dot, new FrameLayout.LayoutParams(28, 28));
    web.setVisibility(View.GONE); dot.setVisibility(View.GONE);
    setContentView(root);
    if (checkSelfPermission("android.permission.CAMERA") == 0) start();
    else requestPermissions(new String[]{"android.permission.CAMERA"}, 1);
  }
  WebView make() {
    WebView v = new WebView(this);
    v.getSettings().setJavaScriptEnabled(true);
    v.getSettings().setDomStorageEnabled(true);
    v.getSettings().setMediaPlaybackRequiresUserGesture(false);
    return v;
  }
  void start() { main.loadUrl("https://appassets.androidplatform.net/assets/index.html"); }
  @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) {
    if (r.length > 0 && r[0] == 0) start(); else finish();
  }
  @Override public void onWindowFocusChanged(boolean f) {
    getWindow().getDecorView().setSystemUiVisibility(5894);
  }
  @JavascriptInterface public void open(String url) {
    runOnUiThread(() -> { web.loadUrl(url); web.setVisibility(View.VISIBLE); });
  }
  @JavascriptInterface public void close() {
    runOnUiThread(() -> { web.loadUrl("about:blank"); web.setVisibility(View.GONE); dot.setVisibility(View.GONE); });
  }
  // action: 0 down, 1 up, 2 move, -1 hover
  @JavascriptInterface public void touch(int action, float fx, float fy) {
    runOnUiThread(() -> {
      float x = fx * main.getWidth(), y = fy * main.getHeight();
      dot.setVisibility(View.VISIBLE); dot.setX(x - 14); dot.setY(y - 14);
      if (action < 0) return;
      long now = SystemClock.uptimeMillis();
      if (action == 0) down = now;
      MotionEvent e = MotionEvent.obtain(down, now, action, x - web.getX(), y - web.getY(), 0);
      web.dispatchTouchEvent(e); e.recycle();
    });
  }
  @Override public void onBackPressed() {
    if (web.getVisibility() == View.VISIBLE) close(); else super.onBackPressed();
  }
}
