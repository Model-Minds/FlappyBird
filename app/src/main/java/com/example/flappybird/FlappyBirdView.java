package com.example.flappybird;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Random;

public class FlappyBirdView extends View implements Choreographer.FrameCallback {

    private final Paint paint;
    private final Paint textPaint;
    private final Paint cardPaint;
    private final Paint btnPaint;
    private Choreographer choreographer;
    private boolean isRunning = false;
    private long lastFrameTimeNanos = 0;

    private int screenWidth = 0;
    private int screenHeight = 0;

    // Game States
    private static final int STATE_MENU = 0;
    private static final int STATE_PLAYING = 1;
    private static final int STATE_GAMEOVER = 2;
    private static final int STATE_SHOP = 3;
    private static final int STATE_SETTINGS = 4;
    private int gameState = STATE_MENU;
    private int shopReturnState = STATE_MENU;
    private int settingsReturnState = STATE_MENU;
    private float shopScale = 1f;
    private float shopOffsetX;
    private float shopOffsetY;

    // Bitmaps
    private Bitmap bgBitmap, landBitmap, coinBitmap, shopButtonBitmap;
    private Bitmap christmasBgBitmap, christmasLandBitmap;
    private Bitmap settingsButtonBitmap, christmasSettingsButtonBitmap;
    private Bitmap soundButtonBitmap, muteButtonBitmap;
    private Bitmap christmasSoundButtonBitmap, christmasMuteButtonBitmap;
    private Bitmap settingsTitleBitmap, soundOnTextBitmap, soundOffTextBitmap;
    private Bitmap christmasTextBitmap, christmasToggleOffBitmap, christmasToggleOnBitmap, crossBitmap;
    private final Bitmap[] coinAnimationBitmaps = new Bitmap[4];
    private int coinAnimationFrame;
    private float coinAnimationTimer;
    private static final float COIN_FRAME_DURATION = 0.12f;
    private Bitmap shopCardBitmap;
    private Bitmap birdSkinTitleBitmap, pipeColorTitleBitmap, backToGameBitmap;
    private final Bitmap[][] birdSkinBitmaps = new Bitmap[7][3];
    private final Bitmap[] pipeSkinBitmaps = new Bitmap[5];
    private final Bitmap[] christmasPipeSkinBitmaps = new Bitmap[5];
    private final Bitmap[] birdSkinLabelBitmaps = new Bitmap[7];
    private final Bitmap[] pipeSkinLabelBitmaps = new Bitmap[5];
    private Bitmap equippedTextBitmap, ownedTextBitmap;
    private final Paint pixelPaint = new Paint();
    private final Paint coinParticlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shopDividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private Bitmap getReadyBitmap, tutorialBitmap, gameOverBitmap, scoreBoardBitmap, playAgainBitmap;
    private final Bitmap[] numberBitmaps = new Bitmap[10];

    // Sound
    private SoundPool soundPool;
    private int soundWing, soundPoint, soundHit, soundDie;
    private boolean soundEnabled = true;
    private boolean christmasThemeEnabled;

    // Bird variables
    private float birdX, birdY;
    private float birdVelocity = 0;
    private final float gravity = 1300f;
    private final float jumpStrength = -520f;
    private int birdFrame = 0;
    private float animTimer = 0;

    // Bird dimensions
    private float birdHalfWidth = 54f;
    private final float birdHalfHeight = 38f;
    private final Rect birdRectDst = new Rect();

    // Ground variables
    private float groundX = 0;
    private int effectiveGroundHeight = 120;
    private static final float INITIAL_GAME_SPEED = 170f;
    private static final float MAX_GAME_SPEED = 260f;
    private static final float GAME_SPEED_ACCELERATION = 3f;
    private static final float PIPE_SPAWN_INTERVAL = 3.6f;
    private static final float PIPE_SPAWN_DISTANCE = INITIAL_GAME_SPEED * PIPE_SPAWN_INTERVAL;
    private float gameSpeed = INITIAL_GAME_SPEED;

    // Pipes & Collectible Coins
    private static class Pipe {
        float x;
        float topHeight;
        boolean hasCoin = true;
        boolean coinCollected = false;
        float coinY;
    }
    private static class CoinParticle {
        float x;
        float y;
        float velocityX;
        float velocityY;
        float size;
        float lifetime;
        float maxLifetime;
        int color;
    }
    private final ArrayList<Pipe> pipes;
    private final ArrayList<CoinParticle> coinParticles = new ArrayList<>();
    private final Random random;
    private float pipeSpawnTimer = 0;
    private final int pipeGap = 310;
    private int pipeWidth = 160;
    private float lastPipeTopHeight = -1;

    // Score & Coins
    private int score = 0;
    private int coinsCollectedThisGame = 0;
    private int highScore;
    private int totalCoins = 0;
    private final SharedPreferences sharedPreferences;

    // Skins & Shop
    private int selectedBirdSkin = 0;
    private int selectedPipeSkin = 0;
    private int shopTab;
    private boolean shopTouchActive;
    private String shopMessage = "";
    private long shopMessageUntilMillis;
    private final boolean[] unlockedBirdSkins = new boolean[7];
    private final boolean[] unlockedPipeSkins = new boolean[5];

    private static final String[] BIRD_SKIN_NAMES = {"Yellow", "Red", "Blue", "Green", "Pink", "Black", "Chicken"};
    private static final int[] BIRD_SHOP_ORDER = {0, 1, 2, 3, 4, 5, 6};
    private static final String[] PIPE_SKIN_NAMES = {"Green", "Red", "Blue", "White", "Black"};
    private static final int[] BIRD_SKIN_COSTS = {0, 10, 20, 30, 40, 50, 0};
    private static final int[] PIPE_SKIN_COSTS = {0, 15, 25, 35, 45};

    // Pre-allocated Rects
    private final Rect rectSrc = new Rect();
    private final Rect rectDst = new Rect();
    private final RectF rectF = new RectF();

    // Touch hitboxes for Shop
    private final RectF[] boxBirdSkins = createHitboxes(7);
    private final RectF[] boxPipeSkins = createHitboxes(5);
    private final RectF boxBirdTab = new RectF();
    private final RectF boxPipeTab = new RectF();
    private final RectF boxShopCloseBtn = new RectF();
    private final RectF boxOpenSettingsBtn = new RectF();
    private final RectF boxSettingsSoundBtn = new RectF();
    private final RectF boxSettingsChristmasBtn = new RectF();
    private final RectF boxSettingsCloseBtn = new RectF();
    private final RectF boxPlayAgainBtn = new RectF();
    private final RectF boxShopOpenMenuBtn = new RectF();
    private final RectF boxShopOpenGameOverBtn = new RectF();
    private boolean settingsTouchActive;

