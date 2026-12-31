package com.t90.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.t90.T90Mod;
import com.t90.TankEntity;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = T90Mod.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ClientSetup {
    public static final KeyMapping SWITCH = new KeyMapping("key.t90.switch", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "itemGroup.t90");

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(T90Mod.TANK.get(), TankRenderer::new);
        e.registerEntityRenderer(T90Mod.SHELL.get(), ctx -> new ThrownItemRenderer<>(ctx, 1.2F, true));
        e.registerEntityRenderer(T90Mod.BULLET.get(), ctx -> new ThrownItemRenderer<>(ctx, 0.35F, true));
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(TankModel.LAYER, TankModel::create);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) { e.register(SWITCH); }

    @SubscribeEvent
    public static void hud(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("tank_hud", (gui, g, partial, width, height) -> {
            var mc = Minecraft.getInstance();
            if (mc.player == null || !(mc.player.getVehicle() instanceof TankEntity tank)) return;
            var font = mc.font;
            int x = 10, y = height - 60;
            g.drawString(font, "T-90A  Giáp: " + (int) tank.health(), x, y, 0x55FF55);
            g.drawString(font, Component.translatable(tank.mgMode() ? "msg.t90.mg" : "msg.t90.cannon"), x, y + 12, 0xFFFF55);
            g.drawString(font, Component.translatable("msg.t90.ammo", tank.shells(), tank.bullets()), x, y + 24, 0xFFFFFF);
            if (!tank.mgMode() && tank.cooldown() > 0)
                g.drawString(font, String.format("Đang nạp... %.1fs", tank.cooldown() / 20F), x, y + 36, 0xFF5555);
        });
    }
}
