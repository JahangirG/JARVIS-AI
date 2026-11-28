package com.rafi.jarvis;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.Manifest;
import android.net.Uri;
import android.speech.*;
import android.speech.tts.*;
import java.util.*;
import java.net.*;
import java.io.*;
import org.json.*;

public class MainActivity extends Activity {

    LinearLayout main, chat;
    EditText input, apiKey;
    TextView status;
    TextToSpeech tts;
    SpeechRecognizer speech;

    String KEY = "";
    int cyan = Color.rgb(0,220,255);

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().setStatusBarColor(Color.rgb(3,8,18));
        getWindow().setNavigationBarColor(Color.rgb(3,8,18));

        buildInterface();

        tts = new TextToSpeech(this, result -> {
            if(result == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("bn","BD"));
                tts.setSpeechRate(0.9f);
            }
        });

        addMessage("JARVIS", "Hello Sir! আমি প্রস্তুত। আমাকে কী করতে হবে?");
    }

    void buildInterface() {

        main = new LinearLayout(this);
        main.setOrientation(1);
        main.setPadding(18,15,18,15);
        main.setBackgroundColor(Color.rgb(3,8,18));

        setContentView(main);

        TextView title = new TextView(this);
        title.setText("J A R V I S");
        title.setTextColor(cyan);
        title.setTextSize(28);
        title.setGravity(17);
        main.addView(title);

        TextView sub = new TextView(this);
        sub.setText("PERSONAL AI SYSTEM  //  ONLINE");
        sub.setTextColor(Color.GRAY);
        sub.setGravity(17);
        main.addView(sub);

        TextView core = new TextView(this);
        core.setText("◉");
        core.setTextColor(cyan);
        core.setTextSize(100);
        core.setGravity(17);
        main.addView(core);

        status = new TextView(this);
        status.setText("● SYSTEM READY");
        status.setTextColor(cyan);
        status.setGravity(17);
        main.addView(status);

        Button mic = new Button(this);
        mic.setText("🎙 SPEAK TO JARVIS");
        main.addView(mic);

        mic.setOnClickListener(v -> listen());

        TextView label = new TextView(this);
        label.setText("COMMUNICATION LOG");
        label.setTextColor(cyan);
        label.setPadding(0,15,0,8);
        main.addView(label);

        ScrollView scroll = new ScrollView(this);
        chat = new LinearLayout(this);
        chat.setOrientation(1);
        scroll.addView(chat);

        main.addView(scroll,
            new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout row = new LinearLayout(this);

        input = new EditText(this);
        input.setHint("Ask JARVIS anything...");
        input.setTextColor(Color.WHITE);
        input.setHintTextColor(Color.GRAY);

        row.addView(input,new LinearLayout.LayoutParams(0,60,1));

        Button send = new Button(this);
        send.setText("SEND");
        row.addView(send);

        main.addView(row);

        send.setOnClickListener(v -> sendMessage());

        apiKey = new EditText(this);
        apiKey.setHint("Gemini API Key");
        apiKey.setTextColor(Color.WHITE);
        apiKey.setHintTextColor(Color.GRAY);
        apiKey.setSingleLine(true);

        main.addView(apiKey);

        Button save = new Button(this);
        save.setText("SAVE API KEY");
        main.addView(save);

        save.setOnClickListener(v -> {
            getPreferences(0).edit()
                .putString("key",apiKey.getText().toString().trim())
                .apply();
            KEY = apiKey.getText().toString().trim();
            addMessage("SYSTEM","API Key saved.");
        });

        KEY = getPreferences(0).getString("key","");
        apiKey.setText(KEY);
    }

    void addMessage(String who,String message) {

        TextView text = new TextView(this);
        text.setText(who + "  ›  " + message);
        text.setTextColor(who.equals("YOU") ?
            Color.WHITE : cyan);
        text.setTextSize(14);
        text.setPadding(10,12,10,12);

        chat.addView(text);
    }

    void sendMessage() {

        String q = input.getText().toString().trim();

        if(q.isEmpty()) return;

        input.setText("");
        addMessage("YOU",q);

        processCommand(q);
    }

    void processCommand(String q) {

        String s = q.toLowerCase(Locale.ROOT);

        if(s.contains("সময়") || s.contains("time")) {

            String time = new java.text.SimpleDateFormat(
                "hh:mm a",Locale.getDefault()
            ).format(new Date());

            reply("এখন সময় " + time);

        } else if(s.contains("তারিখ") || s.contains("date")) {

            String date = new java.text.SimpleDateFormat(
                "dd MMMM yyyy",new Locale("bn","BD")
            ).format(new Date());

            reply("আজ " + date);

        } else if(s.contains("youtube")) {

            startActivity(new Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://youtube.com")
            ));

            reply("YouTube খুলে দিচ্ছি Sir.");

        } else {

            if(KEY.isEmpty()) {
                reply("অনলাইন AI চালাতে Gemini API Key প্রয়োজন।");
            } else {
                askAI(q);
            }
        }
    }

    void reply(String answer) {

        addMessage("JARVIS",answer);

        if(tts != null) {
            tts.speak(answer,TextToSpeech.QUEUE_FLUSH,null,"reply");
        }

        status.setText("● RESPONSE READY");
    }

    void askAI(String question) {

        status.setText("● THINKING...");

        new Thread(() -> {

            HttpURLConnection connection = null;

            try {

                URL url = new URL(
                    "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                    + URLEncoder.encode(KEY,"UTF-8")
                );

                connection = (HttpURLConnection)url.openConnection();

                connection.setRequestMethod("POST");
                connection.setDoOutput(true);
                connection.setRequestProperty(
                    "Content-Type","application/json"
                );

                JSONObject part = new JSONObject();

                part.put("text",
                    "You are JARVIS, a helpful personal AI assistant. " +
                    "Reply naturally in Bengali when the user speaks Bengali. " +
                    "Be polite and concise. User: " + question
                );

                JSONObject body = new JSONObject();

                body.put("contents",
                    new JSONArray().put(
                        new JSONObject().put(
                            "parts",new JSONArray().put(part)
                        )
                    )
                );

                OutputStream os = connection.getOutputStream();

                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                int code = connection.getResponseCode();

                InputStream stream = code < 400 ?
                    connection.getInputStream() :
                    connection.getErrorStream();

                ByteArrayOutputStream output =
                    new ByteArrayOutputStream();

                byte[] buffer = new byte[4096];
                int n;

                while((n=stream.read(buffer))!=-1) {
                    output.write(buffer,0,n);
                }

                JSONObject result = new JSONObject(
                    output.toString("UTF-8")
                );

                String answer;

                if(code >= 400) {
                    answer = "AI সার্ভারে সমস্যা হয়েছে। API Key পরীক্ষা করো।";
                } else {
                    answer = result
                        .getJSONArray("candidates")
                        .getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")
                        .getJSONObject(0)
                        .getString("text");
                }

                final String response = answer;

                runOnUiThread(() -> reply(response));

            } catch(Exception e) {

                runOnUiThread(() ->
                    reply("দুঃখিত Sir, সংযোগ করা যাচ্ছে না।")
                );

            } finally {

                if(connection != null) {
                    connection.disconnect();
                }
            }

        }).start();
    }

    void listen() {

        if(!SpeechRecognizer.isRecognitionAvailable(this)) {
            reply("Speech Recognition পাওয়া যাচ্ছে না।");
            return;
        }

        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},100
            );

            return;
        }

        try {

            if(speech != null) speech.destroy();

            speech = SpeechRecognizer.createSpeechRecognizer(this);

            speech.setRecognitionListener(
                new RecognitionListener() {

                    public void onReadyForSpeech(Bundle b) {
                        status.setText("● LISTENING...");
                    }

                    public void onBeginningOfSpeech() {}
                    public void onRmsChanged(float f) {}
                    public void onBufferReceived(byte[] b) {}
                    public void onEndOfSpeech() {}

                    public void onError(int e) {
                        status.setText("● SYSTEM READY");
                    }

                    public void onResults(Bundle b) {

                        ArrayList<String> results =
                            b.getStringArrayList(
                                SpeechRecognizer.RESULTS_RECOGNITION
                            );

                        if(results != null && !results.isEmpty()) {
                            input.setText(results.get(0));
                            sendMessage();
                        }
                    }

                    public void onPartialResults(Bundle b) {}
                    public void onEvent(int a,Bundle b) {}
                }
            );

            Intent intent = new Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            );

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,"bn-BD"
            );

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );

            speech.startListening(intent);

        } catch(Exception e) {
            reply("মাইক্রোফোন চালু করা যাচ্ছে না।");
        }
    }

    @Override
    protected void onDestroy() {

        if(speech != null) speech.destroy();

        if(tts != null) {
            tts.stop();
            tts.shutdown();
        }

        super.onDestroy();
    }
    }
