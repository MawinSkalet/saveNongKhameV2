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

    // ===== Audio =====
    Sound dropSound, shootSound, phaseChangeSound;
    Music music;

    // ===== Logical Sprites =====
    Sprite mySprite;
    Sprite bossSprite;

    // ===== Boss Movement & Attack Patterns =====
    enum BossPattern { HORIZONTAL, VERTICAL, CIRCLE, ZIGZAG, CHASE }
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

    @Override public void show() { music.play(); }

    @Override
    public void render(float delta) {
        if (showingDialogue) {
            updateDialogue(delta);
            draw(delta);
        } else if (!gameOver && !gameWon) {
            handleInput(delta);
            update(delta);
            draw(delta);
        } else {
            draw(delta);

            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) ||
                Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) ||
                Gdx.input.isKeyJustPressed(Input.Keys.SPACE) ||
                Gdx.input.justTouched()) {

                game.setScreen(new MainMenuScreen(game));
                dispose();
            }
        }
    }

    private void updateDialogue(float delta) {
        dialogueTimer += delta;

        if (dialogueTimer >= dialogueDisplayTime) {
            dialogueTimer = 0f;
            currentDialogueIndex++;

            String[] currentDialogue = (currentPhase == 1) ? phase1Dialogue : phase2Dialogue;

            if (currentDialogueIndex < currentDialogue.length) {
                currentDialogueText = currentDialogue[currentDialogueIndex];
            } else {
                showingDialogue = false;
                if (isPhaseTransition) {
                    isPhaseTransition = false;
                    currentPhase = 2;
                    applyPhase2Changes();
                }
            }
        }
    }

    private void handleInput(float delta) {
        float speed = 4f;
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D))
            mySprite.translateX(speed * delta);
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT)  || Gdx.input.isKeyPressed(Input.Keys.A))
            mySprite.translateX(-speed * delta);

        if (Gdx.input.isTouched()) {
            touchPos.set(Gdx.input.getX(), Gdx.input.getY());
            game.viewport.unproject(touchPos);
            mySprite.setCenterX(touchPos.x);
        }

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
        updatePowerUps(delta);

        if (!isPhaseTransition) {
            updateBossMovement(delta);
            updateBossAttacks(delta);
        } else {
            updatePhaseTransition(delta);
        }

        float worldW = game.viewport.getWorldWidth(), worldH = game.viewport.getWorldHeight();
        mySprite.setX(MathUtils.clamp(mySprite.getX(), 0, worldW - mySprite.getWidth()));

        float myHitboxReduce = 0.50f;
        float bossHitboxReduce = 0.40f;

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

        for (int i = myBullets.size - 1; i >= 0; i--) {
            Sprite b = myBullets.get(i);
            b.translateY(3.5f * delta);
            if (b.getY() > worldH) {
                myBullets.removeIndex(i);
                continue;
            }

            if (!isPhaseTransition) {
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

                    if (currentPhase == 1 && bossHP <= bossMaxHP / 2 && !isPhaseTransition) {
                        startPhaseTransition();
                    } else if (bossHP <= 0) {
                        bossHP = 0;
                        gameWon = true;
                    }
                }
            }
        }

        for (int i = enemyWeaponProjectiles.size - 1; i >= 0; i--) {
            EnemyProjectile ep = enemyWeaponProjectiles.get(i);
            Sprite p = ep.sprite;

            p.translate(ep.velocity.x * delta, ep.velocity.y * delta);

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
        itemSprite.setSize(0.35f, 0.35f);
        float randomX = MathUtils.random(0.5f, worldW - 0.85f);
        itemSprite.setPosition(randomX, worldH);

        PowerUp powerUp = new PowerUp(itemSprite, randomType);
        powerUps.add(powerUp);
    }

    private void updatePowerUps(float delta) {
        float worldH = game.viewport.getWorldHeight();

        if (!isPhaseTransition && !showingDialogue) {
            powerUpSpawnTimer += delta;
            if (powerUpSpawnTimer >= powerUpSpawnInterval) {
                powerUpSpawnTimer = 0f;
                spawnPowerUp();
            }
        }

        for (int i = powerUps.size - 1; i >= 0; i--) {
            PowerUp pu = powerUps.get(i);

            pu.sprite.translateY(-2f * delta);
            pu.lifetime -= delta;

            if (pu.sprite.getY() + pu.sprite.getHeight() < 0 || pu.lifetime <= 0) {
                powerUps.removeIndex(i);
                continue;
            }

            // Hitbox เล็กมาก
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

        myBullets.clear();
        enemyWeaponProjectiles.clear();

        phaseChangeSound.play(0.7f);

        startDialogue(phase2Dialogue);
    }

    private void updatePhaseTransition(float delta) {
        phaseFlashTimer += delta;

        if (phaseFlashTimer >= 0.15f) {
            phaseFlashTimer = 0f;
            phaseFlashState = !phaseFlashState;
        }

        float worldW = game.viewport.getWorldWidth();
        float worldH = game.viewport.getWorldHeight();
        float targetX = worldW / 2f - bossSprite.getWidth() / 2f;
        float targetY = worldH / 2f;

        bossSprite.setX(MathUtils.lerp(bossSprite.getX(), targetX, 2f * delta));
        bossSprite.setY(MathUtils.lerp(bossSprite.getY(), targetY, 2f * delta));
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

        float patternDuration = (currentPhase == 1) ? 7f : 4f;

        bossPatternTimer += delta;
        if (bossPatternTimer >= patternDuration) {
            bossPatternTimer = 0f;

            if (currentPhase == 1) {
                BossPattern[] easyPatterns = {BossPattern.HORIZONTAL, BossPattern.VERTICAL, BossPattern.CIRCLE};
                currentPattern = easyPatterns[MathUtils.random(easyPatterns.length - 1)];
            } else {
                BossPattern[] patterns = BossPattern.values();
                currentPattern = patterns[MathUtils.random(patterns.length - 1)];
            }

            if (currentPattern == BossPattern.CIRCLE) {
                circleAngle = 0f;
                circleCenterX = worldW / 2f;
                circleCenterY = worldH - 1f;
            }
        }

        // Smooth movement
        float smoothFactor = 6f * delta;
        float currentSpeed = bossSpeed * ((currentPhase == 2) ? 1.4f : 1.0f);

        switch (currentPattern) {
            case HORIZONTAL:
                if (bossSprite.getX() <= 0.5f) {
                    bossVelocity.x = currentSpeed;
                } else if (bossSprite.getX() >= worldW - bossSprite.getWidth() - 0.5f) {
                    bossVelocity.x = -currentSpeed;
                }
                bossSprite.translateX(bossVelocity.x * delta);
                break;

            case VERTICAL:
                if (bossSprite.getY() >= worldH - 1.0f) {
                    bossVelocity.y = -currentSpeed * 0.7f;
                } else if (bossSprite.getY() <= worldH - 3.5f) {
                    bossVelocity.y = currentSpeed * 0.7f;
                }
                bossSprite.translateY(bossVelocity.y * delta);
                break;

            case CIRCLE:
                circleAngle += delta * 1.5f * ((currentPhase == 2) ? 1.3f : 1.0f);
                float targetX = circleCenterX + MathUtils.cos(circleAngle) * circleRadius - bossSprite.getWidth() / 2f;
                float targetY = circleCenterY + MathUtils.sin(circleAngle) * 1.2f - bossSprite.getHeight() / 2f;

                float newX = MathUtils.lerp(bossSprite.getX(), targetX, smoothFactor);
                float newY = MathUtils.lerp(bossSprite.getY(), targetY, smoothFactor);
                bossSprite.setPosition(newX, newY);
                break;

            case ZIGZAG:
                float targetVelX = MathUtils.sin(bossPatternTimer * 2f) * currentSpeed;
                bossVelocity.x = MathUtils.lerp(bossVelocity.x, targetVelX, smoothFactor);
                bossVelocity.y = MathUtils.lerp(bossVelocity.y, -currentSpeed * 0.15f, smoothFactor);

                bossSprite.translate(bossVelocity.x * delta, bossVelocity.y * delta);

                if (bossSprite.getY() < worldH - 3.8f) {
                    bossSprite.setY(worldH - 1.5f);
                }
                break;

            case CHASE:
                float targetChaseX = mySprite.getX() + mySprite.getWidth() / 2f - bossSprite.getWidth() / 2f;
                float chaseSpeed = (currentPhase == 2) ? 0.7f : 0.5f;
                float newChaseX = MathUtils.lerp(bossSprite.getX(), targetChaseX, smoothFactor * chaseSpeed);
                bossSprite.setX(newChaseX);
                break;
        }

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
                fireRate = 1.5f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    spawnEnemyProjectile(0, -1.8f);
                }
                break;

            case SPREAD:
                fireRate = 2.2f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    int spreadCount = (currentPhase == 2) ? 7 : 5;
                    int halfSpread = spreadCount / 2;
                    for (int i = -halfSpread; i <= halfSpread; i++) {
                        float angle = i * 25f;
                        float vx = MathUtils.sinDeg(angle) * 2.0f;
                        float vy = -MathUtils.cosDeg(angle) * 1.8f;
                        spawnEnemyProjectile(vx, vy);
                    }
                }
                break;

            case SPIRAL:
                fireRate = 0.18f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    float angleStep = (currentPhase == 2) ? 25f : 30f;
                    spiralAngle += angleStep;
                    float vx = MathUtils.cosDeg(spiralAngle) * 1.5f;
                    float vy = MathUtils.sinDeg(spiralAngle) * 1.5f - 1.8f;
                    spawnEnemyProjectile(vx, vy);
                }
                break;

            case AIMED:
                fireRate = 1.2f * phaseMultiplier;
                if (enemyWeaponTimer > fireRate) {
                    enemyWeaponTimer = 0f;
                    float dx = mySprite.getX() - bossSprite.getX();
                    float dy = mySprite.getY() - bossSprite.getY();
                    float angle = MathUtils.atan2(dy, dx);
                    float speed = (currentPhase == 2) ? 2.5f : 2.2f;
                    float vx = MathUtils.cos(angle) * speed;
                    float vy = MathUtils.sin(angle) * speed;
                    spawnEnemyProjectile(vx, vy);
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
            // ยิง 3 นัดพร้อมกัน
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
            // ยิงปกติ 1 นัด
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

        // วาดฉากหลัง
        Texture currentBg = backgroundTextures.get(currentBgIndex);
        Texture nextBg    = backgroundTextures.get(nextBgIndex);
        game.batch.draw(currentBg, 0, bgY1, w, h);
        game.batch.draw(nextBg,    0, bgY2, w, h);

        // อัปเดตอนิเมชัน
        heroStateTime += delta;
        bossStateTime += delta;
        TextureRegion heroFrame = heroAnimation.getKeyFrame(heroStateTime, true);
        TextureRegion bossFrame = bossAnimation.getKeyFrame(bossStateTime, true);

        game.batch.draw(heroFrame, mySprite.getX(), mySprite.getY(), mySprite.getWidth(), mySprite.getHeight());

        // วาดบอสพร้อมเอฟเฟกต์ phase transition
        if (isPhaseTransition && phaseFlashState) {
            bossSprite.setColor(Color.WHITE);
        } else if (currentPhase == 2) {
            bossSprite.setColor(Color.RED);
        } else {
            bossSprite.setColor(Color.WHITE);
        }
        game.batch.draw(bossFrame, bossSprite.getX(), bossSprite.getY(), bossSprite.getWidth(), bossSprite.getHeight());

        // วาดกระสุน
        for (Sprite s : myBullets) s.draw(game.batch);
        for (EnemyProjectile ep : enemyWeaponProjectiles) ep.sprite.draw(game.batch);

        // วาดไอเท็ม Power-up
        for (PowerUp pu : powerUps) pu.sprite.draw(game.batch);

        // UI
        game.font.setColor(Color.CYAN);
        game.font.draw(game.batch, backgroundNames[currentBgIndex], 0.2f, h - 0.2f);

        game.font.setColor(Color.WHITE);
        game.font.draw(game.batch, "HP: " + myHP + " | Boss: " + bossHP + "/" + bossMaxHP, 0.2f, h - 0.5f);

        game.font.setColor(Color.YELLOW);
        game.font.draw(game.batch, "Score: " + score, 0.2f, h - 0.8f);

        // แสดง Phase
        if (currentPhase == 1) {
            game.font.setColor(Color.GREEN);
            game.font.draw(game.batch, "Phase 1: Awakening", 0.2f, h - 1.1f);
        } else {
            game.font.setColor(Color.RED);
            game.font.draw(game.batch, "Phase 2: TRUE POWER!", 0.2f, h - 1.1f);
        }

        // แสดง Pattern (เฉพาะตอนไม่มี dialogue)
        if (!showingDialogue) {
            game.font.setColor(Color.ORANGE);
            game.font.draw(game.batch, "Move: " + currentPattern + " | Attack: " + currentAttack, 0.2f, h - 1.4f);
        }

        // แสดงสถานะ Power-ups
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

        // แสดง Dialogue
        if (showingDialogue) {
            // พื้นหลังกล่องข้อความ
            game.batch.setColor(0, 0, 0, 0.7f);
            game.batch.draw(whitePixel, 0.5f, h / 2f - 1f, w - 1f, 1.2f);
            game.batch.setColor(Color.WHITE);

            // ข้อความ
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
