package com.mygame.backend.generation;



public class Obstacle {
    private final ObstacleType type;
    // Utilizing float for more precise positioning of obstacles
    private final float x;
    private final float y;

    public Obstacle(ObstacleType type, float x, float y){
        this.type = type;
        this.x = x;
        this.y = y;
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
