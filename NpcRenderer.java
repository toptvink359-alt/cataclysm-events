package dev.cataclysm.client;

import dev.cataclysm.CataclysmMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

import java.util.function.ToIntFunction;

public class NpcRenderer<T extends Mob> extends HumanoidMobRenderer<T, HumanoidModel<T>> {
    private final String name;
    private final ToIntFunction<T> variant;

    NpcRenderer(EntityRendererProvider.Context context, String name, ToIntFunction<T> variant) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
        this.name = name;
        this.variant = variant;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return new ResourceLocation(CataclysmMod.ID,
                "textures/entity/" + name + "_" + Math.floorMod(variant.applyAsInt(entity), 3) + ".png");
    }
}
