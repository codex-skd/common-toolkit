package com.skd.commontoolkit.registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import com.skd.commontoolkit.CommonToolkit;
import com.skd.commontoolkit.block_entity.TickingBlockEntity;
import com.skd.commontoolkit.block_entity.TickingBlockEntityType;
import com.skd.commontoolkit.block_entity.TickingBlockEntityType.TickSide;
import com.skd.commontoolkit.menu.MenuUtil;
import com.skd.commontoolkit.menu.MenuUtil.PosFactory;
import com.skd.commontoolkit.util.DeferredSet;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.predicates.DataComponentPredicate;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityType.EntityFactory;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.MenuType.MenuSupplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.BlockEntitySupplier;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.NewRegistryEvent;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryBuilder;
import net.minecraftforge.registries.RegistryObject;

/**
 * Helper class that acts as a single point of entry for deferred registration of all registry entries.
 * <p>
 * Provides methods for the most common types of objects, as well as {@link #custom(String, ResourceKey, Supplier)} for other types.
 * <p>
 * Registration factories will only be invoked during registration for the target registry, using the same semantics of {@link DeferredRegister}.
 */
public class DeferredHelper {

    /**
     * Fake resource key for the root registry, used to hold {@link Registry registries} in {@link #objects} until the {@link NewRegistryEvent}.
     */
    protected static final ResourceKey<? extends Registry<?>> ROOT_REGISTRY_KEY = ResourceKey.createRegistryKey(Registries.ROOT_REGISTRY_NAME);

    protected final Map<RegistryBuilder<?>, ResourceKey<? extends Registry<?>>> pendingBuilders = new HashMap<>();
    protected final Map<ResourceKey<? extends Registry<?>>, Supplier<IForgeRegistry<?>>> builtRegistries = new HashMap<>();
    protected final String modid;
    protected final Map<ResourceKey<? extends Registry<?>>, List<Registrar<?>>> objects;
    protected final Map<ResourceKey<? extends Registry<?>>, List<Holder<?>>> resolvedObjects;

    /**
     * Creates a new DeferredHelper. DeferredHelpers must be registered to the mod bus group via {@link BusGroup#register(java.lang.invoke.MethodHandles.Lookup, Object)}
     *
     * @param modid The modid of the owning mod.
     * @return A new DeferredHelper.
     */
    public static DeferredHelper create(String modid) {
        return new DeferredHelper(modid);
    }

    protected DeferredHelper(String modid) {
        this.modid = modid;
        this.objects = new IdentityHashMap<>();
        this.resolvedObjects = new IdentityHashMap<>();
    }

