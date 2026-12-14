package dev.tenacity.module.impl.player;

import dev.tenacity.utils.player.Slot;
import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.player.BlockBreakEvent;
import dev.tenacity.event.impl.player.BlockDamageEvent;
import dev.tenacity.event.impl.player.PreUpdateEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.utils.player.SlotUtil;
import net.minecraft.util.BlockPos;

public class AutoTool extends Module {

    private int blockBreak;
    private BlockPos blockPos;

    public AutoTool() {
        super("AutoTool", Category.PLAYER, "switches to the best tool");
    }

    @EventTarget
    public void onBlockDamage(BlockDamageEvent event) {
        if (event.getPlayer() != mc.thePlayer || mc.thePlayer.getDistanceSq(event.getBlockPos().getX(), event.getBlockPos().getY(), event.getBlockPos().getZ()) > 5 * 5)
            return;
        blockBreak = 15;
        blockPos = event.getBlockPos();
        this.update();
    }

    @EventTarget
    public void onBlockBreak(BlockBreakEvent event) {
        blockBreak = 0;
    }

    @EventTarget
    public void onPreUpdate(PreUpdateEvent event) {
        this.update();
    }

    public void update() {
        if (mc.objectMouseOver == null || blockBreak <= 0) {
            return;
        }

        blockBreak--;

        int index = SlotUtil.findTool(blockPos);
        Slot.setSlot(index);
    }
}
