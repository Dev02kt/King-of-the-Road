package com.badlogic.drop;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;

public class LobbyScreen extends ScreenAdapter{
    private final Stage stage;

    private final Texture grass;
    private final Texture panelTexture;
    private final BitmapFont font;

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
    
    public LobbyScreen(Main game){               
        // Scale the whole layout together and use extra space on wide or tall screens.
        stage = new Stage(new ExtendViewport(400f, 400f));

        grass = loadSoftGrass();
        // Add the grass first so the stage draws it behind the gray panel.
        Image background = new Image(grass);
        background.setScaling(Scaling.fill);
        background.setFillParent(true);
        stage.addActor(background);

        // A solid color needs only one texture pixel. The Image stretches it to the panel size.
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.GRAY);
        pixel.fill();
        panelTexture = new Texture(pixel);
        pixel.dispose();

        // The panel owns the layout so its contents move with it when the window resizes.
        Table panel = new Table();
        panel.setBackground(new TextureRegionDrawable(panelTexture));
        panel.pad(16f);
        // Give the code, roster, and countdown an equal share of the panel height.
        panel.defaults().expandY().uniformY();

        font = new BitmapFont();
        Label.LabelStyle textStyle = new Label.LabelStyle(font, Color.BLACK);

        // Dashes reserve a visible spot for the code until lobby creation is connected.
        Label code = new Label("Lobby code: ------", textStyle);
        code.setFontScale(1.5f);
        panel.add(code);
        panel.row();

        // Sample rows show where each player's name and the leader designation will appear.
        Table players = new Table();
        // The placeholder count matches the two sample players in this four-player lobby.
        players.add(new Label("Connected players (2/4)", textStyle)).colspan(2).left().padBottom(8f);
        players.row();
        players.add(new Label("Player 1", textStyle)).expandX().left().padBottom(6f);
        players.add(new Label("Party leader", textStyle)).right().padBottom(6f);
        players.row();
        players.add(new Label("Player 2", textStyle)).left();
        panel.add(players).width(240f);
        panel.row();

        // Show the starting value until the lobby supplies a live countdown.
        panel.add(new Label("Race starts in: 10 seconds", textStyle));

        // expand() gives the cell the whole stage. fill(0.85f, 0.85f) uses 85%
        // of each dimension, leaving a centered panel with equal margins on opposite sides.
        Table layout = new Table();
        layout.setFillParent(true);
        layout.add(panel).expand().fill(0.85f, 0.85f);
        stage.addActor(layout);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        // Update the viewport on resize so the margins follow the new browser dimensions.
        stage.getViewport().update(width, height, true);
    }

    @Override
    public void dispose() {
        stage.dispose();
        font.dispose();
        panelTexture.dispose();
        grass.dispose();
    }
}
