package com.skd.commontoolkit.events;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.eventbus.api.bus.EventBus;
import net.minecraftforge.eventbus.api.event.RecordEvent;

/**
 * The AnvilFallEvent is fired when a falling anvil lands on a block.
 */
public record AnvilLandEvent(Level level, BlockPos pos, BlockState newState, BlockState oldState, FallingBlockEntity entity) implements RecordEvent {

    public static final EventBus<AnvilLandEvent> BUS = EventBus.create(AnvilLandEvent.class);

    public Level getLevel() {
        return this.level;
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public BlockState getNewState() {
        return this.newState;
    }

    public BlockState getOldState() {
        return this.oldState;
    }

    public FallingBlockEntity getEntity() {
        return this.entity;
    }

}
