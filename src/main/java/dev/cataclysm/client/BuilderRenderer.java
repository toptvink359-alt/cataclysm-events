package dev.cataclysm.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cataclysm.Builder;
import dev.cataclysm.CataclysmMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Строитель: человеческая модель в жилете и жёлтой каске. */
public class BuilderRenderer extends HumanoidMobRenderer<Builder, HumanoidModel<Builder>> {
    private static final ResourceLocation SKIN = new ResourceLocation(CataclysmMod.ID, "textures/entity/builder.png");
    private static final ResourceLocation WHITE = new ResourceLocation(CataclysmMod.ID, "textures/entity/white.png");

    public BuilderRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
        addLayer(new Helmet(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Builder entity) { return SKIN; }

    private static final class Helmet extends RenderLayer<Builder, HumanoidModel<Builder>> {
        Helmet(RenderLayerParent<Builder, HumanoidModel<Builder>> parent) { super(parent); }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Builder e, float swing, float amount,
                           float partial, float age, float yaw, float pitch) {
            if (e.isInvisible()) return;
            pose.pushPose();
            getParentModel().head.translateAndRotate(pose); // в модели ось Y смотрит вниз
            VertexConsumer out = buffers.getBuffer(RenderType.entitySolid(WHITE));
            BombRenderer.box(pose, out, -0.29f, -0.64f, -0.29f, 0.29f, -0.45f, 0.29f, 0xF5C518, light);
            BombRenderer.box(pose, out, -0.34f, -0.45f, -0.38f, 0.34f, -0.40f, 0.34f, 0xE0B010, light);
            pose.popPose();
        }
    }
}
