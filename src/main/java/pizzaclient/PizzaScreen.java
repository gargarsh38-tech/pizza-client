package pizzaclient;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

public class PizzaScreen extends Screen {
    private static final int W = 316, H = 224, WHITE = 0xFFFFFFFF, SOFT = 0xFFE9C9DC;
    private static final FontDescription SMOOTH =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath("pizzaclient", "smooth"));
    private static final String[] PAGES = {"Visuals", "Overlays", "World", "Customize"};
    private static final String[] VISUAL_PICS = {"trail", "halo", "ring", "sparks"};
    private static final String[][] VISUAL_HELP = {
        {"Sparkles follow", "you as you walk"}, {"A glowing ring", "over your head (F5)"},
        {"A ring bursts out", "when you jump"}, {"Color pops when", "you hit something"}
    };
    private static final String[][] WORLD_HELP = {
        {"Bright sunny sky", "all the time"}, {"Stars and moon", "all the time"}, {"Orange evening", "sky"},
        {"Clears the rain", "for you"}, {"Pink petals fall", "around you"}, {"Snowflakes drift", "down"},
        {"Little glowing", "bugs"}, {"Twinkles in", "the air"}, {"Hearts float", "around you"},
        {"Music notes", "pop up"}, {"Purple magic", "swirls"}, {"Soft grey ash", "falls"}
    };
    private static final String[] STYLE_NAMES = {"Background", "Hub layout", "Petals", "Glow", "Dim game"};
    private static final String[][] STYLE_CHOICES = {
        {"Blossom", "Night", "Glass"}, {"Grid", "List"}, {"On", "Off"}, {"On", "Off"}, {"Some", "None", "Dark"}
    };

    private final long opened = System.currentTimeMillis();
    private int page = -1; // -1 is the main hub, so the menu always opens there
    private int shown = 0; // which option the preview picture is for

    public PizzaScreen() {
        super(Component.literal("Lkyms Visuals"));
    }

    private int left() { return (width - W) / 2; }
    private int top() {
        // the panel slides up a little when you open it
        float t = Math.min(1f, (System.currentTimeMillis() - opened) / 220f);
        return (height - H) / 2 + Math.round((1 - t) * (1 - t) * 14);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int[] dim = {0x55000000, 0, 0xAA000000};
        g.fill(0, 0, width, height, dim[Config.STYLE[4]]);
    }

    @Override
    public void removed() {
        Config.save();
    }

    /** Draws one of the pictures, stretched to the given size. */
    private void picture(GuiGraphics g, String name, int x, int y, int w, int h, int tw, int th, int tint) {
        Identifier id = Identifier.fromNamespaceAndPath("pizzaclient", "textures/gui/" + name + ".png");
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, tw * 4, th * 4, tw * 4, th * 4, tint);
    }

    private void picture(GuiGraphics g, String name, int x, int y, int w, int h) {
        picture(g, name, x, y, w, h, w, h, WHITE);
    }

    private static Component smooth(String value) {
        return Component.literal(value).withStyle(style -> style.withFont(SMOOTH));
    }

    private void write(GuiGraphics g, String value, int x, int y, int color) {
        g.drawString(font, smooth(value), x, y, color);
    }

    private void center(GuiGraphics g, String value, float x, float y, float size, int color) {
        Component text = smooth(value);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size, size);
        g.drawString(font, text, -font.width(text) / 2, 0, color);
        g.pose().popMatrix();
    }

    private boolean inside(double mx, double my, int[] r) {
        return mx >= r[0] && mx < r[0] + r[2] && my >= r[1] && my < r[1] + r[3];
    }

    private int[] back() { return new int[] {left() + 10, top() + 10, 42, 16}; }

    /** Where hub card number i sits: {x, y, width, height}. */
    private int[] card(int i) {
        if (Config.STYLE[1] == 0) return new int[] {left() + 59 + (i % 2) * 102, top() + 78 + (i / 2) * 56, 96, 44};
        return new int[] {left() + 30, top() + 52 + i * 27, 256, 24};
    }

    private int rows() {
        if (page == 0) return PizzaClient.VISUALS.length + 1;
        if (page == 1) return Skins.SLOTS.length;
        if (page == 2) return PizzaClient.WORLD.length + 1; // the extra one is the galaxy
        if (page == 3) return STYLE_NAMES.length + 1;
        return 0;
    }

    /** Where option number i sits on a section page. World uses two columns. */
    private int[] option(int i) {
        if (page == 2 && i == PizzaClient.WORLD.length) return new int[] {left() + 8, top() + 196, 178, 24};
        if (page == 2) return new int[] {left() + 8 + (i % 2) * 91, top() + 52 + (i / 2) * 24, 87, 24};
        return new int[] {left() + 8, top() + 52 + i * 27, 178, 24};
    }

    private void petals(GuiGraphics g) {
        long now = System.currentTimeMillis();
        for (int i = 0; i < 28; i++) {
            float speed = 14 + (i * 7) % 17;
            float y = ((now / 1000f) * speed + i * 37) % (height + 20) - 10;
            float x = (i * 73 % 101) / 101f * width + (float) Math.sin(now / 900.0 + i) * 9;
            int size = 5 + i % 4;
            g.pose().pushMatrix();
            g.pose().translate(x, y);
            g.pose().rotate((float) (now / 700.0 + i));
            picture(g, "petal", -size / 2, -size / 2, size, size, 8, 8, 0xC8FFFFFF);
            g.pose().popMatrix();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), y = top(), accent = 0xFF000000 | PizzaClient.rgb();
        String[] backgrounds = {"bg_blossom", "bg_night", "bg_glass"};

        if (Config.STYLE[2] == 0) petals(g);
        picture(g, backgrounds[Config.STYLE[0]], x, y, W, H);
        if (Config.STYLE[3] == 0) picture(g, "glow_panel", x, y, W, H, W, H, accent);

        if (page < 0) {
            center(g, "Lkyms Visuals", x + W / 2f, y + 24, 2f, WHITE);
            for (int i = 0; i < PAGES.length; i++) hubCard(g, i, mouseX, mouseY, accent);
            return;
        }

        center(g, PAGES[page], x + W / 2f, y + 12, 1.6f, WHITE);
        int[] b = back();
        picture(g, "pill", b[0], b[1], b[2], b[3], 42, 16, WHITE);
        if (inside(mouseX, mouseY, b)) picture(g, "glow_pill", b[0], b[1], b[2], b[3], 42, 16, accent);
        center(g, "Back", b[0] + b[2] / 2f, b[1] + 3, 0.9f, WHITE);

        if (rows() == 0) {
            center(g, "Nothing here yet", x + W / 2f, y + H / 2f, 1f, SOFT);
            return;
        }
        for (int i = 0; i < rows(); i++) optionRow(g, i, mouseX, mouseY, accent);
        preview(g, x + 192, y + 52, accent);
    }

    private void hubCard(GuiGraphics g, int i, int mouseX, int mouseY, int accent) {
        int[] c = card(i);
        boolean hover = inside(mouseX, mouseY, c);
        boolean grid = Config.STYLE[1] == 0;
        int cy = hover ? c[1] - 2 : c[1]; // lift the card you point at
        picture(g, grid ? "card" : "wide", c[0], cy, c[2], c[3]);
        if (hover) picture(g, grid ? "glow_card" : "glow_wide", c[0], cy, c[2], c[3], c[2], c[3], accent);
        if (grid) {
            center(g, PAGES[i], c[0] + c[2] / 2f, cy + 17, 1.1f, WHITE);
        } else {
            center(g, PAGES[i], c[0] + c[2] / 2f, cy + 7, 1f, WHITE);
        }
    }

    private void optionRow(GuiGraphics g, int i, int mouseX, int mouseY, int accent) {
        int[] o = option(i);
        boolean hover = inside(mouseX, mouseY, o);
        if (hover) shown = i;
        boolean small = page == 2 && i < PizzaClient.WORLD.length;
        String shape = small ? "cell" : "row";
        boolean on = false;
        String name, value = null;
        if (page == 0 && i < PizzaClient.VISUALS.length) {
            name = PizzaClient.VISUALS[i];
            on = PizzaClient.ON[i];
        } else if (page == 1) {
            name = Skins.SLOTS[i];
            value = Skins.PICKED[i] < 0 ? "Normal" : Skins.NAMES[i][Skins.PICKED[i]];
        } else if (page == 0) {
            name = "Wings";
            value = PizzaClient.wing < 0 ? "Off" : PizzaClient.WINGS[PizzaClient.wing];
        } else if (page == 2 && !small) {
            name = "Galaxy sky";
            value = GalaxySky.galaxy < 0 ? "Off" : GalaxySky.NAMES[GalaxySky.galaxy];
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

        picture(g, shape, o[0], o[1], o[2], o[3]);
        if (on || hover) picture(g, "glow_" + shape, o[0], o[1], o[2], o[3], o[2], o[3], accent);

        if (small) {
            // small buttons: the glow and pink text show it is on
            center(g, name, o[0] + o[2] / 2f, o[1] + 7, 0.9f, on ? WHITE : 0xFFBFA6B8);
            return;
        }
        write(g, name, o[0] + 10, o[1] + 7, WHITE);
        if (value != null) {
            write(g, value, o[0] + o[2] - 10 - font.width(smooth(value)), o[1] + 7, accent);
        } else {
            int sx = o[0] + o[2] - 31, sy = o[1] + 7;
            picture(g, on ? "switch_on" : "switch_off", sx, sy, 22, 11, 22, 11, on ? accent : WHITE);
            picture(g, "knob", on ? sx + 12 : sx + 1, sy + 1, 9, 9);
        }
    }

    /** The picture and short explanation on the right side. */
    private void preview(GuiGraphics g, int x, int y, int accent) {
        picture(g, "side", x, y, 116, 162);
        int i = Math.min(shown, rows() - 1);
        List<String> lines = new ArrayList<>();
        String name, pic = null;
        if (page == 0 && i < PizzaClient.VISUALS.length) {
            name = PizzaClient.VISUALS[i];
            pic = VISUAL_PICS[i];
            lines.add(VISUAL_HELP[i][0]);
            lines.add(VISUAL_HELP[i][1]);
        } else if (page == 1) {
            name = Skins.PICKED[i] < 0 ? Skins.SLOTS[i] : Skins.NAMES[i][Skins.PICKED[i]];
            pic = Skins.PICKED[i] < 0 ? "noskin" : Skins.KEYS[i][Skins.PICKED[i]];
            lines.add("Click to switch");
            lines.add("Close menu to use");
        } else if (page == 0) {
            name = "Wings";
            pic = PizzaClient.wing < 0 ? "nowings"
                    : PizzaClient.WINGS[PizzaClient.wing].toLowerCase(java.util.Locale.ROOT);
            lines.add("Click to switch");
            lines.add("See them with F5");
        } else if (page == 2 && i == PizzaClient.WORLD.length) {
            name = "Galaxy sky";
            pic = GalaxySky.galaxy < 0 ? "galaxy_off"
                    : "galaxy_" + GalaxySky.NAMES[GalaxySky.galaxy].toLowerCase(java.util.Locale.ROOT);
            lines.add("Click: blue, red,");
            lines.add("green or off");
        } else if (page == 2) {
            name = PizzaClient.WORLD[i];
            pic = "w" + i;
            lines.add(WORLD_HELP[i][0]);
            lines.add(WORLD_HELP[i][1]);
        } else {
            name = "Your style";
            lines.add("Changes show");
            lines.add("right away");
        }

        if (pic != null) {
            picture(g, "pv_" + pic, x + 6, y + 6, 104, 70);
        } else {
            // customize: a tiny copy of your background with your theme color
            String[] backgrounds = {"bg_blossom", "bg_night", "bg_glass"};
            picture(g, backgrounds[Config.STYLE[0]], x + 6, y + 6, 104, 74, W, H, WHITE);
            picture(g, "glow_panel", x + 6, y + 6, 104, 74, W, H, accent);
            picture(g, "switch_on", x + 47, y + 37, 22, 11, 22, 11, accent);
            picture(g, "knob", x + 59, y + 38, 9, 9);
        }
        center(g, name, x + 58, y + 90, 1.1f, accent);
        for (int n = 0; n < lines.size(); n++) center(g, lines.get(n), x + 58, y + 108 + n * 12, 0.85f, SOFT);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (event.button() != 0) return super.mouseClicked(event, doubleClick);

        if (page < 0) {
            for (int i = 0; i < PAGES.length; i++) {
                if (inside(mx, my, card(i))) {
                    page = i;
                    shown = 0;
                    return true;
                }
            }
        } else if (inside(mx, my, back())) {
            page = -1;
            return true;
        } else {
            for (int i = 0; i < rows(); i++) {
                if (inside(mx, my, option(i))) {
                    press(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void press(int i) {
        shown = i;
        if (page == 0 && i < PizzaClient.VISUALS.length) {
            PizzaClient.ON[i] = !PizzaClient.ON[i];
        } else if (page == 1) {
            Skins.next(i);
        } else if (page == 0) {
            PizzaClient.wing = PizzaClient.wing + 1 < PizzaClient.WINGS.length ? PizzaClient.wing + 1 : -1;
        } else if (page == 2 && i == PizzaClient.WORLD.length) {
            GalaxySky.galaxy = GalaxySky.galaxy + 1 < GalaxySky.NAMES.length ? GalaxySky.galaxy + 1 : -1;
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
