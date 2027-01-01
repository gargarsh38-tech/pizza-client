package pizzaclient;

import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/** Tool and weapon skins. Each one is a tiny resource pack that gets switched on or off. */
public class Skins {
    public static final String[] SLOTS = {"Sword", "Pickaxe", "Axe", "Shovel", "Bow", "Mace"};
    public static final String[][] NAMES = {
        {"Katana", "Karambit", "Butterfly"}, {"Neon", "Dragon"}, {"Battle", "Flame"},
        {"Sakura"}, {"AK-47"}, {"Thunder"}
    };
    public static final String[][] KEYS = {
        {"katana", "karambit", "butterfly"}, {"neon_pick", "dragon_pick"}, {"battle_axe", "flame_axe"},
        {"sakura_shovel"}, {"ak47"}, {"thunder_hammer"}
    };
    public static final int[] PICKED = {-1, -1, -1, -1, -1, -1}; // -1 means the normal look

    /** Set when you change a skin, so the game reloads once after you close the menu. */
    public static boolean changed = false;

    public static void register() {
        var mod = FabricLoader.getInstance().getModContainer("pizzaclient").orElseThrow();
        for (String[] slot : KEYS) {
            for (String key : slot) {
                ResourceManagerHelper.registerBuiltinResourcePack(
                        Identifier.fromNamespaceAndPath("pizzaclient", "skin_" + key), mod,
                        Component.literal("Lkyms " + key), ResourcePackActivationType.NORMAL);
            }
        }
    }

    public static void next(int slot) {
        PICKED[slot] = PICKED[slot] + 1 < KEYS[slot].length ? PICKED[slot] + 1 : -1;
        changed = true;
    }

    public static void apply(Minecraft client) {
        changed = false;
        PackRepository packs = client.getResourcePackRepository();
        for (int slot = 0; slot < KEYS.length; slot++) {
            for (int i = 0; i < KEYS[slot].length; i++) {
                String ending = "skin_" + KEYS[slot][i];
                for (String id : java.util.List.copyOf(packs.getAvailableIds())) {
                    if (!id.contains("pizzaclient") || !id.endsWith(ending)) continue;
                    if (PICKED[slot] == i) packs.addPack(id);
                    else packs.removePack(id);
                }
            }
        }
        client.options.updateResourcePacks(packs); // saves, and reloads only if something changed
    }
}
