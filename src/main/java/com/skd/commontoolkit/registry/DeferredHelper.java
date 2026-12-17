package com.skd.commontoolkit.registry;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
import com.skd.commontoolkit.menu.IContainerFactory;
import com.skd.commontoolkit.menu.MenuUtil;
import com.skd.commontoolkit.menu.MenuUtil.PosFactory;
import com.skd.commontoolkit.util.DeferredSet;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.Holder;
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

/**
 * Helper class that acts as a single point of entry for deferred registration of all registry entries.
 * <p>
 * Provides methods for the most common types of objects, as well as {@link #custom(String, ResourceKey, Supplier)} for other types.
 * <p>
 * On Fabric, registration happens immediately through {@link Registry#register} rather than through a mod bus event.
 * The returned holders are eagerly resolved but keep the same supplier-style API.
 */
public class DeferredHelper {

    protected final String modid;
    protected final Map<ResourceKey<? extends Registry<?>>, List<Holder<?>>> resolvedObjects;

    /**
     * Creates a new DeferredHelper.
     *
     * @param modid The modid of the owning mod.
     * @return A new DeferredHelper.
     */
    public static DeferredHelper create(String modid) {
        return new DeferredHelper(modid);
    }

    protected DeferredHelper(String modid) {
        this.modid = modid;
        this.resolvedObjects = new IdentityHashMap<>();
    }

    /**
     * Creates and returns a {@link Registry} in the current {@link #modid} with the given {@code registryPath}.
     *
     * @param registryPath The path of the resource location for the new registry.
     * @param config       A registry builder config.
     * @return The newly created registry.
     */
    public <T> Registry<T> registry(String registryPath, UnaryOperator<RegistryBuilder<T>> config) {
        ResourceKey<? extends Registry<T>> registryKey = ResourceKey.createRegistryKey(Identifier.fromNamespaceAndPath(this.modid, registryPath));
        return config.apply(new RegistryBuilder<>(registryKey)).create();
    }

    /**
     * Registers a {@link Block} using a supplier.
     */
    public <T extends Block> DeferredBlock<T> block(String path, Supplier<T> factory) {
        DeferredBlock<T> holder = DeferredBlock.createBlock(Identifier.fromNamespaceAndPath(this.modid, path));
        holder.set(this.register(path, Registries.BLOCK, factory));
        return holder;
    }

