package com.badlogic.drop.car;

import com.badlogic.drop.WorldScale;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;



public class GasTankBar 
{

    private static final float ICON_SIZE = 2.0f * WorldScale.FACTOR;
    private static final float ICON_SPACING = 0.5f * WorldScale.FACTOR;
    private static final float GAP_ABOVE_CAR = 0.5f * WorldScale.FACTOR;

    // A full tank is drawn with its real colors for when the life is not yet consumed
    private static final Color FULL_TINT = new Color(1f, 1f, 1f, 1f);

    // An empty tank is drawn for when the life is consumed (keeps 25% of its brightness)
    private static final Color EMPTY_TINT = new Color(0.25f, 0.25f, 0.25f, 0.6f);

    private final Texture icon;

    public GasTankBar(Texture icon)
    {
        this.icon = icon;
    }



    public void draw(SpriteBatch batch, Car car)
    {
        int maxTanks = car.getMaxGasTanks();

        float rowWidth = maxTanks * ICON_SIZE + (maxTanks - 1) * ICON_SPACING;
        
        
        float startX = car.getCenterX() - rowWidth / 2f;


        float y = car.getCenterY() + Car.SIZE / 2f + GAP_ABOVE_CAR;


        for (int i = 0; i < maxTanks; i++)
        {
            // Compares the index with the current number of tanks to determine whether or not a tank is still full
            boolean stillFull = i < car.getGasTanks();
            batch.setColor(stillFull ? FULL_TINT : EMPTY_TINT);

            // Sets the position for each of the tanks one-by-one so that they don't overlap
            float x = startX + i * (ICON_SIZE + ICON_SPACING);
            batch.draw(icon, x, y, ICON_SIZE, ICON_SIZE);
        }


        // Sets the batch color back to white so the rest of the game is not also tinted
        batch.setColor(Color.WHITE);
    }
}
