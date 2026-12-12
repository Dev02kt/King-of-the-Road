package com.badlogic.drop;

import com.badlogic.drop.multiplayer.LobbyCreatedResponse;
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
    private final Table players = new Table();
    private final Label.LabelStyle textStyle;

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
    
    public LobbyScreen(LobbyCreatedResponse lobby) {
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
        // Give the code, roster, and waiting status an equal share of the panel height.
        panel.defaults().expandY().uniformY();

        font = new BitmapFont();
        textStyle = new Label.LabelStyle(font, Color.BLACK);

        // The menu opens this screen after the server confirms the lobby code and membership.
        Label code = new Label("Lobby code: " + lobby.getLobbyCode(), textStyle);
        code.setFontScale(1.5f);
        panel.add(code);
        panel.row();

        updateRoster(lobby);
        panel.add(players).growX();
        panel.row();

        // The server has not started a race countdown when it creates the room.
        panel.add(new Label("Waiting for players", textStyle));

        // expand() gives the cell the whole stage. fill(0.85f, 0.85f) uses 85%
        // of each dimension, leaving a centered panel with equal margins on opposite sides.
        Table layout = new Table();
        layout.setFillParent(true);
        layout.add(panel).expand().fill(0.85f, 0.85f);
        stage.addActor(layout);
    }

    public void updateRoster(LobbyCreatedResponse lobby) {
        // Refresh just the rows so join and disconnect messages preserve the waiting-room screen.
        players.clearChildren();
        players.add(new Label("Connected players (" + lobby.getCurrentPlayerCount() + "/"
            + lobby.getMaxPlayers() + ")", textStyle)).colspan(2).left().padBottom(8f);
        players.row();
        for (LobbyCreatedResponse.Member member : lobby.getPlayers()) {
            Label name = new Label(member.name + (member.isYou ? " (You)" : ""), textStyle);
            name.setWrap(true);
            players.add(name).growX().minWidth(0f).padRight(6f);
            players.add(new Label(member.partyLeader ? "Party leader" : "", textStyle)).right();
            players.row();
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);
        // Restore the UI viewport after the map renderer uses its own viewport.
        stage.getViewport().apply();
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
