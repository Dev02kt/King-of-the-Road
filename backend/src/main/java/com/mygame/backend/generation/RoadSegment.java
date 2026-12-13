package com.mygame.backend.generation;

public class RoadSegment {
    private final int x;
    private final int y;
    private final RoadType type;

    public RoadSegment(RoadType type, int x, int y){
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public RoadType getType(){
        return type;
    }

    public int getX(){
        return x;
    }

    public int getY(){
        return y;
    }
}
