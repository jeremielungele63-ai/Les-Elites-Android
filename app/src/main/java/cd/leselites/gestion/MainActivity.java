package cd.leselites.gestion;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.widget.TextView;
import android.view.Gravity;
import android.graphics.Typeface;

public class MainActivity extends Activity {

    private static final String SERVER_URL = "https://leselites-gestion.alwaysdata.net";
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (SERVER_URL.isEmpty()) {
            TextView message = new TextView(this);
            message.setText("LES ÉLITES\n\nGESTION SCOLAIRE\n\nServeur en cours de préparation.");
            message.setTextSize(20);
            message.setTypeface(null, Typeface.BOLD);
            message.setGravity(Gravity.CENTER);
            message.setPadding(30, 30, 30, 30);
            setContentView(message);
            return;
        }

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);

        webView.setWebViewClient(new WebViewClient());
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
