
package com.badlogic.drop.map;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;

public class RoadMask {

    private final Pixmap pixmap;

    public RoadMask(String path) {
        pixmap = new Pixmap(Gdx.files.internal(path));
    }

    public boolean isOnRoad(float localX, float localY,
                            float squareSize) {

        if (localX < 0 || localX >= squareSize ||
            localY < 0 || localY >= squareSize) {
            return false;
        }

        int pixelX = (int) (localX / squareSize
                            * pixmap.getWidth());

        int pixelY = pixmap.getHeight() - 1 -
                     (int) (localY / squareSize
                            * pixmap.getHeight());

        int pixel = pixmap.getPixel(pixelX, pixelY);

        // Extract the alpha channel.
        int alpha = pixel & 0xff;

        // Transparent = off-road.
        // Opaque = on-road.
        return alpha > 127;
    }

    public void dispose() {
        pixmap.dispose();
    }
}
