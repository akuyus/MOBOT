package com.mochi.robot;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import java.net.InetAddress;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.libraries.navigation.NavigationApi;
import com.google.android.libraries.navigation.NavigationFragment;
import com.google.android.libraries.navigation.Navigator;
import com.google.android.libraries.navigation.RouteDescription;
import com.google.android.libraries.navigation.RoutingOptions;
import com.google.android.libraries.navigation.Waypoint;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends FragmentActivity {
    private static final int REQ_LOCATION = 501;
    private static final int MAP_FRAME_ID = 8101;
    private static final String PREFS = "mochi_control";
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private EditText hostInput;
    private EditText destinationInput;
    private TextView statusText;
    private TextView robotText;
    private FrameLayout mapFrame;
    private NavigationFragment navFragment;
    private GoogleMap googleMap;
    private Navigator navigator;
    private String pendingDestination = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        if (savedInstanceState == null) {
            navFragment = NavigationFragment.newInstance();
            getSupportFragmentManager().beginTransaction()
                    .replace(MAP_FRAME_ID, navFragment)
                    .commit();
        } else {
            navFragment = (NavigationFragment) getSupportFragmentManager()
                    .findFragmentById(MAP_FRAME_ID);
        }
        getSupportFragmentManager().executePendingTransactions();
        if (navFragment != null) {
            navFragment.getMapAsync(map -> googleMap = map);
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(12, 14, 18));

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(16), dp(16), dp(24));
        scroll.addView(page);

        TextView title = text("MOCHI CONTROL", 24, Color.WHITE, true);
        page.addView(title);
        TextView subtitle = text("DUAL DISPLAY  •  ESP32-C3  •  ST7735S", 11, 0xFFB7BBC5, false);
        subtitle.setPadding(0, dp(4), 0, dp(14));
        page.addView(subtitle);

        mapFrame = new FrameLayout(this);
        mapFrame.setId(MAP_FRAME_ID);
        mapFrame.setBackground(cardBackground());
        LinearLayout.LayoutParams mapLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(260));
        mapLp.bottomMargin = dp(14);
        page.addView(mapFrame, mapLp);

        LinearLayout robotCard = card();
        robotCard.addView(sectionTitle("KONEKSI ROBOT"));
        hostInput = input(getSharedPreferences(PREFS, MODE_PRIVATE).getString("robot_host", "192.168.4.1"), "IP Mochi (contoh 192.168.4.1)");
        robotCard.addView(hostInput);
        Button connect = button("UJI KONEKSI", true);
        robotCard.addView(connect);
        Button fullSettings = button("PENGATURAN LENGKAP", false);
        robotCard.addView(fullSettings);
        robotText = text("Belum terhubung", 12, 0xFFCDD1D8, false);
        robotCard.addView(robotText);
        connect.setOnClickListener(v -> testRobotConnection());
        fullSettings.setOnClickListener(v -> {
            String host = normalizeHost(hostInput.getText().toString());
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("robot_host", host).apply();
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
        TextView hint = text("Masukkan tujuan. Petunjuk belokan dikirim ke TFT belakang. Tetap aktifkan data seluler karena Wi-Fi Mochi hanya jaringan lokal.", 12, 0xFFB7BBC5, false);
        hint.setPadding(0, dp(5), 0, dp(10));
        navCard.addView(hint);
        LinearLayout navButtons = new LinearLayout(this);
        navButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button start = button("MULAI", true);
        Button stop = button("BERHENTI", false);
        navButtons.addView(start, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        stopLp.leftMargin = dp(8);
        navButtons.addView(stop, stopLp);
        navCard.addView(navButtons);
        start.setOnClickListener(v -> {
            String dest = destinationInput.getText().toString().trim();
            if (dest.isEmpty()) { toast("Isi tujuan terlebih dahulu"); return; }
            hideKeyboard();
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putString("robot_host", normalizeHost(hostInput.getText().toString())).apply();
            ensureLocationAndNavigate(dest);
        });
        stop.setOnClickListener(v -> stopNavigation());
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

        LinearLayout row2 = new LinearLayout(this);        row2.setOrientation(LinearLayout.HORIZONTAL);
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

        statusText = text("Siap. Hubungkan ke Wi-Fi Mochi agar layar TFT menerima instruksi.", 12, 0xFFB7BBC5, false);
        statusText.setPadding(dp(4), dp(14), dp(4), 0);
        page.addView(statusText);

        setContentView(scroll);
    }

    private void ensureLocationAndNavigate(String destination) {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            pendingDestination = destination;
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        initializeNavigator(destination);
    }

    private void initializeNavigator(String destination) {
        if (navigator != null) {
            geocodeAndRoute(destination);
            return;
        }
        setStatus("Menyiapkan Google Navigation SDK...");
        NavigationApi.getNavigator(this, new NavigationApi.NavigatorListener() {
            @Override public void onNavigatorReady(@NonNull Navigator readyNavigator) {
                navigator = readyNavigator;
                boolean registered = navigator.registerServiceForNavUpdates(
                        getPackageName(), NavInfoReceivingService.class.getName(), 1);
                setStatus(registered ? "Navigasi siap. Mencari tujuan..." :
                        "Navigator siap, tetapi layanan feed TFT gagal didaftarkan.");
                geocodeAndRoute(destination);
            }

            @Override public void onError(@NavigationApi.ErrorCode int errorCode) {
                setStatus("Google Navigation gagal diinisialisasi: " + errorCode);
                toast("Periksa API key, billing, internet, dan izin lokasi");
            }
        });
    }

    private void geocodeAndRoute(String destination) {
        io.execute(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> results = geocoder.getFromLocationName(destination, 1);
                if (results == null || results.isEmpty() || !results.get(0).hasLatitude()) {
                    setStatus("Tujuan tidak ditemukan. Coba alamat yang lebih lengkap.");
                    return;
                }
                Address address = results.get(0);
                double lat = address.getLatitude();
                double lon = address.getLongitude();
                runOnUiThread(() -> requestRoute(destination, lat, lon));
            } catch (Exception e) {
                setStatus("Pencarian alamat gagal: " + e.getMessage());
            }
        });
    }

    private void requestRoute(String destination, double lat, double lon) {
        try {
            Waypoint waypoint = Waypoint.builder()
                    .setLatLng(lat, lon)
                    .setTitle(destination)
                    .build();
            RoutingOptions options = new RoutingOptions();
            options.travelMode(RoutingOptions.TravelMode.DRIVING);
            setStatus("Menghitung rute ke " + destination + "...");
            navigator.setDestination(waypoint, options, (RouteDescription description) -> {
                if (description.getRouteStatus() == Navigator.RouteStatus.OK) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("nav_active", true).apply();
                    navigator.startGuidance();
                    if (googleMap != null) {
                        googleMap.followMyLocation(GoogleMap.CameraPerspective.TILTED);
                    }
                    setStatus("Navigasi aktif. Balik Mochi untuk melihat petunjuk di TFT.");
                } else {
                    setStatus("Rute tidak tersedia: " + description.getRouteStatus());
                }
            });
        } catch (Exception e) {
            setStatus("Gagal membuat rute: " + e.getMessage());
        }
    }

    private void stopNavigation() {
        if (navigator != null) {
            try { navigator.stopGuidance(); } catch (Exception ignored) { }
            try { navigator.clearDestinations(); } catch (Exception ignored) { }
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("nav_active", false).apply();
        robotPost("/api/nav", "state=stopped");
        setStatus("Navigasi dihentikan.");
    }

    private void testRobotConnection() {
        String host = normalizeHost(hostInput.getText().toString());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("robot_host", host).apply();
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
                        code < 400 ? connection.getInputStream() : connection.getErrorStream(), StandardCharsets.UTF_8));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                JSONObject json = new JSONObject(response.toString());
                setStatus("Terhubung ke Mochi v" + json.optString("v", "?") +
                        " • TFT: " + (json.optInt("tft", 0) == 1 ? "OK" : "tidak terdeteksi"));
                runOnUiThread(() -> robotText.setText("Terhubung • " + host));
            } catch (Exception e) {
                setStatus("Tidak dapat terhubung. Pastikan HP tersambung ke Wi-Fi Mochi (192.168.4.1). " + e.getMessage());
                runOnUiThread(() -> robotText.setText("Belum terhubung"));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void robotPost(String path, String body) {
        String host = normalizeHost(hostInput.getText().toString());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("robot_host", host).apply();
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection = openRobotConnection(host, path);
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(2000);
                connection.setReadTimeout(2000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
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
     * Keep Google Navigation on Android's default internet network while sending local
     * robot HTTP traffic explicitly over the Wi-Fi network whose routes reach the ESP32.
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
                    }                }
            }
        }
        // Fallback for Android versions/devices that do not expose a matching Wi-Fi route.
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
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private TextView sectionTitle(String value) {
        TextView v = text(value, 13, Color.WHITE, true);
        v.setPadding(0, 0, 0, dp(10));
        return v;
    }

    private EditText input(String value, String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setText(value);
        e.setHint(hint);
        e.setTextColor(Color.WHITE);
        e.setHintTextColor(0xFF9298A4);
        e.setTextSize(14);
        e.setPadding(dp(12), dp(4), dp(12), dp(4));
        e.setBackground(roundRect(0xFF20242C, 0xFF424956, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.bottomMargin = dp(9);
        e.setLayoutParams(lp);
        return e;
    }

    private Button button(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(12);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.BLACK : Color.WHITE);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setBackground(roundRect(primary ? 0xFFE8E9EC : 0xFF2B303A, 0xFF515966, 12));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        c.setBackground(cardBackground());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        c.setLayoutParams(lp);
        return c;
    }

    private GradientDrawable cardBackground() {
        return roundRect(0xFF191D24, 0xFF303743, 16);
    }

    private GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        d.setStroke(dp(1), stroke);
        return d;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            String destination = pendingDestination;
            pendingDestination = "";
            initializeNavigator(destination);
        } else if (requestCode == REQ_LOCATION) {
            setStatus("Izin lokasi diperlukan untuk navigasi belokan demi belokan.");
        }
    }

    @Override
    protected void onDestroy() {
        // Lepaskan sesi navigasi dan service feed ketika Activity benar-benar ditutup.
        if (navigator != null) {
            try { navigator.stopGuidance(); } catch (Exception ignored) { }
            try { navigator.clearDestinations(); } catch (Exception ignored) { }
            try { navigator.unregisterServiceForNavUpdates(); } catch (Exception ignored) { }
            try { navigator.cleanup(); } catch (Exception ignored) { }
            navigator = null;
        }
        io.shutdownNow();
        super.onDestroy();
    }
}