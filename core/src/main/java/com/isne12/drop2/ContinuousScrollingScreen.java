package com.isne12.drop2;

import com.badlogic.gdx.*;
import com.badlogic.gdx.audio.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.utils.*;


public class ContinuousScrollingScreen implements Screen {
    final Main game;

    // ===== Background (สลับ current/next) =====
    Array<Texture> backgroundTextures;
    int currentBgIndex = 0;
    int nextBgIndex    = 1;
    float bgY1 = 0f, bgY2, bgScrollSpeed = 3.0f;
    float totalScrollDistance = 0f, distancePerBackground = 15f;

    // ===== Hero/Boss Animation =====
    Animation<TextureRegion> heroAnimation;
    Animation<TextureRegion> bossAnimation;
    float heroStateTime = 0f, bossStateTime = 0f;
    Vector2 playerVelocity = new Vector2();

    Array<Texture> heroFrameTextures = new Array<>();
    Array<Texture> bossFrameTextures = new Array<>();

    // ===== Enemy Weapon (fan1/fan2) =====
    enum WeaponType { fan1, fan2 }
    WeaponType enemyWeapon;
    Texture fan1Texture, fan2Texture;

    // ===== Shared Textures =====
    Texture bulletTexture;
    Texture whitePixel;

    // ===== Power-up System =====
    enum PowerUpType { HEALTH, DAMAGE_BOOST, MULTI_SHOT }

    private static class PowerUp {
        Sprite sprite;
        PowerUpType type;
        float lifetime;

        PowerUp(Sprite sprite, PowerUpType type) {
            this.sprite = sprite;
            this.type = type;
            this.lifetime = 12f;
        }
    }

    Array<PowerUp> powerUps = new Array<>();
    Texture healthItemTexture, damageItemTexture, multiShotItemTexture;

    int damageBoostAmount = 0;
    float damageBoostTimer = 0f;
    float damageBoostDuration = 15f;

    boolean hasMultiShot = false;
    float multiShotTimer = 0f;
    float multiShotDuration = 15f;

    float powerUpSpawnTimer = 0f;
    float powerUpSpawnInterval = 10f;

    private float spreadShotTimer = 0f;
    private int spreadShotIndex = 0;

    // ===== Audio =====
    Sound dropSound, shootSound, phaseChangeSound;
    Music music;

    // ===== Logical Sprites =====
    Sprite mySprite;
    Sprite bossSprite;

    // ===== Boss Movement & Attack Patterns =====
    enum BossPattern { HORIZONTAL, VERTICAL, FIGURE_EIGHT, ZIGZAG, CHASE } // Renamed CIRCLE
    BossPattern currentPattern = BossPattern.HORIZONTAL;
    float bossPatternTimer = 0f;

    Vector2 bossVelocity = new Vector2();
    float bossSpeed = 3.0f;
    float circleAngle = 0f;
    float circleCenterX, circleCenterY, circleRadius = 2.5f;

    enum AttackPattern { SINGLE, SPREAD, SPIRAL, AIMED, BARRAGE }
    AttackPattern currentAttack = AttackPattern.SINGLE;
    float attackPatternTimer = 0f;
    float spiralAngle = 0f;

    // ===== Bullets =====
    Array<Sprite> myBullets = new Array<>();
    Array<EnemyProjectile> enemyWeaponProjectiles = new Array<>();
    float myShootTimer = 0f;
    float enemyWeaponTimer = 0f;

    private static class EnemyProjectile {
        Sprite sprite;
        Vector2 velocity;

        EnemyProjectile(Sprite sprite, float vx, float vy) {
            this.sprite = sprite;
            this.velocity = new Vector2(vx, vy);
        }
    }

    // ===== Collisions =====
    Rectangle myRect = new Rectangle();
    Rectangle bossRect = new Rectangle();
    Rectangle tmpRect = new Rectangle();

    // ===== Stats =====
    int myHP = 100, myDMG = 25;
    int bossHP = 600, bossMaxHP = 600, bossDMG = 4;
    int score = 0;
    // ===== Phase System =====
    int currentPhase = 1;
    boolean isPhaseTransition = false;
    boolean gameOver = false;
    boolean gameWon = false;
    float phaseFlashTimer = 0f;
    boolean phaseFlashState = false;

    String[] phase1Dialogue = {
        "Paran: Ramphan, stop it, revenge would not fulfill anything",
        "Ramphan: No way, I will torture Khame in every reincarnation",
        "Paran: I'd never give Khame to you",
        "Ramphan: Then, I will take both of you to hell together"
    };

    String[] phase2Dialogue = {
        "Ramphan: Agh, how dare you make me bleed",
        "Ramphan: I will set the sea ablaze!!!",
        "Khame: Be careful Paran, now he will use everything he has",
        "Paran: Don't worry, I won't let anyone hurt you"
    };

    int currentDialogueIndex = 0;
    float dialogueTimer = 0f;
    float dialogueDisplayTime = 2.5f;
    boolean showingDialogue = false;
    String currentDialogueText = "";
    boolean victoryTriggered = false;
    boolean phaseTransitionAnimationDone = false;


    // ===== Victory Sequence =====
    Texture paranPortrait, khamePortrait, ramphanPortrait;
    boolean showingVictoryDialogue = false;

