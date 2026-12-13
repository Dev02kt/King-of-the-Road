package com.badlogic.drop.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

// One place for how every button looks, so they all match exactly.
public final class ButtonLook {

    public static final Color PANEL = new Color(0f, 0f, 0f, 0.45f);   // see-through black
    public static final Color HOVER = new Color(1f, 1f, 1f, 0.25f);   // see-through white while the mouse is over it

    private ButtonLook() {
    }

    /** A 1x1 texture of one color; a button stretches it to its own size. Dispose it with the screen. */
    public static Texture solidColor(Color color) {
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(color);
        pixel.fill();
        Texture texture = new Texture(pixel);
        pixel.dispose();
        return texture;
    }
}