    /**
     * Creates and returns a {@link Registry} in the current {@link #modid} with the given {@code registryPath}.
     * <p>
     * The registry will be created during the {@link NewRegistryEvent}.
     *
     * @param registryPath The path of the resource location for the new registry.
     * @param config       A registry builder config.
     * @return A supplier for the newly created registry.
     */
    @SuppressWarnings("unchecked")
    public <T> Supplier<IForgeRegistry<T>> registry(String registryPath, UnaryOperator<RegistryBuilder<T>> config) {
        ResourceKey<? extends Registry<T>> registryKey = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(this.modid, registryPath));
        RegistryBuilder<T> builder = config.apply(new RegistryBuilder<>());
        this.pendingBuilders.put(builder, registryKey);
        return () -> (IForgeRegistry<T>) this.builtRegistries.get(registryKey).get();
    }

    /**
     * Registers a {@link Block} using a supplier.
     */
    public <T extends Block> RegistryObject<T> block(String path, Supplier<T> factory) {
        this.register(path, Registries.BLOCK, factory);
        return RegistryObject.create(Identifier.fromNamespaceAndPath(this.modid, path), Registries.BLOCK, this.modid);
    }

    /**
     * Registers a {@link Block} with a reference to its constructor, configuring a new {@link Block.Properties} instance with the supplied operator.
     */
    public <T extends Block> RegistryObject<T> block(String path, Function<Block.Properties, T> ctor, UnaryOperator<Block.Properties> properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(this.modid, path));
        return this.block(path, () -> ctor.apply(properties.apply(Block.Properties.of()).setId(key)));
    }

    /**
     * Registers a {@link Fluid} using a supplier.
     */
    public <T extends Fluid> RegistryObject<T> fluid(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.FLUID, factory);
    }

    /**
     * Registers an {@link Item} using a supplier.
     */
    public <T extends Item> RegistryObject<T> item(String path, Supplier<T> factory) {
        this.register(path, Registries.ITEM, factory);
        return RegistryObject.create(Identifier.fromNamespaceAndPath(this.modid, path), Registries.ITEM, this.modid);
    }

    /**
     * Registers an {@link Item} with a reference to its constructor, configuring a new {@link Item.Properties} instance with the supplied operator.
     */
    public <T extends Item> RegistryObject<T> item(String path, Function<Item.Properties, T> ctor, UnaryOperator<Item.Properties> properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(this.modid, path));
        return item(path, () -> ctor.apply(properties.apply(new Item.Properties()).setId(key)));
    }

    /**
     * Registers an {@link Item} with a reference to its constructor, using a default {@link Item.Properties} instance.
     */
    public <T extends Item> RegistryObject<T> item(String path, Function<Item.Properties, T> ctor) {
        return item(path, ctor, UnaryOperator.identity());
    }

    /**
     * Registers a subclass of {@link BlockItem} given a target block, the constructor, and an {@link Item.Properties} factory.
     */
    public <T extends BlockItem> RegistryObject<T> blockItem(String path, Holder<Block> block, BiFunction<Block, Item.Properties, T> ctor, UnaryOperator<Item.Properties> properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(this.modid, path));
        return item(path, () -> ctor.apply(block.value(), properties.apply(new Item.Properties().useBlockDescriptionPrefix()).setId(key)));
    }

    /**
     * Registers a {@link BlockItem} given a target block and an {@link Item.Properties} factory.
     */
    public RegistryObject<BlockItem> blockItem(String path, Holder<Block> block, UnaryOperator<Item.Properties> properties) {
        return blockItem(path, block, BlockItem::new, properties);
    }

    /**
     * Registers a {@link BlockItem} given a target block, using a default {@link Item.Properties} instance.
     */
    public RegistryObject<BlockItem> blockItem(String path, Holder<Block> block) {
        return blockItem(path, block, UnaryOperator.identity());
    }

    /**
     * Registers a {@link MobEffect} using a supplier.
     */
    public <T extends MobEffect> RegistryObject<T> effect(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.MOB_EFFECT, factory);
    }

    /**
     * Registers a {@link SoundEvent} using a supplier.
     */
    public RegistryObject<SoundEvent> sound(String path, Supplier<SoundEvent> factory) {
        return this.registerDH(path, Registries.SOUND_EVENT, factory);
    }

    /**
     * Immediately creates and stages for registration a {@link SoundEvent} using the given path via {@link SoundEvent#createVariableRangeEvent}.
     */
    public SoundEvent sound(String path) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(this.modid, path));
        this.sound(path, () -> sound);
        return sound;
    }

    /**
     * Registers a {@link Potion} using a supplier.
     */
    public <T extends Potion> RegistryObject<T> potion(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.POTION, factory);
    }

    /**
     * Registers a {@link Potion} containing only one mob effect, with the language key of the underlying mob effect.
     */
    public RegistryObject<Potion> singlePotion(String path, Supplier<MobEffectInstance> factory) {
        return this.registerDH(path, Registries.POTION, () -> {
            MobEffectInstance inst = factory.get();
            Identifier key = BuiltInRegistries.MOB_EFFECT.getKey(inst.getEffect().value());
            return new Potion(key.toLanguageKey(), inst);
        });
    }

    /**
     * Registers a {@link Potion} containing multiple mob effects, with a language key automatically generated from the path.
     */
    public RegistryObject<Potion> multiPotion(String path, Supplier<List<MobEffectInstance>> factory) {
        String key = Identifier.fromNamespaceAndPath(this.modid, path).toLanguageKey("potion");
        return this.registerDH(path, Registries.POTION, () -> new Potion(key, factory.get().toArray(new MobEffectInstance[0])));
    }

    /**
     * Registers an {@link EntityType} using a supplier.
     */
    public <U extends Entity, T extends EntityType<U>> RegistryObject<T> entity(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.ENTITY_TYPE, factory);
    }

    /**
     * Registers an {@link EntityType} given the {@link EntityFactory}, {@link MobCategory}, and a function to configure the type.
     */
    public <T extends Entity> RegistryObject<EntityType<T>> entity(String path, EntityFactory<T> factory, MobCategory category, UnaryOperator<EntityType.Builder<T>> op) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(this.modid, path));
        return this.entity(path, () -> op.apply(EntityType.Builder.of(factory, category)).build(key));
    }

    /**
     * Registers a {@link BlockEntityType} given the {@link BlockEntitySupplier} and a supplier to the set of valid blocks.
     */
    public <T extends BlockEntity> RegistryObject<BlockEntityType<T>> blockEntity(String path, BlockEntitySupplier<T> factory, Supplier<Set<Block>> validBlocks) {
        return this.registerDH(path, Registries.BLOCK_ENTITY_TYPE, () -> new BlockEntityType<T>(factory, validBlocks.get()));
    }

    /**
     * Registers a {@link BlockEntityType} given the {@link BlockEntitySupplier} and a vararg array of valid blocks.
     * <p>
     * Immediately constructs the {@link BlockEntityType} and returns it. Registration is deferred until the appropriate time. The set of valid blocks will not
     * attempt to be resolved until registration.
     */
    @SafeVarargs
    public final <T extends BlockEntity> BlockEntityType<T> blockEntity(String path, BlockEntitySupplier<T> factory, Holder<Block>... validBlocks) {
        unfreezeBETypeRegistry();
        BlockEntityType<T> type = new BlockEntityType<>(factory, new DeferredSet<>(() -> Arrays.stream(validBlocks).map(Holder::value).collect(Collectors.toSet())));
        this.register(path, Registries.BLOCK_ENTITY_TYPE, () -> {
            // NeoForge-only getValidBlocks() helper is not available on Forge 26.1.2
            return type;
        });
        return type;
    }

    /**
     * Registers a {@link TickingBlockEntityType} for a {@link TickingBlockEntity} given the {@link BlockEntitySupplier}, the target {@link TickSide}, and a vararg
     * array of valid blocks.
     * <p>
     * Immediately constructs the {@link BlockEntityType} and returns it. Registration is deferred until the appropriate time. The set of valid blocks will not
     * attempt to be resolved until registration.
     */
    @SafeVarargs
    public final <T extends BlockEntity & TickingBlockEntity> TickingBlockEntityType<T> tickingBlockEntity(String path, BlockEntitySupplier<T> factory, TickSide side, Holder<Block>... validBlocks) {
        unfreezeBETypeRegistry();
        TickingBlockEntityType<T> type = new TickingBlockEntityType<>(factory, new DeferredSet<>(() -> Arrays.stream(validBlocks).map(Holder::value).collect(Collectors.toSet())), side);
        this.register(path, Registries.BLOCK_ENTITY_TYPE, () -> {
            // NeoForge-only getValidBlocks() helper is not available on Forge 26.1.2
            return type;
        });
        return type;
    }

    /**
     * Registers a {@link ParticleType} using a supplier.
     */
    public <U extends ParticleOptions, T extends ParticleType<U>> RegistryObject<T> particle(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.PARTICLE_TYPE, factory);
    }

    /**
     * Registers a {@link SimpleParticleType}.
     */
    public SimpleParticleType simpleParticle(String path, boolean overrideLimit) {
        var type = new SimpleParticleType(overrideLimit);
        this.register(path, Registries.PARTICLE_TYPE, () -> type);
        return type;
    }

    /**
     * Registers a {@link ParticleType} with custom serialization. Both the codec and stream codec must be provided.
     */
    public <T extends ParticleOptions> ParticleType<T> particle(String path, boolean overrideLimit, Function<ParticleType<T>, MapCodec<T>> codec,
        Function<ParticleType<T>, StreamCodec<? super RegistryFriendlyByteBuf, T>> streamCodec) {
        var type = new ParticleType<T>(overrideLimit){

            @Override
            public MapCodec<T> codec() {
                return codec.apply(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec.apply(this);
            }

        };

        this.register(path, Registries.PARTICLE_TYPE, () -> type);
        return type;
    }

    /**
     * Registers a {@link MenuType} using a supplier.
     */
    public <U extends AbstractContainerMenu, T extends MenuType<U>> T menuType(String path, T type) {
        this.register(path, Registries.MENU, () -> type);
        return type;
    }

    /**
     * Registers a {@link MenuType} for the provided {@link MenuSupplier}.
     */
    public <T extends AbstractContainerMenu> MenuType<T> menu(String path, MenuSupplier<T> factory) {
        return this.menuType(path, MenuUtil.type(factory));
    }

    /**
     * Registers a {@link MenuType} for the provided {@link PosFactory}.
     */
    public <T extends AbstractContainerMenu> MenuType<T> menuWithPos(String path, PosFactory<T> factory) {
        return this.menuType(path, MenuUtil.posType(factory));
    }

    /**
     * Registers a {@link MenuType} for the provided {@link IContainerFactory}.
     */
    public <T extends AbstractContainerMenu> MenuType<T> menuWithData(String path, IContainerFactory<T> factory) {
        return this.menuType(path, MenuUtil.bufType(factory));
    }

    /**
     * Registers a {@link RecipeType} using a supplier.
     */
    public <C extends RecipeInput, U extends Recipe<C>, T extends RecipeType<U>> RegistryObject<T> recipe(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.RECIPE_TYPE, factory);
    }

    /**
     * Registers a {@link RecipeType} using {@link RecipeType#simple(Identifier)}.
     * <p>
     * Immediately constructs the {@link RecipeType} and returns it. Registration is deferred until the appropriate time.
     */
    public <C extends RecipeInput, U extends Recipe<C>> RecipeType<U> recipe(String path) {
        RecipeType<U> type = RecipeType.simple(Identifier.fromNamespaceAndPath(this.modid, path));
        this.recipe(path, () -> type);
        return type;
    }

    /**
     * Registers a {@link RecipeSerializer} using a supplier.
     */
    public <I extends RecipeInput, R extends Recipe<I>> RegistryObject<RecipeSerializer<R>> recipeSerializer(String path, Supplier<RecipeSerializer<R>> factory) {
        return this.registerDH(path, Registries.RECIPE_SERIALIZER, factory);
    }

    /**
     * Registers an {@link Attribute} using a supplier.
     */
    public <T extends Attribute> RegistryObject<T> attribute(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.ATTRIBUTE, factory);
    }

    /**
     * Registers a {@link RangedAttribute}.
     */
    public RegistryObject<RangedAttribute> rangedAttribute(String path, double defaultValue, double min, double max) {
        String key = Identifier.fromNamespaceAndPath(this.modid, path).toLanguageKey("attribute");
        return this.attribute(path, () -> new RangedAttribute(key, defaultValue, min, max));
    }

    /**
     * Registers a {@link StatType} using a supplier.
     */
    public <S, U extends StatType<S>, T extends StatType<U>> RegistryObject<T> stat(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.STAT_TYPE, factory);
    }

    /**
     * Creates a custom stat with the given path and formatter.<br>
     * Calling {@link StatType#get} on {@link Stats#CUSTOM} is required for full registration, for some reason.
     *
     * @see Stats#makeCustomStat
     */
    public Identifier customStat(String path, StatFormatter formatter) {
        Identifier id = Identifier.fromNamespaceAndPath(this.modid, path);
        this.register(path, Registries.CUSTOM_STAT, () -> id, key -> {
            Stats.CUSTOM.get(key, formatter);
        });
        return id;
    }

    /**
     * Registers a {@link Feature} using a supplier.
     */
    public <U extends FeatureConfiguration, T extends Feature<U>> RegistryObject<T> feature(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.FEATURE, factory);
    }

    /**
     * Registers a {@link CreativeModeTab} that is configured with the supplied operator.
     */
    public RegistryObject<CreativeModeTab> creativeTab(String path, UnaryOperator<CreativeModeTab.Builder> operator) {
        return this.registerDH(path, Registries.CREATIVE_MODE_TAB, () -> operator.apply(CreativeModeTab.builder()).build());
    }

    /**
     * Registers an {@linkplain DataComponentType enchantment effect component} that is configured with the supplied operator.
     * <p>
     * Immediately constructs the {@link DataComponentType} and returns it. Registration is deferred until the appropriate time.
     */
    public <T> DataComponentType<T> enchantmentEffect(String path, UnaryOperator<DataComponentType.Builder<T>> operator) {
        DataComponentType<T> type = operator.apply(DataComponentType.builder()).build();
        this.register(path, Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, () -> type);
        return type;
    }

    /**
     * Registers a {@link DataComponentType} that is configured with the supplied operator.
     * <p>
     * Immediately constructs the {@link DataComponentType} and returns it. Registration is deferred until the appropriate time.
     */
    public <T> DataComponentType<T> component(String path, UnaryOperator<DataComponentType.Builder<T>> operator) {
        DataComponentType<T> type = operator.apply(DataComponentType.builder()).build();
        this.register(path, Registries.DATA_COMPONENT_TYPE, () -> type);
        return type;
    }

    // NeoForge-only feature, not available on Forge 26.1.2
    // (data attachments AttachmentType/IAttachmentHolder have no Forge equivalent)

    /**
     * Registers a {@link LootPoolEntryType} and returns it.
     */
    public <T extends LootPoolEntryContainer> MapCodec<T> lootPoolEntry(String path, MapCodec<T> codec) {
        this.register(path, Registries.LOOT_POOL_ENTRY_TYPE, () -> codec);
        return codec;
    }

    /**
     * Registers a codec for an {@link IGlobalLootModifier} and returns it.
     */
    public <T extends IGlobalLootModifier> MapCodec<T> lootModifier(String path, MapCodec<T> codec) {
        this.register(path, ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, () -> codec);
        return codec;
    }

    /**
     * Registers a codec for a {@link LootItemCondition} and returns the new {@link LootItemConditionType}.
     */
    public <T extends LootItemCondition> MapCodec<T> lootCondition(String path, MapCodec<T> codec) {
        this.register(path, Registries.LOOT_CONDITION_TYPE, () -> codec);
        return codec;
    }

    /**
     * Registers an {@link IIngredientSerializer} and returns it.
     */
    public <T extends Ingredient> IIngredientSerializer<T> ingredient(String path, IIngredientSerializer<T> serializer) {
        this.register(path, ForgeRegistries.Keys.INGREDIENT_SERIALIZERS, () -> serializer);
        return serializer;
    }

    /**
     * Registers a {@link CriterionTrigger} and returns it.
     */
    public <T extends CriterionTrigger<?>> T criteriaTrigger(String path, T trigger) {
        this.register(path, Registries.TRIGGER_TYPE, () -> trigger);
        return trigger;
    }

    /**
     * Registers an {@link ItemSubPredicate.Type} and returns it.
     */
    public <T extends DataComponentPredicate> DataComponentPredicate.Type<T> componentPredicate(String path, Codec<T> codec) {
        DataComponentPredicate.Type<T> type = new DataComponentPredicate.ConcreteType<>(codec);
        this.register(path, Registries.DATA_COMPONENT_PREDICATE_TYPE, () -> type);
        return type;
    }

    /**
     * Registers a codec for a {@link StructureProcessor} and returns it.
     * <p>
     * In the 26.1.2 API the {@link StructureProcessorType} registry holds {@code StructureProcessorType} instances that wrap the codec.
     */
    public <T extends StructureProcessor> MapCodec<T> structureProcessor(String path, MapCodec<T> codec) {
        StructureProcessorType<T> type = () -> codec;
        this.register(path, Registries.STRUCTURE_PROCESSOR, () -> type);
        return codec;
    }

    // NeoForge-only feature, not available on Forge 26.1.2
    // (DataMapType / RegisterDataMapTypesEvent have no Forge equivalent)

    /**
     * Registers a custom object to the target registry using a supplier.
     * <p>
     * This method must have a different name than {@link #custom(String, ResourceKey, T)} to resolve generic inference issues with javac.
     */
    public <R, T extends R> RegistryObject<T> customDH(String path, ResourceKey<? extends Registry<R>> registry, Supplier<T> factory) {
        return this.registerDH(path, registry, factory);
    }

    /**
     * Stages a custom object for registration to the target registry.
     * <p>
     * This method should be preferred over {@link #custom(String, ResourceKey, Supplier)} when the object's creation does not need to be deferred.
     */
    public <R, T extends R> T custom(String path, ResourceKey<? extends Registry<R>> registry, T object) {
        this.register(path, registry, () -> object);
        return object;
    }

    /**
     * Returns a list of all objects for a given registry that were registered by this {@link DeferredHelper}.
     * <p>
     * If registration for the target registry has not happened yet, this list will be empty.
     */
    @ApiStatus.Experimental
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <R> List<Holder<R>> getRegisteredObjects(ResourceKey<? extends Registry<R>> key) {
        return (List) Collections.unmodifiableList(this.resolvedObjects.getOrDefault(key, List.of()));
    }

    /**
     * Stages the supplier for registration without creating a {@link RegistryObject}.
     */
    protected <R, T extends R> void register(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory, @Nullable Consumer<T> callback) {
        List<Registrar<?>> registrars = this.objects.computeIfAbsent(regKey, k -> new ArrayList<>());
        Identifier id = Identifier.fromNamespaceAndPath(this.modid, path);
        registrars.add(new Registrar<>(id, factory, callback));
    }

    /**
     * Stages the supplier for registration without creating a {@link RegistryObject}.
     */
    protected <R, T extends R> void register(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory) {
        this.register(path, regKey, factory, null);
    }

    /**
     * Stages the supplier for registration and creates a {@link RegistryObject} pointing to it.
     */
    protected <R, T extends R> RegistryObject<T> registerDH(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory) {
        this.register(path, regKey, factory);
        return RegistryObject.create(Identifier.fromNamespaceAndPath(this.modid, path), regKey, this.modid);
    }

    @SubscribeEvent
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void register(RegisterEvent e) {
        Registry registry = e.getVanillaRegistry();
        for (Registrar<?> registrar : this.objects.getOrDefault(e.getRegistryKey(), Collections.emptyList())) {
            try {
                Object obj = registrar.factory.get();
                Registry.register(registry, registrar.id, obj);
                this.resolvedObjects.computeIfAbsent(e.getRegistryKey(), k -> new ArrayList<>()).add(registry.wrapAsHolder(obj));
                if (registrar.callback != null) {
                    ((Registrar) registrar).callback.accept(obj);
                }
            }
            catch (Throwable ex) {
                CommonToolkit.LOGGER.error("Exception thrown during registration of {}", registrar.id);
                throw ex;
            }
        }
        this.objects.remove(e.getRegistryKey());
    }

    @SubscribeEvent
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void registerRegistries(NewRegistryEvent e) {
        for (Map.Entry<RegistryBuilder<?>, ResourceKey<? extends Registry<?>>> entry : this.pendingBuilders.entrySet()) {
            Supplier<?> supplier = e.create((RegistryBuilder) entry.getKey());
            this.builtRegistries.put(entry.getValue(), (Supplier<IForgeRegistry<?>>) supplier);
        }
        this.pendingBuilders.clear();
    }

    // NeoForge-only feature, not available on Forge 26.1.2

    /**
     * BE Types have an intrusive holder, so on top of {@link DeferredSet}, we also need to unfreeze the registry to construct them.
     */
    @SuppressWarnings("deprecation")
    private static void unfreezeBETypeRegistry() {
        ((MappedRegistry<BlockEntityType<?>>) BuiltInRegistries.BLOCK_ENTITY_TYPE).unfreeze();
    }

    protected static record Registrar<T>(Identifier id, Supplier<T> factory, @Nullable Consumer<T> callback) {
        protected Registrar(Identifier id, Supplier<T> factory) {
            this(id, factory, null);
        }
    }

}
