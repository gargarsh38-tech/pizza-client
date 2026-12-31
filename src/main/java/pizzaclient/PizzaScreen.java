package pizzaclient;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class PizzaScreen extends Screen {
    private static final int W = 280, H = 212, SIDE = 90, ROW = 22;
    private static int tab = 0;

    public PizzaScreen() {
        super(Component.literal("Pizza Client"));
    }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int x = left(), y = top(), accent = 0xFF000000 | PizzaClient.rgb();
        int cx = x + SIDE;

        g.fill(x - 2, y - 2, x + W + 2, y + H + 2, accent);
        g.fill(x, y, x + W, y + H, 0xF0121018);
        g.fill(x, y, cx, y + H, 0xFF1B1824);
        g.drawCenteredString(font, "PIZZA CLIENT", x + W / 2, y + 7, accent);

        for (int i = 0; i < PizzaClient.TABS.length; i++) {
            int rowY = y + ROW * (i + 1);
            if (i == tab) g.fill(x, rowY, x + 3, rowY + ROW, accent);
            g.drawString(font, PizzaClient.TABS[i], x + 10, rowY + 7, i == tab ? accent : 0xFFBBBBBB);
        }
        g.drawString(font, "Color: " + PizzaClient.COLOR_NAMES[PizzaClient.color], x + 8, y + H - 14, accent);

        if (tab == 5) {
            for (int i = 0; i < PizzaClient.WINGS.length; i++) {
                int rowY = y + ROW * (i + 1);
                boolean on = PizzaClient.wing == i;
                g.drawString(font, PizzaClient.WINGS[i] + " wings", cx + 10, rowY + 7, 0xFFFFFFFF);
                g.fill(x + W - 34, rowY + 6, x + W - 10, rowY + 16, on ? accent : 0xFF444444);
                int knob = on ? x + W - 20 : x + W - 34;
                g.fill(knob, rowY + 6, knob + 10, rowY + 16, 0xFFFFFFFF);
            }
            return;
        }
        if (tab != 0) {
            g.drawString(font, "Nothing here yet", cx + 10, y + ROW + 7, 0xFF888888);
            return;
        }
        for (int i = 0; i < PizzaClient.VISUALS.length; i++) {
            int rowY = y + ROW * (i + 1);
            boolean on = PizzaClient.ON[i];
            g.drawString(font, PizzaClient.VISUALS[i], cx + 10, rowY + 7, 0xFFFFFFFF);
            g.fill(x + W - 34, rowY + 6, x + W - 10, rowY + 16, on ? accent : 0xFF444444);
            int knob = on ? x + W - 20 : x + W - 34;
            g.fill(knob, rowY + 6, knob + 10, rowY + 16, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x() - left(), my = event.y() - top();
        if (event.button() == 0 && mx >= 0 && mx < W && my >= 0 && my < H) {
            int row = (int) (my / ROW) - 1;
            if (mx < SIDE) {
                if (my >= H - 18) PizzaClient.color = (PizzaClient.color + 1) % PizzaClient.COLOR_NAMES.length;
                else if (row >= 0 && row < PizzaClient.TABS.length) tab = row;
            } else if (tab == 0 && my >= ROW && row < PizzaClient.ON.length) {
                PizzaClient.ON[row] = !PizzaClient.ON[row];
            } else if (tab == 5 && my >= ROW && row < PizzaClient.WINGS.length) {
                // only one pair at a time; click the active one to take it off
                PizzaClient.wing = PizzaClient.wing == row ? -1 : row;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
