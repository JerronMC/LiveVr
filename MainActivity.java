package com.ron.livevr;
import android.app.Activity;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import android.graphics.drawable.GradientDrawable;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
  WebView main, web; View dot; long down; android.widget.LinearLayout bar;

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
    g.setShape(GradientDrawable.OVAL); g.setColor(0xCCFFFFFF); g.setStroke(4, -1);
    dot.setBackground(g);
    root.addView(main);
    int w = getResources().getDisplayMetrics().widthPixels, h = getResources().getDisplayMetrics().heightPixels;
    root.addView(web, new FrameLayout.LayoutParams(w * 3 / 4, h * 4 / 5, Gravity.CENTER));
    bar = new android.widget.LinearLayout(this); bar.setGravity(Gravity.CENTER);
    for (String t : new String[]{"Back", "Close"}) {
      android.widget.Button k = new android.widget.Button(this); k.setText(t);
      k.setOnClickListener(x -> { if (t.equals("Back") && web.canGoBack()) web.goBack(); else js(); });
      bar.addView(k);
    }
    root.addView(bar, new FrameLayout.LayoutParams(w * 3 / 4, h / 10, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
    bar.setVisibility(View.GONE);
    root.addView(dot, new FrameLayout.LayoutParams(28, 28));
    web.setVisibility(View.GONE); bar.setVisibility(View.GONE); web.clearHistory(); dot.setVisibility(View.GONE);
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
    runOnUiThread(() -> { web.loadUrl(url); web.setVisibility(View.VISIBLE); bar.setVisibility(View.VISIBLE); });
  }
  @JavascriptInterface public void close() {
    runOnUiThread(() -> { web.loadUrl("about:blank"); web.setVisibility(View.GONE); bar.setVisibility(View.GONE); web.clearHistory(); dot.setVisibility(View.GONE); });
  }
  // action: 0 down, 1 up, 2 move, -1 hover
  @JavascriptInterface public void touch(int action, float fx, float fy) {
    runOnUiThread(() -> {
      float x = fx * main.getWidth(), y = fy * main.getHeight();
      dot.setVisibility(View.VISIBLE); dot.setX(x - 14); dot.setY(y - 14);
      if (action < 0) return;
      if (y < bar.getBottom()) {
        if (action == 0) for (int i = 0; i < bar.getChildCount(); i++) {
          View k = bar.getChildAt(i); float l = bar.getLeft() + k.getLeft();
          if (x >= l && x < l + k.getWidth()) { k.performClick(); break; }
        }
        return;
      }
      long now = SystemClock.uptimeMillis();
      if (action == 0) down = now;
      MotionEvent e = MotionEvent.obtain(down, now, action, x - web.getX(), y - web.getY(), 0);
      web.dispatchTouchEvent(e); e.recycle();
    });
  }
  android.content.SharedPreferences prefs() { return getSharedPreferences("apps", 0); }
  java.util.Set<String> chosen() { return new java.util.HashSet<>(prefs().getStringSet("p", new java.util.HashSet<>())); }
  @JavascriptInterface public String apps() {
    org.json.JSONArray a = new org.json.JSONArray();
    for (String p : chosen()) try {
      android.content.pm.PackageManager pm = getPackageManager();
      android.graphics.Bitmap m = android.graphics.Bitmap.createBitmap(96, 96, android.graphics.Bitmap.Config.ARGB_8888);
      android.graphics.drawable.Drawable d = pm.getApplicationIcon(p); d.setBounds(0, 0, 96, 96); d.draw(new android.graphics.Canvas(m));
      java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); m.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o);
      a.put(new org.json.JSONObject().put("p", p).put("n", pm.getApplicationLabel(pm.getApplicationInfo(p, 0)).toString())
        .put("i", "data:image/png;base64," + android.util.Base64.encodeToString(o.toByteArray(), 2)));
    } catch (Exception e) {}
    return a.toString();
  }
  @JavascriptInterface public void pick() {
    runOnUiThread(() -> {
      android.content.pm.PackageManager pm = getPackageManager();
      java.util.List<android.content.pm.ResolveInfo> all = pm.queryIntentActivities(
        new android.content.Intent("android.intent.action.MAIN").addCategory("android.intent.category.LAUNCHER"), 0);
      all.sort((x, y) -> x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));
      java.util.Set<String> set = chosen();
      CharSequence[] names = new CharSequence[all.size()]; boolean[] on = new boolean[all.size()];
      for (int i = 0; i < names.length; i++) { names[i] = all.get(i).loadLabel(pm); on[i] = set.contains(all.get(i).activityInfo.packageName); }
      new android.app.AlertDialog.Builder(this).setTitle("Add apps (tap with your finger)")
        .setMultiChoiceItems(names, on, (d, i, c) -> { String p = all.get(i).activityInfo.packageName; if (c) set.add(p); else set.remove(p); })
        .setPositiveButton("Done", (d, w) -> { prefs().edit().putStringSet("p", set).apply(); main.evaluateJavascript("refresh()", null); }).show();
    });
  }
  @JavascriptInterface public void launch(String p) {
    runOnUiThread(() -> { android.content.Intent i = getPackageManager().getLaunchIntentForPackage(p); if (i != null) startActivity(i); });
  }
  @Override protected void onPause() { super.onPause(); if (main != null) main.evaluateJavascript("window.halt&&halt()", null); }
  @Override protected void onResume() { super.onResume(); if (main != null) main.evaluateJavascript("window.resume&&resume()", null); }
  void js() { main.evaluateJavascript("goBack()", null); }
  @JavascriptInterface public void exit() { runOnUiThread(this::finish); }
  @Override public void onBackPressed() {
    if (web.getVisibility() == View.VISIBLE && web.canGoBack()) web.goBack(); else js();
  }
}
