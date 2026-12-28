package dev.cataclysm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.cataclysm.CataclysmMod;
import dev.cataclysm.SupplyTruck;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Фургон из прямоугольников: кузов, кабина, крест и колёса. */
public class TruckRenderer extends EntityRenderer<SupplyTruck> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(CataclysmMod.ID, "textures/entity/white.png");

    public TruckRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(SupplyTruck entity) { return TEXTURE; }

    @Override
    public void render(SupplyTruck e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        VertexConsumer out = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        BombRenderer.box(pose, out, -1.0f, 0.5f, -1.5f, 1.0f, 2.3f, 0.6f, 0xE8E8E0, light);
        BombRenderer.box(pose, out, -0.95f, 0.5f, 0.65f, 0.95f, 1.8f, 1.6f, 0x3870B0, light);
        BombRenderer.box(pose, out, -0.85f, 1.2f, 1.6f, 0.85f, 1.65f, 1.62f, 0x90C8E0, light);
        for (float x : new float[]{-1.02f, 1.0f}) {
            BombRenderer.box(pose, out, x, 1.2f, -0.7f, x + 0.02f, 1.5f, 0.2f, 0x30A048, light);
            BombRenderer.box(pose, out, x, 0.9f, -0.4f, x + 0.02f, 1.8f, -0.1f, 0x30A048, light);
        }
        for (float x : new float[]{-1.1f, 0.75f}) {
            for (float z : new float[]{-1.2f, 0.85f}) {
                BombRenderer.box(pose, out, x, 0f, z, x + 0.35f, 0.6f, z + 0.55f, 0x202020, light);
            }
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }
}