    String[] victoryDialogue = {
        "Ramphan: No... it can't be... I am the strongest!",
        "Paran: It's over, Ramphan. Your hatred has consumed you.",
        "Khame: Paran, we did it! We are finally free.",
        "Paran: Yes, my love. Together, forever."
    };
    // Array to define the speaker for each line of dialogue
    Texture[] victorySpeakers;

    Vector2 touchPos = new Vector2();

    String[] backgroundNames = {
        "Dawn Valley", "Morning Sky", "Noon Desert", "Sunset Ocean", "Final Dimension"
    };

    public ContinuousScrollingScreen(final Main game) {
        this.game = game;
        game.font.getData().setScale(0.012f);

        backgroundTextures = new Array<>();
        String[] bgFiles = {"bg1.jpg","bg2.jpg","bg3.jpg","bg4.jpg","bg5.jpg"};
        for (String f : bgFiles) {
            try { backgroundTextures.add(new Texture(f)); }
            catch (Exception e) { backgroundTextures.add(new Texture("background.png")); }
        }
        bgY2 = game.viewport.getWorldHeight();

        heroAnimation = createAnimation("HeroFight", 5, heroFrameTextures, 0.15f);
        bossAnimation = createAnimation("BadPlay",  5, bossFrameTextures, 0.15f);

        TextureRegion heroFirst = heroAnimation.getKeyFrame(0);
        mySprite = new Sprite(heroFirst);
        mySprite.setSize(0.8f, 0.8f);
        mySprite.setPosition(0, 0);

        TextureRegion bossFirst = bossAnimation.getKeyFrame(0);
        bossSprite = new Sprite(bossFirst);
        bossSprite.setSize(1.0f, 1.0f);
        bossSprite.setPosition(game.viewport.getWorldWidth()/2f - 0.5f, game.viewport.getWorldHeight() - 1.5f);

        circleCenterX = game.viewport.getWorldWidth() / 2f;
        circleCenterY = game.viewport.getWorldHeight() - 2.5f;

        fan1Texture   = new Texture("badW1.png");
        fan2Texture   = new Texture("badW2.png");
        enemyWeapon   = WeaponType.fan1;
        bulletTexture = new Texture("powers.png");

        // Power-up textures
        healthItemTexture = new Texture("health_item.png");
        damageItemTexture = new Texture("damage_item.png");
        multiShotItemTexture = new Texture("multishot_item.png");

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        whitePixel = new Texture(pixmap);
        pixmap.dispose();

        dropSound        = Gdx.audio.newSound(Gdx.files.internal("drop.mp3"));
        shootSound       = dropSound;
        phaseChangeSound = dropSound;
        music            = Gdx.audio.newMusic(Gdx.files.internal("satu99.mp3"));
        music.setLooping(true);
        music.setVolume(0.5f);
        paranPortrait = new Texture("HeroFight1.png");
        khamePortrait = new Texture("GoodBoy1.png");
        ramphanPortrait = new Texture("BadPlay1.png");

        // Assign speakers for the victory dialogue
        victorySpeakers = new Texture[]{
            ramphanPortrait,
            paranPortrait,
            khamePortrait,
            paranPortrait
        };

        startDialogue(phase1Dialogue);
    }



    private Animation<TextureRegion> createAnimation(String baseName, int count, Array<Texture> holder, float frameDuration) {
        TextureRegion[] frames = new TextureRegion[count];
        for (int i = 0; i < count; i++) {
            Texture t = new Texture(baseName + (i + 1) + ".png");
            holder.add(t);
            frames[i] = new TextureRegion(t);
        }
        Animation<TextureRegion> anim = new Animation<>(frameDuration, frames);
        anim.setPlayMode(Animation.PlayMode.LOOP);
        return anim;
    }

    private void startDialogue(String[] dialogue) {
        showingDialogue = true;
        currentDialogueIndex = 0;
        dialogueTimer = 0f;
        if (dialogue.length > 0) {
            currentDialogueText = dialogue[0];
        }



    }
    private void startVictorySequence() {
        isPhaseTransition = false; // Stop any phase transition effects
        showingVictoryDialogue = true;

        // Clear all projectiles and items from the screen
        myBullets.clear();
        enemyWeaponProjectiles.clear();
        powerUps.clear();

        // Start the victory dialogue
        startDialogue(victoryDialogue);
    }


    @Override public void show() { music.play(); }