    /**
     * Registers a {@link Block} with a reference to its constructor, configuring a new {@link Block.Properties} instance with the supplied operator.
     */
    public <T extends Block> DeferredBlock<T> block(String path, Function<Block.Properties, T> ctor, UnaryOperator<Block.Properties> properties) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(this.modid, path));
        return this.block(path, () -> ctor.apply(properties.apply(Block.Properties.of().setId(key))));
    }

    /**
     * Registers a {@link Fluid} using a supplier.
     */
    public <T extends Fluid> DeferredHolder<Fluid, T> fluid(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.FLUID, factory);
    }

    /**
     * Registers an {@link Item} using a supplier.
     */
    public <T extends Item> DeferredItem<T> item(String path, Supplier<T> factory) {
        DeferredItem<T> holder = DeferredItem.createItem(Identifier.fromNamespaceAndPath(this.modid, path));
        holder.set(this.register(path, Registries.ITEM, factory));
        return holder;
    }

    /**
     * Registers an {@link Item} with a reference to its constructor, configuring a new {@link Item.Properties} instance with the supplied operator.
     */
    public <T extends Item> DeferredItem<T> item(String path, Function<Item.Properties, T> ctor, UnaryOperator<Item.Properties> properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(this.modid, path));
        return item(path, () -> ctor.apply(properties.apply(new Item.Properties().setId(key))));
    }

    /**
     * Registers an {@link Item} with a reference to its constructor, using a default {@link Item.Properties} instance.
     */
    public <T extends Item> DeferredItem<T> item(String path, Function<Item.Properties, T> ctor) {
        return item(path, ctor, UnaryOperator.identity());
    }

    /**
     * Registers a subclass of {@link BlockItem} given a target block, the constructor, and an {@link Item.Properties} factory.
     */
    public <T extends BlockItem> DeferredItem<T> blockItem(String path, Holder<Block> block, BiFunction<Block, Item.Properties, T> ctor, UnaryOperator<Item.Properties> properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(this.modid, path));
        return item(path, () -> ctor.apply(block.value(), properties.apply(new Item.Properties().useBlockDescriptionPrefix()).setId(key)));
    }

    /**
     * Registers a {@link BlockItem} given a target block and an {@link Item.Properties} factory.
     */
    public DeferredItem<BlockItem> blockItem(String path, Holder<Block> block, UnaryOperator<Item.Properties> properties) {
        return blockItem(path, block, BlockItem::new, properties);
    }

    /**
     * Registers a {@link BlockItem} given a target block, using a default {@link Item.Properties} instance.
     */
    public DeferredItem<BlockItem> blockItem(String path, Holder<Block> block) {
        return blockItem(path, block, UnaryOperator.identity());
    }

    /**
     * Registers a {@link MobEffect} using a supplier.
     */
    public <T extends MobEffect> DeferredHolder<MobEffect, T> effect(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.MOB_EFFECT, factory);
    }

    /**
     * Registers a {@link SoundEvent} using a supplier.
     */
    public <T extends SoundEvent> DeferredHolder<SoundEvent, T> sound(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.SOUND_EVENT, factory);
    }

    /**
     * Registers a {@link SoundEvent} using the given path via {@link SoundEvent#createVariableRangeEvent}.
     */
    public DeferredHolder<SoundEvent, SoundEvent> sound(String path) {
        return this.sound(path, () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(this.modid, path)));
    }

    /**
     * Registers a {@link Potion} using a supplier.
     */
    public <T extends Potion> DeferredHolder<Potion, T> potion(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.POTION, factory);
    }

    /**
     * Registers a {@link Potion} containing only one mob effect, with the language key of the underlying mob effect.
     */
    public DeferredHolder<Potion, Potion> singlePotion(String path, Supplier<MobEffectInstance> factory) {
        return this.registerDH(path, Registries.POTION, () -> {
            MobEffectInstance inst = factory.get();
            Identifier key = inst.getEffect().unwrapKey().orElseThrow().identifier();
            return new Potion(key.toLanguageKey(), inst);
        });
    }

    /**
     * Registers a {@link Potion} containing multiple mob effects, with a language key automatically generated from the path.
     */
    public DeferredHolder<Potion, Potion> multiPotion(String path, Supplier<List<MobEffectInstance>> factory) {
        String key = Identifier.fromNamespaceAndPath(this.modid, path).toLanguageKey("potion");
        return this.registerDH(path, Registries.POTION, () -> new Potion(key, factory.get().toArray(new MobEffectInstance[0])));
    }

    /**
     * Registers an {@link EntityType} using a supplier.
     */
    public <U extends Entity, T extends EntityType<U>> DeferredHolder<EntityType<?>, T> entity(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.ENTITY_TYPE, factory);
    }

    /**
     * Registers an {@link EntityType} given the {@link EntityFactory}, {@link MobCategory}, and a function to configure the type.
     */
    public <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> entity(String path, EntityFactory<T> factory, MobCategory category, UnaryOperator<EntityType.Builder<T>> op) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(this.modid, path));
        return this.entity(path, () -> op.apply(EntityType.Builder.of(factory, category)).build(key));
    }

    /**
     * Registers a {@link BlockEntityType} given the {@link BlockEntitySupplier} and a supplier to the set of valid blocks.
     */
    public <T extends BlockEntity> DeferredHolder<BlockEntityType<?>, BlockEntityType<T>> blockEntity(String path, BlockEntitySupplier<T> factory, Supplier<Set<Block>> validBlocks) {
        return this.registerDH(path, Registries.BLOCK_ENTITY_TYPE, () -> new BlockEntityType<T>(factory, validBlocks.get()));
    }

    /**
     * Registers a {@link BlockEntityType} given the {@link BlockEntitySupplier} and a vararg array of valid blocks.
     * <p>
     * Immediately constructs the {@link BlockEntityType} and returns it. The set of valid blocks will not
     * attempt to be resolved until registration.
     */
    @SafeVarargs
    public final <T extends BlockEntity> BlockEntityType<T> blockEntity(String path, BlockEntitySupplier<T> factory, Holder<Block>... validBlocks) {
        return this.register(path, Registries.BLOCK_ENTITY_TYPE, () -> new BlockEntityType<>(factory,
            new DeferredSet<>(() -> Arrays.stream(validBlocks).map(Holder::value).collect(Collectors.toSet()))));
    }

    /**
     * Registers a {@link TickingBlockEntityType} for a {@link TickingBlockEntity} given the {@link BlockEntitySupplier}, the target {@link TickSide}, and a vararg
     * array of valid blocks.
     * <p>
     * Immediately constructs the {@link BlockEntityType} and returns it. The set of valid blocks will not
     * attempt to be resolved until registration.
     */
    @SafeVarargs
    public final <T extends BlockEntity & TickingBlockEntity> TickingBlockEntityType<T> tickingBlockEntity(String path, BlockEntitySupplier<T> factory, TickSide side, Holder<Block>... validBlocks) {
        return this.register(path, Registries.BLOCK_ENTITY_TYPE, () -> new TickingBlockEntityType<>(factory,
            new DeferredSet<>(() -> Arrays.stream(validBlocks).map(Holder::value).collect(Collectors.toSet())), side));
    }

    /**
     * Registers a {@link ParticleType} using a supplier.
     */
    public <U extends ParticleOptions, T extends ParticleType<U>> DeferredHolder<ParticleType<?>, T> particle(String path, Supplier<T> factory) {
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
     * Registers a {@link MenuType} for the provided container factory.
     */
    public <T extends AbstractContainerMenu> MenuType<T> menuWithData(String path, IContainerFactory<T> factory) {
        return this.menuType(path, MenuUtil.bufType(factory));
    }

    /**
     * Registers a {@link RecipeType} using a supplier.
     */
    public <C extends RecipeInput, U extends Recipe<C>, T extends RecipeType<U>> DeferredHolder<RecipeType<?>, T> recipe(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.RECIPE_TYPE, factory);
    }

    /**
     * Registers a {@link RecipeType}.
     * <p>
     * Immediately constructs the {@link RecipeType} and returns it.
     */
    public <C extends RecipeInput, U extends Recipe<C>> RecipeType<U> recipe(String path) {
        RecipeType<U> type = new RecipeType<U>() {};
        this.recipe(path, () -> type);
        return type;
    }

    /**
     * Registers a {@link RecipeSerializer} using a supplier.
     */
    public <I extends RecipeInput, R extends Recipe<I>> DeferredHolder<RecipeSerializer<?>, RecipeSerializer<R>> recipeSerializer(String path, Supplier<RecipeSerializer<R>> factory) {
        return this.registerDH(path, Registries.RECIPE_SERIALIZER, factory);
    }

    /**
     * Registers an {@link Attribute} using a supplier.
     */
    public <T extends Attribute> DeferredHolder<Attribute, T> attribute(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.ATTRIBUTE, factory);
    }

    /**
     * Registers a {@link RangedAttribute}.
     */
    public DeferredHolder<Attribute, RangedAttribute> rangedAttribute(String path, double defaultValue, double min, double max) {
        String key = Identifier.fromNamespaceAndPath(this.modid, path).toLanguageKey("attribute");
        return this.attribute(path, () -> new RangedAttribute(key, defaultValue, min, max));
    }

    /**
     * Registers a {@link StatType} using a supplier.
     */
    public <S, U extends StatType<S>, T extends StatType<U>> DeferredHolder<StatType<?>, T> stat(String path, Supplier<T> factory) {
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
    public <U extends FeatureConfiguration, T extends Feature<U>> DeferredHolder<Feature<?>, T> feature(String path, Supplier<T> factory) {
        return this.registerDH(path, Registries.FEATURE, factory);
    }

    /**
     * Registers a {@link CreativeModeTab} that is configured with the supplied operator.
     */
    public DeferredHolder<CreativeModeTab, CreativeModeTab> creativeTab(String path, UnaryOperator<CreativeModeTab.Builder> operator) {
        return this.registerDH(path, Registries.CREATIVE_MODE_TAB, () -> operator.apply(CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)).build());
    }

    /**
     * Registers an {@linkplain DataComponentType enchantment effect component} that is configured with the supplied operator.
     * <p>
     * Immediately constructs the {@link DataComponentType} and returns it.
     */
    public <T> DataComponentType<T> enchantmentEffect(String path, UnaryOperator<DataComponentType.Builder<T>> operator) {
        DataComponentType<T> type = operator.apply(DataComponentType.builder()).build();
        this.register(path, Registries.ENCHANTMENT_EFFECT_COMPONENT_TYPE, () -> type);
        return type;
    }

    /**
     * Registers a {@link DataComponentType} that is configured with the supplied operator.
     * <p>
     * Immediately constructs the {@link DataComponentType} and returns it.
     */
    public <T> DataComponentType<T> component(String path, UnaryOperator<DataComponentType.Builder<T>> operator) {
        DataComponentType<T> type = operator.apply(DataComponentType.builder()).build();
        this.register(path, Registries.DATA_COMPONENT_TYPE, () -> type);
        return type;
    }

    // NeoForge-only feature, not available on Fabric: attachment types (attachment(...)).

    /**
     * Registers a {@link LootPoolEntryType} and returns it.
     */
    public <T extends LootPoolEntryContainer> MapCodec<T> lootPoolEntry(String path, MapCodec<T> codec) {
        this.register(path, Registries.LOOT_POOL_ENTRY_TYPE, () -> codec);
        return codec;
    }

    // NeoForge-only feature, not available on Fabric: global loot modifiers (lootModifier(...)).

    /**
     * Registers a codec for a {@link LootItemCondition} and returns it.
     */
    public <T extends LootItemCondition> MapCodec<T> lootCondition(String path, MapCodec<T> codec) {
        this.register(path, Registries.LOOT_CONDITION_TYPE, () -> codec);
        return codec;
    }

    // NeoForge-only feature, not available on Fabric: custom ingredient types (ingredient(...)).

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

    // NeoForge-only feature, not available on Fabric: data map types (dataMap(...)).

    /**
     * Registers a custom object to the target registry using a supplier.
     *
     * @deprecated Use {@link #customDH(String, ResourceKey, Supplier)} instead. This method has ambiguous generic inference issues with the immediate-mode variant.
     */
    @Deprecated(forRemoval = true)
    public <R, T extends R> DeferredHolder<R, T> custom(String path, ResourceKey<? extends Registry<R>> registry, Supplier<T> factory) {
        return this.registerDH(path, registry, factory);
    }

    /**
     * Registers a custom object to the target registry using a supplier.
     * <p>
     * This method must have a different name than {@link #custom(String, ResourceKey, Object)} to resolve generic inference issues with javac.
     */
    public <R, T extends R> DeferredHolder<R, T> customDH(String path, ResourceKey<? extends Registry<R>> registry, Supplier<T> factory) {
        return this.registerDH(path, registry, factory);
    }

    /**
     * Registers a custom object to the target registry.
     */
    public <R, T extends R> T custom(String path, ResourceKey<? extends Registry<R>> registry, T object) {
        this.register(path, registry, () -> object);
        return object;
    }

    /**
     * Returns a list of all objects for a given registry that were registered by this {@link DeferredHelper}.
     */
    @ApiStatus.Experimental
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public <R> List<Holder<R>> getRegisteredObjects(ResourceKey<? extends Registry<R>> key) {
        return (List) Collections.unmodifiableList(this.resolvedObjects.getOrDefault(key, List.of()));
    }

    /**
     * Registers an object immediately and records its holder.
     */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    protected <R, T extends R> T register(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory, @Nullable Consumer<T> callback) {
        Identifier id = Identifier.fromNamespaceAndPath(this.modid, path);
        try {
            T obj = factory.get();
            Registry registry = BuiltInRegistries.REGISTRY.get(regKey.identifier())
                .map(Holder.Reference::value)
                .orElseThrow(() -> new IllegalStateException("Unknown registry: " + regKey.identifier()));
            Registry.register(registry, id, obj);
            this.resolvedObjects.computeIfAbsent(regKey, k -> new ArrayList<>()).add(registry.wrapAsHolder(obj));
            if (callback != null) {
                ((Consumer) callback).accept(obj);
            }
            return obj;
        }
        catch (Throwable ex) {
            CommonToolkit.LOGGER.error("Exception thrown during registration of {}", id);
            throw ex;
        }
    }

    /**
     * Registers an object immediately using a supplier.
     */
    protected <R, T extends R> T register(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory) {
        return this.register(path, regKey, factory, null);
    }

    /**
     * Registers an object immediately and creates a {@link DeferredHolder} pointing to it.
     */
    protected <R, T extends R> DeferredHolder<R, T> registerDH(String path, ResourceKey<? extends Registry<R>> regKey, Supplier<T> factory) {
        DeferredHolder<R, T> holder = DeferredHolder.create(regKey, Identifier.fromNamespaceAndPath(this.modid, path));
        holder.set(this.register(path, regKey, factory));
        return holder;
    }

}
