package com.skd.commontoolkit.systems.mixes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.skd.commontoolkit.CommonToolkit;
import com.skd.commontoolkit.dynreg.DynamicRegistry;
import com.skd.commontoolkit.dynreg.RegistrySerializer;
import com.skd.commontoolkit.systems.mixes.JsonMix.Type;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.predicates.PotionsPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.BrewingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PotionIngredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public class MixRegistry extends DynamicRegistry<JsonMix<?>> {

    public static final MixRegistry INSTANCE = new MixRegistry();

    private static final String MIX_RECIPE_PREFIX = "brewing_mix/";

    public MixRegistry() {
        super(CommonToolkit.LOGGER, CommonToolkit.loc("brewing_mixes"), RegistrySerializer.synced(JsonMix.CODEC));
    }

    @Override
    protected void beginReload(ReloadType type) {
        for (RecipeManager manager : resolveManagers()) {
            removeAll(manager);
        }
        super.beginReload(type);
    }

    @Override
    protected void onReload(ReloadType type) {
        for (RecipeManager manager : resolveManagers()) {
            addAll(manager);
        }
        super.onReload(type);
    }

    /**
     * Called externally during the {@link ServerAboutToStartEvent} since the first reload on dedi is too early.
     */
    public static void applyMixes() {
        for (RecipeManager manager : resolveManagers()) {
            INSTANCE.addAll(manager);
        }
    }

    /**
     * Attempts to resolve the recipe managers that hold the brewing recipes from the given global context.
     * <p>
     * This is empty during world creation in singleplayer, since the integrated server has not been created yet.
     */
    private static List<RecipeManager> resolveManagers() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? List.of() : List.of(server.getRecipeManager());
    }

    @SuppressWarnings("unchecked")
    private static BrewingRecipe toBrewingRecipe(JsonMix<?> jsonMix) {
        // 26.3 brewing mixes are RecipeType.BREWING recipes instead of entries in a mutable PotionBrewing.
        JsonMix.Mix<?> mix = jsonMix.mix();
        PotionIngredient reagent = new PotionIngredient(mix.ingredient(), Optional.empty());
        return switch (jsonMix.type()) {
            case POTION -> {
                JsonMix.Mix<Potion> potionMix = (JsonMix.Mix<Potion>) mix;
                PotionIngredient input = PotionIngredient.of(Items.POTION, PotionsPredicate.ofPotion(potionMix.from()));
                DataComponentPatch patch = DataComponentPatch.builder()
                    .set(DataComponents.POTION_CONTENTS, new PotionContents(potionMix.to()))
                    .build();
                yield new BrewingRecipe(input, reagent, new ItemStackTemplate(Items.POTION.builtInRegistryHolder(), 1, patch));
            }
            case CONTAINER -> {
                JsonMix.Mix<Item> itemMix = (JsonMix.Mix<Item>) mix;
                PotionIngredient input = new PotionIngredient(Ingredient.of(itemMix.from().value()), Optional.empty());
                yield new BrewingRecipe(input, reagent, new ItemStackTemplate(itemMix.to(), 1, DataComponentPatch.EMPTY));
            }
        };
    }

    private static boolean isMixRecipe(ResourceKey<Recipe<?>> key) {
        Identifier id = key.identifier();
        return id.getNamespace().equals(CommonToolkit.MODID) && id.getPath().startsWith(MIX_RECIPE_PREFIX);
    }

    private static void replaceMap(RecipeManager manager, Multimap<RecipeType<?>, RecipeHolder<?>> byType,
            Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey) {
        // 26.3 keeps recipes in an immutable RecipeMap; AT exposes its backing maps so mixes can be swapped on reload.
        RecipeMap map = manager.recipes;
        map.byType = byType;
        map.byKey = byKey;
        // The brewing stand checks these property sets before it consults the brewing recipes.
        Map<ResourceKey<RecipePropertySet>, RecipePropertySet> sets = new HashMap<>(manager.propertySets);
        sets.put(RecipePropertySet.BREWING_INPUTS, RecipePropertySet.create(brewingIngredients(map, true)));
        sets.put(RecipePropertySet.BREWING_REAGENTS, RecipePropertySet.create(brewingIngredients(map, false)));
        manager.propertySets = sets;
    }

    private static List<Ingredient> brewingIngredients(RecipeMap map, boolean input) {
        List<Ingredient> result = new ArrayList<>();
        for (RecipeHolder<?> holder : map.values()) {
            if (holder.value() instanceof BrewingRecipe brewing) {
                result.add(input ? brewing.getInput().ingredient() : brewing.getReagent().ingredient());
            }
        }
        return result;
    }

    private static void removeAll(RecipeManager manager) {
        RecipeMap map = manager.recipes;
        Multimap<RecipeType<?>, RecipeHolder<?>> byType = HashMultimap.create(map.byType);
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new HashMap<>(map.byKey);
        for (RecipeHolder<?> holder : List.copyOf(byKey.values())) {
            if (isMixRecipe(holder.id())) {
                byKey.remove(holder.id());
                byType.remove(holder.value().getType(), holder);
            }
        }
        replaceMap(manager, byType, byKey);
    }

    private void addAll(RecipeManager manager) {
        RecipeMap map = manager.recipes;
        Multimap<RecipeType<?>, RecipeHolder<?>> byType = HashMultimap.create(map.byType);
        Map<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = new HashMap<>(map.byKey);
        for (Identifier id : this.getKeys()) {
            JsonMix<?> mix = this.getValue(id);
            BrewingRecipe recipe = toBrewingRecipe(mix);
            ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, CommonToolkit.loc(MIX_RECIPE_PREFIX + id.getPath()));
            RecipeHolder<BrewingRecipe> holder = new RecipeHolder<>(key, recipe);
            byType.put(recipe.getType(), holder);
            byKey.put(key, holder);
        }
        replaceMap(manager, byType, byKey);
    }

}
