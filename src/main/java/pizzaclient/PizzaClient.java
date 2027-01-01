package pizzaclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class PizzaClient implements ClientModInitializer {
    public static final String[] TABS = {"Visuals", "Overlays", "World"};
    public static final String[] COLOR_NAMES = {"Purple", "Red", "Blue", "Green", "Orange", "Pink", "Rainbow"};
    private static final int[] COLORS = {0xA855F7, 0xEF4444, 0x3B82F6, 0x22C55E, 0xF97316, 0xEC4899};
    public static int color = 5; // pink
    public static final String[] VISUALS = {"Particle trail", "Halo", "Jump ring", "Hit sparks"};
    public static final String[] WINGS = {"Red", "Blue", "Purple", "Green", "Silver", "Gold"};
    public static int wing = 0; // -1 means no wings
    public static final boolean[] ON = {true, true, true, true};
    private boolean wasOnGround = true;
    public static final String[] WORLD = {
        "Always day", "Always night", "Sunset", "No rain", "Cherry petals", "Snow",
        "Fireflies", "Sparkles", "Hearts", "Music notes", "Magic dust", "Falling ash"
    };
    public static final boolean[] WORLD_ON = new boolean[WORLD.length];

    public static int rgb() {
        if (color < COLORS.length) return COLORS[color];
        float hue = (System.currentTimeMillis() % 3000) / 3000f;
        return java.awt.Color.HSBtoRGB(hue, 0.8f, 1f) & 0xFFFFFF;
    }

    @Override
    public void onInitializeClient() {
        Config.load();
        GalaxySky.register();
        Skins.register();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("pizzaclient", "main"));
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.pizzaclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new WingsLayer(avatar));
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.screen == null) client.setScreen(new PizzaScreen());
            }
            if (Skins.changed && client.screen == null) Skins.apply(client);
            if (client.player != null && client.level != null && !client.isPaused()) {
                effects(client);
                world(client);
            }
        });

        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            if (level.isClientSide() && ON[3]) {
                for (int i = 0; i < 20; i++) {
                    level.addParticle(new DustParticleOptions(rgb(), 1.2f),
                            entity.getX() + Math.random() - 0.5,
                            entity.getY() + Math.random() * entity.getBbHeight(),
                            entity.getZ() + Math.random() - 0.5, 0, 0, 0);
                }
            }
            return InteractionResult.PASS;
        });
    }

    // These only change what you see, not the world itself
    private void world(Minecraft client) {
        if (WORLD_ON[0]) client.level.getLevelData().setDayTime(6000);
        if (WORLD_ON[1]) client.level.getLevelData().setDayTime(18000);
        if (WORLD_ON[2]) client.level.getLevelData().setDayTime(12500);
        // the galaxy looks best at night, unless you picked a time yourself
        if (GalaxySky.galaxy >= 0 && !WORLD_ON[0] && !WORLD_ON[2]) client.level.getLevelData().setDayTime(18000);
        if (WORLD_ON[3]) client.level.setRainLevel(0);
        if (WORLD_ON[4]) spawn(client, ParticleTypes.CHERRY_LEAVES, 2);
        if (WORLD_ON[5]) spawn(client, ParticleTypes.SNOWFLAKE, 6);
        if (WORLD_ON[6]) spawn(client, ParticleTypes.FIREFLY, 2);
        if (WORLD_ON[7]) spawn(client, ParticleTypes.END_ROD, 1);
        if (WORLD_ON[8]) spawn(client, ParticleTypes.HEART, 1);
        if (WORLD_ON[9]) spawn(client, ParticleTypes.NOTE, 1);
        if (WORLD_ON[10]) spawn(client, ParticleTypes.PORTAL, 4);
        if (WORLD_ON[11]) spawn(client, ParticleTypes.WHITE_ASH, 12);
    }

    private void spawn(Minecraft client, SimpleParticleType type, int amount) {
        LocalPlayer p = client.player;
        for (int i = 0; i < amount; i++) {
            client.level.addParticle(type, p.getX() + Math.random() * 16 - 8, p.getY() + Math.random() * 6,
                    p.getZ() + Math.random() * 16 - 8, 0, 0, 0);
        }
    }

    private void effects(Minecraft client) {
        LocalPlayer p = client.player;
        DustParticleOptions dust = new DustParticleOptions(rgb(), 1.0f);

        if (ON[0] && p.getDeltaMovement().horizontalDistanceSqr() > 0.003) {
            client.level.addParticle(dust, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
            client.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.2, p.getZ(), 0, 0, 0);
        }
        // Halo shows in third person (press F5)
        if (ON[1] && !client.options.getCameraType().isFirstPerson()) {
            for (int i = 0; i < 3; i++) {
                double a = p.tickCount * 0.25 + i * Math.PI * 2 / 3;
                client.level.addParticle(dust, p.getX() + Math.cos(a) * 0.45,
                        p.getY() + p.getBbHeight() + 0.3, p.getZ() + Math.sin(a) * 0.45, 0, 0, 0);
            }
        }
        if (ON[2] && wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0) {
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI * 2 / 32;
                client.level.addParticle(dust, p.getX() + Math.cos(a), p.getY() + 0.05,
                        p.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        wasOnGround = p.onGround();

    }
}
