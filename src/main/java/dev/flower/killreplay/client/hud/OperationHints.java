package dev.flower.killreplay.client.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/**
 * 通用左下角操作提示（单文件跨模组防冲突版）。
 * 接入时只需修改顶部 package 与 MOD_ID；即使多个独立模组同时拷入本类，也会自动共用同一个队列、同一个 F6 按键与同一份位置配置。
 */
public final class OperationHints {
    public static final String MOD_ID = dev.flower.killreplay.KillReplay.ID;

    private static final String BUS_KEY = "dev.flower.operation_hints.bus.v1";
    private static final int DEFAULT_LEFT_PX = 10;
    private static final int TOP_MARGIN_PX = 10;
    private static final int DEFAULT_BOTTOM_PX = 30;
    private static final int LINE_STEP_PX = 22;
    private static final int KEY_HEIGHT_PX = 18;

    private OperationHints() { }

    /** 常用快捷提交：默认点亮、白色文字、普通组优先级 0。 */
    public static void submit(String action, int order, Component label, KeyMapping... keys) {
        submit(action, 0, order, label, true, 0xFFFFFFFF, keys);
    }

    /** 完整提交（传入 KeyMapping）：支持分组优先级、可用点亮态与自定义文字颜色。 */
    public static void submit(String action, int priority, int order, Component label,
                              boolean ready, int color, KeyMapping... keys) {
        submit(action, priority, order,
                Arrays.stream(keys).map(KeyMapping::saveString).toList(),
                label, ready, color);
    }

    /** 完整提交（传入原始键名，如 "key.mouse.right" 或 "key.keyboard.r"）。 */
    public static void submit(String action, int priority, int order, List<String> keys,
                              Component label, boolean ready, int color) {
        if (keys.isEmpty()) return;
        Object[] incoming = new Object[] {
            action, priority, order, List.copyOf(keys), label, ready, color
        };
        sharedRows().merge(action, incoming, (oldRow, nextRow) -> {
            int oldPriority = (Integer) oldRow[1];
            int nextPriority = (Integer) nextRow[1];
            boolean oldReady = (Boolean) oldRow[5];
            boolean nextReady = (Boolean) nextRow[5];
            return nextPriority > oldPriority
                    || (nextPriority == oldPriority && nextReady && !oldReady)
                    ? nextRow : oldRow;
        });
    }

    @SuppressWarnings("unchecked")
    static ConcurrentMap<String, Object> sharedBus() {
        Properties props = System.getProperties();
        synchronized (props) {
            Object existing = props.get(BUS_KEY);
            if (existing instanceof ConcurrentMap<?, ?> map) {
                return (ConcurrentMap<String, Object>) map;
            }
            var created = new ConcurrentHashMap<String, Object>();
            created.put("rows", new ConcurrentHashMap<String, Object[]>());
            props.put(BUS_KEY, created);
            return created;
        }
    }

    @SuppressWarnings("unchecked")
    static ConcurrentMap<String, Object[]> sharedRows() {
        return (ConcurrentMap<String, Object[]>) sharedBus().computeIfAbsent(
                "rows", ignored -> new ConcurrentHashMap<String, Object[]>());
    }

    public static final class Client {
        static final String ACTION = "key." + MOD_ID + ".operation_hints";
        static final String CATEGORY = "key.categories." + MOD_ID + ".operation_hints";
        static final KeyMapping KEY = new KeyMapping(ACTION, GLFW.GLFW_KEY_F6, CATEGORY);

        private static final long HOLD_NS = 300_000_000L;
        private static final Comparator<Row> GROUP = Comparator.comparingInt(Row::priority).reversed();
        private static final Comparator<Row> ORDER = Comparator.comparingInt(Row::order).thenComparing(Row::action);

        private static InputIcons icons;
        private static List<Row> lastRows = List.of();
        private static int drawnLeft;
        private static int drawnBottom;
        private static int drawnRowCount = 1;
        private static long pressedAt;
        private static boolean armed;
        private static int heldMouse = -1;

