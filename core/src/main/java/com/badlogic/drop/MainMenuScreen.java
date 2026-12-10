package com.badlogic.drop;

import com.badlogic.drop.multiplayer.MultiplayerClient;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.github.czyzby.websocket.WebSockets;
import com.github.czyzby.websocket.WebSocket;
import com.github.czyzby.websocket.WebSocketAdapter;
import com.github.czyzby.websocket.WebSocketListener;


public class MainMenuScreen extends ScreenAdapter {
    private final Stage stage;
    private final BitmapFont font;
    private final Texture buttonBackground;
    public MultiplayerClient multiplayerClient;

    private final Texture grassTexture;
    private final Texture titleTexture;

    public MainMenuScreen(Main game) {
        stage = new Stage(new ScreenViewport());
        font = new BitmapFont();

        // Both buttons stretch the same solid gray pixel to fill their bounds.
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.DARK_GRAY);
        pixel.fill();
        buttonBackground = new Texture(pixel);
        pixel.dispose();

        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        buttonStyle.fontColor = Color.WHITE;
        buttonStyle.up = new TextureRegionDrawable(buttonBackground);

        grassTexture = loadSoftGrass();
        Image grass = new Image(grassTexture);
        // Fill the viewport proportionally, letting excess grass extend past its edges.
        grass.setScaling(Scaling.fill);
        grass.setFillParent(true);
        stage.addActor(grass);

        titleTexture = new Texture(Gdx.files.internal("Title_Screen.png"));
        Image title = new Image(titleTexture);
        title.setScaling(Scaling.fit);

        // A fill parent table keeps its rows centered within the stage.
        Table table = new Table(); 
        table.setFillParent(true);
        table.add(title).colspan(2).minSize(0f).prefSize(512f).padBottom(12f);
        table.row();
        
        // creates new button and sets it so when its pressed
        // it will take the user to the lobby screen
        TextButton createLobby = new TextButton("Create Lobby", buttonStyle);
        


        TextButton joinLobby = new TextButton("Join Lobby", buttonStyle);
        
        
        createLobby.getLabel().setFontScale(1.5f);
        joinLobby.getLabel().setFontScale(1.5f);

        // Two 250-pixel buttons plus the gap match the title's preferred width.
        table.add(createLobby).prefWidth(250f).height(66f).padRight(12f);
        createLobby.addListener(new ClickListener() {
        @Override
        public void clicked(InputEvent event, float x, float y) {
            if (game.requestCreateLobby()) {
                game.setScreen(new LobbyScreen(game));
            }
        }
        });
        Gdx.input.setInputProcessor(stage); // This is the piece that was missing, needed for events to fire

        table.add(joinLobby).prefWidth(250f).height(66f);
        stage.addActor(table);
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
    public void render(float delta) {
        // Clear the previous frame before updating and drawing the menu.
        ScreenUtils.clear(Color.BLACK);
        stage.act(delta);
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
        buttonBackground.dispose();
        grassTexture.dispose();
        titleTexture.dispose();
    }
}
