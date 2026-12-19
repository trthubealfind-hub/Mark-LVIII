package com.marklviii.mobile;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    private WebView web;
    private LinearLayout home;
    private EditText address;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("mark_settings", MODE_PRIVATE);
        showHome();
    }

    private void showHome() {
        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setPadding(28, 56, 28, 24);
        home.setBackgroundColor(Color.rgb(7, 14, 30));

        TextView title = new TextView(this);
        title.setText("MARK LVIII");
        title.setTextColor(Color.rgb(75, 220, 255));
        title.setTextSize(30);
        title.setPadding(0, 20, 0, 12);
        home.addView(title);

        TextView info = new TextView(this);
        info.setText("Connect to the MARK LVIII Remote Dashboard running on your computer. Your PC assistant must be running and your phone must be on the same network, or use a secure reachable address.");
        info.setTextColor(Color.WHITE);
        info.setTextSize(16);
        info.setPadding(0, 0, 0, 22);
        home.addView(info);

        address = new EditText(this);
        address.setSingleLine(true);
        address.setHint("http://192.168.1.10:PORT");
        address.setTextColor(Color.WHITE);
        address.setHintTextColor(Color.LTGRAY);
        address.setText(prefs.getString("url", ""));
        address.setInputType( uriInputType() );
        home.addView(address);

        Button connect = new Button(this);
        connect.setText("CONNECT TO MY PC");
        home.addView(connect);
        connect.setOnClickListener(v -> connect());

        TextView note = new TextView(this);
        note.setText("This Android companion does not run the Windows/macOS/Linux desktop engine locally. It displays the PC dashboard over your network.");
        note.setTextColor(Color.LTGRAY);
        note.setTextSize(12);
        note.setPadding(0, 24, 0, 0);
        home.addView(note);
        setContentView(home);
    }

    private int uriInputType() {
        return android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI;
    }

    private void connect() {
        String url = address.getText().toString().trim();
        if (url.isEmpty()) { Toast.makeText(this, "Enter your PC dashboard address", Toast.LENGTH_LONG).show(); return; }
        if (!url.startsWith("http://") && !url.startsWith("https://")) url = "http://" + url;
        if (url.contains(" ")) { Toast.makeText(this, "Invalid address", Toast.LENGTH_LONG).show(); return; }
        prefs.edit().putString("url", url).apply();
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(), 0);
        showWeb(url);
    }

    private void showWeb(String url) {
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.setBackgroundColor(Color.rgb(7, 14, 30));
        setContentView(web);
        web.loadUrl(url);
    }

    @Override public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else showHome();
    }
}
