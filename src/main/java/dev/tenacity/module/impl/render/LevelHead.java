package dev.tenacity.module.impl.render;

import dev.tenacity.event.api.annotations.EventTarget;
import dev.tenacity.event.impl.render.Render3DEvent;
import dev.tenacity.module.Category;
import dev.tenacity.module.Module;
import dev.tenacity.module.settings.impl.BooleanSetting;
import dev.tenacity.module.settings.impl.ModeSetting;
import dev.tenacity.module.settings.impl.NumberSetting;
import dev.tenacity.utils.stats.PlayerStats;
import dev.tenacity.utils.stats.StatsCache;
import dev.tenacity.utils.stats.StatsSession;
import dev.tenacity.utils.stats.StatsText;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import org.lwjgl.opengl.GL11;

public class LevelHead extends Module {

    private static final float NAMETAG_SCALE = 0.016666668F * 1.6F;

    private final ModeSetting mode = new ModeSetting("Mode", "Level", StatsText.LEVEL_HEAD_MODES);
    private final NumberSetting range = new NumberSetting("Range", 64, 256, 16, 8);
    private final BooleanSetting ownTag = new BooleanSetting("Own Tag", false);

    public LevelHead() {
        super("LevelHead", Category.RENDER, "Shows player stats under their nametag");
        this.addSettings(mode, range, ownTag);
    }

    @EventTarget
    public void onRender3DEvent(Render3DEvent event) {
        if (!isInGame()) {
            return;
        }

        float partialTicks = event.getTicks();
        double maxDistanceSq = range.getValue() * range.getValue();
        double renderPosX = mc.getRenderManager().renderPosX;
        double renderPosY = mc.getRenderManager().renderPosY;
        double renderPosZ = mc.getRenderManager().renderPosZ;

        for (EntityPlayer player : mc.theWorld.playerEntities) {
            if (player == null || player.isDead || player.isInvisible()) {
                continue;
            }
            boolean self = player == mc.thePlayer;
            if (self && (!ownTag.isEnabled() || mc.gameSettings.thirdPersonView == 0)) {
                continue;
            }
            if (mc.thePlayer.getDistanceSqToEntity(player) > maxDistanceSq) {
                continue;
            }
            String name = player.getGameProfile().getName();
            if (!StatsSession.isListed(name)) {
                continue;
            }
            PlayerStats stats = StatsCache.peekStats(name);
            if (stats == null) {
                continue;
            }
            String line = StatsText.levelHead(stats, mode.getMode());
            if (line.isEmpty()) {
                continue;
            }

            double posX = player.lastTickPosX + (player.posX - player.lastTickPosX) * partialTicks - renderPosX;
            double posY = player.lastTickPosY + (player.posY - player.lastTickPosY) * partialTicks - renderPosY;
            double posZ = player.lastTickPosZ + (player.posZ - player.lastTickPosZ) * partialTicks - renderPosZ;

            GlStateManager.pushMatrix();
            GlStateManager.translate((float) posX, (float) posY + player.height + 0.5F, (float) posZ);
            GL11.glNormal3f(0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0.0F, 1.0F, 0.0F);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1.0F, 0.0F, 0.0F);
            GlStateManager.scale(-NAMETAG_SCALE, -NAMETAG_SCALE, NAMETAG_SCALE);
            GlStateManager.disableLighting();
            GlStateManager.disableDepth();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            float lineWidth = mc.fontRendererObj.getStringWidth(line);
            mc.fontRendererObj.drawStringWithShadow(line, -lineWidth / 2.0F, 10.0F, -1);
            GlStateManager.disableBlend();
            GlStateManager.enableDepth();
            GlStateManager.enableLighting();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.popMatrix();
        }
    }

    @Override
    public void onEnable() {
        super.onEnable();
        StatsSession.ensureRoster();
    }
}
