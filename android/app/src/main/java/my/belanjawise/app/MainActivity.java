package my.belanjawise.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

/**
 * The app's one screen: the BelanjaWise website in a WebView, so the app looks and works exactly
 * like the site and uses the same login. It also asks once for permission to read payment
 * notifications, opens shared text in the import form, and gives the page a small bridge
 * (window.BelanjaWise) so the Settings page can show whether automatic import is on.
 */
public class MainActivity extends Activity {

    private static final String SERVER = BuildConfig.SERVER_URL;

    private WebView web;
    private TextView status;
    private boolean askedThisLaunch = false;

    /** Builds the screen and opens the start page (or the shared text). */
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.main);
        web = findViewById(R.id.web);
        status = findViewById(R.id.status);
        status.setOnClickListener(v -> {
            status.setText(R.string.loading);
            web.reload();
        });

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setUserAgentString(settings.getUserAgentString() + " " + Uploader.AGENT);
        CookieManager.getInstance().setAcceptCookie(true);
        web.addJavascriptInterface(new Bridge(), "BelanjaWise");
        web.setWebViewClient(new Client());

        if (saved != null) {
            web.restoreState(saved);
        } else {
            open(getIntent());
        }
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
    }

    /** Text shared from another app while BelanjaWise is already open. */
    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        open(intent);
    }

    /** Sends anything waiting and, once per launch, offers to turn on automatic import. */
    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
        Uploader.flush(this);
        if (!hasNotificationAccess() && !askedThisLaunch && !prefs().getBoolean("dontAsk", false)) {
            askedThisLaunch = true;
            new AlertDialog.Builder(this)
                    .setTitle(R.string.access_title)
                    .setMessage(R.string.access_text)
                    .setPositiveButton(R.string.access_allow, (d, w) -> openNotificationAccess())
                    .setNegativeButton(R.string.access_later, null)
                    .setNeutralButton(R.string.access_never, (d, w) -> prefs().edit().putBoolean("dontAsk", true).apply())
                    .show();
        }
    }

    /** Keeps the login cookie on disk. */
    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
        CookieManager.getInstance().flush();
    }

    /** Keeps the page when the phone is rotated. */
    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    /** Back goes back in the site first. */
    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }

    private void open(Intent intent) {
        if (intent != null && Intent.ACTION_SEND.equals(intent.getAction())) {
            String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            String subject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
            web.loadUrl(SERVER + "/share?text=" + Outbox.encode(text == null ? "" : text)
                    + (subject == null ? "" : "&title=" + Outbox.encode(subject)));
        } else {
            web.loadUrl(SERVER + "/home");
        }
    }

    /** True when the user allowed BelanjaWise to read notifications. */
    boolean hasNotificationAccess() {
        String enabled = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        String me = new ComponentName(this, PaymentListener.class).flattenToString();
        return enabled != null && enabled.contains(me);
    }

    /** Opens the phone's "notification access" settings. */
    void openNotificationAccess() {
        Intent intent;
        if (Build.VERSION.SDK_INT >= 30) {
            intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                            new ComponentName(this, PaymentListener.class).flattenToString());
        } else {
            intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
        }
        try {
            startActivity(intent);
        } catch (RuntimeException noSuchScreen) {
            startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS));
        }
    }

    private SharedPreferences prefs() {
        return getSharedPreferences("main", MODE_PRIVATE);
    }

    /** Opens BelanjaWise pages inside the app and every other link in the browser. */
    private final class Client extends WebViewClient {
        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if (url.toString().startsWith(SERVER + "/") || url.toString().equals(SERVER)) {
                return false;
            }
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, url));
            } catch (RuntimeException noBrowser) {
                // nothing can open it: stay on the page
            }
            return true;
        }

        @Override
        public void onPageStarted(WebView view, String url, Bitmap favicon) {
            if (status.getVisibility() == View.VISIBLE) {
                status.setText(R.string.loading);
            }
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            if (!getString(R.string.offline).contentEquals(status.getText())) {
                status.setVisibility(View.GONE);
            }
            String cookie = CookieManager.getInstance().getCookie(SERVER);
            if (cookie != null && cookie.contains("bw_session=")) {
                Notifier.clearLogin(MainActivity.this);
                Uploader.flush(MainActivity.this); // just logged in: send what waited
            }
        }

        @Override
        public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
            if (request.isForMainFrame()) {
                status.setText(R.string.offline);
                status.setVisibility(View.VISIBLE);
            }
        }
    }

    /** What the page's JavaScript may ask the app (only BelanjaWise pages are ever loaded here). */
    private final class Bridge {
        @JavascriptInterface
        public boolean hasNotificationAccess() {
            return MainActivity.this.hasNotificationAccess();
        }

        @JavascriptInterface
        public void openNotificationAccess() {
            runOnUiThread(MainActivity.this::openNotificationAccess);
        }
    }
}