    @Override
    public void render(float delta) {
        // --- Step 1: Update the game's state based on the current mode ---
        // The order of these checks is critical for stability.
        if (gameOver || gameWon) {
            // State 1: The game has ended. Only handle input to exit.
            handleEndScreenInput();
        } else if (showingDialogue) {
            // State 2: A character is speaking. Only update the dialogue.
            updateDialogue(delta);
        } else if (isPhaseTransition) {
            // State 3: The boss is animating its phase change.
            updatePhaseTransition(delta);
        } else {
            // State 4: Normal Gameplay. This is the ONLY place this logic runs.
            handleInput(delta);
            update(delta); // update() is now safely contained in this state.
        }

        // --- Step 2: Clear the screen and draw the final, updated state ---
        ScreenUtils.clear(Color.BLACK);
        draw(delta);
    }
    private void handleEndScreenInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) ||
            Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) ||
            Gdx.input.isKeyJustPressed(Input.Keys.SPACE) ||
            Gdx.input.justTouched()) {

            game.setScreen(new MainMenuScreen(game));
            // IMPORTANT: Do NOT call dispose() here. LibGDX manages screen disposal.
        }
    }


    private void updateDialogue(float delta) {
        dialogueTimer += delta;

        if (dialogueTimer >= dialogueDisplayTime) {
            dialogueTimer = 0f;
            currentDialogueIndex++;

            // Choose which dialogue set to use
            String[] currentDialogue;

            if (showingVictoryDialogue) {
                currentDialogue = victoryDialogue;
            } else if (currentPhase == 1) {
                currentDialogue = phase1Dialogue;
            } else {
                currentDialogue = phase2Dialogue;
            }

            if (currentDialogueIndex < currentDialogue.length) {
                currentDialogueText = currentDialogue[currentDialogueIndex];
            } else {
                showingDialogue = false; // Dialogue is over
                if (isPhaseTransition) {
                    // This was the dialogue for the phase transition
                    isPhaseTransition = false;
                    currentPhase = 2;
                    applyPhase2Changes();
                } else if (showingVictoryDialogue) {
                    // This was the victory dialogue, end the game
                    showingVictoryDialogue = false;
                    gameWon = true;
                }
            }
        }
    }

    private void handleInput(float delta) {
        float targetSpeedX = 0; // The direction we WANT to go

        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D))
            targetSpeedX = 4f;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT)  || Gdx.input.isKeyPressed(Input.Keys.A))
            targetSpeedX = -4f;

        // Smoothly interpolate the current velocity towards the target velocity for smoother keyboard controls
        float acceleration = 15f * delta;
        playerVelocity.x = MathUtils.lerp(playerVelocity.x, targetSpeedX, acceleration);

        if (Gdx.input.isTouched()) {
            // Touch input can remain direct for responsiveness
            touchPos.set(Gdx.input.getX(), Gdx.input.getY());
            game.viewport.unproject(touchPos);
            mySprite.setCenterX(touchPos.x);
            playerVelocity.x = 0; // Stop keyboard movement if touching
        }

        // Apply the final velocity to the sprite
        mySprite.translateX(playerVelocity.x * delta);

        if (Gdx.input.isKeyPressed(Input.Keys.SPACE) || Gdx.input.isKeyPressed(Input.Keys.W) || Gdx.input.isKeyPressed(Input.Keys.UP)) {
            myShootTimer += delta;
            if (myShootTimer > 0.25f) {
                myShootTimer = 0f;
                spawnPlayerBullet();
                shootSound.play(0.35f);
            }
        }
    }

    private void update(float delta) {
        scrollBackground(delta);

        // =================================================================
        // ===== FIX 1: BOSS AI IS NOW CALLED IN THE MAIN UPDATE LOOP =====
        // The methods for boss movement and attacks were never being called.
        // Adding them here makes the boss active during normal gameplay.
        updateBossMovement(delta);
        updateBossAttacks(delta);
        // =================================================================

        updatePowerUps(delta);
        float worldW = game.viewport.getWorldWidth(), worldH = game.viewport.getWorldHeight();
        mySprite.setX(MathUtils.clamp(mySprite.getX(), 0, worldW - mySprite.getWidth()));
        float myHitboxReduce = 0.80f;
        float bossHitboxReduce = 0.30f;

        myRect.set(
            mySprite.getX() + mySprite.getWidth() * myHitboxReduce / 2f,
            mySprite.getY() + mySprite.getHeight() * myHitboxReduce / 2f,
            mySprite.getWidth() * (1f - myHitboxReduce),
            mySprite.getHeight() * (1f - myHitboxReduce)
        );

        bossRect.set(
            bossSprite.getX() + bossSprite.getWidth() * bossHitboxReduce / 2f,
            bossSprite.getY() + bossSprite.getHeight() * bossHitboxReduce / 2f,
            bossSprite.getWidth() * (1f - bossHitboxReduce),
            bossSprite.getHeight() * (1f - bossHitboxReduce)
        );

        // Update player bullets and check for collision with boss
        for (int i = myBullets.size - 1; i >= 0; i--) {
            Sprite b = myBullets.get(i);
            b.translateY(3.5f * delta);
            if (b.getY() > worldH) {
                myBullets.removeIndex(i);
                continue;
            }

            // ===== FIX 2: REMOVED REDUNDANT CHECK =====
            // This `if` block is already inside the main gameplay state in render(),
            // so we don't need to check for `!isPhaseTransition` again.
            tmpRect.set(
                b.getX() + b.getWidth() * 0.3f,
                b.getY() + b.getHeight() * 0.3f,
                b.getWidth() * 0.4f,
                b.getHeight() * 0.4f
            );
            if (bossRect.overlaps(tmpRect)) {
                int totalDamage = myDMG + damageBoostAmount;
                bossHP -= totalDamage;
                myBullets.removeIndex(i);
                dropSound.play(0.5f);
                score += 10;

                // Check for victory first, as it's the highest priority endgame state.
                if (bossHP <= 0 && !gameWon && !showingVictoryDialogue) {
                    bossHP = 0;
                    victoryTriggered = true;
                    // FIX: Immediately stop processing bullets this frame.
                    // The victory sequence will be triggered at the end of the update().
                    break;
                }
                // Then, check for phase transition if victory hasn't been triggered.
                // The `!isPhaseTransition` check is still needed here to prevent it from triggering multiple times.
                else if (currentPhase == 1 && bossHP <= bossMaxHP / 2 && !isPhaseTransition) {
                    isPhaseTransition = true;
                    startPhaseTransition();
                    // FIX: Immediately stop processing bullets this frame.
                    // startPhaseTransition() clears the bullet array, so we must exit the loop.
                    break;
                }
            }
        }

        // Update enemy projectiles and check for collision with player
        for (int i = enemyWeaponProjectiles.size - 1; i >= 0; i--) {
            EnemyProjectile ep = enemyWeaponProjectiles.get(i);
            Sprite p = ep.sprite;

            p.translate(ep.velocity.x * delta, ep.velocity.y * delta);

            // Remove if off-screen
            if (p.getY() < -p.getHeight() - 1f ||
                p.getY() > worldH + 1f ||
                p.getX() < -p.getWidth() - 1f ||
                p.getX() > worldW + 1f) {
                enemyWeaponProjectiles.removeIndex(i);
                continue;
            }

            tmpRect.set(
                p.getX() + p.getWidth() * 0.40f,
                p.getY() + p.getHeight() * 0.40f,
                p.getWidth() * 0.20f,
                p.getHeight() * 0.20f
            );
            if (myRect.overlaps(tmpRect)) {
                myHP -= bossDMG;
                enemyWeaponProjectiles.removeIndex(i);
                dropSound.play(0.6f);
                if (myHP <= 0) { myHP = 0; gameOver = true; }
            }
        }

        // Trigger the victory sequence if the flag was set
        if (victoryTriggered) {
            victoryTriggered = false; // Reset the trigger
            startVictorySequence();
            return; // FIX: Exit the update loop immediately after starting the victory sequence
        }
    }

    private void spawnPowerUp() {
        float worldW = game.viewport.getWorldWidth();
        float worldH = game.viewport.getWorldHeight();

        PowerUpType[] types = PowerUpType.values();
        PowerUpType randomType = types[MathUtils.random(types.length - 1)];

        Texture itemTexture;
        switch (randomType) {
            case HEALTH:
                itemTexture = healthItemTexture;
                break;
            case DAMAGE_BOOST:
                itemTexture = damageItemTexture;
                break;
            case MULTI_SHOT:
                itemTexture = multiShotItemTexture;
                break;
            default:
                itemTexture = healthItemTexture;
        }

        Sprite itemSprite = new Sprite(itemTexture);
        itemSprite.setSize(0.7f, 0.7f);
        float randomX = MathUtils.random(0.5f, worldW - 0.85f);
        itemSprite.setPosition(randomX, worldH);

        PowerUp powerUp = new PowerUp(itemSprite, randomType);
        powerUps.add(powerUp);
    }

    private void updatePowerUps(float delta) {
        // The main render loop already ensures this is only called during gameplay,
        // so the `!isPhaseTransition` check isn't strictly necessary but adds safety.
        powerUpSpawnTimer += delta;
        if (powerUpSpawnTimer >= powerUpSpawnInterval) {
            powerUpSpawnTimer = 0f;
            spawnPowerUp();
        }

        for (int i = powerUps.size - 1; i >= 0; i--) {
            PowerUp pu = powerUps.get(i);

            pu.sprite.translateY(-2f * delta);
            pu.lifetime -= delta;

            if (pu.sprite.getY() + pu.sprite.getHeight() < 0 || pu.lifetime <= 0) {
                powerUps.removeIndex(i);
                continue;
            }

            tmpRect.set(
                pu.sprite.getX() + pu.sprite.getWidth() * 0.25f,
                pu.sprite.getY() + pu.sprite.getHeight() * 0.25f,
                pu.sprite.getWidth() * 0.5f,
                pu.sprite.getHeight() * 0.5f
            );

            if (myRect.overlaps(tmpRect)) {
                applyPowerUp(pu.type);
                powerUps.removeIndex(i);
                dropSound.play(0.7f);
            }
        }

        if (damageBoostAmount > 0) {
            damageBoostTimer -= delta;
            if (damageBoostTimer <= 0) {
                damageBoostAmount = 0;
            }
        }

        if (hasMultiShot) {
            multiShotTimer -= delta;
            if (multiShotTimer <= 0) {
                hasMultiShot = false;
            }
        }
    }

    private void applyPowerUp(PowerUpType type) {
        switch (type) {
            case HEALTH:
                myHP = Math.min(myHP + 30, 100);
                break;

            case DAMAGE_BOOST:
                damageBoostAmount = 20;
                damageBoostTimer = damageBoostDuration;
                break;

            case MULTI_SHOT:
                hasMultiShot = true;
                multiShotTimer = multiShotDuration;
                break;
        }
    }

    private void startPhaseTransition() {
        isPhaseTransition = true;
        phaseTransitionAnimationDone = false; // Reset the animation flag

        myBullets.clear();
        enemyWeaponProjectiles.clear();
        phaseChangeSound.play(0.7f);

    }

    private void updatePhaseTransition(float delta) {
        // Only run this logic if the animation isn't marked as done yet
        if (!phaseTransitionAnimationDone) {
            // --- Animate the boss moving to the center ---
            phaseFlashTimer += delta;
            if (phaseFlashTimer >= 0.15f) {
                phaseFlashTimer = 0f;
                phaseFlashState = !phaseFlashState;
            }

            float worldW = game.viewport.getWorldWidth();
            float worldH = game.viewport.getWorldHeight();
            float targetX = worldW / 2f - bossSprite.getWidth() / 2f;
            float targetY = worldH / 2f;

            bossSprite.setX(MathUtils.lerp(bossSprite.getX(), targetX, 2.5f * delta));
            bossSprite.setY(MathUtils.lerp(bossSprite.getY(), targetY, 2.5f * delta));

            // --- Check if the animation is finished ---
            // Calculate the distance to the target position
            float distance = Vector2.dst(bossSprite.getX(), bossSprite.getY(), targetX, targetY);

            // If the boss is very close to the center, the animation is done
            if (distance < 0.1f) {
                phaseTransitionAnimationDone = true; // Mark animation as complete
                startDialogue(phase2Dialogue);     // NOW, start the dialogue
            }
        }
    }

    private void applyPhase2Changes() {
        bossSpeed = 4.5f;
        bossDMG = 5;

        enemyWeapon = WeaponType.fan2;

        bossSprite.setSize(1.3f, 1.3f);

        bossSprite.setColor(Color.RED);

        float worldW = game.viewport.getWorldWidth();
        float worldH = game.viewport.getWorldHeight();
        bossSprite.setPosition(worldW / 2f - 0.65f, worldH -0.5f);
    }

    private void updateBossMovement(float delta) {
        float worldW = game.viewport.getWorldWidth();
        float worldH = game.viewport.getWorldHeight();

        float patternDuration = (currentPhase == 1) ? 7f : 5f; // Shortened phase 2 duration for more variety

        bossPatternTimer += delta;
        if (bossPatternTimer >= patternDuration) {
            bossPatternTimer = 0f;

            // In Phase 2, the boss can now use all patterns
            BossPattern[] patterns = (currentPhase == 1)
                ? new BossPattern[]{BossPattern.HORIZONTAL, BossPattern.VERTICAL, BossPattern.FIGURE_EIGHT}
                : BossPattern.values();

            currentPattern = patterns[MathUtils.random(patterns.length - 1)];

            // Initialize pattern-specific variables here
            if (currentPattern == BossPattern.FIGURE_EIGHT) {
                circleAngle = 0f; // Re-use circleAngle for the pattern
                circleCenterX = worldW / 2f;
                circleCenterY = worldH - 2.5f;
            }
        }

        // --- NEW MATH-BASED MOVEMENT LOGIC ---
        float newX = bossSprite.getX();
        float newY = bossSprite.getY();
        float speedMultiplier = (currentPhase == 2) ? 1.3f : 1.0f;

        switch (currentPattern) {
            case HORIZONTAL: {
                // GOAL: Smooth easing from side to side.
                // MATH: Use a cosine wave to map time to position.
                float travelRange = worldW / 2f - bossSprite.getWidth();
                float centerX = worldW / 2f - bossSprite.getWidth() / 2f;
                float cycleTime = bossPatternTimer * 1.5f * speedMultiplier;

                newX = centerX + MathUtils.cos(cycleTime) * travelRange;
                break;
            }
            case VERTICAL: {
                // GOAL: Smooth "bobbing" up and down.
                // MATH: Use a sine wave around a central point.
                float hoverAmplitude = 1.0f;
                float centerY = worldH - 2.5f;
                float cycleTime = bossPatternTimer * 2f * speedMultiplier;

                newY = centerY + MathUtils.sin(cycleTime) * hoverAmplitude;
                break;
            }
            case FIGURE_EIGHT: {
                // GOAL: Create a dynamic figure-eight path.
                // MATH: Use sin(angle) for X and sin(angle * 2) for Y.
                circleAngle += delta * 1.8f * speedMultiplier;

                float xRadius = circleRadius * 1.2f;
                float yRadius = circleRadius * 0.5f;

                newX = circleCenterX + MathUtils.cos(circleAngle) * xRadius - bossSprite.getWidth() / 2f;
                newY = circleCenterY + MathUtils.sin(circleAngle * 2) * yRadius - bossSprite.getHeight() / 2f;
                break;
            }
            case ZIGZAG: {
                // This pattern is already decent, we'll just smooth its velocity changes.
                float smoothFactor = 8f * delta;
                float targetVelX = MathUtils.sin(bossPatternTimer * 2.5f) * bossSpeed * speedMultiplier;
                bossVelocity.x = MathUtils.lerp(bossVelocity.x, targetVelX, smoothFactor);

                // Add a slight vertical drift
                float targetVelY = -bossSpeed * 0.2f;
                bossVelocity.y = MathUtils.lerp(bossVelocity.y, targetVelY, smoothFactor);

                newX += bossVelocity.x * delta;
                newY += bossVelocity.y * delta;

                // Prevent it from drifting too low
                if (newY < worldH - 3.8f) {
                    newY = worldH - 3.8f;
                }
                break;
            }
            case CHASE: {
                // GOAL: Smoothly lag behind the player in 2D space.
                // MATH: Use lerp() with a small factor on both X and Y.
                float interpolationFactor = 1.5f * delta; // Lower value = more "lag"

                // Target the center of the player sprite
                float targetX = mySprite.getX() + mySprite.getWidth() / 2f - bossSprite.getWidth() / 2f;
                float targetY = worldH - 2.0f; // Chase at a fixed high altitude for fairness

                newX = MathUtils.lerp(bossSprite.getX(), targetX, interpolationFactor);
                newY = MathUtils.lerp(bossSprite.getY(), targetY, interpolationFactor);
                break;
            }
        }

        // Set the final position and clamp it to the screen bounds
        bossSprite.setPosition(newX, newY);

        float minX = 0.3f;
        float maxX = worldW - bossSprite.getWidth() - 0.3f;
        float minY = worldH - 3.8f;
        float maxY = worldH - 1.0f;
        bossSprite.setX(MathUtils.clamp(bossSprite.getX(), minX, maxX));
        bossSprite.setY(MathUtils.clamp(bossSprite.getY(), minY, maxY));
    }

    private void updateBossAttacks(float delta) {
        float attackDuration = (currentPhase == 1) ? 8f : 5f;

        attackPatternTimer += delta;
        if (attackPatternTimer >= attackDuration) {
            attackPatternTimer = 0f;
            spiralAngle = 0f;
            spreadShotIndex = 0;

            if (currentPhase == 1) {
                AttackPattern[] easyAttacks = {AttackPattern.SINGLE, AttackPattern.SPREAD};
                currentAttack = easyAttacks[MathUtils.random(easyAttacks.length - 1)];
                enemyWeapon = WeaponType.fan1;
            } else {
                AttackPattern[] attacks = AttackPattern.values();
                currentAttack = attacks[MathUtils.random(attacks.length - 1)];
                enemyWeapon = MathUtils.randomBoolean() ? WeaponType.fan1 : WeaponType.fan2;
            }
        }

        enemyWeaponTimer += delta;
        float fireRate = 1.0f;
        float phaseMultiplier = (currentPhase == 2) ? 0.65f : 1.0f;

        switch (currentAttack) {
            case SINGLE:
                fireRate = 0.2f * phaseMultiplier; // Fire faster to create a connected wave
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;

                    // Use an angle that increases over time to drive the sine wave
                    spiralAngle += 20f;

                    // Calculate the "wobble" using the sine of the angle.
                    // The result of sin() is always between -1 and 1. We multiply by an amplitude.
                    float horizontalWobble = MathUtils.sinDeg(spiralAngle) * 2.5f;

                    // Spawn the projectile with the calculated horizontal velocity
                    spawnEnemyProjectile(horizontalWobble, -3.0f); // Constant downward speed
                }
                break;

            case SPREAD:
                float fireDelay = 0.08f; // 80ms delay between each shot
                spreadShotTimer += delta;

                if (spreadShotTimer > fireDelay) {
                    spreadShotTimer = 0f;
                    int spreadCount = (currentPhase == 2) ? 9 : 7;
                    int halfSpread = spreadCount / 2;

                    // Fire one pair of bullets at a time, moving outwards
                    if (spreadShotIndex <= halfSpread) {
                        float angle = spreadShotIndex * 20f;
                        // Fire right side
                        spawnEnemyProjectile(MathUtils.sinDeg(angle) * 2.5f, -MathUtils.cosDeg(angle) * 2.5f);
                        // Fire left side (symmetrical)
                        if (spreadShotIndex != 0) {
                            spawnEnemyProjectile(MathUtils.sinDeg(-angle) * 2.5f, -MathUtils.cosDeg(-angle) * 2.5f);
                        }
                        spreadShotIndex++;
                    }
                }
                break;

            case SPIRAL:
                fireRate = 0.15f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    float angleStep = (currentPhase == 2) ? 22f : 30f;
                    spiralAngle += angleStep;

                    // The speed now "pulses" using a sine wave
                    float pulseSpeed = 2.2f + MathUtils.sinDeg(spiralAngle * 4) * 0.8f;

                    float vx = MathUtils.cosDeg(spiralAngle) * pulseSpeed;
                    float vy = MathUtils.sinDeg(spiralAngle) * pulseSpeed;
                    spawnEnemyProjectile(vx, vy);
                }
                break;

            case AIMED:
                fireRate = 1.4f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    float bulletSpeed = (currentPhase == 2) ? 4.5f : 4.0f;

                    // --- Predictive Aiming Logic ---
                    float distance = mySprite.getX() - bossSprite.getX();
                    float timeToTarget = Math.abs(distance) / bulletSpeed;

                    // Predict the player's future X position based on their current velocity
                    float predictedX = mySprite.getX() + playerVelocity.x * timeToTarget;

                    // Calculate the vector to the predicted position
                    float aimDx = predictedX - bossSprite.getX();
                    float aimDy = mySprite.getY() - bossSprite.getY();

                    // Fire the projectile
                    Vector2 projVelocity = new Vector2(aimDx, aimDy).nor().scl(bulletSpeed);
                    spawnEnemyProjectile(projVelocity.x, projVelocity.y);
                }
                break;

            case BARRAGE:
                fireRate = 0.15f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    float vx = MathUtils.random(-1.5f, 1.5f);
                    float vy = MathUtils.random(-2.5f, -1.2f);
                    spawnEnemyProjectile(vx, vy);
                }
                break;
        }
    }

    private void scrollBackground(float delta) {
        float worldH = game.viewport.getWorldHeight();
        float scroll = bgScrollSpeed * delta;

        totalScrollDistance += scroll;
        bgY1 -= scroll; bgY2 -= scroll;

        if (totalScrollDistance >= distancePerBackground) {
            totalScrollDistance = 0f;
            currentBgIndex = (currentBgIndex + 1) % backgroundTextures.size;
            nextBgIndex    = (currentBgIndex + 1) % backgroundTextures.size;
        }

        if (bgY1 + worldH <= 0) bgY1 = bgY2 + worldH;
        if (bgY2 + worldH <= 0) bgY2 = bgY1 + worldH;
    }

    private void spawnPlayerBullet() {
        if (hasMultiShot) {
            // Fire 3 shots at once
            for (int i = -1; i <= 1; i++) {
                Sprite b = new Sprite(bulletTexture);
                b.setSize(0.3f, 0.4f);
                b.setColor(damageBoostAmount > 0 ? Color.ORANGE : Color.CYAN);

                float offsetX = i * 0.25f;
                b.setPosition(
                    mySprite.getX() + mySprite.getWidth()/2f - b.getWidth()/2f + offsetX,
                    mySprite.getY() + mySprite.getHeight()
                );
                myBullets.add(b);
            }
        } else {
            // Fire a single shot
            Sprite b = new Sprite(bulletTexture);
            b.setSize(0.3f, 0.4f);
            b.setColor(damageBoostAmount > 0 ? Color.ORANGE : Color.CYAN);
            b.setPosition(
                mySprite.getX() + mySprite.getWidth()/2f - b.getWidth()/2f,
                mySprite.getY() + mySprite.getHeight()
            );
            myBullets.add(b);
        }
    }

    private void spawnEnemyProjectile(float vx, float vy) {
        Texture tex = (enemyWeapon == WeaponType.fan1) ? fan1Texture : fan2Texture;
        Sprite p = new Sprite(tex);
        p.setSize(0.5f, 0.5f);
        p.setPosition(
            bossSprite.getX() + bossSprite.getWidth()/2f - p.getWidth()/2f,
            bossSprite.getY()
        );

        enemyWeaponProjectiles.add(new EnemyProjectile(p, vx, vy));
    }

    private void draw(float delta) {
        ScreenUtils.clear(Color.BLACK);
        game.viewport.apply();
        game.batch.setProjectionMatrix(game.viewport.getCamera().combined);
        game.batch.begin();

        float w = game.viewport.getWorldWidth(), h = game.viewport.getWorldHeight();

        // Draw background
        Texture currentBg = backgroundTextures.get(currentBgIndex);
        Texture nextBg    = backgroundTextures.get(nextBgIndex);
        game.batch.draw(currentBg, 0, bgY1, w, h);
        game.batch.draw(nextBg,    0, bgY2, w, h);

        // Update animations
        heroStateTime += delta;
        bossStateTime += delta;
        TextureRegion heroFrame = heroAnimation.getKeyFrame(heroStateTime, true);
        TextureRegion bossFrame = bossAnimation.getKeyFrame(bossStateTime, true);

        game.batch.draw(heroFrame, mySprite.getX(), mySprite.getY(), mySprite.getWidth(), mySprite.getHeight());

        // Draw boss with phase transition effect
        if (isPhaseTransition && phaseFlashState) {
            bossSprite.setColor(Color.WHITE);
        } else if (currentPhase == 2) {
            bossSprite.setColor(Color.RED);
        } else {
            bossSprite.setColor(Color.WHITE);
        }
        game.batch.draw(bossFrame, bossSprite.getX(), bossSprite.getY(), bossSprite.getWidth(), bossSprite.getHeight());

        // ===== FIX 3: REMOVED UNNECESSARY NULL CHECKS =====
        // The Array variables are initialized in the constructor, so they will never be null.
        // These checks are not needed and have been removed for cleaner code.
        for (Sprite s : myBullets) {
            s.draw(game.batch);
        }
        for (EnemyProjectile ep : enemyWeaponProjectiles) {
            ep.sprite.draw(game.batch);
        }
        for (PowerUp pu : powerUps) {
            pu.sprite.draw(game.batch);
        }

        // UI
        game.font.setColor(Color.CYAN);
        game.font.draw(game.batch, backgroundNames[currentBgIndex], 0.2f, h - 0.2f);

        game.font.setColor(Color.WHITE);
        game.font.draw(game.batch, "HP: " + myHP + " | Boss: " + bossHP + "/" + bossMaxHP, 0.2f, h - 0.5f);

        game.font.setColor(Color.YELLOW);
        game.font.draw(game.batch, "Score: " + score, 0.2f, h - 0.8f);

        // Display Phase
        if (currentPhase == 1) {
            game.font.setColor(Color.GREEN);
            game.font.draw(game.batch, "Phase 1: Awakening", 0.2f, h - 1.1f);
        } else {
            game.font.setColor(Color.RED);
            game.font.draw(game.batch, "Phase 2: TRUE POWER!", 0.2f, h - 1.1f);
        }

        // Display Patterns (only when not in dialogue)
        if (!showingDialogue) {
            game.font.setColor(Color.ORANGE);
            game.font.draw(game.batch, "Move: " + currentPattern + " | Attack: " + currentAttack, 0.2f, h - 1.4f);
        }

        // Display Power-up status
        float powerUpY = h - 1.7f;
        if (damageBoostAmount > 0) {
            game.font.setColor(Color.ORANGE);
            game.font.draw(game.batch, "⚔ DMG BOOST! +" + damageBoostAmount + " (" + (int)damageBoostTimer + "s)", 0.2f, powerUpY);
            powerUpY -= 0.3f;
        }

        if (hasMultiShot) {
            game.font.setColor(Color.CYAN);
            game.font.draw(game.batch, "⚡ MULTI-SHOT! (" + (int)multiShotTimer + "s)", 0.2f, powerUpY);
        }

        // Display Dialogue
        if (showingVictoryDialogue) {
            // This block now handles the victory scene exclusively
            // Draw message box background
            game.batch.setColor(0, 0, 0, 0.8f);
            game.batch.draw(whitePixel, 0, 0.5f, w, 2.5f);
            game.batch.setColor(Color.WHITE);

            // Draw text
            game.font.setColor(Color.WHITE);
            game.font.draw(game.batch, currentDialogueText, 1.0f, 2.3f);

            // Draw the current speaker's portrait
            if (currentDialogueIndex < victorySpeakers.length) {
                Texture speaker = victorySpeakers[currentDialogueIndex];
                game.batch.draw(speaker, w - 3.0f, 0.5f, 2.5f, 2.5f);
            }

        } else if (showingDialogue) {

            // Dialogue box background
            game.batch.setColor(0, 0, 0, 0.7f);
            game.batch.draw(whitePixel, 0.5f, h / 2f - 1f, w - 1f, 1.2f);
            game.batch.setColor(Color.WHITE);

            // Dialogue text
            game.font.setColor(Color.WHITE);
            game.font.draw(game.batch, currentDialogueText, 0.7f, h / 2f - 0.3f);

            game.font.setColor(Color.GRAY);
            game.font.draw(game.batch, "[" + (currentDialogueIndex + 1) + "/" +
                    ((currentPhase == 1) ? phase1Dialogue.length : phase2Dialogue.length) + "]",
                w - 1.5f, h / 2f - 0.8f);
        }

        // Phase Transition Effect
        if (isPhaseTransition && !showingDialogue) {
            game.font.setColor(Color.RED);
            game.font.getData().setScale(0.025f);
            game.font.draw(game.batch, "PHASE 2!", w / 2f - 0.8f, h / 2f + 1.5f);
            game.font.getData().setScale(0.012f);
        }

        if (gameOver) {
            game.font.setColor(Color.RED);
            game.font.getData().setScale(0.02f);
            game.font.draw(game.batch, "GAME OVER", w/2f - 1.2f, h/2f);
            game.font.getData().setScale(0.012f);

            game.font.setColor(Color.WHITE);
            game.font.draw(game.batch, "Final Score: " + score, w/2f - 1f, h/2f - 0.5f);

            game.font.setColor(Color.GRAY);
            game.font.draw(game.batch, "Press SPACE/ENTER to continue", w/2f - 1.5f, h/2f - 1f);
        } else if (gameWon) {
            game.font.setColor(Color.GREEN);
            game.font.getData().setScale(0.02f);
            game.font.draw(game.batch, "VICTORY!", w/2f - 1f, h/2f);
            game.font.getData().setScale(0.012f);

            game.font.setColor(Color.YELLOW);
            game.font.draw(game.batch, "You defeated the boss!", w/2f - 1.5f, h/2f - 0.5f);
            game.font.draw(game.batch, "Final Score: " + score, w/2f - 1f, h/2f - 0.8f);

            game.font.setColor(Color.GRAY);
            game.font.draw(game.batch, "Press SPACE/ENTER to continue", w/2f - 1.5f, h/2f - 1.2f);
        }

        game.batch.end();
    }

    @Override public void resize(int w, int h) { game.viewport.update(w, h, true); }
    @Override public void hide() {}
    @Override public void pause() {}
    @Override public void resume() {}

    @Override
    public void dispose() {
        // BG
        for (Texture bg : backgroundTextures) bg.dispose();

        // Frames
        for (Texture t : heroFrameTextures) t.dispose();
        for (Texture t : bossFrameTextures) t.dispose();

        // Shared/Weapons
        if (bulletTexture != null) bulletTexture.dispose();
        if (fan1Texture   != null) fan1Texture.dispose();
        if (fan2Texture   != null) fan2Texture.dispose();
        if (whitePixel    != null) whitePixel.dispose();

        // Power-up items
        if (healthItemTexture != null) healthItemTexture.dispose();
        if (damageItemTexture != null) damageItemTexture.dispose();
        if (multiShotItemTexture != null) multiShotItemTexture.dispose();

        // Audio
        if (dropSound != null) dropSound.dispose();
        if (music     != null) music.dispose();
    }
}


