package com.t90;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class TankItem extends Item {
    public TankItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        var level = ctx.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;

        var pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        TankEntity tank = new TankEntity(T90Mod.TANK.get(), level);
        float yaw = ctx.getPlayer() != null ? ctx.getPlayer().getYRot() : 0;
        tank.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
        if (!level.noCollision(tank)) return InteractionResult.FAIL;

        var tag = ctx.getItemInHand().getTag();
        if (tag != null) tank.setAmmo(tag.getInt("Shells"), tag.getInt("Bullets"));
        level.addFreshEntity(tank);
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }
}
