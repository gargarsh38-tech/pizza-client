package pizzaclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PizzaScreen extends Screen {
    private static final int W = 330, H = 220, ROW = 24;
    private static final String[] PAGES = {"Visuals", "Overlays", "World", "Tools", "Anti Leak", "Customize"};
    private static final Item[] ICONS = {
        Items.ELYTRA, Items.SPYGLASS, Items.GRASS_BLOCK, Items.IRON_PICKAXE, Items.SHIELD, Items.PAINTING
    };
    private static final String[] STYLE_NAMES = {"Background", "Hub layout", "Corners", "Border", "Dim game"};
    private static final String[][] STYLE_CHOICES = {
        {"Midnight", "Black", "Glass"}, {"Grid", "List"}, {"Round", "Square"}, {"On", "Off"}, {"Some", "None", "Dark"}
    };

    private static final String[] HINTS = {
        "Trails + wings", "Screen extras", "Sky + weather", "Handy stuff", "Stay private", "Your style"
    };
    private final long opened = System.currentTimeMillis();

    private int page = -1; // -1 is the main hub, so the menu always opens there

    public PizzaScreen() {
        super(Component.literal("Pizza Client"));
    }

    private int left() { return (width - W) / 2; }
    private int top() {
        // the panel slides up a little when you open it
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 180f);
        return (height - H) / 2 + Math.round((1 - t) * (1 - t) * 14);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int[] dim = {0x88000000, 0, 0xCC000000};
        g.fill(0, 0, width, height, dim[Config.STYLE[4]]);
    }

    @Override
    public void removed() {
        Config.save();
    }

    /** A filled box, with smooth round corners when that style is on. */
    private void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        gradient(g, x, y, w, h, color, color);
    }

    /** Like box, but fades from the top color to the bottom color. */
    private void gradient(GuiGraphics g, int x, int y, int w, int h, int topColor, int bottomColor) {
        int r = Config.STYLE[2] == 0 ? Math.min(6, h / 2) : 0;
        for (int row = 0; row < h; row++) {
            int edge = Math.min(row, h - 1 - row), inset = 0;
            if (edge < r) {
                double d = r - edge - 0.5;
                inset = (int) Math.round(r - Math.sqrt(r * r - d * d));
            }
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, mix(topColor, bottomColor, row / (float) h));
        }
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            out |= Math.round(from + (to - from) * t) << shift;
        }
        return out;
    }

    /** Centered text drawn bigger or smaller than normal. */
    private void text(GuiGraphics g, String value, float x, float y, float size, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        g.drawCenteredString(font, value, 0, 0, color);
        g.pose().popMatrix();
    }

    private int enabled(int section) {
        int count = 0;
        if (section == 0) {
            for (int i = 0; i < PizzaClient.VISUALS.length; i++) if (PizzaClient.ON[i]) count++;
            if (PizzaClient.wing >= 0) count++;
        } else if (section == 2) {
            for (boolean on : PizzaClient.WORLD_ON) if (on) count++;
        }
        return count;
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Where hub card number i sits: {x, y, width, height}. */
    private int[] card(int i) {
        if (Config.STYLE[1] == 0) return new int[] {left() + 7 + (i % 3) * 108, top() + 58 + (i / 3) * 78, 100, 72};
        return new int[] {left() + 30, top() + 56 + i * 26, W - 60, 23};
    }

    private int rows() {
        if (page == 0) return PizzaClient.VISUALS.length + 1;
        if (page == 2) return PizzaClient.WORLD.length;
        if (page == 5) return STYLE_NAMES.length + 1;
        return 0;
    }

    /** Where option number i sits on a section page. World uses two columns. */
    private int[] option(int i) {
        if (page == 2) return new int[] {left() + 10 + (i % 2) * 158, top() + 46 + (i / 2) * 28, 152, 24};
        return new int[] {left() + 10, top() + 46 + i * ROW, W - 20, ROW - 3};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), y = top(), accent = 0xFF000000 | PizzaClient.rgb();
        int[] tops = {0xF51D1930, 0xF50C0C0E, 0xAA1A1826};
        int[] bottoms = {0xF50F0D1A, 0xF5000000, 0xAA0A0A12};

        // soft shadow, glowing border, then the panel
        for (int i = 6; i > 0; i -= 2) box(g, x - i, y - i + 3, W + i * 2, H + i * 2, 0x22000000);
        if (Config.STYLE[3] == 0) gradient(g, x - 1, y - 1, W + 2, H + 2, accent, mix(accent, 0xFF000000, 0.7f));
        gradient(g, x, y, W, H, tops[Config.STYLE[0]], bottoms[Config.STYLE[0]]);

        if (page < 0) {
            gradient(g, x + 7, y + 7, W - 14, 44, mix(accent, 0xFF000000, 0.35f), mix(accent, 0xFF000000, 0.75f));
            text(g, "PIZZA CLIENT", x + W / 2f, y + 14, 2f, 0xFFFFFFFF);
            text(g, "pick a section", x + W / 2f, y + 37, 0.8f, 0xFFD8D4E8);

            for (int i = 0; i < PAGES.length; i++) {
                int[] c = card(i);
                boolean hover = inside(mouseX, mouseY, c[0], c[1], c[2], c[3]);
                int cy = hover ? c[1] - 2 : c[1]; // lift the card you point at
                if (hover) box(g, c[0] - 1, cy - 1, c[2] + 2, c[3] + 2, accent);
                gradient(g, c[0], cy, c[2], c[3], hover ? 0xFF3A3356 : 0xFF2A2640, hover ? 0xFF262139 : 0xFF1A1729);
                int count = enabled(i);
                if (Config.STYLE[1] == 0) {
                    box(g, c[0] + c[2] / 2 - 13, cy + 7, 26, 24, mix(accent, 0xFF1A1729, 0.7f));
                    g.renderItem(new ItemStack(ICONS[i]), c[0] + c[2] / 2 - 8, cy + 11);
                    g.drawCenteredString(font, PAGES[i], c[0] + c[2] / 2, cy + 39, 0xFFFFFFFF);
                    text(g, count > 0 ? count + " on" : HINTS[i], c[0] + c[2] / 2f, cy + 55, 0.75f,
                            count > 0 ? accent : 0xFF9A95B0);
                } else {
                    g.renderItem(new ItemStack(ICONS[i]), c[0] + 8, cy + 4);
                    g.drawString(font, PAGES[i], c[0] + 34, cy + 8, 0xFFFFFFFF);
                    String hint = count > 0 ? count + " on" : HINTS[i];
                    g.drawString(font, hint, c[0] + c[2] - 8 - font.width(hint), cy + 8,
                            count > 0 ? accent : 0xFF9A95B0);
                }
            }
            return;
        }

        gradient(g, x + 7, y + 7, W - 14, 30, mix(accent, 0xFF000000, 0.35f), mix(accent, 0xFF000000, 0.75f));
        text(g, PAGES[page], x + W / 2f, y + 15, 1.5f, 0xFFFFFFFF);

        boolean overBack = inside(mouseX, mouseY, x + 13, y + 13, 46, 18);
        box(g, x + 13, y + 13, 46, 18, overBack ? accent : 0xAA000000);
        g.drawCenteredString(font, "< Back", x + 36, y + 18, 0xFFFFFFFF);

        if (rows() == 0) {
            g.drawCenteredString(font, "Nothing here yet", x + W / 2, y + H / 2, 0xFF888888);
        }
        for (int i = 0; i < rows(); i++) {
            int[] o = option(i);
            boolean hover = inside(mouseX, mouseY, o[0], o[1], o[2], o[3]);
            gradient(g, o[0], o[1], o[2], o[3], hover ? 0xFF3A3356 : 0xFF2A2640, hover ? 0xFF262139 : 0xFF1D1A2D);
            int textY = o[1] + (o[3] - 8) / 2;

            String name, value = null;
            boolean on = false;
            if (page == 0 && i < PizzaClient.VISUALS.length) {
                name = PizzaClient.VISUALS[i];
                on = PizzaClient.ON[i];
            } else if (page == 0) {
                name = "Wings";
                value = PizzaClient.wing < 0 ? "Off" : PizzaClient.WINGS[PizzaClient.wing];
            } else if (page == 2) {
                name = PizzaClient.WORLD[i];
                on = PizzaClient.WORLD_ON[i];
            } else if (i == 0) {
                name = "Theme color";
                value = PizzaClient.COLOR_NAMES[PizzaClient.color];
            } else {
                name = STYLE_NAMES[i - 1];
                value = STYLE_CHOICES[i - 1][Config.STYLE[i - 1] % STYLE_CHOICES[i - 1].length];
            }

            if (on) box(g, o[0] + 3, o[1] + 4, 3, o[3] - 8, accent);
            g.drawString(font, name, o[0] + 11, textY, 0xFFFFFFFF);
            if (value != null) {
                g.drawString(font, value, o[0] + o[2] - 8 - font.width(value), textY, accent);
            } else {
                int sx = o[0] + o[2] - 28, sy = o[1] + (o[3] - 10) / 2;
                box(g, sx, sy, 22, 10, on ? accent : 0xFF4A4658);
                box(g, on ? sx + 12 : sx, sy, 10, 10, 0xFFFFFFFF);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);

        if (page < 0) {
            for (int i = 0; i < PAGES.length; i++) {
                int[] c = card(i);
                if (inside(mx, my, c[0], c[1], c[2], c[3])) {
                    page = i;
                    return true;
                }
            }
        } else if (inside(mx, my, left() + 13, top() + 13, 46, 18)) {
            page = -1;
            return true;
        } else {
            for (int i = 0; i < rows(); i++) {
                int[] o = option(i);
                if (inside(mx, my, o[0], o[1], o[2], o[3])) {
                    press(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void press(int i) {
        if (page == 0 && i < PizzaClient.VISUALS.length) {
            PizzaClient.ON[i] = !PizzaClient.ON[i];
        } else if (page == 0) {
            PizzaClient.wing = PizzaClient.wing + 1 < PizzaClient.WINGS.length ? PizzaClient.wing + 1 : -1;
        } else if (page == 2) {
            PizzaClient.WORLD_ON[i] = !PizzaClient.WORLD_ON[i];
            // day, night and sunset: only one at a time
            if (i < 3 && PizzaClient.WORLD_ON[i]) {
                for (int other = 0; other < 3; other++) if (other != i) PizzaClient.WORLD_ON[other] = false;
            }
        } else if (i == 0) {
            PizzaClient.color = (PizzaClient.color + 1) % PizzaClient.COLOR_NAMES.length;
        } else {
            Config.STYLE[i - 1] = (Config.STYLE[i - 1] + 1) % STYLE_CHOICES[i - 1].length;
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