        private record Row(String action, int priority, int order, List<String> keys,
                           Component label, boolean ready, int color) {
            @SuppressWarnings("unchecked")
            static Row fromRaw(Object[] raw) {
                return new Row(
                        (String) raw[0],
                        (Integer) raw[1],
                        (Integer) raw[2],
                        (List<String>) raw[3],
                        (Component) raw[4],
                        (Boolean) raw[5],
                        (Integer) raw[6]);
            }
        }

        private Client() { }

        public static void register(java.util.function.Consumer<KeyMapping> register) {
            if (claimOwner()) register.accept(KEY);
        }

        private static boolean claimOwner() {
            Object prev = sharedBus().putIfAbsent("owner", MOD_ID);
            return prev == null || MOD_ID.equals(prev);
        }

        static boolean isOwner() {
            return MOD_ID.equals(sharedBus().get("owner"));
        }

        private static InputIcons icons() {
            if (icons == null) icons = new InputIcons();
            return icons;
        }

        public static void beginFrame() {
            claimOwner();
            if (isOwner()) sharedRows().clear();
        }

        public static void draw(GuiGraphics graphics) {
            if (isOwner()) drawRows(graphics);
        }

        public static void drawRows(GuiGraphics graphics) {
            var client = Minecraft.getInstance();
            boolean editing = client.screen instanceof Editor;
            if (client.player == null || client.level == null) lastRows = List.of();
            if (client.options.hideGui || client.player == null || !editing && !Settings.visible()) {
                sharedRows().clear();
                if (icons != null) icons.reset();
                return;
            }
            int capacity = Math.max(0, (referenceHeight() - TOP_MARGIN_PX - KEY_HEIGHT_PX) / LINE_STEP_PX + 1);
            if (referenceHeight() < TOP_MARGIN_PX + KEY_HEIGHT_PX || capacity == 0) {
                sharedRows().clear();
                return;
            }
            var rawMap = sharedRows();
            List<Row> rows;
            if (!rawMap.isEmpty()) {
                var sorted = new ArrayList<Row>(rawMap.size());
                for (Object[] raw : rawMap.values()) sorted.add(Row.fromRaw(raw));
                sorted.sort(GROUP.thenComparing(ORDER));
                if (sorted.size() > capacity) sorted.subList(capacity, sorted.size()).clear();
                sorted.sort(GROUP.thenComparing(ORDER.reversed()));
                rows = sorted;
                lastRows = rows;
            } else if (editing) {
                rows = lastRows.isEmpty()
                        ? List.of(new Row(MOD_ID + ":preview", 0, 0,
                                List.of(KEY.saveString()), Component.translatable(ACTION), true, 0xFFFFFFFF))
                        : lastRows.subList(0, Math.min(lastRows.size(), capacity));
            } else {
                lastRows = List.of();
                if (icons != null) icons.reset();
                return;
            }
            rawMap.clear();
            drawnRowCount = rows.size();
            int currentLeft = client.screen instanceof Editor editor && editor.dirty ? editor.left : Settings.left();
            int currentBottom = client.screen instanceof Editor editor && editor.dirty ? editor.bottom : Settings.bottom();
            drawnLeft = clampLeft(currentLeft);
            drawnBottom = clampBottom(currentBottom, drawnRowCount);
            int bottomY = referenceHeight() - drawnBottom - KEY_HEIGHT_PX;
            graphics.pose().pushPose();
            try {
                float scale = referenceScale();
                graphics.pose().scale(scale, scale, 1);
                icons().frame(System.nanoTime());
                for (int i = 0; i < rows.size(); i++) {
                    drawRow(graphics, client, rows.get(i), drawnLeft, bottomY - i * LINE_STEP_PX);
                }
            } finally {
                graphics.setColor(1, 1, 1, 1);
                graphics.pose().popPose();
            }
        }

        public static void keyboard(int key, int scanCode, int action) {
            if (!isOwner() || !KEY.matches(key, scanCode)) return;
            var client = Minecraft.getInstance();
            if (action == GLFW.GLFW_PRESS) press(client, -1);
            if (action == GLFW.GLFW_RELEASE && heldMouse == -1) release(client);
        }

