package com.skd.commontoolkit.mixin;

import java.nio.file.Path;

import com.skd.commontoolkit.datagen.FieldOrderingFactory;

/**
 * NeoForge-only feature, not available on Fabric.
 * <p>
 * Captures the datagen output root so {@link FieldOrderingFactory.Impl#getPackRoot()} can strip it
 * from absolute write paths before they are decomposed by
 * {@link com.skd.commontoolkit.datagen.FilteredOrderingFactory.ParsedPath#parse}.
 * <p>
 * On Fabric the equivalent root is supplied by the DataGeneratorEntrypoint; call
 * {@link #capturePackRoot(Path)} from there. This class is intentionally not registered as a mixin.
 */
public class DatagenModLoaderMixin {

    public static void capturePackRoot(Path path) {
        FieldOrderingFactory.Impl.setPackRoot(path);
    }

}
