package com.skd.commontoolkit.systems.mixes;

import java.util.ArrayList;
import java.lang.reflect.Field;
import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.skd.commontoolkit.CommonToolkit;
import com.skd.commontoolkit.CommonToolkitClient;
import com.skd.commontoolkit.dynreg.DynamicRegistry;
import com.skd.commontoolkit.dynreg.RegistrySerializer;
import com.skd.commontoolkit.systems.mixes.JsonMix.Type;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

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
     * Called externally during the {@link ServerAboutToStartEvent} since the first reload on dedi is too early.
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
        if (FMLEnvironment.dist.isClient()) {
            registries.add(CommonToolkitClient.getBrewingRegistry());
        }

        if (ServerLifecycleHooks.getCurrentServer() != null) {
            registries.add(ServerLifecycleHooks.getCurrentServer().potionBrewing());
        }

        return registries;
    }

    @SuppressWarnings("unchecked")
    private static List<PotionBrewing.Mix<?>> getMixList(PotionBrewing brewing, Type type) {
        try {
            Field field = PotionBrewing.class.getDeclaredField(type == Type.POTION ? "potionMixes" : "containerMixes");
            field.setAccessible(true);
            return (List<PotionBrewing.Mix<?>>) field.get(brewing);
        }
        catch (ReflectiveOperationException ex) {
            throw new RuntimeException(ex);
        }
    }

    private static void makeMutable(PotionBrewing brewing) {
        for (String name : new String[] { "potionMixes", "containerMixes" }) {
            try {
                Field field = PotionBrewing.class.getDeclaredField(name);
                field.setAccessible(true);
                field.set(brewing, new ArrayList<>((List<?>) field.get(brewing)));
            }
            catch (ReflectiveOperationException ex) {
                throw new RuntimeException(ex);
            }
        }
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
