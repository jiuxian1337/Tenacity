package dev.tenacity.event.impl.player;

import dev.tenacity.event.api.CancellableEvent;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.util.BlockPos;

@Getter
@Setter
@AllArgsConstructor
public final class BlockBreakEvent extends CancellableEvent {
    private BlockPos blockPos;
}
