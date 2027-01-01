package app;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.*;
import android.view.animation.LinearInterpolator;
import android.webkit.*;
import android.widget.*;
import java.io.OutputStream;

public class Main extends Activity {
    static final String HOST = "saraybakhshnavyuvakpujasamiti.techyatra.online";
    static final String HOME = "https://" + HOST + "/?app=1";
    /* रसीद/कार्ड डाउनलोड, शेयर और प्रिंट को Android से जोड़ता है */
    static final String JS = "(function(){if(window.__sb)return;window.__sb=1;"
        + "var read=function(b){return new Promise(function(ok){var r=new FileReader();r.onload=function(){ok(r.result)};r.readAsDataURL(b)})};"
        + "var save=function(a){var n=a.download||'file.png';if(a.href.indexOf('data:')===0)SB.save(a.href,n);else fetch(a.href).then(function(r){return r.blob()}).then(read).then(function(d){SB.save(d,n)})};"
        + "var c=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){if(this.download&&/^(data|blob):/.test(this.href))save(this);else c.call(this)};"
        + "document.addEventListener('click',function(e){var a=e.target.closest&&e.target.closest('a[download]');if(a&&/^(data|blob):/.test(a.href)){e.preventDefault();save(a)}},true);"
        + "navigator.canShare=function(){return true};"
        + "navigator.share=function(d){var f=d.files&&d.files[0];if(!f){SB.text([d.text,d.url].filter(Boolean).join(' '));return Promise.resolve()}return read(f).then(function(u){SB.share(u,f.name,d.text||'')})};"
        + "window.print=function(){SB.print()};window.open=function(u){if(u)location.href=u;return null};})()";

    WebView web;
    ValueCallback<Uri[]> picker;
    View splash;
    long start;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.setBackgroundColor(0xff2a0926);
        web.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        FrameLayout root = new FrameLayout(this);
        root.addView(web);
        splash = makeSplash();
        root.addView(splash);
        web.setVisibility(View.INVISIBLE);
        setContentView(root);
        start = SystemClock.uptimeMillis();
        root.postDelayed(this::hideSplash, 6000);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setUserAgentString(s.getUserAgentString() + " SBNative");
        web.addJavascriptInterface(new Bridge(), "SB");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if ("https".equals(u.getScheme()) && HOST.equals(u.getHost())) return false;
                open(new Intent(Intent.ACTION_VIEW, u));
                return true;
            }
            @Override public void onPageFinished(WebView v, String url) {
                v.evaluateJavascript(JS, null);
                v.postDelayed(Main.this::hideSplash, Math.max(0, 1800 - (SystemClock.uptimeMillis() - start)));
            }
            @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) v.loadDataWithBaseURL(null, "<meta name=viewport content='width=device-width'><body style='background:#2a0926;color:#ffd36b;text-align:center;padding-top:40vh;font-size:20px'>इंटरनेट कनेक्शन जाँचें<br><br><a style='color:#fff' href='" + HOME + "'>दोबारा कोशिश करें</a>", "text/html", "utf-8", null);
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (picker != null) picker.onReceiveValue(null);
                picker = cb;
                try { startActivityForResult(p.createIntent(), 1); }
                catch (ActivityNotFoundException e) { picker = null; return false; }
                return true;
            }
        });
        web.loadUrl(HOME);
    }

    /* खुलने का एनिमेशन: पेज लोड होते समय भी न अटके, इसलिए Android में */
    View makeSplash() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(0xff2a0926);
        box.setClickable(true);

        FrameLayout logo = new FrameLayout(this);
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3 * d);
        View ring = new View(this) {
            @Override protected void onDraw(Canvas c) {
                float m = 2 * d;
                RectF r = new RectF(m, m, getWidth() - m, getHeight() - m);
                p.setColor(0xffffc54a);
                c.drawArc(r, 225, 90, false, p);
                p.setColor(0xffff8a00);
                c.drawArc(r, 45, 90, false, p);
            }
        };
        logo.addView(ring, new FrameLayout.LayoutParams((int) (150 * d), (int) (150 * d)));
        ImageView img = new ImageView(this);
        img.setImageResource(R.drawable.logo);
        img.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setOval(0, 0, v.getWidth(), v.getHeight()); }
        });
        img.setClipToOutline(true);
        logo.addView(img, new FrameLayout.LayoutParams((int) (122 * d), (int) (122 * d), Gravity.CENTER));
        box.addView(logo, new LinearLayout.LayoutParams((int) (150 * d), (int) (150 * d)));

        TextView name = new TextView(this);
        name.setText("सराय बख्श नवयुवक पूजा समिति\n॥ जय माता दी ॥");
        name.setTextColor(0xffffd36b);
        name.setTextSize(20);
        name.setGravity(Gravity.CENTER);
        name.setPadding((int) (20 * d), (int) (26 * d), (int) (20 * d), 0);
        box.addView(name);

        ObjectAnimator spin = ObjectAnimator.ofFloat(ring, View.ROTATION, 0f, 360f);
        spin.setDuration(1400);
        spin.setRepeatCount(ValueAnimator.INFINITE);
        spin.setInterpolator(new LinearInterpolator());
        spin.start();
        logo.setScaleX(.6f);
        logo.setScaleY(.6f);
        logo.animate().scaleX(1f).scaleY(1f).setDuration(600);
        return box;
    }

    void hideSplash() {
        if (splash == null) return;
        final View v = splash;
        splash = null;
        web.setVisibility(View.VISIBLE);
        v.animate().alpha(0f).setDuration(350).withEndAction(() -> ((ViewGroup) v.getParent()).removeView(v));
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req == 1 && picker != null) {
            picker.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            picker = null;
        }
    }

    @Override public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    void open(Intent i) {
        try { startActivity(i); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "इसके लिए कोई ऐप नहीं मिला", Toast.LENGTH_LONG).show(); }
    }

    Uri store(String dataUrl, String name) throws Exception {
        int comma = dataUrl.indexOf(',');
        String type = dataUrl.substring(5, dataUrl.indexOf(';'));
        ContentValues v = new ContentValues();
        v.put(MediaStore.Downloads.DISPLAY_NAME, name);
        v.put(MediaStore.Downloads.MIME_TYPE, type);
        Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
        try (OutputStream o = getContentResolver().openOutputStream(u)) {
            o.write(Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT));
        }
        return u;
    }

    void toast(String m) { runOnUiThread(() -> Toast.makeText(this, m, Toast.LENGTH_LONG).show()); }

    class Bridge {
        @JavascriptInterface public void save(String data, String name) {
            try { store(data, name); toast("Downloads में सेव हो गया: " + name); }
            catch (Exception e) { toast("सेव नहीं हो पाया"); }
        }
        @JavascriptInterface public void share(String data, String name, String text) {
            try {
                Uri u = store(data, name);
                Intent i = new Intent(Intent.ACTION_SEND).setType("image/*").putExtra(Intent.EXTRA_STREAM, u)
                        .putExtra(Intent.EXTRA_TEXT, text).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                i.setClipData(ClipData.newRawUri("", u));
                runOnUiThread(() -> open(Intent.createChooser(i, "भेजें")));
            } catch (Exception e) { toast("शेयर नहीं हो पाया"); }
        }
        @JavascriptInterface public void text(String t) {
            runOnUiThread(() -> open(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, t), "भेजें")));
        }
        @JavascriptInterface public void print() {
            runOnUiThread(() -> ((PrintManager) getSystemService(PRINT_SERVICE))
                    .print("Samiti", web.createPrintDocumentAdapter("Samiti"), null));
        }
    }
}
