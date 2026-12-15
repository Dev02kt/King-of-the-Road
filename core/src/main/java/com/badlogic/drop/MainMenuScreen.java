package com.badlogic.drop;

import com.badlogic.drop.audio.AudioManager;
import com.badlogic.drop.audio.MusicTrack;
import com.badlogic.drop.audio.Sfx;
import com.badlogic.drop.multiplayer.MultiplayerClient;
import com.badlogic.drop.ui.ButtonLook;
import com.badlogic.drop.multiplayer.LobbyCreatedResponse;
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
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Scaling;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;

public class MainMenuScreen extends ScreenAdapter {
    private final Stage stage;
    private final AuthService authService;
    private final Table accountButtons = new Table();
    private final Label signedIn;
    private final BitmapFont font;
    private final Texture buttonBackground;   // solid gray, for the lobby code box
    private final Texture buttonPanel;        // every button: see-through black...
    private final Texture buttonHover;        // ...turning see-through white on hover
    private boolean requestPending;
    private final AudioManager audio;   // for the button click sound

    private final Texture grassTexture;
    private final Texture titleTexture;

    public MainMenuScreen(Main game) {
        authService = game.getAuthService();
        audio = game.getAudio();
        game.getAudio().playMusic(MusicTrack.MENU);   // starts on the first click (browser rule)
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
        buttonPanel = ButtonLook.solidColor(ButtonLook.PANEL);
        buttonHover = ButtonLook.solidColor(ButtonLook.HOVER);
        buttonStyle.up = new TextureRegionDrawable(buttonPanel);
        buttonStyle.over = new TextureRegionDrawable(buttonHover);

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

        TextButton createLobby = new TextButton("Create Lobby", buttonStyle);
        TextButton joinLobby = new TextButton("Join Lobby", buttonStyle);
        createLobby.getLabel().setFontScale(1.5f);
        joinLobby.getLabel().setFontScale(1.5f);
        table.add(createLobby).prefWidth(250f).height(66f).padRight(12f);
        table.add(joinLobby).prefWidth(250f).height(66f);
        table.row();

        TextButton changeCar = new TextButton("Change Car", buttonStyle);
        changeCar.getLabel().setFontScale(1.2f);
        table.add(changeCar).colspan(2).prefWidth(250f).height(50f).padTop(12f);
        stage.addActor(table);

        // Keep account controls independent of the centered lobby buttons.
        accountButtons.setFillParent(true);
        accountButtons.top().right();
        accountButtons.padTop(16f).padRight(16f);

        TextButton signUp = new TextButton("Sign Up", buttonStyle);
        TextButton logIn = new TextButton("Log In", buttonStyle);

        // Adding the buttons we just implemented to the table
        accountButtons.add(signUp).size(112f, 44f).padBottom(8f);
        accountButtons.row(); // Adding this makes the buttons vertical instead of horizontal, comment out for horizontal
        accountButtons.add(logIn).size(112f, 44f);
        table.addActor(accountButtons);

        onClick(signUp, authService::signUp);
        onClick(logIn, authService::logIn);

        Label.LabelStyle labelStyle = new Label.LabelStyle(font, Color.WHITE);
        signedIn = new Label("Signed in", labelStyle);
        Table accountStatus = new Table();
        accountStatus.setFillParent(true);
        accountStatus.top().right().pad(16f);
        accountStatus.add(signedIn);
        table.addActor(accountStatus);

        // This in charge of showing the lobby-code form allowing for a user to enter and join a lobby /////////
        Table form = new Table();
        form.setFillParent(true);
        form.setVisible(false);
        TextField.TextFieldStyle fieldStyle = new TextField.TextFieldStyle();
        fieldStyle.font = font;
        fieldStyle.fontColor = Color.WHITE;
        fieldStyle.background = new TextureRegionDrawable(buttonBackground);   // code box stays solid gray
        TextureRegionDrawable cursor = new TextureRegionDrawable(buttonBackground);
        fieldStyle.cursor = cursor.tint(Color.WHITE);
        fieldStyle.cursor.setMinWidth(2);
        fieldStyle.selection = cursor.tint(Color.GRAY);
        TextField code = new TextField("", fieldStyle);
        code.setTextFieldFilter((field, c) -> c >= '0' && c <= '9');
        Label feedback = new Label("", labelStyle);
        TextButton submit = new TextButton("Join", buttonStyle);
        TextButton cancel = new TextButton("Cancel", buttonStyle);

        form.add(new Label("Six-digit lobby code", labelStyle)).colspan(2).left().padBottom(6f);
        form.row();
        form.add(code).colspan(2).growX().height(42f);
        form.row();
        form.add(feedback).colspan(2).left().height(34f);
        form.row();
        form.add(submit).width(120f).height(44f).padRight(8f);
        form.add(cancel).width(120f).height(44f);
        stage.addActor(form);

        MultiplayerClient.LobbyListener listener = new MultiplayerClient.LobbyListener() {
            @Override
            public void entered(LobbyCreatedResponse room) {
                game.setScreen(new LobbyScreen(game, room));
                MainMenuScreen.this.dispose();
            }

            @Override
            public void failed(String reason) {
                requestPending = false;
                if (!form.isVisible()) createLobby.setText("Retry Create Lobby");
                feedback.setText(reason);
                submit.setText("Join");
                code.setDisabled(false);
                if (form.isVisible()) stage.setKeyboardFocus(code);
            }
        };
        onClick(createLobby, () -> {
            if (requestPending) return;
            requestPending = true;
            createLobby.setText("Creating...");
            game.requestCreateLobby(listener);
        });
        onClick(changeCar, () -> {
            if (requestPending) return;
            // Switch screens on the next frame, not in the middle of the stage handling this click
            Gdx.app.postRunnable(() -> {
                game.setScreen(new CarSelectScreen(game));
                MainMenuScreen.this.dispose();
            });
        });
        onClick(joinLobby, () -> {
            if (requestPending) return;
            table.setVisible(false);
            form.setVisible(true);
            feedback.setText("");
            stage.setKeyboardFocus(code);
        });
        onClick(cancel, () -> {
            if (requestPending) return;
            stage.setKeyboardFocus(null);
            form.setVisible(false);
            table.setVisible(true);
        });
        Runnable join = () -> {
            if (requestPending) return;
            String value = code.getText();
            if (!value.matches("[1-9][0-9]{5}")) {
                feedback.setText("Enter a six-digit lobby code.");
                return;
            }
            requestPending = true;
            code.setDisabled(true);
            submit.setText("Joining...");
            feedback.setText("");
            game.requestJoinLobby(value, listener);
        };
        onClick(submit, join);
        code.setTextFieldListener((field, c) -> {
            if (c == '\r' || c == '\n') join.run();
        });
        Gdx.input.setInputProcessor(stage);
    }


    private void onClick(TextButton button, Runnable action) {
        button.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                audio.playExact(Sfx.UI_CLICK);   // every menu button clicks
                action.run();
            }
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
    public void render(float delta) {
        // Clear the previous frame before updating and drawing the menu.
        ScreenUtils.clear(Color.BLACK);
        // The token exchange can finish after this screen opens. Restore the buttons on expiry.
        boolean loggedIn = authService.isLoggedIn();
        accountButtons.setVisible(!loggedIn);
        signedIn.setVisible(loggedIn);
        stage.act(delta);
        // The map renderer also uses a viewport. Draw UI with the same viewport used for input.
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
        buttonBackground.dispose();
        buttonPanel.dispose();
        buttonHover.dispose();
        grassTexture.dispose();
        titleTexture.dispose();
    }
}