    public FlappyBirdView(Context context) {
        super(context);

        paint = new Paint();
        paint.setAntiAlias(true);
        paint.setFilterBitmap(true);
        pixelPaint.setFilterBitmap(false);

        textPaint = new Paint();
        textPaint.setAntiAlias(true);
        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(90);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setTextAlign(Paint.Align.CENTER);

        cardPaint = new Paint();
        cardPaint.setAntiAlias(true);
        cardPaint.setColor(Color.rgb(222, 216, 149));

        btnPaint = new Paint();
        btnPaint.setAntiAlias(true);
        btnPaint.setColor(Color.rgb(224, 116, 44));

        random = new Random();
        pipes = new ArrayList<>();

        sharedPreferences = context.getSharedPreferences("FlappyBirdPrefs", Context.MODE_PRIVATE);
        highScore = sharedPreferences.getInt("highScore", 0);
        totalCoins = sharedPreferences.getInt("totalCoins", 0);
        soundEnabled = sharedPreferences.getBoolean("soundEnabled", true);
        christmasThemeEnabled = sharedPreferences.getBoolean("christmasThemeEnabled", false);

        selectedBirdSkin = sharedPreferences.getInt("selectedBirdSkin", 0);
        selectedPipeSkin = sharedPreferences.getInt("selectedPipeSkin", 0);

        unlockedBirdSkins[0] = true;
        unlockedBirdSkins[1] = sharedPreferences.getBoolean("unlockRedBird", false);
        unlockedBirdSkins[2] = sharedPreferences.getBoolean("unlockBlueBird", false);
        unlockedBirdSkins[3] = sharedPreferences.getBoolean("unlockGreenBird", false);
        unlockedBirdSkins[4] = sharedPreferences.getBoolean("unlockPinkBird", false);
        unlockedBirdSkins[5] = sharedPreferences.getBoolean("unlockBlackBird", false);
        unlockedBirdSkins[6] = true;
        unlockedPipeSkins[0] = true;
        unlockedPipeSkins[1] = sharedPreferences.getBoolean("unlockRedPipe", false);
        unlockedPipeSkins[2] = sharedPreferences.getBoolean("unlockBluePipe", false);
        unlockedPipeSkins[3] = sharedPreferences.getBoolean("unlockWhitePipe", false);
        unlockedPipeSkins[4] = sharedPreferences.getBoolean("unlockBlackPipe", false);

        initSounds(context);
        loadAssets(context);
        updateBirdDimensions();
    }

