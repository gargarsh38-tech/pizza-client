package pizzaclient;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Remembers your menu style and switches after you close the game. */
public class Config {
    // background, layout, petals, glow, dim
    public static final int[] STYLE = new int[5];
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pizzaclient.properties");

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(FILE)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        PizzaClient.color = number(p, "color", PizzaClient.color, 0, PizzaClient.COLOR_NAMES.length - 1);
        PizzaClient.wing = number(p, "wing", PizzaClient.wing, -1, PizzaClient.WINGS.length - 1);
        GalaxySky.galaxy = number(p, "galaxy", -1, -1, GalaxySky.NAMES.length - 1);
        for (int i = 0; i < Skins.PICKED.length; i++) {
            Skins.PICKED[i] = number(p, "skin" + i, -1, -1, Skins.KEYS[i].length - 1);
        }
        for (int i = 0; i < STYLE.length; i++) STYLE[i] = number(p, "style" + i, 0, 0, 2);
        for (int i = 0; i < PizzaClient.ON.length; i++) {
            PizzaClient.ON[i] = number(p, "visual" + i, PizzaClient.ON[i] ? 1 : 0, 0, 1) == 1;
        }
        for (int i = 0; i < PizzaClient.WORLD_ON.length; i++) {
            PizzaClient.WORLD_ON[i] = number(p, "world" + i, 0, 0, 1) == 1;
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("color", "" + PizzaClient.color);
        p.setProperty("wing", "" + PizzaClient.wing);
        for (int i = 0; i < Skins.PICKED.length; i++) p.setProperty("skin" + i, "" + Skins.PICKED[i]);
        p.setProperty("galaxy", "" + GalaxySky.galaxy);
        for (int i = 0; i < STYLE.length; i++) p.setProperty("style" + i, "" + STYLE[i]);
        for (int i = 0; i < PizzaClient.ON.length; i++) p.setProperty("visual" + i, PizzaClient.ON[i] ? "1" : "0");
        for (int i = 0; i < PizzaClient.WORLD_ON.length; i++) {
            p.setProperty("world" + i, PizzaClient.WORLD_ON[i] ? "1" : "0");
        }
        try (Writer out = Files.newBufferedWriter(FILE)) {
            p.store(out, "Pizza Client");
        } catch (IOException e) {
            // not being able to save should never crash the game
        }
    }

    private static int number(Properties p, String key, int fallback, int min, int max) {
        try {
            int value = Integer.parseInt(p.getProperty(key, "" + fallback));
            return value < min || value > max ? fallback : value;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
