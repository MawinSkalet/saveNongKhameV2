package com.isne12.drop2;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.ScreenUtils;

public class VisualNovelScreen implements Screen {
    final Main game;

    // --- Story State ---
    private enum StoryState { DIALOGUE, CHOOSING, ENDING }
    private StoryState currentState;
    private boolean isGoodEndingPath = false; // Determines which ending to play

    // --- Expanded DialogueLine for choices and jumps ---
    private static class DialogueLine {
        String speakerName;
        String text;
        Texture portrait;

        Choice[] choices; // If not null, this line presents choices
        boolean isEndOfPath = false; // Marks the last line of a story branch

        DialogueLine(String speakerName, String text, Texture portrait) {
            this.speakerName = speakerName;
            this.text = text;
            this.portrait = portrait;
            this.choices = null;
        }

        // Constructor for lines with choices
        DialogueLine(String speakerName, String text, Texture portrait, Choice... choices) {
            this(speakerName, text, portrait);
            this.choices = choices;
        }
    }

    // --- Choice Class ---
    private static class Choice {
        String text;
        int targetLineIndex;
        boolean setsGoodEnding; // Determines the story path
        Rectangle bounds;

        Choice(String text, int targetLineIndex, boolean setsGoodEnding) {
            this.text = text;
            this.targetLineIndex = targetLineIndex;
            this.setsGoodEnding = setsGoodEnding;
        }
    }

    private Array<DialogueLine> script;
    private int currentLineIndex = 0;

    // Textures
    private Texture backgroundTexture;
    private Texture dialogueBoxTexture;
    private Texture pharanPortrait, khemjiraPortrait, rumphuengPortrait;

    private GlyphLayout glyphLayout;

    public VisualNovelScreen(final Main game) {
        this.game = game;
        this.glyphLayout = new GlyphLayout();
        this.currentState = StoryState.DIALOGUE;

        // Load all necessary assets
        backgroundTexture = new Texture("bg1.jpg");
        dialogueBoxTexture = new Texture("whitePixel.png");

        // --- Map characters to portraits ---
        pharanPortrait = new Texture("HeroFight1.png"); // Pharan = Paran
        khemjiraPortrait = new Texture("GoodBoy1.png"); // Khemjira = Khame
        rumphuengPortrait = new Texture("BadPlay1.png"); // Rumphueng = Ramphan

        script = createFullScript();
    }

