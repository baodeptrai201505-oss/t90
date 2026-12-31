package com.t90;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class ShellEntity extends ThrowableProjectile implements ItemSupplier {
    public ShellEntity(EntityType<? extends ShellEntity> type, Level level) { super(type, level); }

    @Override protected void defineSynchedData() {}
    @Override protected float getGravity() { return 0.012F; }
    @Override public ItemStack getItem() { return new ItemStack(T90Mod.SHELL_ITEM.get()); }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (owner != null && (target == owner || target == owner.getVehicle())) return false;
        return super.canHitEntity(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) { // vệt lửa khói phía sau đạn
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0, 0);
        } else if (tickCount > 200) discard();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 p = hit.getLocation();

        // Đổi 5F để chỉnh sức nổ. Đổi TNT thành NONE nếu không muốn phá block
        server.explode(this, p.x, p.y, p.z, 5F, Level.ExplosionInteraction.TNT);

        burst(server, ParticleTypes.FLASH, p, 4, 0.5, 0);
        burst(server, ParticleTypes.EXPLOSION_EMITTER, p, 3, 1.2, 0);
        burst(server, ParticleTypes.FLAME, p, 250, 0.3, 0.45);      // quả cầu lửa
        burst(server, ParticleTypes.LAVA, p, 60, 1.0, 0);           // tàn lửa văng
        burst(server, ParticleTypes.LARGE_SMOKE, p, 150, 1.5, 0.12);
        burst(server, ParticleTypes.CAMPFIRE_COSY_SMOKE, p.add(0, 1, 0), 50, 1.2, 0.04); // cột khói
        burst(server, ParticleTypes.FIREWORK, p, 80, 0.2, 0.6);     // mảnh văng sáng
        discard();
    }

    // force = true để người bắn ở xa vẫn thấy vụ nổ
    private void burst(ServerLevel level, ParticleOptions type, Vec3 p, int count, double spread, double speed) {
        for (ServerPlayer player : level.players()) {
            level.sendParticles(player, type, true, p.x, p.y, p.z, count, spread, spread, spread, speed);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
