package dev.cataclysm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.cataclysm.CataclysmMod;
import dev.cataclysm.DroneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Беспилотник самолётного типа: фюзеляж, крылья, хвост и толкающий винт. */
public class DroneRenderer extends EntityRenderer<DroneEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(CataclysmMod.ID, "textures/entity/white.png");

    public DroneRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(DroneEntity entity) { return TEXTURE; }

    @Override
    public void render(DroneEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 v = e.getDeltaMovement();
        pose.pushPose();
        pose.translate(0, 0.3, 0);
        if (v.lengthSqr() > 1e-6) {
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(v.x, v.z)));
            pose.mulPose(Axis.XP.rotation((float) -Math.asin(v.y / v.length()))); // нос (ось Z) по полёту
        }
        VertexConsumer out = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        BombRenderer.box(pose, out, -0.14f, -0.14f, -0.7f, 0.14f, 0.14f, 0.7f, 0x707868, light);
        BombRenderer.box(pose, out, -1.3f, 0f, -0.15f, 1.3f, 0.05f, 0.2f, 0x5A6252, light);
        BombRenderer.box(pose, out, -0.5f, 0f, -0.75f, 0.5f, 0.04f, -0.55f, 0x5A6252, light);
        BombRenderer.box(pose, out, -0.03f, 0.1f, -0.75f, 0.03f, 0.45f, -0.55f, 0x404838, light);
        BombRenderer.box(pose, out, -0.07f, -0.07f, 0.7f, 0.07f, 0.07f, 0.85f, 0xD03020, 0xF000F0);
        pose.translate(0, 0, -0.78);
        pose.mulPose(Axis.ZP.rotationDegrees((e.tickCount + partial) * 70));
        BombRenderer.box(pose, out, -0.45f, -0.04f, -0.02f, 0.45f, 0.04f, 0.02f, 0x202020, light);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