        public static boolean mouse(int button, int action) {
            if (!isOwner()) return false;
            var client = Minecraft.getInstance();
            boolean click = action == GLFW.GLFW_PRESS;
            if (KEY.matchesMouse(button) && (armed && heldMouse == button || canStart(client))) {
                if (click) press(client, button);
                if (action == GLFW.GLFW_RELEASE && heldMouse == button) release(client);
                return true;
            }
            return armed && client.screen == null && click
                    && (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || button == GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        }

        public static void tick() {
            if (!isOwner() || !armed) return;
            var client = Minecraft.getInstance();
            if (!client.isWindowActive() || client.level == null || client.player == null) {
                armed = false;
                if (client.screen instanceof Editor) client.setScreen(null);
                return;
            }
            if (!(client.screen instanceof Editor) && !canStart(client)) {
                armed = false;
                return;
            }
            if (client.screen == null && System.nanoTime() - pressedAt >= HOLD_NS) {
                client.setScreen(new Editor());
            }
        }

        private static boolean canStart(Minecraft client) {
            return client.player != null && client.level != null && client.screen == null
                    && client.isWindowActive() && !client.options.hideGui;
        }

        private static void press(Minecraft client, int button) {
            if (armed || !canStart(client)) return;
            armed = true;
            heldMouse = button;
            pressedAt = System.nanoTime();
        }

        private static void release(Minecraft client) {
            if (!armed) return;
            armed = false;
            if (client.screen instanceof Editor) {
                client.setScreen(null);
            } else if (canStart(client) && System.nanoTime() - pressedAt < HOLD_NS) {
                Settings.toggleVisible();
            }
        }

        static float referenceScale() {
            return (float) (2.0 / Minecraft.getInstance().getWindow().getGuiScale());
        }

        static int referenceWidth() {
            return Minecraft.getInstance().getWindow().getWidth() / 2;
        }

        static int referenceHeight() {
            return Minecraft.getInstance().getWindow().getHeight() / 2;
        }

        static int clampLeft(int left) {
            return Math.max(0, Math.min(left, referenceWidth() - 96));
        }

        static int clampBottom(int bottom, int rows) {
            int max = referenceHeight() - TOP_MARGIN_PX - KEY_HEIGHT_PX - Math.max(0, rows - 1) * LINE_STEP_PX;
            return Math.max(0, Math.min(bottom, max));
        }

        private static void drawRow(GuiGraphics graphics, Minecraft client, Row row, int left, int y) {
            float x = left;
            InputIcons renderer = icons();
            for (int i = 0; i < row.keys().size(); i++) {
                if (i > 0) {
                    graphics.setColor(1, 1, 1, 1);
                    graphics.drawString(client.font, "+", (int) x, y + 5,
                            row.ready() ? 0xFFCCCCCC : 0xFF8F979F, true);
                    x += 9;
                }
                graphics.setColor(1, 1, 1, row.ready() ? 1 : 0.5F);
                x += renderer.draw(graphics, row.keys().get(i), x, y, KEY_HEIGHT_PX);
            }
            graphics.setColor(1, 1, 1, 1);
            int textX = (int) Math.ceil(x) + 5;
            int accessible = Math.max(0, referenceWidth() - textX - DEFAULT_LEFT_PX);
            if (client.font.width(row.label()) > accessible) {
                graphics.drawString(client.font,
                        client.font.plainSubstrByWidth(row.label().getString(), accessible),
                        textX, y + 5, row.color(), true);
            } else {
                graphics.drawString(client.font, row.label(), textX, y + 5, row.color(), true);
            }
        }

        private static final class Editor extends Screen {
            private boolean dragging;
            private boolean dirty;
            private double startX;
            private double startY;
            private int startLeft;
            private int startBottom;
            private int left;
            private int bottom;

            Editor() {
                super(Component.translatable(ACTION));
            }

            @Override
            public boolean isPauseScreen() {
                return false;
            }

            @Override
            public boolean keyReleased(int key, int scanCode, int modifiers) {
                if (heldMouse == -1 && KEY.matches(key, scanCode)) release(Minecraft.getInstance());
                return true;
            }

            @Override
            public void removed() {
                if (dirty) Settings.savePosition(left, bottom);
                armed = false;
            }

            @Override
            public boolean mouseClicked(double x, double y, int button) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    dragging = true;
                    startX = x;
                    startY = y;
                    startLeft = drawnLeft;
                    startBottom = drawnBottom;
                } else if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                    dragging = false;
                    dirty = false;
                    Settings.savePosition(-1, -1);
                }
                return true;
            }

