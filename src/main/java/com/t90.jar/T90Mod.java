package com.t90;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(T90Mod.ID)
public class T90Mod {
    public static final String ID = "t90";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<Item> TANK_ITEM = ITEMS.register("t90a", () -> new TankItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SHELL_ITEM = ITEMS.register("shell", () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> MG_ITEM = ITEMS.register("mg_ammo", () -> new Item(new Item.Properties().stacksTo(64)));

    public static final RegistryObject<EntityType<TankEntity>> TANK = ENTITIES.register("t90a", () ->
            EntityType.Builder.<TankEntity>of(TankEntity::new, MobCategory.MISC)
                    .sized(3.2F, 2.3F).clientTrackingRange(10).updateInterval(1).fireImmune().build("t90a"));
    public static final RegistryObject<EntityType<ShellEntity>> SHELL = ENTITIES.register("shell", () ->
            EntityType.Builder.<ShellEntity>of(ShellEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(10).updateInterval(1).build("shell"));
    public static final RegistryObject<EntityType<BulletEntity>> BULLET = ENTITIES.register("bullet", () ->
            EntityType.Builder.<BulletEntity>of(BulletEntity::new, MobCategory.MISC)
                    .sized(0.15F, 0.15F).clientTrackingRange(8).updateInterval(1).build("bullet"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.t90"))
            .icon(() -> new ItemStack(TANK_ITEM.get()))
            .displayItems((params, out) -> {
                out.accept(TANK_ITEM.get());
                out.accept(SHELL_ITEM.get());
                out.accept(MG_ITEM.get());
            }).build());

    public static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ID, "main"), () -> "1", "1"::equals, "1"::equals);

    /** 0 = bắn, 1 = đổi vũ khí */
    public record ActionPacket(int action) {
        void encode(FriendlyByteBuf buf) { buf.writeByte(action); }
        static ActionPacket decode(FriendlyByteBuf buf) { return new ActionPacket(buf.readByte()); }
    }

    public T90Mod() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        ENTITIES.register(bus);
        TABS.register(bus);
        NET.messageBuilder(ActionPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ActionPacket::encode)
                .decoder(ActionPacket::decode)
                .consumerMainThread((msg, ctx) -> {
                    var player = ctx.get().getSender();
                    if (player != null && player.getVehicle() instanceof TankEntity tank
                            && tank.getControllingPassenger() == player) {
                        if (msg.action() == 0) tank.fire(player);
                        else tank.switchWeapon(player);
                    }
                })
                .add();
    }
}
