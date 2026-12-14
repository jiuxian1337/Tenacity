package dev.tenacity.utils.player;

import dev.tenacity.utils.Utils;
import lombok.Getter;
import lombok.Setter;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

@Getter
@Setter
public class FallingPlayer implements Utils {

    private final float yaw;
    private final float strafe;
    private final float forward;
    private final float jumpMovementFactor;
    private double x;
    private double y;
    private double z;
    private double motionX;
    private double motionY;
    private double motionZ;

    public FallingPlayer(double x, double y, double z, double motionX, double motionY, double motionZ, float yaw, float strafe, float forward, float jumpMovementFactor) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
        this.yaw = yaw;
        this.strafe = strafe;
        this.forward = forward;
        this.jumpMovementFactor = jumpMovementFactor;
    }

    public FallingPlayer(EntityPlayer player) {
        this(player.posX, player.posY, player.posZ, player.motionX, player.motionY, player.motionZ, player.rotationYaw, 0.0F, 0.0F,
                (float) player.getEntityAttribute(SharedMonsterAttributes.movementSpeed).getAttributeValue());
    }

    private void calculateForTick() {
        float sr = strafe * 0.9800000190734863F;
        float fw = forward * 0.9800000190734863F;
        float movement = sr * sr + fw * fw;

        if (movement >= 1.0E-4F) {
            movement = MathHelper.sqrt_float(movement);
            if (movement < 1.0F) {
                movement = 1.0F;
            }

            float fixedJumpFactor = jumpMovementFactor;
            if (mc.thePlayer != null && mc.thePlayer.isSprinting()) {
                fixedJumpFactor *= 1.3F;
            }

            movement = fixedJumpFactor / movement;
            sr *= movement;
            fw *= movement;

            float sin = MathHelper.sin(yaw * ((float) Math.PI / 180.0F));
            float cos = MathHelper.cos(yaw * ((float) Math.PI / 180.0F));
            motionX += sr * cos - fw * sin;
            motionZ += fw * cos + sr * sin;
        }

        motionY -= 0.08D;
        motionY *= 0.9800000190734863D;
        x += motionX;
        y += motionY;
        z += motionZ;
        motionX *= 0.91D;
        motionZ *= 0.91D;
    }

    public void calculate(int ticks) {
        for (int i = 0; i < ticks; i++) {
            calculateForTick();
        }
    }

    public BlockPos findCollision(int ticks) {
        if (mc.thePlayer == null) {
            return null;
        }

        for (int i = 0; i < ticks; i++) {
            Vec3 start = new Vec3(x, y, z);
            calculateForTick();
            Vec3 end = new Vec3(x, y, z);
            BlockPos raytracedBlock;
            float halfWidth = mc.thePlayer.width / 2.0F;

            if ((raytracedBlock = rayTrace(start, end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(halfWidth, 0.0, halfWidth), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(-halfWidth, 0.0, halfWidth), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(halfWidth, 0.0, -halfWidth), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(-halfWidth, 0.0, -halfWidth), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(halfWidth, 0.0, halfWidth / 2.0F), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(-halfWidth, 0.0, halfWidth / 2.0F), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(halfWidth / 2.0F, 0.0, halfWidth), end)) != null) return raytracedBlock;
            if ((raytracedBlock = rayTrace(start.addVector(halfWidth / 2.0F, 0.0, -halfWidth), end)) != null) return raytracedBlock;
        }

        return null;
    }

    private BlockPos rayTrace(Vec3 start, Vec3 end) {
        if (mc.theWorld == null) {
            return null;
        }

        MovingObjectPosition result = mc.theWorld.rayTraceBlocks(start, end, false, true, false);

        if (result != null && result.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK && result.sideHit == EnumFacing.UP) {
            return result.getBlockPos();
        }

        return null;
    }
}