    private void initSounds(Context context) {
        AudioAttributes audioAttributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(5)
                .setAudioAttributes(audioAttributes)
                .build();

        try {
            AssetManager assetManager = context.getAssets();
            soundWing = soundPool.load(assetManager.openFd("audio/sfx_wing.wav"), 1);
            soundPoint = soundPool.load(assetManager.openFd("audio/sfx_point.wav"), 1);
            soundHit = soundPool.load(assetManager.openFd("audio/sfx_hit.wav"), 1);
            soundDie = soundPool.load(assetManager.openFd("audio/sfx_die.wav"), 1);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadAssets(Context context) {
        try {
            AssetManager am = context.getAssets();
            bgBitmap = loadBitmap(am, "img/bg.png");
            landBitmap = loadBitmap(am, "img/land_0.png");
            christmasBgBitmap = loadBitmap(am, "img/christmas_bg.png");
            christmasLandBitmap = loadBitmap(am, "img/christmas_land.png");
            coinBitmap = loadBitmap(am, "img/coin.png");
            coinAnimationBitmaps[0] = coinBitmap;
            for (int frame = 1; frame < coinAnimationBitmaps.length; frame++) {
                coinAnimationBitmaps[frame] = loadBitmap(am, "img/coin_" + frame + ".png");
            }
            shopButtonBitmap = loadTrimmedBitmap(am, "img/shopButton.png");
            settingsButtonBitmap = loadBitmap(am, "img/settings.png");
            christmasSettingsButtonBitmap = loadBitmap(am, "img/christmas-settings.png");
            soundButtonBitmap = loadTrimmedBitmap(am, "img/sound.png");
            muteButtonBitmap = loadTrimmedBitmap(am, "img/mute.png");
            christmasSoundButtonBitmap = loadTrimmedBitmap(am, "img/christmas-sound.png");
            christmasMuteButtonBitmap = loadTrimmedBitmap(am, "img/christmas-mute.png");
            settingsTitleBitmap = loadTrimmedBitmap(am, "img/settings_text.png");
            soundOnTextBitmap = loadTrimmedBitmap(am, "img/sound-on_text.png");
            soundOffTextBitmap = loadTrimmedBitmap(am, "img/mute_text.png");
            christmasTextBitmap = loadTrimmedBitmap(am, "img/christmas_text.png");
            christmasToggleOffBitmap = loadBitmap(am, "img/toggle-off.png");
            christmasToggleOnBitmap = loadBitmap(am, "img/christmas-toggle-on.png");
            crossBitmap = loadBitmap(am, "img/cross.png");
            shopCardBitmap = loadTrimmedBitmap(am, "img/bird_and_pipe_shop.png");
            birdSkinTitleBitmap = loadTrimmedBitmap(am, "img/bird_skin.png");
            pipeColorTitleBitmap = loadTrimmedBitmap(am, "img/pipe_color.png");
            backToGameBitmap = loadBitmap(am, "img/back_to_game.png");
            birdSkinLabelBitmaps[0] = loadTrimmedBitmap(am, "img/yellow_text.png");
            birdSkinLabelBitmaps[1] = loadTrimmedBitmap(am, "img/red_text.png");
            birdSkinLabelBitmaps[2] = loadTrimmedBitmap(am, "img/blue_text.png");
            birdSkinLabelBitmaps[3] = loadTrimmedBitmap(am, "img/green_text.png");
            birdSkinLabelBitmaps[4] = loadTrimmedBitmap(am, "img/pink_text.png");
            birdSkinLabelBitmaps[5] = loadTrimmedBitmap(am, "img/black_text.png");
            birdSkinLabelBitmaps[6] = loadTrimmedBitmap(am, "img/chicken_text.png");
            pipeSkinLabelBitmaps[0] = loadTrimmedBitmap(am, "img/green_text.png");
            pipeSkinLabelBitmaps[1] = loadTrimmedBitmap(am, "img/red_text.png");
            pipeSkinLabelBitmaps[2] = loadTrimmedBitmap(am, "img/blue_text.png");
            pipeSkinLabelBitmaps[3] = loadTrimmedBitmap(am, "img/white_textures.png");
            pipeSkinLabelBitmaps[4] = loadTrimmedBitmap(am, "img/black_text.png");
            equippedTextBitmap = loadTrimmedBitmap(am, "img/equipped_text.png");
            ownedTextBitmap = loadTrimmedBitmap(am, "img/owned_text.png");

            String[] birdPrefixes = {"bird_yellow_", "bird_red_", "bird_blue_", "bird_green_", "bird_pink_", "bird_black_", "bird_"};
            for (int skin = 0; skin < birdPrefixes.length; skin++) {
                for (int frame = 0; frame < 3; frame++) {
                    birdSkinBitmaps[skin][frame] = loadTrimmedBitmap(am, "img/" + birdPrefixes[skin] + frame + ".png");
                }
            }

            String[] pipeFiles = {"pipe_green.png", "pipe_red.png", "pipe_blue.png", "pipe_white.png", "pipe_black.png"};
            for (int skin = 0; skin < pipeFiles.length; skin++) {
                pipeSkinBitmaps[skin] = loadBitmap(am, "img/" + pipeFiles[skin]);
            }
            String[] christmasPipeFiles = {
                    "christmas_pipe_green.png", "christmas_pipe_red.png", "christmas_pipe_blue.png",
                    "christmas_pipe_white.png", "christmas_pipe_black.png"
            };
            for (int skin = 0; skin < christmasPipeFiles.length; skin++) {
                christmasPipeSkinBitmaps[skin] = loadBitmap(am, "img/" + christmasPipeFiles[skin]);
            }

            getReadyBitmap = loadBitmap(am, "img/getReady.png");
            tutorialBitmap = loadBitmap(am, "img/tutorial.png");
            gameOverBitmap = loadBitmap(am, "img/gameOver.png");
            scoreBoardBitmap = loadBitmap(am, "img/scoreBoard.png");
            playAgainBitmap = loadBitmap(am, "img/playAgain.png");

            for (int i = 0; i < 10; i++) {
                numberBitmaps[i] = loadBitmap(am, "img/" + i + "_big.png");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Bitmap loadBitmap(AssetManager am, String filename) {
        try (InputStream is = am.open(filename)) {
            return BitmapFactory.decodeStream(is);
        } catch (Exception e) {
            return null;
        }
    }

    private Bitmap loadTrimmedBitmap(AssetManager am, String filename) {
        Bitmap bitmap = loadBitmap(am, filename);
        if (bitmap == null) return null;

        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        int left = width;
        int top = height;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if ((pixels[y * width + x] >>> 24) >= 128) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }

        if (right < left || (left == 0 && top == 0 && right == width - 1 && bottom == height - 1)) {
            return bitmap;
        }
        Bitmap trimmedBitmap = Bitmap.createBitmap(bitmap, left, top, right - left + 1, bottom - top + 1);
        bitmap.recycle();
        return trimmedBitmap;
    }

    private static RectF[] createHitboxes(int count) {
        RectF[] hitboxes = new RectF[count];
        for (int i = 0; i < count; i++) {
            hitboxes[i] = new RectF();
        }
        return hitboxes;
    }

    private Bitmap[] getActiveBirdBitmaps() {
        int skin = selectedBirdSkin >= 0 && selectedBirdSkin < birdSkinBitmaps.length ? selectedBirdSkin : 0;
        return birdSkinBitmaps[skin][0] != null ? birdSkinBitmaps[skin] : birdSkinBitmaps[0];
    }

    private void updateBirdDimensions() {
        Bitmap[] activeBird = getActiveBirdBitmaps();
        Bitmap referenceFrame = activeBird[0] != null ? activeBird[0] : activeBird[1];
        if (referenceFrame == null) return;
        birdHalfWidth = birdHalfHeight * referenceFrame.getWidth() / referenceFrame.getHeight();
    }

    private Bitmap getActivePipeBitmap() {
        int skin = selectedPipeSkin >= 0 && selectedPipeSkin < pipeSkinBitmaps.length ? selectedPipeSkin : 0;
        if (christmasThemeEnabled && christmasPipeSkinBitmaps[skin] != null) {
            return christmasPipeSkinBitmaps[skin];
        }
        return pipeSkinBitmaps[skin] != null ? pipeSkinBitmaps[skin] : pipeSkinBitmaps[0];
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        isRunning = true;
        lastFrameTimeNanos = 0;
        choreographer = Choreographer.getInstance();
        choreographer.postFrameCallback(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        isRunning = false;
        if (choreographer != null) {
            choreographer.removeFrameCallback(this);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        screenWidth = w;
        screenHeight = h;
        effectiveGroundHeight = Math.max(120, (int) (screenHeight * 0.16f));
        pipeWidth = Math.max(160, (int) (screenWidth * 0.18f));
        resetGame();
    }

    private void resetGame() {
        birdX = screenWidth * 0.3f;
        birdY = screenHeight * 0.45f;
        birdVelocity = 0;
        pipes.clear();
        coinParticles.clear();
        score = 0;
        coinsCollectedThisGame = 0;
        pipeSpawnTimer = 0;
        groundX = 0;
        gameSpeed = INITIAL_GAME_SPEED;
        lastPipeTopHeight = -1;
    }

    @Override
    public void doFrame(long frameTimeNanos) {
        if (!isRunning) return;

        try {
            if (lastFrameTimeNanos != 0) {
                float dt = (frameTimeNanos - lastFrameTimeNanos) / 1_000_000_000f;
                if (dt > 0.05f) dt = 0.05f;
                if (screenWidth > 0 && screenHeight > 0) {
                    update(dt);
                    invalidate();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            lastFrameTimeNanos = frameTimeNanos;
            if (isRunning && choreographer != null) {
                choreographer.postFrameCallback(this);
            }
        }
    }

    private void update(float dt) {
        float groundTop = screenHeight - effectiveGroundHeight;
        updateCoinParticles(dt);
        coinAnimationTimer += dt;
        while (coinAnimationTimer >= COIN_FRAME_DURATION) {
            coinAnimationTimer -= COIN_FRAME_DURATION;
            coinAnimationFrame = (coinAnimationFrame + 1) % coinAnimationBitmaps.length;
        }

        if (gameState == STATE_PLAYING) {
            gameSpeed = Math.min(MAX_GAME_SPEED, gameSpeed + GAME_SPEED_ACCELERATION * dt);

            // Bird physics
            birdVelocity += gravity * dt;
            birdY += birdVelocity * dt;

            // Ground movement
            groundX -= gameSpeed * dt;
            if (groundX <= -screenWidth) {
                groundX = 0;
            }

            // Bird animation
            animTimer += dt;
            if (animTimer > 0.1f) {
                birdFrame = (birdFrame + 1) % 3;
                animTimer = 0;
            }

            // Pipe spawn timer
            pipeSpawnTimer += dt;
            if (pipeSpawnTimer >= PIPE_SPAWN_DISTANCE / gameSpeed) {
                pipeSpawnTimer = 0;
                Pipe pipe = new Pipe();
                pipe.x = screenWidth;
                int minHeight = 140;
                int maxHeight = (int) (groundTop - pipeGap - 140);
                if (maxHeight < minHeight) maxHeight = minHeight + 50;

                float targetTopHeight;
                if (lastPipeTopHeight <= 0) {
                    targetTopHeight = minHeight + random.nextInt(Math.max(1, maxHeight - minHeight));
                } else {
                    float maxDelta = 140f;
                    float minTarget = Math.max(minHeight, lastPipeTopHeight - maxDelta);
                    float maxTarget = Math.min(maxHeight, lastPipeTopHeight + maxDelta);
                    if (maxTarget <= minTarget) maxTarget = minTarget + 20;
                    targetTopHeight = minTarget + random.nextFloat() * (maxTarget - minTarget);
                }
                lastPipeTopHeight = targetTopHeight;
                pipe.topHeight = targetTopHeight;
                pipe.coinY = pipe.topHeight + (pipeGap / 2f);
                pipe.hasCoin = true;
                pipe.coinCollected = false;
                pipes.add(pipe);
            }

            // Move pipes & collision
            Iterator<Pipe> iterator = pipes.iterator();
            while (iterator.hasNext()) {
                Pipe pipe = iterator.next();
                pipe.x -= gameSpeed * dt;

                // Collect bigger floating coin
                if (pipe.hasCoin && !pipe.coinCollected) {
                    float coinX = pipe.x + pipeWidth / 2f;
                    float distSq = (birdX - coinX) * (birdX - coinX) + (birdY - pipe.coinY) * (birdY - pipe.coinY);
                    if (distSq <= 60f * 60f) {
                        pipe.coinCollected = true;
                        totalCoins++;
                        coinsCollectedThisGame++;
                        score++;
                        spawnCoinParticles(coinX, pipe.coinY);
                        playSound(soundPoint);
                        saveProgress();
                    }
                }

                // Remove offscreen pipes
                if (pipe.x + pipeWidth < 0) {
                    iterator.remove();
                }

                // Collision detection
                float bLeft = birdX - birdHalfWidth + 10f;
                float bRight = birdX + birdHalfWidth - 10f;
                float bTop = birdY - birdHalfHeight + 8f;
                float bBottom = birdY + birdHalfHeight - 8f;

                // Ceiling collision
                if (bTop <= 0) {
                    birdY = birdHalfHeight;
                    birdVelocity = 0;
                }

                // Solid Pipe collision
                float pLeft = pipe.x;
                float pRight = pipe.x + pipeWidth;
                float topPipeBottom = pipe.topHeight;
                float bottomPipeTop = pipe.topHeight + pipeGap;

                if (bRight > pLeft && bLeft < pRight) {
                    // Hitting top pipe
                    if (bTop < topPipeBottom) {
                        playSound(soundHit);
                        gameState = STATE_GAMEOVER;
                        if (birdX < pLeft) {
                            birdX = pLeft - birdHalfWidth;
                        }
                    }
                    // Hitting bottom pipe
                    else if (bBottom > bottomPipeTop) {
                        playSound(soundHit);
                        gameState = STATE_GAMEOVER;
                        if (bTop < bottomPipeTop) {
                            birdY = bottomPipeTop - birdHalfHeight;
                            birdVelocity = 0;
                        } else if (birdX < pLeft) {
                            birdX = pLeft - birdHalfWidth;
                        }
                    }
                }
            }

            // Ground collision check
            if (birdY + birdHalfHeight >= groundTop) {
                birdY = groundTop - birdHalfHeight;
                birdVelocity = 0;
                playSound(soundHit);
                gameState = STATE_GAMEOVER;
            }

        } else if (gameState == STATE_GAMEOVER) {
            float landSurfaceTop = groundTop;
            for (Pipe pipe : pipes) {
                float pLeft = pipe.x - birdHalfWidth;
                float pRight = pipe.x + pipeWidth + birdHalfWidth;
                if (birdX >= pLeft && birdX <= pRight) {
                    float bottomPipeTop = pipe.topHeight + pipeGap;
                    if (bottomPipeTop < landSurfaceTop && birdY + birdHalfHeight <= bottomPipeTop + 20f) {
                        landSurfaceTop = bottomPipeTop;
                    }
                }
            }

            if (birdY + birdHalfHeight < landSurfaceTop) {
                birdVelocity += gravity * dt;
                birdY += birdVelocity * dt;
                if (birdY + birdHalfHeight >= landSurfaceTop) {
                    birdY = landSurfaceTop - birdHalfHeight;
                    birdVelocity = 0;
                }
            } else {
                birdY = landSurfaceTop - birdHalfHeight;
                birdVelocity = 0;
            }
        }
    }

    private void saveProgress() {
        try {
            if (score > highScore) highScore = score;
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putInt("highScore", highScore);
            editor.putInt("totalCoins", totalCoins);
            editor.putInt("selectedBirdSkin", selectedBirdSkin);
            editor.putInt("selectedPipeSkin", selectedPipeSkin);
            editor.putBoolean("soundEnabled", soundEnabled);
            editor.putBoolean("christmasThemeEnabled", christmasThemeEnabled);
            editor.putBoolean("unlockRedBird", unlockedBirdSkins[1]);
            editor.putBoolean("unlockBlueBird", unlockedBirdSkins[2]);
            editor.putBoolean("unlockGreenBird", unlockedBirdSkins[3]);
            editor.putBoolean("unlockPinkBird", unlockedBirdSkins[4]);
            editor.putBoolean("unlockBlackBird", unlockedBirdSkins[5]);
            editor.putBoolean("unlockRedPipe", unlockedPipeSkins[1]);
            editor.putBoolean("unlockBluePipe", unlockedPipeSkins[2]);
            editor.putBoolean("unlockWhitePipe", unlockedPipeSkins[3]);
            editor.putBoolean("unlockBlackPipe", unlockedPipeSkins[4]);
            editor.apply();
        } catch (Exception ignored) {}
    }

    private void playSound(int soundId) {
        if (soundEnabled && soundPool != null && soundId != 0) {
            try {
                soundPool.play(soundId, 1, 1, 0, 0, 1);
            } catch (Exception ignored) {}
        }
    }

    private void spawnCoinParticles(float x, float y) {
        int[] colors = {
                Color.rgb(255, 224, 80),
                Color.rgb(255, 190, 45),
                Color.rgb(255, 248, 180)
        };
        int particleCount = 10;
        for (int i = 0; i < particleCount; i++) {
            double angle = (Math.PI * 2 * i / particleCount) + random.nextFloat() * 0.25f;
            float speed = 75f + random.nextFloat() * 90f;
            CoinParticle particle = new CoinParticle();
            particle.x = x;
            particle.y = y;
            particle.velocityX = (float) Math.cos(angle) * speed;
            particle.velocityY = (float) Math.sin(angle) * speed;
            particle.size = 5f + random.nextFloat() * 5f;
            particle.lifetime = 0.42f;
            particle.maxLifetime = particle.lifetime;
            particle.color = colors[random.nextInt(colors.length)];
            coinParticles.add(particle);
        }
    }

    private void updateCoinParticles(float dt) {
        Iterator<CoinParticle> iterator = coinParticles.iterator();
        while (iterator.hasNext()) {
            CoinParticle particle = iterator.next();
            particle.x += particle.velocityX * dt;
            particle.y += particle.velocityY * dt;
            particle.velocityY += 260f * dt;
            particle.lifetime -= dt;
            if (particle.lifetime <= 0) {
                iterator.remove();
            }
        }
    }

    private void drawCoinParticles(Canvas canvas) {
        for (CoinParticle particle : coinParticles) {
            int alpha = (int) (255 * particle.lifetime / particle.maxLifetime);
            coinParticlePaint.setColor(particle.color);
            coinParticlePaint.setAlpha(alpha);
            float halfSize = particle.size / 2f;
            canvas.drawRect(particle.x - halfSize, particle.y - halfSize,
                    particle.x + halfSize, particle.y + halfSize, coinParticlePaint);
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float groundTop = screenHeight - effectiveGroundHeight;

        // Background
        Bitmap currentBackground = christmasThemeEnabled && christmasBgBitmap != null
                ? christmasBgBitmap : bgBitmap;
        if (currentBackground != null) {
            rectDst.set(0, 0, screenWidth, screenHeight);
            canvas.drawBitmap(currentBackground, null, rectDst, paint);
        } else {
            canvas.drawColor(Color.rgb(113, 197, 207));
        }

        // Active pipe texture
        Bitmap activePipe = getActivePipeBitmap();

        // Pipes & Collectible Coins (Bigger 80x80 coins)
        for (Pipe pipe : pipes) {
            if (activePipe != null) {
                drawPipeTexture(canvas, activePipe, pipe.x, 0, pipeWidth, pipe.topHeight, true);
                float bottomPipeTop = pipe.topHeight + pipeGap;
                drawPipeTexture(canvas, activePipe, pipe.x, bottomPipeTop, pipeWidth, groundTop - bottomPipeTop, false);
            } else {
                paint.setColor(Color.GREEN);
                canvas.drawRect(pipe.x, 0, pipe.x + pipeWidth, pipe.topHeight, paint);
                canvas.drawRect(pipe.x, pipe.topHeight + pipeGap, pipe.x + pipeWidth, groundTop, paint);
            }

            // Draw bigger floating coin inside pipe gap (80x80)
            Bitmap coinFrame = getCurrentCoinBitmap();
            if (pipe.hasCoin && !pipe.coinCollected && coinFrame != null) {
                int coinSize = 80;
                int coinX = (int) (pipe.x + pipeWidth / 2f);
                int coinY = (int) pipe.coinY;
                rectDst.set(coinX - coinSize / 2, coinY - coinSize / 2, coinX + coinSize / 2, coinY + coinSize / 2);
                canvas.drawBitmap(coinFrame, null, rectDst, paint);
            }
        }

        drawCoinParticles(canvas);

        // Ground
        Bitmap currentLand = christmasThemeEnabled && christmasLandBitmap != null
                ? christmasLandBitmap : landBitmap;
        if (currentLand != null) {
            rectDst.set((int) groundX, (int) groundTop, (int) groundX + screenWidth, screenHeight);
            canvas.drawBitmap(currentLand, null, rectDst, paint);
            rectDst.set((int) groundX + screenWidth, (int) groundTop, (int) groundX + (screenWidth * 2), screenHeight);
            canvas.drawBitmap(currentLand, null, rectDst, paint);
        } else {
            paint.setColor(Color.rgb(222, 216, 149));
            canvas.drawRect(0, groundTop, screenWidth, screenHeight, paint);
        }

        // Active bird textures
        Bitmap[] activeBird = getActiveBirdBitmaps();
        Bitmap currentBird = activeBird[birdFrame] != null ? activeBird[birdFrame] : activeBird[0];
        if (currentBird != null) {
            float renderHalfWidth = birdHalfHeight * currentBird.getWidth() / currentBird.getHeight();
            birdRectDst.set((int) -renderHalfWidth, (int) -birdHalfHeight, (int) renderHalfWidth, (int) birdHalfHeight);
            canvas.save();
            canvas.translate(birdX, birdY);
            float rotation = Math.min(Math.max(-20, birdVelocity * 0.05f), 90);
            canvas.rotate(rotation);
            canvas.drawBitmap(currentBird, null, birdRectDst, paint);
            canvas.restore();
        } else {
            paint.setColor(Color.YELLOW);
            canvas.drawCircle(birdX, birdY, birdHalfHeight, paint);
        }

        // Always display total coins at top-left using digit bitmaps
        drawCoinDisplay(canvas, 40, 60);

        // UI Overlays & Score
        if (gameState == STATE_MENU) {
            if (getReadyBitmap != null) {
                int w = (int) (screenWidth * 0.7f);
                int h = (int) (w * 0.27f);
                rectDst.set(screenWidth / 2 - w / 2, screenHeight / 4, screenWidth / 2 + w / 2, screenHeight / 4 + h);
                canvas.drawBitmap(getReadyBitmap, null, rectDst, paint);
            }

            if (tutorialBitmap != null) {
                int w = (int) (screenWidth * 0.5f);
                int h = w;
                rectDst.set(screenWidth / 2 - w / 2, screenHeight / 2 - 30, screenWidth / 2 + w / 2, screenHeight / 2 - 30 + h);
                canvas.drawBitmap(tutorialBitmap, null, rectDst, paint);
            }

            // Image-based Shop button in Menu
            int btnW = (int) (screenWidth * 0.40f);
            int btnH = (int) (screenWidth * 0.16f);
            boxShopOpenMenuBtn.set(screenWidth / 2f - btnW / 2f, screenHeight * 0.78f, screenWidth / 2f + btnW / 2f, screenHeight * 0.78f + btnH);
            drawShopButton(canvas, boxShopOpenMenuBtn);
            drawSettingsButton(canvas);

        } else if (gameState == STATE_PLAYING) {
            drawScore(canvas, score, screenWidth / 2, 160);
            drawSettingsButton(canvas);
        } else if (gameState == STATE_GAMEOVER) {
            if (gameOverBitmap != null) {
                int w = (int) (screenWidth * 0.72f);
                int h = (int) (w * 0.26f);
                rectDst.set(screenWidth / 2 - w / 2, screenHeight / 4 - 80, screenWidth / 2 + w / 2, screenHeight / 4 - 80 + h);
                canvas.drawBitmap(gameOverBitmap, null, rectDst, paint);
            }
            if (scoreBoardBitmap != null) {
                int sbWidth = (int) (screenWidth * 0.78f);
                int sbHeight = (int) (sbWidth * 0.58f);
                int sbLeft = screenWidth / 2 - sbWidth / 2;
                int sbTop = screenHeight / 3 - 30;
                rectDst.set(sbLeft, sbTop, sbLeft + sbWidth, sbTop + sbHeight);
                canvas.drawBitmap(scoreBoardBitmap, null, rectDst, paint);

                int coinsColumnCenter = sbLeft + (int) (sbWidth * 0.29f);
                int scoreColumnCenter = sbLeft + (int) (sbWidth * 0.81f);
                int currentValueBottom = sbTop + (int) (sbHeight * 0.45f);
                int maxValueWidth = (int) (sbWidth * 0.36f);
                drawCenteredSmallScore(canvas, coinsCollectedThisGame, coinsColumnCenter, currentValueBottom, maxValueWidth);
                drawCenteredSmallScore(canvas, score, scoreColumnCenter, currentValueBottom, maxValueWidth);
                drawCenteredSmallScore(canvas, highScore, scoreColumnCenter, sbTop + (int) (sbHeight * 0.82f), maxValueWidth);

                // Play Again and Shop buttons on GameOver screen with EXACT identical dimensions
                int btnW = (int) (screenWidth * 0.36f);
                int btnH = (int) (screenWidth * 0.16f);
                int buttonTop = sbTop + sbHeight + 30;
                int playAgainLeft = screenWidth / 2 - btnW - 12;
                int playAgainRight = screenWidth / 2 - 12;
                boxPlayAgainBtn.set(playAgainLeft, buttonTop, playAgainRight, buttonTop + btnH);

                if (playAgainBitmap != null) {
                    rectDst.set((int) boxPlayAgainBtn.left, (int) boxPlayAgainBtn.top,
                            (int) boxPlayAgainBtn.right, (int) boxPlayAgainBtn.bottom);
                    canvas.drawBitmap(playAgainBitmap, null, rectDst, paint);
                }

                boxShopOpenGameOverBtn.set(screenWidth / 2f + 12, buttonTop,
                        screenWidth / 2f + 12 + btnW, buttonTop + btnH);
                drawShopButton(canvas, boxShopOpenGameOverBtn);
            }
            drawSettingsButton(canvas);
        } else if (gameState == STATE_SHOP) {
            drawShopScreen(canvas);
        } else if (gameState == STATE_SETTINGS) {
            drawSettingsScreen(canvas);
        }
    }

    private void drawPipeTexture(Canvas canvas, Bitmap bitmap, float x, float y, float width, float height, boolean flipVertical) {
        if (width <= 0 || height <= 0) return;

        float scale = width / bitmap.getWidth();
        int sourceCapHeight = Math.min(bitmap.getHeight(), Math.max(1, Math.round(bitmap.getWidth() * 0.4f)));
        int destinationCapHeight = Math.max(1, Math.round(sourceCapHeight * scale));
        if (destinationCapHeight > height) {
            sourceCapHeight = Math.max(1, Math.min(bitmap.getHeight(), (int) (height / scale)));
            destinationCapHeight = Math.max(1, Math.round(sourceCapHeight * scale));
        }

        canvas.save();
        if (flipVertical) {
            canvas.translate(x, y + height);
            canvas.scale(1, -1);
        } else {
            canvas.translate(x, y);
        }

        if (height > destinationCapHeight && sourceCapHeight < bitmap.getHeight()) {
            rectSrc.set(0, sourceCapHeight, bitmap.getWidth(), bitmap.getHeight());
            rectDst.set(0, destinationCapHeight, (int) width, (int) height);
            canvas.drawBitmap(bitmap, rectSrc, rectDst, paint);
        }

        rectSrc.set(0, 0, bitmap.getWidth(), sourceCapHeight);
        rectDst.set(0, 0, (int) width, Math.min((int) height, destinationCapHeight));
        canvas.drawBitmap(bitmap, rectSrc, rectDst, paint);
        canvas.restore();
    }

    private void drawShopButton(Canvas canvas, RectF bounds) {
        if (shopButtonBitmap != null) {
            rectDst.set((int) bounds.left, (int) bounds.top, (int) bounds.right, (int) bounds.bottom);
            canvas.drawBitmap(shopButtonBitmap, null, rectDst, paint);
        } else {
            btnPaint.setColor(Color.rgb(248, 208, 112));
            canvas.drawRoundRect(bounds, 16, 16, btnPaint);
            textPaint.setTextSize(44);
            textPaint.setColor(Color.rgb(75, 40, 15));
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("Shop", bounds.centerX(), bounds.centerY() + 15, textPaint);
        }
    }

    private void drawSettingsButton(Canvas canvas) {
        float size = Math.min(112f, screenWidth * 0.28f);
        boxOpenSettingsBtn.set(screenWidth - size - 14f, 14f, screenWidth - 14f, 14f + size);
        Bitmap settingsIcon = christmasThemeEnabled && christmasSettingsButtonBitmap != null
                ? christmasSettingsButtonBitmap : settingsButtonBitmap;
        drawShopAsset(canvas, settingsIcon, boxOpenSettingsBtn.left, boxOpenSettingsBtn.top,
                boxOpenSettingsBtn.width(), boxOpenSettingsBtn.height());
    }

    private void drawCoinDisplay(Canvas canvas, float x, float y) {
        Bitmap coinFrame = getCurrentCoinBitmap();
        if (coinFrame != null) {
            int coinSize = 72; // Bigger coin icon (72x72)
            rectDst.set((int) x, (int) (y - coinSize / 2), (int) (x + coinSize), (int) (y + coinSize / 2));
            canvas.drawBitmap(coinFrame, null, rectDst, paint);

            // Render coin count using custom pixel digit bitmaps (numberBitmaps) like score counter
            drawPixelNumberString(canvas, String.valueOf(totalCoins), x + coinSize + 14, y - 26);
        } else {
            drawPixelNumberString(canvas, String.valueOf(totalCoins), x, y - 26);
        }
    }

    private Bitmap getCurrentCoinBitmap() {
        Bitmap frame = coinAnimationBitmaps[coinAnimationFrame];
        return frame != null ? frame : coinBitmap;
    }

    private void drawPixelNumberString(Canvas canvas, String sStr, float startX, float y) {
        drawPixelNumberString(canvas, sStr, startX, y, 36, 52);
    }

    private void drawPixelNumberString(Canvas canvas, String sStr, float startX, float y, int digitWidth, int digitHeight) {
        for (int i = 0; i < sStr.length(); i++) {
            char c = sStr.charAt(i);
            if (c >= '0' && c <= '9') {
                int digit = c - '0';
                if (numberBitmaps[digit] != null) {
                    rectDst.set((int) (startX + (i * digitWidth)), (int) y, (int) (startX + ((i + 1) * digitWidth)), (int) (y + digitHeight));
                    canvas.drawBitmap(numberBitmaps[digit], null, rectDst, paint);
                }
            }
        }
    }

    private void drawShopScreen(Canvas canvas) {
        updateShopTransform();
        canvas.save();
        canvas.translate(shopOffsetX, shopOffsetY);
        canvas.scale(shopScale, shopScale);

        drawShopAsset(canvas, shopCardBitmap, 30, 27, 360, 48);

        float pillW = 140f;
        float pillH = 44f;
        float pillX = 210f - pillW / 2f;
        float pillY = 74f;
        rectF.set(pillX, pillY, pillX + pillW, pillY + pillH);
        btnPaint.setColor(Color.rgb(248, 208, 112));
        canvas.drawRoundRect(rectF, 23, 23, btnPaint);
        shopDividerPaint.setStyle(Paint.Style.STROKE);
        shopDividerPaint.setStrokeWidth(3f);
        shopDividerPaint.setColor(Color.rgb(120, 70, 35));
        canvas.drawRoundRect(rectF, 23, 23, shopDividerPaint);

        Bitmap coinFrame = getCurrentCoinBitmap();
        if (coinFrame != null) {
            rectDst.set((int) (pillX + 12), (int) (pillY + 8), (int) (pillX + 40), (int) (pillY + 36));
            canvas.drawBitmap(coinFrame, null, rectDst, paint);
        }
        String coinCount = String.valueOf(totalCoins);
        int digitWidth = Math.min(24, (int) ((pillW - 58f) / coinCount.length()));
        int digitHeight = digitWidth * 52 / 36;
        drawPixelNumberString(canvas, coinCount, pillX + 48,
                pillY + (pillH - digitHeight) / 2f, digitWidth, digitHeight);
        textPaint.setTextAlign(Paint.Align.CENTER);

        boxBirdTab.set(24, 132, 204, 180);
        boxPipeTab.set(216, 132, 396, 180);
        drawShopTab(canvas, boxBirdTab, birdSkinTitleBitmap, shopTab == 0);
        drawShopTab(canvas, boxPipeTab, pipeColorTitleBitmap, shopTab == 1);
        if (shopTab == 0) {
            drawShopCards(canvas, BIRD_SHOP_ORDER, boxBirdSkins, birdSkinBitmaps,
                    birdSkinLabelBitmaps, BIRD_SKIN_NAMES, BIRD_SKIN_COSTS,
                    selectedBirdSkin, unlockedBirdSkins, 193);
        } else {
            drawShopCards(canvas, null, boxPipeSkins, null,
                    pipeSkinLabelBitmaps, PIPE_SKIN_NAMES, PIPE_SKIN_COSTS,
                    selectedPipeSkin, unlockedPipeSkins, 193);
        }

        if (!shopMessage.isEmpty() && System.currentTimeMillis() < shopMessageUntilMillis) {
            textPaint.setTextSize(20);
            textPaint.setColor(Color.rgb(150, 45, 35));
            canvas.drawText(shopMessage, 210, 612, textPaint);
        }

        boxShopCloseBtn.set(102, 650, 318, 735);
        drawShopAsset(canvas, backToGameBitmap, boxShopCloseBtn.left, boxShopCloseBtn.top,
                boxShopCloseBtn.width(), boxShopCloseBtn.height());
        canvas.restore();
    }

    private void drawSettingsScreen(Canvas canvas) {
        updateShopTransform();
        canvas.save();
        canvas.translate(shopOffsetX, shopOffsetY);
        canvas.scale(shopScale, shopScale);

        Paint settingsBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        settingsBorder.setStyle(Paint.Style.STROKE);
        settingsBorder.setStrokeWidth(4f);
        settingsBorder.setColor(Color.rgb(120, 70, 35));
        cardPaint.setColor(Color.rgb(255, 250, 235));
        rectF.set(38, 24, 382, 736);
        canvas.drawRoundRect(rectF, 22, 22, cardPaint);
        canvas.drawRoundRect(rectF, 22, 22, settingsBorder);

        drawShopAsset(canvas, settingsTitleBitmap, 110, 67, 200, 52);

        boxSettingsCloseBtn.set(322, 35, 370, 83);
        drawShopAsset(canvas, crossBitmap, boxSettingsCloseBtn.left, boxSettingsCloseBtn.top,
                boxSettingsCloseBtn.width(), boxSettingsCloseBtn.height());

        boxSettingsSoundBtn.set(160, 158, 260, 258);
        Bitmap soundIcon;
        if (christmasThemeEnabled) {
            soundIcon = soundEnabled ? christmasSoundButtonBitmap : christmasMuteButtonBitmap;
        } else {
            soundIcon = soundEnabled ? soundButtonBitmap : muteButtonBitmap;
        }
        drawShopAsset(canvas, soundIcon, boxSettingsSoundBtn.left + 10, boxSettingsSoundBtn.top + 10,
                boxSettingsSoundBtn.width() - 20, boxSettingsSoundBtn.height() - 20);
        Bitmap soundLabel = soundEnabled ? soundOnTextBitmap : soundOffTextBitmap;
        drawShopAsset(canvas, soundLabel, 115, 264, 190, 36);

        drawShopAsset(canvas, christmasTextBitmap, 66, 326, 288, 62);
        boxSettingsChristmasBtn.set(112, 394, 308, 519);
        Bitmap christmasToggle = christmasThemeEnabled ? christmasToggleOnBitmap : christmasToggleOffBitmap;
        if (christmasToggle != null) {
            drawShopAsset(canvas, christmasToggle, boxSettingsChristmasBtn.left,
                    boxSettingsChristmasBtn.top, boxSettingsChristmasBtn.width(),
                    boxSettingsChristmasBtn.height());
        } else {
            btnPaint.setColor(christmasThemeEnabled ? Color.rgb(60, 160, 100) : Color.GRAY);
            canvas.drawRoundRect(boxSettingsChristmasBtn, 18, 18, btnPaint);
        }

        canvas.restore();
    }

    private void drawShopTab(Canvas canvas, RectF bounds, Bitmap label, boolean isSelected) {
        btnPaint.setColor(isSelected ? Color.rgb(248, 208, 112) : Color.rgb(255, 250, 235));
        canvas.drawRoundRect(bounds, 12, 12, btnPaint);
        shopDividerPaint.setStyle(Paint.Style.STROKE);
        shopDividerPaint.setStrokeWidth(isSelected ? 3f : 2f);
        shopDividerPaint.setColor(Color.rgb(120, 70, 35));
        canvas.drawRoundRect(bounds, 12, 12, shopDividerPaint);
        drawShopAsset(canvas, label, bounds.left + 10, bounds.top + 6,
                bounds.width() - 20, bounds.height() - 12);
    }

    private void drawShopCards(Canvas canvas, int[] order, RectF[] bounds, Bitmap[][] birdBitmaps,
                               Bitmap[] labelBitmaps, String[] names, int[] costs, int selectedSkin,
                               boolean[] unlockedSkins, float top) {
        float cardWidth = 116f;
        float cardHeight = 120f;
        float horizontalGap = 18f;
        float verticalGap = 8f;
        for (int position = 0; position < names.length; position++) {
            int skin = order == null ? position : order[position];
            int column = position % 3;
            int row = position / 3;
            float left = 16 + column * (cardWidth + horizontalGap);
            float cardTop = top + row * (cardHeight + verticalGap);
            bounds[skin].set(left, cardTop, left + cardWidth, cardTop + cardHeight);
            Bitmap icon;
            if (birdBitmaps == null) {
                icon = christmasThemeEnabled && christmasPipeSkinBitmaps[skin] != null
                        ? christmasPipeSkinBitmaps[skin] : pipeSkinBitmaps[skin];
            } else {
                icon = birdBitmaps[skin][1];
            }
            drawItemCard(canvas, bounds[skin], icon, labelBitmaps[skin], names[skin],
                    String.valueOf(costs[skin]), selectedSkin == skin, unlockedSkins[skin]);
        }
    }

    private void updateShopTransform() {
        shopScale = Math.min(screenWidth / 420f, screenHeight / 760f);
        shopOffsetX = (screenWidth - 420f * shopScale) / 2f;
        shopOffsetY = (screenHeight - 760f * shopScale) / 2f;
    }

    private void drawShopAsset(Canvas canvas, Bitmap bitmap, float left, float top, float maxWidth, float maxHeight) {
        if (bitmap == null) return;
        float scale = Math.min(maxWidth / bitmap.getWidth(), maxHeight / bitmap.getHeight());
        float width = bitmap.getWidth() * scale;
        float height = bitmap.getHeight() * scale;
        float centerX = left + maxWidth / 2f;
        float centerY = top + maxHeight / 2f;
        rectDst.set((int) (centerX - width / 2f), (int) (centerY - height / 2f),
                (int) (centerX + width / 2f), (int) (centerY + height / 2f));
        canvas.drawBitmap(bitmap, null, rectDst, pixelPaint);
    }

    private void drawItemCard(Canvas canvas, RectF box, Bitmap icon, Bitmap titleBitmap, String title, String costStr,
                              boolean isSelected, boolean isUnlocked) {
        boolean compact = box.height() < 110f;
        // Draw card background using solid warm tone (NO textured card background with baked-in text)
        cardPaint.setColor(isSelected ? Color.rgb(215, 238, 215) : Color.rgb(255, 250, 235));
        canvas.drawRoundRect(box, 16, 16, cardPaint);

        Paint borderP = new Paint();
        borderP.setAntiAlias(true);
        borderP.setStyle(Paint.Style.STROKE);
        borderP.setStrokeWidth(isSelected ? 3.5f : 2f);
        borderP.setColor(isSelected ? Color.rgb(40, 140, 60) : Color.rgb(160, 130, 90));
        canvas.drawRoundRect(box, 16, 16, borderP);

        float iconInset = compact ? 8f : 14f;
        float iconTop = compact ? box.top + 4f : box.top + 7f;
        float iconBottom = compact ? box.top + 38f : box.top + 49f;
        rectF.set(box.left + iconInset, iconTop, box.right - iconInset, iconBottom);
        Paint innerBoxP = new Paint();
        innerBoxP.setAntiAlias(true);
        innerBoxP.setColor(isSelected ? Color.rgb(190, 235, 190) : Color.rgb(245, 238, 215));
        canvas.drawRoundRect(rectF, 10, 10, innerBoxP);

        if (icon != null) {
            drawShopAsset(canvas, icon, rectF.left + 3, rectF.top + 2, rectF.width() - 6, rectF.height() - 4);
        }

        float titleTop = compact ? box.top + 39f : box.top + 52f;
        float titleHeight = compact ? 19f : 24f;
        if (titleBitmap != null) {
            drawShopAsset(canvas, titleBitmap, box.left + 6, titleTop, box.width() - 12, titleHeight);
        } else {
            textPaint.setTextSize(compact ? 18 : 24);
            textPaint.setColor(Color.rgb(40, 30, 20));
            canvas.drawText(title, box.centerX(), titleTop + titleHeight * 0.8f, textPaint);
        }

        float badgeWidth = Math.min(96f, box.width() - 12f);
        float badgeHeight = compact ? 20f : 25f;
        float badgeBottomInset = compact ? 4f : 7f;
        rectF.set(box.centerX() - badgeWidth / 2f, box.bottom - badgeHeight - badgeBottomInset,
                box.centerX() + badgeWidth / 2f, box.bottom - badgeBottomInset);
        if (isSelected) {
            btnPaint.setColor(Color.rgb(45, 105, 60));
            canvas.drawRoundRect(rectF, 10, 10, btnPaint);
            if (equippedTextBitmap != null) {
                drawShopAsset(canvas, equippedTextBitmap, rectF.left + 4, rectF.top + 2, rectF.width() - 8, rectF.height() - 4);
            } else {
                textPaint.setTextSize(compact ? 14 : 20);
                textPaint.setColor(Color.WHITE);
                canvas.drawText("EQUIPPED", box.centerX(), rectF.centerY() + 7, textPaint);
            }
        } else if (isUnlocked) {
            btnPaint.setColor(Color.rgb(160, 195, 165));
            canvas.drawRoundRect(rectF, 10, 10, btnPaint);
            if (ownedTextBitmap != null) {
                drawShopAsset(canvas, ownedTextBitmap, rectF.left + 4, rectF.top + 2, rectF.width() - 8, rectF.height() - 4);
            } else {
                textPaint.setTextSize(compact ? 14 : 22);
                textPaint.setColor(Color.rgb(30, 70, 40));
                canvas.drawText("OWNED", box.centerX(), rectF.centerY() + 7, textPaint);
            }
        } else {
            btnPaint.setColor(Color.rgb(235, 220, 180));
            canvas.drawRoundRect(rectF, 10, 10, btnPaint);
            textPaint.setTextSize(compact ? 16 : box.width() < 130 ? 18 : 22);
            textPaint.setColor(Color.rgb(120, 80, 20));
            float coinSize = compact ? 15f : 18f;
            Bitmap coinFrame = getCurrentCoinBitmap();
            boolean showCoin = coinFrame != null && !"FREE".equals(costStr);
            if ("FREE".equals(costStr)) {
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(costStr, box.centerX(),
                        rectF.centerY() + textPaint.getTextSize() / 3f, textPaint);
                return;
            }

            int digitWidth = Math.min(compact ? 12 : 14,
                    (int) ((rectF.width() - (showCoin ? coinSize + 5f : 0f) - 12f) / costStr.length()));
            int digitHeight = digitWidth * 52 / 36;
            float costWidth = costStr.length() * digitWidth;
            float startX = box.centerX() - (costWidth + (showCoin ? coinSize + 5f : 0f)) / 2f;
            if (showCoin) {
                rectDst.set((int) startX, (int) (rectF.centerY() - coinSize / 2f),
                        (int) (startX + coinSize), (int) (rectF.centerY() + coinSize / 2f));
                canvas.drawBitmap(coinFrame, null, rectDst, paint);
                startX += coinSize + 5f;
            }
            drawPixelNumberString(canvas, costStr, startX,
                    rectF.centerY() - digitHeight / 2f, digitWidth, digitHeight);
        }
    }

    private void drawScore(Canvas canvas, int s, int xCenter, int y) {
        String sStr = String.valueOf(s);
        int digitWidth = 64;
        int digitHeight = 96;
        int totalWidth = sStr.length() * digitWidth;
        int startX = xCenter - totalWidth / 2;

        boolean drawnWithBitmaps = true;
        for (int i = 0; i < sStr.length(); i++) {
            int digit = sStr.charAt(i) - '0';
            if (digit < 0 || digit > 9 || numberBitmaps[digit] == null) {
                drawnWithBitmaps = false;
                break;
            }
        }

        if (drawnWithBitmaps) {
            for (int i = 0; i < sStr.length(); i++) {
                int digit = sStr.charAt(i) - '0';
                rectDst.set(startX + (i * digitWidth), y, startX + ((i + 1) * digitWidth), y + digitHeight);
                canvas.drawBitmap(numberBitmaps[digit], null, rectDst, paint);
            }
        } else {
            textPaint.setTextSize(90);
            canvas.drawText(sStr, xCenter, y + 75, textPaint);
        }
    }

    private void drawSmallScore(Canvas canvas, int s, int xRight, int yBottom, int digitWidth, int digitHeight) {
        String sStr = String.valueOf(s);
        int totalWidth = sStr.length() * digitWidth;
        int startX = xRight - totalWidth;

        boolean drawnWithBitmaps = true;
        for (int i = 0; i < sStr.length(); i++) {
            int digit = sStr.charAt(i) - '0';
            if (digit < 0 || digit > 9 || numberBitmaps[digit] == null) {
                drawnWithBitmaps = false;
                break;
            }
        }

        if (drawnWithBitmaps) {
            for (int i = 0; i < sStr.length(); i++) {
                int digit = sStr.charAt(i) - '0';
                rectDst.set(startX + (i * digitWidth), yBottom - digitHeight, startX + ((i + 1) * digitWidth), yBottom);
                canvas.drawBitmap(numberBitmaps[digit], null, rectDst, paint);
            }
        } else {
            textPaint.setTextSize(digitHeight);
            canvas.drawText(sStr, xRight - totalWidth / 2f, yBottom, textPaint);
        }
    }

    private void drawCenteredSmallScore(Canvas canvas, int scoreValue, int centerX, int yBottom, int maxWidth) {
        int digitCount = String.valueOf(scoreValue).length();
        int digitWidth = Math.min(48, Math.max(1, maxWidth / digitCount));
        int digitHeight = digitWidth * 70 / 48;
        int totalWidth = digitCount * digitWidth;
        drawSmallScore(canvas, scoreValue, centerX + totalWidth / 2, yBottom, digitWidth, digitHeight);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (gameState == STATE_SHOP) {
            return handleShopTouchEvent(event);
        }
        if (gameState == STATE_SETTINGS) {
            return handleSettingsTouchEvent(event);
        }

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            float tx = event.getX();
            float ty = event.getY();

            if (gameState == STATE_MENU) {
                if (boxOpenSettingsBtn.contains(tx, ty)) {
                    settingsReturnState = STATE_MENU;
                    gameState = STATE_SETTINGS;
                    playSound(soundPoint);
                } else if (boxShopOpenMenuBtn.contains(tx, ty)) {
                    shopReturnState = STATE_MENU;
                    gameState = STATE_SHOP;
                    playSound(soundPoint);
                } else {
                    gameState = STATE_PLAYING;
                    birdVelocity = jumpStrength;
                    playSound(soundWing);
                }
            } else if (gameState == STATE_PLAYING) {
                if (boxOpenSettingsBtn.contains(tx, ty)) {
                    settingsReturnState = STATE_PLAYING;
                    gameState = STATE_SETTINGS;
                    playSound(soundPoint);
                } else {
                    birdVelocity = jumpStrength;
                    playSound(soundWing);
                }
            } else if (gameState == STATE_GAMEOVER) {
                if (boxOpenSettingsBtn.contains(tx, ty)) {
                    settingsReturnState = STATE_GAMEOVER;
                    gameState = STATE_SETTINGS;
                    playSound(soundPoint);
                } else if (boxShopOpenGameOverBtn.contains(tx, ty)) {
                    shopReturnState = STATE_GAMEOVER;
                    gameState = STATE_SHOP;
                    playSound(soundPoint);
                } else if (boxPlayAgainBtn.contains(tx, ty)) {
                    resetGame();
                    gameState = STATE_PLAYING;
                    birdVelocity = jumpStrength;
                    playSound(soundWing);
                }
            }
        }
        return true;
    }

    private boolean handleSettingsTouchEvent(MotionEvent event) {
        updateShopTransform();
        float tx = (event.getX() - shopOffsetX) / shopScale;
        float ty = (event.getY() - shopOffsetY) / shopScale;

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            settingsTouchActive = true;
            return true;
        }

        if (event.getAction() == MotionEvent.ACTION_UP) {
            if (settingsTouchActive) {
                if (boxSettingsCloseBtn.contains(tx, ty)) {
                    gameState = settingsReturnState;
                } else if (boxSettingsSoundBtn.contains(tx, ty)) {
                    soundEnabled = !soundEnabled;
                    saveProgress();
                    if (soundEnabled) playSound(soundPoint);
                } else if (boxSettingsChristmasBtn.contains(tx, ty)) {
                    christmasThemeEnabled = !christmasThemeEnabled;
                    saveProgress();
                }
            }
            settingsTouchActive = false;
            invalidate();
            return true;
        }

        if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            settingsTouchActive = false;
            return true;
        }

        return true;
    }

    private boolean handleShopTouchEvent(MotionEvent event) {
        updateShopTransform();
        float tx = (event.getX() - shopOffsetX) / shopScale;
        float ty = (event.getY() - shopOffsetY) / shopScale;

        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            shopTouchActive = true;
            return true;
        }

        if (event.getAction() == MotionEvent.ACTION_UP) {
            if (shopTouchActive) {
                handleShopTouch(tx, ty);
            }
            shopTouchActive = false;
            invalidate();
            return true;
        }

        if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            shopTouchActive = false;
            return true;
        }

        return true;
    }

    private void handleShopTouch(float tx, float ty) {
        if (boxShopCloseBtn.contains(tx, ty)) {
            gameState = shopReturnState;
            playSound(soundPoint);
            return;
        }
        if (boxBirdTab.contains(tx, ty)) {
            shopTab = 0;
            shopMessage = "";
            playSound(soundPoint);
            return;
        }
        if (boxPipeTab.contains(tx, ty)) {
            shopTab = 1;
            shopMessage = "";
            playSound(soundPoint);
            return;
        }
        if (shopTab == 0) {
            for (int i = 0; i < boxBirdSkins.length; i++) {
                if (boxBirdSkins[i].contains(tx, ty)) {
                    purchaseBirdSkin(i);
                    return;
                }
            }
        } else {
            for (int i = 0; i < boxPipeSkins.length; i++) {
                if (boxPipeSkins[i].contains(tx, ty)) {
                    purchasePipeSkin(i);
                    return;
                }
            }
        }
    }

    private void purchaseBirdSkin(int skin) {
        if (!unlockedBirdSkins[skin]) {
            if (totalCoins < BIRD_SKIN_COSTS[skin]) {
                showShopMessage("NOT ENOUGH COINS");
                return;
            }
            totalCoins -= BIRD_SKIN_COSTS[skin];
            unlockedBirdSkins[skin] = true;
        }
        selectedBirdSkin = skin;
        updateBirdDimensions();
        shopMessage = "";
        playSound(soundPoint);
        saveProgress();
    }

    private void purchasePipeSkin(int skin) {
        if (!unlockedPipeSkins[skin]) {
            if (totalCoins < PIPE_SKIN_COSTS[skin]) {
                showShopMessage("NOT ENOUGH COINS");
                return;
            }
            totalCoins -= PIPE_SKIN_COSTS[skin];
            unlockedPipeSkins[skin] = true;
        }
        selectedPipeSkin = skin;
        shopMessage = "";
        playSound(soundPoint);
        saveProgress();
    }

    private void showShopMessage(String message) {
        shopMessage = message;
        shopMessageUntilMillis = System.currentTimeMillis() + 1800;
    }
}
