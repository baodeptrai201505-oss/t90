package com.t90;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

public class BulletEntity extends ThrowableProjectile implements ItemSupplier {
    public BulletEntity(EntityType<? extends BulletEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() {}
    @Override protected float getGravity() { return 0.01F; }
    @Override public ItemStack getItem() { return new ItemStack(Items.GOLD_NUGGET); }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (owner != null && (target == owner || target == owner.getVehicle())) return false;
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 80) discard();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        target.invulnerableTime = 0;
        target.hurt(damageSources().thrown(this, getOwner()), 7F);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level() instanceof ServerLevel server) {
            var p = hit.getLocation();
            server.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 8, 0.1, 0.1, 0.1, 0.2);
            discard();
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
