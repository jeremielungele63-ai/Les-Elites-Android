package cd.leselites.gestion;

import android.app.Activity;
import android.widget.Toast;
import android.webkit.URLUtil;
import android.webkit.CookieManager;
import android.app.DownloadManager;
import android.database.Cursor;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Environment;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.content.Intent;
import android.net.Uri;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.JavascriptInterface;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;

import androidx.core.content.FileProvider;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.IOException;

public class MainActivity extends Activity {

    private static final String SERVER_URL =
        "https://leselites-gestion.alwaysdata.net";

    private static final int FILE_CHOOSER_REQUEST = 1001;

    private WebView webView;
    private FrameLayout root;
    private LinearLayout splash;

    private ValueCallback<Uri[]> fileChooserCallback;
    private Uri cameraUri;

    private long dernierDownloadId = -1;

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(intent.getAction())) {
                long downloadId = intent.getLongExtra(
                    DownloadManager.EXTRA_DOWNLOAD_ID, -1
                );

                if (downloadId != dernierDownloadId) return;

                DownloadManager manager =
                    (DownloadManager) getSystemService(DOWNLOAD_SERVICE);

                DownloadManager.Query query =
                    new DownloadManager.Query().setFilterById(downloadId);

                try (Cursor cursor = manager.query(query)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int status = cursor.getInt(
                            cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                        );

                        if (status == DownloadManager.STATUS_SUCCESSFUL) {
                            Toast.makeText(
                                MainActivity.this,
                                "Téléchargement terminé ! Consultez le dossier Téléchargements.",
                                Toast.LENGTH_LONG
                            ).show();
                        } else {
                            int reason = cursor.getInt(
                                cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                            );
                            Toast.makeText(
                                MainActivity.this,
                                "Échec du téléchargement. Code : " + reason,
                                Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        root = new FrameLayout(this);

        splash = new LinearLayout(this);
        splash.setOrientation(LinearLayout.VERTICAL);
        splash.setGravity(Gravity.CENTER);
        splash.setBackgroundColor(Color.WHITE);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);

        LinearLayout.LayoutParams logoParams =
            new LinearLayout.LayoutParams(220, 220);
        splash.addView(logo, logoParams);

        TextView title = new TextView(this);
        title.setText("LES ÉLITES");
        title.setTextSize(26);
        title.setTextColor(Color.rgb(20, 55, 100));
        title.setGravity(Gravity.CENTER);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        splash.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("GESTION SCOLAIRE");
        subtitle.setTextSize(15);
        subtitle.setTextColor(Color.DKGRAY);
        subtitle.setGravity(Gravity.CENTER);
        splash.addView(subtitle);

        ProgressBar progress = new ProgressBar(this);
        LinearLayout.LayoutParams progressParams =
            new LinearLayout.LayoutParams(60, 60);
        progressParams.topMargin = 35;
        splash.addView(progress, progressParams);

        root.addView(splash);

        webView = new WebView(this);
        webView.setVisibility(View.INVISIBLE);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void print() {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        PrintManager printManager =
                            (PrintManager) getSystemService(PRINT_SERVICE);

                        PrintDocumentAdapter adapter =
                            webView.createPrintDocumentAdapter("Recu-Les-Elites");

                        printManager.print(
                            "Reçu LES ÉLITES",
                            adapter,
                            new PrintAttributes.Builder().build()
                        );
                    }
                });
            }
        }, "AndroidPrint");

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {
                if (fileChooserCallback != null) {
                    fileChooserCallback.onReceiveValue(null);
                }

                fileChooserCallback = callback;

                if (params.isCaptureEnabled()) {
                    ouvrirCamera();
                } else {
                    ouvrirGalerie();
                }

                return true;
            }
        });


        // Gestion des téléchargements PDF et autres documents
        webView.setDownloadListener((url, userAgent, contentDisposition, mimeType, contentLength) -> {
            try {
                Uri uri = Uri.parse(url);
                String fileName = URLUtil.guessFileName(
                    url, contentDisposition, mimeType
                );

                DownloadManager.Request request =
                    new DownloadManager.Request(uri);

                String cookies = CookieManager.getInstance().getCookie(url);
                if (cookies != null) {
                    request.addRequestHeader("Cookie", cookies);
                }

                if (userAgent != null) {
                    request.addRequestHeader("User-Agent", userAgent);
                }

                request.addRequestHeader("Referer", SERVER_URL + "/");
                request.setTitle(fileName);
                request.setDescription("Téléchargement LES ÉLITES...");
                request.setMimeType(mimeType);
                request.setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                );
                request.setDestinationInExternalPublicDir(
                    Environment.DIRECTORY_DOWNLOADS, fileName
                );

                DownloadManager manager =
                    (DownloadManager) getSystemService(DOWNLOAD_SERVICE);

                dernierDownloadId = manager.enqueue(request);

                Toast.makeText(
                    MainActivity.this,
                    "Veuillez patienter, téléchargement en cours...",
                    Toast.LENGTH_LONG
                ).show();

            } catch (Exception e) {
                Toast.makeText(
                    MainActivity.this,
                    "Échec du téléchargement : " + e.getMessage(),
                    Toast.LENGTH_LONG
                ).show();
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                splash.setVisibility(View.GONE);
                webView.setVisibility(View.VISIBLE);

                view.evaluateJavascript(
                    "(function(){window.print=function(){AndroidPrint.print();};})();",
                    null
                );
            }
        });

        root.addView(webView);
        setContentView(root);

        IntentFilter downloadFilter =
            new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);

        ContextCompat.registerReceiver(
            this,
            downloadReceiver,
            downloadFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        );


        webView.loadUrl(SERVER_URL);
    }

    private void ouvrirGalerie() {
        try {
            Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
            intent.setType("image/*");
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(intent, FILE_CHOOSER_REQUEST);
        } catch (Exception e) {
            terminerSelection(null);
        }
    }

    private void ouvrirCamera() {
        try {
            Intent intent = new Intent("android.media.action.IMAGE_CAPTURE");

            File dossier = getExternalFilesDir(Environment.DIRECTORY_PICTURES);

            if (dossier == null) {
                ouvrirGalerie();
                return;
            }

            File photo = File.createTempFile(
                "eleve_",
                ".jpg",
                dossier
            );

            cameraUri = FileProvider.getUriForFile(
                this,
                getPackageName() + ".fileprovider",
                photo
            );

            intent.putExtra("output", cameraUri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

            startActivityForResult(intent, FILE_CHOOSER_REQUEST);

        } catch (Exception e) {
            cameraUri = null;
            ouvrirGalerie();
        }
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == FILE_CHOOSER_REQUEST) {
            Uri[] results = null;

            if (resultCode == RESULT_OK) {
                if (cameraUri != null) {
                    results = new Uri[]{cameraUri};
                } else if (data != null && data.getData() != null) {
                    results = new Uri[]{data.getData()};
                }
            }

            terminerSelection(results);
            cameraUri = null;
        }
    }

    private void terminerSelection(Uri[] results) {
        if (fileChooserCallback != null) {
            fileChooserCallback.onReceiveValue(results);
            fileChooserCallback = null;
        }
    }

    @Override
    protected void onDestroy() {
        try {
            unregisterReceiver(downloadReceiver);
        } catch (IllegalArgumentException e) {
            // Le récepteur était déjà désenregistré.
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
