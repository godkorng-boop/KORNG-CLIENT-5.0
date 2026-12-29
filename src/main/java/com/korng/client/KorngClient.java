package com.korng.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.class_11909;
import net.minecraft.class_1304;
import net.minecraft.class_2561;
import net.minecraft.class_2960;
import net.minecraft.class_304;
import net.minecraft.class_310;
import net.minecraft.class_332;
import net.minecraft.class_3675;
import net.minecraft.class_437;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Properties;

public final class KorngClient implements ClientModInitializer {
    private static final class_310 MC = class_310.method_1551();
    private static final Deque<Long> LEFT_CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("korng-client");
    private static int activeProfile = 1;
    private static final Deque<Integer> FPS_SAMPLES = new ArrayDeque<>();
    private static final Deque<Integer> PING_SAMPLES = new ArrayDeque<>();
    private static int sampleTicks;
    private static boolean showDirection = true;
    private static boolean showPotionEffects = true;
    private static boolean showFpsGraph = true;
    private static boolean showPingGraph = true;

    private static class_304 toggleHudKey;
    private static class_304 settingsKey;
    private static boolean hudEnabled = true;
    private static boolean previousLeft;
    private static boolean previousRight;
    private static int hudX = 8;
    private static int hudY = 8;
    private static boolean showFps = true;
    private static boolean showCps = true;
    private static boolean showPing = true;
    private static boolean showCoords = true;
    private static boolean showArmor = true;
    private static boolean showKeys = true;
    private static boolean showSprint = true;
    private static boolean showHeldItem = true;
    private static boolean showCustomCrosshair = true;
    private static int crosshairColorIndex = 0;
    private static int crosshairSize = 4;
    private static final int[] CROSSHAIR_COLORS = {0xFFFFD34E, 0xFF55E6A5, 0xFF66BFFF, 0xFFFF66B8, 0xFFFFFFFF};

    @Override
    public void onInitializeClient() {
        loadConfig();
        class_304.class_11900 category = class_304.class_11900.method_74698(
                class_2960.method_60655("korngclient", "main"));
        toggleHudKey = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.korngclient.toggle_hud", class_3675.class_307.field_1668,
                GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        settingsKey = KeyBindingHelper.registerKeyBinding(new class_304(
                "key.korngclient.settings", class_3675.class_307.field_1668,
                GLFW.GLFW_KEY_RIGHT_CONTROL, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleHudKey.method_1436()) {
                hudEnabled = !hudEnabled;
                saveConfig();
            }
            while (settingsKey.method_1436()) client.method_1507(new KorngSettingsScreen());

            if (client.field_1724 == null || client.field_1687 == null || client.method_22683() == null) {
                previousLeft = false;
                previousRight = false;
                return;
            }
            long window = client.method_22683().method_4490();
            boolean left = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            boolean right = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
            long now = System.currentTimeMillis();
            if (left && !previousLeft) LEFT_CLICKS.addLast(now);
            if (right && !previousRight) RIGHT_CLICKS.addLast(now);
            previousLeft = left;
            previousRight = right;
            trimClicks(now);
            if (++sampleTicks >= 10) {
                sampleTicks = 0;
                pushSample(FPS_SAMPLES, MC.method_47599());
                pushSample(PING_SAMPLES, currentPing());
            }
        });

