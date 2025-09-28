package com.isne12.drop2;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
// import com.badlogic.gdx.audio.Music; // ไม่ได้ใช้แล้ว
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;

public class MainMenuScreen implements Screen {

    final Main game;

    // UI Textures
    Texture backgroundTexture;
    Texture gameTitleTexture;
    Texture buttonActionTexture;
    // Texture buttonStoryTexture; // ไม่ได้ใช้แล้ว

    // Audio - ไม่ได้ใช้แล้ว
    // Music menuMusic;

    // Button Rectangle for touch detection
    Rectangle actionButtonRect;
    // Rectangle storyButtonRect; // ไม่ได้ใช้แล้ว

    // Touch position helper
    Vector3 touchPos;

    public MainMenuScreen(final Main game) {
        this.game = game;

        // Load assets
        backgroundTexture = new Texture(Gdx.files.internal("bg_png.png"));
        buttonActionTexture = new Texture(Gdx.files.internal("button.png"));


        // menuMusic = Gdx.audio.newMusic(Gdx.files.internal("music.mp3")); // ไม่ได้ใช้แล้ว

        touchPos = new Vector3();

        // Initialize button rectangle
        float buttonWidth = 4f;
        float buttonHeight = 1f;
        actionButtonRect = new Rectangle(0, 0, buttonWidth, buttonHeight);
        // storyButtonRect = new Rectangle(0, 0, buttonWidth, buttonHeight); // ไม่ได้ใช้แล้ว
    }

    @Override
    public void show() {
        // menuMusic.play(); // ไม่ได้ใช้แล้ว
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
        // game.batch.draw(buttonStoryTexture, storyButtonRect.x, storyButtonRect.y, storyButtonRect.width, storyButtonRect.height); // ไม่ได้ใช้แล้ว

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

        // Position it vertically (ประมาณ 40% จากด้านล่างของจอ)
        actionButtonRect.setPosition(buttonX, worldHeight * 0.1f); // ปรับตำแหน่งให้ต่ำลงมาหน่อยเพื่อให้มีพื้นที่ด้านบน
    }

    @Override
    public void hide() {
        // menuMusic.stop(); // ไม่ได้ใช้แล้ว
    }

    @Override
    public void dispose() {
        // Dispose all assets to prevent memory leaks!
        backgroundTexture.dispose();
        buttonActionTexture.dispose();
        // buttonStoryTexture.dispose(); // ไม่ได้ใช้แล้ว
        // menuMusic.dispose(); // ไม่ได้ใช้แล้ว
    }

    @Override
    public void pause() {}

    @Override
    public void resume() {}
}
