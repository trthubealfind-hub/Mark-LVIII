package com.marklviii.mobile;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int AUDIO_PERMISSION = 41;
    private static final String MODEL = "gemini-3.5-flash-lite";
    private LinearLayout messages;
    private ScrollView scroll;
    private EditText composer;
    private TextView status;
    private SharedPreferences prefs;
    private SpeechRecognizer speech;
    private TextToSpeech tts;
    private boolean ttsReady = false;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final JSONArray history = new JSONArray();
    private int userBubble = Color.rgb(19, 77, 105);
    private int botBubble = Color.rgb(19, 29, 48);

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(5, 10, 22));
        getWindow().setNavigationBarColor(Color.rgb(5, 10, 22));
        prefs = getSharedPreferences("mark_settings", MODE_PRIVATE);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) {
                ttsReady = true;
                tts.setLanguage(Locale.getDefault());
            }
        });
        buildInterface();
        if (prefs.getString("api_key", "").isEmpty()) showApiKeyDialog();
        else addMessage("MARK LVIII Android تیار ہے۔ مجھ سے بات شروع کریں۔", false);
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }

    private TextView text(String value, int size, int color) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(color); return t;
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(5, 10, 22));
        root.setPadding(dp(16), dp(12), dp(16), dp(8));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(0, dp(4), 0, dp(10));

        OrbView orb = new OrbView(this);
        top.addView(orb, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setPadding(dp(12), 0, 0, 0);
        TextView title = text("MARK LVIII", 20, Color.rgb(93, 224, 255));
        title.setTypeface(null, 1);
        heading.addView(title);
        status = text("ANDROID ASSISTANT  •  READY", 10, Color.rgb(133, 157, 185));
        heading.addView(status);
        top.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        TextView settings = text("⚙", 26, Color.WHITE);
        settings.setGravity(Gravity.CENTER);
        settings.setOnClickListener(v -> showApiKeyDialog());
        top.addView(settings, new LinearLayout.LayoutParams(dp(44), dp(48)));
        root.addView(top);

        View line = new View(this); line.setBackgroundColor(Color.rgb(27, 53, 76));
        root.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));

        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(0, dp(14), 0, dp(14));
        scroll.addView(messages);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setPadding(dp(8), dp(5), dp(5), dp(5));
        inputRow.setBackground(rounded(Color.rgb(16, 27, 44), 28));

        composer = new EditText(this);
        composer.setSingleLine(false);
        composer.setMinLines(1); composer.setMaxLines(4);
        composer.setTextColor(Color.WHITE);
        composer.setHintTextColor(Color.rgb(128, 148, 170));
        composer.setHint("MARK LVIII سے بات کریں...");
        composer.setTextSize(15);
        composer.setBackgroundColor(Color.TRANSPARENT);
        inputRow.addView(composer, new LinearLayout.LayoutParams(0, -2, 1));

        TextView mic = actionButton("🎙");
        mic.setOnClickListener(v -> startVoiceInput());
        inputRow.addView(mic, new LinearLayout.LayoutParams(dp(44), dp(44)));

        TextView send = actionButton("➤");
        send.setTextColor(Color.rgb(5, 17, 28));
        send.setBackground(rounded(Color.rgb(79, 218, 255), 24));
        send.setOnClickListener(v -> sendMessage());
        inputRow.addView(send, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(-1, -2);
        inputParams.setMargins(0, dp(8), 0, dp(5));
        root.addView(inputRow, inputParams);

        TextView footer = text("YOUR PERSONAL AI  •  RUNNING ON ANDROID", 9, Color.rgb(91, 113, 139));
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, dp(4), 0, dp(3));
        root.addView(footer);
        setContentView(root);
    }

    private TextView actionButton(String label) {
        TextView b = text(label, 20, Color.rgb(87, 220, 255));
        b.setGravity(Gravity.CENTER); b.setBackground(rounded(Color.rgb(28, 47, 67), 24));
        return b;
    }

    private void addMessage(String message, boolean user) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(user ? Gravity.RIGHT : Gravity.LEFT);
        row.setPadding(0, dp(5), 0, dp(5));
        TextView bubble = text(message, 15, Color.rgb(235, 243, 250));
        bubble.setPadding(dp(14), dp(11), dp(14), dp(11));
        bubble.setBackground(rounded(user ? userBubble : botBubble, 18));
        bubble.setMaxWidth((int)(getResources().getDisplayMetrics().widthPixels * 0.82));
        row.addView(bubble);
        messages.addView(row, new LinearLayout.LayoutParams(-1, -2));
        scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
    }

    private void sendMessage() {
        String prompt = composer.getText().toString().trim();
        if (prompt.isEmpty()) return;
        if (prefs.getString("api_key", "").isEmpty()) { showApiKeyDialog(); return; }
        composer.setText("");
        ((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(composer.getWindowToken(), 0);
        addMessage(prompt, true);
        status.setText("THINKING...");
        addMessage("سوچ رہا ہوں…", false);
        final int pendingIndex = messages.getChildCount() - 1;
        network.execute(() -> {
            String answer;
            try { answer = askGemini(prompt); }
            catch (Exception e) { answer = "AI رابطے میں مسئلہ: " + e.getMessage(); }
            final String result = answer;
            runOnUiThread(() -> {
                messages.removeViewAt(pendingIndex);
                addMessage(result, false);
                status.setText("ANDROID ASSISTANT  •  READY");
                if (prefs.getBoolean("speak_replies", true) && ttsReady) tts.speak(result, TextToSpeech.QUEUE_FLUSH, null, "mark-reply");
            });
        });
    }

    private String askGemini(String prompt) throws Exception {
        String key = prefs.getString("api_key", "");
        URL url = new URL("https://generativelanguage.googleapis.com/v1beta/models/" + MODEL + ":generateContent?key=" + key);
        HttpURLConnection c = (HttpURLConnection)url.openConnection();
        c.setRequestMethod("POST"); c.setConnectTimeout(20000); c.setReadTimeout(45000);
        c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        JSONArray contents = new JSONArray();
        synchronized (history) {
            for (int i = Math.max(0, history.length()-12); i < history.length(); i++) contents.put(history.getJSONObject(i));
        }
        JSONObject userPart = new JSONObject().put("role", "user")
                .put("parts", new JSONArray().put(new JSONObject().put("text", prompt)));
        contents.put(userPart);
        JSONObject body = new JSONObject().put("contents", contents)
                .put("systemInstruction", new JSONObject().put("parts", new JSONArray().put(
                        new JSONObject().put("text", "You are MARK LVIII, a capable, concise personal AI assistant. Respond in the same language as the user. You are running locally as an Android app. Never claim to control a PC or access unavailable device features."))))
                .put("generationConfig", new JSONObject().put("temperature", 0.7).put("maxOutputTokens", 2048));
        try (OutputStream os = c.getOutputStream()) { os.write(body.toString().getBytes("UTF-8")); }
        int code = c.getResponseCode();
        InputStream stream = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        StringBuilder raw = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
            String line; while ((line = br.readLine()) != null) raw.append(line);
        }
        c.disconnect();
        JSONObject response = new JSONObject(raw.toString());
        if (code < 200 || code >= 300) {
            String detail = response.optJSONObject("error") != null ? response.getJSONObject("error").optString("message", "HTTP " + code) : "HTTP " + code;
            throw new Exception(detail);
        }
        JSONArray parts = response.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts");
        StringBuilder answer = new StringBuilder();
        for (int i=0;i<parts.length();i++) answer.append(parts.getJSONObject(i).optString("text", ""));
        String result = answer.toString().trim();
        if (result.isEmpty()) result = "جواب موصول نہیں ہوا۔ دوبارہ کوشش کریں۔";
        synchronized (history) {
            history.put(userPart);
            history.put(new JSONObject().put("role", "model").put("parts",
                    new JSONArray().put(new JSONObject().put("text", result))));
        }
        return result;
    }

    private void showApiKeyDialog() {
        EditText keyInput = new EditText(this);
        keyInput.setSingleLine(true); keyInput.setHint("Gemini API Key");
        keyInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setText(prefs.getString("api_key", ""));
        LinearLayout box = new LinearLayout(this); box.setPadding(dp(20), dp(8), dp(20), 0);
        box.addView(keyInput);
        new AlertDialog.Builder(this).setTitle("MARK LVIII Settings")
                .setMessage("Gemini API Key درج کریں۔ Key اسی فون پر محفوظ ہوگی۔")
                .setView(box)
                .setPositiveButton("SAVE", (d,w) -> {
                    String key = keyInput.getText().toString().trim();
                    if (!key.isEmpty()) prefs.edit().putString("api_key", key).apply();
                    Toast.makeText(this, key.isEmpty() ? "API Key خالی ہے" : "API Key محفوظ ہوگئی", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("CANCEL", null).show();
    }

    private void startVoiceInput() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "اس فون پر speech recognition دستیاب نہیں", Toast.LENGTH_LONG).show(); return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION); return;
        }
        if (speech != null) speech.destroy();
        speech = SpeechRecognizer.createSpeechRecognizer(this);
        speech.setRecognitionListener(new RecognitionListener() {
            public void onReadyForSpeech(Bundle p) { runOnUiThread(() -> status.setText("LISTENING...")); }
            public void onBeginningOfSpeech() {}
            public void onRmsChanged(float r) {}
            public void onBufferReceived(byte[] b) {}
            public void onEndOfSpeech() { runOnUiThread(() -> status.setText("PROCESSING VOICE...")); }
            public void onError(int e) { runOnUiThread(() -> status.setText("ANDROID ASSISTANT  •  READY")); }
            public void onResults(Bundle b) {
                ArrayList<String> matches = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                runOnUiThread(() -> {
                    status.setText("ANDROID ASSISTANT  •  READY");
                    if (matches != null && !matches.isEmpty()) { composer.setText(matches.get(0)); sendMessage(); }
                });
            }
            public void onPartialResults(Bundle b) {}
            public void onEvent(int t, Bundle p) {}
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speech.startListening(intent);
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == AUDIO_PERMISSION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) startVoiceInput();
    }

    @Override public void onDestroy() {
        if (speech != null) speech.destroy();
        if (tts != null) { tts.stop(); tts.shutdown(); }
        network.shutdownNow();
        super.onDestroy();
    }

    private class OrbView extends View {
        private final Paint p = new Paint(3);
        OrbView(Context c) { super(c); }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx=getWidth()/2f, cy=getHeight()/2f, r=Math.min(cx,cy)-dp(3);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dp(1.5f));
            p.setColor(Color.rgb(36,145,190)); canvas.drawCircle(cx,cy,r,p);
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx,cy, r, new int[]{Color.rgb(105,239,255),Color.rgb(19,112,174),Color.rgb(7,23,48)}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx,cy,r-dp(3),p); p.setShader(null);
            p.setColor(Color.WHITE); p.setAlpha(210); canvas.drawCircle(cx,cy,dp(5),p);
        }
    }
}