        HudElementRegistry.addLast(class_2960.method_60655("korngclient", "pvp_hud"),
                (graphics, deltaTracker) -> {
                    renderHud(graphics, false);
                    renderCustomCrosshair(graphics);
                });
    }

    private static void trimClicks(long now) {
        while (!LEFT_CLICKS.isEmpty() && now - LEFT_CLICKS.peekFirst() > 1000) LEFT_CLICKS.removeFirst();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000) RIGHT_CLICKS.removeFirst();
    }

    private static int hudHeight() {
        int rows = 1 + (showFps ? 1 : 0) + (showCps ? 1 : 0) + (showPing ? 1 : 0)
                + (showCoords ? 1 : 0) + (showArmor ? 1 : 0) + (showKeys ? 1 : 0)
                + (showSprint ? 1 : 0) + (showHeldItem ? 1 : 0) + (showDirection ? 1 : 0)
                + (showPotionEffects ? 1 : 0);
        return rows * 14 + (showFpsGraph ? 30 : 0) + (showPingGraph ? 30 : 0) + 8;
    }

    private static void pushSample(Deque<Integer> samples, int value) {
        if (samples.size() >= 32) samples.removeFirst();
        samples.addLast(Math.max(0, value));
    }

    private static int currentPing() {
        if (MC.field_1724 == null || MC.method_1562() == null) return 0;
        var entry = MC.method_1562().method_2871(MC.field_1724.method_5667());
        return entry == null ? 0 : Math.max(0, entry.method_2959());
    }

    private static void renderGraph(class_332 graphics, String label, Deque<Integer> samples,
                                    int x, int y, int width, int height, int ceiling) {
        draw(graphics, label, x, y, 0xFF9AA7BD);
        int baseY = y + 24;
        graphics.method_25294(x, baseY, x + width, baseY + 1, 0x55FFFFFF);
        int i = 0;
        for (int value : samples) {
            int barHeight = Math.max(2, Math.min(height, value * height / Math.max(1, ceiling)));
            int bx = x + i * 5;
            graphics.method_25294(bx, baseY - barHeight, bx + 3, baseY, 0xFFFFC94A);
            i++;
        }
    }

    private static void renderHud(class_332 graphics, boolean editorPreview) {
        if ((!editorPreview && (!hudEnabled || MC.field_1724 == null || MC.field_1687 == null || MC.field_1690.field_1842))) return;
        int width = 190;
        int height = hudHeight();
        int x = hudX;
        int y = hudY;
        // KORNG 5.0: dark glass panel with a gold signature rail.
        graphics.method_25294(x - 2, y - 2, x + width + 2, y + height + 2, 0x66000000);
        graphics.method_25294(x, y, x + width, y + height, 0xE80B0D12);
        graphics.method_25294(x, y, x + 3, y + height, 0xFFFFC94A);
        graphics.method_25294(x + 3, y, x + width, y + 1, 0x55FFFFFF);
        graphics.method_25294(x + 3, y + 21, x + width - 5, y + 22, 0x55FFC94A);

        int tx = x + 10;
        int ty = y + 5;
        draw(graphics, "KORNG CLIENT  /  5.0", tx, ty, 0xFFFFC94A);
        ty += 18;

        if (showFps) {
            draw(graphics, "FPS", tx, ty, 0xFF9AA7BD);
            drawRight(graphics, Integer.toString(MC.method_47599()), x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showCps) {
            draw(graphics, "CPS  L / R", tx, ty, 0xFF9AA7BD);
            drawRight(graphics, LEFT_CLICKS.size() + " / " + RIGHT_CLICKS.size(), x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showPing) {
            draw(graphics, "PING", tx, ty, 0xFF9AA7BD);
            int ping = currentPing();
            drawRight(graphics, MC.field_1724 == null ? "--" : ping + " ms", x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showCoords) {
            draw(graphics, "XYZ", tx, ty, 0xFF9AA7BD);
            String coords = MC.field_1724 == null ? "-- -- --" : MC.field_1724.method_24515().method_10263() + " "
                    + MC.field_1724.method_24515().method_10264() + " " + MC.field_1724.method_24515().method_10260();
            drawRight(graphics, coords, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showArmor) {
            draw(graphics, "ARMOR", tx, ty, 0xFF9AA7BD);
            int armor = 0;
            int lowestDurability = 100;
            if (MC.field_1724 != null) {
                for (class_1304 slot : new class_1304[]{class_1304.field_6169, class_1304.field_6174,
                        class_1304.field_6172, class_1304.field_6166}) {
                    var armorStack = MC.field_1724.method_6118(slot);
                    if (!armorStack.method_7960()) {
                        armor++;
                        if (armorStack.method_7936() > 0) {
                            int remaining = 100 * (armorStack.method_7936() - armorStack.method_7919()) / armorStack.method_7936();
                            lowestDurability = Math.min(lowestDurability, remaining);
                        }
                    }
                }
            }
            String armorText = MC.field_1724 == null ? "-- / 4" : armor + " / 4" + (armor > 0 ? "  " + lowestDurability + "%" : "");
            drawRight(graphics, armorText, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showKeys) {
            draw(graphics, "KEYS", tx, ty, 0xFF9AA7BD);
            String keys = (MC.field_1690.field_1894.method_1434() ? "W" : "·") + " "
                    + (MC.field_1690.field_1913.method_1434() ? "A" : "·") + " "
                    + (MC.field_1690.field_1881.method_1434() ? "S" : "·") + " "
                    + (MC.field_1690.field_1849.method_1434() ? "D" : "·");
            drawRight(graphics, keys, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showSprint) {
            draw(graphics, "SPRINT", tx, ty, 0xFF9AA7BD);
            boolean sprinting = MC.field_1724 != null && MC.field_1724.method_5624();
            drawRight(graphics, MC.field_1724 == null ? "--" : sprinting ? "ON" : "OFF", x + width - 9, ty,
                    sprinting ? 0xFF55E6A5 : 0xFFFF7777);
            ty += 14;
        }
        if (showHeldItem) {
            draw(graphics, "HELD ITEM", tx, ty, 0xFF9AA7BD);
            String held = "Empty";
            if (MC.field_1724 != null) {
                var stack = MC.field_1724.method_6047();
                if (!stack.method_7960()) {
                    held = stack.method_7964().getString();
                    if (stack.method_7963()) {
                        int remaining = Math.max(0, 100 * (stack.method_7936() - stack.method_7919()) / stack.method_7936());
                        held += " " + remaining + "%";
                    }
                }
            }
            if (held.length() > 20) held = held.substring(0, 19) + "…";
            drawRight(graphics, held, x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showDirection) {
            draw(graphics, "DIRECTION", tx, ty, 0xFF9AA7BD);
            String direction = "--";
            if (MC.field_1724 != null) {
                float yaw = MC.field_1724.method_36454();
                String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
                direction = dirs[Math.floorMod(Math.round(yaw / 45.0f), 8)];
            }
            drawRight(graphics, direction, x + width - 9, ty, 0xFFFFC94A);
            ty += 14;
        }
        if (showPotionEffects) {
            draw(graphics, "POTION EFFECTS", tx, ty, 0xFF9AA7BD);
            int effects = MC.field_1724 == null ? 0 : MC.field_1724.method_6026().size();
            drawRight(graphics, MC.field_1724 == null ? "--" : Integer.toString(effects), x + width - 9, ty, 0xFFFFFFFF);
            ty += 14;
        }
        if (showFpsGraph) {
            renderGraph(graphics, "FPS HISTORY", FPS_SAMPLES, tx, ty, width - 20, 18, 240);
            ty += 30;
        }
        if (showPingGraph) {
            renderGraph(graphics, "PING HISTORY", PING_SAMPLES, tx, ty, width - 20, 18, 250);
        }
    }

    private static void renderCustomCrosshair(class_332 graphics) {
        if (!showCustomCrosshair || !hudEnabled || MC.field_1724 == null || MC.field_1690.field_1842
                || MC.field_1690.method_31044().method_31034() == false) return;
        int cx = MC.method_22683().method_4486() / 2;
        int cy = MC.method_22683().method_4502() / 2;
        int color = CROSSHAIR_COLORS[Math.floorMod(crosshairColorIndex, CROSSHAIR_COLORS.length)];
        int arm = Math.max(2, Math.min(8, crosshairSize));
        int inner = 2;
        // Four-part crosshair with a dark outline for visibility.
        graphics.method_25294(cx - 1, cy - arm - 1, cx + 2, cy - inner + 1, 0xCC101420);
        graphics.method_25294(cx - 1, cy + inner - 1, cx + 2, cy + arm + 1, 0xCC101420);
        graphics.method_25294(cx - arm - 1, cy - 1, cx - inner + 1, cy + 2, 0xCC101420);
        graphics.method_25294(cx + inner - 1, cy - 1, cx + arm + 1, cy + 2, 0xCC101420);
        graphics.method_25294(cx, cy - arm, cx + 1, cy - inner, color);
        graphics.method_25294(cx, cy + inner, cx + 1, cy + arm, color);
        graphics.method_25294(cx - arm, cy, cx - inner, cy + 1, color);
        graphics.method_25294(cx + inner, cy, cx + arm, cy + 1, color);
    }

    private static void draw(class_332 graphics, String text, int x, int y, int color) {
        graphics.method_51433(MC.field_1772, text, x, y, color, true);
    }

    private static void drawRight(class_332 graphics, String text, int right, int y, int color) {
        graphics.method_51433(MC.field_1772, text, right - MC.field_1772.method_1727(text), y, color, true);
    }

    private static void loadConfig() {
        Path configFile = configFile();
        Path legacyConfig = FabricLoader.getInstance().getConfigDir().resolve("korng-client.properties");
        if (!Files.exists(configFile) && !Files.exists(legacyConfig)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(Files.exists(configFile) ? configFile : legacyConfig)) {
            p.load(in);
            hudEnabled = Boolean.parseBoolean(p.getProperty("hud.enabled", "true"));
            hudX = Integer.parseInt(p.getProperty("hud.x", "8"));
            hudY = Integer.parseInt(p.getProperty("hud.y", "8"));
            showFps = Boolean.parseBoolean(p.getProperty("feature.fps", "true"));
            showCps = Boolean.parseBoolean(p.getProperty("feature.cps", "true"));
            showPing = Boolean.parseBoolean(p.getProperty("feature.ping", "true"));
            showCoords = Boolean.parseBoolean(p.getProperty("feature.coords", "true"));
            showArmor = Boolean.parseBoolean(p.getProperty("feature.armor", "true"));
            showKeys = Boolean.parseBoolean(p.getProperty("feature.keys", "true"));
            showSprint = Boolean.parseBoolean(p.getProperty("feature.sprint", "true"));
            showHeldItem = Boolean.parseBoolean(p.getProperty("feature.held_item", "true"));
            showCustomCrosshair = Boolean.parseBoolean(p.getProperty("feature.crosshair", "true"));
            crosshairColorIndex = Integer.parseInt(p.getProperty("crosshair.color", "0"));
            crosshairSize = Integer.parseInt(p.getProperty("crosshair.size", "4"));
            showDirection = Boolean.parseBoolean(p.getProperty("feature.direction", "true"));
            showPotionEffects = Boolean.parseBoolean(p.getProperty("feature.potions", "true"));
            showFpsGraph = Boolean.parseBoolean(p.getProperty("feature.fps_graph", "true"));
            showPingGraph = Boolean.parseBoolean(p.getProperty("feature.ping_graph", "true"));
        } catch (IOException | NumberFormatException ignored) {
            System.err.println("[KORNG CLIENT] Could not read config; using defaults.");
        }
    }

    private static void saveConfig() {
        Properties p = new Properties();
        p.setProperty("hud.enabled", Boolean.toString(hudEnabled));
        p.setProperty("hud.x", Integer.toString(hudX));
        p.setProperty("hud.y", Integer.toString(hudY));
        p.setProperty("feature.fps", Boolean.toString(showFps));
        p.setProperty("feature.cps", Boolean.toString(showCps));
        p.setProperty("feature.ping", Boolean.toString(showPing));
        p.setProperty("feature.coords", Boolean.toString(showCoords));
        p.setProperty("feature.armor", Boolean.toString(showArmor));
        p.setProperty("feature.keys", Boolean.toString(showKeys));
        p.setProperty("feature.sprint", Boolean.toString(showSprint));
        p.setProperty("feature.held_item", Boolean.toString(showHeldItem));
        p.setProperty("feature.crosshair", Boolean.toString(showCustomCrosshair));
        p.setProperty("crosshair.color", Integer.toString(crosshairColorIndex));
        p.setProperty("crosshair.size", Integer.toString(crosshairSize));
        p.setProperty("feature.direction", Boolean.toString(showDirection));
        p.setProperty("feature.potions", Boolean.toString(showPotionEffects));
        p.setProperty("feature.fps_graph", Boolean.toString(showFpsGraph));
        p.setProperty("feature.ping_graph", Boolean.toString(showPingGraph));
        try {
            Files.createDirectories(CONFIG_DIR);
            try (OutputStream out = Files.newOutputStream(configFile())) {
                p.store(out, "KORNG CLIENT settings");
            }
        } catch (IOException e) {
            System.err.println("[KORNG CLIENT] Could not save config: " + e.getMessage());
        }
    }

    private static Path configFile() {
        return CONFIG_DIR.resolve("profile-" + activeProfile + ".properties");
    }

    private static final class KorngSettingsScreen extends class_437 {
        private boolean dragging;
        private double dragOffsetX;
        private double dragOffsetY;

        private KorngSettingsScreen() {
            super(class_2561.method_43470("KORNG CLIENT Settings"));
        }

        @Override
        protected void method_25426() {
            int buttonWidth = 150;
            int gap = 8;
            int left = (field_22789 - (buttonWidth * 2 + gap)) / 2;
            int top = 82;
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("FPS", showFps), b -> toggle(0))
                    .method_46434(left, top, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("CPS", showCps), b -> toggle(1))
                    .method_46434(left + buttonWidth + gap, top, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("PING", showPing), b -> toggle(2))
                    .method_46434(left, top + 24, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("COORDINATES", showCoords), b -> toggle(3))
                    .method_46434(left + buttonWidth + gap, top + 24, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("ARMOR", showArmor), b -> toggle(4))
                    .method_46434(left, top + 48, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("KEYSTROKES", showKeys), b -> toggle(5))
                    .method_46434(left + buttonWidth + gap, top + 48, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("SPRINT", showSprint), b -> toggle(6))
                    .method_46434(left, top + 72, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("HELD ITEM", showHeldItem), b -> toggle(7))
                    .method_46434(left + buttonWidth + gap, top + 72, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("CROSSHAIR", showCustomCrosshair), b -> toggle(8))
                    .method_46434(left, top + 96, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(
                    class_2561.method_43470(hudEnabled ? "HUD: ON" : "HUD: OFF"), b -> {
                        hudEnabled = !hudEnabled;
                        b.method_25355(class_2561.method_43470(hudEnabled ? "HUD: ON" : "HUD: OFF"));
                        saveConfig();
                    }).method_46434(left + buttonWidth + gap, top + 96, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(
                    class_2561.method_43470("CROSSHAIR COLOR: " + colorName()), b -> {
                        crosshairColorIndex = (crosshairColorIndex + 1) % CROSSHAIR_COLORS.length;
                        b.method_25355(class_2561.method_43470("CROSSHAIR COLOR: " + colorName()));
                        saveConfig();
                    }).method_46434(left, top + 120, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(
                    class_2561.method_43470("CROSSHAIR SIZE: " + crosshairSize), b -> {
                        crosshairSize = crosshairSize >= 8 ? 2 : crosshairSize + 1;
                        b.method_25355(class_2561.method_43470("CROSSHAIR SIZE: " + crosshairSize));
                        saveConfig();
                    }).method_46434(left + buttonWidth + gap, top + 120, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("DIRECTION", showDirection), b -> toggle(9))
                    .method_46434(left, top + 144, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("POTION EFFECTS", showPotionEffects), b -> toggle(10))
                    .method_46434(left + buttonWidth + gap, top + 144, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("FPS GRAPH", showFpsGraph), b -> toggle(11))
                    .method_46434(left, top + 168, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(featureLabel("PING GRAPH", showPingGraph), b -> toggle(12))
                    .method_46434(left + buttonWidth + gap, top + 168, buttonWidth, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(class_2561.method_43470("PROFILE: " + activeProfile + "  /  SWITCH"), b -> {
                saveConfig();
                activeProfile = activeProfile >= 3 ? 1 : activeProfile + 1;
                loadConfig();
                b.method_25355(class_2561.method_43470("PROFILE: " + activeProfile + "  /  SWITCH"));
                method_37067();
                method_25426();
            }).method_46434(left, top + 192, buttonWidth * 2 + gap, 20).method_46431());
            method_37063(net.minecraft.class_4185.method_46430(class_2561.method_43470("DONE  /  SAVE & CLOSE"), b -> method_25419())
                    .method_46434((field_22789 - 150) / 2, field_22790 - 34, 150, 20).method_46431());
        }

        private String colorName() {
            return new String[]{"GOLD", "GREEN", "BLUE", "PINK", "WHITE"}[
                    Math.floorMod(crosshairColorIndex, CROSSHAIR_COLORS.length)];
        }

        private class_2561 featureLabel(String name, boolean enabled) {
            return class_2561.method_43470(name + ": " + (enabled ? "ON" : "OFF"));
        }

        private void toggle(int feature) {
            switch (feature) {
                case 0 -> showFps = !showFps;
                case 1 -> showCps = !showCps;
                case 2 -> showPing = !showPing;
                case 3 -> showCoords = !showCoords;
                case 4 -> showArmor = !showArmor;
                case 5 -> showKeys = !showKeys;
                case 6 -> showSprint = !showSprint;
                case 7 -> showHeldItem = !showHeldItem;
                case 8 -> showCustomCrosshair = !showCustomCrosshair;
                case 9 -> showDirection = !showDirection;
                case 10 -> showPotionEffects = !showPotionEffects;
                case 11 -> showFpsGraph = !showFpsGraph;
                case 12 -> showPingGraph = !showPingGraph;
            }
            saveConfig();
            method_37067();
            method_25426();
        }

        @Override
        public void method_25394(class_332 graphics, int mouseX, int mouseY, float delta) {
            method_25420(graphics, mouseX, mouseY, delta);
            graphics.method_25294(0, 0, field_22789, 58, 0xF0080A0F);
            graphics.method_25294(0, 57, field_22789, 59, 0xFFFFC94A);
            graphics.method_25300(field_22793, "KORNG CLIENT 5.0", field_22789 / 2, 12, 0xFFFFC94A);
            graphics.method_25300(field_22793, "KORNG ORIGINAL  /  BLACK + GOLD", field_22789 / 2, 27, 0xFFE1E7F0);
            graphics.method_25300(field_22793, "BLACK + GOLD  /  Drag the HUD panel to move it.", field_22789 / 2, 43, 0xFF9AA7BD);
            graphics.method_25294((field_22789 - 330) / 2, 70, (field_22789 + 330) / 2, field_22790 - 48, 0x990B0D12);
            graphics.method_25294((field_22789 - 330) / 2, 70, (field_22789 - 330) / 2 + 2, field_22790 - 48, 0xFFFFC94A);
            renderHud(graphics, true);
            graphics.method_25303(field_22793, "MODULES  /  HUD POSITION  /  AUTO-SAVE", (field_22789 - 270) / 2, field_22790 - 38, 0xFFFFC94A);
            super.method_25394(graphics, mouseX, mouseY, delta);
        }

                @Override
public boolean method_25402(class_11909 event, boolean doubleClick) {
    double mouseX = event.comp_4798();
    double mouseY = event.comp_4799();
    int button = event.method_74245();

    if (button == 0 && mouseX >= hudX && mouseX <= hudX + 190
            && mouseY >= hudY && mouseY <= hudY + hudHeight()) {
        dragging = true;
        dragOffsetX = mouseX - hudX;
        dragOffsetY = mouseY - hudY;
        return true;
    }

    return super.method_25402(event, doubleClick);
}

@Override
public boolean method_25403(class_11909 event, double dragX, double dragY) {
    double mouseX = event.comp_4798();
    double mouseY = event.comp_4799();

    if (dragging && event.method_74245() == 0) {
        hudX = Math.max(0, Math.min(field_22789 - 190, (int) (mouseX - dragOffsetX)));
        hudY = Math.max(48, Math.min(field_22790 - hudHeight() - 160, (int) (mouseY - dragOffsetY)));
        return true;
    }

    return super.method_25403(event, dragX, dragY);
}

@Override
public boolean method_25406(class_11909 event) {
    if (event.method_74245() == 0 && dragging) {
        dragging = false;
        saveConfig();
        return true;
    }

    return super.method_25406(event);
}
    }
}
