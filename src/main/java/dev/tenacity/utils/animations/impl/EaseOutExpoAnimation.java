package dev.tenacity.utils.animations.impl;

import dev.tenacity.utils.animations.Animation;
import dev.tenacity.utils.animations.Direction;

public class EaseOutExpoAnimation extends Animation {

    public EaseOutExpoAnimation(int ms, double endPoint) {
        super(ms, endPoint);
    }

    public EaseOutExpoAnimation(int ms, double endPoint, Direction direction) {
        super(ms, endPoint, direction);
    }

    protected double getEquation(double x) {
        return x >= 1 ? 1 : 1 - Math.pow(2, -10 * x);
    }
}
