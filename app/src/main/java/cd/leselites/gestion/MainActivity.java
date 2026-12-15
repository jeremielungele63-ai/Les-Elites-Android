package cd.leselites.gestion;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.ProgressBar;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;

public class MainActivity extends Activity {

    private static final String SERVER_URL =
        "https://leselites-gestion.alwaysdata.net";

    private WebView webView;
    private FrameLayout root;
    private LinearLayout splash;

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

        webView.loadUrl(SERVER_URL);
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
