package com.badlogic.drop.map;

import com.badlogic.drop.WorldScale;

import com.badlogic.gdx.math.Rectangle;

public class Obstacle {
    // Drawn size of every obstacle, in world units (must match OBSTACLE_SIZE in the backend's ObstacleGenerator).
    public static final float SIZE = 10f * WorldScale.FACTOR;

    // The hitbox is a little smaller than the picture, since the obstacle PNGs have transparent edges.
    // Raise toward 1.0 if collisions feel too forgiving, lower if they feel unfair.
    private static final float HITBOX_SCALE = 0.7f;

    private final ObstacleType type;
    // Utilizing float for more precise positioning of obstacles.
    // NOTE: x and y are the CENTER of the obstacle (that's how the backend generates them).
    private final float x;
    private final float y;

    // Frontend-only state: false once a car has smashed this obstacle, so it is no longer drawn or hit.
    private boolean active = true;

    public Obstacle(ObstacleType type, float x, float y){
        this.type = type;
        this.x = x;
        this.y = y;
    }

    /** Writes this obstacle's hitbox into out (reusing a Rectangle avoids creating one every frame). */
    public Rectangle getHitbox(Rectangle out){
        float hitboxSize = SIZE * HITBOX_SCALE;
        return out.set(x - hitboxSize / 2f, y - hitboxSize / 2f, hitboxSize, hitboxSize);
    }

    public boolean isActive(){
        return active;
    }

    public void deactivate(){
        active = false;
    }

    public ObstacleType getType(){
        return type;
    }

    public float getX(){
        return x;
    }

    public float getY(){
        return y;
    }
}
