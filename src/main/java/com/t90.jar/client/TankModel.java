package com.t90.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.t90.T90Mod;
import com.t90.TankEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;

/** Model T-90A. 16 đơn vị = 1 block, y âm là lên trên, z âm là phía trước. */
public class TankModel extends EntityModel<TankEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(new ResourceLocation(T90Mod.ID, "t90a"), "main");
    private final ModelPart root, turret, gun;

    public TankModel(ModelPart root) {
        this.root = root;
        this.turret = root.getChild("turret");
        this.gun = turret.getChild("gun");
    }

    private static CubeListBuilder box(CubeListBuilder b, int u, int v, float x, float y, float z, float w, float h, float d) {
        return b.texOffs(u, v).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Thân xe
        CubeListBuilder hull = CubeListBuilder.create();
        box(hull, 0, 0, -17, -20, -44, 34, 14, 88);      // khoang chính
        box(hull, 0, 110, -27, -22, -46, 54, 4, 92);     // chắn bùn
        box(hull, 0, 210, -15, -18, -50, 30, 8, 6);      // mũi xe
        box(hull, 80, 210, -14, -24, 30, 28, 4, 12);     // nắp động cơ
        box(hull, 170, 210, -22, -20, 46, 44, 8, 8);     // thùng dầu phụ sau
        root.addOrReplaceChild("hull", hull, PartPose.ZERO);

        // Xích, bánh, váy giáp hai bên
        CubeListBuilder tracks = CubeListBuilder.create();
        for (int side : new int[]{-27, 17}) {
            box(tracks, 0, 240, side, -4, -40, 10, 4, 80);       // xích dưới
            box(tracks, 0, 240, side, -18, -46, 10, 3, 92);      // xích trên
            box(tracks, 200, 240, side, -15, -46, 10, 11, 6);    // bánh dẫn
            box(tracks, 200, 240, side, -15, 40, 10, 11, 6);     // bánh chủ động
            for (int i = 0; i < 6; i++)                          // 6 bánh chịu nặng
                box(tracks, 240, 240, side + 1, -15, -38 + i * 13, 8, 11, 11);
        }
        box(tracks, 0, 340, -28, -20, -42, 1, 8, 84);
        box(tracks, 0, 340, 27, -20, -42, 1, 8, 84);
        root.addOrReplaceChild("tracks", tracks, PartPose.ZERO);

        // Tháp pháo
        CubeListBuilder top = CubeListBuilder.create();
        box(top, 0, 440, -18, -10, -16, 36, 10, 32);
        box(top, 140, 440, -12, -13, -12, 24, 3, 26);
        box(top, 250, 440, -15, -9, 16, 30, 8, 9);       // giỏ sau tháp
        box(top, 340, 440, 4, -17, 0, 10, 4, 10);        // cửa trưởng xe
        box(top, 390, 440, 8, -21, 0, 2, 3, 12);         // súng máy 12.7mm
        box(top, 430, 440, -12, -17, -4, 6, 4, 6);       // kính ngắm
        box(top, 470, 440, -14, -32, 12, 1, 19, 1);      // ăng ten
        for (int i = 0; i < 3; i++) {                    // giáp phản ứng nổ Kontakt-5
            box(top, 200, 350, -18 + i * 4, -9, -22 + i, 7, 7, 6);
            box(top, 200, 350, 11 - i * 4, -9, -22 + i, 7, 7, 6);
            box(top, 240, 350, -21, -8, -10 + i * 6, 3, 5, 4); // ống phóng khói
            box(top, 240, 350, 18, -8, -10 + i * 6, 3, 5, 4);
        }
        box(top, 270, 350, -9, -8, -19, 4, 4, 3);        // đèn Shtora (mắt đỏ)
        box(top, 270, 350, 5, -8, -19, 4, 4, 3);
        PartDefinition turret = root.addOrReplaceChild("turret", top, PartPose.offset(0, -20, -4));

        // Nòng pháo 125mm
        CubeListBuilder barrel = CubeListBuilder.create();
        box(barrel, 300, 340, -4, -3, -6, 8, 6, 6);      // giáp che nòng
        box(barrel, 340, 210, -1.5F, -1.5F, -68, 3, 3, 62);
        box(barrel, 330, 340, -2.5F, -2.5F, -44, 5, 5, 12); // ống hút khói
        box(barrel, 370, 340, -2, -2, -70, 4, 4, 3);     // đầu nòng
        turret.addOrReplaceChild("gun", barrel, PartPose.offset(0, -5, -16));

        return LayerDefinition.create(mesh, 512, 512);
    }

    public void aim(float yawDeg, float pitchDeg) {
        turret.yRot = yawDeg * ((float) Math.PI / 180F);
        gun.xRot = pitchDeg * ((float) Math.PI / 180F);
    }

    @Override
    public void setupAnim(TankEntity e, float a, float b, float c, float d, float f) {}

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float r, float g, float bl, float alpha) {
        root.render(pose, buffer, light, overlay, r, g, bl, alpha);
    }
}
