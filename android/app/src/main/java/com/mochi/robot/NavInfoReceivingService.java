package com.mochi.robot;

import android.app.Service;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.Process;

import com.google.android.libraries.mapsplatform.turnbyturn.TurnByTurnManager;
import com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver;
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo;
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavState;
import com.google.android.libraries.mapsplatform.turnbyturn.model.StepInfo;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Receives official Google Navigation SDK turn-by-turn feed and forwards only compact data
 * to Mochi's local ESP32 HTTP endpoint. The 80x160 TFT never downloads or renders map tiles.
 */
public class NavInfoReceivingService extends Service {
    private HandlerThread handlerThread;
    private Messenger messenger;
    private TurnByTurnManager turnByTurnManager;
    private final ExecutorService network = Executors.newSingleThreadExecutor();

    private final class NavHandler extends Handler {
        NavHandler(android.os.Looper looper) { super(looper); }

        @Override public void handleMessage(Message message) {
            if (message.what != TurnByTurnManager.MSG_NAV_INFO) return;
            try {
                NavInfo nav = turnByTurnManager.readNavInfoFromBundle(message.getData());
                if (nav == null) return;

                int navState = nav.getNavState();
                StepInfo step = nav.getCurrentStep();
                if (navState == NavState.STOPPED) {
                    sendNav("stopped", "straight", 0, "", "");
                    return;
                }
                if (navState == NavState.REROUTING || step == null) {
                    sendNav("rerouting", "straight", 0, "", "Mencari rute baru");
                    return;
                }
                if (navState != NavState.ENROUTE) {
                    sendNav("rerouting", "straight", 0, "", "Menunggu GPS");
                    return;
                }

                Integer distance = nav.getDistanceToCurrentStepMeters();
                String road = step.getFullRoadName();
                String instruction = step.getFullInstructionText();
                String maneuver = convertManeuver(step.getManeuver());
                sendNav("enroute", maneuver, distance == null ? 0 : Math.max(0, distance),
                        road == null ? "" : road, instruction == null ? "Ikuti rute" : instruction);
            } catch (Exception ignored) {
                // A malformed or transient SDK feed should not crash the service.
            }
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        turnByTurnManager = TurnByTurnManager.createInstance();
        handlerThread = new HandlerThread("MochiNavFeed", Process.THREAD_PRIORITY_DEFAULT);
        handlerThread.start();
        messenger = new Messenger(new NavHandler(handlerThread.getLooper()));
    }

    @Override public IBinder onBind(Intent intent) {
        return messenger.getBinder();
    }

    private String convertManeuver(int value) {
        switch (value) {
            case Maneuver.TURN_LEFT:
            case Maneuver.TURN_SHARP_LEFT:
            case Maneuver.OFF_RAMP_LEFT:
            case Maneuver.OFF_RAMP_SHARP_LEFT:
            case Maneuver.ON_RAMP_LEFT:
            case Maneuver.ON_RAMP_SHARP_LEFT:
            case Maneuver.FORK_LEFT:
            case Maneuver.MERGE_LEFT:
                return "left";
            case Maneuver.TURN_SLIGHT_LEFT:
            case Maneuver.TURN_KEEP_LEFT:
            case Maneuver.OFF_RAMP_SLIGHT_LEFT:
            case Maneuver.ON_RAMP_SLIGHT_LEFT:
            case Maneuver.OFF_RAMP_KEEP_LEFT:
            case Maneuver.ON_RAMP_KEEP_LEFT:
                return "slight_left";
            case Maneuver.TURN_RIGHT:
            case Maneuver.TURN_SHARP_RIGHT:
            case Maneuver.OFF_RAMP_RIGHT:
            case Maneuver.OFF_RAMP_SHARP_RIGHT:
            case Maneuver.ON_RAMP_RIGHT:
            case Maneuver.ON_RAMP_SHARP_RIGHT:
            case Maneuver.FORK_RIGHT:
            case Maneuver.MERGE_RIGHT:
                return "right";
            case Maneuver.TURN_SLIGHT_RIGHT:
            case Maneuver.TURN_KEEP_RIGHT:
            case Maneuver.OFF_RAMP_SLIGHT_RIGHT:
            case Maneuver.ON_RAMP_SLIGHT_RIGHT:
            case Maneuver.OFF_RAMP_KEEP_RIGHT:
            case Maneuver.ON_RAMP_KEEP_RIGHT:
                return "slight_right";
            case Maneuver.ROUNDABOUT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_EXIT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_EXIT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_LEFT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_LEFT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_RIGHT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_RIGHT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_SHARP_LEFT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_SHARP_LEFT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_SHARP_RIGHT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_SHARP_RIGHT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_SLIGHT_LEFT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_SLIGHT_LEFT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_SLIGHT_RIGHT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_SLIGHT_RIGHT_COUNTERCLOCKWISE:
            case Maneuver.ROUNDABOUT_STRAIGHT_CLOCKWISE:
            case Maneuver.ROUNDABOUT_STRAIGHT_COUNTERCLOCKWISE:
                return "roundabout";
            case Maneuver.ROUNDABOUT_U_TURN_CLOCKWISE:
            case Maneuver.ROUNDABOUT_U_TURN_COUNTERCLOCKWISE:
            case Maneuver.TURN_U_TURN_CLOCKWISE:
            case Maneuver.TURN_U_TURN_COUNTERCLOCKWISE:
            case Maneuver.OFF_RAMP_U_TURN_CLOCKWISE:
            case Maneuver.OFF_RAMP_U_TURN_COUNTERCLOCKWISE:
            case Maneuver.ON_RAMP_U_TURN_CLOCKWISE:
            case Maneuver.ON_RAMP_U_TURN_COUNTERCLOCKWISE:
                return "uturn";
            case Maneuver.DESTINATION:
            case Maneuver.DESTINATION_LEFT:
            case Maneuver.DESTINATION_RIGHT:
                return "arrive";
            default:
                // Untuk ferry, depart, atau maneuver yang belum dikenal,
                // teks instruksi asli tetap dikirim; panah netral tidak menebak arah.
                return "straight";
        }
    }

    private void sendNav(String state, String maneuver, int distance, String road, String instruction) {
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                SharedPreferences prefs = getSharedPreferences("mochi_control", MODE_PRIVATE);
                String host = prefs.getString("robot_host", "192.168.4.1");
                host = host.replace("http://", "").replace("https://", "");
                while (host.endsWith("/")) host = host.substring(0, host.length() - 1);
                URL url = new URL("http://" + host + "/api/nav");
                connection = openRobotConnection(host, url);
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(1500);
                connection.setReadTimeout(1500);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                String body = "state=" + enc(state) +                        "&maneuver=" + enc(maneuver) +
                        "&distance=" + distance +
                        "&road=" + enc(road) +
                        "&instruction=" + enc(instruction);
                try (OutputStream out = connection.getOutputStream()) {
                    out.write(body.getBytes(StandardCharsets.UTF_8));
                }
                connection.getResponseCode();
            } catch (Exception ignored) {
                // Keep the Google navigation session running even if Mochi briefly disconnects.
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private HttpURLConnection openRobotConnection(String host, URL url) throws Exception {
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

    private String enc(String value) throws Exception {
        return URLEncoder.encode(value == null ? "" : value, "UTF-8");
    }

    @Override public void onDestroy() {
        network.shutdownNow();
        if (handlerThread != null) handlerThread.quitSafely();
        super.onDestroy();
    }
}