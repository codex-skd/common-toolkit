package com.skd.commontoolkit.systems.mixes;

import java.util.ArrayList;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.CommonToolkit;
import com.skd.commontoolkit.CommonToolkitClient;
import com.skd.commontoolkit.dynreg.DynamicRegistry;
import com.skd.commontoolkit.dynreg.RegistrySerializer;
import com.skd.commontoolkit.systems.mixes.JsonMix.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.alchemy.PotionBrewing;

public class MixRegistry extends DynamicRegistry<JsonMix<?>> {

    public static final MixRegistry INSTANCE = new MixRegistry();

    public MixRegistry() {
        super(CommonToolkit.LOGGER, CommonToolkit.loc("brewing_mixes"), RegistrySerializer.synced(JsonMix.CODEC));
    }

    @Override
    protected void beginReload(ReloadType type) {
        for (PotionBrewing brewing : resolveBrewing()) {
            removeAll(brewing);
        }
        super.beginReload(type);
    }

    @Override
    protected void onReload(ReloadType type) {
        for (PotionBrewing brewing : resolveBrewing()) {
            addAll(brewing);
        }
        super.onReload(type);
    }

    /**
     * Called externally when the server is starting since the first reload on a dedicated server is too early.
     */
    public static void applyMixes() {
        for (PotionBrewing brewing : resolveBrewing()) {
            INSTANCE.addAll(brewing);
        }
    }

    /**
     * Attempts to resolve the {@link PotionBrewing} instances from the given global context.
     * <p>
     * These are nullable because it fails to resolve during world creation in singleplayer, since an instance has not been created yet.
     */
    private static List<@Nullable PotionBrewing> resolveBrewing() {
        List<PotionBrewing> registries = new ArrayList<>();
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            registries.add(CommonToolkitClient.getBrewingRegistry());
        }

        if (CommonToolkit.getCurrentServer() != null) {
            registries.add(CommonToolkit.getCurrentServer().potionBrewing());
        }

        return registries;
    }

    @SuppressWarnings("unchecked")
    private static List<PotionBrewing.Mix<?>> getMixList(PotionBrewing brewing, Type type) {
        return (List<PotionBrewing.Mix<?>>) (Object) switch (type) {
            case POTION -> brewing.potionMixes;
            case CONTAINER -> brewing.containerMixes;
        };
    }

    private static void makeMutable(PotionBrewing brewing) {
        brewing.containerMixes = new ArrayList<>(brewing.containerMixes);
        brewing.potionMixes = new ArrayList<>(brewing.potionMixes);
    }

    private void removeAll(@Nullable PotionBrewing brewing) {
        if (brewing != null) {
            makeMutable(brewing);
            this.getValues().forEach(mix -> {
                getMixList(brewing, mix.type()).remove(mix.mix());
            });
        }
    }

    private void addAll(@Nullable PotionBrewing brewing) {
        if (brewing != null) {
            makeMutable(brewing);
            this.getValues().forEach(mix -> {
                getMixList(brewing, mix.type()).add(mix.mix());
            });
        }
    }

}
