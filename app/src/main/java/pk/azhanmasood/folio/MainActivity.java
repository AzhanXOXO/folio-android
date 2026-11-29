package pk.azhanmasood.folio;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.os.PersistableBundle;
import android.content.*;
import android.graphics.Color;
import android.graphics.Insets;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.view.*;
import android.webkit.*;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.security.KeyStore;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;

public final class MainActivity extends Activity {
    private WebView web;
    private FrameLayout frame;
    private SharedPreferences prefs;
    private static final String HOME = "file:///android_asset/index.html";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("folio", MODE_PRIVATE);
        frame = new FrameLayout(this);
        web = new WebView(this);
        frame.addView(web);
        setContentView(frame);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            frame.setOnApplyWindowInsetsListener((v, w) -> {
                Insets i = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.ime() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
            frame.requestApplyInsets();
        }
        paint("light".equals(prefs.getString("theme", "dark")));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setBlockNetworkLoads(true);
        s.setSupportMultipleWindows(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) { return true; }
        });
        web.addJavascriptInterface(new Bridge(), "FolioNative");
        web.loadUrl(HOME);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::back);
        }
    }
    private void paint(boolean light) {
        int color = Color.parseColor(light ? "#F7F7F2" : "#000000");
        frame.setBackgroundColor(color);
        web.setBackgroundColor(color);
        Window win = getWindow();
        win.setStatusBarColor(color);
        win.setNavigationBarColor(color);
        win.setNavigationBarContrastEnforced(false);
        win.getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        if (Build.VERSION.SDK_INT >= 30) {
            int flags = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            win.getInsetsController().setSystemBarsAppearance(light ? flags : 0, flags);
        }
    }
    private void back() {
        web.evaluateJavascript("typeof window.folioBack === 'function' && window.folioBack()", result -> {
            if (!"true".equals(result)) finish();
        });
    }
    @Override public void onBackPressed() { back(); }
    private SecretKey key(boolean create) throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        String alias = "FolioAccounts";
        if (store.containsAlias(alias)) return (SecretKey)store.getKey(alias, null);
        if (!create) throw new IllegalStateException("Key unavailable");
        KeyGenerator gen = KeyGenerator.getInstance("AES", "AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return gen.generateKey();
    }
    private void note(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }
    private final class Bridge {
        @JavascriptInterface public String theme() { return prefs.getString("theme", "dark"); }
        @JavascriptInterface public void setTheme(String value) {
            boolean light = "light".equals(value);
            prefs.edit().putString("theme", light ? "light" : "dark").apply();
            runOnUiThread(() -> paint(light));
        }
        @JavascriptInterface public synchronized String read() {
            String data = prefs.getString("accounts", null);
            if (data == null) return "[]";
            try {
                String[] parts = data.split("\\.");
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.DECRYPT_MODE, key(false), new GCMParameterSpec(128, Base64.decode(parts[0], Base64.NO_WRAP)));
                return new String(c.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)), java.nio.charset.StandardCharsets.UTF_8);
            } catch(Exception e) { return null; }
        }
        @JavascriptInterface public synchronized boolean write(String data) {
            try {
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.ENCRYPT_MODE, key(true));
                byte[] encrypted = c.doFinal(data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                return prefs.edit().putString("accounts", Base64.encodeToString(c.getIV(), Base64.NO_WRAP)+"."+Base64.encodeToString(encrypted, Base64.NO_WRAP)).commit();
            } catch(Exception e) { return false; }
        }
        @JavascriptInterface public void copy(String text) {
            runOnUiThread(() -> {
                ClipData clip = ClipData.newPlainText("Account details", text);
                PersistableBundle extra = new PersistableBundle();
                extra.putBoolean("android.content.extra.IS_SENSITIVE", true);
                clip.getDescription().setExtras(extra);
                ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(clip);
                if (Build.VERSION.SDK_INT < 33) note("Copied to clipboard");
            });
        }
        @JavascriptInterface public void whatsapp(String text) {
            runOnUiThread(() -> {
                Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
                for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
                    try { startActivity(send.setPackage(pkg)); return; }
                    catch (ActivityNotFoundException ignored) { }
                }
                note("WhatsApp unavailable. Choose another app to share.");
                startActivity(Intent.createChooser(send.setPackage(null), "Share account details"));
            });
        }
        @JavascriptInterface public void tick() { runOnUiThread(() -> web.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)); }
    }
}
