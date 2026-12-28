package dev.cataclysm;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(CataclysmMod.ID)
public class CataclysmMod {
    public static final String ID = "cataclysm";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ID);
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ID);

    public static final RegistryObject<EntityType<BombEntity>> BOMB = ENTITIES.register("bomb", () ->
            EntityType.Builder.<BombEntity>of(BombEntity::new, MobCategory.MISC)
                    .sized(1f, 1f).clientTrackingRange(16).updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true).noSave().build("bomb"));

    public static final RegistryObject<SimpleParticleType> SMOKE = particle("smoke_trail");
    public static final RegistryObject<SimpleParticleType> FLASH = particle("blast_flash");
    public static final RegistryObject<SimpleParticleType> REPAIR = particle("repair_spark");

    public static final RegistryObject<SoundEvent> ALARM_START = sound("alarm_start");
    public static final RegistryObject<SoundEvent> SIREN_LOOP = sound("siren_loop");
    public static final RegistryObject<SoundEvent> STREET_THREAT = sound("street_threat");
    public static final RegistryObject<SoundEvent> IODINE_USE = sound("iodine_use");
    public static final RegistryObject<SoundEvent> WHISTLE = sound("whistle");
    public static final RegistryObject<SoundEvent> BLAST = sound("blast");
    public static final RegistryObject<SoundEvent> HEAVY_BLAST = sound("heavy_blast");
    public static final RegistryObject<SoundEvent> POP = sound("cluster_pop");
    public static final RegistryObject<SoundEvent> CHIME = sound("repair_chime");
    public static final RegistryObject<SoundEvent> ALL_CLEAR = sound("all_clear");

    public static final RegistryObject<Block> SCORCH_FIRE = BLOCKS.register("scorch_fire", () ->
            new ScorchFireBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).replaceable()
                    .noCollission().instabreak().noLootTable().lightLevel(s -> 14)));

    public static final RegistryObject<MobEffect> CONTAMINATION = EFFECTS.register("contamination", ContaminationEffect::new);

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);

    public static final RegistryObject<EntityType<AidWorker>> AID_WORKER = ENTITIES.register("aid_worker", () ->
            EntityType.Builder.<AidWorker>of(AidWorker::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("aid_worker"));
    public static final RegistryObject<EntityType<Marauder>> MARAUDER = ENTITIES.register("marauder", () ->
            EntityType.Builder.<Marauder>of(Marauder::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("marauder"));

    public static final RegistryObject<Item> IODINE = ITEMS.register("iodine", () -> new SurvivalItem(SurvivalItem.Kind.IODINE));
    public static final RegistryObject<Item> WATER = ITEMS.register("water_bottle", () -> new SurvivalItem(SurvivalItem.Kind.WATER));
    public static final RegistryObject<Item> AID_EGG = ITEMS.register("aid_worker_spawn_egg", () ->
            new ForgeSpawnEggItem(AID_WORKER, 0xF0F0F0, 0xD02020, new Item.Properties()));
    public static final RegistryObject<Item> MARAUDER_EGG = ITEMS.register("marauder_spawn_egg", () ->
            new ForgeSpawnEggItem(MARAUDER, 0x5A4632, 0x202020, new Item.Properties()));

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final RegistryObject<EntityType<DroneEntity>> DRONE = ENTITIES.register("drone", () ->
            EntityType.Builder.<DroneEntity>of(DroneEntity::new, MobCategory.MISC)
                    .sized(1.2f, 0.6f).clientTrackingRange(16).updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true).noSave().build("drone"));
    public static final RegistryObject<Block> AIR_DEFENSE = BLOCKS.register("air_defense", () ->
            new AirDefenseBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(4f, 1200f).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> AIR_DEFENSE_ITEM = ITEMS.register("air_defense", () ->
            new BlockItem(AIR_DEFENSE.get(), new Item.Properties()));
    public static final RegistryObject<Item> SHRAPNEL = ITEMS.register("shrapnel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ARTILLERY_SIGNAL = ITEMS.register("artillery_signal", () ->
            new SignalItem(BombType.ARTILLERY));
    public static final RegistryObject<Item> DRONE_SIGNAL = ITEMS.register("drone_signal", () ->
            new SignalItem(BombType.DRONE));
    public static final RegistryObject<MobEffect> STUN = EFFECTS.register("stun", StunEffect::new);
    public static final RegistryObject<SoundEvent> DRONE_BUZZ = sound("drone_buzz");

    public static final RegistryObject<Item> DIRTY_WATER = ITEMS.register("dirty_water_bottle", () ->
            new SurvivalItem(SurvivalItem.Kind.DIRTY));
    public static final RegistryObject<Item> FLASK = ITEMS.register("empty_flask", FlaskItem::new);
    public static final RegistryObject<MobEffect> BLEEDING = EFFECTS.register("bleeding", BleedingEffect::new);
    public static final RegistryObject<EntityType<Builder>> BUILDER = ENTITIES.register("builder", () ->
            EntityType.Builder.<Builder>of(Builder::new, MobCategory.MISC)
                    .sized(0.6f, 1.95f).clientTrackingRange(10).build("builder"));
    public static final RegistryObject<EntityType<SupplyTruck>> SUPPLY_TRUCK = ENTITIES.register("supply_truck", () ->
            EntityType.Builder.<SupplyTruck>of(SupplyTruck::new, MobCategory.MISC)
                    .sized(2.4f, 2.2f).clientTrackingRange(10).updateInterval(20).build("supply_truck"));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.cataclysm"))
            .icon(() -> new ItemStack(AIR_DEFENSE_ITEM.get()))
            .displayItems((params, out) -> {
                out.accept(AIR_DEFENSE_ITEM.get());
                out.accept(ARTILLERY_SIGNAL.get());
                out.accept(DRONE_SIGNAL.get());
                out.accept(SHRAPNEL.get());
                out.accept(IODINE.get());
                out.accept(WATER.get());
                out.accept(DIRTY_WATER.get());
                out.accept(FLASK.get());
                out.accept(AID_EGG.get());
                out.accept(MARAUDER_EGG.get());
            }).build());

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(AID_WORKER.get(), AidWorker.attributes().build());
        event.put(MARAUDER.get(), Marauder.attributes().build());
        event.put(BUILDER.get(), Builder.attributes().build());
    }

    private static RegistryObject<SimpleParticleType> particle(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(true));
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    public CataclysmMod() {
        var bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        BLOCKS.register(bus);
        EFFECTS.register(bus);
        ITEMS.register(bus);
        bus.addListener(CataclysmMod::attributes);
        TABS.register(bus);
        bus.addListener(CataclysmConfig::onConfig);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CataclysmConfig.SPEC);
        Network.register();
        MinecraftForge.EVENT_BUS.register(new ServerEvents());
    }
}
