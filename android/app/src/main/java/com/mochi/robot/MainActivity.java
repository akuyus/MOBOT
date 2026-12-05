package com.mochi.robot;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.BitmapShader;
import android.graphics.Typeface;
import android.graphics.Matrix;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.IpPrefix;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.net.Uri;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.provider.OpenableColumns;
import android.util.Xml;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.Locale;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "mochi_control";
    private static final int REQ_GPX_FILE = 5101;
    private static final int REQ_GPX_LOCATION = 5102;
    private static final int BG = 0xFF0C0E13;
    private static final int CARD = 0xFF191E28;
    private static final int MUTED = 0xFFB6BECC;
    private static final int ACCENT = 0xFFF0D9B5;
    private final ExecutorService io = Executors.newSingleThreadExecutor();

    private EditText hostInput;
    private EditText destinationInput;
    private TextView statusText;
    private TextView robotText;
    private TextView networkHint;
    private LinearLayout modeContainer;
    private Button expressionTab;
    private Button mapsTab;
    private Button gpxTab;
    private WebView oledWebView;
    private String activeMode = "expression";
    private boolean showingGuide = false;
    private String firmwareCache;

    private final ArrayList<GpxPoint> gpxPoints = new ArrayList<>();
    private String gpxName = "";
    private double gpxTotalMeters = 0;
    private TextView gpxInfo;
    private GpxPreviewView gpxPreview;
    private LocationManager locationManager;
    private LocationListener gpxLocationListener;
    private boolean gpxTracking = false;
    private boolean gpxLocationUpdatesRegistered = false;
    private int gpxNearestIndex = 0;
    private long gpxLastSentMillis = 0;
    private double gpxUserLat = Double.NaN, gpxUserLon = Double.NaN;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        showMode("expression");
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(14), dp(16), dp(26));
        scroll.addView(page);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        AvatarView avatar = new AvatarView(this);
        header.addView(avatar, new LinearLayout.LayoutParams(dp(58), dp(58)));
        LinearLayout heading = new LinearLayout(this);
        heading.setOrientation(LinearLayout.VERTICAL);
        heading.setPadding(dp(12), 0, 0, 0);
        heading.addView(text("MOCHI ROBOT", 23, Color.WHITE, true));
        heading.addView(text("MOBOT  •  ESP32-C3  •  OLED 128×64", 10, MUTED, false));
        header.addView(heading, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        page.addView(header);

        TextView intro = text("Ekspresi, Google Maps, dan Maps melalui file GPX.", 13, MUTED, false);
        intro.setPadding(dp(2), dp(12), 0, dp(12));
        page.addView(intro);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        expressionTab = button("EKSPRESI", true);
        mapsTab = button("GOOGLE MAPS", false);
        gpxTab = button("MAPS GPX", false);
        expressionTab.setTextSize(10);
        mapsTab.setTextSize(10);
        gpxTab.setTextSize(10);
        tabs.addView(expressionTab, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams mapsLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        mapsLp.leftMargin = dp(5);
        tabs.addView(mapsTab, mapsLp);
        LinearLayout.LayoutParams gpxLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        gpxLp.leftMargin = dp(5);
        tabs.addView(gpxTab, gpxLp);
        page.addView(tabs);
        expressionTab.setOnClickListener(v -> showMode("expression"));
        mapsTab.setOnClickListener(v -> showMode("navigation"));
        gpxTab.setOnClickListener(v -> showMode("gpx"));

        LinearLayout connection = card();
        connection.addView(sectionTitle("KONEKSI ROBOT"));
        hostInput = input(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString("robot_host", "192.168.4.1"), "Alamat robot, contoh 192.168.4.1");
        connection.addView(hostInput);
        Button connect = button("UJI KONEKSI KE MOCHI", true);
        connection.addView(connect, matchHeight(dp(46)));
        connect.setOnClickListener(v -> testRobotConnection());
        robotText = text("Belum terhubung", 12, MUTED, false);
        robotText.setPadding(0, dp(8), 0, dp(2));
        connection.addView(robotText);
        networkHint = text("Sambungkan HP ke Wi-Fi Mochi-XXXX. Tulisan “Tanpa internet” pada Wi-Fi adalah normal.", 11, MUTED, false);
        networkHint.setPadding(0, dp(4), 0, 0);
        connection.addView(networkHint);
        page.addView(connection);

        modeContainer = new LinearLayout(this);
        modeContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(modeContainer);

        statusText = text("Siap. Pilih salah satu dari tiga bagian Mochi.", 12, MUTED, false);
        statusText.setPadding(dp(4), dp(8), dp(4), 0);
        page.addView(statusText);

        setContentView(scroll);
    }

    private void showMode(String mode) {
        activeMode = mode;
        showingGuide = false;
        bindProcessToNetwork(null);
        if (expressionTab != null) {
            styleTab(expressionTab, "expression".equals(mode));
            styleTab(mapsTab, "navigation".equals(mode));
            styleTab(gpxTab, "gpx".equals(mode));
        }
        if (modeContainer == null) return;
        modeContainer.removeAllViews();
        if ("expression".equals(mode)) showOledMode();
        else if ("navigation".equals(mode)) showNavigationMode();
        else showGpxMode();
    }

    private void showNavigationMode() {
        LinearLayout navCard = card();
        navCard.addView(sectionTitle("NAVIGASI GOOGLE MAPS"));
        destinationInput = input("", "Masukkan alamat atau nama tempat tujuan");
        navCard.addView(destinationInput);
        TextView note = text(
                "Google Maps berjalan di HP. Petunjuk belokan tidak dibaca otomatis oleh aplikasi Mochi; gunakan tab Maps GPX untuk mengirim arah dari file GPX ke OLED.",
                12, MUTED, false);
        note.setPadding(0, dp(4), 0, dp(10));
        navCard.addView(note);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button start = button("BUKA GOOGLE MAPS", true);
        Button stop = button("SELESAI", false);
        buttons.addView(start, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        stopLp.leftMargin = dp(8);
        buttons.addView(stop, stopLp);
        navCard.addView(buttons);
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
        stop.setOnClickListener(v -> setStatus("Tutup navigasi langsung dari aplikasi Google Maps."));
        modeContainer.addView(navCard);

        LinearLayout info = card();
        info.addView(sectionTitle("LAYAR ROBOT"));
        info.addView(text("OLED tetap menampilkan wajah Mochi. Untuk arah dan jarak ke titik rute berikutnya pada OLED, impor GPX di bagian Maps GPX.", 12, MUTED, false));
        modeContainer.addView(info);
    }

    private void showOledMode() {
        LinearLayout panelCard = card();
        panelCard.addView(sectionTitle("PANEL OLED LENGKAP"));
        panelCard.addView(text("Panel ekspresi Mochi: katalog wajah, mood, kebutuhan lapar/haus/capek, tombol makan/minum, bermain/istirahat, dan sakelar sistem kebutuhan otomatis.", 12, MUTED, false));

        LinearLayout quick = new LinearLayout(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        Button happy = button("SENANG", false);
        Button surprise = button("KAGET", false);
        Button sleep = button("TIDUR", false);
        Button wake = button("BANGUN", false);
        quick.addView(happy, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(0, dp(44), 1);
        q2.leftMargin = dp(5);
        quick.addView(surprise, q2);
        LinearLayout.LayoutParams q3 = new LinearLayout.LayoutParams(0, dp(44), 1);
        q3.leftMargin = dp(5);
        quick.addView(sleep, q3);
        LinearLayout.LayoutParams q4 = new LinearLayout.LayoutParams(0, dp(44), 1);
        q4.leftMargin = dp(5);
        quick.addView(wake, q4);
        LinearLayout.LayoutParams quickLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        quickLp.topMargin = dp(12);
        panelCard.addView(quick, quickLp);
        happy.setOnClickListener(v -> robotPost("/api/main", "k=senang"));
        surprise.setOnClickListener(v -> robotPost("/api/main", "k=kaget"));
        sleep.setOnClickListener(v -> robotPost("/api/aksi", "a=tidur"));
        wake.setOnClickListener(v -> robotPost("/api/aksi", "a=bangun"));

        LinearLayout toolbar = new LinearLayout(this);
        toolbar.setOrientation(LinearLayout.HORIZONTAL);
        Button refresh = button("MUAT ULANG PANEL", false);
        Button guide = button("WIRING & KODE", true);
        toolbar.addView(refresh, new LinearLayout.LayoutParams(0, dp(44), 1));
        LinearLayout.LayoutParams guideLp = new LinearLayout.LayoutParams(0, dp(44), 1);
        guideLp.leftMargin = dp(7);
        toolbar.addView(guide, guideLp);
        LinearLayout.LayoutParams toolbarLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        toolbarLp.topMargin = dp(10);
        panelCard.addView(toolbar, toolbarLp);
        refresh.setOnClickListener(v -> openOledPanel());
        guide.setOnClickListener(v -> showGuide());
        modeContainer.addView(panelCard);

        oledWebView = new WebView(this);
        oledWebView.setBackgroundColor(Color.WHITE);
        oledWebView.getSettings().setJavaScriptEnabled(true);
        oledWebView.getSettings().setDomStorageEnabled(true);
        oledWebView.getSettings().setLoadsImagesAutomatically(true);
        oledWebView.setOverScrollMode(View.OVER_SCROLL_NEVER);
        oledWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals(normalizeHost(hostInput.getText().toString()))
                        || host.equals("192.168.4.1") || host.equals("mochi.local"))) {
                    return false;
                }
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                } catch (Exception e) {
                    toast("Tautan tidak dapat dibuka");
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                setStatus("Panel OLED Mochi berhasil dibuka di aplikasi.");
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    setStatus("Panel OLED gagal dimuat. Periksa Wi-Fi Mochi dan tekan Muat Ulang Panel.");
                }
            }
        });
        oledWebView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(660));
        webLp.bottomMargin = dp(12);
        modeContainer.addView(oledWebView, webLp);
        openOledPanel();
    }

    private void openOledPanel() {
        if (oledWebView == null) return;
        String host = saveRobotHost();
        setStatus("Memeriksa jalur Wi-Fi ke " + host + "...");
        io.execute(() -> {
            try {
                Network network = findWifiNetworkForHost(host);
                if (network == null) {
                    String details = describeWifiNetworks();
                    runOnUiThread(() -> {
                        oledWebView.loadDataWithBaseURL(null, connectionHelpHtml(details), "text/html", "UTF-8", null);
                        setStatus(connectionHelpText(details));
                    });
                    return;
                }
                runOnUiThread(() -> {
                    try {
                        bindProcessToNetwork(network);
                        oledWebView.loadUrl("http://" + host + "/");
                        setStatus("Membuka panel OLED dari Mochi...");
                    } catch (Exception e) {
                        setStatus("Tidak dapat membuka panel OLED: " + e.getMessage());
                    }
                });
            } catch (Exception e) {
                setStatus("Pemeriksaan jaringan gagal: " + e.getMessage());
            }
        });
    }

    private void showGuide() {
        showingGuide = true;
        if (oledWebView != null) {
            oledWebView.stopLoading();
            oledWebView = null;
        }
        bindProcessToNetwork(null);
        modeContainer.removeAllViews();

        LinearLayout head = card();
        Button back = button("‹  KEMBALI KE KONTROL OLED", false);
        head.addView(back, matchHeight(dp(44)));
        back.setOnClickListener(v -> showMode("expression"));
        head.addView(sectionTitle("PANDUAN WIRING MOCHI V2"));
        head.addView(text("Board: ESP32-C3 SuperMini dengan satu OLED SSD1306 128 × 64. Gunakan tegangan 3,3 V dan cocokkan label pin sebelum menyolder.", 12, MUTED, false));
        Button copyWiring = button("SALIN DIAGRAM WIRING", false);
        head.addView(copyWiring, matchHeight(dp(42)));
        copyWiring.setOnClickListener(v -> {
            try {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("MOCHI_WIRING.md", readAsset("MOCHI_WIRING.md")));
                toast("Diagram wiring disalin");
            } catch (Exception e) {
                toast("Panduan wiring tidak dapat dibaca");
            }
        });
        modeContainer.addView(head);

        LinearLayout oled = card();
        oled.addView(sectionTitle("OLED SSD1306 128 × 64  •  I²C"));
        addWire(oled, "VCC", "3V3");
        addWire(oled, "GND", "GND");
        addWire(oled, "SDA", "GPIO 0");
        addWire(oled, "SCL", "GPIO 1");
        modeContainer.addView(oled);

        LinearLayout caution = card();
        caution.addView(sectionTitle("CATATAN PEMASANGAN"));
        caution.addView(text("• Satukan GND ESP32 dan OLED.\n• Jangan memberi 5 V ke pin logika modul yang hanya menerima 3,3 V.\n• Periksa pinout clone ESP32-C3 dan urutan label pada modul OLED sebelum menyolder.\n• Firmware mencoba alamat I²C 0x3C dan 0x3D.", 12, MUTED, false));
        modeContainer.addView(caution);

        LinearLayout code = card();
        code.addView(sectionTitle("FIRMWARE LENGKAP"));
        code.addView(text("Source firmware yang sama dengan paket build MOBOT ini disertakan di dalam aplikasi sebagai MochiRobot_v2.ino.", 12, MUTED, false));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button show = button("TAMPILKAN KODE", true);
        Button copy = button("SALIN KODE", false);
        actions.addView(show, new LinearLayout.LayoutParams(0, dp(46), 1));
        LinearLayout.LayoutParams copyLp = new LinearLayout.LayoutParams(0, dp(46), 1);
        copyLp.leftMargin = dp(8);
        actions.addView(copy, copyLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(10);
        code.addView(actions, actionsLp);

        TextView codeView = text("", 10, 0xFFE0E5EF, false);
        codeView.setTypeface(Typeface.MONOSPACE);
        codeView.setTextIsSelectable(true);
        codeView.setPadding(dp(10), dp(10), dp(10), dp(10));
        codeView.setBackground(roundRect(0xFF10141C, 0xFF353D4B, 10));
        codeView.setVisibility(View.GONE);
        LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420));
        codeLp.topMargin = dp(10);
        code.addView(codeView, codeLp);

        show.setOnClickListener(v -> {
            if (codeView.getVisibility() == View.VISIBLE) {
                codeView.setVisibility(View.GONE);
                show.setText("TAMPILKAN KODE");
            } else {
                String source = getFirmware();
                codeView.setText(source == null ? "File firmware tidak dapat dibaca." : source);
                codeView.setVisibility(View.VISIBLE);
                show.setText("SEMBUNYIKAN KODE");
            }
        });
        copy.setOnClickListener(v -> {
            String source = getFirmware();
            if (source == null) {
                toast("File firmware tidak tersedia");
                return;
            }
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("MochiRobot_v2.ino", source));
            toast("Kode firmware disalin");
        });
        modeContainer.addView(code);
    }

    private void addWire(LinearLayout parent, String from, String to) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        TextView left = text(from, 13, MUTED, false);
        TextView right = text(to, 13, Color.WHITE, true);
        right.setGravity(Gravity.RIGHT);
        row.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(right, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        parent.addView(row);
        View line = new View(this);
        line.setBackgroundColor(0xFF303846);
        parent.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private String getFirmware() {
        if (firmwareCache != null) return firmwareCache;
        try {
            firmwareCache = readAsset("MochiRobot_v2.ino");
            return firmwareCache;
        } catch (Exception e) {
            return null;
        }
    }

    private String readAsset(String name) throws IOException {
        try (InputStream in = getAssets().open(name);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) out.append(line).append('\n');
            return out.toString();
        }
    }

    private void openGoogleMaps(String destination) {
        // Google Maps eksternal hanya menerima tujuan melalui Intent; tidak ada feed belokan balik.
        bindProcessToNetwork(null);
        Uri navigationUri = Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d");
        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        mapsIntent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(mapsIntent);
            setStatus("Google Maps dibuka di HP. OLED tetap menampilkan ekspresi Mochi.");
        } catch (Exception mapsNotAvailable) {
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination="
                    + Uri.encode(destination) + "&travelmode=driving&dir_action=navigate");
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
                setStatus("Google Maps dibuka melalui browser. Data belokan tidak dikirim ke OLED.");
            } catch (Exception e) {
                setStatus("Google Maps/browser tidak dapat dibuka: " + e.getMessage());
            }
        }
    }

    private String saveRobotHost() {
        String host = normalizeHost(hostInput == null ? null : hostInput.getText().toString());
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("robot_host", host).apply();
        return host;
    }

    private String normalizeHost(String input) {
        String host = input == null ? "" : input.trim();
        host = host.replace("http://", "").replace("https://", "");
        while (host.endsWith("/")) host = host.substring(0, host.length() - 1);
        return host.isEmpty() ? "192.168.4.1" : host;
    }

    private void testRobotConnection() {
        String host = saveRobotHost();
        hideKeyboard();
        setStatus("Memeriksa jaringan Wi-Fi menuju " + host + "...");
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                Network network = findWifiNetworkForHost(host);
                if (network == null) {
                    String details = describeWifiNetworks();
                    runOnUiThread(() -> {
                        robotText.setText("Belum terhubung ke jaringan Mochi");
                        networkHint.setText(connectionHelpText(details));
                        setStatus(connectionHelpText(details));
                    });
                    return;
                }
                connection = (HttpURLConnection) network.openConnection(new URL("http://" + host + "/api/info"));
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(3000);
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
                StringBuilder response = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                JSONObject json = new JSONObject(response.toString());
                String message = "Terhubung • v" + json.optString("v", "?")
                        + " • OLED • Klien: " + json.optInt("klien", 0);
                runOnUiThread(() -> {
                    robotText.setText(message);
                    networkHint.setText("Jalur lokal ke Mochi ditemukan. Panel ekspresi dan GPX siap digunakan.");
                    setStatus("Koneksi ke Mochi berhasil.");
                });
            } catch (Exception e) {
                String details = describeWifiNetworks();
                runOnUiThread(() -> {
                    robotText.setText("Koneksi gagal");
                    networkHint.setText(connectionHelpText(details));
                    setStatus("Tidak dapat terhubung ke " + host + ". " + e.getMessage()
                            + ". " + connectionHelpText(details));
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private Network findWifiNetworkForHost(String host) throws Exception {
        InetAddress target = InetAddress.getByName(host);
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return null;
        for (Network network : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            LinkProperties links = cm.getLinkProperties(network);
            if (links == null) continue;
            for (LinkAddress address : links.getLinkAddresses()) {
                if (!(address.getAddress() instanceof Inet4Address)) continue;
                IpPrefix subnet = new IpPrefix(address.getAddress(), address.getPrefixLength());
                if (subnet.contains(target)) return network;
            }
            for (RouteInfo route : links.getRoutes()) {
                if (route.getDestination() != null
                        && route.getDestination().getPrefixLength() > 0
                        && route.matches(target)) return network;
            }
        }
        return null;
    }

    private String describeWifiNetworks() {
        StringBuilder result = new StringBuilder();
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return "Alamat Wi-Fi HP tidak terbaca.";
        for (Network network : cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(network);
            if (caps == null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) continue;
            LinkProperties links = cm.getLinkProperties(network);
            if (links == null) continue;
            for (LinkAddress address : links.getLinkAddresses()) {
                if (address.getAddress() instanceof Inet4Address) {
                    if (result.length() > 0) result.append(", ");
                    result.append(address.getAddress().getHostAddress());
                }
            }
        }
        return result.length() == 0 ? "Tidak ada alamat IPv4 Wi-Fi yang aktif." : result.toString();
    }

    private String connectionHelpText(String details) {
        return "Jalur ke 192.168.4.1 tidak ditemukan. IP Wi-Fi HP saat ini: " + details
                + ". Sambungkan HP ke hotspot Mochi-XXXX (sandi bawaan mochi1234), lalu pilih Tetap terhubung meski tanpa internet. IP HP biasanya menjadi 192.168.4.x.";
    }

    private String connectionHelpHtml(String details) {
        return "<html><meta name='viewport' content='width=device-width, initial-scale=1'><body style='font-family:sans-serif;background:#111722;color:#fff;padding:22px'>"
                + "<h2>HP belum berada di jaringan Mochi</h2><p>Alamat Wi-Fi HP saat ini: <b>"
                + details + "</b></p><p>1. Buka pengaturan Wi-Fi Android.</p><p>2. Sambungkan ke hotspot <b>Mochi-XXXX</b>.</p>"
                + "<p>3. Sandi bawaan: <b>mochi1234</b>.</p><p>4. Pilih <b>Tetap terhubung</b> walau jaringan tidak memiliki internet.</p>"
                + "<p>5. Kembali ke aplikasi lalu tekan <b>Muat Ulang Panel</b>.</p><p>Hotspot Mochi menggunakan alamat 192.168.4.1.</p></body></html>";
    }

    private void robotPost(String path, String body) {
        String host = saveRobotHost();
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                Network network = findWifiNetworkForHost(host);
                if (network == null) throw new IOException(connectionHelpText(describeWifiNetworks()));
                connection = (HttpURLConnection) network.openConnection(new URL("http://" + host + path));
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(2500);
                connection.setReadTimeout(2500);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            } catch (Exception e) {
                setStatus("Perintah ke Mochi gagal: " + e.getMessage());
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void bindProcessToNetwork(Network network) {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm != null) cm.bindProcessToNetwork(network);
        } catch (Exception e) {
            setStatus("Pengalihan jaringan lokal gagal: " + e.getMessage());
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null && destinationInput != null) {
                imm.hideSoftInputFromWindow(destinationInput.getWindowToken(), 0);
            }
        } catch (Exception ignored) { }
    }

    private void setStatus(String message) {
        if (statusText == null) return;
        runOnUiThread(() -> statusText.setText(message));
    }

    private void toast(String message) {
        runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
    }

    private void styleTab(Button target, boolean selected) {
        target.setBackground(roundRect(selected ? ACCENT : 0xFF252C38, 0xFF4B5668, 13));
        target.setTextColor(selected ? 0xFF171A20 : Color.WHITE);
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setLineSpacing(dp(2), 1.0f);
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
        edit.setHintTextColor(0xFF909AAA);
        edit.setTextSize(14);
        edit.setPadding(dp(12), dp(4), dp(12), dp(4));
        edit.setBackground(roundRect(0xFF202735, 0xFF465164, 11));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.bottomMargin = dp(9);
        edit.setLayoutParams(lp);
        return edit;
    }

    private Button button(String label, boolean primary) {
        Button result = new Button(this);
        result.setText(label);
        result.setTextSize(11);
        result.setAllCaps(false);
        result.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        result.setTextColor(primary ? 0xFF171A20 : Color.WHITE);
        result.setBackground(roundRect(primary ? ACCENT : 0xFF2A3240, 0xFF4B5668, 12));
        result.setPadding(dp(8), 0, dp(8), 0);
        return result;
    }

    private LinearLayout card() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        result.setPadding(dp(14), dp(14), dp(14), dp(14));
        result.setBackground(roundRect(CARD, 0xFF303A4A, 17));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        result.setLayoutParams(lp);
        return result;
    }

    private LinearLayout.LayoutParams matchHeight(int height) {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
    }

    private GradientDrawable roundRect(int fill, int stroke, int radius) {
        GradientDrawable result = new GradientDrawable();
        result.setColor(fill);
        result.setCornerRadius(dp(radius));
        result.setStroke(dp(1), stroke);
        return result;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private class AvatarView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Bitmap bitmap;

        AvatarView(Context context) {
            super(context);
            Bitmap loaded = null;
            try {
                String encoded = readAsset("mochi_portrait.b64").replaceAll("\\s+", "");
                byte[] bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT);
                loaded = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
            } catch (Exception ignored) { }
            bitmap = loaded;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float side = Math.min(getWidth(), getHeight());
            float radius = side / 2f - dp(2);
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            paint.setShader(null);
            paint.setColor(0xFFF0D9B5);
            canvas.drawCircle(cx, cy, radius, paint);
            if (bitmap != null) {
                int save = canvas.save();
                Path clip = new Path();
                clip.addCircle(cx, cy, radius - dp(3), Path.Direction.CW);
                canvas.clipPath(clip);
                RectF dst = new RectF(cx - radius + dp(3), cy - radius + dp(3),
                        cx + radius - dp(3), cy + radius - dp(3));
                paint.setColor(Color.WHITE);
                canvas.drawBitmap(bitmap, null, dst, paint);
                canvas.restoreToCount(save);
            } else {
                paint.setColor(0xFF171A20);
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTypeface(Typeface.DEFAULT_BOLD);
                paint.setTextSize(dp(22));
                canvas.drawText("M", cx, cy + dp(8), paint);
            }
        }
    }

    @Override
    protected void onDestroy() {
        bindProcessToNetwork(null);
        if (oledWebView != null) {
            oledWebView.stopLoading();
            oledWebView.destroy();
            oledWebView = null;
        }
        io.shutdownNow();
        super.onDestroy();
    }
}