    // --- New, Longer Dialogue Script ---
    private Array<DialogueLine> createFullScript() {
        Array<DialogueLine> s = new Array<>();

        // --- Introduction ---
        s.add(new DialogueLine("Narrator", "For 400 years, the bloodline has been cursed. A son will not live to see his 21st year. For Khemjira, that day is fast approaching.", null));
        s.add(new DialogueLine("Khemjira", "No... not again! Please, leave me alone!", khemjiraPortrait));
        s.add(new DialogueLine("Rumphueng", "Your pleas are meaningless. Your ancestor, my love, betrayed me. His sin flows through your veins, and his debt must be paid in blood!", rumphuengPortrait));
        s.add(new DialogueLine("Narrator", "Desperate to survive, Khemjira seeks the aid of Pharan, a master of white magic known for his refusal to interfere with karmic fate.", null));
        s.add(new DialogueLine("Pharan", "(This young man... his aura is familiar. And the spirit that haunts him... Rumphueng. Can it be? After all these centuries...)", pharanPortrait));
        s.add(new DialogueLine("Khemjira", "Master Pharan, you're my last hope! The curse... it's getting stronger. I can feel my life slipping away!", khemjiraPortrait));
        s.add(new DialogueLine("Pharan", "To break a curse born of karma is to challenge the very laws of cause and effect. It is a dangerous path.", pharanPortrait));
        s.add(new DialogueLine("Khemjira", "But it's not my karma! It was an ancestor's sin! Why must I pay the price for something I didn't do?", khemjiraPortrait));
        s.add(new DialogueLine("Rumphueng", "Because you share his face! Every time I see you, I see the man who cast me aside! Your suffering is my only solace!", rumphuengPortrait));

        // --- The Main Choice ---
        s.add(new DialogueLine("Pharan", "(He is right. The boy is innocent. But her pain... it is also real. The root of this curse is not just hatred, but profound sorrow. I cannot simply destroy her.)", pharanPortrait,
            new Choice("Confront Rumphueng's spirit with compassion. Seek to purify it.", s.size + 1, true),    // Good Path
            new Choice("Her rage is too powerful. Prepare to fight and vanquish the spirit.", s.size + 8, false) // Bad Path
        ));

        // --- Good Ending Path ---
        s.add(new DialogueLine("Pharan", "Rumphueng! I will not raise my weapon against you. The man you knew... in that past life... that was me.", pharanPortrait));
        s.add(new DialogueLine("Rumphueng", "What?! You... you dare claim his face as your own? LIES!", rumphuengPortrait));
        s.add(new DialogueLine("Pharan", "My soul has been reborn, as has yours. I carry the weight of my past sins. I betrayed your love, and for that, I have lived with endless regret.", pharanPortrait));
        s.add(new DialogueLine("Khemjira", "He's telling the truth... I can feel it. Your sorrow... it resonates with his.", khemjiraPortrait));
        s.add(new DialogueLine("Rumphueng", "Regret...? All I have known is vengeance. It is all that has sustained me in this darkness.", rumphuengPortrait));
        s.add(new DialogueLine("Pharan", "Then let it end. Let me atone. Release Khemjira from this undeserved fate, and allow my spirit to guide yours to the light. Let us both be free.", pharanPortrait));
        s.add(new DialogueLine("Narrator", "Tears of shadow streamed from Rumphueng's form. The burning rage gave way to a wave of sorrow. The curse, fueled by hatred, finally shattered.", null));
        s.get(s.size - 1).isEndOfPath = true; // Mark as the final line

        // --- Bad Ending Path ---
        s.add(new DialogueLine("Pharan", "Her spirit is too corrupted by 400 years of rage. Words will not reach her. We must prepare for battle.", pharanPortrait));
        s.add(new DialogueLine("Khemjira", "But... you said interfering was dangerous!", khemjiraPortrait));
        s.add(new DialogueLine("Pharan", "It is. But allowing an innocent to perish is a greater sin. Stand behind me, Khemjira. I will protect you.", pharanPortrait));
        s.add(new DialogueLine("Rumphueng", "Protect him? You cannot protect anyone from my wrath! I will drag you both to hell together!", rumphuengPortrait));
        s.add(new DialogueLine("Narrator", "Pharan raised his hands, gathering sacred light. The time for words was over. A battle against a vengeful past was about to begin.", null));
        s.get(s.size - 1).isEndOfPath = true; // Mark as the final line

        return s;
    }

    @Override
    public void render(float delta) {
        handleInput();
        ScreenUtils.clear(Color.BLACK);
        game.viewport.apply();
        game.batch.setProjectionMatrix(game.viewport.getCamera().combined);
        game.batch.begin();

        float worldW = game.viewport.getWorldWidth();
        DialogueLine currentLine = script.get(currentLineIndex);

        game.batch.draw(backgroundTexture, 0, 0, worldW, game.viewport.getWorldHeight());
        drawPortraits(currentLine, worldW);

        game.batch.setColor(0, 0, 0, 0.75f);
        game.batch.draw(dialogueBoxTexture, 0, 0, worldW, 2.0f);
        game.batch.setColor(Color.WHITE);

        if (currentLine.speakerName != null && !currentLine.speakerName.equals("Narrator")) {
            game.font.getData().setScale(0.015f);
            game.font.draw(game.batch, currentLine.speakerName, 0.5f, 1.7f);
        }

        game.font.getData().setScale(0.012f);
        glyphLayout.setText(game.font, currentLine.text, Color.WHITE, worldW - 1f, Align.left, true);
        game.font.draw(game.batch, glyphLayout, 0.5f, 1.2f);

        if (currentState == StoryState.CHOOSING) {
            drawChoices(currentLine, worldW);
        } else {
            game.font.draw(game.batch, "Click to continue...", worldW - 2.5f, 0.3f);
        }

        game.batch.end();
    }

