package com.skd.commontoolkit.json;

import org.slf4j.Logger;

import com.google.gson.JsonElement;

import net.minecraft.resources.ResourceLocation;
import com.mojang.serialization.DynamicOps;
import java.util.Optional;
import net.minecraftforge.common.crafting.conditions.ICondition;

public class JsonUtil {

    public static boolean checkAndLogEmpty(JsonElement e, ResourceLocation key, ResourceLocation registryId, Logger logger) {
        String s = e.toString();
        if (s.isEmpty() || "{}".equals(s)) {
            logger.error("Ignoring {} item with id {} as it is empty.  Please switch to a condition-false json instead of an empty one.", registryId, key);
            return false;
        }
        return true;
    }

    public static boolean checkConditions(JsonElement e, ResourceLocation key, ResourceLocation registryId, Logger logger, DynamicOps<JsonElement> ops) {
        Optional<ICondition> condition = ICondition.OPTIONAL_FEILD_CODEC.codec().parse(ops, e.getAsJsonObject()).result().orElse(Optional.empty());
        if (condition.isEmpty() || condition.get().test(ICondition.IContext.EMPTY, ops)) {
            return true;
        }
        logger.trace("Skipping loading {} item with id {} as it's conditions were not met", registryId, key);
        return false;
    }
}
