package pizzaclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PizzaScreen extends Screen {
    private static final int W = 300, H = 196, ROW = 22;
    private static final String[] PAGES = {"Visuals", "Overlays", "World", "Tools", "Anti Leak", "Customize"};
    private static final Item[] ICONS = {
        Items.ELYTRA, Items.SPYGLASS, Items.GRASS_BLOCK, Items.IRON_PICKAXE, Items.SHIELD, Items.PAINTING
    };
    private static final String[] STYLE_NAMES = {"Background", "Hub layout", "Corners", "Border", "Dim game"};
    private static final String[][] STYLE_CHOICES = {
        {"Midnight", "Black", "Glass"}, {"Grid", "List"}, {"Round", "Square"}, {"On", "Off"}, {"Some", "None", "Dark"}
    };

    private int page = -1; // -1 is the main hub, so the menu always opens there

    public PizzaScreen() {
        super(Component.literal("Pizza Client"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int[] dim = {0x88000000, 0, 0xCC000000};
        g.fill(0, 0, width, height, dim[Config.STYLE[4]]);
    }

    @Override
    public void removed() {
        Config.save();
    }

    private void box(GuiGraphics g, int x, int y, int w, int h, int color) {
        int cut = Config.STYLE[2] == 0 ? 2 : 0;
        g.fill(x + cut, y, x + w - cut, y + h, color);
        if (cut > 0) {
            g.fill(x, y + cut, x + cut, y + h - cut, color);
            g.fill(x + w - cut, y + cut, x + w, y + h - cut, color);
        }
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Where hub card number i sits: {x, y, width, height}. */
    private int[] card(int i) {
        if (Config.STYLE[1] == 0) return new int[] {left() + 6 + (i % 3) * 98, top() + 36 + (i / 3) * 78, 92, 72};
        return new int[] {left() + 30, top() + 34 + i * 26, W - 60, 23};
    }

    private int rows() {
        if (page == 0) return PizzaClient.VISUALS.length + 1;
        if (page == 2) return PizzaClient.WORLD.length;
        if (page == 5) return STYLE_NAMES.length + 1;
        return 0;
    }

    /** Where option number i sits on a section page. World uses two columns. */
    private int[] option(int i) {
        if (page == 2) return new int[] {left() + 8 + (i % 2) * 144, top() + 36 + (i / 2) * 25, 140, 22};
        return new int[] {left() + 8, top() + 34 + i * ROW, W - 16, ROW - 2};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), y = top(), accent = 0xFF000000 | PizzaClient.rgb();
        int[] backgrounds = {0xF2141220, 0xF2000000, 0x99101018};

        if (Config.STYLE[3] == 0) box(g, x - 2, y - 2, W + 4, H + 4, accent);
        box(g, x, y, W, H, backgrounds[Config.STYLE[0]]);
        g.fill(x + 8, y + 28, x + W - 8, y + 29, accent);
        g.drawCenteredString(font, page < 0 ? "PIZZA CLIENT" : PAGES[page], x + W / 2, y + 11, accent);

        if (page < 0) {
            for (int i = 0; i < PAGES.length; i++) {
                int[] c = card(i);
                boolean hover = inside(mouseX, mouseY, c[0], c[1], c[2], c[3]);
                if (hover) box(g, c[0] - 1, c[1] - 1, c[2] + 2, c[3] + 2, accent);
                box(g, c[0], c[1], c[2], c[3], hover ? 0xFF302B45 : 0xFF211E30);
                if (Config.STYLE[1] == 0) {
                    g.renderItem(new ItemStack(ICONS[i]), c[0] + c[2] / 2 - 8, c[1] + 16);
                    g.drawCenteredString(font, PAGES[i], c[0] + c[2] / 2, c[1] + 48, 0xFFFFFFFF);
                } else {
                    g.renderItem(new ItemStack(ICONS[i]), c[0] + 8, c[1] + 4);
                    g.drawString(font, PAGES[i], c[0] + 34, c[1] + 8, 0xFFFFFFFF);
                }
            }
            return;
        }

        boolean overBack = inside(mouseX, mouseY, x + 8, y + 6, 46, 18);
        box(g, x + 8, y + 6, 46, 18, overBack ? accent : 0xFF211E30);
        g.drawCenteredString(font, "< Back", x + 31, y + 11, 0xFFFFFFFF);

        if (rows() == 0) {
            g.drawCenteredString(font, "Nothing here yet", x + W / 2, y + H / 2, 0xFF888888);
        }
        for (int i = 0; i < rows(); i++) {
            int[] o = option(i);
            boolean hover = inside(mouseX, mouseY, o[0], o[1], o[2], o[3]);
            box(g, o[0], o[1], o[2], o[3], hover ? 0xFF302B45 : 0xFF211E30);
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

            g.drawString(font, name, o[0] + 8, textY, 0xFFFFFFFF);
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
        } else if (inside(mx, my, left() + 8, top() + 6, 46, 18)) {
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
