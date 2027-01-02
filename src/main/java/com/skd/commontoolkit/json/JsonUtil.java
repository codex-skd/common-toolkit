package com.skd.commontoolkit.json;

import java.util.Optional;

import org.slf4j.Logger;

import com.google.gson.JsonElement;

import net.minecraft.resources.Identifier;
import com.mojang.serialization.DynamicOps;
import net.minecraftforge.common.crafting.conditions.ICondition;

public class JsonUtil {

    /**
     * Checks if an item is empty, and if it is, returns false and logs the key.
     */
    public static boolean checkAndLogEmpty(JsonElement e, Identifier id, Identifier regId, Logger logger) {
        String s = e.toString();
        if (s.isEmpty() || "{}".equals(s)) {
            logger.error("Ignoring {} item with id {} as it is empty.  Please switch to a condition-false json instead of an empty one.", regId, id);
            return false;
        }
        return true;
    }

    /**
     * Checks the conditions on a Json, and returns true if they are met.
     * Only checks 'neoforge:conditions' as of 1.20.4.
     *
     * @param e       The Json being checked.
     * @param id      The ID of that json.
     * @param type    The type of the json, for logging.
     * @param logger  The logger to log to.
     * @param context The context object used for resolving conditions.
     * @return True if the item's conditions are met, false otherwise.
     */
    public static boolean checkConditions(JsonElement e, Identifier id, Identifier regId, Logger logger, DynamicOps<JsonElement> ops) {
        Optional<ICondition> condition = ICondition.OPTIONAL_FEILD_CODEC.codec().parse(ops, e.getAsJsonObject()).result().orElse(Optional.empty());
        if (condition.isEmpty() || condition.get().test(ICondition.IContext.EMPTY, ops)) {
            return true;
        }
        logger.trace("Skipping loading {} item with id {} as it's conditions were not met", regId, id);
        return false;
    }

}
