package es.igarciadelamo.txoka.review;

import android.app.Instrumentation;
import android.app.UiAutomation;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;

/** Ephemeral review helper: no production component or application permission changes. */
@RunWith(AndroidJUnit4.class)
public final class NativeReviewScreenshotsTest {
    private static final String APP = "es.igarciadelamo.txoka";
    private static final String APP_SOURCE = "bff3f149120211fdabed76c95a7e03904c4e7f38";
    private final Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
    private final Context context = instrumentation.getTargetContext();
    private final UiAutomation automation = instrumentation.getUiAutomation();
    private final JSONArray scenes = new JSONArray();
    private final JSONObject probes = new JSONObject();
    private final File output = new File(context.getFilesDir(), "review-screenshots");
    private int screenWidth = 1080;
    private int screenHeight = 2400;
    private int recoveredSystemAnrs = 0;

    @Test
    public void captureNativeReviewScenes() throws Exception {
        if (!output.isDirectory() && !output.mkdirs()) throw new IllegalStateException("Cannot create screenshot directory");
        String failure = null;
        try {
            android.accessibilityservice.AccessibilityServiceInfo service = automation.getServiceInfo();
            service.flags |= android.accessibilityservice.AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
            automation.setServiceInfo(service);
            if (!APP_SOURCE.matches("[a-f0-9]{40}")) throw new IllegalStateException("App source SHA was not bound");
            shell("settings put system accelerometer_rotation 0");
            shell("settings put system user_rotation 0");
            shell("settings put secure immersive_mode_confirmations confirmed");
            shell("cmd uimode night no");
            instrumentation.runOnMainSync(() -> context.startActivity(
                    new Intent().setClassName(APP, APP + ".MainActivity")
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)));
            waitFor("Vera Soler", false, 30000, true);
            SystemClock.sleep(6000);
            capture("01-hub", "Personal stained-glass card on the home screen", false,
                    "Vera Soler", "View card full screen");
            tap("Edit card", true);
            capture("04-editor", "Background editor and spatial palette", false, "Background", "Data", "Save");
            tap("Data", false);
            capture("05-lettering", "Independent lettering choices for name and contact details", false,
                    "Style", "Contact details", "Save");
            tap("Background", false);
            tapWithScroll("Nacre");
            for (int i = 0; i < 3; i++) scrollSettings(false);
            tapWithScroll("Four corner colours");
            shell("cmd uimode night yes");
            waitFor("Four corner colours", false, 15000, false);
            capture("06-nacre", "Four corner colours on nacre in dark mode", false,
                    "Background", "Four corner colours", "Save");
            tap("Save", false);
            waitFor("View card full screen", true, 15000, false);
            capture("07-hub-dark", "Saved nacre design in dark mode", false, "Vera Soler", "Edit card");
            shell("cmd uimode night no");
            SystemClock.sleep(2200);
            tap("Received contacts", true);
            capture("03-library", "Received cards with fictional contacts", false, "Received", "Iker Navarro");
            shell("input keyevent KEYCODE_BACK");
            SystemClock.sleep(1000);
            tap("Settings", true);
            waitFor("Settings", false, 15000, false);
            tapWithScroll("Simulate an incoming card");
            capture("02-incoming", "Simulated incoming contact before saving", false, "Discard", "Save contact");
            tap("Discard", false);
            SystemClock.sleep(1000);
            if (!contains(snapshot("return-from-settings"), "View card full screen", true, false)) {
                shell("input keyevent KEYCODE_BACK");
                SystemClock.sleep(1200);
            }
            tap("View card full screen", true);
            shell("settings put system user_rotation 1");
            waitForLandscape();
            capture("08-viewer", "Full-screen card in landscape orientation", false, "Vera Soler", "Close card viewer");
            tap("Close card viewer", true);
        } catch (Throwable error) {
            failure = error.getClass().getSimpleName() + ": " + error.getMessage();
            try { capture("failure-screen", failure, true); } catch (Throwable ignored) { }
            throw error;
        } finally {
            JSONObject metadata = new JSONObject()
                    .put("app_source_sha", APP_SOURCE)
                    .put("qa_commit_sha", InstrumentationRegistry.getArguments().getString("qaSha", "unspecified"))
                    .put("workflow_run", InstrumentationRegistry.getArguments().getString("workflowRun", "unspecified"))
                    .put("api_level", android.os.Build.VERSION.SDK_INT)
                    .put("device", "Pixel 6 emulator, native 1080x2400 / 420dpi")
                    .put("package", APP)
                    .put("sample_data", "Fictitious personal profile and seven received cards; example.com addresses")
                    .put("captures", "Raw UiAutomation.takeScreenshot PNGs; no image editing or compositing")
                    .put("physical_nfc_verified", false)
                    .put("scenes", scenes)
                    .put("probes", probes);
            if (failure != null) metadata.put("failure", failure);
            write("capture-manifest.json", metadata.toString(2).getBytes(StandardCharsets.UTF_8));
            automation.setRotation(UiAutomation.ROTATION_FREEZE_0);
            shell("settings put system user_rotation 0");
            shell("cmd uimode night no");
            waitForPortrait();
            SystemClock.sleep(1500);
        }
    }

    private void tap(String label, boolean description) throws Exception {
        Node node = waitFor(label, description, 15000, false);
        shell("input tap " + node.bounds.centerX() + " " + node.bounds.centerY());
        SystemClock.sleep(800);
    }

    private void tapWithScroll(String label) throws Exception {
        for (int attempt = 0; attempt <= 4; attempt++) {
            Node node = match(snapshot("find-" + label.replace(' ', '-')), label, false, false);
            if (node != null) { shell("input tap " + node.bounds.centerX() + " " + node.bounds.centerY()); SystemClock.sleep(800); return; }
            if (attempt < 4) scrollSettings(true);
        }
        throw new IllegalStateException("Native control not found: " + label);
    }

    private void scrollSettings(boolean upwards) throws Exception {
        updateScreenDimensions();
        int x = screenWidth * 3 / 4;
        int lower = screenHeight * 84 / 100;
        int upper = screenHeight * 63 / 100;
        shell("input swipe " + x + " " + (upwards ? lower : upper) + " " + x + " " + (upwards ? upper : lower) + " 300");
        SystemClock.sleep(600);
    }

    private Node waitFor(String label, boolean description, long timeout, boolean substring) throws Exception {
        long deadline = SystemClock.uptimeMillis() + timeout;
        while (SystemClock.uptimeMillis() < deadline) {
            List<Node> nodes = snapshot("waiting-for-control");
            Node node = match(nodes, label, description, substring);
            if (node != null) return node;
            SystemClock.sleep(400);
        }
        throw new IllegalStateException("Native control did not appear: " + label);
    }

    private List<Node> snapshot(String label) throws Exception {
        List<Node> nodes = new ArrayList<>();
        AccessibilityNodeInfo root = freshRoot();
        if (root != null) collect(root, nodes, 0);
        Node systemError = match(nodes, "Process system isn't responding", false, false);
        if (systemError != null && "android".equals(systemError.packageName)) {
            if (recoveredSystemAnrs != 0) throw new IllegalStateException("Emulator system ANR repeated");
            Node wait = match(nodes, "Wait", false, false);
            if (wait == null || !"android".equals(wait.packageName)) {
                throw new IllegalStateException("Emulator system ANR could not be acknowledged");
            }
            recoveredSystemAnrs++;
            probes.put("emulator_system_anr_recoveries", recoveredSystemAnrs);
            shell("input tap " + wait.bounds.centerX() + " " + wait.bounds.centerY());
            SystemClock.sleep(5000);
            nodes.clear();
            root = freshRoot();
            if (root != null) collect(root, nodes, 0);
        }
        Node launcherError = match(nodes, "Pixel Launcher isn't responding", false, false);
        Node setupError = match(nodes, "com.google.android.googlesdksetup isn't responding", false, false);
        if (launcherError != null || setupError != null) {
            Node close = match(nodes, "Close app", false, false);
            if (close == null) throw new IllegalStateException("Emulator setup ANR could not be dismissed");
            shell("input tap " + close.bounds.centerX() + " " + close.bounds.centerY());
            SystemClock.sleep(1500);
            nodes.clear();
            root = freshRoot();
            if (root != null) collect(root, nodes, 0);
        }
        Node fullscreenHint = match(nodes, "Viewing full screen", false, false);
        if (fullscreenHint != null && "android".equals(fullscreenHint.packageName)) {
            Node acknowledgement = match(nodes, "Got it", false, false);
            if (acknowledgement == null || !"android".equals(acknowledgement.packageName)) {
                throw new IllegalStateException("System fullscreen hint could not be acknowledged");
            }
            shell("input tap " + acknowledgement.bounds.centerX() + " " + acknowledgement.bounds.centerY());
            SystemClock.sleep(1000);
            nodes.clear();
            root = freshRoot();
            if (root != null) collect(root, nodes, 0);
        }
        StringBuilder xml = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><hierarchy>");
        for (Node node : nodes) xml.append("<node text=\"").append(escape(node.text)).append("\" content-desc=\"")
                .append(escape(node.description)).append("\" package=\"").append(escape(node.packageName))
                .append("\" resource-id=\"").append(escape(node.resourceId))
                .append("\" bounds=\"").append(node.bounds.flattenToString()).append("\" checked=\"")
                .append(node.checked).append("\" visible=\"").append(node.visible).append("\"/>");
        xml.append("</hierarchy>");
        write(label + ".xml", xml.toString().getBytes(StandardCharsets.UTF_8));
        return nodes;
    }

    private AccessibilityNodeInfo freshRoot() {
        automation.clearCache();
        return automation.getRootInActiveWindow();
    }

    private static void collect(AccessibilityNodeInfo source, List<Node> nodes, int depth) {
        if (depth > 60 || nodes.size() > 2500) return;
        Rect rect = new Rect();
        source.getBoundsInScreen(rect);
        nodes.add(new Node(string(source.getText()), string(source.getContentDescription()),
                string(source.getPackageName()), string(source.getViewIdResourceName()), rect,
                source.isEnabled() && source.isVisibleToUser(), source.isChecked()));
        for (int i = 0; i < source.getChildCount(); i++) {
            AccessibilityNodeInfo child = source.getChild(i);
            if (child != null) collect(child, nodes, depth + 1);
        }
    }

    private static Node match(List<Node> nodes, String label, boolean description, boolean substring) {
        for (Node node : nodes) {
            if (!node.visible || node.bounds.isEmpty()) continue;
            String text = description ? node.description : node.text;
            if (substring && text.contains(label)) return node;
            for (String line : text.split("\\n")) if (line.equals(label)) return node;
        }
        return null;
    }

    private static boolean contains(List<Node> nodes, String label, boolean description, boolean substring) {
        return match(nodes, label, description, substring) != null;
    }

    private static boolean containsApp(List<Node> nodes) {
        for (Node node : nodes) if (node.visible && APP.equals(node.packageName)) return true;
        return false;
    }

    private void capture(String name, String caption, boolean diagnostic, String... required) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10000;
        List<Node> nodes;
        String missing;
        do {
            nodes = snapshot(name);
            missing = null;
            for (String label : required) {
                if (!contains(nodes, label, false, false) && !contains(nodes, label, true, false)) missing = label;
            }
            if (missing == null) break;
            SystemClock.sleep(300);
        } while (SystemClock.uptimeMillis() < deadline);
        if (missing != null) throw new IllegalStateException("Wrong native scene for " + name + ": " + missing);
        // Let asynchronous optical textures and transitions finish; retain the raw screen PNG.
        SystemClock.sleep(4000);
        Bitmap bitmap = automation.takeScreenshot();
        if (bitmap == null) throw new IllegalStateException("Android screenshot unavailable");
        screenWidth = bitmap.getWidth();
        screenHeight = bitmap.getHeight();
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw new IllegalStateException("Screenshot encoding failed");
        bitmap.recycle();
        byte[] image = stream.toByteArray();
        write(name + ".png", image);
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(image);
        StringBuilder hex = new StringBuilder();
        for (byte value : digest) hex.append(String.format(java.util.Locale.ROOT, "%02x", value & 255));
        scenes.put(new JSONObject().put("file", name + ".png").put("caption", caption)
                .put("diagnostic", diagnostic).put("width", screenWidth).put("height", screenHeight).put("sha256", hex.toString()));
        System.out.println("Captured native scene " + name + ": " + screenWidth + "x" + screenHeight);
    }

    private void waitForLandscape() throws Exception { waitForOrientation(true); }
    private void waitForPortrait() throws Exception { waitForOrientation(false); }
    private void waitForOrientation(boolean landscape) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10000;
        do {
            updateScreenDimensions();
            if ((screenWidth > screenHeight) == landscape) { SystemClock.sleep(1500); return; }
            SystemClock.sleep(300);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new IllegalStateException("Device did not rotate");
    }

    private void updateScreenDimensions() {
        Bitmap bitmap = automation.takeScreenshot();
        if (bitmap == null) throw new IllegalStateException("Cannot inspect screen dimensions");
        screenWidth = bitmap.getWidth();
        screenHeight = bitmap.getHeight();
        bitmap.recycle();
    }

    private byte[] shell(String command) throws Exception {
        try (ParcelFileDescriptor.AutoCloseInputStream stream =
                     new ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command))) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return bytes.toByteArray();
        }
    }

    private void write(String name, byte[] bytes) throws Exception {
        try (FileOutputStream stream = new FileOutputStream(new File(output, name))) { stream.write(bytes); }
    }

    private static String string(CharSequence value) { return value == null ? "" : value.toString(); }
    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("\n", "&#10;").replace("\r", "&#13;");
    }

    private static final class Node {
        final String text;
        final String description;
        final String packageName;
        final String resourceId;
        final Rect bounds;
        final boolean visible;
        final boolean checked;
        Node(String text, String description, String packageName, String resourceId, Rect bounds, boolean visible, boolean checked) {
            this.text = text; this.description = description; this.packageName = packageName;
            this.resourceId = resourceId;
            this.bounds = bounds; this.visible = visible; this.checked = checked;
        }
    }
}
