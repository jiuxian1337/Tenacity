package dev.tenacity.utils.math;

import dev.tenacity.utils.vector.Vector3d;
import net.minecraft.util.MathHelper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

public class MathUtil {
    public static final Random RANDOM = new Random();

    public static float random(float min, float max) {
        return min >= max ? min : RANDOM.nextFloat() * (max - min) + min;
    }

    public static double random(double min, double max) {
        return min >= max ? min : RANDOM.nextDouble() * (max - min) + min;
    }

    public static double getRandom(double min, double max) {
        if (min == max) {
            return min;
        } else if (min > max) {
            final double d = min;
            min = max;
            max = d;
        }
        return ThreadLocalRandom.current().nextDouble(min, max);
    }

    public static double round(final double value, final int places) {
        try {
            final BigDecimal bigDecimal = BigDecimal.valueOf(value);

            return bigDecimal.setScale(places, RoundingMode.HALF_UP).doubleValue();
        } catch (Exception exception) {
            return 0;
        }
    }

    public static float getClosestMultipleOfDivisor(final float valueToRound, final float divisor) {
        final float quotient = Math.round(valueToRound / divisor);

        return divisor * quotient;
    }

    public static double round(final double value, final int scale, final double inc) {
        final double halfOfInc = inc / 2.0;
        final double floored = Math.floor(value / inc) * inc;

        if (value >= floored + halfOfInc) {
            return new BigDecimal(Math.ceil(value / inc) * inc)
                    .setScale(scale, RoundingMode.HALF_UP)
                    .doubleValue();
        } else {
            return new BigDecimal(floored)
                    .setScale(scale, RoundingMode.HALF_UP)
                    .doubleValue();
        }
    }

    public static double roundWithSteps(final double value, final double steps) {
        double a = ((Math.round(value / steps)) * steps);
        a *= 1000;
        a = (int) a;
        a /= 1000;
        return a;
    }

    public static double lerp(final double a, final double b, final double c) {
        return a + c * (b - a);
    }

    public static float lerp(final float a, final float b, final float c) {
        return a + c * (b - a);
    }

    public static double getDistance(final double x1, final double y1, final double z1, final double x2, final double y2, final double z2) {
        final double d0 = x2 - x1;
        final double d1 = y2 - y1;
        final double d2 = z2 - z1;
        return MathHelper.sqrt_double(d0 * d0 + d1 * d1 + d2 * d2);
    }

    public static double clamp(double min, double max, double n) {
        return Math.max(min, Math.min(max, n));
    }

    public static double wrappedDifference(double number1, double number2) {
        return Math.min(Math.abs(number1 - number2), Math.min(Math.abs(number1 - 360) - Math.abs(number2 - 0), Math.abs(number2 - 360) - Math.abs(number1 - 0)));
    }

    public static double getAngleBetweenLocations(Vector3d location1, Vector3d location2) {
        double deltaX = location2.x - location1.x;
        double deltaZ = location2.z - location1.z;
        double yawToLocation = Math.toDegrees(Math.atan2(deltaZ, deltaX)) - 90;
        return MathHelper.wrapAngleTo180_float((float) yawToLocation);
    }
}
