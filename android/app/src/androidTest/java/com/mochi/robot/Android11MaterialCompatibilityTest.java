package com.mochi.robot;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

@RunWith(AndroidJUnit4.class)
public final class Android11MaterialCompatibilityTest {

    @Test
    public void android11SupportsMaterialFallbackAndPrimaryDestinations() throws Exception {
        assertEquals("This smoke test must run on Android 11 / API 30", 30, Build.VERSION.SDK_INT);

        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        context.getSharedPreferences("mochi_control", Context.MODE_PRIVATE)
                .edit()
                .putBoolean("sfx_enabled", false)
                .putBoolean("light_mode", false)
                .apply();

        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                try {
                    assertFalse("Android 11 must use the curated fallback palette",
                            invokeBoolean(activity, "shouldUseWallpaperPalette"));

                    FrameLayout root = (FrameLayout) readField(activity, "rootLayout");
                    assertNotNull("The main activity root must be created", root);
                    assertNotNull("The app must use Material 3 bottom navigation",
                            findBottomNavigation(root));
                    assertTrue("Material buttons must be present on the initial screen",
                            countMaterialButtons(root) >= 4);

                    MaterialButton firstButton = findFirstMaterialButton(root);
                    assertNotNull(firstButton);
                    assertTrue("Material button shape must be configured",
                            firstButton.getCornerRadius() > 0);

                    invokeShowMode(activity, "navigation");
                    assertEquals("navigation", readField(activity, "activeMode"));
                    assertNotNull("Maps destination field must be constructed",
                            readField(activity, "destinationInput"));

                    invokeShowMode(activity, "gpx");
                    assertEquals("gpx", readField(activity, "activeMode"));
                    assertNotNull("GPX preview must be constructed",
                            readField(activity, "gpxPreview"));

                    invokeShowMode(activity, "history");
                    assertEquals("history", readField(activity, "activeMode"));
                    assertNotNull("Trip history list must be constructed",
                            readField(activity, "tripHistoryItems"));

                    invokeShowMode(activity, "assembly");
                    assertEquals("assembly", readField(activity, "activeMode"));
                    assertTrue("Assembly screen must expose the wiring guide",
                            containsText((View) readField(activity, "modeContainer"), "Diagram wiring OLED"));
                    assertTrue("Assembly screen must expose the firmware export action",
                            containsText((View) readField(activity, "modeContainer"), "Unduh firmware .ino"));

                    invoke(activity, "toggleTheme");
                    assertTrue("In-app Light/Dark mode remains available on Android 11",
                            (Boolean) readField(activity, "lightMode"));
                    assertFalse("Android 11 must not opt into wallpaper dynamic colors",
                            invokeBoolean(activity, "shouldUseWallpaperPalette"));

                    invokeShowMode(activity, "expression");
                    assertEquals("expression", readField(activity, "activeMode"));
                    assertNotNull("Expression screen must remain available",
                            readField(activity, "modeContainer"));
                } catch (Exception error) {
                    throw new AssertionError("Android 11 Material compatibility smoke test failed", error);
                }
            });
        }
    }

    private static boolean containsText(View view, String expected) {
        if (view instanceof android.widget.TextView
                && expected.contentEquals(((android.widget.TextView) view).getText())) return true;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                if (containsText(group.getChildAt(i), expected)) return true;
            }
        }
        return false;
    }

    private static BottomNavigationView findBottomNavigation(View view) {
        if (view instanceof BottomNavigationView) return (BottomNavigationView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                BottomNavigationView found = findBottomNavigation(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countMaterialButtons(View view) {
        int count = view instanceof MaterialButton ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                count += countMaterialButtons(group.getChildAt(i));
            }
        }
        return count;
    }

    private static MaterialButton findFirstMaterialButton(View view) {
        if (view instanceof MaterialButton) return (MaterialButton) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                MaterialButton found = findFirstMaterialButton(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static Object readField(Object target, String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static boolean invokeBoolean(Object target, String name) throws Exception {
        return (Boolean) invoke(target, name);
    }

    private static void invokeShowMode(Object target, String mode) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod("showMode", String.class);
        method.setAccessible(true);
        method.invoke(target, mode);
    }

    private static Object invoke(Object target, String name) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(name);
        method.setAccessible(true);
        return method.invoke(target);
    }
}
