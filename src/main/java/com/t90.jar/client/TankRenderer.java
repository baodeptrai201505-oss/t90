package com.t90.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.t90.T90Mod;
import com.t90.TankEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class TankRenderer extends EntityRenderer<TankEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(T90Mod.ID, "textures/entity/t90a.png");
    private final TankModel model;

    public TankRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        model = new TankModel(ctx.bakeLayer(TankModel.LAYER));
        shadowRadius = 2.2F;
    }

    @Override
    public void render(TankEntity tank, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float body = Mth.rotLerp(partial, tank.yRotO, tank.getYRot());
        float turret = Mth.rotLerp(partial, tank.turretYawO, tank.turretYawNow);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180F - body));
        pose.scale(-1F, -1F, 1F);
        model.aim(Mth.wrapDegrees(turret - body), Mth.lerp(partial, tank.pitchO, tank.pitchNow));
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        pose.popPose();
        super.render(tank, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(TankEntity tank) { return TEXTURE; }
}
