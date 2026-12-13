package com.badlogic.drop;

// How big everything in the world is drawn (cars, obstacles, explosions, gas tanks, grass),
// except the road. 1 = the original sizes. Change this one number to resize them all together.
public final class WorldScale {

    // Read through a method on purpose: plain constants get copied into every file that uses them,
    // and a file that isn't rebuilt (common in the browser build) would keep the old number.
    public static final float FACTOR = value(1.6f);

    private static float value(float v) {
        return v;
    }

    private WorldScale() {
    }
}
