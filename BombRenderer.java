package dev.cataclysm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.cataclysm.BombEntity;
import dev.cataclysm.BombType;
import dev.cataclysm.CataclysmMod;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Ракета из примитивов: корпус, цветной пояс, нос и четыре стабилизатора. */
public class BombRenderer extends EntityRenderer<BombEntity> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(CataclysmMod.ID, "textures/entity/white.png");

    public BombRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(BombEntity entity) { return TEXTURE; }

    @Override
    public void render(BombEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 v = e.getDeltaMovement();
        BombType type = e.bombType();
        float scale = e.isSub() ? 0.4f : type == BombType.HEAVY ? 2.4f : 1.2f;
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        if (v.lengthSqr() > 1e-6) {
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(v.x, v.z)));
            pose.mulPose(Axis.XP.rotation((float) Math.acos(v.y / v.length()))); // ось Y смотрит по полёту
        }
        pose.mulPose(Axis.YP.rotationDegrees((e.tickCount + partial) * 12));
        pose.scale(scale, scale, scale);
        VertexConsumer out = buffers.getBuffer(RenderType.entitySolid(TEXTURE));
        box(pose, out, -0.2f, -0.8f, -0.2f, 0.2f, 0.6f, 0.2f, 0x505860, light);
        box(pose, out, -0.22f, 0.15f, -0.22f, 0.22f, 0.35f, 0.22f, type.color, light);
        box(pose, out, -0.14f, 0.6f, -0.14f, 0.14f, 0.85f, 0.14f, type.color, light);
        box(pose, out, -0.45f, -0.85f, -0.03f, 0.45f, -0.45f, 0.03f, 0x303030, light);
        box(pose, out, -0.03f, -0.85f, -0.45f, 0.03f, -0.45f, 0.45f, 0x303030, light);
        box(pose, out, -0.12f, -0.98f, -0.12f, 0.12f, -0.8f, 0.12f, 0xFF9020, 0xF000F0);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    private static void box(PoseStack pose, VertexConsumer out, float x1, float y1, float z1,
                            float x2, float y2, float z2, int color, int light) {
        quad(pose, out, color, light, 0, -1, 0, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(pose, out, color, light, 0, 1, 0, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
        quad(pose, out, color, light, 0, 0, -1, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);
        quad(pose, out, color, light, 0, 0, 1, x2, y1, z2, x2, y2, z2, x1, y2, z2, x1, y1, z2);
        quad(pose, out, color, light, -1, 0, 0, x1, y1, z2, x1, y2, z2, x1, y2, z1, x1, y1, z1);
        quad(pose, out, color, light, 1, 0, 0, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);
    }

    private static void quad(PoseStack pose, VertexConsumer out, int color, int light,
                             float nx, float ny, float nz, float... p) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i < 4; i++) {
            out.vertex(m, p[i * 3], p[i * 3 + 1], p[i * 3 + 2])
                    .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255)
                    .uv(i < 2 ? 0 : 1, i == 1 || i == 2 ? 1 : 0)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(n, nx, ny, nz)
                    .endVertex();
        }
    }
}
