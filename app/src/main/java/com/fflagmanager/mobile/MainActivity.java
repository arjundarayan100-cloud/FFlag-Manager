package com.fflagmanager.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.webkit.WebViewAssetLoader;
import androidx.webkit.WebViewClientCompat;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

public class MainActivity extends Activity {
    private static final int REQUEST_PICK_FILE = 5101;
    private static final int REQUEST_SAVE_FILE = 5102;
    private static final int REQUEST_PICK_FLAGS = 5103;
    private static final int SHIZUKU_REQUEST_CODE = 5104;
    private static final String APP_HOST = "appassets.androidplatform.net";
    private static final String START_URL =
            "https://appassets.androidplatform.net/assets/www/fflag-manager-mobile/index.html";

    private WebView webView;
    private ValueCallback<Uri[]> fileChooserCallback;
    private String pendingExportContent;
    private String pendingExportMime = "application/json";
    private String pendingExportName = "fflag-export.json";
    private String pendingConfigJson;
    private IFlagWriter flagWriter;
    private boolean userServiceBound;
    private final Shizuku.UserServiceArgs userServiceArgs = new Shizuku.UserServiceArgs(
            new ComponentName("com.fflagmanager.mobile", FlagWriterService.class.getName()))
            .daemon(false).processNameSuffix("flagwriter").version(1);
    private final ServiceConnection userServiceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder binder) {
            flagWriter = IFlagWriter.Stub.asInterface(binder);
            writePendingConfig();
        }
        @Override public void onServiceDisconnected(ComponentName name) { flagWriter = null; }
    };

    private final Shizuku.OnRequestPermissionResultListener permissionListener =
            (requestCode, grantResult) -> {
                if (requestCode == SHIZUKU_REQUEST_CODE) {
                    if (grantResult == PackageManager.PERMISSION_GRANTED) {
                        Toast.makeText(this, "Shizuku permission granted. Choose your FFlag JSON.", Toast.LENGTH_LONG).show();
                        pickFlagsFile();
                    } else {
                        Toast.makeText(this, "Shizuku permission was not granted.", Toast.LENGTH_LONG).show();
                    }
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.rgb(8, 9, 13));
        getWindow().setNavigationBarColor(Color.rgb(8, 9, 13));

        FrameLayout root = new FrameLayout(this);
        webView = new WebView(this);
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout actionBar = new LinearLayout(this);
        actionBar.setOrientation(LinearLayout.VERTICAL);
        actionBar.setGravity(Gravity.CENTER_HORIZONTAL);
        actionBar.setPadding(dp(12), dp(7), dp(12), dp(9));
        actionBar.setBackgroundColor(Color.rgb(18, 20, 27));

        Button applyButton = new Button(this);
        applyButton.setText("Import & Stage FFlags JSON");
        applyButton.setAllCaps(false);
        applyButton.setOnClickListener(v -> requestShizukuThenPick());
        actionBar.addView(applyButton, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(42)));

        Button rocketButton = new Button(this);
        rocketButton.setText("🚀  Launch Roblox");
        rocketButton.setTextSize(16);
        rocketButton.setAllCaps(false);
        rocketButton.setTextColor(Color.WHITE);
        rocketButton.setContentDescription("Launch an installed Roblox app");
        android.graphics.drawable.GradientDrawable rocketBackground =
                new android.graphics.drawable.GradientDrawable();
        rocketBackground.setColor(Color.rgb(105, 75, 245));
        rocketBackground.setCornerRadius(dp(28));
        rocketButton.setBackground(rocketBackground);
        rocketButton.setOnClickListener(v -> onRocketPressed());
        LinearLayout.LayoutParams rocketParams = new LinearLayout.LayoutParams(dp(220), dp(54));
        rocketParams.topMargin = dp(5);
        actionBar.addView(rocketButton, rocketParams);

        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        root.addView(actionBar, barParams);
        setContentView(root);

        Shizuku.addRequestPermissionResultListener(permissionListener);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setSupportZoom(false);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);
        if (android.os.Build.VERSION.SDK_INT >= 26) settings.setSafeBrowsingEnabled(true);

        WebViewAssetLoader assetLoader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClientCompat() {
            @Override
            public android.webkit.WebResourceResponse shouldInterceptRequest(
                    WebView view, WebResourceRequest request) {
                return assetLoader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (APP_HOST.equals(uri.getHost())) return false;
                String scheme = uri.getScheme();
                if ("https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                    catch (Exception ignored) {
                        Toast.makeText(MainActivity.this, "Unable to open that link", Toast.LENGTH_SHORT).show();
                    }
                }
                return true;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                    FileChooserParams params) {
                if (fileChooserCallback != null) fileChooserCallback.onReceiveValue(null);
                fileChooserCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), REQUEST_PICK_FILE);
                    return true;
                } catch (Exception error) {
                    fileChooserCallback = null;
                    Toast.makeText(MainActivity.this, "Could not open file picker", Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });
        webView.loadUrl(START_URL);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void onRocketPressed() {
        boolean staged = getSharedPreferences("fflag_manager", MODE_PRIVATE)
                .getBoolean("config_staged", false);
        if (staged) {
            new AlertDialog.Builder(this)
                    .setTitle("Launch Roblox?")
                    .setMessage("A JSON file was staged in Android's temporary folder. Roblox may not read it from there, and only flags Roblox permits will be recognised.")
                    .setPositiveButton("Continue", (dialog, which) -> chooseAndLaunchRoblox())
                    .setNegativeButton("Cancel", null)
                    .show();
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("No FFlag JSON staged")
                    .setMessage("Import and stage a JSON file first. You can also open Roblox without a staged file.")
                    .setPositiveButton("Import JSON", (dialog, which) -> requestShizukuThenPick())
                    .setNegativeButton("Launch Roblox anyway", (dialog, which) -> chooseAndLaunchRoblox())
                    .show();
        }
    }

    private static class RobloxTarget {
        final String label;
        final String packageName;

        RobloxTarget(String label, String packageName) {
            this.label = label;
            this.packageName = packageName;
        }
    }

    private void chooseAndLaunchRoblox() {
        List<RobloxTarget> targets = new ArrayList<>();
        PackageManager manager = getPackageManager();
        try {
            List<ApplicationInfo> installed = manager.getInstalledApplications(PackageManager.GET_META_DATA);
            for (ApplicationInfo info : installed) {
                String packageName = info.packageName == null ? "" : info.packageName;
                String label = String.valueOf(manager.getApplicationLabel(info));
                String lowerPackage = packageName.toLowerCase(Locale.ROOT);
                String lowerLabel = label.toLowerCase(Locale.ROOT);
                if (!lowerPackage.contains("roblox") && !lowerLabel.contains("roblox")) continue;
                if (manager.getLaunchIntentForPackage(packageName) == null) continue;
                targets.add(new RobloxTarget(label, packageName));
            }
        } catch (Exception error) {
            Toast.makeText(this, "Could not scan installed apps: " + error.getMessage(),
                    Toast.LENGTH_LONG).show();
            return;
        }

        Collections.sort(targets, Comparator.comparing(target -> target.label.toLowerCase(Locale.ROOT)));
        if (targets.isEmpty()) {
            Toast.makeText(this, "No launchable Roblox app was found. Install Roblox first.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (targets.size() == 1) {
            openRobloxTarget(targets.get(0));
            return;
        }

        String[] labels = new String[targets.size()];
        for (int i = 0; i < targets.size(); i++) {
            labels[i] = targets.get(i).label + " (" + targets.get(i).packageName + ")";
        }
        new AlertDialog.Builder(this)
                .setTitle("Choose Roblox")
                .setItems(labels, (dialog, which) -> openRobloxTarget(targets.get(which)))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void openRobloxTarget(RobloxTarget target) {
        try {
            Intent launchIntent = getPackageManager().getLaunchIntentForPackage(target.packageName);
            if (launchIntent == null) {
                Toast.makeText(this, "That Roblox app cannot be launched.", Toast.LENGTH_LONG).show();
                return;
            }
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launchIntent);
        } catch (Exception error) {
            Toast.makeText(this, "Could not open " + target.label + ": " + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void requestShizukuThenPick() {
        if (!Shizuku.pingBinder()) {
            Toast.makeText(this, "Start Shizuku first, then return to FFlag Manager.", Toast.LENGTH_LONG).show();
            return;
        }
        if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
            pickFlagsFile();
        } else {
            Shizuku.requestPermission(SHIZUKU_REQUEST_CODE);
        }
    }

    private void pickFlagsFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        try { startActivityForResult(intent, REQUEST_PICK_FLAGS); }
        catch (Exception error) {
            Toast.makeText(this, "Could not open the JSON picker.", Toast.LENGTH_LONG).show();
        }
    }

    private void stageFlagsFile(Uri uri) {
        new Thread(() -> {
            try (InputStream input = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                if (input == null) throw new IllegalStateException("Unable to read selected file");
                byte[] buffer = new byte[8192];
                int count;
                while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                String json = output.toString("UTF-8");
                JSONObject parsed = new JSONObject(json);
                if (parsed.length() == 0) throw new IllegalArgumentException("The JSON object is empty");
                pendingConfigJson = json;
                runOnUiThread(this::bindFlagWriter);
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Apply failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        }, "fflag-file-reader").start();
    }

    private void bindFlagWriter() {
        if (flagWriter != null) {
            writePendingConfig();
            return;
        }
        try {
            userServiceBound = true;
            Shizuku.bindUserService(userServiceArgs, userServiceConnection);
        } catch (Exception error) {
            userServiceBound = false;
            Toast.makeText(this, "Could not connect to Shizuku service: " + error.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void writePendingConfig() {
        if (flagWriter == null || pendingConfigJson == null) return;
        final String json = pendingConfigJson;
        pendingConfigJson = null;
        new Thread(() -> {
            try {
                boolean written = flagWriter.writeConfig(json);
                runOnUiThread(() -> {
                    if (written) {
                        getSharedPreferences("fflag_manager", MODE_PRIVATE)
                                .edit().putBoolean("config_staged", true).apply();
                    }
                    Toast.makeText(this, written
                            ? "JSON staged. Roblox may not load it from this temporary folder."
                            : "Shizuku could not write the config file.", Toast.LENGTH_LONG).show();
                });
            } catch (Exception error) {
                runOnUiThread(() -> Toast.makeText(this,
                        "Apply failed: " + error.getMessage(), Toast.LENGTH_LONG).show());
            }
        }, "fflag-config-writer").start();
    }

    private class AndroidBridge {
        @JavascriptInterface
        public void saveTextFile(String filename, String mimeType, String content) {
            runOnUiThread(() -> {
                pendingExportName = safeFilename(filename);
                pendingExportMime = safeMimeType(mimeType);
                pendingExportContent = content == null ? "" : content;
                Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType(pendingExportMime);
                intent.putExtra(Intent.EXTRA_TITLE, pendingExportName);
                try { startActivityForResult(intent, REQUEST_SAVE_FILE); }
                catch (Exception error) {
                    pendingExportContent = null;
                    Toast.makeText(MainActivity.this, "Could not open save location", Toast.LENGTH_SHORT).show();
                }
            });
        }

        @JavascriptInterface
        public void copyText(String value) {
            runOnUiThread(() -> {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("FFlag Manager", value == null ? "" : value));
                Toast.makeText(MainActivity.this, "Copied to clipboard", Toast.LENGTH_SHORT).show();
            });
        }
    }

    private String safeFilename(String value) {
        if (value == null || value.trim().isEmpty()) return "fflag-export.json";
        String cleaned = value.replaceAll("[^A-Za-z0-9._-]", "_");
        return cleaned.length() > 100 ? cleaned.substring(0, 100) : cleaned;
    }

    private String safeMimeType(String value) {
        if ("text/plain".equalsIgnoreCase(value)) return "text/plain";
        if ("application/octet-stream".equalsIgnoreCase(value)) return "application/octet-stream";
        return "application/json";
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_PICK_FILE) {
            if (fileChooserCallback != null) {
                fileChooserCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
                fileChooserCallback = null;
            }
            return;
        }
        if (requestCode == REQUEST_PICK_FLAGS) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) stageFlagsFile(data.getData());
            return;
        }
        if (requestCode == REQUEST_SAVE_FILE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null && pendingExportContent != null) {
                try (OutputStream output = getContentResolver().openOutputStream(data.getData(), "w")) {
                    if (output == null) throw new IllegalStateException("No output stream");
                    output.write(pendingExportContent.getBytes(StandardCharsets.UTF_8));
                    Toast.makeText(this, "File saved", Toast.LENGTH_SHORT).show();
                } catch (Exception error) {
                    Toast.makeText(this, "Could not save file", Toast.LENGTH_LONG).show();
                }
            }
            pendingExportContent = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener);
        if (userServiceBound) {
            try { Shizuku.unbindUserService(userServiceArgs, userServiceConnection, true); }
            catch (Exception ignored) { }
        }
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidBridge");
            webView.stopLoading();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
