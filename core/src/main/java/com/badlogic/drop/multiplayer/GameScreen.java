package com.badlogic.drop.multiplayer;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.ScreenUtils;


public class GameScreen implements Screen {
    

    @Override
    public void show() {
        // Initialize your game screen here
        System.out.println("GameScreen is now shown.");
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);
    }

    @Override
    public void resize(int width, int height) {
        // Handle resizing if necessary
    }

    @Override
    public void pause() {
        // Handle pause if necessary
    }

    @Override
    public void resume() {
        // Handle resume if necessary
    }

    @Override
    public void hide() {
        // Handle hide if necessary
    }

    @Override
    public void dispose() {
        // Dispose of resources when the screen is no longer needed
    }
}