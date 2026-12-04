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
    private static final String APP_SOURCE = "c2a11daf57df5773fa96cd60f148e0eb91f01dd5";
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
            waitFor("Marta Ruiz", false, 30000, true);
            SystemClock.sleep(6000);
            capture("01-personal-leisure", "Leisure card directly on the hub without a floor or reflection", false,
                    "Leisure", "Marta Ruiz", "View card full screen");
            tap("Leisure", false);
            capture("02-personal-card-menu", "Personal slot selection and QR image backup actions", false,
                    "Work", "Save my QR as an image", "Restore my card from a QR image");
            tap("Work", false);
            waitFor("Marta Ruiz Studio", false, 15000, true);
            capture("03-personal-work", "Independent Work card with brushed-metal artwork", false,
                    "Work", "Marta Ruiz Studio", "View card full screen");
            tap("Work", false);
            tap("Leisure", false);
            waitFor("Marta Ruiz", false, 15000, true);
            probes.put("personal_slots_select_independent_profiles", true);

            tap("Edit card", true);
            capture("04-editor-backgrounds", "Background editor with palette handles on the miniature card", false,
                    "Background", "Four corner colours", "Save");
            tap("Mosaic", false);
            tapWithScroll("None");
            tap("Background", false);
            tapWithScroll("Nacre");
            for (int i = 0; i < 3; i++) scrollSettings(false);
            tapWithScroll("Four corner colours");
            shell("cmd uimode night yes");
            waitFor("Four corner colours", false, 15000, false);
            capture("05-editor-spatial-colours-dark", "Dark-theme nacre editor with four corner handles on the card", false,
                    "Background", "Four corner colours", "Material tints", "Save");
            tap("Mosaic", false);
            tapWithScroll("Triangles");
            capture("06-editor-mosaic-material-dark", "Dark-theme mosaic previews over the selected nacre material", false,
                    "Mosaic", "Triangles", "Save");
            tap("Save", false);
            waitFor("View card full screen", true, 15000, false);
            probes.put("saved_appearance", readStoredAppearance());
            tap("Show QR", false);
            waitFor("Contact card QR code", true, 15000, false);
            capture("07-personal-qr", "Personal QR back on its authored material in dark mode", false,
                    "Back to card", "Contact card QR code");
            tap("Back to card", false);
            shell("settings put system user_rotation 1");
            waitForLandscape();
            assertLandscapeCard("personal_landscape_card", "Marta Ruiz", false, false);
            capture("08-personal-landscape", "Complete personal card centered beside the hub controls without reflection", false,
                    "Marta Ruiz", "View card full screen");
            tap("View card full screen", true);
            tap("Pause animation", true);
            assertChecked("Pause animation", "Viewer pause did not engage");
            assertLandscapeCard("personal_viewer_landscape_card", "Marta Ruiz", false, true);
            capture("09-viewer-landscape", "Centered personal card with balanced reflection space and separate motion controls", false,
                    "Marta Ruiz", "Show QR", "Close card viewer", "Card tilt joystick");
            tap("Close card viewer", true);
            shell("settings put system user_rotation 0");
            waitForPortrait();
            shell("cmd uimode night no");
            waitFor("Received contacts", true, 15000, false);
            captureLibraryScenes();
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
                    .put("sample_data", "Fictitious Leisure/Work profiles and seven received cards; example.com addresses")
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

    private void captureLibraryScenes() throws Exception {
        tap("Received contacts", true);
        waitFor("Open Iker Navarro card", true, 15000, false);
        goToPosition(1, 7);
        probeBackdrop("work", "Work", "#334D68");
        capture("10-library-coverflow-work", "Stained-glass card with category colour fading into a reflective floor", false,
                "Open Iker Navarro card", "Work", "Next card", "CoverFlow");
        goToPosition(3, 7);
        probeBackdrop("friends", "Friends", "#723F66");
        capture("11-library-coverflow-friends", "Swiping to Friends changes the colour above the black reflective floor", false,
                "Open Nerea Vidal card", "Friends", "3 of 7");
        int reached = swipeCoverFlow("Open Nerea Vidal card", 3, 7);
        probes.put("coverflow_native_swipe_advanced", reached > 3);
        goToPosition(3, 7);
        tapClickableLabel("Categories");
        tapClickableLabel("Friends");
        goToPosition(1, 2);
        capture("12-library-category-filter", "Category filter limits the visual library to the two Friends cards", false,
                "Open Nerea Vidal card", "Friends", "1 of 2");
        probes.put("category_filter_narrows_received_cards", true);
        tapClickableLabel("Friends");
        tapClickableLabel("All categories");
        goToPosition(3, 7);
        shell("settings put system user_rotation 1");
        waitForLandscape();
        assertLandscapeLibraryCard("library_landscape_card", "Open Nerea Vidal card");
        capture("13-library-coverflow-landscape", "Landscape Cover Flow keeps the card and reflection clear of the control rail", false,
                "Open Nerea Vidal card", "Friends", "3 of 7");
        tap("Open Nerea Vidal card", true);
        waitFor("Close card viewer", true, 10000, false);
        tap("Pause animation", true);
        assertChecked("Pause animation", "Received-card viewer pause did not engage");
        assertNoQr("received_viewer_landscape_no_qr");
        assertLandscapeCard("received_viewer_landscape_card", "Nerea Vidal", false, true);
        capture("14-received-viewer-landscape", "Received card in landscape: front, reflection and motion controls only", false,
                "Nerea Vidal", "Close card viewer", "Card tilt joystick");
        shell("settings put system user_rotation 0");
        waitForPortrait();
        assertChecked("Pause animation", "Received viewer pause did not survive rotation");
        assertNoQr("received_viewer_portrait_no_qr");
        capture("15-received-viewer-portrait", "Received-card viewer retains the front and paused state in portrait", false,
                "Nerea Vidal", "Close card viewer", "Card tilt joystick");
        tap("Close card viewer", true);
        tap("Category shelves", true);
        assertChecked("Category shelves", "Shelf mode did not engage");
        capture("16-library-shelves", "Category shelves with card reflections and category filtering", false,
                "Work", "Iker Navarro", "Categories", "Category shelves");
        tap("Organize library", true);
        tap("Work", false);
        capture("17-library-organizer", "Library organizer with category controls and accessible card ordering", false,
                "Organize library", "Work", "Iker Navarro", "Alba Serrano", "Move to…");
        tap("Back", true);
        tap("List", true);
        assertChecked("List", "List mode did not engage");
        capture("18-library-list", "Searchable received-card list with the shared category filter", false,
                "Iker Navarro", "Categories", "List");
    }

    private void goToPosition(int target, int total) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 15000;
        while (SystemClock.uptimeMillis() < deadline) {
            int position = libraryPosition(total);
            if (position == target) return;
            if (position > 0) tap(position > target ? "Previous card" : "Next card", true);
            else SystemClock.sleep(300);
        }
        throw new AssertionError("Library did not reach " + target + " of " + total);
    }

    private void assertNoQr(String probe) throws Exception {
        List<Node> nodes = snapshot(probe);
        if (contains(nodes, "Show QR", false, false) || contains(nodes, "Back to card", false, false)
                || contains(nodes, "Contact card QR code", true, false)
                || contains(nodes, "Save my QR as an image", false, false)) {
            throw new AssertionError("A received card exposes a personal QR action");
        }
        probes.put(probe, true);
    }

    private int swipeCoverFlow(String label, int from, int total) throws Exception {
        Node card = waitFor(label, true, 10000, false);
        if (card.bounds.width() < screenWidth / 2) {
            throw new IllegalStateException("Selected card accessibility bounds are stale or clipped");
        }
        float delta = card.bounds.width() * .32f;
        float start = card.bounds.centerX() + delta;
        float end = card.bounds.centerX() - delta;
        float y = card.bounds.centerY();
        probes.put("coverflow_native_swipe_method", "UiAutomation.injectInputEvent");
        probes.put("coverflow_native_swipe_touch", new JSONObject().put("start_x", start)
                .put("end_x", end).put("y", y).put("target_bounds", card.bounds.flattenToString()));
        long down = SystemClock.uptimeMillis();
        injectTouch(down, MotionEvent.ACTION_DOWN, start, y);
        try {
            for (int step = 1; step <= 24; step++) {
                SystemClock.sleep(25);
                injectTouch(down, MotionEvent.ACTION_MOVE, start + (end - start) * step / 24f, y);
            }
        } finally {
            injectTouch(down, MotionEvent.ACTION_UP, end, y);
        }
        long deadline = SystemClock.uptimeMillis() + 12000;
        int previous = -1;
        int stable = 0;
        int position = from;
        while (SystemClock.uptimeMillis() < deadline) {
            position = libraryPosition(total);
            stable = position == previous ? stable + 1 : 0;
            if (position > from && position <= total && stable >= 2) return position;
            previous = position;
            SystemClock.sleep(400);
        }
        probes.put("coverflow_native_swipe_last_position", position);
        throw new AssertionError("Native swipe did not advance from " + from + "; observed " + position);
    }

    private void injectTouch(long down, int action, float x, float y) {
        MotionEvent event = MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0);
        event.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        try {
            if (!automation.injectInputEvent(event, true)) {
                throw new IllegalStateException("Native touch injection was rejected");
            }
        } finally {
            event.recycle();
        }
    }

    private int libraryPosition(int total) throws Exception {
        Pattern counter = Pattern.compile("([0-9]+) of " + total);
        for (Node node : snapshot("library-position")) {
            if (!node.visible) continue;
            Matcher value = counter.matcher(node.text);
            if (value.matches()) return Integer.parseInt(value.group(1));
        }
        return -1;
    }

    private void setEditableText(String value) throws Exception {
        AccessibilityNodeInfo root = freshRoot();
        if (root == null || !replaceEditable(root, value, 0)) throw new IllegalStateException("No editable native field");
        SystemClock.sleep(1000);
    }

    private boolean replaceEditable(AccessibilityNodeInfo node, String value, int depth) {
        if (depth > 60) return false;
        if (node.isEditable() && node.isVisibleToUser()) {
            Bundle arguments = new Bundle();
            arguments.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
            if (node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments)) return true;
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && replaceEditable(child, value, depth + 1)) return true;
        }
        return false;
    }

    private void probeBackdrop(String key, String category, String hex) throws Exception {
        Node label = waitFor(category, false, 10000, false);
        SystemClock.sleep(700);
        Bitmap screen = automation.takeScreenshot();
        if (screen == null) throw new IllegalStateException("Cannot inspect category background");
        int x = 8;
        int y = label.bounds.centerY();
        int actual = screen.getPixel(x, y);
        int expected = android.graphics.Color.parseColor(hex);
        screen.recycle();
        int difference = Math.max(Math.abs(android.graphics.Color.red(actual) - android.graphics.Color.red(expected)),
                Math.max(Math.abs(android.graphics.Color.green(actual) - android.graphics.Color.green(expected)),
                        Math.abs(android.graphics.Color.blue(actual) - android.graphics.Color.blue(expected))));
        probes.put(key, new JSONObject().put("x", x).put("y", y).put("argb", actual)
                .put("expected_hex", hex).put("maximum_channel_difference", difference));
        if (difference > 8) throw new AssertionError("Carousel background did not follow " + category + ": " + difference);
    }

    private void assertLandscapeCard(String key, String label, boolean description, boolean reflected) throws Exception {
        updateScreenDimensions();
        List<Node> nodes = snapshot(key);
        Node card = inspectLandscapeCard(key, label, description, nodes);
        assertCardFraming(key, card, nodes, reflected);
    }

    private void assertLandscapeLibraryCard(String key, String label) throws Exception {
        updateScreenDimensions();
        List<Node> nodes = snapshot(key);
        Node card = inspectLandscapeCard(key, label, true, nodes);
        for (String action : new String[] {"Organize library", "Previous card", "Next card"}) {
            Node control = match(nodes, action, true, false);
            if (control == null || Rect.intersects(card.bounds, control.bounds)) {
                throw new AssertionError("Landscape card overlaps or hides " + action);
            }
        }
        if ((double) card.bounds.height() / screenHeight < .55) {
            throw new AssertionError("Landscape card unexpectedly small after reserving reflection space");
        }
        if (Math.abs((double) card.bounds.width() / card.bounds.height() - 85.6 / 53.98) > .006) {
            throw new AssertionError("The landscape library card changed its physical ratio");
        }
        assertCardFraming(key, card, nodes, true);
        probes.getJSONObject(key).put("side_controls_clear_of_card", true);
    }

    private void assertCardFraming(String key, Node card, List<Node> nodes, boolean reflected) throws Exception {
        Node stage = null;
        for (Node candidate : nodes) {
            if ("card-presentation-stage".equals(candidate.resourceId) && candidate.bounds.contains(card.bounds)) {
                stage = candidate;
                break;
            }
        }
        if (stage == null && !key.equals("library_landscape_card")) {
            throw new AssertionError("Cannot find the tagged card stage without the app header or controls");
        }
        if (stage == null) for (Node candidate : nodes) {
            if (!isLibraryContainer(candidate) || !candidate.bounds.contains(card.bounds)
                    || candidate.bounds.width() <= card.bounds.width() + 2
                    || candidate.bounds.height() < card.bounds.height()) continue;
            if (stage == null || area(candidate.bounds) < area(stage.bounds)) stage = candidate;
        }
        if (stage == null) throw new AssertionError("Cannot inspect the card's available stage");
        double stageHeightPerCard = reflected ? 1 + 2 * (.15 + .008) : 1;
        double expectedHeight = Math.min(stage.bounds.width() / (85.6 / 53.98),
                stage.bounds.height() / stageHeightPerCard);
        int top = card.bounds.top - stage.bounds.top;
        int bottom = stage.bounds.bottom - card.bounds.bottom;
        probes.getJSONObject(key).put("stage_bounds", stage.bounds.flattenToString())
                .put("expected_fitted_card_height", expectedHeight)
                .put("top_margin", top).put("bottom_margin", bottom)
                .put("reflection_space_reserved", reflected);
        if (Math.abs(top - bottom) > 3) {
            throw new AssertionError("Card is not centered in its stage: top=" + top + ", bottom=" + bottom);
        }
        if (Math.abs(card.bounds.height() - expectedHeight) > 4) {
            throw new AssertionError("Card does not use its available stage: expected " + expectedHeight
                    + "px, measured " + card.bounds.height() + "px");
        }
    }

    private boolean isLibraryContainer(Node node) {
        return node.visible && APP.equals(node.packageName) && node.text.isEmpty() && node.description.isEmpty()
                && node.bounds.left >= 0 && node.bounds.top >= 0
                && node.bounds.right <= screenWidth && node.bounds.bottom <= screenHeight && !node.bounds.isEmpty();
    }

    private static long area(Rect bounds) { return (long) bounds.width() * bounds.height(); }

    private Node inspectLandscapeCard(String key, String label, boolean description, List<Node> nodes) throws Exception {
        if (screenWidth <= screenHeight) throw new AssertionError("Expected a landscape native card");
        Node card = null;
        Node anchor = null;
        if (description) {
            for (Node candidate : nodes) {
                if (!candidate.visible || !candidate.description.contains(label) || candidate.bounds.isEmpty()) continue;
                double ratio = (double) candidate.bounds.width() / candidate.bounds.height();
                if (Math.abs(ratio - 85.6 / 53.98) > .06) continue;
                if (card == null || candidate.bounds.width() > card.bounds.width()) card = candidate;
            }
        } else {
            anchor = match(nodes, label, false, false);
            if (anchor == null || !APP.equals(anchor.packageName)) {
                throw new AssertionError("Cannot inspect the visible native card name: " + label);
            }
            for (Node candidate : nodes) {
                if (!isLibraryContainer(candidate) || !candidate.bounds.contains(anchor.bounds)
                        || area(candidate.bounds) >= (long) screenWidth * screenHeight) continue;
                double ratio = (double) candidate.bounds.width() / candidate.bounds.height();
                if (Math.abs(ratio - 85.6 / 53.98) > .006) continue;
                if (card == null || area(candidate.bounds) < area(card.bounds)) card = candidate;
            }
        }
        if (card == null) throw new AssertionError("Cannot inspect the full native card bounds: " + label);
        double heightFraction = (double) card.bounds.height() / screenHeight;
        JSONObject probe = new JSONObject().put("bounds", card.bounds.flattenToString())
                .put("screen_width", screenWidth).put("screen_height", screenHeight)
                .put("height_fraction", heightFraction).put("ratio", (double) card.bounds.width() / card.bounds.height());
        if (anchor != null) {
            probe.put("anchor_bounds", anchor.bounds.flattenToString()).put("anchor_text", anchor.text)
                    .put("measurement_method", "native_anonymous_card_parent_containing_name");
        }
        probes.put(key, probe);
        if (card.bounds.left < 0 || card.bounds.top < 0 || card.bounds.right > screenWidth || card.bounds.bottom > screenHeight) {
            throw new AssertionError("The native card extends outside the screen");
        }
        Node close = match(nodes, "Close card viewer", true, false);
        if (close != null && Rect.intersects(card.bounds, close.bounds)) throw new AssertionError("Viewer controls overlap the card");
        Node joystick = match(nodes, "Card tilt joystick", true, false);
        if (joystick != null && Rect.intersects(card.bounds, joystick.bounds)) throw new AssertionError("The joystick obscures the card");
        return card;
    }

    private JSONObject readStoredOrganization() throws Exception {
        try (FileInputStream input = new FileInputStream(new File(context.getFilesDir(), "datastore/library_organization.preferences_pb"))) {
            Class<?> mapClass = Class.forName("androidx.datastore.preferences.PreferencesProto$PreferenceMap");
            Object map = mapClass.getMethod("parseFrom", java.io.InputStream.class).invoke(null, input);
            Map<?, ?> values = (Map<?, ?>) mapClass.getMethod("getPreferencesMap").invoke(map);
            Object stored = values.get("library.organization");
            if (stored == null) throw new IllegalStateException("The native library lost its organization metadata");
            return new JSONObject((String) stored.getClass().getMethod("getString").invoke(stored));
        }
    }

    private void waitForOrganizationOrder(String category, long first, long second) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10000;
        do {
            JSONArray ids = readStoredOrganization().getJSONObject("cardOrder").getJSONArray(category);
            if (ids.length() >= 2 && ids.getLong(0) == first && ids.getLong(1) == second) {
                probes.put("organizer_reordered_cards", true);
                return;
            }
            SystemClock.sleep(250);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Native reorder controls did not persist the chosen order");
    }

    private void waitForOrganizationFavorite(long identity) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10000;
        do {
            JSONArray ids = readStoredOrganization().getJSONArray("favorites");
            for (int i = 0; i < ids.length(); i++) if (ids.getLong(i) == identity) {
                probes.put("organizer_saved_favorite", true);
                return;
            }
            SystemClock.sleep(250);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Native favorite control did not persist its change");
    }

    private void waitForOrganizationCategory(String identity, String name) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 10000;
        do {
            JSONArray categories = readStoredOrganization().getJSONArray("categories");
            for (int i = 0; i < categories.length(); i++) {
                JSONObject category = categories.getJSONObject(i);
                if (identity.equals(category.getString("id")) && name.equals(category.getString("name"))) {
                    probes.put("organizer_saved_category_name", true);
                    return;
                }
            }
            SystemClock.sleep(250);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Native category editor did not persist its change");
    }

    private void assertChecked(String label, String failure) throws Exception {
        if (!waitFor(label, true, 5000, false).checked) throw new AssertionError(failure);
    }

    private String readStoredAppearance() throws Exception {
        try (FileInputStream profile = new FileInputStream(new File(context.getFilesDir(), "datastore/profile.preferences_pb"))) {
            Class<?> mapClass = Class.forName("androidx.datastore.preferences.PreferencesProto$PreferenceMap");
            Object map = mapClass.getMethod("parseFrom", java.io.InputStream.class).invoke(null, profile);
            Map<?, ?> values = (Map<?, ?>) mapClass.getMethod("getPreferencesMap").invoke(map);
            Object stored = values.get("profile.card.appearance");
            if (stored == null) throw new IllegalStateException("The saved card lost its appearance");
            return (String) stored.getClass().getMethod("getString").invoke(stored);
        }
    }

    private JSONObject diagnoseMasks() throws Exception {
        JSONObject result = new JSONObject();
        try (FileInputStream profile = new FileInputStream(new File(context.getFilesDir(), "datastore/profile.preferences_pb"))) {
            Class<?> mapClass = Class.forName("androidx.datastore.preferences.PreferencesProto$PreferenceMap");
            Object map = mapClass.getMethod("parseFrom", java.io.InputStream.class).invoke(null, profile);
            Map<?, ?> values = (Map<?, ?>) mapClass.getMethod("getPreferencesMap").invoke(map);
            Object stored = values.get("profile.card.appearance");
            String appearance = (String) stored.getClass().getMethod("getString").invoke(stored);
            Class<?> codec = Class.forName("es.igarciadelamo.txoka.domain.profile.CardAppearanceCodec");
            Object decoded = codec.getMethod("decode", String.class).invoke(codec.getField("INSTANCE").get(null), appearance);
            result.put("stored_appearance", appearance).put("decoded_appearance", String.valueOf(decoded));
        }
        Class<?> mosaicClass = Class.forName("es.igarciadelamo.txoka.domain.profile.CardMosaic");
        Class<?> masksClass = Class.forName("es.igarciadelamo.txoka.ui.components.artwork.CardMosaicMasks");
        Object masks = masksClass.getField("INSTANCE").get(null);
        Method mask = masksClass.getMethod("mask", Context.class, mosaicClass, int.class, int.class);
        for (String name : new String[] {"TRIANGLES", "NATURE_FISH"}) {
            JSONObject entry = new JSONObject();
            result.put(name, entry);
            try {
                Object mosaic = mosaicClass.getField(name).get(null);
                int width = name.equals("NATURE_FISH") ? 954 : 256;
                int height = name.equals("NATURE_FISH") ? 600 : 161;
                long started = SystemClock.uptimeMillis();
                Bitmap bitmap = (Bitmap) mask.invoke(masks, context, mosaic, width, height);
                entry.put("present", bitmap != null).put("elapsed_ms", SystemClock.uptimeMillis() - started);
                if (bitmap != null) {
                    int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()];
                    bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
                    int transparent = 0, opaque = 0, partial = 0;
                    for (int pixel : pixels) {
                        int alpha = pixel >>> 24;
                        if (alpha == 0) transparent++;
                        else if (alpha == 255) opaque++;
                        else partial++;
                    }
                    entry.put("width", bitmap.getWidth()).put("height", bitmap.getHeight())
                            .put("bitmap_config", bitmap.getConfig().name())
                            .put("transparent_pixels", transparent).put("opaque_pixels", opaque).put("partial_pixels", partial);
                } else if (name.equals("NATURE_FISH")) {
                    // The production cache deliberately falls back on parse failure. Obtain its
                    // actual bundled-renderer exception without changing production code.
                    Class<?> rendererClass = Class.forName("es.igarciadelamo.txoka.ui.components.artwork.BundledSvgMask");
                    Object renderer = rendererClass.getField("INSTANCE").get(null);
                    Method render = null;
                    for (Method candidate : rendererClass.getDeclaredMethods()) {
                        Class<?>[] parameters = candidate.getParameterTypes();
                        if (candidate.getName().startsWith("render") && parameters.length == 3
                                && parameters[0] == String.class && parameters[1] == int.class && parameters[2] == int.class) {
                            render = candidate;
                            break;
                        }
                    }
                    if (render == null) throw new NoSuchMethodException("Bundled SVG renderer entrypoint");
                    render.setAccessible(true);
                    String source;
                    try (java.io.InputStream stream = context.getAssets().open("card-artwork/original/nature-fish.svg")) {
                        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                        byte[] buffer = new byte[8192];
                        int count;
                        while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
                        source = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
                    }
                    Bitmap direct = (Bitmap) render.invoke(renderer, source, width, height);
                    entry.put("direct_renderer_succeeded", direct != null);
                    if (direct != null) direct.recycle();
                }
            } catch (Throwable error) {
                Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ? error.getCause() : error;
                entry.put("error", cause.getClass().getName() + ": " + cause.getMessage());
                JSONArray stack = new JSONArray();
                for (int i = 0; i < Math.min(12, cause.getStackTrace().length); i++) stack.put(cause.getStackTrace()[i].toString());
                entry.put("stack", stack);
            }
        }
        JSONArray direct = new JSONArray();
        result.put("fish_direct_renderer", direct);
        String svg;
        try (java.io.InputStream input = context.getAssets().open("card-artwork/original/nature-fish.svg")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
            svg = new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
        for (int[] size : new int[][] {{192, 121}, {954, 600}}) {
            JSONObject item = new JSONObject().put("width", size[0]).put("height", size[1]);
            direct.put(item);
            long started = SystemClock.uptimeMillis();
            try {
                Class<?> rendererClass = Class.forName("es.igarciadelamo.txoka.ui.components.artwork.BundledSvgMask");
                Method render = rendererClass.getDeclaredMethod("render", String.class, int.class, int.class);
                render.setAccessible(true);
                Bitmap bitmap = (Bitmap) render.invoke(rendererClass.getField("INSTANCE").get(null), svg, size[0], size[1]);
                int[] pixels = new int[size[0] * size[1]];
                bitmap.getPixels(pixels, 0, size[0], 0, 0, size[0], size[1]);
                int transparent = 0, nonzero = 0;
                for (int pixel : pixels) {
                    if ((pixel >>> 24) == 0) transparent++; else nonzero++;
                }
                item.put("present", true).put("transparent_pixels", transparent).put("nonzero_alpha_pixels", nonzero);
                bitmap.recycle();
            } catch (Throwable error) {
                Throwable cause = error instanceof InvocationTargetException && error.getCause() != null ? error.getCause() : error;
                item.put("error", cause.getClass().getName() + ": " + cause.getMessage());
                JSONArray stack = new JSONArray();
                for (int i = 0; i < Math.min(12, cause.getStackTrace().length); i++) stack.put(cause.getStackTrace()[i].toString());
                item.put("stack", stack);
            }
            item.put("elapsed_ms", SystemClock.uptimeMillis() - started);
        }
        return result;
    }

    private void tap(String label, boolean description) throws Exception {
        Node node = waitFor(label, description, 15000, false);
        shell("input tap " + node.bounds.centerX() + " " + node.bounds.centerY());
        SystemClock.sleep(800);
    }

    private void tapClickableLabel(String label) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 15000;
        do {
            snapshot("clickable-" + label.replace(' ', '-'));
            AccessibilityNodeInfo root = freshRoot();
            AccessibilityNodeInfo button = root == null ? null : findClickableLabel(root, root, label, 0);
            if (button != null) {
                Rect bounds = nativeBounds(button);
                shell("input tap " + bounds.centerX() + " " + bounds.centerY());
                SystemClock.sleep(800);
                return;
            }
            SystemClock.sleep(300);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Clickable native control did not appear: " + label);
    }

    private static AccessibilityNodeInfo findClickableLabel(AccessibilityNodeInfo node,
            AccessibilityNodeInfo root, String label, int depth) {
        if (depth > 60 || !node.isEnabled() || !node.isVisibleToUser()) return null;
        if (label.equals(string(node.getText()))) {
            AccessibilityNodeInfo button = enabledClickableAncestor(node, root);
            if (button != null) return button;
        }
        for (int index = 0; index < node.getChildCount(); index++) {
            AccessibilityNodeInfo child = node.getChild(index);
            AccessibilityNodeInfo found = child == null ? null : findClickableLabel(child, root, label, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private void tapCardAction(String cardName, String action) throws Exception {
        long deadline = SystemClock.uptimeMillis() + 15000;
        do {
            snapshot("card-action-" + cardName.replace(' ', '-') + "-" + action.replace(' ', '-'));
            AccessibilityNodeInfo root = freshRoot();
            List<AccessibilityNodeInfo> path = new ArrayList<>();
            if (root != null && findCardNamePath(root, cardName, path, 0)) {
                AccessibilityNodeInfo anchor = path.get(path.size() - 1);
                for (int index = path.size() - 1; index >= 0; index--) {
                    AccessibilityNodeInfo row = path.get(index);
                    if (countCardHandles(row, null, 0) != 1 || countCardHandles(row, cardName, 0) != 1) continue;
                    AccessibilityNodeInfo target = findEnabledCardAction(row, action, 0);
                    if (target == null) continue;
                    AccessibilityNodeInfo button = enabledClickableAncestor(target, row);
                    if (button == null) continue;
                    Rect rowBounds = nativeBounds(row);
                    Rect targetBounds = nativeBounds(target);
                    Rect buttonBounds = nativeBounds(button);
                    JSONArray actions = probes.optJSONArray("organizer_card_actions");
                    if (actions == null) {
                        actions = new JSONArray();
                        probes.put("organizer_card_actions", actions);
                    }
                    actions.put(new JSONObject().put("card_name", cardName).put("action", action)
                            .put("row_bounds", rowBounds.flattenToString())
                            .put("anchor_bounds", nativeBounds(anchor).flattenToString())
                            .put("action_bounds", targetBounds.flattenToString())
                            .put("button_bounds", buttonBounds.flattenToString())
                            .put("button_bounds_tolerance_px", 2)
                            .put("enabled_ancestors_verified", true).put("method", "scoped_native_accessibility_row"));
                    Rect touchBounds = new Rect(rowBounds);
                    touchBounds.inset(-2, -2);
                    if (targetBounds.isEmpty() || !rowBounds.contains(targetBounds) || !touchBounds.contains(buttonBounds)) {
                        throw new AssertionError("The named card action is outside its native row");
                    }
                    shell("input tap " + targetBounds.centerX() + " " + targetBounds.centerY());
                    SystemClock.sleep(800);
                    return;
                }
            }
            SystemClock.sleep(400);
        } while (SystemClock.uptimeMillis() < deadline);
        throw new AssertionError("Enabled native action not found in the named card row: " + cardName + " / " + action);
    }

    private static boolean findCardNamePath(AccessibilityNodeInfo node, String cardName,
            List<AccessibilityNodeInfo> path, int depth) {
        if (depth > 60 || !node.isVisibleToUser() || !node.isEnabled() || !APP.equals(string(node.getPackageName()))) return false;
        path.add(node);
        if (cardName.equals(string(node.getText()))) return true;
        for (int index = 0; index < node.getChildCount(); index++) {
            AccessibilityNodeInfo child = node.getChild(index);
            if (child != null && findCardNamePath(child, cardName, path, depth + 1)) return true;
        }
        path.remove(path.size() - 1);
        return false;
    }

    private static int countCardHandles(AccessibilityNodeInfo node, String cardName, int depth) {
        if (depth > 60 || !node.isVisibleToUser() || !APP.equals(string(node.getPackageName()))) return 0;
        String description = string(node.getContentDescription());
        int count = cardName == null ? (description.startsWith("Reorder ") ? 1 : 0)
                : (description.equals("Reorder " + cardName) ? 1 : 0);
        for (int index = 0; index < node.getChildCount(); index++) {
            AccessibilityNodeInfo child = node.getChild(index);
            if (child != null) count += countCardHandles(child, cardName, depth + 1);
        }
        return count;
    }

    private static AccessibilityNodeInfo findEnabledCardAction(AccessibilityNodeInfo node, String action, int depth) {
        if (depth > 60 || !node.isVisibleToUser() || !node.isEnabled() || !APP.equals(string(node.getPackageName()))) return null;
        if (action.equals(string(node.getContentDescription()))) return node;
        for (int index = 0; index < node.getChildCount(); index++) {
            AccessibilityNodeInfo child = node.getChild(index);
            if (child == null) continue;
            AccessibilityNodeInfo found = findEnabledCardAction(child, action, depth + 1);
            if (found != null) return found;
        }
        return null;
    }

    private static AccessibilityNodeInfo enabledClickableAncestor(AccessibilityNodeInfo target, AccessibilityNodeInfo row) {
        AccessibilityNodeInfo node = target;
        for (int depth = 0; node != null && depth <= 60; depth++, node = node.getParent()) {
            if (!node.isVisibleToUser() || !node.isEnabled() || !APP.equals(string(node.getPackageName()))) return null;
            if (node.isClickable()) return node;
            if (node.equals(row)) return null;
        }
        return null;
    }

    private static Rect nativeBounds(AccessibilityNodeInfo node) {
        Rect bounds = new Rect();
        node.getBoundsInScreen(bounds);
        return bounds;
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
        // Let asynchronous optical textures and the flip finish; retain the raw screen PNG.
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
