package com.mochi.robot;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.LinearGradient;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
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
import android.os.Build;
import android.os.SystemClock;
import android.text.TextUtils;
import android.view.Gravity;
import com.google.android.material.shape.ShapeAppearanceModel;
import com.google.android.material.shape.MaterialShapeDrawable;
import com.google.android.material.shape.CornerFamily;
import com.google.android.material.navigation.NavigationBarView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import android.view.Menu;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.VideoView;
import android.widget.Toast;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;

import org.json.JSONObject;
import org.xmlpull.v1.XmlPullParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Date;
import java.text.SimpleDateFormat;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String PREFS = "mochi_control";
    private static final int NAV_HOME = 1, NAV_MAPS = 2, NAV_GPX = 3, NAV_HISTORY = 4, NAV_PAIRING = 5;
    private static final int REQ_GPX_FILE = 5101;
    private static final int REQ_GPX_LOCATION = 5102;
    private static final int REQ_MAP_LOCATION = 5103;
    private static final int REQ_RINGTONE_FILE = 5104;
    private static final long MAX_RINGTONE_BYTES = 420L * 1024L;
    private static final long MAX_GPX_BYTES = 10L * 1024L * 1024L;
    private static final int BG = 0xFF0C0E13;
    private static final int CARD = 0xFF191E28;
    private static final int MUTED = 0xFFB6BECC;
    private static final int ACCENT = 0xFFF0D9B5;
    private static final int CORAL = 0xFFE8A99A;
    private static final int MINT = 0xFF79D9B8;
    private static final int SFX_STARTUP = 2;
    private static final int SFX_SUCCESS = 3;
    private static final int SFX_ERROR = 4;
    private static final int SFX_HAPPY = 5;
    private static final int SFX_NAVIGATION = 6;
    private static final int SFX_THEME_EXPRESSION = 7;
    private static final int SFX_THEME_ROAD = 8;
    private static final int SFX_THEME_NATURE = 9;
    private static final int SFX_THEME_HISTORY = 10;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ExecutorService audio = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private TextView petGreeting;
    private boolean sfxEnabled = true;
    private FrameLayout rootLayout;
    private ScrollView mainScroll;
    private MaterialButton soundButton;
    private IntroOverlay introOverlay;
    private FrameLayout introContainer;
    private VideoView introVideo;
    private boolean introWasPlaying = false;
    private boolean introDismissed = false;

    private EditText hostInput;
    private EditText destinationInput;
    private TextView statusText;
    private TextView robotText;
    private TextView networkHint;
    private TextView deviceSummary;
    private LinearLayout favoriteButtonsContainer;
    private LinearLayout recentButtonsContainer;
    private TextView journalSummary;
    private TextView restTimerSummary;
    private Runnable restTimerTick;
    private long restTimerEnd = 0L;
    private LinearLayout modeContainer;
    private BottomNavigationView bottomNavigation;
    private boolean internalNavSelection = false;
    private MaterialButton expressionTab;
    private String selectedExpressionCode = "senang";
    private String selectedExpressionCategory = "Semua";
    private LinearLayout expressionGridContainer;
    private TextView selectedExpressionFace;
    private TextView selectedExpressionName;
    private MaterialButton mapsTab;
    private MaterialButton gpxTab;
    private MaterialButton historyTab;
    private WebView oledWebView;
    private String activeMode = "expression";
    private ModePalette activePalette;
    private boolean lightMode = false;
    private ThemeToggleView themeToggle;
    private boolean showingGuide = false;
    private String firmwareCache;
    private LinearLayout alarmListContainer;
    private TextView alarmClockStatus;
    private MaterialButton alarmAddButton;
    private boolean alarmRequestPending = false;
    private LinearLayout ringtoneListContainer;
    private MaterialButton ringtoneUploadButton;
    private boolean alarmSoundSupported = false;
    private boolean ringtoneStorageAvailable = false;
    private org.json.JSONArray ringtoneCatalog = new org.json.JSONArray();
    private android.widget.SeekBar alarmVolumeSeek;
    private TextView alarmVolumeValue;
    private android.widget.SeekBar deepSleepSeek;
    private TextView deepSleepSummary;
    private MaterialButton manualSleepButton;
    private boolean chargerConnected = false;
    private final boolean[] alarmSlotConfigured = new boolean[8];

    private static final class ModePalette {
        final int background, card, cardStroke, muted, text, accent, accentOn;
        final int innerCard, input, inputStroke, neutralButton, neutralButtonStroke;
        final int statusBar, routeStart, routeEnd;

        ModePalette(int background, int card, int cardStroke, int muted, int text,
                    int accent, int accentOn, int innerCard, int input, int inputStroke,
                    int neutralButton, int neutralButtonStroke, int statusBar,
                    int routeStart, int routeEnd) {
            this.background = background; this.card = card; this.cardStroke = cardStroke;
            this.muted = muted; this.text = text; this.accent = accent; this.accentOn = accentOn;
            this.innerCard = innerCard; this.input = input; this.inputStroke = inputStroke;
            this.neutralButton = neutralButton; this.neutralButtonStroke = neutralButtonStroke;
            this.statusBar = statusBar; this.routeStart = routeStart; this.routeEnd = routeEnd;
        }
    }

    private ModePalette paletteForMode(String mode) {
        ModePalette fallback = paletteForModeFallback(mode);
        if (!shouldUseWallpaperPalette()) return fallback;

        return new ModePalette(
                materialColor(com.google.android.material.R.attr.colorSurface, fallback.background),
                materialColor(com.google.android.material.R.attr.colorSurfaceContainerLow, fallback.card),
                materialColor(com.google.android.material.R.attr.colorOutlineVariant, fallback.cardStroke),
                materialColor(com.google.android.material.R.attr.colorOnSurfaceVariant, fallback.muted),
                materialColor(com.google.android.material.R.attr.colorOnSurface, fallback.text),
                fallback.accent,
                fallback.accentOn,
                materialColor(com.google.android.material.R.attr.colorSurfaceContainer, fallback.innerCard),
                materialColor(com.google.android.material.R.attr.colorSurfaceContainerHighest, fallback.input),
                materialColor(com.google.android.material.R.attr.colorOutline, fallback.inputStroke),
                fallback.neutralButton,
                fallback.neutralButtonStroke,
                materialColor(com.google.android.material.R.attr.colorSurface, fallback.statusBar),
                fallback.routeStart,
                fallback.routeEnd);
    }

    private boolean shouldUseWallpaperPalette() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false;
        int nightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        if (nightMode == Configuration.UI_MODE_NIGHT_UNDEFINED) return false;
        boolean systemLight = nightMode == Configuration.UI_MODE_NIGHT_NO;
        return lightMode == systemLight;
    }

    private int materialColor(int attribute, int fallback) {
        return MaterialColors.getColor(this, attribute, fallback);
    }

    private ModePalette paletteForModeFallback(String mode) {
        // Brand-protected Material 3 schemes, mirrored from design-system/tokens.json.
        boolean dark = !lightMode;
        if ("navigation".equals(mode)) {
            return dark
                    ? new ModePalette(0xFF0E1A27,0xFF182A3B,0xFF30485A,0xFFB7C9D5,0xFFE0EDF5,
                        0xFF83DDF2,0xFF003640,0xFF20394C,0xFF20394C,0xFF527080,
                        0xFF164B59,0xFF164B59,0xFF0E1A27,0xFF83DDF2,0xFF164B59)
                    : new ModePalette(0xFFF1F8FB,0xFFFFFFFF,0xFFD5E5EA,0xFF52656D,0xFF172A31,
                        0xFF087F9C,0xFFFFFFFF,0xFFDDEEF4,0xFFE7F2F5,0xFF71868E,
                        0xFFBDEFFC,0xFFBDEFFC,0xFFF1F8FB,0xFF087F9C,0xFFBDEFFC);
        }
        if ("gpx".equals(mode)) {
            return dark
                    ? new ModePalette(0xFF102117,0xFF1B3024,0xFF354D3B,0xFFBFCFBA,0xFFE1EBDD,
                        0xFFB1DC91,0xFF1F3812,0xFF243B2A,0xFF293F2F,0xFF71856F,
                        0xFF304C27,0xFF304C27,0xFF102117,0xFFB1DC91,0xFF304C27)
                    : new ModePalette(0xFFF3F8EF,0xFFFFFFFF,0xFFDCE8D4,0xFF596B52,0xFF1C2B19,
                        0xFF477C36,0xFFFFFFFF,0xFFE4F0DC,0xFFEDF4E8,0xFF75866D,
                        0xFFD9EFCB,0xFFD9EFCB,0xFFF3F8EF,0xFF477C36,0xFFD9EFCB);
        }
        if ("history".equals(mode)) {
            return dark
                    ? new ModePalette(0xFF251A12,0xFF35251B,0xFF594331,0xFFD4BFA8,0xFFF0E0CE,
                        0xFFFFD18A,0xFF402600,0xFF423021,0xFF4B3727,0xFF987C60,
                        0xFF62472C,0xFF62472C,0xFF251A12,0xFFFFD18A,0xFF62472C)
                    : new ModePalette(0xFFFFF8EF,0xFFFFFFFF,0xFFEADBC8,0xFF75624D,0xFF2B2118,
                        0xFF94602D,0xFFFFFFFF,0xFFF4E7D6,0xFFF9F1E7,0xFF8A7865,
                        0xFFF8E2BC,0xFFF8E2BC,0xFFFFF8EF,0xFF94602D,0xFFF8E2BC);
        }
        return dark
                ? new ModePalette(0xFF211620,0xFF2E202D,0xFF594052,0xFFD7C1D0,0xFFF1E1EC,
                    0xFFF5B4D5,0xFF492337,0xFF3B2939,0xFF44303F,0xFF987C8E,
                    0xFF593047,0xFF593047,0xFF211620,0xFF83DDF2,0xFF593047)
                : new ModePalette(0xFFFFF6FA,0xFFFFFFFF,0xFFF0DCE6,0xFF765D6A,0xFF2B1D26,
                    0xFFA93D74,0xFFFFFFFF,0xFFFCEAF2,0xFFFFF8FB,0xFF947987,
                    0xFFFAD9E9,0xFFFAD9E9,0xFFFFF6FA,0xFF087F9C,0xFFFAD9E9);
    }

    private final ArrayList<GpxPoint> gpxPoints = new ArrayList<>();
    private String gpxName = "";
    private long gpxFileBytes = -1L;
    private double gpxTotalMeters = 0;
    private TextView gpxInfo;
    private GpxPreviewView gpxPreview;
    private LinearLayout tripHistoryItems;
    private TextView tripRecordStatus;
    private MaterialButton tripFinishButton;
    private String pendingMapDestination = "";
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
        // Material You: apply wallpaper-derived colors on Android 12+.
        DynamicColors.applyToActivityIfAvailable(this);
        sfxEnabled = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("sfx_enabled", true);
        lightMode = getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("light_mode", false);
        activePalette = paletteForMode("expression");
        buildUi();
        boolean pairingSeen = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean("pairing_setup_seen", false);
        showMode(pairingSeen ? "expression" : "pairing");
        showIntro();
    }

    private String getPetName() {
        String name = getSharedPreferences(PREFS, MODE_PRIVATE).getString("pet_name", "");
        return name == null || name.trim().isEmpty() ? "Mochi" : name.trim();
    }

    private void promptPetNameIfNeeded(boolean allowCancel) {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString("pet_name", "");
        if (!allowCancel && saved != null && !saved.trim().isEmpty()) return;

        BottomSheetDialog dialog = new BottomSheetDialog(this);
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(24), dp(14), dp(24), dp(24));
        sheet.setBackground(roundRect(activePalette.card, activePalette.cardStroke, 28));

        View handle = new View(this);
        handle.setBackground(roundRect(activePalette.cardStroke, activePalette.cardStroke, 20));
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(34), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.bottomMargin = dp(18);
        sheet.addView(handle, handleLp);

        TextView title = text(allowCancel ? "Ganti nama pet" : "Kenalan dulu dengan pet-mu!",
                19, activePalette.text, true);
        title.setPadding(0, 0, 0, dp(7));
        sheet.addView(title);
        TextView description = text(
                "Berikan nama untuk robot companion kamu. Nama ini disimpan di HP ini.",
                13, activePalette.muted, false);
        description.setPadding(0, 0, 0, dp(12));
        sheet.addView(description);

        TextInputLayout nameField = inputField(allowCancel ? getPetName() : "",
                "Contoh: Mochi, Miko, Boba...");
        EditText nameInput = nameField.getEditText();
        if (nameInput != null) nameInput.setSelectAllOnFocus(true);
        sheet.addView(nameField);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton cancel = button(allowCancel ? "BATAL" : "LEWATI", false);
        MaterialButton save = button("SIMPAN", true);
        actions.addView(cancel, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams saveLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        saveLp.leftMargin = dp(8);
        actions.addView(save, saveLp);
        sheet.addView(actions);

        cancel.setOnClickListener(v -> {
            if (!allowCancel) {
                getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("pet_name", "Mochi").apply();
                if (petGreeting != null) petGreeting.setText("Halo, aku Mochi!");
                setStatus("Nama pet bisa diganti kapan saja dari profil.");
            }
            dialog.dismiss();
        });
        save.setOnClickListener(v -> {
            String value = nameInput == null ? "" : nameInput.getText().toString().trim();
            if (value.isEmpty()) value = "Mochi";
            if (value.length() > 20) value = value.substring(0, 20).trim();
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("pet_name", value).apply();
            if (petGreeting != null) petGreeting.setText("Halo, aku " + value + "!");
            recordCompanionActivity("Nama pet diatur • " + value);
            setStatus("Senang berkenalan dengan " + value + "!");
            dialog.dismiss();
        });

        dialog.setContentView(sheet);
        dialog.setCancelable(true);
        dialog.setCanceledOnTouchOutside(true);
        dialog.show();
        if (nameInput != null) nameInput.requestFocus();
    }

    private void initSoundButton() {
        if (soundButton == null) return;
        soundButton.setText(sfxEnabled ? "♫" : "×");
        soundButton.setContentDescription(sfxEnabled ? "Matikan efek suara" : "Nyalakan efek suara");
        int fill = activePalette == null ? CARD
                : (sfxEnabled ? activePalette.neutralButton : activePalette.card);
        int foreground = activePalette == null ? MUTED
                : (sfxEnabled ? activePalette.accent : activePalette.muted);
        int stroke = activePalette == null ? 0xFF4B5668 : activePalette.cardStroke;
        styleMaterialButton(soundButton, fill, foreground, stroke, 16);
    }

    private void toggleSound() {
        sfxEnabled = !sfxEnabled;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("sfx_enabled", sfxEnabled).apply();
        initSoundButton();
        setStatus(sfxEnabled ? "Efek suara Mochi aktif." : "Efek suara Mochi dimatikan.");
    }

    private static final int SFX_SAMPLE_RATE = 22050;

    private void playSfx(int effect) {
        if (!sfxEnabled || effect == SFX_STARTUP) return;
        try {
            audio.execute(() -> {
                short[] samples = buildEarconSamples(effect);
                AudioTrack track = null;
                try {
                    int bytes = samples.length * 2;
                    track = new AudioTrack(AudioManager.STREAM_MUSIC, SFX_SAMPLE_RATE,
                            AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT,
                            Math.max(bytes, AudioTrack.getMinBufferSize(SFX_SAMPLE_RATE,
                                    AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)),
                            AudioTrack.MODE_STATIC);
                    if (track.getState() != AudioTrack.STATE_INITIALIZED) return;
                    track.setVolume(0.68f);
                    track.write(samples, 0, samples.length);
                    track.play();
                    Thread.sleep(samples.length * 1000L / SFX_SAMPLE_RATE + 35L);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException ignored) {
                } finally {
                    if (track != null) {
                        try {
                            if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop();
                        } catch (RuntimeException ignored) { }
                        track.release();
                    }
                }
            });
        } catch (RuntimeException ignored) { }
    }

    private short[] buildEarconSamples(int effect) {
        final double[] frequencies;
        final double[] offsets;
        final double amplitude;
        final double duration;
        switch (effect) {
            case SFX_THEME_EXPRESSION:
                frequencies = new double[]{698.46, 880.0, 1046.5};
                offsets = new double[]{0.0, 0.065, 0.13};
                amplitude = 0.060;
                duration = 0.34;
                break;
            case SFX_THEME_ROAD:
                frequencies = new double[]{440.0, 554.37, 659.25};
                offsets = new double[]{0.0, 0.045, 0.105};
                amplitude = 0.055;
                duration = 0.32;
                break;
            case SFX_THEME_NATURE:
                frequencies = new double[]{523.25, 659.25, 783.99};
                offsets = new double[]{0.0, 0.075, 0.15};
                amplitude = 0.055;
                duration = 0.36;
                break;
            case SFX_THEME_HISTORY:
                frequencies = new double[]{392.0, 493.88, 587.33};
                offsets = new double[]{0.0, 0.085, 0.17};
                amplitude = 0.050;
                duration = 0.39;
                break;
            case SFX_HAPPY:
                frequencies = new double[]{784.0, 988.0, 1174.7};
                offsets = new double[]{0.0, 0.055, 0.11};
                amplitude = 0.105;
                duration = 0.30;
                break;
            case SFX_SUCCESS:
                frequencies = new double[]{659.25, 880.0};
                offsets = new double[]{0.0, 0.075};
                amplitude = 0.10;
                duration = 0.27;
                break;
            case SFX_ERROR:
                frequencies = new double[]{440.0, 349.23};
                offsets = new double[]{0.0, 0.085};
                amplitude = 0.075;
                duration = 0.29;
                break;
            case SFX_NAVIGATION:
                frequencies = new double[]{587.33, 783.99};
                offsets = new double[]{0.0, 0.095};
                amplitude = 0.085;
                duration = 0.30;
                break;
            default:
                frequencies = new double[]{739.99};
                offsets = new double[]{0.0};
                amplitude = 0.07;
                duration = 0.19;
                break;
        }
        short[] pcm = new short[(int) (SFX_SAMPLE_RATE * duration)];
        for (int i = 0; i < pcm.length; i++) {
            double time = i / (double) SFX_SAMPLE_RATE;
            double value = 0.0;
            for (int note = 0; note < frequencies.length; note++) {
                double age = time - offsets[note];
                if (age < 0.0 || age > 0.22) continue;
                double attack = Math.min(1.0, age / 0.012);
                double envelope = attack * Math.exp(-age * 15.0);
                double phase = 2.0 * Math.PI * frequencies[note] * age;
                double bell = Math.sin(phase) + 0.28 * Math.sin(phase * 2.01)
                        + 0.10 * Math.sin(phase * 3.98);
                value += bell * envelope;
            }
            double normalized = Math.max(-1.0, Math.min(1.0, value * amplitude));
            pcm[i] = (short) (normalized * 32767.0);
        }
        return pcm;
    }

    private void showIntro() {
        if (rootLayout == null) return;

        boolean introAlreadySeen = getSharedPreferences(PREFS, MODE_PRIVATE)
                .getBoolean("intro_video_seen", false);
        if (introAlreadySeen) {
            rootLayout.post(() -> promptPetNameIfNeeded(false));
            return;
        }

        introDismissed = false;
        introContainer = new FrameLayout(this);
        introContainer.setBackgroundColor(Color.BLACK);
        introContainer.setFocusable(true);
        introContainer.setFocusableInTouchMode(true);
        introContainer.setContentDescription("Video perkenalan Mochi Robot");

        introVideo = new VideoView(this);
        introVideo.setBackgroundColor(Color.BLACK);
        introVideo.setContentDescription(
                "Intro Mochi Robot: animasi robot di bawah bulan lalu memperkenalkan aplikasi.");
        introContainer.addView(introVideo, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        MaterialButton skip = button("Lewati  ›", false);
        skip.setTextSize(12);
        skip.setAllCaps(false);
        skip.setMinHeight(dp(42));
        skip.setContentDescription("Lewati video intro");
        FrameLayout.LayoutParams skipLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(44), Gravity.TOP | Gravity.END);
        skipLp.topMargin = dp(14);
        skipLp.rightMargin = dp(14);
        introContainer.addView(skip, skipLp);
        skip.setOnClickListener(v -> finishIntroVideo(true));

        rootLayout.addView(introContainer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        introContainer.bringToFront();

        introVideo.setOnPreparedListener(player -> {
            player.setLooping(false);
            float volume = sfxEnabled ? 0.85f : 0.0f;
            player.setVolume(volume, volume);
            if (introVideo != null && !introDismissed) introVideo.start();
        });
        introVideo.setOnCompletionListener(player -> finishIntroVideo(true));
        introVideo.setOnErrorListener((player, what, extra) -> {
            showIntroFallback();
            return true;
        });

        try {
            int introResource = getResources().getIdentifier(
                    "mochi_intro", "raw", getPackageName());
            if (introResource == 0) {
                showIntroFallback();
                return;
            }
            Uri introUri = Uri.parse("android.resource://" + getPackageName()
                    + "/" + introResource);
            introVideo.setVideoURI(introUri);
        } catch (RuntimeException error) {
            showIntroFallback();
        }
    }

    private void showIntroFallback() {
        if (introDismissed || introContainer == null) return;
        if (introVideo != null) {
            try {
                introVideo.stopPlayback();
            } catch (RuntimeException ignored) { }
            introVideo = null;
        }
        introContainer.removeAllViews();
        introOverlay = new IntroOverlay(this);
        introContainer.addView(introOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        introContainer.postDelayed(() -> finishIntroVideo(false), 2850L);
    }

    private void finishIntroVideo(boolean markSeen) {
        if (introDismissed) return;
        introDismissed = true;
        introWasPlaying = false;

        if (introVideo != null) {
            try {
                introVideo.setOnPreparedListener(null);
                introVideo.setOnCompletionListener(null);
                introVideo.setOnErrorListener(null);
                introVideo.stopPlayback();
            } catch (RuntimeException ignored) { }
            introVideo = null;
        }
        if (rootLayout != null && introContainer != null) {
            rootLayout.removeView(introContainer);
        }
        introContainer = null;
        introOverlay = null;

        if (markSeen) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("intro_video_seen", true).apply();
        }
        mainHandler.postDelayed(() -> promptPetNameIfNeeded(false), 180L);
    }

    private void buildUi() {
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(activePalette.background);

        LinearLayout shell = new LinearLayout(this);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackgroundColor(activePalette.background);

        // Material You app bar, following the reference preview.
        LinearLayout appBar = new LinearLayout(this);
        appBar.setGravity(Gravity.CENTER_VERTICAL);
        appBar.setOrientation(LinearLayout.HORIZONTAL);
        appBar.setPadding(dp(16), dp(9), dp(16), dp(9));

        AvatarView avatar = new AvatarView(this);
        appBar.addView(avatar, new LinearLayout.LayoutParams(dp(42), dp(42)));

        LinearLayout brand = new LinearLayout(this);
        brand.setOrientation(LinearLayout.VERTICAL);
        brand.setPadding(dp(10), 0, 0, 0);
        brand.addView(text("Mochi Buddy", 18, activePalette.text, true));
        brand.addView(text("Your Little Travel Buddy", 10, activePalette.muted, false));
        appBar.addView(brand, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        themeToggle = new ThemeToggleView(this);
        themeToggle.setLightMode(lightMode, false);
        themeToggle.setOnClickListener(v -> toggleTheme());
        LinearLayout.LayoutParams themeLp = new LinearLayout.LayoutParams(dp(52), dp(38));
        themeLp.leftMargin = dp(5);
        appBar.addView(themeToggle, themeLp);

        soundButton = button("♫", false);
        soundButton.setTextSize(18);
        soundButton.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams soundLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        soundLp.leftMargin = dp(5);
        appBar.addView(soundButton, soundLp);
        initSoundButton();
        soundButton.setOnClickListener(v -> toggleSound());

        MaterialButton profile = button("⚙", false);
        profile.setTextSize(18);
        profile.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams profileLp = new LinearLayout.LayoutParams(dp(40), dp(40));
        profileLp.leftMargin = dp(5);
        appBar.addView(profile, profileLp);
        profile.setOnClickListener(v -> showAppProfile());
        shell.addView(appBar);

        ScrollView scroll = new ScrollView(this);
        mainScroll = scroll;
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(activePalette.background);

        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(8), dp(16), dp(20));
        scroll.addView(page);

        modeContainer = new LinearLayout(this);
        modeContainer.setOrientation(LinearLayout.VERTICAL);
        page.addView(modeContainer);

        statusText = text("Siap menemani Mochi.", 12, activePalette.muted, false);
        statusText.setGravity(Gravity.CENTER);
        statusText.setPadding(dp(8), dp(12), dp(8), dp(8));
        page.addView(statusText);

        shell.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        // Persistent Material 3 bottom navigation.
        bottomNavigation = new BottomNavigationView(this);
        bottomNavigation.setLabelVisibilityMode(NavigationBarView.LABEL_VISIBILITY_LABELED);
        bottomNavigation.setItemHorizontalTranslationEnabled(false);
        bottomNavigation.setItemActiveIndicatorEnabled(true);
        Menu menu = bottomNavigation.getMenu();
        menu.add(Menu.NONE, NAV_HOME, 0, "Mochi")
                .setIcon(android.R.drawable.ic_menu_myplaces);
        menu.add(Menu.NONE, NAV_MAPS, 1, "Maps")
                .setIcon(android.R.drawable.ic_menu_directions);
        menu.add(Menu.NONE, NAV_GPX, 2, "GPX")
                .setIcon(android.R.drawable.ic_menu_mapmode);
        menu.add(Menu.NONE, NAV_HISTORY, 3, "Riwayat")
                .setIcon(android.R.drawable.ic_menu_recent_history);
        menu.add(Menu.NONE, NAV_PAIRING, 4, "Pairing")
                .setIcon(android.R.drawable.ic_menu_manage);
        applyNavigationTheme();
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (internalNavSelection) return true;
            if (item.getItemId() == NAV_HOME) showMode("expression");
            else if (item.getItemId() == NAV_MAPS) showMode("navigation");
            else if (item.getItemId() == NAV_GPX) showMode("gpx");
            else if (item.getItemId() == NAV_HISTORY) showMode("history");
            else if (item.getItemId() == NAV_PAIRING) showMode("pairing");
            return true;
        });
        bottomNavigation.setSelectedItemId(NAV_HOME);
        LinearLayout.LayoutParams navLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        navLp.leftMargin = dp(10);
        navLp.rightMargin = dp(10);
        navLp.topMargin = dp(3);
        navLp.bottomMargin = dp(6);
        shell.addView(bottomNavigation, navLp);

        rootLayout.addView(shell, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(rootLayout);
        applyWindowTheme();
    }



    private void toggleTheme() {
        lightMode = !lightMode;
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("light_mode", lightMode).apply();
        activePalette = paletteForMode(activeMode);
        if (themeToggle != null) themeToggle.setLightMode(lightMode, true);
        applyThemeToView(rootLayout);
        applyWindowTheme();
    }

    private void applyWindowTheme() {
        if (activePalette == null) return;
        getWindow().setStatusBarColor(activePalette.statusBar);
        getWindow().setNavigationBarColor(activePalette.background);
        int flags = lightMode ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR : 0;
        if (lightMode && Build.VERSION.SDK_INT >= 26) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        getWindow().getDecorView().setSystemUiVisibility(flags);
        if (mainScroll != null) mainScroll.setBackgroundColor(activePalette.background);
        if (rootLayout != null) rootLayout.setBackgroundColor(activePalette.background);
        applyNavigationTheme();
    }



    private int resolveThemeTextColor(int originalColor) {
        if (activePalette == null) return originalColor;
        if (originalColor == Color.WHITE || originalColor == 0xFFE8F0ED
                || originalColor == 0xFFE0EAE7 || originalColor == 0xFFD6E2EE
                || originalColor == 0xFFE4F5F2) return activePalette.text;
        if (originalColor == MUTED || originalColor == 0xFF909AAA) return activePalette.muted;
        if (originalColor == ACCENT || originalColor == CORAL || originalColor == MINT
                || originalColor == 0xFFA93D74 || originalColor == 0xFF087F9C
                || originalColor == 0xFF477C36 || originalColor == 0xFF94602D
                || originalColor == 0xFFF5B4D5 || originalColor == 0xFF83DDF2
                || originalColor == 0xFFB1DC91 || originalColor == 0xFFFFD18A) {
            return activePalette.accent;
        }
        return originalColor;
    }



    private void applyThemeToView(View view) {
        if (view == null || activePalette == null) return;
        Object tag = view.getTag();
        if ("mochi-card".equals(tag) || "mochi-hero-card".equals(tag)) {
            MaterialShapeDrawable surface = new MaterialShapeDrawable(
                    ShapeAppearanceModel.builder()
                            .setAllCorners(CornerFamily.ROUNDED, dp("mochi-hero-card".equals(tag) ? 32 : 26))
                            .build());
            surface.setFillColor(ColorStateList.valueOf(
                    "mochi-hero-card".equals(tag) ? activePalette.neutralButton : activePalette.card));
            surface.setStroke(dp(1), activePalette.cardStroke);
            view.setBackground(surface);
        } else if ("mochi-primary-button".equals(tag) && view instanceof MaterialButton) {
            styleMaterialButton((MaterialButton) view, activePalette.accent,
                    activePalette.accentOn, activePalette.accent, 20);
        } else if ("mochi-neutral-button".equals(tag) && view instanceof MaterialButton) {
            styleMaterialButton((MaterialButton) view, activePalette.neutralButton,
                    activePalette.text, activePalette.neutralButtonStroke, 18);
        } else if ("mochi-input-field".equals(tag) && view instanceof TextInputLayout) {
            TextInputLayout field = (TextInputLayout) view;
            field.setBoxBackgroundColor(activePalette.input);
            field.setBoxStrokeColor(activePalette.inputStroke);
            field.setDefaultHintTextColor(ColorStateList.valueOf(activePalette.muted));
            field.setHintTextColor(ColorStateList.valueOf(activePalette.accent));
        } else if ("mochi-input-text".equals(tag) && view instanceof EditText) {
            EditText edit = (EditText) view;
            edit.setTextColor(activePalette.text);
            edit.setHintTextColor(activePalette.muted);
        } else if ("mochi-section-title".equals(tag) && view instanceof TextView) {
            ((TextView) view).setTextColor(activePalette.text);
        } else if ("mochi-avatar".equals(tag) || "mochi-photo-frame".equals(tag)) {
            view.setBackground(roundRect(activePalette.innerCard, activePalette.accent, 22));
        } else if ("mochi-trip-row".equals(tag)) {
            view.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 20));
        } else if (view instanceof TextView && tag instanceof Integer) {
            ((TextView) view).setTextColor(resolveThemeTextColor((Integer) tag));
        }
        if (view instanceof GpxPreviewView) ((GpxPreviewView) view).invalidate();
        if (view instanceof ThemeToggleView) ((ThemeToggleView) view).invalidate();
        if (view instanceof BottomNavigationView) applyNavigationTheme();
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) applyThemeToView(group.getChildAt(i));
        }
    }



    private void applyNavigationTheme() {
        if (bottomNavigation == null || activePalette == null) return;
        bottomNavigation.setBackgroundColor(activePalette.card);
        int[][] states = new int[][]{
                new int[]{android.R.attr.state_checked},
                new int[]{}
        };
        int[] iconColors = new int[]{activePalette.accent, activePalette.muted};
        int[] textColors = new int[]{activePalette.text, activePalette.muted};
        bottomNavigation.setItemIconTintList(new ColorStateList(states, iconColors));
        bottomNavigation.setItemTextColor(new ColorStateList(states, textColors));
        bottomNavigation.setItemActiveIndicatorColor(
                ColorStateList.valueOf(activePalette.neutralButton));
        bottomNavigation.setItemRippleColor(
                ColorStateList.valueOf(activePalette.neutralButtonStroke));
        bottomNavigation.setItemActiveIndicatorEnabled(true);
    }

    private void addModeHeader(String mode) {
        String title, subtitle, glyph, eyebrow;
        if ("pairing".equals(mode)) {
            title = "Hubungkan Mochi";
            subtitle = "Pasangkan robot ke ponsel melalui Wi-Fi lokal.";
            glyph = "⌁";
            eyebrow = "DEVICE PAIRING";
        } else if ("navigation".equals(mode)) {
            title = "Jelajahi bersama Mochi";
            subtitle = "Cari tujuan, lalu lanjutkan perjalanan dengan Google Maps.";
            glyph = "⌖";
            eyebrow = "MIDNIGHT TRANSIT";
        } else if ("gpx".equals(mode)) {
            title = "Ikuti jalur pilihanmu";
            subtitle = "Impor, tinjau, dan ikuti rute GPX dengan panduan GPS.";
            glyph = "↗";
            eyebrow = "FERN TRAIL";
        } else if ("history".equals(mode)) {
            title = "Kenangan perjalanan";
            subtitle = "Perjalanan tersimpan rapi di arsip lokalmu.";
            glyph = "◷";
            eyebrow = "WARM ARCHIVE";
        } else {
            title = "Ekspresi Mochi";
            subtitle = "Pilih mood dan lihat robot kecilmu bereaksi.";
            glyph = "☺";
            eyebrow = "MOCHI GARDEN";
        }

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(18), dp(18), dp(18));
        header.setBackground(roundRect(activePalette.neutralButton,
                activePalette.neutralButtonStroke, 28));

        TextView icon = text(glyph, 30, activePalette.accent, true);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(roundRect(activePalette.card, activePalette.cardStroke, 22));
        header.addView(icon, new LinearLayout.LayoutParams(dp(58), dp(58)));

        LinearLayout copy = new LinearLayout(this);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setPadding(dp(14), 0, 0, 0);
        TextView label = text(eyebrow, 10, activePalette.accent, true);
        label.setLetterSpacing(0.12f);
        copy.addView(label);
        TextView heading = text(title, 21, activePalette.text, true);
        heading.setPadding(0, dp(4), 0, dp(4));
        copy.addView(heading);
        copy.addView(text(subtitle, 12, activePalette.muted, false));
        header.addView(copy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(16);
        modeContainer.addView(header, lp);
    }

    private void showMode(String mode) {
        String previousMode = activeMode;
        activeMode = mode;
        activePalette = paletteForMode(mode);
        showingGuide = false;
        bindProcessToNetwork(null);

        if (modeContainer == null) return;
        modeContainer.removeAllViews();
        modeContainer.setAlpha(0f);
        modeContainer.setTranslationY(dp(8));
        if (mainScroll != null) mainScroll.setBackgroundColor(activePalette.background);
        if (rootLayout != null) rootLayout.setBackgroundColor(activePalette.background);
        applyWindowTheme();
        applyNavigationTheme();

        int destinationId = "navigation".equals(mode) ? NAV_MAPS
                : "gpx".equals(mode) ? NAV_GPX
                : "history".equals(mode) ? NAV_HISTORY
                : "pairing".equals(mode) ? NAV_PAIRING : NAV_HOME;
        if (bottomNavigation != null && bottomNavigation.getSelectedItemId() != destinationId) {
            internalNavSelection = true;
            bottomNavigation.setSelectedItemId(destinationId);
            internalNavSelection = false;
        }

        if ("expression".equals(mode)) {
            showOledMode();
        } else {
            addModeHeader(mode);
            if ("pairing".equals(mode)) showPairingMode();
            else if ("navigation".equals(mode)) showNavigationMode();
            else if ("gpx".equals(mode)) showGpxMode();
            else showHistoryMode();
        }

        applyThemeToView(rootLayout);
        modeContainer.animate().alpha(1f).translationY(0f).setDuration(220).start();
        if (!previousMode.equals(mode)) {
            if ("navigation".equals(mode)) playSfx(SFX_THEME_ROAD);
            else if ("gpx".equals(mode)) playSfx(SFX_THEME_NATURE);
            else if ("history".equals(mode)) playSfx(SFX_THEME_HISTORY);
            else playSfx(SFX_THEME_EXPRESSION);
        }
    }




    private void showPairingMode() {
        LinearLayout guide = card();
        guide.addView(sectionTitle("Pasangkan robot dengan Android"));
        guide.addView(text("Sambungkan ponsel ke Wi-Fi Mochi, lalu verifikasi bahwa ESP32-C3 bisa dijangkau.",
                13, activePalette.muted, false));

        LinearLayout wifi = card();
        wifi.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 20));
        wifi.addView(text("01  ·  Sambungkan ke Wi-Fi Mochi", 14, activePalette.text, true));
        wifi.addView(text("Nyalakan robot, buka pengaturan Wi-Fi Android, lalu pilih jaringan mobo.",
                12, activePalette.muted, false));
        TextView credentials = text("Jaringan awal:  mobo\nKata sandi:  12121212",
                13, activePalette.accent, true);
        credentials.setPadding(0, dp(10), 0, dp(10));
        wifi.addView(credentials);
        MaterialButton openWifi = button("Buka pengaturan Wi-Fi", false);
        wifi.addView(openWifi, matchHeight(dp(48)));
        openWifi.setOnClickListener(v -> {
            try {
                startActivity(new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS));
            } catch (Exception error) {
                toast("Pengaturan Wi-Fi tidak dapat dibuka.");
            }
        });
        guide.addView(wifi);

        LinearLayout verify = card();
        verify.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 20));
        verify.addView(text("02  ·  Verifikasi perangkat", 14, activePalette.text, true));
        verify.addView(text("Alamat bawaan Mochi adalah 192.168.4.1. Ubah hanya jika alamat robot sudah diganti.",
                12, activePalette.muted, false));
        TextInputLayout hostField = inputField(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString("robot_host", "192.168.4.1"), "Alamat IP robot");
        hostInput = hostField.getEditText();
        LinearLayout.LayoutParams hostLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hostLp.topMargin = dp(12);
        verify.addView(hostField, hostLp);

        robotText = text(getSharedPreferences(PREFS, MODE_PRIVATE).getBoolean("robot_paired", false)
                ? "Perangkat pernah dipasangkan" : "Belum terhubung", 13, activePalette.text, true);
        robotText.setPadding(0, dp(10), 0, dp(3));
        verify.addView(robotText);
        networkHint = text("Pastikan ponsel tetap tersambung ke Wi-Fi mobo meskipun jaringan tidak memiliki internet.",
                11, activePalette.muted, false);
        verify.addView(networkHint);
        deviceSummary = text("Pemeriksaan akan membaca identitas firmware melalui /api/info.",
                11, activePalette.muted, false);
        deviceSummary.setPadding(0, dp(6), 0, 0);
        verify.addView(deviceSummary);

        MaterialButton check = button("Periksa & pasangkan", true);
        LinearLayout.LayoutParams checkLp = matchHeight(dp(50));
        checkLp.topMargin = dp(12);
        verify.addView(check, checkLp);
        check.setOnClickListener(v -> testRobotConnection());
        guide.addView(verify);

        MaterialButton finish = button("Masuk ke MOBOT", true);
        LinearLayout.LayoutParams finishLp = matchHeight(dp(50));
        finishLp.topMargin = dp(12);
        guide.addView(finish, finishLp);
        finish.setOnClickListener(v -> finishPairing(false));

        MaterialButton later = button("Nanti saja", false);
        LinearLayout.LayoutParams laterLp = matchHeight(dp(46));
        laterLp.topMargin = dp(6);
        guide.addView(later, laterLp);
        later.setOnClickListener(v -> finishPairing(true));

        TextView note = text("Pairing dapat dibuka lagi dari tab Pairing kapan pun. Maps, GPX, dan riwayat tetap bisa dipakai tanpa robot.",
                11, activePalette.muted, false);
        note.setPadding(dp(4), dp(10), dp(4), 0);
        guide.addView(note);
        modeContainer.addView(guide);
    }

    private void finishPairing(boolean skipped) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean("pairing_setup_seen", true)
                .putBoolean("pairing_skipped", skipped)
                .apply();
        showMode("expression");
        setStatus(skipped
                ? "Pairing dilewati. Hubungkan robot nanti dari tab Pairing."
                : "Selamat datang di MOBOT. Kamu dapat menghubungkan robot dari tab Pairing.");
    }

    private void showNavigationMode() {
        LinearLayout destination = card();
        destination.addView(sectionTitle("Midnight Transit"));
        destination.addView(text("Temukan tujuan dan mulai perjalanan bersama Mochi.", 12, activePalette.muted, false));
        LinearLayout shortcuts = new LinearLayout(this);
        shortcuts.setOrientation(LinearLayout.HORIZONTAL);
        String[] places = {"⌂ Rumah", "⌂ Sekolah", "⌂ Kantor"};
        for (String place : places) {
            MaterialButton shortcut = button(place, false);
            shortcut.setTextSize(10);
            LinearLayout.LayoutParams shortcutLp = new LinearLayout.LayoutParams(0, dp(42), 1);
            shortcutLp.rightMargin = dp(5);
            shortcuts.addView(shortcut, shortcutLp);
            shortcut.setOnClickListener(v -> {
                String value = place.endsWith("Rumah") ? "Rumah" : place.endsWith("Sekolah") ? "Sekolah" : "Kantor";
                if (destinationInput != null) destinationInput.setText(value);
            });
        }
        LinearLayout.LayoutParams shortcutsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shortcutsLp.topMargin = dp(10);
        destination.addView(shortcuts, shortcutsLp);
        destination.addView(sectionTitle("Tujuan perjalanan"));
        destination.addView(text("Masukkan alamat atau nama tempat. Navigasi dibuka melalui Google Maps.",
                13, activePalette.muted, false));
        TextInputLayout field = inputField("", "Contoh: Stasiun Gubeng, Surabaya");
        destinationInput = field.getEditText();
        LinearLayout.LayoutParams fieldLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        fieldLp.topMargin = dp(14);
        destination.addView(field, fieldLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton start = button("Mulai navigasi", true);
        MaterialButton stop = button("Selesai", false);
        actions.addView(start, new LinearLayout.LayoutParams(0, dp(52), 1));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(52), 1);
        stopLp.leftMargin = dp(9);
        actions.addView(stop, stopLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(12);
        destination.addView(actions, actionsLp);

        start.setOnClickListener(v -> {
            String value = destinationInput == null ? "" : destinationInput.getText().toString().trim();
            if (value.isEmpty()) {
                destinationInput.setError("Masukkan tujuan terlebih dahulu");
                destinationInput.requestFocus();
                return;
            }
            hideKeyboard();
            saveRobotHost();
            beginGoogleMapsNavigation(value);
        });
        stop.setOnClickListener(v -> {
            stopTripRecording();
            setStatus("Perekaman perjalanan dihentikan dan disimpan ke riwayat.");
        });
        modeContainer.addView(destination);

        LinearLayout info = card();
        info.addView(sectionTitle("Apa yang terjadi saat navigasi?"));
        info.addView(text("Google Maps menangani petunjuk jalan di ponsel. MOBOT merekam jejak GPS secara lokal jika izin lokasi diberikan. Petunjuk belokan tidak dikirim otomatis ke OLED.",
                13, activePalette.muted, false));
        TextView local = text("Data perjalanan disimpan di ponsel ini.", 12,
                activePalette.accent, true);
        local.setPadding(0, dp(12), 0, 0);
        info.addView(local);
        modeContainer.addView(info);
    }



    private void showHistoryMode() {
        addTripHistoryCard();
    }

    private void beginGoogleMapsNavigation(String destination) {
        if (!hasLocationPermission()) {
            pendingMapDestination = destination;
            requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_MAP_LOCATION);
            return;
        }
        openGoogleMaps(destination);
    }

    private void startTripRecording(String title) {
        if (!hasLocationPermission()) return;
        try {
            Intent service = new Intent(this, TripRecorderService.class);
            service.setAction(TripRecorderService.ACTION_START);
            service.putExtra(TripRecorderService.EXTRA_TITLE, title);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                    .putBoolean("trip_recording", true)
                    .putString("trip_recording_title", title)
                    .putString("trip_recording_source", title.startsWith("Google Maps • ") ? "maps" : "gpx")
                    .putLong("trip_recording_started_at", System.currentTimeMillis())
                    .apply();
            setStatus("Mochi mulai merekam perjalanan secara lokal. Rekaman tetap berjalan saat Google Maps terbuka.");
        } catch (Exception e) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("trip_recording", false).apply();
            setStatus("Perekam perjalanan tidak dapat dimulai: " + e.getMessage());
        }
    }

    private void stopTripRecording() {
        try { stopService(new Intent(this, TripRecorderService.class)); } catch (Exception ignored) { }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putBoolean("trip_recording", false).apply();
        if (tripRecordStatus != null) tripRecordStatus.setText("Menyimpan dan menutup perjalanan…");
        mainHandler.postDelayed(this::refreshTripHistory, 700L);
    }

    private void addTripHistoryCard() {
        LinearLayout history = card();
        LinearLayout summary = new LinearLayout(this);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        TextView marker = text("◷", 25, activePalette.accent, true);
        marker.setGravity(Gravity.CENTER);
        marker.setBackground(roundRect(activePalette.neutralButton, activePalette.neutralButton, 20));
        summary.addView(marker, new LinearLayout.LayoutParams(dp(52), dp(52)));
        LinearLayout titleBlock = new LinearLayout(this);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.setPadding(dp(12), 0, 0, 0);
        titleBlock.addView(text("Arsip perjalanan", 16, activePalette.text, true));
        titleBlock.addView(text("Penyimpanan lokal · 30 hari terakhir", 12, activePalette.muted, false));
        summary.addView(titleBlock, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        history.addView(summary);

        tripRecordStatus = text("Tidak ada perjalanan yang sedang direkam.",
                13, activePalette.muted, false);
        tripRecordStatus.setPadding(0, dp(16), 0, dp(6));
        history.addView(tripRecordStatus);
        tripFinishButton = button("Selesai dan simpan perjalanan", true);
        history.addView(tripFinishButton, matchHeight(dp(50)));
        tripFinishButton.setOnClickListener(v -> stopTripRecording());

        tripHistoryItems = new LinearLayout(this);
        tripHistoryItems.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams itemsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        itemsLp.topMargin = dp(12);
        history.addView(tripHistoryItems, itemsLp);

        MaterialButton clear = button("Hapus semua riwayat", false);
        LinearLayout.LayoutParams clearLp = matchHeight(dp(48));
        clearLp.topMargin = dp(12);
        history.addView(clear, clearLp);
        clear.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Hapus semua perjalanan?")
                .setMessage("File perjalanan yang sudah selesai akan dihapus dari ponsel ini. Perekaman yang sedang berjalan tidak dihentikan.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> {
                    TripHistoryStore.deleteAll(this);
                    refreshTripHistory();
                    toast("Riwayat perjalanan dihapus.");
                }).show());
        modeContainer.addView(history);
        refreshTripHistory();
    }



    private void refreshTripHistory() {
        if (tripHistoryItems == null || tripRecordStatus == null || tripFinishButton == null) return;
        android.content.SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        boolean recording = prefs.getBoolean("trip_recording", false);
        tripRecordStatus.setText(recording
                ? "● Sedang merekam · " + prefs.getString("trip_recording_title", "Perjalanan Mochi")
                : "Belum ada perekaman aktif.");
        tripRecordStatus.setTextColor(recording ? activePalette.accent : activePalette.muted);
        tripFinishButton.setVisibility(recording ? View.VISIBLE : View.GONE);
        tripHistoryItems.removeAllViews();

        List<TripHistoryStore.Trip> trips = TripHistoryStore.list(this);
        if (trips.isEmpty()) {
            LinearLayout empty = card();
            empty.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 20));
            TextView glyph = text("⌁", 32, activePalette.accent, true);
            glyph.setGravity(Gravity.CENTER);
            empty.addView(glyph);
            TextView title = text("Belum ada perjalanan", 15, activePalette.text, true);
            title.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            titleLp.topMargin = dp(6);
            empty.addView(title, titleLp);
            TextView detail = text("Mulai navigasi Maps atau ikuti rute GPX. Perjalanan yang dihentikan akan muncul di sini.",
                    12, activePalette.muted, false);
            detail.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams detailLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            detailLp.topMargin = dp(5);
            empty.addView(detail, detailLp);
            tripHistoryItems.addView(empty);
            return;
        }

        for (TripHistoryStore.Trip trip : trips) {
            String date = new SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault())
                    .format(new Date(trip.startedAt));
            String distance = trip.distanceMeters >= 1000.0
                    ? String.format(Locale.getDefault(), "%.2f km", trip.distanceMeters / 1000.0)
                    : String.format(Locale.getDefault(), "%.0f m", trip.distanceMeters);
            long seconds = Math.max(0L, (trip.finishedAt - trip.startedAt) / 1000L);
            String duration = String.format(Locale.getDefault(), "%d j %02d m",
                    seconds / 3600L, (seconds % 3600L) / 60L);

            LinearLayout row = card();
            row.setPadding(dp(15), dp(14), dp(15), dp(14));
            row.addView(text(trip.title, 15, activePalette.text, true));
            TextView meta = text(date, 12, activePalette.muted, false);
            LinearLayout.LayoutParams metaLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            metaLp.topMargin = dp(5);
            row.addView(meta, metaLp);

            LinearLayout metrics = new LinearLayout(this);
            metrics.setOrientation(LinearLayout.HORIZONTAL);
            metrics.setPadding(0, dp(11), 0, 0);
            metrics.addView(text("⌁  " + distance, 12, activePalette.accent, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            metrics.addView(text("◷  " + duration, 12, activePalette.muted, true),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(metrics);
            tripHistoryItems.addView(row);
        }
    }




    private void addSpotifyCard() {
        LinearLayout music = card();
        music.addView(sectionTitle("Spotify & musik eksternal"));
        music.addView(text("Putar musik dari ponsel atau earphone Bluetooth. Audio Spotify tetap diproses oleh aplikasi Spotify di Android, bukan oleh speaker I²S robot.",
                12, activePalette.muted, false));
        MaterialButton openSpotify = button("♫  Buka Spotify", true);
        LinearLayout.LayoutParams openLp = matchHeight(dp(50));
        openLp.topMargin = dp(12);
        music.addView(openSpotify, openLp);
        openSpotify.setOnClickListener(v -> {
            try {
                // Verified Android App Links open the Spotify app when installed,
                // otherwise Android opens the Spotify web player in the browser.
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://open.spotify.com/")));
            } catch (Exception error) {
                toast("Spotify tidak dapat dibuka di perangkat ini.");
            }
        });
        TextView limitation = text("Kontrol putar/jeda/lagu berikutnya dan reaksi headphone Mochi belum diaktifkan. Tahap itu memerlukan otorisasi Spotify App Remote dan event sentuh dari firmware.",
                11, activePalette.muted, false);
        limitation.setPadding(0, dp(9), 0, 0);
        music.addView(limitation);
        modeContainer.addView(music);
    }

    private void showOledMode() {
        // Welcome hero with the animated Mochi mascot.
        LinearLayout hero = card();
        hero.setTag("mochi-hero-card");
        hero.setPadding(dp(18), dp(18), dp(10), dp(16));
        hero.setMinimumHeight(dp(178));
        LinearLayout heroContent = new LinearLayout(this);
        heroContent.setGravity(Gravity.CENTER_VERTICAL);
        heroContent.setOrientation(LinearLayout.HORIZONTAL);

        LinearLayout heroCopy = new LinearLayout(this);
        heroCopy.setOrientation(LinearLayout.VERTICAL);
        TextView eyebrow = text("SELAMAT DATANG KEMBALI", 9, activePalette.accent, true);
        eyebrow.setLetterSpacing(0.08f);
        heroCopy.addView(eyebrow);
        TextView greeting = text("Halo, " + getPetName() + ".", 25, activePalette.text, true);
        petGreeting = greeting;
        greeting.setPadding(0, dp(5), 0, dp(5));
        heroCopy.addView(greeting);
        TextView intro = text("Si kecil siap menemani ekspresi dan petualanganmu.",
                12, activePalette.muted, false);
        intro.setMaxWidth(dp(190));
        heroCopy.addView(intro);
        TextView rename = text("Ganti nama Mochi  ›", 12, activePalette.accent, true);
        rename.setPadding(0, dp(10), 0, 0);
        rename.setOnClickListener(v -> promptPetNameIfNeeded(true));
        heroCopy.addView(rename);
        heroContent.addView(heroCopy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        MochiMascotView mascot = new MochiMascotView(this);
        heroContent.addView(mascot, new LinearLayout.LayoutParams(dp(124), dp(132)));
        hero.addView(heroContent);
        modeContainer.addView(hero);

        // Live robot connection state sits above the connection form.
        LinearLayout status = new LinearLayout(this);
        status.setGravity(Gravity.CENTER_VERTICAL);
        status.setOrientation(LinearLayout.HORIZONTAL);
        status.setPadding(dp(13), dp(11), dp(13), dp(11));
        status.setBackground(roundRect(activePalette.card, activePalette.cardStroke, 22));
        TextView statusGlyph = text("⌁", 22, activePalette.accent, true);
        statusGlyph.setGravity(Gravity.CENTER);
        statusGlyph.setBackground(roundRect(activePalette.neutralButton,
                activePalette.neutralButtonStroke, 14));
        status.addView(statusGlyph, new LinearLayout.LayoutParams(dp(38), dp(38)));
        LinearLayout statusCopy = new LinearLayout(this);
        statusCopy.setOrientation(LinearLayout.VERTICAL);
        statusCopy.setPadding(dp(10), 0, 0, 0);
        robotText = text("Belum terhubung", 12, activePalette.text, true);
        statusCopy.addView(robotText);
        networkHint = text("Sambungkan ponsel ke Wi-Fi Mochi", 10, activePalette.muted, false);
        LinearLayout.LayoutParams hintLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hintLp.topMargin = dp(2);
        statusCopy.addView(networkHint, hintLp);
        status.addView(statusCopy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        modeContainer.addView(status);

        // Real connection card, not the demo-only action from the web preview.
        LinearLayout connection = card();
        connection.addView(sectionTitle("Koneksi robot"));
        connection.addView(text("Alamat lokal ESP32-C3", 11, activePalette.muted, false));
        TextInputLayout hostField = inputField(getSharedPreferences(PREFS, MODE_PRIVATE)
                .getString("robot_host", "192.168.4.1"), "Alamat perangkat");
        hostInput = hostField.getEditText();
        LinearLayout.LayoutParams hostLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hostLp.topMargin = dp(12);
        connection.addView(hostField, hostLp);
        MaterialButton connect = button("Uji koneksi", true);
        LinearLayout.LayoutParams connectLp = matchHeight(dp(50));
        connectLp.topMargin = dp(4);
        connection.addView(connect, connectLp);
        connect.setOnClickListener(v -> testRobotConnection());
        TextView wifiHint = text("Wi-Fi awal: mobo  ·  Kata sandi: 12121212",
                10, activePalette.muted, false);
        wifiHint.setPadding(dp(1), dp(9), 0, 0);
        connection.addView(wifiHint);
        deviceSummary = text("Informasi robot akan muncul setelah koneksi berhasil.",
                11, activePalette.muted, false);
        deviceSummary.setPadding(dp(1), dp(8), 0, 0);
        connection.addView(deviceSummary);
        modeContainer.addView(connection);

        // Four prominent quick actions, retaining their real robot commands.
        LinearLayout quick = card();
        quick.addView(sectionTitle("Kontrol cepat"));
        quick.addView(text("Aksi singkat untuk Mochi", 11, activePalette.muted, false));
        String[][] actions = {
                {"😊  Senang", "happy"}, {"😲  Terkejut", "surprise"},
                {"🌙  Tidur", "sleep"}, {"☀️  Bangunkan", "wake"}
        };
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.topMargin = dp(8);
            for (int col = 0; col < 2; col++) {
                String[] action = actions[rowIndex * 2 + col];
                MaterialButton tile = button(action[0], false);
                tile.setTextSize(13);
                tile.setGravity(Gravity.CENTER);
                tile.setMinHeight(dp(76));
                LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(0,
                        dp(76), 1);
                if (col > 0) tileLp.leftMargin = dp(8);
                row.addView(tile, tileLp);
                tile.setOnClickListener(v -> {
                    switch (action[1]) {
                        case "happy":
                            playSfx(SFX_HAPPY);
                            robotPost("/api/main", "k=senang");
                            recordRecentExpression("senang");
                            recordCompanionActivity("Mochi dibuat senang");
                            break;
                        case "surprise":
                            robotPost("/api/main", "k=kaget");
                            recordRecentExpression("kaget");
                            recordCompanionActivity("Mochi dibuat kaget");
                            break;
                        case "sleep":
                            robotPost("/api/aksi", "a=tidur");
                            recordCompanionActivity("Mochi mulai tidur");
                            break;
                        default:
                            robotPost("/api/aksi", "a=bangun");
                            recordCompanionActivity("Mochi dibangunkan");
                            break;
                    }
                });
            }
            quick.addView(row, rowLp);
        }
        modeContainer.addView(quick);

        // Full expression catalog, favorites, recent actions, rest timer and journal.
        addExpressionCatalog();

        // Native alarm controls use the existing firmware API; the embedded web panel stays unchanged.
        addAlarmCard();

        // Spotify launches on the phone; direct remote controls require the Spotify App Remote setup.
        addSpotifyCard();

        // Keep the ESP32 OLED dashboard available below the main companion tools.
        LinearLayout panel = card();
        panel.addView(sectionTitle("Dashboard layar robot"));
        panel.addView(text("Panel ini terhubung langsung ke ESP32-C3 melalui Wi-Fi lokal.",
                11, activePalette.muted, false));
        MaterialButton refresh = button("Muat ulang dashboard", false);
        LinearLayout.LayoutParams refreshLp = matchHeight(dp(48));
        refreshLp.topMargin = dp(10);
        panel.addView(refresh, refreshLp);
        refresh.setOnClickListener(v -> openOledPanel());

        oledWebView = new WebView(this);
        oledWebView.setBackgroundColor(activePalette.background);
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
                setStatus("Dashboard Mochi siap digunakan.");
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                if (request.isForMainFrame()) {
                    setStatus("Dashboard belum dapat dimuat. Periksa Wi-Fi robot lalu muat ulang.");
                }
            }
        });
        oledWebView.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.getParent().requestDisallowInterceptTouchEvent(false);
            }
            return false;
        });
        LinearLayout.LayoutParams webLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420));
        webLp.topMargin = dp(10);
        panel.addView(oledWebView, webLp);
        modeContainer.addView(panel);
        openOledPanel();
    }



    private void addExpressionCatalog() {
        LinearLayout gallery = card();
        gallery.addView(sectionTitle("Galeri ekspresi"));
        gallery.addView(text("Pilih mood untuk ditampilkan pada OLED. Ada 40 ekspresi aktif yang bisa dipanggil kapan saja.",
                12, activePalette.muted, false));

        LinearLayout selected = new LinearLayout(this);
        selected.setGravity(Gravity.CENTER_VERTICAL);
        selected.setOrientation(LinearLayout.HORIZONTAL);
        selected.setPadding(dp(12), dp(11), dp(12), dp(11));
        selected.setBackground(roundRect(activePalette.neutralButton,
                activePalette.neutralButtonStroke, 20));
        selectedExpressionFace = text(expressionEmoji(selectedExpressionCode), 27,
                activePalette.text, true);
        selectedExpressionFace.setGravity(Gravity.CENTER);
        selectedExpressionFace.setBackground(roundRect(activePalette.card,
                activePalette.cardStroke, 15));
        selected.addView(selectedExpressionFace, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout selectedCopy = new LinearLayout(this);
        selectedCopy.setOrientation(LinearLayout.VERTICAL);
        selectedCopy.setPadding(dp(11), 0, 0, 0);
        selectedCopy.addView(text("DIPILIH", 9, activePalette.accent, true));
        selectedExpressionName = text(expressionLabel(selectedExpressionCode), 14,
                activePalette.text, true);
        LinearLayout.LayoutParams selectedNameLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        selectedNameLp.topMargin = dp(3);
        selectedCopy.addView(selectedExpressionName, selectedNameLp);
        selectedCopy.addView(text("Siap dikirim ke robot", 10, activePalette.muted, false));
        selected.addView(selectedCopy, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        LinearLayout.LayoutParams selectedLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        selectedLp.topMargin = dp(12);
        gallery.addView(selected, selectedLp);

        MaterialButton random = button("✦  Kejutkan aku", true);
        LinearLayout.LayoutParams randomLp = matchHeight(dp(48));
        randomLp.topMargin = dp(11);
        gallery.addView(random, randomLp);
        random.setOnClickListener(v -> {
            ArrayList<String> choices = expressionCodesForCategory(selectedExpressionCategory);
            if (choices.isEmpty()) return;
            String code = choices.get(new java.util.Random().nextInt(choices.size()));
            playSavedExpression(code);
        });

        ChipGroup filters = new ChipGroup(this);
        filters.setSingleLine(false);
        filters.setSingleSelection(true);
        filters.setSelectionRequired(true);
        filters.setChipSpacingHorizontal(dp(6));
        filters.setChipSpacingVertical(dp(6));
        String[] categories = {"Semua", "Gerakan", "Perasaan", "Lucu", "Mood", "Reaksi"};
        for (String category : categories) {
            Chip chip = new Chip(this);
            chip.setText(category);
            chip.setTextSize(11);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setEnsureMinTouchTargetSize(true);
            chip.setChipMinHeight(dp(42));
            chip.setChipCornerRadius(dp(21));
            chip.setChipStrokeWidth(dp(1));
            chip.setChipStrokeColor(ColorStateList.valueOf(activePalette.cardStroke));
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accent, activePalette.neutralButton}));
            chip.setTextColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accentOn, activePalette.text}));
            filters.addView(chip, new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
            chip.setChecked(category.equals(selectedExpressionCategory));
            chip.setOnClickListener(v -> {
                selectedExpressionCategory = category;
                refreshExpressionGrid();
            });
        }
        LinearLayout.LayoutParams filtersLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        filtersLp.topMargin = dp(10);
        gallery.addView(filters, filtersLp);

        expressionGridContainer = new LinearLayout(this);
        expressionGridContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gridLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        gridLp.topMargin = dp(8);
        gallery.addView(expressionGridContainer, gridLp);
        modeContainer.addView(gallery);

        refreshExpressionSelection();
        refreshExpressionGrid();
        addCompanionTools();
    }

    private ArrayList<String> expressionCodesForCategory(String category) {
        String[] codes = {"celingak","mikir","penasaran","fokus","sinis","melamun","bola",
                "kedipcepat","putarmata","senang","kaget","cinta","bintang","ketawa","malu",
                "gugup","marah","sedih","pusing","mati","glitch","bersin","menguap","ngumpet",
                "loading","scan","kedipsebelah","bingung","curiga","mager","lapar","haus",
                "bangga","semangat","cemas","jengkel","kedipsenyum","panik","hiper","sakit"};
        ArrayList<String> result = new ArrayList<>();
        for (String code : codes) {
            if ("Semua".equals(category) || category.equals(expressionCategoryForCode(code))) {
                result.add(code);
            }
        }
        return result;
    }

    private String expressionCategoryForCode(String code) {
        switch (code) {
            case "celingak": case "mikir": case "penasaran": case "fokus":
            case "sinis": case "melamun": case "bola": case "kedipcepat": case "putarmata":
                return "Gerakan";
            case "senang": case "kaget": case "cinta": case "bintang": case "ketawa":
            case "malu": case "gugup": case "marah": case "sedih":
                return "Perasaan";
            case "pusing": case "mati": case "glitch": case "bersin": case "menguap":
            case "ngumpet": case "loading": case "scan": case "kedipsebelah":
                return "Lucu";
            case "bingung": case "curiga": case "mager": case "lapar": case "haus":
                return "Mood";
            default:
                return "Reaksi";
        }
    }

    private String expressionEmoji(String code) {
        switch (code) {
            case "celingak": return "👀";
            case "mikir": return "🤔";
            case "penasaran": return "🧐";
            case "fokus": return "😠";
            case "sinis": return "😒";
            case "melamun": return "💭";
            case "bola": return "🏀";
            case "kedipcepat": return "😉";
            case "putarmata": return "🙄";
            case "senang": return "😊";
            case "kaget": return "😲";
            case "cinta": return "😍";
            case "bintang": return "🤩";
            case "ketawa": return "😆";
            case "malu": return "😳";
            case "gugup": return "😰";
            case "marah": return "😡";
            case "sedih": return "😢";
            case "pusing": return "🌀";
            case "mati": return "💀";
            case "glitch": return "👾";
            case "bersin": return "🤧";
            case "menguap": return "🥱";
            case "ngumpet": return "🙈";
            case "loading": return "⏳";
            case "scan": return "🔍";
            case "kedipsebelah": return "😜";
            case "bingung": return "😕";
            case "curiga": return "🤨";
            case "mager": return "😪";
            case "lapar": return "🍙";
            case "haus": return "💧";
            case "bangga": return "😌";
            case "semangat": return "🤗";
            case "cemas": return "😟";
            case "jengkel": return "😤";
            case "kedipsenyum": return "😏";
            case "panik": return "😱";
            case "hiper": return "⚡";
            case "sakit": return "🤒";
            default: return "✨";
        }
    }

    private void refreshExpressionSelection() {
        if (selectedExpressionFace != null) selectedExpressionFace.setText(expressionEmoji(selectedExpressionCode));
        if (selectedExpressionName != null) selectedExpressionName.setText(expressionLabel(selectedExpressionCode));
    }

    private void refreshExpressionGrid() {
        if (expressionGridContainer == null) return;
        expressionGridContainer.removeAllViews();
        ArrayList<String> codes = expressionCodesForCategory(selectedExpressionCategory);
        for (int index = 0; index < codes.size(); index += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rowLp.bottomMargin = dp(7);
            for (int column = 0; column < 2; column++) {
                if (index + column >= codes.size()) {
                    row.addView(new View(this), new LinearLayout.LayoutParams(0, dp(58), 1));
                    continue;
                }
                String code = codes.get(index + column);
                boolean selected = code.equals(selectedExpressionCode);
                LinearLayout tile = new LinearLayout(this);
                tile.setGravity(Gravity.CENTER_VERTICAL);
                tile.setOrientation(LinearLayout.HORIZONTAL);
                tile.setPadding(dp(8), dp(7), dp(5), dp(7));
                tile.setBackground(roundRect(selected ? activePalette.neutralButton : activePalette.innerCard,
                        selected ? activePalette.accent : activePalette.cardStroke, 17));
                tile.setMinimumHeight(dp(58));
                TextView emoji = text(expressionEmoji(code), 21, activePalette.text, true);
                emoji.setGravity(Gravity.CENTER);
                tile.addView(emoji, new LinearLayout.LayoutParams(dp(30), dp(34)));
                TextView label = text(expressionLabel(code), 10, activePalette.text, true);
                label.setMaxLines(2);
                label.setPadding(dp(4), 0, 0, 0);
                tile.addView(label, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1));
                MaterialButton favorite = button(isFavoriteExpression(code) ? "♥" : "♡", false);
                favorite.setTextSize(15);
                favorite.setPadding(0, 0, 0, 0);
                LinearLayout.LayoutParams favoriteLp = new LinearLayout.LayoutParams(dp(34), dp(38));
                tile.addView(favorite, favoriteLp);
                favorite.setOnClickListener(v -> {
                    toggleFavoriteExpression(code);
                    refreshExpressionGrid();
                });
                tile.setOnClickListener(v -> playSavedExpression(code));
                LinearLayout.LayoutParams tileLp = new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1);
                if (column == 1) tileLp.leftMargin = dp(7);
                row.addView(tile, tileLp);
            }
            expressionGridContainer.addView(row, rowLp);
        }
    }



    private void addExpressionGroup(String heading, String[] labels, String[] codes) {
        LinearLayout group = card();
        group.addView(sectionTitle(heading));
        ChipGroup chips = new ChipGroup(this);
        chips.setSingleLine(false);
        chips.setSingleSelection(false);
        chips.setChipSpacingHorizontal(dp(8));
        chips.setChipSpacingVertical(dp(8));
        for (int i = 0; i < labels.length; i++) {
            final String label = labels[i];
            final String code = codes[i];
            Chip expression = new Chip(this);
            expression.setText(label);
            expression.setTextSize(13);
            expression.setCheckable(false);
            expression.setClickable(true);
            expression.setEnsureMinTouchTargetSize(true);
            expression.setChipCornerRadius(dp(18));
            expression.setChipMinHeight(dp(48));
            expression.setChipBackgroundColor(ColorStateList.valueOf(activePalette.neutralButton));
            expression.setChipStrokeColor(ColorStateList.valueOf(activePalette.cardStroke));
            expression.setChipStrokeWidth(dp(1));
            expression.setTextColor(activePalette.text);
            expression.setRippleColor(ColorStateList.valueOf(activePalette.accent));
            expression.setOnClickListener(v -> playSavedExpression(code));
            chips.addView(expression, new ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        }
        group.addView(chips);
        TextView helper = text("Ketuk ekspresi untuk mengirim ke layar robot.", 12,
                activePalette.muted, false);
        LinearLayout.LayoutParams helperLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        helperLp.topMargin = dp(12);
        group.addView(helper, helperLp);
        modeContainer.addView(group);
    }

    private ArrayList<String> readCodeList(String key) {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(key, "");
        ArrayList<String> values = new ArrayList<>();
        if (saved == null || saved.trim().isEmpty()) return values;
        for (String item : saved.split(",")) {
            String code = item.trim();
            if (!code.isEmpty() && !values.contains(code)) values.add(code);
        }
        return values;
    }

    private void saveCodeList(String key, ArrayList<String> values) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(key, TextUtils.join(",", values)).apply();
    }

    private String expressionLabel(String code) {
        String[] codes = {"celingak","mikir","penasaran","fokus","sinis","melamun","bola",
                "kedipcepat","putarmata","senang","kaget","cinta","bintang","ketawa","malu",
                "gugup","marah","sedih","pusing","mati","glitch","bersin","menguap","ngumpet",
                "loading","scan","kedipsebelah","bingung","bangga","semangat","cemas","jengkel",
                "mager","kedipsenyum","panik","hiper","lapar","haus","sakit","curiga"};
        String[] labels = {"Celingak","Berpikir","Penasaran","Fokus","Sinis","Melamun","Ikuti bola",
                "Kedip cepat","Putar mata","Senang","Kaget","Mata hati","Bintang","Ketawa","Malu",
                "Gugup","Marah","Sedih","Pusing","Mata X","Glitch","Bersin","Menguap","Petak umpet",
                "Loading","Memindai","Kedip sebelah","Bingung","Bangga","Semangat","Cemas","Jengkel",
                "Mager","Kedip senyum","Panik","Hiperaktif","Lapar","Haus","Kurang sehat","Curiga"};
        for (int i = 0; i < codes.length; i++) if (codes[i].equals(code)) return labels[i];
        return code;
    }

    private boolean isFavoriteExpression(String code) {
        return readCodeList("favorite_expressions").contains(code);
    }

    private void toggleFavoriteExpression(String code) {
        ArrayList<String> values = readCodeList("favorite_expressions");
        if (values.contains(code)) {
            values.remove(code);
            recordCompanionActivity("Favorit dihapus • " + expressionLabel(code));
        } else {
            values.add(0, code);
            recordCompanionActivity("Favorit ditambahkan • " + expressionLabel(code));
        }
        saveCodeList("favorite_expressions", values);
        refreshExpressionShortcuts();
    }

    private void playSavedExpression(String code) {
        selectedExpressionCode = code;
        refreshExpressionSelection();
        refreshExpressionGrid();
        robotPost("/api/main", "k=" + Uri.encode(code));
        recordRecentExpression(code);
        recordCompanionActivity("Ekspresi • " + expressionLabel(code));
        setStatus("Mochi menampilkan " + expressionLabel(code) + ".");
    }



    private void recordRecentExpression(String code) {
        ArrayList<String> values = readCodeList("recent_expressions");
        values.remove(code);
        values.add(0, code);
        while (values.size() > 6) values.remove(values.size() - 1);
        saveCodeList("recent_expressions", values);
        refreshExpressionShortcuts();
    }

    private void recordCompanionActivity(String message) {
        String stamp = new SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(new Date());
        ArrayList<String> entries = new ArrayList<>();
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString("companion_journal", "");
        if (saved != null && !saved.trim().isEmpty()) {
            for (String line : saved.split("\\|")) if (!line.trim().isEmpty()) entries.add(line);
        }
        entries.add(0, stamp + "  •  " + message);
        while (entries.size() > 12) entries.remove(entries.size() - 1);
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString("companion_journal", TextUtils.join("|", entries)).apply();
        refreshJournalSummary();
    }

    private void refreshJournalSummary() {
        if (journalSummary == null) return;
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString("companion_journal", "");
        if (saved == null || saved.trim().isEmpty()) {
            journalSummary.setText("Belum ada catatan. Aktivitas penting Mochi akan tercatat di HP ini.");
            return;
        }
        String[] entries = saved.split("\\|");
        StringBuilder display = new StringBuilder();
        for (int i = 0; i < Math.min(6, entries.length); i++) {
            if (i > 0) display.append('\n');
            display.append("• ").append(entries[i]);
        }
        journalSummary.setText(display.toString());
    }

    private void refreshExpressionShortcuts() {
        if (favoriteButtonsContainer != null) {
            favoriteButtonsContainer.removeAllViews();
            ArrayList<String> favorites = readCodeList("favorite_expressions");
            if (favorites.isEmpty()) {
                favoriteButtonsContainer.addView(text("Belum ada favorit. Tekan ☆ di samping ekspresi untuk menyimpannya.", 11, MUTED, false));
            } else {
                for (String code : favorites) {
                    MaterialButton item = button("★  " + expressionLabel(code), false);
                    favoriteButtonsContainer.addView(item, matchHeight(dp(40)));
                    item.setOnClickListener(v -> playSavedExpression(code));
                }
            }
        }
        if (recentButtonsContainer != null) {
            recentButtonsContainer.removeAllViews();
            ArrayList<String> recent = readCodeList("recent_expressions");
            if (recent.isEmpty()) {
                recentButtonsContainer.addView(text("Ekspresi yang baru dimainkan akan muncul di sini.", 11, MUTED, false));
            } else {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                int count = Math.min(3, recent.size());
                for (int i = 0; i < count; i++) {
                    String code = recent.get(i);
                    MaterialButton item = button(expressionLabel(code), false);
                    LinearLayout.LayoutParams itemLp = new LinearLayout.LayoutParams(0, dp(40), 1);
                    if (i > 0) itemLp.leftMargin = dp(5);
                    row.addView(item, itemLp);
                    item.setOnClickListener(v -> playSavedExpression(code));
                }
                recentButtonsContainer.addView(row);
            }
        }
        refreshJournalSummary();
    }

    private void startRestTimer(int minutes) {
        if (restTimerTick != null) mainHandler.removeCallbacks(restTimerTick);
        restTimerEnd = SystemClock.elapsedRealtime() + minutes * 60_000L;
        recordCompanionActivity("Timer istirahat " + minutes + " menit dimulai");
        restTimerTick = new Runnable() {
            @Override public void run() {
                long remaining = restTimerEnd - SystemClock.elapsedRealtime();
                if (remaining <= 0L) {
                    restTimerEnd = 0L;
                    restTimerSummary.setText("Waktu istirahat selesai. Ajak Mochi bermain lagi!");
                    recordCompanionActivity("Waktu istirahat selesai");
                    playSfx(SFX_SUCCESS);
                    toast("Waktu istirahat Mochi selesai!");
                    return;
                }
                long seconds = (remaining + 999L) / 1000L;
                long mm = seconds / 60L, ss = seconds % 60L;
                restTimerSummary.setText(String.format(Locale.getDefault(),
                        "Istirahat tersisa %02d:%02d", mm, ss));
                mainHandler.postDelayed(this, 1000L);
            }
        };
        mainHandler.post(restTimerTick);
    }

    private void stopRestTimer() {
        if (restTimerTick != null) mainHandler.removeCallbacks(restTimerTick);
        restTimerEnd = 0L;
        if (restTimerSummary != null) restTimerSummary.setText("Timer tidak aktif.");
        recordCompanionActivity("Timer istirahat dihentikan");
    }

    private void addCompanionTools() {
        LinearLayout timer = card();
        timer.addView(sectionTitle("Timer istirahat"));
        timer.addView(text("Atur jeda singkat untuk mengingatkanmu mengistirahatkan Mochi.",
                12, activePalette.muted, false));
        restTimerSummary = text("Timer tidak aktif.", 14, activePalette.text, true);
        restTimerSummary.setPadding(0, dp(12), 0, dp(8));
        timer.addView(restTimerSummary);

        ChipGroup timerChips = new ChipGroup(this);
        timerChips.setSingleSelection(true);
        timerChips.setSelectionRequired(false);
        timerChips.setChipSpacingHorizontal(dp(8));
        timerChips.setChipSpacingVertical(dp(8));
        int[] options = {5, 10, 15};
        for (int minutes : options) {
            Chip preset = new Chip(this);
            preset.setText(minutes + " menit");
            preset.setCheckable(true);
            preset.setClickable(true);
            preset.setEnsureMinTouchTargetSize(false);
            preset.setMinHeight(dp(46));
            preset.setChipCornerRadius(dp(18));
            preset.setChipStrokeWidth(dp(1));
            preset.setChipStrokeColor(ColorStateList.valueOf(activePalette.cardStroke));
            preset.setChipBackgroundColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accent, activePalette.neutralButton}));
            preset.setTextColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accentOn, activePalette.text}));
            preset.setOnClickListener(v -> {
                preset.setChecked(true);
                startRestTimer(minutes);
            });
            timerChips.addView(preset, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)));
        }
        LinearLayout.LayoutParams chipsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        chipsLp.topMargin = dp(10);
        timer.addView(timerChips, chipsLp);
        MaterialButton cancel = button("Hentikan timer", false);
        LinearLayout.LayoutParams cancelLp = matchHeight(dp(48));
        cancelLp.topMargin = dp(8);
        timer.addView(cancel, cancelLp);
        cancel.setOnClickListener(v -> {
            stopRestTimer();
            timerChips.clearCheck();
        });
        modeContainer.addView(timer);

        LinearLayout journal = card();
        journal.addView(sectionTitle("Jurnal aktivitas"));
        journal.addView(text("Catatan lokal dari aktivitas dan ekspresi yang kamu kirim ke Mochi.",
                12, activePalette.muted, false));
        journalSummary = text("", 12, activePalette.text, false);
        LinearLayout.LayoutParams journalLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        journalLp.topMargin = dp(10);
        journal.addView(journalSummary, journalLp);
        MaterialButton clear = button("Hapus jurnal", false);
        LinearLayout.LayoutParams clearLp = matchHeight(dp(48));
        clearLp.topMargin = dp(12);
        journal.addView(clear, clearLp);
        clear.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle("Hapus jurnal aktivitas?")
                .setMessage("Catatan yang tersimpan secara lokal di ponsel akan dihapus.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) -> {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove("companion_journal").apply();
                    refreshJournalSummary();
                    toast("Jurnal dihapus.");
                }).show());
        modeContainer.addView(journal);
        refreshJournalSummary();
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


    private void showGpxMode() {
        LinearLayout routeCard = card();
        routeCard.addView(sectionTitle("File rute GPX"));
        routeCard.addView(text("Pilih file .gpx dari penyimpanan ponsel. MOBOT akan memeriksa dokumen dan menampilkan jejak rute sebelum pelacakan dimulai.",
                13, activePalette.muted, false));

        MaterialButton choose = button("Pilih file GPX", true);
        LinearLayout.LayoutParams chooseLp = matchHeight(dp(52));
        chooseLp.topMargin = dp(14);
        routeCard.addView(choose, chooseLp);
        choose.setOnClickListener(v -> openGpxPicker());

        gpxInfo = text(gpxPoints.isEmpty()
                ? "Belum ada rute yang dipilih."
                : describeGpxRoute(), 13, activePalette.text, true);
        gpxInfo.setPadding(0, dp(14), 0, dp(10));
        routeCard.addView(gpxInfo);

        gpxPreview = new GpxPreviewView(this);
        gpxPreview.setRoute(gpxPoints);
        LinearLayout.LayoutParams previewLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(220));
        routeCard.addView(gpxPreview, previewLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton start = button("Mulai ikuti rute", true);
        MaterialButton stop = button("Hentikan", false);
        actions.addView(start, new LinearLayout.LayoutParams(0, dp(50), 1));
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(0, dp(50), 1);
        stopLp.leftMargin = dp(8);
        actions.addView(stop, stopLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(12);
        routeCard.addView(actions, actionsLp);
        start.setOnClickListener(v -> startGpxTracking());
        stop.setOnClickListener(v -> stopGpxTracking());
        modeContainer.addView(routeCard);

        LinearLayout explain = card();
        explain.addView(sectionTitle("Cara kerja GPX"));
        explain.addView(text("File maksimal 10 MB dan diproses secara lokal di ponsel. Robot menerima arah kompas, jarak, dan nomor titik berikutnya. Pratinjau adalah garis rute offline, bukan peta jalan. Biarkan aplikasi tetap terbuka saat mengikuti rute.",
                13, activePalette.muted, false));
        modeContainer.addView(explain);
    }



    private void openGpxPicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.putExtra(Intent.EXTRA_TITLE, "Pilih file rute GPX");
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/gpx+xml", "application/xml", "text/xml", "application/octet-stream"
        });
        startActivityForResult(intent, REQ_GPX_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_RINGTONE_FILE) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                uploadRingtoneFile(data.getData());
            }
            return;
        }
        if (requestCode != REQ_GPX_FILE || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri uri = data.getData();
            setStatus("Memeriksa dan memuat file GPX…");
            String fileName = queryDisplayName(uri);
            long fileSize = queryGpxFileSize(uri);
            if (fileSize > MAX_GPX_BYTES) {
                throw new IOException("Ukuran file melebihi batas 10 MB.");
            }
            ArrayList<GpxPoint> track = new ArrayList<>();
            ArrayList<GpxPoint> route = new ArrayList<>();
            ArrayList<GpxPoint> waypoints = new ArrayList<>();
            boolean validGpxRoot = false;
            InputStream raw = getContentResolver().openInputStream(uri);
            if (raw == null) throw new IOException("File GPX tidak dapat dibaca.");
            try (InputStream stream = new LimitedInputStream(raw, MAX_GPX_BYTES)) {
                XmlPullParser parser = Xml.newPullParser();
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false);
                parser.setInput(stream, "UTF-8");
                int event = parser.getEventType();
                while (event != XmlPullParser.END_DOCUMENT) {
                    if (event == XmlPullParser.START_TAG) {
                        String tag = parser.getName();
                        if (parser.getDepth() == 1) {
                            validGpxRoot = "gpx".equalsIgnoreCase(tag);
                            if (!validGpxRoot) throw new IOException("File yang dipilih bukan dokumen GPX.");
                        }
                        if ("trkpt".equals(tag) || "rtept".equals(tag) || "wpt".equals(tag)) {
                            String lat = parser.getAttributeValue(null, "lat");
                            String lon = parser.getAttributeValue(null, "lon");
                            if (lat != null && lon != null) {
                                try {
                                    GpxPoint point = new GpxPoint(Double.parseDouble(lat), Double.parseDouble(lon));
                                    if (point.isValid()) {
                                        if ("trkpt".equals(tag)) track.add(point);
                                        else if ("rtept".equals(tag)) route.add(point);
                                        else waypoints.add(point);
                                    }
                                } catch (NumberFormatException ignored) { }
                            }
                        }
                    }
                    event = parser.next();
                }
            }
            if (!validGpxRoot) throw new IOException("Dokumen GPX tidak valid.");
            ArrayList<GpxPoint> selected = !track.isEmpty() ? track : (!route.isEmpty() ? route : waypoints);
            if (selected.size() < 2) throw new IOException("File GPX tidak memiliki minimal dua titik rute.");
            stopGpxLocationUpdates();
            gpxTracking = false;
            stopTripRecording();
            robotPost("/api/gpx", "state=stopped");
            gpxPoints.clear();
            int step = Math.max(1, (int) Math.ceil(selected.size() / 4000.0));
            for (int i = 0; i < selected.size(); i += step) gpxPoints.add(selected.get(i));
            GpxPoint last = selected.get(selected.size() - 1);
            GpxPoint keptLast = gpxPoints.get(gpxPoints.size() - 1);
            if (last.lat != keptLast.lat || last.lon != keptLast.lon) gpxPoints.add(last);
            gpxName = fileName;
            gpxFileBytes = fileSize;
            gpxTotalMeters = calculateRouteLength(gpxPoints);
            gpxNearestIndex = 0;
            gpxUserLat = Double.NaN;
            gpxUserLon = Double.NaN;
            if (gpxPreview != null) gpxPreview.setRoute(gpxPoints);
            if (gpxInfo != null) gpxInfo.setText(describeGpxRoute());
            setStatus("Upload GPX berhasil: " + gpxName + " • " + gpxPoints.size() + " titik");
        } catch (Exception e) {
            toast("GPX gagal dibaca: " + e.getMessage());
        }
    }

    private long queryGpxFileSize(Uri uri) {
        try (android.database.Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.SIZE}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.SIZE);
                if (column >= 0 && !cursor.isNull(column)) return cursor.getLong(column);
            }
        } catch (Exception ignored) { }
        return -1L;
    }

    private String queryDisplayName(Uri uri) {
        try (android.database.Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0) return cursor.getString(column);
            }
        } catch (Exception ignored) { }
        return "Rute GPX";
    }

    private String describeGpxRoute() {
        String size = gpxFileBytes >= 0
                ? String.format(Locale.getDefault(), " • %.1f KB", gpxFileBytes / 1024.0)
                : "";
        return "File: " + gpxName + size + "\n" + gpxPoints.size() + " titik • " +
                String.format(Locale.getDefault(), "%.2f km", gpxTotalMeters / 1000.0);
    }

    private double calculateRouteLength(ArrayList<GpxPoint> points) {
        double sum = 0;
        float[] result = new float[1];
        for (int i = 1; i < points.size(); i++) {
            Location.distanceBetween(points.get(i - 1).lat, points.get(i - 1).lon,
                    points.get(i).lat, points.get(i).lon, result);
            sum += result[0];
        }
        return sum;
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    private void startGpxTracking() {
        if (gpxPoints.size() < 2) {
            toast("Pilih file GPX terlebih dahulu");
            return;
        }
        if (!hasLocationPermission()) {
            requestPermissions(new String[]{
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_GPX_LOCATION);
            return;
        }
        gpxTracking = true;
        gpxNearestIndex = Math.max(0, Math.min(gpxNearestIndex, gpxPoints.size() - 2));
        beginGpxLocationUpdates();
    }

    private void beginGpxLocationUpdates() {
        if (!gpxTracking || !hasLocationPermission()) return;
        try {
            locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
            if (locationManager == null) throw new IOException("Layanan lokasi tidak tersedia.");
            if (!locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                setStatus("Aktifkan GPS/lokasi HP untuk mengikuti GPX.");
                startActivity(new Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS));
                return;
            }
            if (gpxLocationListener == null) {
                gpxLocationListener = new LocationListener() {
                    @Override public void onLocationChanged(Location location) { updateGpxLocation(location); }
                    @Override public void onProviderEnabled(String provider) { setStatus("GPS aktif."); }
                    @Override public void onProviderDisabled(String provider) { setStatus("GPS dimatikan."); }
                    @Override public void onStatusChanged(String provider, int status, android.os.Bundle extras) { }
                };
            }
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 2000L, 3f, gpxLocationListener);
            gpxLocationUpdatesRegistered = true;
            gpxLastSentMillis = 0;
            startTripRecording("GPX • " + (gpxName.isEmpty() ? "Rute GPX" : gpxName));
            setStatus("Mengikuti rute GPX melalui GPS HP…");
        } catch (SecurityException e) {
            gpxTracking = false;
            setStatus("Izin lokasi belum diberikan.");
        } catch (Exception e) {
            gpxTracking = false;
            setStatus("GPS GPX tidak dapat dimulai: " + e.getMessage());
        }
    }

    private void stopGpxLocationUpdates() {
        if (locationManager != null && gpxLocationListener != null && gpxLocationUpdatesRegistered) {
            try { locationManager.removeUpdates(gpxLocationListener); } catch (SecurityException ignored) { }
        }
        gpxLocationUpdatesRegistered = false;
    }

    private void stopGpxTracking() {
        gpxTracking = false;
        stopGpxLocationUpdates();
        robotPost("/api/gpx", "state=stopped");
        stopTripRecording();
        if (gpxInfo != null && !gpxPoints.isEmpty()) gpxInfo.setText(describeGpxRoute() + "\nPelacakan dihentikan.");
        setStatus("Pelacakan GPX dihentikan.");
    }

    private void updateGpxLocation(Location location) {
        if (!gpxTracking || gpxPoints.size() < 2) return;
        int nearest = 0;
        float nearestDistance = Float.MAX_VALUE;
        float[] measurement = new float[1];
        for (int i = 0; i < gpxPoints.size(); i++) {
            GpxPoint p = gpxPoints.get(i);
            Location.distanceBetween(location.getLatitude(), location.getLongitude(), p.lat, p.lon, measurement);
            if (measurement[0] < nearestDistance) {
                nearestDistance = measurement[0];
                nearest = i;
            }
        }
        gpxNearestIndex = nearest;
        gpxUserLat = location.getLatitude();
        gpxUserLon = location.getLongitude();
        if (gpxPreview != null) gpxPreview.setUserLocation(gpxUserLat, gpxUserLon);

        if (nearest >= gpxPoints.size() - 2 && nearestDistance <= 20f) {
            gpxTracking = false;
            stopGpxLocationUpdates();
            robotPost("/api/gpx", "state=completed");
            stopTripRecording();
            if (gpxInfo != null) gpxInfo.setText(describeGpxRoute() + "\nRute selesai 🎉");
            setStatus("Rute GPX selesai.");
            return;
        }

        int target = nearest;
        double along = 0;
        float[] segment = new float[1];
        while (target < gpxPoints.size() - 1 && along < 45) {
            GpxPoint a = gpxPoints.get(target), b = gpxPoints.get(target + 1);
            Location.distanceBetween(a.lat, a.lon, b.lat, b.lon, segment);
            along += segment[0];
            target++;
        }
        GpxPoint next = gpxPoints.get(target);
        float[] bearingAndDistance = new float[2];
        Location.distanceBetween(location.getLatitude(), location.getLongitude(),
                next.lat, next.lon, bearingAndDistance);
        int distance = Math.max(0, Math.round(bearingAndDistance[0]));
        String direction = compassDirection(bearingAndDistance[1]);
        long now = System.currentTimeMillis();

        if (gpxInfo != null) {
            gpxInfo.setText(describeGpxRoute() + "\nGPS aktif • titik " + (nearest + 1) + "/" +
                    gpxPoints.size() + " • " + distance + " m ke arah " + direction);
        }
        if (now - gpxLastSentMillis >= 2500) {
            gpxLastSentMillis = now;
            robotPost("/api/gpx", "state=active&distance=" + distance
                    + "&direction=" + direction + "&point=" + (nearest + 1)
                    + "&total=" + gpxPoints.size());
        }
    }

    private String compassDirection(float bearing) {
        String[] labels = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        int index = ((int) Math.round(((bearing + 360f) % 360f) / 45f)) % 8;
        return labels[index];
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MAP_LOCATION) {
            String destination = pendingMapDestination;
            pendingMapDestination = "";
            if (!destination.isEmpty()) {
                if (!hasLocationPermission()) {
                    setStatus("Izin lokasi ditolak. Google Maps tetap dibuka, tetapi MOBOT tidak merekam perjalanan.");
                }
                openGoogleMaps(destination);
            }
            return;
        }
        if (requestCode == REQ_GPX_LOCATION) {
            if (hasLocationPermission()) {
                gpxTracking = true;
                beginGpxLocationUpdates();
            } else {
                gpxTracking = false;
                setStatus("Izin lokasi ditolak; GPX belum bisa dilacak.");
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (introVideo != null && introWasPlaying && !introDismissed) {
            introWasPlaying = false;
            try {
                introVideo.start();
            } catch (RuntimeException ignored) { }
        }
        if (gpxTracking && !gpxLocationUpdatesRegistered) beginGpxLocationUpdates();
        android.content.SharedPreferences tripPrefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (tripPrefs.getBoolean("trip_recording", false)
                && "maps".equals(tripPrefs.getString("trip_recording_source", ""))) {
            stopTripRecording();
            setStatus("Anda kembali dari Google Maps. Perjalanan otomatis disimpan ke riwayat Mochi.");
        }
        refreshTripHistory();
    }

    @Override
    protected void onPause() {
        if (introVideo != null) {
            try {
                if (introVideo.isPlaying()) {
                    introVideo.pause();
                    introWasPlaying = true;
                }
            } catch (RuntimeException ignored) { }
        }
        stopGpxLocationUpdates();
        super.onPause();
    }

    private void showGuide() {
        showingGuide = true;
        if (oledWebView != null) {
            oledWebView.stopLoading();
            oledWebView = null;
        }
        bindProcessToNetwork(null);
        modeContainer.removeAllViews();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        MaterialButton back = button("‹", false);
        back.setTextSize(22);
        back.setContentDescription("Kembali ke layar ekspresi");
        header.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        LinearLayout title = new LinearLayout(this);
        title.setOrientation(LinearLayout.VERTICAL);
        title.setPadding(dp(12), 0, 0, 0);
        title.addView(text("Panduan perangkat", 20, activePalette.text, true));
        title.addView(text("Wiring, keselamatan, dan firmware", 12, activePalette.muted, false));
        header.addView(title);
        modeContainer.addView(header);
        back.setOnClickListener(v -> showMode("expression"));

        LinearLayout head = card();
        head.addView(sectionTitle("Sebelum memasang kabel"));
        head.addView(text("Gunakan ESP32-C3 SuperMini dan satu layar OLED SSD1306 128 × 64. Pastikan kabel, tegangan, dan label pin sesuai dengan modul yang kamu miliki.",
                13, activePalette.muted, false));
        MaterialButton copyWiring = button("Salin panduan wiring", false);
        LinearLayout.LayoutParams copyLp = matchHeight(dp(48));
        copyLp.topMargin = dp(12);
        head.addView(copyWiring, copyLp);
        copyWiring.setOnClickListener(v -> {
            try {
                ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("MOCHI_WIRING.md", readAsset("MOCHI_WIRING.md")));
                toast("Panduan wiring disalin.");
            } catch (Exception e) {
                toast("Panduan wiring tidak dapat dibaca.");
            }
        });
        modeContainer.addView(head);

        LinearLayout oled = card();
        oled.addView(sectionTitle("Sambungan OLED · I²C"));
        addWire(oled, "VCC", "3V3");
        addWire(oled, "GND", "GND");
        addWire(oled, "SDA", "GPIO 0");
        addWire(oled, "SCL", "GPIO 1");
        modeContainer.addView(oled);

        LinearLayout caution = card();
        caution.addView(sectionTitle("Perhatikan keselamatan"));
        caution.addView(text("• Satukan GND ESP32 dan OLED.\\n• Jangan memberi 5 V ke pin logika modul yang hanya menerima 3,3 V.\\n• Periksa pinout board dan urutan label OLED sebelum menyolder.\\n• Firmware mencoba alamat I²C 0x3C dan 0x3D.",
                13, activePalette.muted, false));
        modeContainer.addView(caution);

        LinearLayout wiringDetails = card();
        wiringDetails.addView(sectionTitle("Langkah wiring lengkap"));
        wiringDetails.addView(text(
                "Pilih profil yang sama dengan firmware yang dipasang. Pin Profile 2.3 dan 2.4 berbeda dan tidak boleh dicampur.",
                13, activePalette.muted, false));
        String wiringGuide;
        try {
            wiringGuide = readAsset("MOCHI_WIRING.md");
        } catch (IOException e) {
            wiringGuide = "Panduan wiring tidak dapat dibaca. Buka ulang aplikasi atau salin file panduan dari paket.";
        }
        TextView wiringBody = text(wiringGuide, 13, activePalette.text, false);
        wiringBody.setLineSpacing(dp(4), 1.0f);
        wiringBody.setTextIsSelectable(true);
        wiringBody.setPadding(dp(14), dp(14), dp(14), dp(14));
        wiringBody.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 18));
        LinearLayout.LayoutParams wiringBodyLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        wiringBodyLp.topMargin = dp(12);
        wiringDetails.addView(wiringBody, wiringBodyLp);
        modeContainer.addView(wiringDetails);

        LinearLayout code = card();
        code.addView(sectionTitle("Firmware lengkap"));
        code.addView(text("Kode firmware yang sama dengan paket build MOBOT tersedia di dalam aplikasi.",
                13, activePalette.muted, false));
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton show = button("Tampilkan kode", true);
        MaterialButton copy = button("Salin kode", false);
        actions.addView(show, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams copyButtonLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        copyButtonLp.leftMargin = dp(8);
        actions.addView(copy, copyButtonLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(12);
        code.addView(actions, actionsLp);

        TextView codeView = text("", 11, activePalette.text, false);
        codeView.setTypeface(Typeface.MONOSPACE);
        codeView.setTextIsSelectable(true);
        codeView.setPadding(dp(14), dp(14), dp(14), dp(14));
        codeView.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 18));
        codeView.setVisibility(View.GONE);
        LinearLayout.LayoutParams codeLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(420));
        codeLp.topMargin = dp(12);
        code.addView(codeView, codeLp);

        show.setOnClickListener(v -> {
            if (codeView.getVisibility() == View.VISIBLE) {
                codeView.setVisibility(View.GONE);
                show.setText("Tampilkan kode");
            } else {
                String firmware = getFirmware();
                codeView.setText(firmware == null ? "File firmware tidak dapat dibaca." : firmware);
                codeView.setVisibility(View.VISIBLE);
                show.setText("Sembunyikan kode");
            }
        });
        copy.setOnClickListener(v -> {
            String firmware = getFirmware();
            if (firmware == null) {
                toast("File firmware tidak tersedia.");
                return;
            }
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            clipboard.setPrimaryClip(ClipData.newPlainText("MochiRobot_v2.ino", firmware));
            toast("Kode firmware disalin.");
        });
        modeContainer.addView(code);
    }



    private void addWire(LinearLayout parent, String from, String to) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(10), 0, dp(10));
        TextView left = text(from, 13, activePalette.muted, false);
        TextView right = text(to, 14, activePalette.text, true);
        right.setGravity(Gravity.RIGHT);
        row.addView(left, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        row.addView(right, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        parent.addView(row);
        View line = new View(this);
        line.setBackgroundColor(activePalette.cardStroke);
        parent.addView(line, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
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
        // Google Maps eksternal tidak mengirim ringkasan trip; MOBOT merekam jejak GPS sendiri.
        bindProcessToNetwork(null);
        if (hasLocationPermission()) startTripRecording("Google Maps • " + destination);
        Uri navigationUri = Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d");
        Intent mapsIntent = new Intent(Intent.ACTION_VIEW, navigationUri);
        mapsIntent.setPackage("com.google.android.apps.maps");
        try {
            startActivity(mapsIntent);
            playSfx(SFX_NAVIGATION);
            setStatus("Google Maps dibuka di HP. OLED tetap menampilkan ekspresi Mochi.");
        } catch (Exception mapsNotAvailable) {
            Uri webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination="
                    + Uri.encode(destination) + "&travelmode=driving&dir_action=navigate");
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, webUri));
                playSfx(SFX_NAVIGATION);
                setStatus("Google Maps dibuka melalui browser. Data belokan tidak dikirim ke OLED.");
            } catch (Exception e) {
                stopTripRecording();
                playSfx(SFX_ERROR);
                setStatus("Google Maps/browser tidak dapat dibuka: " + e.getMessage());
            }
        }
    }


    private String describeRobotDashboard(JSONObject json) {
        int phase = json.optInt("fase", -1);
        String[] phases = {"Terjaga", "Mengantuk", "Tidur", "Layar mati"};
        String phaseText = phase >= 0 && phase < phases.length
                ? phases[phase] : "Fase tidak diketahui";
        String effect = json.optString("efek", "Idle");
        if (effect.isEmpty()) effect = "Idle";
        return "Status langsung · " + phaseText
                + "\\nEkspresi: " + effect
                + " · Antrean: " + json.optInt("antri", 0)
                + "\\nWi-Fi: " + json.optString("ssid", "Mochi")
                + " · Perangkat terhubung: " + json.optInt("klien", 0)
                + "\\nKebutuhan: lapar " + json.optInt("lapar", 0) + "%"
                + " · haus " + json.optInt("haus", 0) + "%"
                + " · capek " + json.optInt("capek", 0) + "%"
                + (json.optInt("marah", 0) == 1
                ? "\\nMood: Mochi sedang marah" : "\\nMood: stabil");
    }



    private void showAppProfile() {
        String message = "Mochi Buddy · Pendamping robot personal\\n\\n"
                + "Aplikasi ini mengendalikan Mochi secara lokal melalui ESP32-C3 SuperMini dan Wi-Fi robot.\\n\\n"
                + "Fitur utama\\n"
                + "• Galeri 40 ekspresi aktif OLED, favorit, dan ekspresi terbaru\\n"
                + "• Mood virtual, kebutuhan, perawatan, dan jurnal aktivitas\\n"
                + "• Timer istirahat sederhana\\n"
                + "• Dashboard status firmware, Wi-Fi, ekspresi, dan kebutuhan\\n"
                + "• Google Maps, impor GPX, pelacakan GPS, dan riwayat perjalanan\\n\\n"
                + "Perangkat\\nESP32-C3 SuperMini · OLED SSD1306 128×64 I²C\\n"
                + "SDA GPIO0 · SCL GPIO1 · VCC 3V3\\n\\n"
                + "Favorit dan jurnal tersimpan di ponsel. Lapar, haus, dan capek adalah simulasi virtual. Timer hanya berjalan selama aplikasi aktif.";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Tentang Mochi Buddy")
                .setMessage(message)
                .setPositiveButton("Tutup", null)
                .show();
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
                String message = "Terhubung • firmware v" + json.optString("v", "?")
                        + " • " + json.optInt("klien", 0) + " HP";
                String details = describeRobotDashboard(json);
                getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                        .putBoolean("robot_paired", true)
                        .putBoolean("pairing_setup_seen", true)
                        .putBoolean("pairing_skipped", false)
                        .apply();
                runOnUiThread(() -> {
                    robotText.setText(message);
                    if (deviceSummary != null) deviceSummary.setText(details);
                    networkHint.setText("Wi-Fi lokal aktif. Panel ekspresi, perawatan, dan GPX siap digunakan.");
                    playSfx(SFX_SUCCESS);
                    setStatus("Koneksi ke Mochi berhasil.");
                });
            } catch (Exception e) {
                String details = describeWifiNetworks();
                runOnUiThread(() -> {
                    robotText.setText("Koneksi gagal");
                    if (deviceSummary != null) deviceSummary.setText("Belum ada data langsung dari robot. Periksa hotspot Mochi dan coba lagi.");
                    playSfx(SFX_ERROR);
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
        // The saved address may include a port (for example 192.168.18.169:8080).
        // Resolve only the hostname; URL.getHost() correctly strips the port.
        String targetHost = new URL("http://" + host).getHost();
        InetAddress target = InetAddress.getByName(targetHost);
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
        return "Jalur jaringan ke alamat tujuan tidak ditemukan. IP Wi-Fi HP saat ini: " + details
                + ". Pastikan HP dan perangkat tujuan berada di jaringan yang sama, lalu periksa alamat IP dan port.";
    }

    private String connectionHelpHtml(String details) {
        return "<!doctype html><html lang='id'><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<body style='margin:0;background:#f7f2fa;color:#211a24;font:16px/1.55 sans-serif;padding:24px'>"
                + "<main style='max-width:540px;margin:auto;background:#fffaff;border-radius:28px;padding:24px;border:1px solid #e7e0eb'>"
                + "<div style='width:48px;height:48px;border-radius:16px;background:#eadff7;color:#6750a4;display:grid;place-items:center;font-size:24px'>⌁</div>"
                + "<h2 style='font-size:23px;margin:18px 0 8px'>Hubungkan ke Wi-Fi Mochi</h2>"
                + "<p style='color:#625b66'>Ponsel belum berada pada jaringan robot.</p>"
                + "<p style='padding:12px 14px;background:#f1ebf7;border-radius:16px'>Alamat Wi-Fi ponsel: <b>"
                + details + "</b></p><ol style='padding-left:22px'>"
                + "<li>Buka pengaturan Wi-Fi Android.</li><li>Sambungkan ke jaringan <b>mobo</b>.</li>"
                + "<li>Gunakan kata sandi awal <b>12121212</b>.</li>"
                + "<li>Pilih tetap terhubung meskipun jaringan tidak memiliki internet.</li>"
                + "<li>Kembali ke aplikasi lalu uji koneksi lagi.</li></ol>"
                + "<p style='padding:12px 14px;background:#eadff7;border-radius:16px;color:#381e72'>Alamat robot: <b>192.168.4.1</b></p>"
                + "</main></body></html>";
    }



    private void addAlarmCard() {
        LinearLayout alarmCard = card();
        alarmCard.addView(sectionTitle("Alarm Mochi"));
        alarmCard.addView(text(
                "Atur suara dan getaran secara terpisah. Jadwal disimpan pada RTC DS3231.",
                12, activePalette.muted, false));

        alarmClockStatus = text("Memeriksa RTC dan jadwal alarm…", 12,
                activePalette.text, true);
        LinearLayout.LayoutParams statusLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusLp.topMargin = dp(10);
        alarmCard.addView(alarmClockStatus, statusLp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        MaterialButton sync = button("Sinkronkan jam", false);
        MaterialButton refresh = button("Muat ulang", false);
        actions.addView(sync, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams refreshLp = new LinearLayout.LayoutParams(0, dp(48), 1);
        refreshLp.leftMargin = dp(8);
        actions.addView(refresh, refreshLp);
        LinearLayout.LayoutParams actionsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionsLp.topMargin = dp(12);
        alarmCard.addView(actions, actionsLp);

        sync.setOnClickListener(v -> syncAlarmClock());
        refresh.setOnClickListener(v -> refreshAlarmList());

        alarmAddButton = button("＋  Tambah alarm", true);
        alarmAddButton.setEnabled(false);
        LinearLayout.LayoutParams addLp = matchHeight(dp(50));
        addLp.topMargin = dp(9);
        alarmCard.addView(alarmAddButton, addLp);
        alarmAddButton.setOnClickListener(v -> {
            if (alarmListContainer == null) return;
            int freeId = findFreeAlarmSlot();
            if (freeId < 0) {
                toast("Semua 8 slot alarm sudah terpakai.");
                return;
            }
            editAlarm(freeId, null);
        });

        alarmListContainer = new LinearLayout(this);
        alarmListContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        listLp.topMargin = dp(12);
        alarmCard.addView(alarmListContainer, listLp);

        TextView libraryTitle = text("Perpustakaan ringtone", 13, activePalette.text, true);
        LinearLayout.LayoutParams libraryTitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        libraryTitleLp.topMargin = dp(16);
        alarmCard.addView(libraryTitle, libraryTitleLp);
        alarmCard.addView(text("WAV PCM · mono · 16 kHz · 16-bit · maks. 420 KB",
                10, activePalette.muted, false));
        ringtoneUploadButton = button("＋  Unggah ringtone WAV", false);
        LinearLayout.LayoutParams uploadLp = matchHeight(dp(46));
        uploadLp.topMargin = dp(8);
        alarmCard.addView(ringtoneUploadButton, uploadLp);
        ringtoneUploadButton.setOnClickListener(v -> openRingtonePicker());

        ringtoneListContainer = new LinearLayout(this);
        ringtoneListContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams ringtoneLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ringtoneLp.topMargin = dp(8);
        alarmCard.addView(ringtoneListContainer, ringtoneLp);

        TextView volumeTitle = text("Volume speaker", 12, activePalette.text, true);
        LinearLayout.LayoutParams volumeTitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        volumeTitleLp.topMargin = dp(12);
        alarmCard.addView(volumeTitle, volumeTitleLp);
        LinearLayout volumeRow = new LinearLayout(this);
        volumeRow.setGravity(Gravity.CENTER_VERTICAL);
        alarmVolumeSeek = new android.widget.SeekBar(this);
        alarmVolumeSeek.setMax(80);
        alarmVolumeSeek.setProgress(35);
        volumeRow.addView(alarmVolumeSeek, new LinearLayout.LayoutParams(0, dp(40), 1));
        alarmVolumeValue = text("45%", 11, activePalette.muted, true);
        volumeRow.addView(alarmVolumeValue, new LinearLayout.LayoutParams(dp(42),
                ViewGroup.LayoutParams.WRAP_CONTENT));
        alarmCard.addView(volumeRow);
        alarmVolumeSeek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                int value = 10 + progress;
                alarmVolumeValue.setText(value + "%");
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                setAlarmVolume(10 + seekBar.getProgress());
            }
        });

        TextView powerTitle = text("Daya & Deep Sleep", 13, activePalette.text, true);
        LinearLayout.LayoutParams powerTitleLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        powerTitleLp.topMargin = dp(16);
        alarmCard.addView(powerTitle, powerTitleLp);
        deepSleepSummary = text("Auto sleep: 15 menit · mematikan Wi-Fi dan layar saat tidak digunakan.",
                11, activePalette.muted, false);
        LinearLayout.LayoutParams sleepSummaryLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sleepSummaryLp.topMargin = dp(4);
        alarmCard.addView(deepSleepSummary, sleepSummaryLp);
        deepSleepSeek = new android.widget.SeekBar(this);
        deepSleepSeek.setMax(12); // 0=off, 1..12 = 5..60 menit
        deepSleepSeek.setProgress(3); // default 15 menit
        alarmCard.addView(deepSleepSeek, matchHeight(dp(40)));
        deepSleepSeek.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(android.widget.SeekBar seekBar, int progress, boolean fromUser) {
                updateDeepSleepLabel(progress);
            }
            @Override public void onStartTrackingTouch(android.widget.SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(android.widget.SeekBar seekBar) {
                int minutes = seekBar.getProgress() == 0 ? 0 : seekBar.getProgress() * 5;
                setDeepSleepMinutes(minutes);
            }
        });
        manualSleepButton = button("Tidur sekarang", false);
        LinearLayout.LayoutParams manualSleepLp = matchHeight(dp(44));
        manualSleepLp.topMargin = dp(6);
        alarmCard.addView(manualSleepButton, manualSleepLp);
        manualSleepButton.setOnClickListener(v -> confirmManualSleep());

        modeContainer.addView(alarmCard);
        refreshAlarmList();
    }

    private void refreshAlarmList() {
        if (alarmRequestPending || alarmListContainer == null) return;
        final String host = saveRobotHost();
        alarmRequestPending = true;
        if (alarmAddButton != null) alarmAddButton.setEnabled(false);
        if (ringtoneUploadButton != null) ringtoneUploadButton.setEnabled(false);
        if (alarmClockStatus != null) alarmClockStatus.setText("Mengambil status RTC…");
        io.execute(() -> {
            try {
                JSONObject clock = requestRobotJson(host, "/api/clock", "GET", null);
                JSONObject alarms = requestRobotJson(host, "/api/alarms", "GET", null);
                JSONObject ringtones = requestRobotJson(host, "/api/ringtones", "GET", null);
                JSONObject audioState = requestRobotJson(host, "/api/audio", "GET", null);
                JSONObject powerState = requestRobotJson(host, "/api/power", "GET", null);
                runOnUiThread(() -> {
                    alarmRequestPending = false;
                    renderAlarmList(clock, alarms);
                    renderRingtoneCatalog(ringtones);
                    renderAudioState(audioState);
                    renderPowerState(powerState);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    alarmRequestPending = false;
                    if (alarmClockStatus != null) {
                        alarmClockStatus.setText("Robot belum dapat dihubungi. Sambungkan Wi-Fi Mochi lalu muat ulang.");
                    }
                    if (alarmAddButton != null) alarmAddButton.setEnabled(false);
                    if (alarmListContainer != null) {
                        alarmListContainer.removeAllViews();
                        alarmListContainer.addView(text(e.getMessage() == null
                                ? "Koneksi alarm gagal." : e.getMessage(),
                                11, activePalette.muted, false));
                    }
                });
            }
        });
    }

    private JSONObject requestRobotJson(String host, String path, String method, String body)
            throws Exception {
        Network network = findWifiNetworkForHost(host);
        if (network == null) throw new IOException(connectionHelpText(describeWifiNetworks()));

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) network.openConnection(
                    new URL("http://" + host + path));
            connection.setRequestMethod(method);
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3500);
            if (body != null) {
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type",
                        "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
            }

            int code = connection.getResponseCode();
            InputStream stream = (code >= 200 && code < 300)
                    ? connection.getInputStream() : connection.getErrorStream();
            StringBuilder response = new StringBuilder();
            if (stream != null) {
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
            }
            if (code < 200 || code >= 300) {
                throw new IOException("HTTP " + code + (response.length() > 0
                        ? " · " + response : ""));
            }
            return new JSONObject(response.toString());
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void syncAlarmClock() {
        final String host = saveRobotHost();
        java.util.Calendar now = java.util.Calendar.getInstance();
        String body = "year=" + now.get(java.util.Calendar.YEAR)
                + "&month=" + (now.get(java.util.Calendar.MONTH) + 1)
                + "&day=" + now.get(java.util.Calendar.DAY_OF_MONTH)
                + "&hour=" + now.get(java.util.Calendar.HOUR_OF_DAY)
                + "&minute=" + now.get(java.util.Calendar.MINUTE)
                + "&second=" + now.get(java.util.Calendar.SECOND);

        if (alarmClockStatus != null) alarmClockStatus.setText("Menyamakan jam robot dengan ponsel…");
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/clock", "POST", body);
                JSONObject clock = requestRobotJson(host, "/api/clock", "GET", null);
                JSONObject alarms = requestRobotJson(host, "/api/alarms", "GET", null);
                runOnUiThread(() -> {
                    renderAlarmList(clock, alarms);
                    toast("Jam Mochi berhasil disinkronkan.");
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (alarmClockStatus != null) alarmClockStatus.setText(
                            "Sinkronisasi gagal: " + e.getMessage());
                    toast("RTC belum tersedia atau waktu gagal disimpan.");
                });
            }
        });
    }

    private void renderAlarmList(JSONObject clock, JSONObject alarms) {
        if (alarmListContainer == null) return;
        alarmListContainer.removeAllViews();

        boolean rtcAvailable = alarms.optBoolean("available", false)
                && clock.optBoolean("available", false);
        boolean clockValid = clock.optBoolean("valid", false);
        alarmSoundSupported = alarms.optBoolean("soundSupported", false);
        if (!rtcAvailable) {
            alarmClockStatus.setText("RTC DS3231 belum terdeteksi. Periksa sambungan I²C dan catu 3,3 V.");
            alarmAddButton.setEnabled(false);
        } else if (!clockValid) {
            alarmClockStatus.setText("RTC terdeteksi, tetapi jam belum valid. Ketuk “Sinkronkan jam”.");
            alarmAddButton.setEnabled(false);
        } else {
            String date = String.format(Locale.US, "%02d/%02d/%04d",
                    clock.optInt("day"), clock.optInt("month"), clock.optInt("year"));
            String time = String.format(Locale.US, "%02d:%02d:%02d",
                    clock.optInt("hour"), clock.optInt("minute"), clock.optInt("second"));
            alarmClockStatus.setText("RTC aktif  ·  " + date + "  ·  " + time);
            alarmAddButton.setEnabled(true);
        }

        org.json.JSONArray items = alarms.optJSONArray("items");
        if (items == null) {
            alarmListContainer.addView(text("Daftar alarm belum tersedia.", 11,
                    activePalette.muted, false));
            return;
        }

        int configured = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject alarm = items.optJSONObject(i);
            if (alarm == null) continue;
            final int id = alarm.optInt("id", i);
            boolean enabled = alarm.optInt("enabled", 0) == 1;
            boolean vibration = alarm.optInt("vibration", 0) == 1;
            boolean sound = alarm.optInt("sound", 0) == 1;
            String ringtone = alarm.optString("ringtone", "mochi_bell");
            int hour = alarm.optInt("hour", 0);
            int minute = alarm.optInt("minute", 0);
            int days = alarm.optInt("days", 0);
            boolean hasConfig = enabled || days != 0 || hour != 0 || minute != 0
                    || alarm.optInt("year", 0) != 0 || alarm.optInt("month", 0) != 0
                    || alarm.optInt("day", 0) != 0 || vibration || sound;
            if (id >= 0 && id < alarmSlotConfigured.length) alarmSlotConfigured[id] = hasConfig;
            if (!hasConfig) continue;
            configured++;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(12), dp(10), dp(12), dp(10));
            row.setBackground(roundRect(activePalette.innerCard,
                    activePalette.cardStroke, 16));

            LinearLayout heading = new LinearLayout(this);
            heading.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = text("Alarm " + (id + 1), 12,
                    activePalette.muted, true);
            heading.addView(title, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView time = text(hasConfig
                    ? String.format(Locale.US, "%02d:%02d", hour, minute)
                    : "Belum diatur", 18, activePalette.text, true);
            heading.addView(time);
            row.addView(heading);

            String outputs = (sound ? "Suara: " + ringtone
                    + (alarmSoundSupported ? "" : " (belum siap)") : "Suara mati")
                    + (vibration ? "  ·  Getar aktif" : "  ·  Getar mati");
            String detail = hasConfig ? describeAlarmDays(days) + "  ·  " + outputs : "Slot kosong";
            TextView subtitle = text(detail, 11, activePalette.muted, false);
            subtitle.setPadding(0, dp(3), 0, dp(8));
            row.addView(subtitle);

            LinearLayout controls = new LinearLayout(this);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            MaterialButton edit = button(hasConfig ? "Ubah" : "Atur", false);
            edit.setEnabled(rtcAvailable && clockValid);
            MaterialButton toggle = button(enabled ? "Nonaktifkan" : "Aktifkan", enabled);
            controls.addView(edit, new LinearLayout.LayoutParams(0, dp(42), 1));
            LinearLayout.LayoutParams toggleLp = new LinearLayout.LayoutParams(0, dp(42), 1);
            toggleLp.leftMargin = dp(8);
            controls.addView(toggle, toggleLp);
            row.addView(controls);

            edit.setOnClickListener(v -> editAlarm(id, alarm));
            toggle.setEnabled(rtcAvailable && clockValid && hasConfig);
            toggle.setOnClickListener(v -> setAlarmEnabled(id, alarm, !enabled));

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (configured > 1) rowLp.topMargin = dp(8);
            alarmListContainer.addView(row, rowLp);
        }

        if (configured == 0) {
            TextView empty = text("Belum ada jadwal. Tambahkan alarm pertama untuk Mochi.",
                    11, activePalette.muted, false);
            empty.setPadding(0, dp(8), 0, 0);
            alarmListContainer.addView(empty, 0);
        }
    }

    private String describeAlarmDays(int mask) {
        if (mask == 0x7F) return "Setiap hari";
        String[] names = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if ((mask & (1 << i)) == 0) continue;
            if (out.length() > 0) out.append(" · ");
            out.append(names[i]);
        }
        return out.length() == 0 ? "Tidak berulang" : out.toString();
    }

    private int findFreeAlarmSlot() {
        for (int id = 0; id < alarmSlotConfigured.length; id++) {
            if (!alarmSlotConfigured[id]) return id;
        }
        return -1;
    }

    private void editAlarm(int id, JSONObject existing) {
        final boolean hasConfig = existing != null && (existing.optInt("enabled", 0) == 1
                || existing.optInt("days", 0) != 0 || existing.optInt("hour", 0) != 0
                || existing.optInt("minute", 0) != 0 || existing.optInt("vibration", 0) == 1
                || existing.optInt("sound", 0) == 1
                || existing.optInt("year", 0) != 0 || existing.optInt("month", 0) != 0
                || existing.optInt("day", 0) != 0);
        java.util.Calendar now = java.util.Calendar.getInstance();
        android.widget.TimePicker picker = new android.widget.TimePicker(this);
        picker.setIs24HourView(true);
        picker.setHour(existing == null ? now.get(java.util.Calendar.HOUR_OF_DAY)
                : existing.optInt("hour", now.get(java.util.Calendar.HOUR_OF_DAY)));
        picker.setMinute(existing == null ? (now.get(java.util.Calendar.MINUTE) + 1) % 60
                : existing.optInt("minute", now.get(java.util.Calendar.MINUTE)));

        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(4), dp(4), dp(4), 0);
        form.addView(text("Pilih waktu", 12, activePalette.muted, true));
        form.addView(picker, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView repeatLabel = text("Ulang setiap", 12, activePalette.muted, true);
        repeatLabel.setPadding(0, dp(8), 0, dp(6));
        form.addView(repeatLabel);
        ChipGroup weekdays = new ChipGroup(this);
        weekdays.setSingleSelection(false);
        weekdays.setSelectionRequired(false);
        weekdays.setChipSpacingHorizontal(dp(5));
        weekdays.setChipSpacingVertical(dp(5));
        String[] names = {"Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab"};
        int oldMask = existing == null ? 0x7F : existing.optInt("days", 0);
        for (int i = 0; i < names.length; i++) {
            Chip chip = new Chip(this);
            chip.setText(names[i]);
            chip.setCheckable(true);
            chip.setClickable(true);
            chip.setChecked(existing == null ? true : (oldMask & (1 << i)) != 0);
            chip.setEnsureMinTouchTargetSize(false);
            chip.setMinHeight(dp(42));
            chip.setChipCornerRadius(dp(15));
            chip.setChipStrokeWidth(dp(1));
            chip.setChipStrokeColor(ColorStateList.valueOf(activePalette.cardStroke));
            chip.setChipBackgroundColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accent, activePalette.neutralButton}));
            chip.setTextColor(new ColorStateList(
                    new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
                    new int[]{activePalette.accentOn, activePalette.text}));
            weekdays.addView(chip, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, dp(42)));
        }
        form.addView(weekdays);

        android.widget.CheckBox oneShot = new android.widget.CheckBox(this);
        oneShot.setText("Sekali saja (pilih tanggal)");
        oneShot.setTextSize(13);
        oneShot.setTextColor(activePalette.text);
        oneShot.setMinHeight(dp(44));
        boolean existingOneShot = existing != null && hasConfig
                && existing.optInt("days", 0) == 0;
        oneShot.setChecked(existingOneShot);
        form.addView(oneShot);

        TextView dateLabel = text("Tanggal alarm", 12, activePalette.muted, true);
        form.addView(dateLabel);
        java.util.Calendar dateDefault = java.util.Calendar.getInstance();
        dateDefault.add(java.util.Calendar.DAY_OF_MONTH, 1);
        int alarmYear = existingOneShot ? existing.optInt("year", dateDefault.get(java.util.Calendar.YEAR))
                : dateDefault.get(java.util.Calendar.YEAR);
        int alarmMonth = existingOneShot ? existing.optInt("month", dateDefault.get(java.util.Calendar.MONTH) + 1)
                : dateDefault.get(java.util.Calendar.MONTH) + 1;
        int alarmDay = existingOneShot ? existing.optInt("day", dateDefault.get(java.util.Calendar.DAY_OF_MONTH))
                : dateDefault.get(java.util.Calendar.DAY_OF_MONTH);
        android.widget.DatePicker datePicker = new android.widget.DatePicker(this);
        datePicker.updateDate(alarmYear, Math.max(0, alarmMonth - 1), alarmDay);
        datePicker.setMinDate(System.currentTimeMillis() - 86400000L);
        datePicker.setVisibility(existingOneShot ? View.VISIBLE : View.GONE);
        dateLabel.setVisibility(existingOneShot ? View.VISIBLE : View.GONE);
        if (existingOneShot) {
            repeatLabel.setVisibility(View.GONE);
            weekdays.setVisibility(View.GONE);
        }
        oneShot.setOnCheckedChangeListener((buttonView, checked) -> {
            repeatLabel.setVisibility(checked ? View.GONE : View.VISIBLE);
            weekdays.setVisibility(checked ? View.GONE : View.VISIBLE);
            dateLabel.setVisibility(checked ? View.VISIBLE : View.GONE);
            datePicker.setVisibility(checked ? View.VISIBLE : View.GONE);
        });
        form.addView(datePicker, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        android.widget.CheckBox sound = new android.widget.CheckBox(this);
        sound.setText("Suara melalui speaker");
        sound.setTextSize(13);
        sound.setTextColor(activePalette.text);
        sound.setMinHeight(dp(44));
        sound.setChecked(existing != null && existing.optInt("sound", 0) == 1
                && alarmSoundSupported);
        sound.setEnabled(alarmSoundSupported);
        LinearLayout.LayoutParams soundLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        soundLp.topMargin = dp(8);
        form.addView(sound, soundLp);

        ArrayList<String> ringtoneIds = new ArrayList<>();
        ArrayList<String> ringtoneNames = new ArrayList<>();
        for (int i = 0; i < ringtoneCatalog.length(); i++) {
            JSONObject item = ringtoneCatalog.optJSONObject(i);
            if (item == null) continue;
            ringtoneIds.add(item.optString("id", ""));
            ringtoneNames.add(item.optString("name", item.optString("id", "Ringtone")));
        }
        if (ringtoneIds.isEmpty()) {
            ringtoneIds.add("mochi_bell"); ringtoneNames.add("Mochi Bell");
            ringtoneIds.add("soft_rise"); ringtoneNames.add("Soft Rise");
            ringtoneIds.add("pixel_pulse"); ringtoneNames.add("Pixel Pulse");
        }
        android.widget.Spinner ringtone = new android.widget.Spinner(this);
        android.widget.ArrayAdapter<String> ringtoneAdapter = new android.widget.ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, ringtoneNames);
        ringtoneAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        ringtone.setAdapter(ringtoneAdapter);
        String selectedRingtone = existing == null
                ? "mochi_bell" : existing.optString("ringtone", "mochi_bell");
        int selectedIndex = ringtoneIds.indexOf(selectedRingtone);
        ringtone.setSelection(Math.max(0, selectedIndex));
        ringtone.setEnabled(alarmSoundSupported);
        form.addView(ringtone, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));

        android.widget.CheckBox vibration = new android.widget.CheckBox(this);
        vibration.setText("Getar saat alarm aktif");
        vibration.setTextSize(13);
        vibration.setTextColor(activePalette.text);
        vibration.setMinHeight(dp(44));
        vibration.setChecked(existing == null || existing.optInt("vibration", 1) == 1);
        LinearLayout.LayoutParams vibrationLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        form.addView(vibration, vibrationLp);

        TextView soundNote = text(alarmSoundSupported
                ? "Suara dan getar dapat diaktifkan secara terpisah."
                : "Audio I2S belum siap. Alarm getar tetap dapat digunakan.",
                10, activePalette.muted, false);
        form.addView(soundNote);

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(hasConfig ? "Ubah alarm " + (id + 1) : "Alarm baru")
                .setView(form)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    int mask = 0;
                    if (!oneShot.isChecked()) {
                        for (int i = 0; i < weekdays.getChildCount(); i++) {
                            View child = weekdays.getChildAt(i);
                            if (child instanceof Chip && ((Chip) child).isChecked()) mask |= (1 << i);
                        }
                        if (mask == 0) {
                            toast("Pilih minimal satu hari pengulangan atau aktifkan alarm sekali saja.");
                            return;
                        }
                    }
                    boolean wantsVibration = vibration.isChecked();
                    boolean wantsSound = sound.isChecked();
                    if (wantsSound && !alarmSoundSupported) {
                        toast("Modul audio belum siap.");
                        return;
                    }
                    boolean enabled = existing == null || existing.optInt("enabled", 0) == 1;
                    if (enabled && !wantsVibration && !wantsSound) {
                        enabled = false;
                        toast("Alarm disimpan nonaktif karena suara dan getar dimatikan.");
                    }
                    String ringtoneId = ringtoneIds.get(Math.max(0, ringtone.getSelectedItemPosition()));
                    int hour = picker.getHour();
                    int minute = picker.getMinute();
                    String body = "id=" + id + "&enabled=" + (enabled ? 1 : 0)
                            + "&hour=" + hour + "&minute=" + minute
                            + "&days=" + mask
                            + "&vibration=" + (wantsVibration ? 1 : 0)
                            + "&sound=" + (wantsSound ? 1 : 0)
                            + "&ringtone=" + ringtoneId;
                    if (oneShot.isChecked()) {
                        body += "&year=" + datePicker.getYear()
                                + "&month=" + (datePicker.getMonth() + 1)
                                + "&day=" + datePicker.getDayOfMonth();
                    }
                    postAlarmMutation(body, "Jadwal alarm disimpan.");
                });
        if (hasConfig) {
            builder.setNeutralButton("Hapus", (dialog, which) -> deleteAlarm(id));
        }
        builder.show();
    }

    private void setAlarmEnabled(int id, JSONObject alarm, boolean enabled) {
        boolean vibration = alarm.optInt("vibration", 0) == 1;
        boolean sound = alarm.optInt("sound", 0) == 1;
        String ringtone = alarm.optString("ringtone", "mochi_bell");
        if (enabled && !vibration && !sound) {
            toast("Pilih suara atau getaran sebelum mengaktifkan alarm.");
            return;
        }
        if (enabled && sound && !alarmSoundSupported) {
            if (!vibration) {
                toast("Modul audio belum siap dan getaran mati. Alarm tidak dapat diaktifkan.");
                return;
            }
            sound = false;
            toast("Audio belum siap; alarm akan memakai getaran saja.");
        }
        String body = "id=" + id
                + "&enabled=" + (enabled ? 1 : 0)
                + "&hour=" + alarm.optInt("hour", 0)
                + "&minute=" + alarm.optInt("minute", 0)
                + "&days=" + alarm.optInt("days", 0)
                + "&vibration=" + (vibration ? 1 : 0)
                + "&sound=" + (sound ? 1 : 0)
                + "&ringtone=" + ringtone;
        if (alarm.optInt("days", 0) == 0) {
            body += "&year=" + alarm.optInt("year", 0)
                    + "&month=" + alarm.optInt("month", 0)
                    + "&day=" + alarm.optInt("day", 0);
        }
        postAlarmMutation(body, enabled ? "Alarm diaktifkan." : "Alarm dinonaktifkan.");
    }

    private void deleteAlarm(int id) {
        postAlarmMutation("action=delete&id=" + id, "Jadwal alarm dihapus.");
    }

    private void postAlarmMutation(String body, String successMessage) {
        final String host = saveRobotHost();
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/alarms", "POST", body);
                JSONObject clock = requestRobotJson(host, "/api/clock", "GET", null);
                JSONObject alarms = requestRobotJson(host, "/api/alarms", "GET", null);
                runOnUiThread(() -> {
                    renderAlarmList(clock, alarms);
                    toast(successMessage);
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (alarmClockStatus != null) {
                        alarmClockStatus.setText("Perubahan alarm gagal: " + e.getMessage());
                    }
                    toast("Robot menolak perubahan alarm. Periksa RTC dan jadwal.");
                });
            }
        });
    }

    private void openRingtonePicker() {
        if (!ringtoneStorageAvailable) {
            toast("Penyimpanan ringtone LittleFS belum tersedia.");
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/wav");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"audio/wav", "audio/x-wav", "application/octet-stream"});
        startActivityForResult(intent, REQ_RINGTONE_FILE);
    }

    private void uploadRingtoneFile(Uri uri) {
        final String host = saveRobotHost();
        setStatus("Mengunggah ringtone ke Mochi…");
        io.execute(() -> {
            HttpURLConnection connection = null;
            try {
                Network network = findWifiNetworkForHost(host);
                if (network == null) throw new IOException(connectionHelpText(describeWifiNetworks()));

                String fileName = queryDisplayName(uri);
                if (fileName == null || fileName.trim().isEmpty()) fileName = "mochi.wav";
                fileName = fileName.replaceAll("[^A-Za-z0-9._-]", "_");
                if (!fileName.toLowerCase(Locale.US).endsWith(".wav")) fileName += ".wav";

                long fileSize = queryGpxFileSize(uri);
                if (fileSize < 1 || fileSize > MAX_RINGTONE_BYTES) {
                    throw new IOException("WAV harus berukuran 1–420 KB.");
                }

                String boundary = "----MochiWav" + System.nanoTime();
                String prefix = "--" + boundary + "\r\n"
                        + "Content-Disposition: form-data; name=\"file\"; filename=\"" + fileName + "\"\r\n"
                        + "Content-Type: audio/wav\r\n\r\n";
                String suffix = "\r\n--" + boundary + "--\r\n";
                byte[] prefixBytes = prefix.getBytes(StandardCharsets.UTF_8);
                byte[] suffixBytes = suffix.getBytes(StandardCharsets.UTF_8);
                long requestLength = prefixBytes.length + fileSize + suffixBytes.length;

                connection = (HttpURLConnection) network.openConnection(
                        new URL("http://" + host + "/api/ringtones/upload"));
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(10000);
                connection.setReadTimeout(20000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                connection.setFixedLengthStreamingMode(requestLength);

                try (OutputStream out = connection.getOutputStream();
                     InputStream input = getContentResolver().openInputStream(uri)) {
                    if (input == null) throw new IOException("File WAV tidak dapat dibaca.");
                    out.write(prefixBytes);
                    byte[] buffer = new byte[8192];
                    long copied = 0;
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        copied += count;
                        if (copied > MAX_RINGTONE_BYTES) {
                            throw new IOException("Ukuran WAV melebihi 420 KB.");
                        }
                        out.write(buffer, 0, count);
                    }
                    if (copied != fileSize) {
                        throw new IOException("Ukuran file berubah saat dibaca.");
                    }
                    out.write(suffixBytes);
                    out.flush();
                }

                int code = connection.getResponseCode();
                InputStream responseStream = code >= 200 && code < 300
                        ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder response = new StringBuilder();
                if (responseStream != null) {
                    try (BufferedReader reader = new BufferedReader(
                            new InputStreamReader(responseStream, StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) response.append(line);
                    }
                }
                if (code < 200 || code >= 300) {
                    throw new IOException("HTTP " + code + " · " + response);
                }
                JSONObject result = new JSONObject(response.toString());
                if (!result.optBoolean("ok", false)) throw new IOException("Firmware menolak file WAV.");

                runOnUiThread(() -> {
                    setStatus("Ringtone berhasil diunggah.");
                    toast("Ringtone tersimpan di Mochi.");
                    refreshAlarmList();
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    setStatus("Upload ringtone gagal.");
                    toast("WAV gagal diunggah: " + e.getMessage());
                });
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void renderRingtoneCatalog(JSONObject catalog) {
        if (catalog == null) return;
        ringtoneCatalog = catalog.optJSONArray("items");
        if (ringtoneCatalog == null) ringtoneCatalog = new org.json.JSONArray();
        ringtoneStorageAvailable = catalog.optBoolean("storageAvailable", false);
        boolean audioReady = catalog.optBoolean("available", false);
        if (ringtoneUploadButton != null) ringtoneUploadButton.setEnabled(ringtoneStorageAvailable);
        if (ringtoneListContainer == null) return;
        ringtoneListContainer.removeAllViews();

        if (ringtoneCatalog.length() == 0) {
            ringtoneListContainer.addView(text("Belum ada ringtone tersedia.", 11,
                    activePalette.muted, false));
            return;
        }

        for (int i = 0; i < ringtoneCatalog.length(); i++) {
            JSONObject item = ringtoneCatalog.optJSONObject(i);
            if (item == null) continue;
            String id = item.optString("id", "");
            String name = item.optString("name", id);
            boolean builtin = item.optBoolean("builtin", false);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));
            row.setBackground(roundRect(activePalette.innerCard, activePalette.cardStroke, 14));

            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            TextView title = text(name, 12, activePalette.text, true);
            top.addView(title, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            TextView type = text(builtin ? "BAWAAN" : "WAV", 9,
                    activePalette.muted, true);
            top.addView(type);
            row.addView(top);

            LinearLayout controls = new LinearLayout(this);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            MaterialButton preview = button("▶  Preview", false);
            preview.setTextSize(11);
            controls.addView(preview, new LinearLayout.LayoutParams(0, dp(38), 1));
            preview.setEnabled(audioReady);
            preview.setOnClickListener(v -> playRingtonePreview(id));

            if (!builtin) {
                MaterialButton rename = button("Ubah nama", false);
                rename.setTextSize(10);
                LinearLayout.LayoutParams renameLp = new LinearLayout.LayoutParams(0, dp(38), 1);
                renameLp.leftMargin = dp(5);
                controls.addView(rename, renameLp);
                rename.setOnClickListener(v -> renameRingtone(id, name));

                MaterialButton delete = button("Hapus", false);
                delete.setTextSize(10);
                LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(0, dp(38), 1);
                deleteLp.leftMargin = dp(5);
                controls.addView(delete, deleteLp);
                delete.setOnClickListener(v -> confirmDeleteRingtone(id, name));
            }

            LinearLayout.LayoutParams controlsLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            controlsLp.topMargin = dp(6);
            row.addView(controls, controlsLp);

            LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i > 0) rowLp.topMargin = dp(6);
            ringtoneListContainer.addView(row, rowLp);
        }
    }

    private void renderAudioState(JSONObject state) {
        if (state == null || alarmVolumeSeek == null) return;
        int volume = Math.max(10, Math.min(90, state.optInt("volume", 45)));
        alarmVolumeSeek.setEnabled(state.optBoolean("available", false));
        alarmVolumeSeek.setProgress(volume - 10);
        if (alarmVolumeValue != null) alarmVolumeValue.setText(volume + "%");
    }

    private void setAlarmVolume(int volume) {
        final String host = saveRobotHost();
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/audio", "POST", "volume=" + volume);
                runOnUiThread(() -> toast("Volume speaker " + volume + "%"));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Volume tidak dapat disimpan: " + e.getMessage()));
            }
        });
    }

    private void playRingtonePreview(String id) {
        final String host = saveRobotHost();
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/ringtones/preview", "POST", "id=" + id);
                runOnUiThread(() -> toast("Memutar preview: " + id));
            } catch (Exception e) {
                runOnUiThread(() -> toast("Preview gagal: " + e.getMessage()));
            }
        });
    }

    private void renameRingtone(String id, String currentName) {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setText(currentName);
        input.setSelection(input.getText().length());
        new MaterialAlertDialogBuilder(this)
                .setTitle("Ubah nama ringtone")
                .setView(input)
                .setNegativeButton("Batal", null)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String name = input.getText() == null ? "" : input.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("Nama ringtone tidak boleh kosong.");
                        return;
                    }
                    String body;
                    try {
                        body = "action=rename&id=" + id + "&name="
                                + java.net.URLEncoder.encode(name, "UTF-8");
                    } catch (Exception ignored) {
                        toast("Nama ringtone tidak valid.");
                        return;
                    }
                    mutateRingtone(body, "Nama ringtone diperbarui.");
                })
                .show();
    }

    private void confirmDeleteRingtone(String id, String name) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Hapus ringtone?")
                .setMessage("File \"" + name + "\" akan dihapus dari penyimpanan Mochi.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Hapus", (dialog, which) ->
                        mutateRingtone("action=delete&id=" + id, "Ringtone dihapus."))
                .show();
    }

    private void mutateRingtone(String body, String successMessage) {
        final String host = saveRobotHost();
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/ringtones", "POST", body);
                JSONObject catalog = requestRobotJson(host, "/api/ringtones", "GET", null);
                runOnUiThread(() -> {
                    renderRingtoneCatalog(catalog);
                    toast(successMessage);
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Perubahan ringtone gagal: " + e.getMessage()));
            }
        });
    }

    private void updateDeepSleepLabel(int progress) {
        if (deepSleepSummary == null) return;
        if (progress == 0) {
            deepSleepSummary.setText("Auto sleep: nonaktif · gunakan tombol tidur manual.");
        } else {
            deepSleepSummary.setText("Auto sleep: " + (progress * 5)
                    + " menit · nonaktif otomatis saat charger terdeteksi.");
        }
    }

    private void renderPowerState(JSONObject state) {
        if (state == null) return;
        chargerConnected = state.optBoolean("charger", false);
        int minutes = Math.max(0, Math.min(60, state.optInt("deepSleepMinutes", 15)));
        if (deepSleepSeek != null) {
            int progress = minutes == 0 ? 0 : Math.max(1, Math.min(12, minutes / 5));
            deepSleepSeek.setProgress(progress);
            updateDeepSleepLabel(progress);
        }
        if (deepSleepSummary != null && chargerConnected) {
            deepSleepSummary.setText("Charger tersambung · auto Deep Sleep ditahan.");
        }
        if (manualSleepButton != null) {
            manualSleepButton.setEnabled(!state.optBoolean("alarmActive", false));
        }
    }

    private void setDeepSleepMinutes(int minutes) {
        final String host = saveRobotHost();
        io.execute(() -> {
            try {
                requestRobotJson(host, "/api/power", "POST", "deepSleepMinutes=" + minutes);
                JSONObject state = requestRobotJson(host, "/api/power", "GET", null);
                runOnUiThread(() -> {
                    renderPowerState(state);
                    toast(minutes == 0 ? "Auto Deep Sleep dinonaktifkan."
                            : "Auto Deep Sleep diatur " + minutes + " menit.");
                });
            } catch (Exception e) {
                runOnUiThread(() -> toast("Pengaturan daya gagal: " + e.getMessage()));
            }
        });
    }

    private void confirmManualSleep() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Tidurkan Mochi?")
                .setMessage("Wi-Fi dan layar akan mati. Alarm RTC tetap dapat membangunkan robot. Untuk bangun manual, tekan tombol wake yang dipasang pada GPIO3.")
                .setNegativeButton("Batal", null)
                .setPositiveButton("Tidur sekarang", (dialog, which) -> {
                    final String host = saveRobotHost();
                    io.execute(() -> {
                        try {
                            requestRobotJson(host, "/api/power", "POST", "action=sleep");
                            runOnUiThread(() -> toast("Mochi masuk Deep Sleep."));
                        } catch (Exception e) {
                            runOnUiThread(() -> toast("Mochi tidak dapat tidur: " + e.getMessage()));
                        }
                    });
                })
                .show();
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

    private void styleTab(MaterialButton target, boolean selected) {
        if (target == null || activePalette == null) return;
        int fill = selected ? activePalette.accent : activePalette.neutralButton;
        int foreground = selected ? activePalette.accentOn : activePalette.muted;
        int stroke = selected ? activePalette.accent : activePalette.neutralButtonStroke;
        styleMaterialButton(target, fill, foreground, stroke, 24);
        target.setTextSize(11);
        target.setMinHeight(dp(48));
        target.setTag(selected ? "mochi-tab-selected" : "mochi-tab-idle");
    }

    private final class ThemeToggleView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float slideProgress;
        private android.animation.ValueAnimator slideAnimator;

        ThemeToggleView(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setFocusable(true);
            setClickable(true);
            setContentDescription("Beralih ke mode gelap");
        }

        void setLightMode(boolean light, boolean animate) {
            float target = light ? 0f : 1f;
            setContentDescription(light
                    ? "Tema terang aktif. Ketuk untuk mode gelap."
                    : "Tema gelap aktif. Ketuk untuk mode terang.");
            if (slideAnimator != null) slideAnimator.cancel();
            if (!animate) {
                slideProgress = target;
                invalidate();
                return;
            }
            slideAnimator = android.animation.ValueAnimator.ofFloat(slideProgress, target);
            slideAnimator.setDuration(260L);
            slideAnimator.setInterpolator(new android.view.animation.DecelerateInterpolator());
            slideAnimator.addUpdateListener(animation -> {
                slideProgress = (Float) animation.getAnimatedValue();
                invalidate();
            });
            slideAnimator.start();
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float width = getWidth();
            float height = getHeight();
            float radius = height / 2f;
            int track = activePalette == null ? 0xFF20323A : activePalette.neutralButton;
            int stroke = activePalette == null ? 0xFF344B50 : activePalette.cardStroke;
            int thumb = activePalette == null ? MINT : activePalette.accent;
            int glyph = activePalette == null ? 0xFF10221D : activePalette.accentOn;

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(track);
            canvas.drawRoundRect(0, 0, width, height, radius, radius, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(stroke);
            canvas.drawRoundRect(dp(1), dp(1), width - dp(1), height - dp(1),
                    radius, radius, paint);
            paint.setStyle(Paint.Style.FILL);

            float inset = dp(4);
            float diameter = Math.min(height - inset * 2, dp(30));
            float centerY = height / 2f;
            float leftCenter = inset + diameter / 2f;
            float rightCenter = width - inset - diameter / 2f;
            float centerX = leftCenter + (rightCenter - leftCenter) * slideProgress;

            paint.setColor(thumb);
            canvas.drawCircle(centerX, centerY, diameter / 2f, paint);
            paint.setColor(glyph);
            paint.setStrokeWidth(dp(2));
            paint.setStrokeCap(Paint.Cap.ROUND);

            float sunAlpha = 1f - slideProgress;
            float moonAlpha = slideProgress;
            float sunY = centerY - slideProgress * dp(8);
            float moonY = centerY + (1f - slideProgress) * dp(8);
            int sunColor = Color.argb(Math.round(255f * sunAlpha),
                    Color.red(glyph), Color.green(glyph), Color.blue(glyph));
            int moonColor = Color.argb(Math.round(255f * moonAlpha),
                    Color.red(glyph), Color.green(glyph), Color.blue(glyph));
            int moonCutout = Color.argb(Math.round(255f * moonAlpha),
                    Color.red(thumb), Color.green(thumb), Color.blue(thumb));

            paint.setColor(sunColor);
            paint.setStyle(Paint.Style.STROKE);
            float inner = diameter * 0.16f;
            float outer = diameter * 0.29f;
            for (int ray = 0; ray < 8; ray++) {
                double angle = Math.PI * 2.0 * ray / 8.0;
                float x1 = centerX + (float) Math.cos(angle) * inner;
                float y1 = sunY + (float) Math.sin(angle) * inner;
                float x2 = centerX + (float) Math.cos(angle) * outer;
                float y2 = sunY + (float) Math.sin(angle) * outer;
                canvas.drawLine(x1, y1, x2, y2, paint);
            }
            paint.setStyle(Paint.Style.FILL);
            canvas.drawCircle(centerX, sunY, diameter * 0.13f, paint);

            paint.setColor(moonColor);
            canvas.drawCircle(centerX, moonY, diameter * 0.27f, paint);
            paint.setColor(moonCutout);
            canvas.drawCircle(centerX + diameter * 0.13f,
                    moonY - diameter * 0.15f, diameter * 0.23f, paint);
        }
    }

    private final class ModeThemeView extends View {
        private final String mode;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        ModeThemeView(Context context, String mode) {
            super(context);
            this.mode = mode;
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        private void fill(Canvas c, int color) {
            paint.setColor(color);
            paint.setStyle(Paint.Style.FILL);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            boolean road = "navigation".equals(mode);
            boolean nature = "gpx".equals(mode);
            boolean archive = "history".equals(mode);
            int top = lightMode
                    ? (activePalette == null ? 0xFFF8FAFC : activePalette.background)
                    : (road ? 0xFF17334D : (nature ? 0xFF173D35 : (archive ? 0xFF46301E : 0xFF38263D)));
            int bottom = lightMode
                    ? (activePalette == null ? 0xFFE7EEF1 : activePalette.innerCard)
                    : (road ? 0xFF315B76 : (nature ? 0xFF416D4C : (archive ? 0xFF90643B : 0xFF81516A)));
            paint.setShader(new LinearGradient(0, 0, w, h,
                    new int[]{top, bottom}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(0, 0, w, h, dp(20), dp(20), paint);
            paint.setShader(null);

            if (road) {
                // Distant city silhouettes and a winding road.
                fill(c, 0x553D5267);
                for (int i=0;i<7;i++) {
                    float x=dp(150+i*33), bh=dp(25+(i%3)*12);
                    c.drawRect(x,h-dp(25)-bh,x+dp(23),h-dp(25),paint);
                    fill(c,0x557EA6BD);
                    for(int j=0;j<2;j++) c.drawRect(x+dp(5+j*9),h-dp(19)-bh,x+dp(9+j*9),h-dp(13)-bh,paint);
                    fill(c,0x553D5267);
                }
                Path roadPath=new Path();
                roadPath.moveTo(w*0.62f,h);
                roadPath.cubicTo(w*0.57f,h*0.72f,w*0.78f,h*0.64f,w*0.72f,h*0.39f);
                roadPath.lineTo(w*0.82f,h*0.39f);
                roadPath.cubicTo(w*0.91f,h*0.67f,w*0.72f,h*0.78f,w*0.78f,h);
                roadPath.close();
                fill(c,0xFF26313D); c.drawPath(roadPath,paint);
                paint.setColor(0xFFFFD98A); paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(2)); paint.setPathEffect(new android.graphics.DashPathEffect(new float[]{dp(8),dp(7)},0));
                Path center=new Path(); center.moveTo(w*0.70f,h); center.cubicTo(w*0.64f,h*0.72f,w*0.82f,h*0.65f,w*0.77f,h*0.40f);
                c.drawPath(center,paint); paint.setPathEffect(null); paint.setStyle(Paint.Style.FILL);
                drawThemeText(c,"GOOGLE MAPS","Jelajahi jalanan kota",0xFFEAF5FF);
            } else if (nature) {
                // Layered mountain silhouettes, pines and a winding trail.
                fill(c,0xFF315B48);
                Path m1=new Path();m1.moveTo(w*0.28f,h*0.78f);m1.lineTo(w*0.53f,h*0.15f);m1.lineTo(w*0.79f,h*0.78f);m1.close();c.drawPath(m1,paint);
                fill(c,0xFF78977A);
                Path snow=new Path();snow.moveTo(w*0.46f,h*0.33f);snow.lineTo(w*0.53f,h*0.15f);snow.lineTo(w*0.61f,h*0.35f);snow.lineTo(w*0.55f,h*0.31f);snow.lineTo(w*0.51f,h*0.37f);snow.close();c.drawPath(snow,paint);
                fill(c,0xFF244637);
                Path m2=new Path();m2.moveTo(w*0.50f,h*0.80f);m2.lineTo(w*0.77f,h*0.31f);m2.lineTo(w*1.03f,h*0.80f);m2.close();c.drawPath(m2,paint);
                for(int i=0;i<5;i++){float x=dp(155+i*31),y=h*0.77f-(i%2)*dp(8);fill(c,0xFF183D32);Path tree=new Path();tree.moveTo(x,y-dp(37));tree.lineTo(x-dp(13),y-dp(10));tree.lineTo(x-dp(5),y-dp(10));tree.lineTo(x-dp(16),y+dp(5));tree.lineTo(x+dp(16),y+dp(5));tree.lineTo(x+dp(5),y-dp(10));tree.lineTo(x+dp(13),y-dp(10));tree.close();c.drawPath(tree,paint);}
                paint.setColor(0xFFE5C98D);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(3));
                Path trail=new Path();trail.moveTo(w*0.70f,h);trail.cubicTo(w*0.58f,h*0.76f,w*0.84f,h*0.67f,w*0.72f,h*0.48f);c.drawPath(trail,paint);paint.setStyle(Paint.Style.FILL);
                drawThemeText(c,"MAPS VIA GPX","Jelajah alam & pegunungan",0xFFF0F8E9);
            } else if (archive) {
                // Warm archive shelf, route ribbon and small memory sparks.
                fill(c, 0x556F4A2A);
                c.drawRoundRect(w * 0.57f, h * 0.24f, w * 0.91f, h * 0.78f,
                        dp(10), dp(10), paint);
                fill(c, 0x887B5936);
                c.drawRoundRect(w * 0.62f, h * 0.18f, w * 0.96f, h * 0.70f,
                        dp(10), dp(10), paint);
                paint.setColor(0xFFFFD18A);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(dp(3));
                Path memoryRoute = new Path();
                memoryRoute.moveTo(w * 0.60f, h * 0.77f);
                memoryRoute.cubicTo(w * 0.68f, h * 0.54f, w * 0.78f, h * 0.86f,
                        w * 0.88f, h * 0.45f);
                c.drawPath(memoryRoute, paint);
                paint.setStyle(Paint.Style.FILL);
                drawSparkle(c, w * 0.58f, h * 0.28f, dp(7), 0xFFFFE4B1);
                drawSparkle(c, w * 0.94f, h * 0.24f, dp(5), 0xFFFFD5A4);
                drawThemeText(c, "TRIP MEMORIES", "Perjalanan 30 hari terakhir", 0xFFFFF0D9);
            } else {
                // Soft dreamy backdrop with floating stars and Mochi mascot.
                fill(c,0x338FE7C8); c.drawCircle(w*0.79f,h*0.48f,dp(54),paint);
                fill(c,0x55F7D6A7); c.drawCircle(w*0.79f,h*0.48f,dp(37),paint);
                drawMochi(c,w*0.79f,h*0.52f,0.82f,SystemClock.uptimeMillis()/230.0f);
                drawSparkle(c,w*0.60f,h*0.24f,dp(7),0xFFFFE7A8);
                drawSparkle(c,w*0.94f,h*0.25f,dp(5),0xFFFFD1E2);
                drawThemeText(c,"MOCHI EXPRESSIONS","Ekspresi, mood & kebutuhan",0xFFFFF1F6);
            }
            if(isShown()) postInvalidateDelayed(120);
        }

        private void drawThemeText(Canvas c,String title,String subtitle,int color) {
            paint.setColor(lightMode && activePalette != null ? activePalette.text : color);
            paint.setTypeface(Typeface.create("sans-serif-rounded",Typeface.BOLD));
            paint.setTextSize(dp(16));c.drawText(title,dp(17),dp(43),paint);
            paint.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
            paint.setTextSize(dp(11));
            paint.setColor(lightMode && activePalette != null ? activePalette.muted : 0xFFE0E7EF);
            c.drawText(subtitle,dp(18),dp(64),paint);
            paint.setColor(lightMode && activePalette != null ? activePalette.muted : 0xAAFFFFFF);
            paint.setTextSize(dp(9));c.drawText("MOBOT  •  PILIHAN MODE",dp(18),dp(85),paint);
        }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTag(Integer.valueOf(color));
        view.setTextSize(size);
        view.setTextColor(resolveThemeTextColor(color));
        view.setLineSpacing(dp(3), 1.02f);
        view.setIncludeFontPadding(false);
        view.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        view.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY);
        view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_NONE);
        return view;
    }

    private TextView sectionTitle(String value) {
        TextView view = text(value, 18,
                activePalette == null ? Color.DKGRAY : activePalette.text, true);
        view.setTag("mochi-section-title");
        view.setPadding(0, 0, 0, dp(12));
        return view;
    }



    private TextInputLayout inputField(String value, String hint) {
        int fill = activePalette == null ? 0xFFF4F0F7 : activePalette.input;
        int outline = activePalette == null ? 0xFF79747E : activePalette.inputStroke;
        int foreground = activePalette == null ? 0xFF1D1B20 : activePalette.text;
        int muted = activePalette == null ? 0xFF625B66 : activePalette.muted;

        TextInputLayout field = new TextInputLayout(this);
        field.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_FILLED);
        field.setBoxCornerRadii(dp(16), dp(16), dp(4), dp(4));
        field.setBoxBackgroundColor(fill);
        field.setBoxStrokeColor(outline);
        field.setDefaultHintTextColor(ColorStateList.valueOf(muted));
        field.setHintTextColor(ColorStateList.valueOf(
                activePalette == null ? 0xFF6750A4 : activePalette.accent));
        field.setHint(hint);
        field.setTag("mochi-input-field");
        field.setBoxStrokeWidth(0);
        field.setBoxStrokeWidthFocused(dp(2));
        field.setEndIconMode(TextInputLayout.END_ICON_CLEAR_TEXT);

        TextInputEditText edit = new TextInputEditText(this);
        edit.setSingleLine(true);
        edit.setText(value);
        edit.setTextColor(foreground);
        edit.setHintTextColor(muted);
        edit.setTextSize(16);
        edit.setPadding(dp(16), dp(16), dp(16), dp(14));
        edit.setTag("mochi-input-text");
        edit.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        edit.setMinHeight(dp(56));
        field.addView(edit, new TextInputLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        field.setLayoutParams(lp);
        return field;
    }

    private MaterialButton button(String label, boolean primary) {
        MaterialButton result = new MaterialButton(this);
        result.setText(label);
        result.setTextSize(14);
        result.setAllCaps(false);
        result.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        int primaryFill = activePalette == null ? 0xFF6750A4 : activePalette.accent;
        int primaryText = activePalette == null ? Color.WHITE : activePalette.accentOn;
        int neutralFill = activePalette == null ? 0xFFEADDFF : activePalette.neutralButton;
        int neutralStroke = activePalette == null ? 0xFFCAC4D0 : activePalette.neutralButtonStroke;
        int fill = primary ? primaryFill : neutralFill;
        int foreground = primary ? primaryText
                : (activePalette == null ? 0xFF1D1B20 : activePalette.text);
        styleMaterialButton(result, fill, foreground, primary ? fill : neutralStroke, 18);
        result.setTag(primary ? "mochi-primary-button" : "mochi-neutral-button");
        result.setInsetTop(0);
        result.setInsetBottom(0);
        result.setPadding(dp(18), 0, dp(18), 0);
        result.setMinHeight(dp(52));
        result.setMinimumHeight(dp(52));
        result.setElevation(0f);
        result.setStateListAnimator(null);
        result.setRippleColor(ColorStateList.valueOf(
                MaterialColors.compositeARGBWithAlpha(foreground, 32)));
        return result;
    }

    private void styleMaterialButton(MaterialButton target, int fill, int foreground,
                                     int stroke, int radiusDp) {
        target.setTextColor(foreground);
        target.setBackgroundTintList(ColorStateList.valueOf(fill));
        target.setStrokeColor(ColorStateList.valueOf(stroke));
        target.setStrokeWidth(stroke == fill ? 0 : dp(1));
        target.setCornerRadius(dp(radiusDp));
        target.setRippleColor(ColorStateList.valueOf(
                MaterialColors.compositeARGBWithAlpha(foreground, 28)));
    }



    private LinearLayout card() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        result.setPadding(dp(20), dp(20), dp(20), dp(20));
        ShapeAppearanceModel shape = ShapeAppearanceModel.builder()
                .setAllCorners(CornerFamily.ROUNDED, dp(26))
                .build();
        MaterialShapeDrawable surface = new MaterialShapeDrawable(shape);
        surface.setFillColor(ColorStateList.valueOf(
                activePalette == null ? 0xFFFFFBFF : activePalette.card));
        surface.setStroke(dp(1), activePalette == null ? 0xFFE7E0EB : activePalette.cardStroke);
        result.setBackground(surface);
        result.setTag("mochi-card");
        result.setElevation(dp(1));
        result.setClipToOutline(true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(14);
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

    private void drawMochi(Canvas canvas, float centerX, float centerY, float scale, float phase) {
        int save = canvas.save();
        float unit = getResources().getDisplayMetrics().density * scale;
        canvas.translate(centerX, centerY);
        canvas.scale(unit, unit);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setColor(0x553B2C27);
        canvas.drawOval(-25, 39, 25, 45, p);

        p.setColor(0xFFF0D9B5);
        canvas.save();
        canvas.rotate((float) Math.sin(phase) * 22f, -12, 25);
        canvas.drawRoundRect(-14, 18, -5, 35, 4, 4, p);
        canvas.drawRoundRect(-16, 31, -3, 38, 4, 4, p);
        canvas.restore();
        canvas.save();
        canvas.rotate((float) -Math.sin(phase) * 22f, 12, 25);
        canvas.drawRoundRect(5, 18, 14, 35, 4, 4, p);
        canvas.drawRoundRect(3, 31, 16, 38, 4, 4, p);
        canvas.restore();

        p.setColor(0xFFDCC6A8);
        canvas.save();
        canvas.rotate((float) -Math.sin(phase) * 18f, -20, 4);
        canvas.drawRoundRect(-25, -2, -17, 17, 4, 4, p);
        canvas.restore();
        canvas.save();
        canvas.rotate((float) Math.sin(phase) * 18f, 20, 4);
        canvas.drawRoundRect(17, -2, 25, 17, 4, 4, p);
        canvas.restore();

        p.setColor(0xFFF7EBDD);
        canvas.drawRoundRect(-22, -21, 22, 25, 11, 11, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        p.setColor(0xFFB99F7C);
        canvas.drawRoundRect(-22, -21, 22, 25, 11, 11, p);
        p.setStyle(Paint.Style.FILL);

        p.setStrokeWidth(2.2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFE9D7BD);
        canvas.drawLine(0, -21, 0, -28, p);
        p.setColor(CORAL);
        canvas.drawCircle(0, -30, 3.2f, p);

        p.setColor(0xFF263143);
        canvas.drawRoundRect(-16, -14, 16, 12, 7, 7, p);
        boolean blink = Math.abs(Math.sin(phase * 0.42f)) > 0.992f;
        p.setColor(MINT);
        if (blink) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.8f);
            canvas.drawLine(-10, -3, -4, -3, p);
            canvas.drawLine(4, -3, 10, -3, p);
            p.setStyle(Paint.Style.FILL);
        } else {
            canvas.drawRoundRect(-10, -8, -5, 0, 2.5f, 2.5f, p);
            canvas.drawRoundRect(5, -8, 10, 0, 2.5f, 2.5f, p);
        }
        p.setColor(CORAL);
        canvas.drawCircle(-12, 5, 2.3f, p);
        canvas.drawCircle(12, 5, 2.3f, p);
        p.setColor(0xFFF8F2E9);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.5f);
        Path smile = new Path();
        smile.moveTo(-4, 5);
        smile.quadTo(0, 10, 4, 5);
        canvas.drawPath(smile, p);
        p.setStyle(Paint.Style.FILL);

        p.setColor(0xFFB79D7B);
        canvas.drawRoundRect(-5, 16, 5, 20, 2, 2, p);
        canvas.restoreToCount(save);
    }

    private void drawSparkle(Canvas canvas, float x, float y, float radius, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        canvas.drawCircle(x, y, radius * 0.42f, p);
        p.setStrokeWidth(Math.max(1f, radius * 0.16f));
        p.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(x - radius, y, x + radius, y, p);
        canvas.drawLine(x, y - radius, x, y + radius, p);
    }

    private final class MochiMascotView extends View {
        MochiMascotView(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float cx = getWidth() * 0.55f;
            float cy = getHeight() * 0.49f + (float) Math.sin(SystemClock.uptimeMillis() / 260.0) * dp(3);
            Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
            glow.setShader(new LinearGradient(0, 0, getWidth(), getHeight(),
                    new int[]{0x003ED6BA, 0x333ED6BA, 0x003ED6BA}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, dp(49), glow);
            drawMochi(canvas, cx, cy, 1.22f, SystemClock.uptimeMillis() / 135.0f);
            drawSparkle(canvas, dp(13), dp(22), dp(5), ACCENT);
            drawSparkle(canvas, getWidth() - dp(15), dp(30), dp(4), CORAL);
            if (isShown()) postInvalidateDelayed(90);
        }
    }

    private final class IntroOverlay extends View {
        private final long startedAt = SystemClock.uptimeMillis();

        IntroOverlay(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            setClickable(true);
            setFocusable(true);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            long elapsed = SystemClock.uptimeMillis() - startedAt;
            float progress = Math.min(1f, elapsed / 2600f);
            float width = getWidth();
            float height = getHeight();
            Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);
            background.setShader(new LinearGradient(0, 0, width, height,
                    new int[]{0xFF101722, 0xFF202B3B, 0xFF3B3438}, null, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, width, height, background);

            Paint halo = new Paint(Paint.ANTI_ALIAS_FLAG);
            halo.setColor(0x223ED6BA);
            canvas.drawCircle(width * 0.5f, height * 0.42f, Math.min(width, height) * 0.39f, halo);
            Paint floor = new Paint(Paint.ANTI_ALIAS_FLAG);
            floor.setColor(0xFF596174);
            floor.setStrokeWidth(dp(1));
            canvas.drawLine(dp(24), height * 0.68f, width - dp(24), height * 0.68f, floor);

            float walk = Math.min(1f, elapsed / 1800f);
            float x = -dp(85) + (width * 0.5f + dp(85)) * walk;
            float bounce = (float) Math.sin(elapsed / 95.0f) * dp(5);
            drawMochi(canvas, x, height * 0.53f + bounce, 2.05f, elapsed / 110.0f);

            float textAlpha = Math.max(0f, Math.min(1f, (progress - 0.28f) * 3.2f));
            Paint title = new Paint(Paint.ANTI_ALIAS_FLAG);
            title.setColor(Color.WHITE);
            title.setAlpha((int) (255 * textAlpha));
            title.setTextAlign(Paint.Align.CENTER);
            title.setTypeface(Typeface.create("sans-serif-rounded", Typeface.BOLD));
            title.setTextSize(dp(30));
            canvas.drawText("MOCHI BUDDY", width * 0.5f, height * 0.78f, title);

            Paint subtitle = new Paint(Paint.ANTI_ALIAS_FLAG);
            subtitle.setColor(0xFFF0D9B5);
            subtitle.setAlpha((int) (255 * textAlpha));
            subtitle.setTextAlign(Paint.Align.CENTER);
            subtitle.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
            subtitle.setTextSize(dp(12));
            canvas.drawText("Robot companion untuk petualanganmu", width * 0.5f, height * 0.78f + dp(25), subtitle);

            drawSparkle(canvas, width * 0.22f, height * 0.34f, dp(8), ACCENT);
            drawSparkle(canvas, width * 0.78f, height * 0.45f, dp(6), CORAL);
            drawSparkle(canvas, width * 0.68f, height * 0.25f, dp(4), MINT);

            float fade = Math.max(0f, Math.min(1f, (elapsed - 2200f) / 400f));
            if (fade > 0f) {
                Paint veil = new Paint(Paint.ANTI_ALIAS_FLAG);
                veil.setColor(Color.BLACK);
                veil.setAlpha((int) (255 * fade));
                canvas.drawRect(0, 0, width, height, veil);
            }
            if (elapsed < 2600L && isShown()) postInvalidateDelayed(24);
        }
    }

    private static final class LimitedInputStream extends java.io.FilterInputStream {
        private final long limit;
        private long count = 0L;

        LimitedInputStream(InputStream input, long limit) {
            super(input);
            this.limit = limit;
        }

        @Override public int read() throws IOException {
            int value = super.read();
            if (value >= 0 && ++count > limit) throw new IOException("Ukuran file GPX melebihi 10 MB.");
            return value;
        }

        @Override public int read(byte[] buffer, int offset, int length) throws IOException {
            int allowed = (int) Math.min(length, Math.max(1L, limit - count + 1L));
            int read = super.read(buffer, offset, allowed);
            if (read > 0) {
                count += read;
                if (count > limit) throw new IOException("Ukuran file GPX melebihi 10 MB.");
            }
            return read;
        }
    }

    private static final class GpxPoint {
        final double lat;
        final double lon;
        GpxPoint(double lat, double lon) { this.lat = lat; this.lon = lon; }
        boolean isValid() {
            return lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180
                    && !Double.isNaN(lat) && !Double.isNaN(lon);
        }
    }

    private final class GpxPreviewView extends View {
        private final Paint backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint routePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private ArrayList<GpxPoint> route = new ArrayList<>();
        private double userLat = Double.NaN, userLon = Double.NaN;

        GpxPreviewView(Context context) {
            super(context);
            backgroundPaint.setColor(activePalette == null ? 0xFF111722 : activePalette.innerCard);
            routePaint.setColor(activePalette == null ? ACCENT : activePalette.accent);
            routePaint.setStyle(Paint.Style.STROKE);
            routePaint.setStrokeWidth(dp(3));
            routePaint.setStrokeCap(Paint.Cap.ROUND);
            routePaint.setStrokeJoin(Paint.Join.ROUND);
            pointPaint.setColor(activePalette == null ? 0xFF63D7B0 : activePalette.routeStart);
            pointPaint.setStyle(Paint.Style.FILL);
        }

        void setRoute(ArrayList<GpxPoint> points) { route = new ArrayList<>(points); invalidate(); }
        void setUserLocation(double lat, double lon) { userLat = lat; userLon = lon; invalidate(); }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            RectF bounds = new RectF(0, 0, getWidth(), getHeight());
            backgroundPaint.setColor(activePalette == null ? 0xFF111722 : activePalette.innerCard);
            routePaint.setColor(activePalette == null ? ACCENT : activePalette.accent);
            canvas.drawRoundRect(bounds, dp(12), dp(12), backgroundPaint);
            if (route.size() < 2) {
                Paint hint = new Paint(Paint.ANTI_ALIAS_FLAG);
                hint.setColor(activePalette == null ? MUTED : activePalette.muted);
                hint.setTextSize(dp(13));
                canvas.drawText("Pratinjau jejak GPX muncul di sini", dp(14), getHeight() / 2f, hint);
                return;
            }
            double minLat=90, maxLat=-90, minLon=180, maxLon=-180;
            for (GpxPoint p : route) {
                minLat=Math.min(minLat,p.lat); maxLat=Math.max(maxLat,p.lat);
                minLon=Math.min(minLon,p.lon); maxLon=Math.max(maxLon,p.lon);
            }
            double spanLat=Math.max(0.00001, maxLat-minLat), spanLon=Math.max(0.00001, maxLon-minLon);
            float pad=dp(18), availableW=Math.max(1,getWidth()-2*pad), availableH=Math.max(1,getHeight()-2*pad);
            double scale=Math.min(availableW/spanLon, availableH/spanLat);
            float drawnW=(float)(spanLon*scale), drawnH=(float)(spanLat*scale);
            float left=(getWidth()-drawnW)/2f, top=(getHeight()-drawnH)/2f;
            Path path=new Path();
            for(int i=0;i<route.size();i++){
                GpxPoint p=route.get(i);
                float x=left+(float)((p.lon-minLon)*scale);
                float y=top+drawnH-(float)((p.lat-minLat)*scale);
                if(i==0)path.moveTo(x,y); else path.lineTo(x,y);
            }
            canvas.drawPath(path,routePaint);
            GpxPoint first=route.get(0), last=route.get(route.size()-1);
            pointPaint.setColor(activePalette == null ? 0xFF63D7B0 : activePalette.routeStart);
            canvas.drawCircle(left+(float)((first.lon-minLon)*scale),
                    top+drawnH-(float)((first.lat-minLat)*scale),dp(5),pointPaint);
            pointPaint.setColor(activePalette == null ? 0xFFFFA76A : activePalette.routeEnd);
            canvas.drawCircle(left+(float)((last.lon-minLon)*scale),
                    top+drawnH-(float)((last.lat-minLat)*scale),dp(5),pointPaint);
            if(!Double.isNaN(userLat) && !Double.isNaN(userLon)){
                pointPaint.setColor(0xFF63D7B0);
                float ux=left+(float)((userLon-minLon)*scale);
                float uy=top+drawnH-(float)((userLat-minLat)*scale);
                ux=Math.max(0,Math.min(getWidth(),ux));
                uy=Math.max(0,Math.min(getHeight(),uy));
                canvas.drawCircle(ux,uy,dp(6),pointPaint);
                canvas.drawCircle(ux,uy,dp(10),routePaint);
            }
        }
    }

    private class AvatarView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        AvatarView(Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float side = Math.min(getWidth(), getHeight());
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float radius = side / 2f - dp(2);
            paint.setShader(new LinearGradient(0, 0, getWidth(), getHeight(),
                    new int[]{0xFF385B5B, 0xFF1C343D}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(cx, cy, radius, paint);
            paint.setShader(null);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            paint.setColor(ACCENT);
            canvas.drawCircle(cx, cy, radius - dp(1), paint);
            paint.setStyle(Paint.Style.FILL);
            drawMochi(canvas, cx, cy + dp(2), 0.52f, SystemClock.uptimeMillis() / 240.0f);
            if (isShown()) postInvalidateDelayed(110);
        }
    }

    @Override
    protected void onDestroy() {
        bindProcessToNetwork(null);
        mainHandler.removeCallbacksAndMessages(null);
        audio.shutdownNow();
        if (oledWebView != null) {
            oledWebView.stopLoading();
            oledWebView.destroy();
            oledWebView = null;
        }
        gpxTracking = false;
        stopGpxLocationUpdates();
        io.shutdownNow();
        super.onDestroy();
    }
}