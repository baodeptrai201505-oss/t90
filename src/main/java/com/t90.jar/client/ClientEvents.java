package com.t90.client;

import com.t90.T90Mod;
import com.t90.TankEntity;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = T90Mod.ID, value = Dist.CLIENT)
public class ClientEvents {
    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        var mc = Minecraft.getInstance();
        if (e.phase != TickEvent.Phase.END || mc.player == null || mc.screen != null) return;
        if (!(mc.player.getVehicle() instanceof TankEntity)) return;
        while (ClientSetup.SWITCH.consumeClick()) T90Mod.NET.sendToServer(new T90Mod.ActionPacket(1));
        if (mc.options.keyAttack.isDown()) T90Mod.NET.sendToServer(new T90Mod.ActionPacket(0));
    }

    // Ngồi trong xe thì chuột trái là bắn, không đấm
    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered e) {
        var player = Minecraft.getInstance().player;
        if (e.isAttack() && player != null && player.getVehicle() instanceof TankEntity) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    // Ẩn người lái cho giống đang ngồi trong xe
    @SubscribeEvent
    public static void hideDriver(RenderPlayerEvent.Pre e) {
        if (e.getEntity().getVehicle() instanceof TankEntity) e.setCanceled(true);
    }
}
