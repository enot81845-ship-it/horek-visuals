package dev.horek.client;

import dev.horek.client.gui.MenuScreen;
import dev.horek.client.hud.Hud;
import dev.horek.client.world.WorldEffects;
import dev.horek.core.Catalog;
import dev.horek.core.Configs;
import dev.horek.core.Module;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class Horek implements ClientModInitializer {
    public static final Catalog CATALOG = new Catalog();
    public static final Configs CONFIGS =
        new Configs(CATALOG, FabricLoader.getInstance().getConfigDir().resolve("horek"));

    public static KeyBinding menuKey;
    public static KeyBinding zoomKey;

    public static Module module(String id) { return CATALOG.get(id); }

    public static int accent(float offset) {
        return module("theme").color("accent").get(System.currentTimeMillis(), offset);
    }

    @Override
    public void onInitializeClient() {
        CONFIGS.load();
        Nav.init();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("horek", "general"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.horek.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.horek.zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.currentScreen == null) client.setScreen(new MenuScreen());
            }
            WorldEffects.tick(client);
            Nav.tick(client);
            Extra.tick(client);
        });
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && !player.isSpectator()) {
                WorldEffects.onAttack(player, entity);
                if (player instanceof net.minecraft.client.network.ClientPlayerEntity p) Extra.hit(p);
            }
            return ActionResult.PASS;
        });
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(WorldEffects::render);
        HudElementRegistry.addLast(Identifier.of("horek", "hud"), Hud::render);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> CONFIGS.save());
    }
}
