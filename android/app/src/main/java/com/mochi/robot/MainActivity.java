package com.mochi.robot;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.Uri;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends FragmentActivity {
    private static final String PREFS = "mochi_control";
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private EditText hostInput;
    private EditText destinationInput;
    private TextView statusText;
    private TextView robotText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(12, 14, 18));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(page);

        page.addView(text("MOCHI CONTROL", 24, Color.WHITE, true));
        TextView subtitle = text("DUAL DISPLAY  •  ESP32-C3  •  ST7735S", 11, 0xFFB7BBC5, false);
        subtitle.setPadding(0, dp(4), 0, dp(14));
        page.addView(subtitle);

        LinearLayout robotCard = card();
        robotCard.addView(sectionTitle("KONEKSI ROBOT"));
        hostInput = input(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString("robot_host", "192.168.4.1"), "IP Mochi (contoh 192.168.4.1)");
        robotCard.addView(hostInput);
        Button connect = button("UJI KONEKSI", true);
        robotCard.addView(connect);
        Button fullSettings = button("PENGATURAN LENGKAP", false);
        robotCard.addView(fullSettings);
        robotText = text("Belum terhubung", 12, 0xFFCDD1D8, false);
        robotCard.addView(robotText);
        connect.setOnClickListener(v -> testRobotConnection());
        fullSettings.setOnClickListener(v -> {
            String host = saveRobotHost();
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("http://" + host + "/")));
            } catch (Exception e) {
                toast("Browser tidak dapat dibuka: " + e.getMessage());
            }
        });
        page.addView(robotCard);

        LinearLayout navCard = card();
        navCard.addView(sectionTitle("NAVIGASI GOOGLE MAPS"));
        destinationInput = input("", "Masukkan alamat atau nama tempat tujuan");
        navCard.addView(destinationInput);
        TextView hint = text(
                "MULAI akan membuka aplikasi Google Maps. Petunjuk belokan, jarak ke belokan, dan nama jalan tampil di Google Maps; tidak disalin otomatis ke TFT.",
                12, 0xFFB7BBC5, false);
        hint.setPadding(0, dp(5), 0, dp(10));
        navCard.addView(hint);

        LinearLayout navButtons = new LinearLayout(this);
        navButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button start = button("BUKA GOOGLE MAPS", true);
        Button stop = button("SELESAI", false);
        navButtons.addView(start, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        stopLp.leftMargin = dp(8);
        navButtons.addView(stop, stopLp);
        navCard.addView(navButtons);

        start.setOnClickListener(v -> {
            String destination = destinationInput.getText().toString().trim();
            if (destination.isEmpty()) {
                toast("Isi tujuan terlebih dahulu");
                return;
            }
            hideKeyboard();
            saveRobotHost();
            openGoogleMaps(destination);
        });
        stop.setOnClickListener(v -> {
            robotPost("/api/nav", "state=stopped");
            setStatus("Penanda navigasi TFT dihapus. Google Maps harus dihentikan dari aplikasinya.");
        });
        page.addView(navCard);

        LinearLayout actions = card();
        actions.addView(sectionTitle("KONTROL WAJAH MOCHI"));

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button happy = button("SENANG", false);
        Button surprise = button("KAGET", false);
        row1.addView(happy, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams r1p = new LinearLayout.LayoutParams(0, dp(46), 1);
        r1p.leftMargin = dp(8);
        row1.addView(surprise, r1p);
        actions.addView(row1);
        happy.setOnClickListener(v -> robotPost("/api/main", "k=senang"));
        surprise.setOnClickListener(v -> robotPost("/api/main", "k=kaget"));

        LinearLayout row2 = new LinearLayout();
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button sleep = button("TIDUR", false);
        Button wake = button("BANGUN", false);
        row2.addView(sleep, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams r2p = new LinearLayout.LayoutParams(0, dp(46), 1);
        r2p.leftMargin = dp(8);
        row2.addView(wake, r2p);
        actions.addView(row2);
        sleep.setOnClickListener(v -> robotPost("/api/aksi", "a=tidur"));
        wake.setOnClickListener(v -> robotPost("/api/aksi", "a=bangun"));
        page.addView(actions);

        statusText = text("Siap. Sambungkan HP ke Wi-Fi Mochi untuk kontrol robot dan TFT.", 12, 0xFFB7BBC5, false);
        statusText.setPadding(dp(4), dp(14), dp(4), 0);
        page.addView(statusText);

        setContentView(scroll);
    }

    private void openGoogleMaps(String destination) {
        // Handoff satu arah ke aplikasi Maps. Google Maps tidak menyediakan feed belokan
        // untuk dikonsumsi aplikasi pemanggil melalui intent ini.
        Uri navigationUri = Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d");
        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        mapsIntent.setPackage("com.google.android.apps.maps");

        try {
            startActivity(mapsIntent);
            robotPost("/api/nav", "state=external");
            setStatus("Google Maps dibuka. TFT hanya menampilkan pemberitahuan navigasi eksternal.");
        } catch (Exception mapsNotAvailable) {
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination="
                    + Uri.encode(destination) + "&travelmode=driving&dir_action=navigate");
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
                robotPost("/api/nav", "state=external");
                setStatus("Google Maps dibuka melalui browser. Data belokan tidak diteruskan ke TFT.");
            } catch (Exception e) {
                setStatus("Google Maps/browser tidak dapat dibuka: " + e.getMessage());
            }
        }
    }

    private String saveRobotHost() {
        String host = normalizeHost(hostInput.getText().toString());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("robot_host", host).apply();
        return host;
    }

    private void testRobotConnection() {
        String host = saveRobotHost();
        setStatus("Menghubungi Mochi...");
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = openRobotConnection(host, "/api/info");
                connection.setConnectTimeout(2500);
                connection.setReadTimeout(2500);
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode();
                BufferedReader reader = new BufferedReader(new InputStreamReader(
                        code < 400 ? connection.getInputStream() : connection.getErrorStream(),
                        StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                JSONObject json = new JSONObject(response.toString());
                setStatus("Terhubung ke Mochi v" + json.optString("v", "?")
                        + " • TFT: " + (json.optInt("tft", 0) == 1 ? "OK" : "tidak terdeteksi"));
                runOnUiThread(() -> robotText.setText("Terhubung • " + host));
            } catch (Exception e) {
                setStatus("Tidak dapat terhubung. Pastikan HP tersambung ke Wi-Fi Mochi (192.168.4.1). "
                        + e.getMessage());
                runOnUiThread(() -> robotText.setText("Belum terhubung"));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void robotPost(String path, String body) {
        String host = saveRobotHost();
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = openRobotConnection(host, path);
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(2000);
                connection.setReadTimeout(2000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IllegalStateException("HTTP " + code);
            } catch (Exception e) {
                setStatus("Perintah ke Mochi gagal: " + e.getMessage());
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    /**
     * Route local ESP32 traffic over the Wi-Fi network that owns its route.
     * This lets the phone keep mobile data available for Google Maps where supported.
     */
    private HttpURLConnection openRobotConnection(String host, String path) throws Exception {
        URL url = new URL("http://" + host + path);
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            InetAddress target = InetAddress.getByName(host);
            for (Network network : cm.getAllNetworks()) {
                NetworkCapabilities caps = cm.getNetworkCapabilities(network);
                if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
                LinkProperties links = cm.getLinkProperties(network);
                if (links == null) continue;
                for (RouteInfo route : links.getRoutes()) {
                    if (route.matches(target)) {
                        return (HttpURLConnection) network.openConnection(url);
                    }
                }
            }
        }
        return (HttpURLConnection) url.openConnection();
    }

    private String normalizeHost(String input) {
        String host = input == null ? "" : input.trim();
        host = host.replace("http://", "").replace("https://", "");
        while (host.endsWith("/")) host = host.substring(0, host.length() - 1);
        return host.isEmpty() ? "192.168.4.1" : host;
    }

    private void setStatus(String message) {
        runOnUiThread(() -> statusText.setText(message));
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(destinationInput.getWindowToken(), 0);
        } catch (Exception ignored) { }
    }

    private void toast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private TextView sectionTitle(String value) {
        TextView view = text(value, 13, Color.WHITE, true);
        view.setPadding(0, 0, 0, dp(10));
        return view;
    }

    private EditText input(String value, String hint) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setText(value);
        edit.setHint(hint);
        edit.setTextColor(Color.WHITE);
        edit.setHintTextColor(0xFF9298A4);
        edit.setTextSize(14);
        edit.setPadding(dp(12), dp(4), dp(12), dp(4));
        edit.setBackground(roundRect(0xFF20242C, 0xFF424956, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.bottomMargin = dp(9);
        edit.setLayoutParams(lp);
        return edit;
    }

    private Button button(String label, boolean primary) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setAllCaps(false);
        button.setTextColor(primary ? Color.BLACK : Color.WHITE);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(roundRect(primary ? 0xFFE8E9EC : 0xFF2B303A, 0xFF515966, 12));
        return button;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(14), dp(14), dp(14), dp(14));
        card.setBackground(cardBackground());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        card.setLayoutParams(lp);
        return card;
    }

    private GradientDrawable cardBackground() {
        return roundRect(0xFF191D24, 0xFF303743, 16);
    }

    private GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(fill);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        io.shutdownNow();
        super.onDestroy();
    }
}
