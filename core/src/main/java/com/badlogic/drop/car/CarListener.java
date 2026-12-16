package com.badlogic.drop.car;

import com.badlogic.drop.map.ObstacleType;

// Things a car reports as they happen. Car doesn't know or care who is listening.
public interface CarListener {
    void onObstacleHit(ObstacleType type);
    void onOilSlide();
    void onDestroyed();
}
