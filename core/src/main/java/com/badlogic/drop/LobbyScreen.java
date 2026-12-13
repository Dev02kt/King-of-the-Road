package com.badlogic.drop;

import com.badlogic.drop.audio.MusicTrack;
import com.badlogic.drop.audio.Sfx;
import com.badlogic.drop.map.GameMap;
import com.badlogic.drop.multiplayer.GameScreen;
import com.badlogic.drop.multiplayer.LobbyCreatedResponse;
import com.badlogic.drop.ui.ButtonLook;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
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
    private final Texture buttonPanel;   // the Start race button: see-through black...
    private final Texture buttonHover;   // ...turning see-through white on hover
    private final BitmapFont font;
    private final Main game;
    private final TextButton startButton;

    private boolean countDownStarted = false;
    private Label countDownLabel;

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
    
    public LobbyScreen(Main game, LobbyCreatedResponse lobby) {
        this.game = game;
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

        // the style for the button
        TextButton.TextButtonStyle buttonStyle = new TextButton.TextButtonStyle();
        buttonStyle.font = font;
        buttonStyle.fontColor = Color.WHITE;   // black text is unreadable on the dark panel
        buttonStyle.disabledFontColor = Color.DARK_GRAY;
        buttonPanel = ButtonLook.solidColor(ButtonLook.PANEL);
        buttonHover = ButtonLook.solidColor(ButtonLook.HOVER);
        buttonStyle.up = new TextureRegionDrawable(buttonPanel);
        buttonStyle.over = new TextureRegionDrawable(buttonHover);
        buttonStyle.disabled = new TextureRegionDrawable(panelTexture).tint(Color.DARK_GRAY);

        // creating the button itself
        startButton = new TextButton("Start race", buttonStyle);
        updateStartLobbyButton(lobby);

        
        startButton.addListener(new ChangeListener(){

            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(startButton.isDisabled() || countDownStarted){
                    return;
                }
                game.getAudio().playExact(Sfx.UI_CLICK);   // only when the click does something

                if (!game.requestStartGame()) {
                    countDownLabel.setText("Could not send start request. Check your connection.");
                }
            }
        });
        
        // adding the button to the panel with a specific width and height
        panel.add(startButton).width(180f).height(48f);
        panel.row();


        // The server has not started a race countdown when it creates the room.
        countDownLabel = new Label("Waiting for the game to start...", textStyle);
        countDownLabel.setFontScale(1.5f);

        panel.add(countDownLabel).colspan(2).center();
        panel.row();

        // expand() gives the cell the whole stage. fill(0.85f, 0.85f) uses 85%
        // of each dimension, leaving a centered panel with equal margins on opposite sides.
        Table layout = new Table();
        layout.setFillParent(true);
        layout.add(panel).expand().fill(0.85f, 0.85f);
        stage.addActor(layout);
    }

    public void updateRoster(LobbyCreatedResponse lobby) {
    players.clearChildren();

    players.add(new Label(
        "Connected players (" + lobby.getCurrentPlayerCount()
        + "/" + lobby.getMaxPlayers() + ")",
        textStyle
    )).colspan(2).left().padBottom(8f);

    players.row();

    for (LobbyCreatedResponse.Member member : lobby.getPlayers()) {
        Label name = new Label(
            member.name + (member.isYou ? " (You)" : ""),
            textStyle
        );

        name.setWrap(true);
        players.add(name).growX().minWidth(0f).padRight(6f);

        players.add(new Label(
            member.partyLeader ? "Party leader" : "",
            textStyle
        )).right();

        players.row();
    }

    if (startButton != null) {
        updateStartLobbyButton(lobby);
    }
}


    public void updateStartLobbyButton(LobbyCreatedResponse lobby) {

        boolean isPartyLeader = false;

        for (LobbyCreatedResponse.Member member : lobby.getPlayers()) {
            if (member.isYou && member.partyLeader) {
                isPartyLeader = true;
                break;
            }
        }

        boolean isLobbyFull = lobby.getCurrentPlayerCount() >= 2;  // minimum of 2 players to start

         startButton.setDisabled(countDownStarted || !(isPartyLeader && isLobbyFull));

    }


    public void showCountdown(int seconds) {
        // The server sends the remaining seconds to everyone in the lobby.
        countDownStarted = true;
        startButton.setDisabled(true);
        countDownLabel.setText("Race starts in " + seconds);
    }

    public void startRace(GameMap map) {
        game.setScreen(new GameScreen(game, map));
        dispose();
    }

    @Override
    public void show() {
        game.getAudio().playMusic(MusicTrack.LOBBY);  // crossfades from the menu music
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);
        // Restore the UI viewport after the map renderer uses its own viewport.

        stage.getViewport().apply();
        stage.act(delta);        // update the stage and its actors every time an actor is added or removed, or a button is clicked.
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
        buttonPanel.dispose();
        buttonHover.dispose();
        grass.dispose();
    }
}
