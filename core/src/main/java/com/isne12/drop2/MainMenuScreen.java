package com.isne12.drop2;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;

public class MainMenuScreen implements Screen {

    final Main game;

    // UI Textures
    Texture backgroundTexture;
    Texture buttonActionTexture;
    Texture buttonVisualNovelTexture;

    // Music menuMusic;
    Music backgroundMusic;
    Rectangle actionButtonRect;
    Rectangle visualNovelButtonRect;

    // Touch position helper
    Vector3 touchPos;

    public MainMenuScreen(final Main game) {
        this.game = game;

        // Load assets
        backgroundTexture = new Texture(Gdx.files.internal("bg_png.png"));
        buttonActionTexture = new Texture(Gdx.files.internal("button.png"));
        buttonVisualNovelTexture = new Texture(Gdx.files.internal("vn_button.png"));
        this.backgroundMusic = Gdx.audio.newMusic(Gdx.files.internal("horror.mp3"));

        touchPos = new Vector3();

        // Initialize button rectangle
        float buttonWidth = 4f;
        float buttonHeight = 1f;
        actionButtonRect = new Rectangle(0, 0, buttonWidth, buttonHeight);
        visualNovelButtonRect = new Rectangle(0, 0, buttonWidth, buttonHeight);
    }

    @Override
    public void show() {
        backgroundMusic.setLooping(true); // Make the music loop
        backgroundMusic.setVolume(0.5f);  // Set volume to 50% (optional)
        backgroundMusic.play();
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Color.BLACK);

        game.viewport.apply();
        game.batch.setProjectionMatrix(game.viewport.getCamera().combined);

        game.batch.begin();

        // 1. Draw Background
        game.batch.draw(backgroundTexture, 0, 0, game.viewport.getWorldWidth(), game.viewport.getWorldHeight());



        // 3. Draw "PLAY GAME" Button
        game.batch.draw(buttonActionTexture, actionButtonRect.x, actionButtonRect.y, actionButtonRect.width, actionButtonRect.height);
        game.batch.draw(buttonVisualNovelTexture, visualNovelButtonRect.x, visualNovelButtonRect.y, visualNovelButtonRect.width, visualNovelButtonRect.height);

        game.batch.end();

        // 4. Handle Input
        handleInput();
    }

    private void handleInput() {
        // Keyboard Input - เราจะใช้แค่ปุ่มเดียวสำหรับเริ่มเกม
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE) || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            changeToScreen(new ContinuousScrollingScreen(game));
        }

        // Touch Input
        if (Gdx.input.justTouched()) {
            touchPos.set(Gdx.input.getX(), Gdx.input.getY(), 0);
            game.viewport.unproject(touchPos);

            if (actionButtonRect.contains(touchPos.x, touchPos.y)) {
                changeToScreen(new ContinuousScrollingScreen(game));
            } else if (visualNovelButtonRect.contains(touchPos.x, touchPos.y)) { // Changed to else if
                changeToScreen(new VisualNovelScreen(game));
            }
        }
    }

    private void changeToScreen(Screen newScreen) {
        game.setScreen(newScreen);
        dispose();
    }

    @Override
    public void resize(int width, int height) {
        game.viewport.update(width, height, true);

        // Recalculate button position on resize
        float worldWidth = game.viewport.getWorldWidth();
        float worldHeight = game.viewport.getWorldHeight();

        // Center the button horizontally
        float buttonX = (worldWidth - actionButtonRect.width) / 2;

        actionButtonRect.setPosition(buttonX, worldHeight * 0.1f); //
        visualNovelButtonRect.setPosition(buttonX, worldHeight - 5f );// ปรับตำแหน่งให้ต่ำลงมาหน่อยเพื่อให้มีพื้นที่ด้านบน
    }

    @Override
    public void hide() {

    }

    @Override
    public void dispose() {
        // Dispose all assets to prevent memory leaks!
        backgroundTexture.dispose();
        buttonActionTexture.dispose();
        buttonVisualNovelTexture.dispose();
        backgroundMusic.dispose();
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}
}
