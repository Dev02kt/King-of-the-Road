package com.badlogic.drop;

import com.badlogic.drop.audio.MusicTrack;
import com.badlogic.drop.audio.Sfx;
import com.badlogic.drop.car.CarSkin;
import com.badlogic.drop.ui.ButtonLook;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;

// Shown when the game opens (and from the menu's "Change Car" button):
// pick a car, then go to the main menu to create or join a lobby.
public class CarSelectScreen extends ScreenAdapter {

    private static final float CAR_PICTURE_SIZE = 140f;   // each car picture is drawn this big, in pixels

    private final Main game;
    private final Stage stage;
    private final BitmapFont font;
    private final Texture grassTexture;
    private final Texture panelTexture;
    private final Texture panelHoverTexture;
    private final Texture[] carTextures = new Texture[CarSkin.values().length];

    public CarSelectScreen(Main game) {
        this.game = game;
        game.getAudio().playMusic(MusicTrack.MENU);   // repeat calls do nothing if it's already playing
        stage = new Stage(new ScreenViewport());
        font = new BitmapFont();

        grassTexture = loadSoftGrass();
        Image grass = new Image(grassTexture);
        grass.setScaling(Scaling.fill);
        grass.setFillParent(true);
        stage.addActor(grass);

        // see-through panels behind each car; lighter while the mouse is over it
        panelTexture = ButtonLook.solidColor(ButtonLook.PANEL);
        panelHoverTexture = ButtonLook.solidColor(ButtonLook.HOVER);

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.WHITE);
        Label heading = new Label("Choose your car", labelStyle);
        heading.setFontScale(2f);

        Table table = new Table();
        table.setFillParent(true);
        table.add(heading).colspan(CarSkin.values().length).padBottom(24f);
        table.row();

        for (CarSkin skin : CarSkin.values()) {
            Texture texture = new Texture(Gdx.files.internal(skin.path));
            carTextures[skin.ordinal()] = texture;

            // The car images point nose-down; flip the picture so it points up on this screen
            TextureRegion picture = new TextureRegion(texture);
            picture.flip(false, true);

            ImageButton.ImageButtonStyle style = new ImageButton.ImageButtonStyle();
            style.up = new TextureRegionDrawable(panelTexture);
            style.over = new TextureRegionDrawable(panelHoverTexture);
            style.imageUp = new TextureRegionDrawable(picture);
            ImageButton button = new ImageButton(style);
            button.getImageCell().size(CAR_PICTURE_SIZE);

            Label name = new Label(skin.displayName, labelStyle);
            name.setFontScale(1.5f);

            Table choice = new Table();
            choice.add(button).size(CAR_PICTURE_SIZE + 24f);
            choice.row();
            choice.add(name).padTop(8f);
            table.add(choice).pad(12f);

            button.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    pick(skin);
                }
            });
        }
        stage.addActor(table);
    }

    private void pick(CarSkin skin) {
        game.getAudio().playExact(Sfx.UI_CLICK);
        game.setSelectedCar(skin);
        // Switch screens on the next frame, not in the middle of the stage handling this click
        Gdx.app.postRunnable(() -> {
            game.setScreen(new MainMenuScreen(game));
            dispose();
        });
    }

    private Texture loadSoftGrass() {
        // Downsample once at startup, then interpolate the smaller image as it fills the screen.
        Pixmap source = new Pixmap(Gdx.files.internal("temporary/pixel_art_grass_field.png"));
        int width = Math.max(1, source.getWidth() / 16);
        int height = Math.max(1, source.getHeight() / 16);
        Pixmap small = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        small.setFilter(Pixmap.Filter.BiLinear);
        small.drawPixmap(source, 0, 0, source.getWidth(), source.getHeight(), 0, 0, width, height);
        source.dispose();

        Texture texture = new Texture(small);
        small.dispose();
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);
        stage.act(delta);
        stage.getViewport().apply();
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        stage.dispose();
        font.dispose();
        grassTexture.dispose();
        panelTexture.dispose();
        panelHoverTexture.dispose();
        for (Texture texture : carTextures) {
            if (texture != null) texture.dispose();
        }
    }
}
