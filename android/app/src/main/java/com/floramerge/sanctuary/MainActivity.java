package com.floramerge.sanctuary;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Flora Merge for Android: the game (web/index.html in the repository), bundled offline and
 * served from a secure local origin, with a small bridge (window.FloraAndroid, wrapped by
 * native.js as the game's window.FloraNative) for haptics, a save backup and the back button.
 *
 * Plain Android APIs only, no libraries and no permissions. Newer APIs live in the Api30 and
 * Api33 helpers, which older phones never load.
 */
public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";
    private static final String ASSET_PATH = "/assets/";
    private static final String START_URL = "https://" + HOST + ASSET_PATH + "www/index.html";
    private static final String PREFS = "flora";
    private static final String SAVE_KEY = "save";

    private WebView web;
    /** The registered OnBackInvokedCallback on Android 13+, kept as Object for older phones. */
    private Object backCallback;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int night = getResources().getColor(R.color.night, getTheme());

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(night);
        web = new WebView(this);
        web.setBackgroundColor(night);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        if (Build.VERSION.SDK_INT >= 30) {
            Api30.edgeToEdge(getWindow(), root);
        }
        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportMultipleWindows(false);
        settings.setSupportZoom(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return serveAsset(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String scheme = uri.getScheme();
                if (HOST.equals(uri.getHost()) || "about".equals(scheme)
                        || "data".equals(scheme) || "blob".equals(scheme)) {
                    return false;
                }
                // Every other link (the privacy policy) opens outside the game, in the browser.
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (ActivityNotFoundException ignored) {
                    // Nothing can open it; stay in the game.
                }
                return true;
            }
        });

        web.addJavascriptInterface(new Bridge(), "FloraAndroid");

        if (Build.VERSION.SDK_INT >= 33) {
            Api33.registerBack(this);
        }
        web.loadUrl(START_URL);
    }

    /**
     * Serves the bundled game from assets on https://appassets.androidplatform.net/assets/,
     * a secure origin where storage and fonts work as on the web. Nothing leaves the phone.
     */
    private WebResourceResponse serveAsset(Uri uri) {
        if (!"https".equals(uri.getScheme()) || !HOST.equals(uri.getHost())) {
            return null;
        }
        String path = uri.getPath();
        if (path == null || !path.startsWith(ASSET_PATH)) {
            return notFound();
        }
        String asset = path.substring(ASSET_PATH.length());
        if (asset.isEmpty() || asset.endsWith("/")) {
            asset = asset + "index.html";
        }
        if (asset.startsWith("/") || asset.contains("..")) {
            return notFound();
        }
        try {
            InputStream in = getAssets().open(asset, AssetManager.ACCESS_STREAMING);
            String mime = mimeType(asset);
            WebResourceResponse response = new WebResourceResponse(mime, textual(mime) ? "utf-8" : null, in);
            Map<String, String> headers = new HashMap<String, String>();
            headers.put("Cache-Control", "no-cache");
            response.setResponseHeaders(headers);
            return response;
        } catch (IOException e) {
            return notFound();
        }
    }

    private static WebResourceResponse notFound() {
        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found",
                new HashMap<String, String>(), new ByteArrayInputStream(new byte[0]));
    }

    private static boolean textual(String mime) {
        return mime.startsWith("text/") || mime.equals("application/json") || mime.equals("image/svg+xml");
    }

    private static String mimeType(String name) {
        int dot = name.lastIndexOf('.');
        String ext = dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
        switch (ext) {
            case "html": return "text/html";
            case "js": return "text/javascript";
            case "css": return "text/css";
            case "json": return "application/json";
            case "txt": return "text/plain";
            case "svg": return "image/svg+xml";
            case "png": return "image/png";
            case "woff2": return "font/woff2";
            case "woff": return "font/woff";
            case "ttf": return "font/ttf";
            default: return "application/octet-stream";
        }
    }

    /** Back: the game closes its own sheet or card first; with nothing open, the app closes. */
    void onBack() {
        if (web == null) {
            finish();
            return;
        }
        web.evaluateJavascript(
                "(function(){try{var g=window.FloraGame;return !!(g&&g.handleBack&&g.handleBack());}"
                        + "catch(e){return false;}})()",
                new ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String handled) {
                        if (!"true".equals(handled)) {
                            finish();
                        }
                    }
                });
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        // Android 12 and older; Android 13+ uses the OnBackInvokedCallback in Api33.
        onBack();
    }

    private void callGame(String hook) {
        if (web != null) {
            web.evaluateJavascript("(function(){var g=window.FloraGame;if(g&&g." + hook + ")g." + hook + "();})()", null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            callGame("onResume");
        }
    }

    @Override
    protected void onPause() {
        if (web != null) {
            callGame("onPause");   // saves at once, and starts the "while you were away" clock
            web.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (Build.VERSION.SDK_INT >= 33) {
            Api33.unregisterBack(this);
        }
        if (web != null) {
            web.removeJavascriptInterface("FloraAndroid");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Called from native.js as window.FloraAndroid. */
    private final class Bridge {

        /** A copy of the save outside the web view, in case its storage is ever cleared. */
        @JavascriptInterface
        public void backup(String json) {
            if (json != null && !json.isEmpty()) {
                prefs().edit().putString(SAVE_KEY, json).apply();
            }
        }

        @JavascriptInterface
        public String restoreBackup() {
            return prefs().getString(SAVE_KEY, null);
        }

        @JavascriptInterface
        public void clearBackup() {
            prefs().edit().remove(SAVE_KEY).apply();
        }

        /** Haptics through the system's own feedback: no vibrate permission needed. */
        @JavascriptInterface
        public void haptic(final String kind) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (web != null) {
                        web.performHapticFeedback(hapticFor(kind));
                    }
                }
            });
        }

        @JavascriptInterface
        public void appReady() {
            // The game has started; nothing to do yet.
        }
    }

    static int hapticFor(String kind) {
        boolean api30 = Build.VERSION.SDK_INT >= 30;
        if ("tick".equals(kind)) {
            return HapticFeedbackConstants.CLOCK_TICK;
        }
        if ("light".equals(kind)) {
            return HapticFeedbackConstants.KEYBOARD_TAP;
        }
        if ("success".equals(kind) || "celebrate".equals(kind)) {
            return api30 ? HapticFeedbackConstants.CONFIRM : HapticFeedbackConstants.LONG_PRESS;
        }
        if ("error".equals(kind)) {
            return api30 ? HapticFeedbackConstants.REJECT : HapticFeedbackConstants.LONG_PRESS;
        }
        return HapticFeedbackConstants.VIRTUAL_KEY;
    }

    /** Android 11+: draw edge to edge, keep the game clear of bars and cutouts, light bar icons. */
    private static final class Api30 {
        static void edgeToEdge(Window window, View root) {
            window.setDecorFitsSystemWindows(false);
            WindowInsetsController controller = window.getInsetsController();
            if (controller != null) {
                int light = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(0, light);   // the game is dark: light icons
            }
            root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                    Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
                    return WindowInsets.CONSUMED;
                }
            });
        }
    }

    /** Android 13+: the back gesture always comes to the game first. */
    private static final class Api33 {
        static void registerBack(final MainActivity activity) {
            OnBackInvokedCallback callback = new OnBackInvokedCallback() {
                @Override
                public void onBackInvoked() {
                    activity.onBack();
                }
            };
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
            activity.backCallback = callback;
        }

        static void unregisterBack(MainActivity activity) {
            if (activity.backCallback != null) {
                activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                        (OnBackInvokedCallback) activity.backCallback);
                activity.backCallback = null;
            }
        }
    }
}