    private void drawPortraits(DialogueLine currentLine, float worldW) {
        float pWidth = 3f, pHeight = 3f, pY = 2.0f;
        Color faded = new Color(0.5f, 0.5f, 0.5f, 1f);

        // Pharan (Hero) on the left
        game.batch.setColor(currentLine.portrait == pharanPortrait ? Color.WHITE : faded);
        game.batch.draw(pharanPortrait, 0.2f, pY, pWidth, pHeight);

        // Khemjira (Cursed) on the right
        game.batch.setColor(currentLine.portrait == khemjiraPortrait ? Color.WHITE : faded);
        game.batch.draw(khemjiraPortrait, worldW - pWidth - 0.2f, pY, pWidth, pHeight);

        // Rumphueng (Spirit) appears in Khemjira's place when speaking
        if (currentLine.portrait == rumphuengPortrait) {
            game.batch.setColor(Color.WHITE);
            game.batch.draw(rumphuengPortrait, worldW - pWidth - 0.2f, pY, pWidth, pHeight);
        }
        game.batch.setColor(Color.WHITE);
    }

    private void drawChoices(DialogueLine currentLine, float worldW) {
        for (int i = 0; i < currentLine.choices.length; i++) {
            Choice choice = currentLine.choices[i];
            float btnW = 10f, btnH = 1.2f;
            float btnX = (worldW - btnW) / 2;
            float btnY = 3.0f - (i * (btnH + 0.3f));
            choice.bounds = new Rectangle(btnX, btnY, btnW, btnH);

            game.batch.setColor(0.1f, 0.1f, 0.2f, 0.9f); // Dark blue box
            game.batch.draw(dialogueBoxTexture, choice.bounds.x, choice.bounds.y, choice.bounds.width, choice.bounds.height);
            game.batch.setColor(Color.WHITE);

            glyphLayout.setText(game.font, choice.text, Color.WHITE, choice.bounds.width - 0.4f, Align.center, true);
            game.font.draw(game.batch, glyphLayout, choice.bounds.x + 0.2f, choice.bounds.y + choice.bounds.height / 2f + glyphLayout.height / 2f);
        }
    }

    private void handleInput() {
        if (Gdx.input.justTouched()) {
            if (currentState == StoryState.DIALOGUE) {
                DialogueLine currentLine = script.get(currentLineIndex);
                if (currentLine.isEndOfPath) {
                    currentState = StoryState.ENDING; // Set state to ENDING on the last line
                } else if (currentLine.choices != null) {
                    currentState = StoryState.CHOOSING;
                } else {
                    currentLineIndex++;
                }
            } else if (currentState == StoryState.CHOOSING) {
                float touchX = game.viewport.unproject(new com.badlogic.gdx.math.Vector2(Gdx.input.getX(), Gdx.input.getY())).x;
                float touchY = game.viewport.unproject(new com.badlogic.gdx.math.Vector2(Gdx.input.getX(), Gdx.input.getY())).y;

                for (Choice choice : script.get(currentLineIndex).choices) {
                    if (choice.bounds != null && choice.bounds.contains(touchX, touchY)) {
                        isGoodEndingPath = choice.setsGoodEnding; // Set the ending path
                        currentLineIndex = choice.targetLineIndex;
                        currentState = StoryState.DIALOGUE;
                        break;
                    }
                }
            } else if (currentState == StoryState.ENDING) {
                // This is the final click after the last dialogue line has been displayed
                if (isGoodEndingPath) {
                    game.setScreen(new MainMenuScreen(game));
                } else {
                    game.setScreen(new ContinuousScrollingScreen(game));
                }
                dispose();
            }
        }
    }

    @Override
    public void dispose() {
        backgroundTexture.dispose();
        dialogueBoxTexture.dispose();
        pharanPortrait.dispose();
        khemjiraPortrait.dispose();
        rumphuengPortrait.dispose();
    }

    @Override public void show() {}
    @Override public void resize(int width, int height) { game.viewport.update(width, height, true); }
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}
}
