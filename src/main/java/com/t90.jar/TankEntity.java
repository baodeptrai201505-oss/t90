package com.t90;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public class TankEntity extends Entity {
    public static final int MAX_SHELLS = 60, MAX_BULLETS = 2000, RELOAD = 70;

    private static final EntityDataAccessor<Integer> SHELLS = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BULLETS = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COOLDOWN = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> MG_MODE = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TURRET_YAW = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GUN_PITCH = SynchedEntityData.defineId(TankEntity.class, EntityDataSerializers.FLOAT);

    public float turretYawO, turretYawNow, pitchO, pitchNow;
    private float speed;
    private int mgCooldown;
    private int lerpSteps;
    private double lx, ly, lz, lyaw;

    public TankEntity(EntityType<?> type, Level level) {
        super(type, level);
        setMaxUpStep(1.25F);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(SHELLS, 0);
        entityData.define(BULLETS, 0);
        entityData.define(COOLDOWN, 0);
        entityData.define(MG_MODE, false);
        entityData.define(HEALTH, 300F);
        entityData.define(TURRET_YAW, 0F);
        entityData.define(GUN_PITCH, 0F);
    }

    public int shells() { return entityData.get(SHELLS); }
    public int bullets() { return entityData.get(BULLETS); }
    public int cooldown() { return entityData.get(COOLDOWN); }
    public boolean mgMode() { return entityData.get(MG_MODE); }
    public float health() { return entityData.get(HEALTH); }

    public void setAmmo(int shells, int bullets) {
        entityData.set(SHELLS, Math.min(shells, MAX_SHELLS));
        entityData.set(BULLETS, Math.min(bullets, MAX_BULLETS));
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity driver = getControllingPassenger();

        if (!level().isClientSide) {
            if (cooldown() > 0) entityData.set(COOLDOWN, cooldown() - 1);
            if (mgCooldown > 0) mgCooldown--;
            if (driver != null) {
                entityData.set(TURRET_YAW, driver.getYRot());
                entityData.set(GUN_PITCH, Mth.clamp(driver.getXRot(), -15F, 8F));
            }
        }

        turretYawO = turretYawNow;
        pitchO = pitchNow;
        // Tháp pháo xoay từ từ cho giống thật
        turretYawNow += Mth.clamp(Mth.wrapDegrees(entityData.get(TURRET_YAW) - turretYawNow), -6F, 6F);
        pitchNow += Mth.clamp(entityData.get(GUN_PITCH) - pitchNow, -3F, 3F);

        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            syncPacketPositionCodec(getX(), getY(), getZ());
            drive(driver);
        } else {
            if (lerpSteps > 0) {
                setPos(getX() + (lx - getX()) / lerpSteps, getY() + (ly - getY()) / lerpSteps, getZ() + (lz - getZ()) / lerpSteps);
                setYRot(getYRot() + (float) Mth.wrapDegrees(lyaw - getYRot()) / lerpSteps);
                lerpSteps--;
            }
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void drive(LivingEntity driver) {
        float forward = driver != null ? Math.signum(driver.zza) : 0;
        float turn = driver != null ? Math.signum(driver.xxa) : 0;

        float target = forward > 0 ? 0.38F : forward < 0 ? -0.2F : 0F;
        speed += Mth.clamp(target - speed, -0.015F, 0.012F);
        setYRot(getYRot() - turn * 2.2F);

        float rad = getYRot() * Mth.DEG_TO_RAD;
        double vy = onGround() ? -0.08 : getDeltaMovement().y - 0.08;
        setDeltaMovement(-Mth.sin(rad) * speed, vy, Mth.cos(rad) * speed);
        move(MoverType.SELF, getDeltaMovement());
        if (horizontalCollision) speed *= 0.6F;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        lx = x; ly = y; lz = z; lyaw = yRot;
        lerpSteps = 5;
    }

    public void switchWeapon(ServerPlayer player) {
        entityData.set(MG_MODE, !mgMode());
        playSound(SoundEvents.IRON_TRAPDOOR_CLOSE, 1F, 1.2F);
        player.displayClientMessage(Component.translatable(mgMode() ? "msg.t90.mg" : "msg.t90.cannon"), true);
    }

    public void fire(ServerPlayer player) {
        boolean mg = mgMode();
        if (mg ? mgCooldown > 0 : cooldown() > 0) return;
        boolean free = player.getAbilities().instabuild;
        if (!free && (mg ? bullets() : shells()) <= 0) {
            player.displayClientMessage(Component.translatable("msg.t90.empty"), true);
            return;
        }

        Vec3 aim = player.getLookAngle();
        Vec3 flat = new Vec3(aim.x, 0, aim.z).normalize();
        Vec3 muzzle = position().add(0, mg ? 2.5 : 1.95, 0).add(flat.scale(mg ? 2.0 : 4.6));
        Vec3 target = player.pick(160, 1F, false).getLocation();
        Vec3 dir = target.distanceToSqr(position()) > 64 ? target.subtract(muzzle).normalize() : aim;

        ServerLevel server = (ServerLevel) level();
        if (mg) {
            BulletEntity bullet = new BulletEntity(T90Mod.BULLET.get(), level());
            bullet.setOwner(player);
            bullet.setPos(muzzle);
            bullet.shoot(dir.x, dir.y, dir.z, 3.8F, 1.0F);
            level().addFreshEntity(bullet);
            mgCooldown = 2;
            if (!free) entityData.set(BULLETS, bullets() - 1);
            server.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 3, 0.05, 0.05, 0.05, 0.02);
            level().playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 2F, 1.6F);
        } else {
            ShellEntity shell = new ShellEntity(T90Mod.SHELL.get(), level());
            shell.setOwner(player);
            shell.setPos(muzzle);
            shell.shoot(dir.x, dir.y, dir.z, 3.8F, 0.1F);
            level().addFreshEntity(shell);
            entityData.set(COOLDOWN, RELOAD);
            if (!free) entityData.set(SHELLS, shells() - 1);
            server.sendParticles(ParticleTypes.FLASH, muzzle.x, muzzle.y, muzzle.z, 1, 0, 0, 0, 0);
            server.sendParticles(ParticleTypes.FLAME, muzzle.x, muzzle.y, muzzle.z, 60, 0.2, 0.2, 0.2, 0.2);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, 40, 0.4, 0.3, 0.4, 0.08);
            server.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 30, 2.0, 0.1, 2.0, 0.05);
            level().playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 6F, 0.6F);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean isShell = stack.is(T90Mod.SHELL_ITEM.get());
        boolean isMg = stack.is(T90Mod.MG_ITEM.get());

        if (isShell || isMg) { // nạp đạn
            if (!level().isClientSide) {
                int room = isShell ? MAX_SHELLS - shells() : MAX_BULLETS - bullets();
                // 1 hộp đạn súng máy = 50 viên
                int per = isShell ? 1 : 50;
                int used = Math.min(stack.getCount(), (room + per - 1) / per);
                if (used > 0) {
                    setAmmo(shells() + (isShell ? used : 0), bullets() + (isMg ? used * per : 0));
                    if (!player.getAbilities().instabuild) stack.shrink(used);
                    playSound(SoundEvents.ARMOR_EQUIP_IRON, 1F, 0.8F);
                }
                player.displayClientMessage(Component.translatable("msg.t90.ammo", shells(), bullets()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (player.isSecondaryUseActive()) { // Shift + chuột phải: thu xe
            if (isVehicle()) return InteractionResult.PASS;
            if (!level().isClientSide) {
                ItemStack item = asItem();
                if (!player.getInventory().add(item)) spawnAtLocation(item);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        if (!level().isClientSide) player.startRiding(this);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private ItemStack asItem() {
        ItemStack item = new ItemStack(T90Mod.TANK_ITEM.get());
        item.getOrCreateTag().putInt("Shells", shells());
        item.getOrCreateTag().putInt("Bullets", bullets());
        return item;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || isRemoved()) return false;
        if (source.getEntity() != null && source.getEntity().getVehicle() == this) return false;
        if (!level().isClientSide) {
            entityData.set(HEALTH, health() - amount * 0.5F); // giáp dày
            playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.5F);
            if (health() <= 0) {
                ItemStack item = asItem();
                ejectPassengers();
                discard();
                level().explode(this, getX(), getY() + 1, getZ(), 4F, Level.ExplosionInteraction.NONE);
                spawnAtLocation(item);
            }
        }
        return true;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        if (hasPassenger(passenger)) move.accept(passenger, getX(), getY() + 1.7 + passenger.getMyRidingOffset(), getZ());
    }

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return true; }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setAmmo(tag.getInt("Shells"), tag.getInt("Bullets"));
        entityData.set(MG_MODE, tag.getBoolean("Mg"));
        if (tag.contains("Health")) entityData.set(HEALTH, tag.getFloat("Health"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Shells", shells());
        tag.putInt("Bullets", bullets());
        tag.putBoolean("Mg", mgMode());
        tag.putFloat("Health", health());
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
