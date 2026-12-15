package com.gimi.browser;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.webkit.*;
import android.widget.*;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import java.net.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.*;

public class MainActivity extends Activity {
    private LinearLayout root, toolbar;
    private EditText address;
    private WebView web;
    private boolean unlocked = false;
    private final Set<String> blockedHosts = new HashSet<>(Arrays.asList(
        "doubleclick.net","googlesyndication.com","google-analytics.com",
        "googletagmanager.com","facebook.net","connect.facebook.net",
        "adservice.google.com","adsystem.com","scorecardresearch.com",
        "hotjar.com","segment.io","mixpanel.com"
    ));
    private static final String PREF = "gimi_local";
    private static final String SALT = "pin_salt";
    private static final String HASH = "pin_hash";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        buildUi();
        gate();
    }

    private void buildUi() {
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(8,8,8));
        toolbar = new LinearLayout(this); toolbar.setPadding(10,10,10,10);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        address = new EditText(this); address.setSingleLine(true);
        address.setHint("Google search or enter website");
        address.setHintTextColor(Color.GRAY); address.setTextColor(Color.WHITE);
        address.setTextSize(15); address.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);
        address.setBackgroundColor(Color.rgb(32,32,32));
        toolbar.addView(address, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button go = button("GO"); toolbar.addView(go);
        go.setOnClickListener(v -> navigate(address.getText().toString()));
        address.setOnEditorActionListener((v, action, event) -> { navigate(address.getText().toString()); return true; });

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); // Required by many modern sites; disable if you prefer stricter compatibility/security.
        s.setDomStorageEnabled(false);
        s.setDatabaseEnabled(false);
        s.setSaveFormData(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.setSafeBrowsingEnabled(true);
        }
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(false);
        cm.setAcceptThirdPartyCookies(web, false);

        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (!"https".equalsIgnoreCase(u.getScheme())) return true;
                address.setText(u.toString());
                return false;
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                String host = req.getUrl().getHost();
                if (host != null) {
                    for (String h : blockedHosts) {
                        if (host.equals(h) || host.endsWith("." + h))
                            return new WebResourceResponse("text/plain", "utf-8",
                                new java.io.ByteArrayInputStream(new byte[0]));
                    }
                }
                return super.shouldInterceptRequest(view, req);
            }
            @Override public void onPageFinished(WebView view, String url) { address.setText(url); }
        });
        web.setDownloadListener((url, ua, disposition, mime, len) -> confirmDownload(url, ua, disposition, mime));
        root.addView(toolbar);
        root.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout nav = new LinearLayout(this); nav.setGravity(Gravity.CENTER);
        Button back = button("BACK"), home = button("HOME"), clear = button("CLEAR");
        nav.addView(back); nav.addView(home); nav.addView(clear); root.addView(nav);
        back.setOnClickListener(v -> { if (web.canGoBack()) web.goBack(); });
        home.setOnClickListener(v -> web.loadUrl("https://www.google.com/"));
        clear.setOnClickListener(v -> clearSession());
        setContentView(root);
    }

    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE);
        b.setTextSize(12); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(38,38,38)));
        return b;
    }
    private int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density); }

    private void navigate(String raw) {
        String q = raw == null ? "" : raw.trim();
        if (q.isEmpty()) return;
        if (q.matches("(?i)^https?://.*")) {
            if (!q.toLowerCase(Locale.US).startsWith("https://")) {
                new AlertDialog.Builder(this).setMessage("Gimi blocks non-HTTPS websites.")
                    .setPositiveButton("OK", null).show(); return;
            }
            web.loadUrl(q);
        } else if (q.matches("(?i)^[a-z0-9.-]+\\.[a-z]{2,}(/.*)?$") && !q.contains(" ")) {
            web.loadUrl("https://" + q);
        } else {
            web.loadUrl("https://www.google.com/search?q=" + Uri.encode(q));
        }
    }

    private void confirmDownload(String url, String ua, String disposition, String mime) {
        Uri downloadUri = Uri.parse(url);
        if (!"https".equalsIgnoreCase(downloadUri.getScheme()) || downloadUri.getHost() == null) {
            Toast.makeText(this, "Only HTTPS downloads are allowed.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("Download?")
            .setMessage("Allow this file to download? Only download files from websites you trust.")
            .setNegativeButton("Cancel", (d,w) -> {})
            .setPositiveButton("Allow", (d,w) -> {
                try {
                    android.app.DownloadManager.Request r = new android.app.DownloadManager.Request(Uri.parse(url));
                    r.setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    r.setTitle(URLUtil.guessFileName(url, disposition, mime));
                    if (ua != null) r.addRequestHeader("User-Agent", ua);
                    r.setAllowedOverMetered(true); r.setAllowedOverRoaming(false);
                    ((android.app.DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
                } catch (Exception e) {
                    Toast.makeText(this, "Download could not start.", Toast.LENGTH_SHORT).show();
                }
            }).show();
    }

    private void gate() {
        android.content.SharedPreferences p = getSharedPreferences(PREF, MODE_PRIVATE);
        if (!p.contains(HASH)) { setupPin(); return; }
        authenticate();
    }

    private void setupPin() {
        EditText pin = new EditText(this); pin.setInputType(129); pin.setHint("Create a 6-digit PIN");
        new AlertDialog.Builder(this).setTitle("Set your Gimi PIN")
            .setMessage("Create a PIN. It stays on this device.")
            .setView(pin).setCancelable(false)
            .setPositiveButton("Save", (d,w) -> {
                String value = pin.getText().toString();
                if (!value.matches("\\d{6}")) { Toast.makeText(this, "Use exactly 6 digits.", Toast.LENGTH_LONG).show(); setupPin(); return; }
                try {
                    byte[] salt = new byte[16]; new SecureRandom().nextBytes(salt);
                    byte[] hash = derive(value, salt);
                    getSharedPreferences(PREF, MODE_PRIVATE).edit()
                        .putString(SALT, Base64.encodeToString(salt, 0))
                        .putString(HASH, Base64.encodeToString(hash, 0)).apply();
                    unlocked = true; web.loadUrl("https://www.google.com/");
                } catch(Exception e) { finish(); }
            }).show();
    }

    private byte[] derive(String pin, byte[] salt) throws Exception {
        javax.crypto.SecretKeyFactory f = javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return f.generateSecret(new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt, 150000, 256)).getEncoded();
    }

    private void authenticate() {
        if (androidx.biometric.BiometricManager.from(this).canAuthenticate(
            androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG) ==
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS) {
            BiometricPrompt prompt = new BiometricPrompt(this, ContextCompat.getMainExecutor(this),
                new BiometricPrompt.AuthenticationCallback() {
                    @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result) {
                        unlocked = true; web.loadUrl("https://www.google.com/");
                    }
                    @Override public void onAuthenticationError(int code, CharSequence msg) { showPinFallback(); }
                });
            prompt.authenticate(new BiometricPrompt.PromptInfo.Builder()
                .setTitle("Unlock Gimi Browser").setSubtitle("Use fingerprint or device biometrics")
                .setNegativeButtonText("Use PIN").build());
        } else showPinFallback();
    }

    private void showPinFallback() {
        EditText pin = new EditText(this); pin.setInputType(129); pin.setHint("6-digit PIN");
        new AlertDialog.Builder(this).setTitle("Unlock Gimi")
            .setView(pin).setCancelable(false)
            .setPositiveButton("Unlock", (d,w) -> {
                try {
                    android.content.SharedPreferences p = getSharedPreferences(PREF, MODE_PRIVATE);
                    byte[] salt = Base64.decode(p.getString(SALT, ""), 0);
                    byte[] expected = Base64.decode(p.getString(HASH, ""), 0);
                    byte[] actual = derive(pin.getText().toString(), salt);
                    if (MessageDigest.isEqual(expected, actual)) { unlocked = true; web.loadUrl("https://www.google.com/"); }
                    else { Toast.makeText(this, "Incorrect PIN", Toast.LENGTH_SHORT).show(); showPinFallback(); }
                } catch(Exception e) { finish(); }
            }).setNegativeButton("Exit", (d,w) -> finish()).show();
    }

    private void clearSession() {
        web.stopLoading(); web.loadUrl("about:blank"); web.clearHistory(); web.clearCache(true);
        web.clearFormData(); web.clearSslPreferences();
        CookieManager.getInstance().removeAllCookies(null);
        CookieManager.getInstance().flush();
        Toast.makeText(this, "Session data cleared.", Toast.LENGTH_SHORT).show();
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
    @Override protected void onPause() { super.onPause(); if (web != null) clearSession(); }
    @Override protected void onDestroy() { if (web != null) { clearSession(); web.destroy(); } super.onDestroy(); }
}