            @Override
            public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
                if (dragging && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
                    float scale = referenceScale();
                    left = clampLeft(startLeft + (int) Math.round((x - startX) / scale));
                    bottom = clampBottom(startBottom - (int) Math.round((y - startY) / scale), drawnRowCount);
                    dirty = true;
                }
                return true;
            }

            @Override
            public boolean mouseReleased(double x, double y, int button) {
                if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) dragging = false;
                return true;
            }
        }
    }

    /** 客户端共用实例设置（config/flower-operation-hints.json），跨存档且跨模组共享。 */
    private static final class Settings {
        private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
        private static boolean loaded;
        private static boolean visible = true;
        private static int defaultLeft = DEFAULT_LEFT_PX;
        private static int defaultBottom = DEFAULT_BOTTOM_PX;
        private static int left = -1;
        private static int bottom = -1;

        private static Path file() {
            return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("flower-operation-hints.json");
        }

        private static void ensureLoaded() {
            if (loaded) return;
            loaded = true;
            Path path = file();
            if (!Files.isRegularFile(path)) {
                save();
                return;
            }
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("visible")) visible = json.get("visible").getAsBoolean();
                if (json.has("defaultLeft")) defaultLeft = clampConfig(json.get("defaultLeft").getAsInt(), 0);
                if (json.has("defaultBottom")) defaultBottom = clampConfig(json.get("defaultBottom").getAsInt(), 0);
                if (json.has("left")) left = clampConfig(json.get("left").getAsInt(), -1);
                if (json.has("bottom")) bottom = clampConfig(json.get("bottom").getAsInt(), -1);
            } catch (Exception ignored) {
            }
        }

        private static int clampConfig(int value, int min) {
            return Math.max(min, Math.min(value, 16384));
        }

        static boolean visible() {
            ensureLoaded();
            return visible;
        }

        static int left() {
            ensureLoaded();
            return left < 0 ? defaultLeft : left;
        }

        static int bottom() {
            ensureLoaded();
            return bottom < 0 ? defaultBottom : bottom;
        }

        static void toggleVisible() {
            ensureLoaded();
            visible = !visible;
            save();
        }

        static void savePosition(int newLeft, int newBottom) {
            ensureLoaded();
            left = clampConfig(newLeft, -1);
            bottom = clampConfig(newBottom, -1);
            save();
        }

        private static void save() {
            try {
                Path path = file();
                Files.createDirectories(path.getParent());
                JsonObject json = new JsonObject();
                json.addProperty("visible", visible);
                json.addProperty("defaultLeft", defaultLeft);
                json.addProperty("defaultBottom", defaultBottom);
                json.addProperty("left", left);
                json.addProperty("bottom", bottom);
                try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                    GSON.toJson(json, writer);
                }
            } catch (Exception ignored) {
            }
        }
    }

    private static final class InputIcons {
        private static final ResourceLocation POSES =
                ResourceLocation.tryBuild(MOD_ID, "textures/gui/input/poses.png");
        private final List<Icon> icons = new ArrayList<>();
        private final Map<Integer, Integer> keyIndex = new HashMap<>();
        private final Map<Integer, Integer> buttonIndex = new HashMap<>();
        private final int atlasWidth;
        private final int atlasHeight;
        private final float[] amount;
        private final float[] origin;
        private final long[] changed;
        private final boolean[] down;

        InputIcons() {
            try (var stream = OperationHints.class.getResourceAsStream(
                    "/assets/" + MOD_ID + "/textures/gui/input/layout.json")) {
                if (stream == null) throw new IllegalStateException("Missing input icon layout");
                var data = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                atlasWidth = data.get("width").getAsInt();
                atlasHeight = data.get("height").getAsInt();
                for (var value : data.getAsJsonArray("entries")) {
                    var entry = value.getAsJsonObject();
                    icons.add(new Icon(
                            entry.get("index").getAsInt(),
                            entry.get("width").getAsInt(),
                            entry.get("key").getAsInt(),
                            entry.get("button").getAsInt()));
                }
                for (int i = 0; i < icons.size(); i++) {
                    Icon icon = icons.get(i);
                    if (icon.key >= 0) keyIndex.putIfAbsent(icon.key, i);
                    if (icon.button >= 0) buttonIndex.putIfAbsent(icon.button, i);
                }
                amount = new float[icons.size()];
                origin = new float[icons.size()];
                changed = new long[icons.size()];
                down = new boolean[icons.size()];
            } catch (Exception error) {
                throw new IllegalStateException("Cannot load input icon layout", error);
            }
        }

        void frame(long now) {
            var mc = Minecraft.getInstance();
            boolean focused = mc.isWindowActive() && mc.player != null;
            long window = mc.getWindow().getWindow();
            for (int i = 0; i < icons.size(); i++) {
                Icon icon = icons.get(i);
                boolean pressed = focused && (icon.button >= 0
                        ? GLFW.glfwGetMouseButton(window, icon.button) == GLFW.GLFW_PRESS
                        : GLFW.glfwGetKey(window, icon.key) == GLFW.GLFW_PRESS
                                || icon.key >= 340 && icon.key <= 342
                                        && GLFW.glfwGetKey(window, icon.key + 4) == GLFW.GLFW_PRESS);
                if (!focused) {
                    amount[i] = origin[i] = 0;
                    down[i] = false;
                    changed[i] = now;
                    continue;
                }
                if (pressed != down[i]) {
                    origin[i] = amount[i];
                    changed[i] = now;
                    down[i] = pressed;
                }
                float t = Math.min(1, (now - changed[i]) / (pressed ? 120_000_000F : 200_000_000F));
                float eased = t * t * (3 - 2 * t);
                amount[i] = origin[i] + ((pressed ? 1 : 0) - origin[i]) * eased;
            }
        }

        void reset() {
            Arrays.fill(amount, 0);
            Arrays.fill(origin, 0);
            Arrays.fill(down, false);
        }

        float draw(GuiGraphics g, String binding, float x, float y, int height) {
            InputConstants.Key key = InputConstants.getKey(binding);
            int index = switch (key.getType()) {
                case MOUSE -> buttonIndex.getOrDefault(key.getValue(), -1);
                case KEYSYM -> keyIndex.getOrDefault(key.getValue(), -1);
                default -> -1;
            };
            if (index < 0) {
                String label = key.getDisplayName().getString();
                Minecraft mc = Minecraft.getInstance();
                g.drawString(mc.font, label, (int) x,
                        (int) (y + (height - mc.font.lineHeight) / 2f), 0xFFECEFE8, true);
                return mc.font.width(label);
            }
            Icon icon = icons.get(index);
            int pose = icon.index + (icon.button >= 0 || down[index] ? 9 : 0) + Math.round(amount[index] * 8);
            int sw = icon.width * 2;
            int sh = 48;
            float w = height * (sw / (float) sh);
            Minecraft.getInstance().getTextureManager().getTexture(POSES).setFilter(true, false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.pose().pushPose();
            g.pose().translate(x, y, 0);
            g.pose().scale(w / sw, height / (float) sh, 1);
            g.blit(POSES, 0, 0, pose % 16 * 128, pose / 16 * 48, sw, sh, atlasWidth, atlasHeight);
            g.pose().popPose();
            return w;
        }

        private record Icon(int index, int width, int key, int button) { }
    }
}
