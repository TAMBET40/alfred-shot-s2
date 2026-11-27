package ee.alfredgames.shots2;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.ToneGenerator;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

import java.util.Locale;
import java.util.Random;

public final class MainActivity extends Activity {
    private GameView gameView;
    private FrameLayout gameContainer;
    private Intro3DView intro3DView;
    private IntroOverlayView introOverlayView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
        }
        gameView = new GameView(this);
        gameContainer = new FrameLayout(this);
        gameContainer.addView(gameView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(gameContainer);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (gameView != null) gameView.resume();
        if (intro3DView != null) intro3DView.onResume();
    }

    @Override
    protected void onPause() {
        if (intro3DView != null) intro3DView.onPause();
        if (gameView != null) gameView.pause();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        hide3DIntro();
        if (gameView != null) gameView.release();
        super.onDestroy();
    }

    private void show3DIntro() {
        if (intro3DView != null) return;
        gameView.setVisibility(View.INVISIBLE);
        intro3DView = new Intro3DView(this, gameView.introSequence);
        introOverlayView = new IntroOverlayView(this, gameView);
        FrameLayout.LayoutParams fullScreen = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        gameContainer.addView(intro3DView, fullScreen);
        gameContainer.addView(introOverlayView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));
        intro3DView.setOverlayView(introOverlayView);
        intro3DView.startRendering();
    }

    private void hide3DIntro() {
        if (intro3DView != null) {
            intro3DView.onPause();
            gameContainer.removeView(intro3DView);
            intro3DView = null;
        }
        if (introOverlayView != null) {
            gameContainer.removeView(introOverlayView);
            introOverlayView = null;
        }
        if (gameView != null) gameView.setVisibility(View.VISIBLE);
    }

    private static final class IntroOverlayView extends View {
        private final GameView gameView;
        private final Paint overlayPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint filmPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RadialGradient vignette = new RadialGradient(
                450, 310, 650, new int[]{0x00000000, 0x9a000000},
                new float[]{0.36f, 1f}, Shader.TileMode.CLAMP);
        private final Random grain = new Random();

        IntroOverlayView(Context context, GameView gameView) {
            super(context);
            this.gameView = gameView;
            setClickable(true);
            overlayPaint.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            overlayPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float scaleX = getWidth() / 900f;
            float scaleY = getHeight() / 620f;
            if (scaleX <= 0 || scaleY <= 0) return;
            canvas.save();
            canvas.scale(scaleX, scaleY);

            long now = SystemClock.uptimeMillis();
            int scene = gameView.introSequence.scene(now);
            filmPaint.setShader(vignette);
            canvas.drawRect(0, 0, 900, 620, filmPaint);
            filmPaint.setShader(null);
            grain.setSeed(now / 46);
            filmPaint.setStyle(Paint.Style.FILL);
            for (int speck = 0; speck < 70; speck++) {
                int alpha = 10 + grain.nextInt(28);
                filmPaint.setColor((alpha << 24) | (grain.nextBoolean()
                        ? 0x00e3ddc8 : 0x00111713));
                float x = grain.nextInt(900);
                float y = grain.nextInt(620);
                canvas.drawRect(x, y, x + 1.2f, y + 1.2f, filmPaint);
            }
            if (scene == IntroSequence.KERNEL_PANIC && (now / 120) % 4 == 0) {
                filmPaint.setColor(0x24b51d14);
                canvas.drawRect(0, 0, 900, 620, filmPaint);
            }

            if (scene == IntroSequence.MONSTER) {
                overlayPaint.setColor(0xe5d3c7ac);
                canvas.drawRoundRect(new RectF(32, 74, 378, 130), 6, 6, overlayPaint);
                overlayPaint.setColor(0xff181612);
                overlayPaint.setTextSize(19);
                canvas.drawText("LOOK AT THE COMPUTER.", 205, 109, overlayPaint);
            }

            overlayPaint.setColor(0xe50a0d0c);
            canvas.drawRoundRect(new RectF(796, 570, 875, 604), 5, 5, overlayPaint);
            overlayPaint.setStyle(Paint.Style.STROKE);
            overlayPaint.setColor(0xffd0ad70);
            canvas.drawRoundRect(new RectF(796, 570, 875, 604), 5, 5, overlayPaint);
            overlayPaint.setStyle(Paint.Style.FILL);
            overlayPaint.setTextSize(17);
            overlayPaint.setColor(0xfff0eadc);
            canvas.drawText("SKIP  >>", 835, 592, overlayPaint);
            canvas.restore();
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_UP) return true;
            float scaleX = getWidth() / 900f;
            float scaleY = getHeight() / 620f;
            if (scaleX > 0 && scaleY > 0) {
                float gameX = event.getX() / scaleX;
                float gameY = event.getY() / scaleY;
                if (gameX >= 796 && gameX <= 875 && gameY >= 570 && gameY <= 604) {
                    gameView.finishIntro();
                }
            }
            performClick();
            return true;
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }

    private static final class GameView extends View {
        private static final long PLAYER_SHOT_MS = 2000;
        private static final long RIVAL_SHOT_MS = 2200;
        private static final long FRAME_DELAY_MS = 32;
        private static final long INTRO_FRAME_DELAY_MS = 42;
        private static final long WALL_IMPACT_MS = 1850;
        private static final String TAG = "AlfredShotS2";
        private static final String[] ITEM_LABELS = {
                "CIGARETTE", "GLASS", "HANDCUFFS", "SAW", "BEER"
        };
        private static final String[] INTRO_CAPTIONS = {
                "INTRO_FOREST", "INTRO_HOUSE", "INTRO_DESK", "INTRO_PHOENIX",
                "INTRO_DEBIAN", "INTRO_PASSWORD", "INTRO_SEARCH", "INTRO_PARROT",
                "INTRO_SIGNAL", "INTRO_PANIC", "INTRO_DOOR", "INTRO_MONSTER",
                "INTRO_FALL"
        };
        private static final String[] ITEM_NAMES = GameState.ITEM_TYPES;
        private static final int BG = 0xff101615;
        private static final int PANEL = 0xff1a2321;
        private static final int PANEL_DARK = 0xff111817;
        private static final int GOLD = 0xffd0ad70;
        private static final int TEXT = 0xfff0eadc;
        private static final int MUTED = 0xffaaa99a;
        private static final int MINT = 0xff8bc4af;
        private static final int RED = 0xffd66e59;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final RoundBriefing roundBriefing = new RoundBriefing();
        private final IntroSequence introSequence = new IntroSequence();
            private final GameState state = new GameState();
            private final ToneGenerator toneGenerator =
                    new ToneGenerator(AudioManager.STREAM_MUSIC, 75);
        private final AudioTrack gunShotTrack = createGunShotTrack();
        private final AudioTrack blankShotTrack = createBlankShotTrack();
        private final AudioTrack reloadTrack = createReloadTrack();
        private final AudioTrack itemTrack = createItemTrack();
            private final AudioTrack metalClangTrack = createMetalClangTrack();
            private final AudioTrack introAmbienceTrack = createIntroAmbienceTrack();
            private final AudioTrack introCreakTrack = createIntroCreakTrack();
            private final AudioTrack introStingerTrack = createIntroStingerTrack();
            private final AudioTrack introFootstepsTrack = createIntroFootstepsTrack();
            private final AudioTrack introBootTrack = createIntroBootTrack();
            private final AudioTrack introTypingTrack = createIntroTypingTrack();
            private final AudioTrack introGrowlTrack = createIntroGrowlTrack();
            private final Paint introVignettePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RadialGradient introVignette = new RadialGradient(
                    450, 310, 620,
                    new int[]{0x00000000, 0x99000000},
                    new float[]{0.4f, 1f}, Shader.TileMode.CLAMP);
            private final Typeface boldTypeface =
                    Typeface.create("monospace", Typeface.BOLD);
            private final Typeface normalTypeface =
                    Typeface.create("monospace", Typeface.NORMAL);
        private Bitmap s1Scene;
        private final Random random = new Random();
        private final Runnable frameTick = new Runnable() {
            @Override
            public void run() {
                if (paused || (!"game".equals(screen) && !"intro".equals(screen))) return;
                if ("intro".equals(screen)) {
                    updateIntro();
                    if (!"intro".equals(screen)) return;
                } else {
                    updateShotAnimation();
                    updateWallImpact();
                }
                invalidate();
                if ("intro".equals(screen) || !state.gameOver || wallImpactStartedAt != 0) {
                    handler.postDelayed(this, "intro".equals(screen)
                            ? INTRO_FRAME_DELAY_MS : FRAME_DELAY_MS);
                }
            }
        };
        private ScreenTransform screenTransform = new ScreenTransform(900, 620);
        private String screen = "menu";
        private String menuPage = "main";
        private String language;
        private String difficulty;
        private boolean soundEnabled;
        private boolean hapticsEnabled;
        private int statsShots;
        private int statsItems;
        private int statsWins;
        private int statsLosses;
        private String message = "READY";
        private boolean aiThinking;
        private boolean paused;
        private int lastIntroScene = -1;
        private long cameraTick;
        private long lastCaseTime;
        private long animationSuspendedAt;
        private long wallImpactStartedAt;
        private boolean lastShotWasLive;
        private ShotAnimation animation;
        private Runnable aiTurn;
        private Runnable reloadTurn;

        GameView(Context context) {
            super(context);
            setFocusable(true);
            SharedPreferences preferences = context.getSharedPreferences(
                    "alfred_shot_s2", Context.MODE_PRIVATE);
            language = preferences.getString("language", "en");
            difficulty = preferences.getString("difficulty", "normal");
            soundEnabled = preferences.getBoolean("sound", true);
            hapticsEnabled = preferences.getBoolean("haptics", true);
            statsShots = preferences.getInt("stats_shots", 0);
            statsItems = preferences.getInt("stats_items", 0);
            statsWins = preferences.getInt("stats_wins", 0);
            statsLosses = preferences.getInt("stats_losses", 0);
            restoreGameSnapshot(preferences);
            if (state.round > 0 && !state.gameOver) {
                roundBriefing.start(state, SystemClock.uptimeMillis());
            }
        }

        private static AudioTrack createMetalClangTrack() {
            int sampleRate = 22050;
            int sampleCount = sampleRate * 5 / 4;
            short[] samples = new short[sampleCount];
            Random noise = new Random(73);
            for (int i = 0; i < sampleCount; i++) {
                double time = i / (double) sampleRate;
                double firstStrike = Math.exp(-7.5 * time);
                double secondTime = time - 0.21;
                double secondStrike = secondTime > 0
                        ? 0.72 * Math.exp(-9 * secondTime) : 0;
                double thirdTime = time - 0.43;
                double thirdStrike = thirdTime > 0
                        ? 0.48 * Math.exp(-11 * thirdTime) : 0;
                double resonance = 0.38 * Math.sin(2 * Math.PI * 177 * time)
                        + 0.27 * Math.sin(2 * Math.PI * 293 * time)
                        + 0.19 * Math.sin(2 * Math.PI * 481 * time)
                        + 0.11 * Math.sin(2 * Math.PI * 793 * time);
                double pipeRattle = 0.15 * Math.sin(2 * Math.PI * 1153 * time)
                        + 0.10 * Math.sin(2 * Math.PI * 1497 * time);
                double noiseTransient = time < 0.06
                        ? (noise.nextDouble() * 2 - 1) * (1 - time / 0.06) * 0.28 : 0;
                double sample = resonance * (firstStrike + secondStrike + thirdStrike)
                        + pipeRattle * (firstStrike + 0.55 * secondStrike)
                        + noiseTransient;
                samples[i] = (short) (Math.max(-1, Math.min(1, sample)) * 22000);
            }

            return createPcmTrack(samples, 0.78f, "Metal impact");
        }

        private static AudioTrack createGunShotTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 0.72f)];
            Random noise = new Random(4049);
            for (int i = 0; i < samples.length; i++) {
                float time = i / (float) sampleRate;
                float attack = time < 0.018f ? time / 0.018f : 1f;
                float decay = (float) Math.exp(-8.5f * time);
                float tail = time < 0.25f ? (float) Math.exp(-13f * time) : 0f;
                float low = (float) Math.sin(2 * Math.PI * 61f * time)
                        + 0.42f * (float) Math.sin(2 * Math.PI * 37f * time);
                float crack = (noise.nextFloat() * 2f - 1f)
                        * (float) Math.exp(-32f * time);
                float sample = (low * decay * 0.28f + crack * attack * 0.82f
                        + tail * (noise.nextFloat() * 2f - 1f) * 0.12f);
                samples[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * 30000);
            }
            return createPcmTrack(samples, 0.92f, "Revolver shot");
        }

        private static AudioTrack createBlankShotTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 0.34f)];
            Random noise = new Random(2027);
            for (int i = 0; i < samples.length; i++) {
                float time = i / (float) sampleRate;
                float click = time < 0.025f
                        ? (noise.nextFloat() * 2f - 1f) * (1f - time / 0.025f)
                        : 0f;
                float snap = time > 0.05f && time < 0.09f
                        ? (float) Math.sin(2 * Math.PI * 820f * time)
                        * (float) Math.exp(-35f * (time - 0.05f)) : 0f;
                float sample = click * 0.7f + snap * 0.22f;
                samples[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * 22000);
            }
            return createPcmTrack(samples, 0.66f, "Blank shot");
        }

        private static AudioTrack createReloadTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 1.05f)];
            Random noise = new Random(877);
            float[] clacks = {0.09f, 0.38f, 0.69f};
            for (int i = 0; i < samples.length; i++) {
                float time = i / (float) sampleRate;
                float sample = 0f;
                for (float start : clacks) {
                    if (time >= start && time - start < 0.12f) {
                        float delta = time - start;
                        sample += (noise.nextFloat() * 2f - 1f)
                                * (float) Math.exp(-35f * delta) * 0.42f
                                + (float) Math.sin(2 * Math.PI * 740f * delta)
                                * (float) Math.exp(-24f * delta) * 0.18f;
                    }
                }
                samples[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * 24000);
            }
            return createPcmTrack(samples, 0.72f, "Chamber reload");
        }

        private static AudioTrack createItemTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 0.42f)];
            for (int i = 0; i < samples.length; i++) {
                float time = i / (float) sampleRate;
                float envelope = (float) Math.exp(-9f * time);
                float sample = (float) Math.sin(2 * Math.PI * 480f * time) * envelope * 0.28f
                        + (float) Math.sin(2 * Math.PI * 720f * time) * envelope * 0.16f;
                samples[i] = (short) (Math.max(-1f, Math.min(1f, sample)) * 18000);
            }
            return createPcmTrack(samples, 0.58f, "Item use");
        }

        private static AudioTrack createIntroAmbienceTrack() {
            int sampleRate = 22050;
            short[] samples = new short[sampleRate * 5];
            Random noise = new Random(7319);
            double filteredNoise = 0;
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                filteredNoise += (noise.nextDouble() * 2 - 1 - filteredNoise) * 0.008;
                double swell = 0.72 + 0.28 * Math.sin(2 * Math.PI * 0.2 * time);
                double drone = 0.11 * Math.sin(2 * Math.PI * 73 * time)
                        + 0.055 * Math.sin(2 * Math.PI * 109 * time)
                        + 0.028 * Math.sin(2 * Math.PI * 151 * time);
                double wind = filteredNoise * 0.8
                        + (noise.nextDouble() * 2 - 1) * 0.025;
                samples[i] = toPcm16((drone + wind) * swell);
            }
            AudioTrack track = createPcmTrack(samples, 0.32f, "Forest ambience");
            if (track == null) return null;
            int result = track.setLoopPoints(0, samples.length - 1, -1);
            if (result != AudioTrack.SUCCESS) {
                Log.e(TAG, "Forest ambience loop could not be configured: " + result);
                track.release();
                return null;
            }
            return track;
        }

        private static AudioTrack createIntroCreakTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 1.15f)];
            Random noise = new Random(8401);
            double phase = 0;
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                double progress = time / 1.15;
                double envelope = Math.sin(Math.PI * progress);
                double frequency = 175 + progress * 145
                        + 24 * Math.sin(2 * Math.PI * 3.1 * time);
                phase += 2 * Math.PI * frequency / sampleRate;
                double friction = (noise.nextDouble() * 2 - 1) * 0.09;
                double wood = Math.sin(phase) * 0.65
                        + Math.sin(phase * 1.47) * 0.25 + friction;
                samples[i] = toPcm16(wood * envelope * 0.42);
            }
            return createPcmTrack(samples, 0.7f, "Creaking wooden door");
        }

        private static AudioTrack createIntroStingerTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 1.35f)];
            Random noise = new Random(1947);
            double phaseA = 0;
            double phaseB = 0;
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                double progress = time / 1.35;
                double envelope = Math.exp(-2.3 * time);
                phaseA += 2 * Math.PI * (310 - 224 * progress) / sampleRate;
                phaseB += 2 * Math.PI * (463 - 337 * progress) / sampleRate;
                double impact = Math.sin(2 * Math.PI * 61 * time) * Math.exp(-6 * time);
                double rasp = (noise.nextDouble() * 2 - 1) * Math.exp(-11 * time);
                double value = (0.32 * Math.sin(phaseA) + 0.22 * Math.sin(phaseB)
                        + 0.38 * impact + 0.08 * rasp) * envelope;
                samples[i] = toPcm16(value);
            }
            return createPcmTrack(samples, 0.78f, "Horror stinger");
        }

        private static AudioTrack createIntroFootstepsTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 1.42f)];
            float[] stepTimes = {0.06f, 0.49f, 0.96f};
            Random noise = new Random(3021);
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                double value = 0;
                for (float stepTime : stepTimes) {
                    double local = time - stepTime;
                    if (local < 0 || local > 0.3) continue;
                    double envelope = Math.exp(-18 * local);
                    double grit = (noise.nextDouble() * 2 - 1)
                            * Math.exp(-34 * local) * 0.24;
                    double thud = Math.sin(2 * Math.PI * 58 * local)
                            + 0.42 * Math.sin(2 * Math.PI * 103 * local);
                    value += (thud * 0.22 + grit) * envelope;
                }
                samples[i] = toPcm16(value);
            }
            return createPcmTrack(samples, 0.82f, "Forest footsteps");
        }

        private static AudioTrack createIntroBootTrack() {
            int sampleRate = 22050;
            short[] samples = new short[sampleRate * 2];
            float[] starts = {0.12f, 0.48f, 0.88f};
            float[] frequencies = {622, 831, 1047};
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                double value = 0;
                for (int note = 0; note < starts.length; note++) {
                    double local = time - starts[note];
                    if (local < 0 || local > 0.21) continue;
                    double envelope = Math.pow(Math.sin(Math.PI * local / 0.21), 2);
                    double phase = 2 * Math.PI * frequencies[note] * local;
                    value += (Math.sin(phase) + 0.16 * Math.sin(phase * 2.01))
                            * envelope * 0.2;
                }
                if (time > 1.15 && time < 1.92) {
                    double humTime = time - 1.15;
                    double fade = Math.sin(Math.PI * humTime / 0.77);
                    value += fade * (0.045 * Math.sin(2 * Math.PI * 58 * humTime)
                            + 0.018 * Math.sin(2 * Math.PI * 117 * humTime));
                }
                samples[i] = toPcm16(value);
            }
            return createPcmTrack(samples, 0.7f, "CRT startup tones");
        }

        private static AudioTrack createIntroTypingTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 1.65f)];
            float[] presses = {0.04f, 0.17f, 0.39f, 0.48f, 0.7f, 0.91f,
                    1.02f, 1.28f, 1.39f};
            Random noise = new Random(9573);
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                double value = 0;
                for (int press = 0; press < presses.length; press++) {
                    double local = time - presses[press];
                    if (local < 0 || local > 0.085) continue;
                    double envelope = Math.exp(-92 * local);
                    double click = (noise.nextDouble() * 2 - 1) * 0.22
                            + 0.55 * Math.sin(2 * Math.PI * (145 + press * 11) * local)
                            + 0.17 * Math.sin(2 * Math.PI * 720 * local);
                    value += click * envelope;
                }
                samples[i] = toPcm16(value * 0.55);
            }
            return createPcmTrack(samples, 0.55f, "Mechanical keyboard typing");
        }

        private static AudioTrack createIntroGrowlTrack() {
            int sampleRate = 22050;
            short[] samples = new short[(int) (sampleRate * 2.35f)];
            Random noise = new Random(6814);
            double filteredNoise = 0;
            double phase = 0;
            for (int i = 0; i < samples.length; i++) {
                double time = i / (double) sampleRate;
                filteredNoise += (noise.nextDouble() * 2 - 1 - filteredNoise) * 0.035;
                double inhale = Math.exp(-Math.pow((time - 0.63) / 0.32, 2));
                double exhale = 0.82 * Math.exp(-Math.pow((time - 1.76) / 0.38, 2));
                double envelope = inhale + exhale;
                double frequency = 54 + 8 * Math.sin(2 * Math.PI * time * 0.8);
                phase += 2 * Math.PI * frequency / sampleRate;
                double throat = Math.sin(phase) * 0.22
                        + Math.sin(phase * 2.17) * 0.09
                        + Math.sin(phase * 3.03) * 0.035;
                double breath = filteredNoise * 0.52
                        + (noise.nextDouble() * 2 - 1) * 0.07;
                samples[i] = toPcm16((throat + breath) * envelope);
            }
            return createPcmTrack(samples, 0.78f, "Creature breathing");
        }

        private static short toPcm16(double sample) {
            return (short) (Math.max(-1, Math.min(1, sample)) * 32767);
        }

        private static AudioTrack createPcmTrack(short[] samples, float volume, String name) {
            int sampleRate = 22050;
            AudioTrack track;
            try {
                AudioAttributes attributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                AudioFormat format = new AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build();
                track = new AudioTrack.Builder()
                        .setAudioAttributes(attributes)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(samples.length * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build();
            } catch (IllegalArgumentException | UnsupportedOperationException error) {
                Log.e(TAG, name + " audio could not be created", error);
                return null;
            }
            int state = track.getState();
            if (state != AudioTrack.STATE_INITIALIZED
                    && state != AudioTrack.STATE_NO_STATIC_DATA) {
                Log.e(TAG, name + " audio could not be initialized (state " + state + ")");
                track.release();
                return null;
            }
            int written = track.write(samples, 0, samples.length, AudioTrack.WRITE_BLOCKING);
            if (written != samples.length) {
                Log.e(TAG, name + " audio was only partially loaded: " + written);
                track.release();
                return null;
            }
            if (track.getState() != AudioTrack.STATE_INITIALIZED) {
                Log.e(TAG, name + " audio did not initialize after loading PCM data");
                track.release();
                return null;
            }
            track.setVolume(volume);
            return track;
        }

        void resume() {
            long now = SystemClock.uptimeMillis();
            roundBriefing.resume(now);
            introSequence.resume(now);
            paused = false;
            invalidate();
            if ("intro".equals(screen)) {
                startIntroAmbience();
                handler.removeCallbacks(frameTick);
                handler.post(frameTick);
                return;
            }
            if (!"game".equals(screen)) return;
            if (animation != null && animationSuspendedAt != 0) {
                animation.startedAt += SystemClock.uptimeMillis() - animationSuspendedAt;
                animationSuspendedAt = 0;
            }
            if (!state.gameOver || wallImpactStartedAt != 0) {
                handler.removeCallbacks(frameTick);
                handler.post(frameTick);
                if (!state.gameOver && animation == null && "rival".equals(state.turn)) {
                    scheduleAi();
                }
                if (!state.gameOver && animation == null && "reload".equals(state.turn)) {
                    scheduleReload();
                }
            }
        }

        void pause() {
            long now = SystemClock.uptimeMillis();
            roundBriefing.pause(now);
            introSequence.pause(now);
            paused = true;
            if (animation != null && animationSuspendedAt == 0) {
                animationSuspendedAt = SystemClock.uptimeMillis();
            }
            handler.removeCallbacksAndMessages(null);
            toneGenerator.stopTone();
            stopIntroAudio();
            aiThinking = false;
            saveGameSnapshot();
        }

        void release() {
            handler.removeCallbacksAndMessages(null);
            stopIntroAudio();
            toneGenerator.release();
            if (metalClangTrack != null) metalClangTrack.release();
            if (gunShotTrack != null) gunShotTrack.release();
            if (blankShotTrack != null) blankShotTrack.release();
            if (reloadTrack != null) reloadTrack.release();
            if (itemTrack != null) itemTrack.release();
            if (introAmbienceTrack != null) introAmbienceTrack.release();
            if (introCreakTrack != null) introCreakTrack.release();
            if (introStingerTrack != null) introStingerTrack.release();
            if (introFootstepsTrack != null) introFootstepsTrack.release();
            if (introBootTrack != null) introBootTrack.release();
            if (introTypingTrack != null) introTypingTrack.release();
            if (introGrowlTrack != null) introGrowlTrack.release();
            if (s1Scene != null && !s1Scene.isRecycled()) {
                s1Scene.recycle();
                s1Scene = null;
            }
        }

        private String text(String key) {
            if ("en".equals(language)) {
                switch (key) {
                    case "TITLE": return "ALFRED SHOT S2";
                    case "SUBTITLE": return "NIGHT SHIFT / MOBILE EDITION";
                    case "INTRO_FOREST": return "A LONE HOUSE WAITS DEEP IN THE FOREST.";
                    case "INTRO_HOUSE": return "THE DOOR CREAKS OPEN. YOU STEP INSIDE.";
                    case "INTRO_DESK": return "AN OLD MONITOR AND THINKPAD WAIT ON THE DESK.";
                    case "INTRO_PHOENIX": return "PHOENIX DIAGNOSTICS STARTS.";
                    case "INTRO_DEBIAN": return "DEBIAN LINUX XFCE IS BOOTING...";
                    case "INTRO_PASSWORD": return "A PASSWORD PROMPT BLINKS.";
                    case "INTRO_SEARCH": return "YOU SEARCH THE HOUSE AND FIND A PARROT USB.";
                    case "INTRO_PARROT": return "YOU PLUG IT IN. PARROT OS LOADS.";
                    case "INTRO_SIGNAL": return "YOU SEARCH FOR A STRANGE LOCAL SIGNAL...";
                    case "INTRO_PANIC": return "KERNEL PANIC. THE SCREEN GOES DEAD.";
                    case "INTRO_DOOR": return "THE DOOR SLAMS BEHIND YOU.";
                    case "INTRO_MONSTER": return "A YELLOWED FIGURE STANDS BESIDE YOU.";
                    case "INTRO_FALL": return "THE SCREEN PULLS YOU INSIDE.";
                    case "PLAY": return "ENTER THE WOODS";
                    case "MENU": return "MENU";
                    case "LANGUAGE": return "LANGUAGE";
                    case "SETTINGS": return "SETTINGS";
                    case "SYSTEM_STATUS": return "SYSTEM STATUS";
                    case "MENU_BADGE": return "SERVER ROOM // LOCAL SESSION";
                    case "ROOM_STATUS": return "ROOM STATUS";
                    case "PI5_NODE": return "PI 5 / EDGE NODE";
                    case "THINKPAD_NODE": return "THINKPAD / T480";
                    case "OFFLINE_READY": return "SYSTEMS READY  /  NETWORK DISABLED";
                    case "SOUND": return "SOUND";
                    case "ON": return "ON";
                    case "OFF": return "OFF";
                    case "HAPTICS": return "HAPTICS";
                    case "DIFFICULTY": return "RIVAL";
                    case "EASY": return "EASY";
                    case "NORMAL": return "NORMAL";
                    case "HARD": return "HARD";
                    case "CIGARETTE": return "CIGARETTE";
                    case "GLASS": return "MAGNIFYING GLASS";
                    case "HANDCUFFS": return "HANDCUFFS";
                    case "SAW": return "SAW";
                    case "BEER": return "BEER";
                    case "CIGARETTE_USED": return "HEALTH RESTORED";
                    case "GLASS_LIVE": return "MAGNIFIER: LIVE ROUND";
                    case "GLASS_BLANK": return "MAGNIFIER: BLANK ROUND";
                    case "HANDCUFFS_USED": return "RIVAL TURN SKIPPED";
                    case "SAW_USED": return "SAW ARMED — NEXT LIVE HIT DEALS 2 DAMAGE";
                    case "BEER_USED": return "BEER EJECTED THE NEXT ROUND";
                    case "ENGLISH": return "ENGLISH";
                    case "ESTONIAN": return "ESTONIAN";
                    case "BACK": return "BACK";
                    case "NEW_GAME": return "NEW GAME";
                    case "RESUME": return "BACK TO GAME";
                    case "ROUND": return "ROUND";
                    case "LOAD_CHECK": return "CHAMBER CHECK";
                    case "YOU": return "YOU";
                    case "RIVAL": return "RIVAL";
                    case "AIM_RIVAL": return "AIM AT RIVAL";
                    case "AIM_SELF": return "AIM AT YOURSELF";
                    case "SHELLS": return "SHELLS LEFT";
                    case "LIVE": return "LIVE";
                    case "READY": return "CHAMBER LOADED. YOUR TURN.";
                    case "DIRECT_HIT": return "DIRECT HIT!";
                    case "RIVAL_SELF_HIT": return "THE RIVAL HIT ITSELF.";
                    case "RIVAL_HIT_YOU": return "THE RIVAL HIT YOU!";
                    case "SELF_HIT": return "YOU HIT YOURSELF.";
                    case "BLANK_KEEP": return "CLICK. EMPTY ROUND — YOUR TURN.";
                    case "BLANK_RIVAL_KEEP": return "CLICK. THE RIVAL KEEPS ITS TURN.";
                    case "RIVAL_BLANK": return "THE RIVAL FIRED A BLANK.";
                    case "PLAYER_BLANK": return "CLICK. EMPTY ROUND.";
                    case "PLAYER_REACH": return "YOU REACH FOR THE GUN...";
                    case "PLAYER_AIM_RIVAL": return "YOU AIM AT THE RIVAL...";
                    case "PLAYER_AIM_SELF": return "YOU AIM AT YOURSELF...";
                    case "PLAYER_FIRE_RIVAL": return "YOU FIRE AT THE RIVAL!";
                    case "PLAYER_FIRE_SELF": return "YOU FIRE AT YOURSELF!";
                    case "RIVAL_REACH": return "THE RIVAL REACHES FOR THE GUN...";
                    case "RIVAL_AIM_PLAYER": return "THE RIVAL AIMS AT YOU...";
                    case "RIVAL_AIM_SELF": return "THE RIVAL AIMS AT ITSELF...";
                    case "RIVAL_FIRE_PLAYER": return "THE RIVAL FIRES AT YOU!";
                    case "RIVAL_FIRE_SELF": return "THE RIVAL FIRES AT ITSELF!";
                    case "HIT_RIVAL": return "HIT! THE RIVAL FLIES BACK!";
                    case "RELOADING": return "RELOADING CHAMBER...";
                    case "RELOADED": return "NEW CHAMBER. YOUR TURN.";
                    case "RIVAL_TURN": return "THE RIVAL IS THINKING...";
                    case "WIN": return "SHIFT SURVIVED";
                    case "LOSE": return "SHIFT OVER";
                    case "RESTART": return "PLAY AGAIN";
                    case "CHOOSE_LANGUAGE": return "SELECT LANGUAGE";
                    case "TAP_TO_SELECT": return "TAP TO SELECT";
                    default: return key;
                }
            }
            switch (key) {
                case "TITLE": return "ALFRED SHOT S2";
                case "SUBTITLE": return "ÖÖVAHETUS / TELEFONIVERSIOON";
                case "INTRO_FOREST": return "SÜGAVAL METSAS OOTAB ÜKSIK MAJA.";
                case "INTRO_HOUSE": return "UKS KÄÄKSUB LAHTI. ASTUD SISSE.";
                case "INTRO_DESK": return "LAUAL OOTAVAD VANA MONITOR JA THINKPAD.";
                case "INTRO_PHOENIX": return "KÄIVITUB PHOENIXI DIAGNOSTIKA.";
                case "INTRO_DEBIAN": return "LAADIB DEBIAN LINUX XFCE...";
                case "INTRO_PASSWORD": return "EKRAANIL VILGUB PAROOLIPÄRING.";
                case "INTRO_SEARCH": return "OTSID MAJAST JA LEIAD PARROT USB-MÄLUPULGA.";
                case "INTRO_PARROT": return "ÜHENDAD SELLE. PARROT OS LAADIB.";
                case "INTRO_SIGNAL": return "OTSID KOHALIKUST ARVUTIST KUMMALIST SIGNAALI...";
                case "INTRO_PANIC": return "KERNEL PANIC. EKRAAN KUSTUB.";
                case "INTRO_DOOR": return "UKS PAUKUB SU SELJA TAGA.";
                case "INTRO_MONSTER": return "KOLLATU KUJU ILMUB SU KÕRVALE.";
                case "INTRO_FALL": return "EKRAAN TÕMBAB SU ENDA SISSE.";
                case "PLAY": return "MINE METSA";
                case "MENU": return "MENÜÜ";
                case "LANGUAGE": return "KEEL";
                case "SETTINGS": return "SEADED";
                case "SYSTEM_STATUS": return "SÜSTEEMI OLEK";
                case "MENU_BADGE": return "SERVERIRUUM // KOHALIK MÄNG";
                case "ROOM_STATUS": return "RUUMI OLEK";
                case "PI5_NODE": return "PI 5 / SERVERSÕLM";
                case "THINKPAD_NODE": return "THINKPAD / T480";
                case "OFFLINE_READY": return "SÜSTEEM TÖÖTAB  /  VÕRK PUUDUB";
                case "SOUND": return "HELI";
                case "ON": return "SEES";
                case "OFF": return "VÄLJAS";
                case "HAPTICS": return "VIBRATSIOON";
                case "DIFFICULTY": return "VASTANE";
                case "EASY": return "KERGE";
                case "NORMAL": return "TAVALINE";
                case "HARD": return "RASKE";
                case "CIGARETTE": return "SIGARETT";
                case "GLASS": return "SUURENDUSKLAAS";
                case "HANDCUFFS": return "KÄERAUDAD";
                case "SAW": return "SAAG";
                case "BEER": return "ÕLU";
                case "CIGARETTE_USED": return "ELUD TÄIENEVAD";
                case "GLASS_LIVE": return "GLAAS: PÄRIS PADRUN";
                case "GLASS_BLANK": return "GLAAS: TÜHI PADRUN";
                case "HANDCUFFS_USED": return "VASTASE KORD JÄÄB VAHELE";
                case "SAW_USED": return "SAAG VALMIS — JÄRGMINE PÄRIS TABAMUS ANNAB 2";
                case "BEER_USED": return "ÕLU EEMALDAS PADRUNI";
                case "ENGLISH": return "INGLISE";
                case "ESTONIAN": return "EESTI";
                case "BACK": return "TAGASI";
                case "NEW_GAME": return "UUS MÄNG";
                case "RESUME": return "TAGASI MÄNGU";
                case "ROUND": return "VOOR";
                case "LOAD_CHECK": return "LAADUNGI KONTROLL";
                case "YOU": return "SINA";
                case "RIVAL": return "VASTANE";
                case "AIM_RIVAL": return "SIHI VASTAST";
                case "AIM_SELF": return "SIHI ENNAST";
                case "SHELLS": return "PADRUNEID";
                case "LIVE": return "PÄRIS";
                case "BLANK": return "TÜHI";
                case "READY": return "PADRUNID LAETUD. SINU KORD.";
                case "DIRECT_HIT": return "TÄISTABAMUS!";
                case "RIVAL_SELF_HIT": return "VASTANE TABAS ENNAST.";
                case "RIVAL_HIT_YOU": return "VASTANE TABAS SIND!";
                case "SELF_HIT": return "TABASID ENNAST.";
                case "BLANK_KEEP": return "KLÕPS. TÜHI PADRUN — SINU KORD.";
                case "BLANK_RIVAL_KEEP": return "KLÕPS. VASTANE SAAB UUESTI.";
                case "RIVAL_BLANK": return "VASTANE TULISTAS TÜHJA.";
                case "PLAYER_BLANK": return "KLÕPS. TÜHI PADRUN.";
                case "PLAYER_REACH": return "HAARAD RELVA...";
                case "PLAYER_AIM_RIVAL": return "SIHID VASTAST...";
                case "PLAYER_AIM_SELF": return "SIHID ENNAST...";
                case "PLAYER_FIRE_RIVAL": return "TULISTAD VASTAST!";
                case "PLAYER_FIRE_SELF": return "TULISTAD ENNAST!";
                case "RIVAL_REACH": return "VASTANE HAARAB RELVA...";
                case "RIVAL_AIM_PLAYER": return "VASTANE SIHIB SIND...";
                case "RIVAL_AIM_SELF": return "VASTANE SIHIB ENNAST...";
                case "RIVAL_FIRE_PLAYER": return "VASTANE TULISTAB SIND!";
                case "RIVAL_FIRE_SELF": return "VASTANE TULISTAB ENNAST!";
                case "HIT_RIVAL": return "TABAMUS! VASTANE LENDAB EEMALE!";
                case "RELOADING": return "LAEN UUSI PADRUNEID...";
                case "RELOADED": return "UUS LAADUNG. SINU KORD.";
                case "RIVAL_TURN": return "VASTANE MÕTLEB...";
                case "WIN": return "ÖÖVAHETUS ÜLE ELATUD";
                case "LOSE": return "ÖÖVAHETUS LÄBI";
                case "RESTART": return "MÄNGI UUESTI";
                case "CHOOSE_LANGUAGE": return "VALI KEEL";
                case "TAP_TO_SELECT": return "PUUDUTA VALIKUKS";
                default: return key;
            }
        }

        @Override
        protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
            super.onSizeChanged(width, height, oldWidth, oldHeight);
            if (width > 0 && height > 0) {
                screenTransform = new ScreenTransform(width, height);
                loadSceneBitmap(width, height);
            }
        }

        private void loadSceneBitmap(int width, int height) {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(getResources(),
                    R.drawable.alfred_shot_s1_scene, bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw new IllegalStateException("Unable to read the S2 background image");
            }

            int targetWidth = Math.max(1,
                    Math.round(ScreenTransform.GAME_WIDTH * screenTransform.scale));
            int targetHeight = Math.max(1,
                    Math.round(ScreenTransform.GAME_HEIGHT * screenTransform.scale));
            if (s1Scene != null && s1Scene.getWidth() >= targetWidth
                    && s1Scene.getHeight() >= targetHeight) {
                return;
            }
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = BitmapSampling.inSampleSize(
                    bounds.outWidth, bounds.outHeight, targetWidth, targetHeight);
            Bitmap decoded = BitmapFactory.decodeResource(
                    getResources(), R.drawable.alfred_shot_s1_scene, options);
            if (decoded == null) {
                throw new IllegalStateException("Unable to load the S2 background image");
            }
            Bitmap previous = s1Scene;
            s1Scene = decoded;
            if (previous != null && !previous.isRecycled()) {
                previous.recycle();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (getWidth() == 0 || getHeight() == 0 || s1Scene == null) return;
            drawBackdrop(canvas);
            canvas.save();
            canvas.translate(screenTransform.offsetX, screenTransform.offsetY);
            canvas.scale(screenTransform.scaleX, screenTransform.scaleY);
            if ("intro".equals(screen)) {
                drawIntro(canvas);
            } else {
                drawS1Scene(canvas);
                if ("game".equals(screen)) drawGame(canvas);
                else {
                    drawServerRoomDetails(canvas);
                    drawMenu(canvas);
                }
            }
            canvas.restore();
        }

        private void drawIntro(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            int scene = introSequence.scene(now);
            float progress = introSequence.sceneProgress(now);
            canvas.save();
            float shakeStrength = scene == IntroSequence.DOOR_SLAM && progress < 0.35f
                    ? (1 - progress / 0.35f) * 5
                    : scene == IntroSequence.KERNEL_PANIC ? 2.6f
                    : scene == IntroSequence.MONSTER ? 1.5f : 0;
            if (shakeStrength > 0) {
                float shake = (float) Math.sin(now / 19.0) * shakeStrength;
                canvas.translate(shake, -shake * 0.35f);
            }

            if (scene == IntroSequence.FOREST || scene == IntroSequence.HOUSE) {
                canvas.save();
                float cameraZoom = 1 + (scene == IntroSequence.FOREST ? 0.1f : 0.14f)
                        * progress;
                canvas.scale(cameraZoom, cameraZoom, 450, 310);
                drawIntroForest(canvas);
                if (scene == IntroSequence.FOREST) {
                    drawCabin(canvas, 650, 453, 0.58f + 0.08f * progress, false);
                } else {
                    drawCabin(canvas, 598, 480, 1 + 0.08f * progress, true);
                }
                canvas.restore();
            } else {
                drawIntroRoom(canvas, scene, progress);
                if (scene == IntroSequence.MONSTER) {
                    drawOldFigure(canvas, progress);
                    drawMonsterSpeech(canvas);
                } else if (scene == IntroSequence.FALL) {
                    drawFallingIntoScreen(canvas, progress);
                }
            }
            canvas.restore();

            drawIntroAtmosphere(canvas, scene, progress, now);
            drawIntroProgress(canvas, scene, progress);
            drawIntroCaption(canvas, scene);
            drawIntroSkipButton(canvas);
        }

        private void drawIntroAtmosphere(Canvas canvas, int scene, float progress, long now) {
            introVignettePaint.setShader(introVignette);
            canvas.drawRect(0, 0, 900, 620, introVignettePaint);
            introVignettePaint.setShader(null);

            if (scene == IntroSequence.KERNEL_PANIC && (now / 125) % 5 == 0) {
                rect(canvas, 0, 0, 900, 620, 0x31a3130d);
            } else if (scene == IntroSequence.MONSTER) {
                int alpha = 18 + (int) (18 * (0.5 + 0.5 * Math.sin(now / 170.0)));
                rect(canvas, 0, 0, 900, 620, (alpha << 24) | 0x00210805);
            } else if (scene == IntroSequence.FALL && progress > 0.72f) {
                int alpha = (int) (26 * (progress - 0.72f) / 0.28f);
                rect(canvas, 0, 0, 900, 620, (alpha << 24) | 0x00040a08);
            }
        }

        private void drawIntroForest(Canvas canvas) {
            rect(canvas, 0, 0, 900, 620, 0xff09100f);
            rect(canvas, 0, 0, 900, 340, 0xff111c1b);
            circle(canvas, 724, 94, 31, 0xffc7bd98);
            circle(canvas, 737, 82, 27, 0xff111c1b);
            for (int star = 0; star < 22; star++) {
                float x = 35 + (star * 137) % 835;
                float y = 31 + (star * 61) % 180;
                circle(canvas, x, y, star % 5 == 0 ? 1.5f : 0.8f,
                        star % 3 == 0 ? 0xff9ca895 : 0xff6d7b70);
            }
            drawIntroPine(canvas, 35, 430, 1.2f);
            drawIntroPine(canvas, 175, 405, 0.9f);
            drawIntroPine(canvas, 790, 415, 1.05f);
            drawIntroPine(canvas, 885, 450, 1.25f);
            drawIntroPine(canvas, 285, 468, 0.72f);
            drawIntroPine(canvas, 720, 470, 0.78f);
            Path ground = new Path();
            ground.moveTo(0, 432);
            ground.quadTo(240, 397, 456, 441);
            ground.quadTo(690, 480, 900, 420);
            ground.lineTo(900, 620);
            ground.lineTo(0, 620);
            ground.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff141e19);
            canvas.drawPath(ground, paint);
            Path trail = new Path();
            trail.moveTo(348, 620);
            trail.lineTo(552, 620);
            trail.lineTo(482, 432);
            trail.lineTo(418, 432);
            trail.close();
            paint.setColor(0xff24251d);
            canvas.drawPath(trail, paint);
            line(canvas, 450, 610, 450, 440, 0xff414033, 2);
            for (int mark = 0; mark < 4; mark++) {
                float y = 470 + mark * 38;
                line(canvas, 429 - mark * 7, y, 471 + mark * 7, y,
                        0xff34352c, 2);
            }
            rect(canvas, 0, 518, 900, 620, 0x221f3028);
        }

        private void drawIntroPine(Canvas canvas, float x, float baseY, float scale) {
            canvas.save();
            canvas.translate(x, baseY);
            canvas.scale(scale, scale);
            Path pine = new Path();
            pine.moveTo(0, -315);
            pine.lineTo(-53, -208);
            pine.lineTo(-27, -216);
            pine.lineTo(-88, -104);
            pine.lineTo(-48, -118);
            pine.lineTo(-113, 0);
            pine.lineTo(112, 0);
            pine.lineTo(49, -118);
            pine.lineTo(88, -104);
            pine.lineTo(28, -216);
            pine.lineTo(54, -208);
            pine.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff0a1210);
            canvas.drawPath(pine, paint);
            rect(canvas, -8, -30, 8, 0, 0xff1d2018);
            line(canvas, -35, -175, 36, -175, 0xff25352b, 2);
            canvas.restore();
        }

        private void drawCabin(Canvas canvas, float centerX, float baseline,
                               float scale, boolean doorOpen) {
            canvas.save();
            canvas.translate(centerX, baseline);
            canvas.scale(scale, scale);
            Path frontRoof = new Path();
            frontRoof.moveTo(-162, -199);
            frontRoof.lineTo(0, -305);
            frontRoof.lineTo(98, -260);
            frontRoof.lineTo(98, -199);
            frontRoof.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff171713);
            canvas.drawPath(frontRoof, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);
            paint.setColor(0xff504638);
            canvas.drawPath(frontRoof, paint);
            paint.setStyle(Paint.Style.FILL);
            Path sideRoof = new Path();
            sideRoof.moveTo(0, -305);
            sideRoof.lineTo(162, -220);
            sideRoof.lineTo(132, -199);
            sideRoof.lineTo(98, -260);
            sideRoof.close();
            paint.setColor(0xff211e18);
            canvas.drawPath(sideRoof, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(0xff504638);
            canvas.drawPath(sideRoof, paint);
            paint.setStyle(Paint.Style.FILL);
            Path frontWall = new Path();
            frontWall.moveTo(-132, -204);
            frontWall.lineTo(98, -204);
            frontWall.lineTo(98, 0);
            frontWall.lineTo(-132, 0);
            frontWall.close();
            paint.setColor(0xff393125);
            canvas.drawPath(frontWall, paint);
            Path sideWall = new Path();
            sideWall.moveTo(98, -204);
            sideWall.lineTo(132, -220);
            sideWall.lineTo(132, -14);
            sideWall.lineTo(98, 0);
            sideWall.close();
            paint.setColor(0xff29251e);
            canvas.drawPath(sideWall, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff6b5b43);
            canvas.drawPath(frontWall, paint);
            canvas.drawPath(sideWall, paint);
            paint.setStyle(Paint.Style.FILL);
            rect(canvas, -94, -164, -42, -105, 0xffc48a45, 0xff171b17, 4);
            rect(canvas, -88, -157, -48, -111, 0xffd0ad70);
            line(canvas, -68, -164, -68, -105, 0xff3d3021, 3);
            line(canvas, -94, -135, -42, -135, 0xff3d3021, 3);
            line(canvas, -121, -175, 87, -175, 0xff514638, 2);
            line(canvas, -121, -128, -105, -128, 0xff514638, 1);
            line(canvas, -121, -79, -105, -79, 0xff514638, 1);
            if (doorOpen) {
                Path door = new Path();
                door.moveTo(20, 0);
                door.lineTo(20, -119);
                door.lineTo(82, -145);
                door.lineTo(82, -14);
                door.lineTo(70, 0);
                door.close();
                paint.setColor(0xff090c0b);
                canvas.drawPath(door, paint);
                line(canvas, 21, -118, 79, -143, 0xff927d5b, 2);
                circle(canvas, 68, -69, 3, 0xffd0ad70);
            } else {
                Path door = new Path();
                door.moveTo(20, 0);
                door.lineTo(20, -119);
                door.lineTo(82, -145);
                door.lineTo(82, -14);
                door.lineTo(70, 0);
                door.close();
                paint.setColor(0xff28231c);
                canvas.drawPath(door, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);
                paint.setColor(0xff9b835a);
                canvas.drawPath(door, paint);
                paint.setStyle(Paint.Style.FILL);
                circle(canvas, 70, -61, 3, 0xffd0ad70);
            }
            Path porch = new Path();
            porch.moveTo(-147, -5);
            porch.lineTo(104, -5);
            porch.lineTo(154, 12);
            porch.lineTo(-169, 12);
            porch.close();
            paint.setColor(0xff211d16);
            canvas.drawPath(porch, paint);
            canvas.restore();
        }

        private void drawIntroRoom(Canvas canvas, int scene, float progress) {
            float zoom;
            if (scene == IntroSequence.FALL) {
                zoom = 1 + progress * 1.15f;
            } else if (scene == IntroSequence.MONSTER) {
                zoom = 1.03f + progress * 0.15f;
            } else if (scene == IntroSequence.DESK
                    || scene == IntroSequence.SIGNAL_SEARCH) {
                zoom = 1.02f + progress * 0.08f;
            } else if (scene == IntroSequence.KERNEL_PANIC) {
                zoom = 1.01f + progress * 0.06f;
            } else {
                zoom = 1.02f + progress * 0.03f;
            }
            float panX = scene == IntroSequence.SEARCH_PARROT ? progress * 62
                    : scene == IntroSequence.MONSTER ? progress * 52 : 0;
            canvas.save();
            canvas.translate(450 + panX, 280);
            canvas.scale(zoom, zoom);
            canvas.translate(-450, -280);

            rect(canvas, 0, 0, 900, 620, 0xff101311);
            Path ceiling = new Path();
            ceiling.moveTo(0, 0);
            ceiling.lineTo(900, 0);
            ceiling.lineTo(652, 104);
            ceiling.lineTo(248, 104);
            ceiling.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff171b18);
            canvas.drawPath(ceiling, paint);

            Path leftWall = new Path();
            leftWall.moveTo(0, 0);
            leftWall.lineTo(248, 104);
            leftWall.lineTo(248, 386);
            leftWall.lineTo(0, 620);
            leftWall.close();
            paint.setColor(0xff25271f);
            canvas.drawPath(leftWall, paint);
            Path backWall = new Path();
            backWall.moveTo(248, 104);
            backWall.lineTo(652, 104);
            backWall.lineTo(652, 386);
            backWall.lineTo(248, 386);
            backWall.close();
            paint.setColor(0xff292a23);
            canvas.drawPath(backWall, paint);
            Path rightWall = new Path();
            rightWall.moveTo(652, 104);
            rightWall.lineTo(900, 0);
            rightWall.lineTo(900, 620);
            rightWall.lineTo(652, 386);
            rightWall.close();
            paint.setColor(0xff1d211e);
            canvas.drawPath(rightWall, paint);
            Path floor = new Path();
            floor.moveTo(0, 620);
            floor.lineTo(900, 620);
            floor.lineTo(652, 386);
            floor.lineTo(248, 386);
            floor.close();
            paint.setColor(0xff171914);
            canvas.drawPath(floor, paint);
            for (int seam = 0; seam < 7; seam++) {
                float x = seam * 150;
                line(canvas, 450, 387, x, 620, 0xff2a2a23, 2);
            }
            for (int seam = 0; seam < 4; seam++) {
                float depth = 420 + seam * 48;
                float halfWidth = 210 + seam * 52;
                line(canvas, 450 - halfWidth, depth, 450 + halfWidth, depth,
                        0xff24251f, 1);
            }
            for (int board = 0; board < 5; board++) {
                float y = 132 + board * 48;
                line(canvas, 255, y, 645, y, 0xff39392f, 1);
            }

            boolean doorOpen = scene >= IntroSequence.SEARCH_PARROT;
            Path doorway = new Path();
            doorway.moveTo(28, 198);
            doorway.lineTo(216, 152);
            doorway.lineTo(216, 418);
            doorway.lineTo(28, 490);
            doorway.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff100f0d);
            canvas.drawPath(doorway, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(5);
            paint.setColor(0xff66583f);
            canvas.drawPath(doorway, paint);
            paint.setStyle(Paint.Style.FILL);
            if (doorOpen) {
                Path openDoor = new Path();
                openDoor.moveTo(46, 206);
                openDoor.lineTo(182, 175);
                openDoor.lineTo(159, 407);
                openDoor.lineTo(46, 449);
                openDoor.close();
                paint.setColor(0xff343024);
                canvas.drawPath(openDoor, paint);
                line(canvas, 52, 211, 176, 183, 0xff8a7651, 2);
                circle(canvas, 151, 298, 3, GOLD);
            } else {
                Path closedDoor = new Path();
                closedDoor.moveTo(45, 205);
                closedDoor.lineTo(199, 166);
                closedDoor.lineTo(199, 425);
                closedDoor.lineTo(45, 451);
                closedDoor.close();
                paint.setColor(0xff302c22);
                canvas.drawPath(closedDoor, paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);
                paint.setColor(0xff796849);
                canvas.drawPath(closedDoor, paint);
                paint.setStyle(Paint.Style.FILL);
                circle(canvas, 177, 300, 3, GOLD);
            }
            Path sideWindow = new Path();
            sideWindow.moveTo(737, 140);
            sideWindow.lineTo(858, 98);
            sideWindow.lineTo(858, 292);
            sideWindow.lineTo(737, 257);
            sideWindow.close();
            paint.setColor(0xff111a19);
            canvas.drawPath(sideWindow, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4);
            paint.setColor(0xff726449);
            canvas.drawPath(sideWindow, paint);
            paint.setStyle(Paint.Style.FILL);
            text(canvas, "FOREST", 798, 162, 8, 0xff7c917d, true);
            line(canvas, 747, 235, 777, 180, 0xff35443a, 4);
            line(canvas, 777, 180, 841, 244, 0xff35443a, 5);

            drawIntroBookshelf(canvas);
            drawIntroDesk(canvas);
            drawOldComputer(canvas, scene, progress);
            drawIntroThinkPad(canvas);

            if (scene == IntroSequence.SEARCH_PARROT) {
                drawParrotUsb(canvas, 160, 323);
                text(canvas, "FOUND", 158, 300, 7, GOLD, true);
            }
            canvas.restore();
        }

        private void drawIntroBookshelf(Canvas canvas) {
            rect(canvas, 75, 235, 206, 347, 0xff1a1b16, 0xff6b5b43, 2);
            line(canvas, 76, 274, 205, 274, 0xff927d5b, 3);
            line(canvas, 76, 311, 205, 311, 0xff927d5b, 3);
            rect(canvas, 86, 245, 100, 270, 0xff6a382d);
            rect(canvas, 105, 239, 119, 270, 0xff46604b);
            rect(canvas, 125, 249, 137, 270, 0xff877347);
            rect(canvas, 144, 242, 159, 270, 0xff344d48);
            rect(canvas, 166, 246, 183, 270, 0xff76503d);
            rect(canvas, 89, 282, 105, 308, 0xff42583f);
            rect(canvas, 111, 280, 129, 308, 0xff7b5940);
            rect(canvas, 135, 286, 151, 308, 0xff485c67);
            rect(canvas, 158, 279, 177, 308, 0xff755344);
        }

        private void drawParrotUsb(Canvas canvas, float x, float y) {
            rect(canvas, x - 18, y - 6, x + 23, y + 7, 0xff345344, 0xffc0b17a, 1);
            rect(canvas, x + 16, y - 3, x + 29, y + 4, 0xffa89b77);
            circle(canvas, x - 7, y, 4, 0xff8bc4af);
            circle(canvas, x - 5, y - 1, 1, 0xff101615);
            text(canvas, "PARROT", x + 7, y + 3, 4, TEXT, true);
        }

        private void drawIntroDesk(Canvas canvas) {
            Path desk = new Path();
            desk.moveTo(258, 370);
            desk.lineTo(642, 370);
            desk.lineTo(826, 454);
            desk.lineTo(74, 454);
            desk.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff4a3828);
            canvas.drawPath(desk, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(0xff9a7951);
            canvas.drawPath(desk, paint);
            paint.setStyle(Paint.Style.FILL);
            Path apron = new Path();
            apron.moveTo(74, 454);
            apron.lineTo(826, 454);
            apron.lineTo(768, 513);
            apron.lineTo(132, 513);
            apron.close();
            paint.setColor(0xff30271d);
            canvas.drawPath(apron, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff6b573c);
            canvas.drawPath(apron, paint);
            paint.setStyle(Paint.Style.FILL);
            Path leftLeg = new Path();
            leftLeg.moveTo(144, 513);
            leftLeg.lineTo(174, 513);
            leftLeg.lineTo(192, 603);
            leftLeg.lineTo(150, 603);
            leftLeg.close();
            Path rightLeg = new Path();
            rightLeg.moveTo(738, 513);
            rightLeg.lineTo(767, 513);
            rightLeg.lineTo(755, 603);
            rightLeg.lineTo(714, 603);
            rightLeg.close();
            paint.setColor(0xff28241d);
            canvas.drawPath(leftLeg, paint);
            canvas.drawPath(rightLeg, paint);
            line(canvas, 112, 443, 788, 443, 0xffc1a473, 2);
            line(canvas, 183, 478, 718, 478, 0xff4b3b2a, 2);
        }

        private void drawOldComputer(Canvas canvas, int scene, float progress) {
            Path monitorTop = new Path();
            monitorTop.moveTo(288, 164);
            monitorTop.lineTo(608, 164);
            monitorTop.lineTo(632, 182);
            monitorTop.lineTo(311, 182);
            monitorTop.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff51564d);
            canvas.drawPath(monitorTop, paint);
            Path monitorSide = new Path();
            monitorSide.moveTo(608, 164);
            monitorSide.lineTo(632, 182);
            monitorSide.lineTo(632, 367);
            monitorSide.lineTo(608, 386);
            monitorSide.close();
            paint.setColor(0xff202522);
            canvas.drawPath(monitorSide, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff806f50);
            canvas.drawPath(monitorTop, paint);
            canvas.drawPath(monitorSide, paint);
            paint.setStyle(Paint.Style.FILL);
            rect(canvas, 288, 164, 608, 386, 0xff313632, 0xffa28a62, 3);
            Path bezel = new Path();
            bezel.moveTo(302, 179);
            bezel.lineTo(594, 179);
            bezel.lineTo(587, 350);
            bezel.lineTo(308, 350);
            bezel.close();
            paint.setColor(0xff080d0c);
            canvas.drawPath(bezel, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff737b70);
            canvas.drawPath(bezel, paint);
            paint.setStyle(Paint.Style.FILL);
            rect(canvas, 312, 189, 584, 340, 0xff0a1512);
            Path glassGlint = new Path();
            glassGlint.moveTo(320, 192);
            glassGlint.lineTo(390, 192);
            glassGlint.lineTo(356, 338);
            glassGlint.lineTo(320, 338);
            glassGlint.close();
            paint.setColor(0x0affffff);
            canvas.drawPath(glassGlint, paint);
            rect(canvas, 314, 341, 582, 347, 0xff202723);
            circle(canvas, 580, 359, 4, scene >= IntroSequence.PHOENIX ? MINT : 0xff3c4540);
            rect(canvas, 418, 386, 478, 411, 0xff252a26, 0xff837354, 2);
            rect(canvas, 386, 411, 510, 420, 0xff292e2a, 0xff837354);
            for (int slot = 0; slot < 7; slot++) {
                line(canvas, 319 + slot * 37, 354, 339 + slot * 37, 354,
                        0xff535c54, 2);
            }

            if (scene == IntroSequence.DESK) {
                text(canvas, "NO SIGNAL", 448, 254, 15, 0xff728678, true);
                rect(canvas, 322, 281, 326, 286, MINT);
            } else if (scene == IntroSequence.PHOENIX) {
                text(canvas, "PHOENIX DIAGNOSTICS", 448, 211, 10, MINT, true);
                text(canvas, "SYSTEM CHECK   PASS", 326, 235, 7, TEXT, true, true);
                text(canvas, "MEMORY TEST    PASS", 326, 251, 7, TEXT, true, true);
                text(canvas, "STORAGE        FOUND", 326, 267, 7, TEXT, true, true);
                text(canvas, "BOOT DEVICE    READY", 326, 283, 7, GOLD, true, true);
                drawProgressBar(canvas, 326, 306, 240, progress);
            } else if (scene == IntroSequence.DEBIAN) {
                text(canvas, "Debian GNU/Linux", 448, 220, 13, TEXT, true);
                text(canvas, "XFCE SESSION STARTING", 448, 247, 8, MINT, true);
                text(canvas, "Loading local desktop...", 448, 277, 7, MUTED, false);
                drawProgressBar(canvas, 336, 300, 220, progress);
            } else if (scene == IntroSequence.PASSWORD) {
                text(canvas, "Debian GNU/Linux", 448, 220, 12, TEXT, true);
                text(canvas, "night-house login", 448, 247, 8, MINT, true);
                text(canvas, "Password:  ********", 448, 278, 8, TEXT, false);
                rect(canvas, 330, 293, 334 + progress * 60, 296, MINT);
            } else if (scene == IntroSequence.PARROT_BOOT) {
                drawParrotDesktop(canvas, progress);
            } else if (scene == IntroSequence.SIGNAL_SEARCH) {
                drawParrotDesktop(canvas, 1);
                rect(canvas, 350, 213, 557, 319, 0xf0121917, 0xff78937d);
                rect(canvas, 350, 213, 557, 230, 0xff34463a);
                text(canvas, "LOCAL SIGNAL SEARCH", 453, 225, 7, TEXT, true);
                text(canvas, "SEARCHING HOUSE FILES...", 364, 251, 6, MINT, true, true);
                text(canvas, "ECHO DETECTED: BASEMENT", 364, 271, 6, GOLD, true, true);
                text(canvas, "SOURCE: LOCAL / OFFLINE", 364, 290, 6, MUTED, false, true);
            } else if (scene >= IntroSequence.KERNEL_PANIC) {
                rect(canvas, 312, 189, 584, 340, 0xff180a0a);
                text(canvas, "KERNEL PANIC", 448, 231, 15, 0xffe59b86, true);
                text(canvas, "SYSTEM HALTED", 448, 258, 8, TEXT, true);
                text(canvas, "LOCAL SESSION LOST", 448, 281, 7, 0xffcf7969, true);
                if (scene == IntroSequence.FALL) {
                    circle(canvas, 448, 307, 7 + progress * 28, 0xff72d0ae);
                    circle(canvas, 448, 307, 3 + progress * 14, 0xffd8ead8);
                }
            }
            text(canvas, "CRT / 1998", 448, 378, 6, 0xffc1a473, true);
        }

        private void drawProgressBar(Canvas canvas, float x, float y,
                                     float width, float progress) {
            rect(canvas, x, y, x + width, y + 7, 0xff131a17, 0xff637568);
            rect(canvas, x + 2, y + 2, x + 2 + (width - 4) * progress,
                    y + 5, 0xff8bc4af);
        }

        private void drawParrotDesktop(Canvas canvas, float progress) {
            rect(canvas, 312, 189, 584, 340, 0xff24392e);
            rect(canvas, 312, 189, 584, 205, 0xff111815);
            text(canvas, "PARROT OS", 326, 201, 7, 0xffa9d8bd, true, true);
            circle(canvas, 455, 254, 34, 0xff4e8063);
            circle(canvas, 455, 254, 25, 0xff1f392b);
            Path beak = new Path();
            beak.moveTo(455, 249);
            beak.lineTo(477, 255);
            beak.lineTo(455, 262);
            beak.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffd0ad70);
            canvas.drawPath(beak, paint);
            text(canvas, "DESKTOP READY", 448, 305, 7, TEXT, true);
            rect(canvas, 316, 323, 580, 339, 0xff111815);
            text(canvas, "MENU   FILES   SYSTEM", 327, 334, 5, MINT, true, true);
            rect(canvas, 322, 213, 324 + progress * 100, 216, 0xff8bc4af);
        }

        private void drawIntroThinkPad(Canvas canvas) {
            Path lid = new Path();
            lid.moveTo(637, 260);
            lid.lineTo(789, 270);
            lid.lineTo(782, 371);
            lid.lineTo(637, 371);
            lid.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff111615);
            canvas.drawPath(lid, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xffa28a62);
            canvas.drawPath(lid, paint);
            paint.setStyle(Paint.Style.FILL);
            Path display = new Path();
            display.moveTo(646, 269);
            display.lineTo(780, 278);
            display.lineTo(774, 357);
            display.lineTo(646, 357);
            display.close();
            paint.setColor(0xff101b18);
            canvas.drawPath(display, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(0xff59675f);
            canvas.drawPath(display, paint);
            paint.setStyle(Paint.Style.FILL);
            text(canvas, "LENOVO", 713, 291, 7, MUTED, true);
            text(canvas, "THINKPAD", 713, 313, 12, TEXT, true);
            text(canvas, "T480", 713, 334, 7, MINT, true);
            circle(canvas, 765, 311, 2, RED);
            Path base = new Path();
            base.moveTo(637, 373);
            base.lineTo(789, 373);
            base.lineTo(814, 391);
            base.lineTo(612, 391);
            base.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff282e2a);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(0xffa28a62);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int key = 0; key < 12; key++) {
                rect(canvas, 632 + key * 13, 376, 640 + key * 13, 379, 0xff69736c);
            }
            circle(canvas, 710, 384, 2, RED);
        }

        private void drawOldFigure(Canvas canvas, float progress) {
            canvas.save();
            float lunge = Math.min(1, progress * 1.5f);
            canvas.translate(198 + lunge * 42, 350);
            canvas.scale(1 + lunge * 0.18f, 1 + lunge * 0.18f);
            canvas.translate(-198, -350);
            Path coat = new Path();
            coat.moveTo(145, 470);
            coat.lineTo(157, 345);
            coat.lineTo(178, 318);
            coat.lineTo(216, 318);
            coat.lineTo(239, 349);
            coat.lineTo(252, 470);
            coat.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff625a37);
            canvas.drawPath(coat, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(0xff9f8c58);
            canvas.drawPath(coat, paint);
            paint.setStyle(Paint.Style.FILL);
            circle(canvas, 198, 288, 38, 0xffb09a66);
            Path hair = new Path();
            hair.moveTo(162, 292);
            hair.lineTo(157, 265);
            hair.lineTo(174, 245);
            hair.lineTo(193, 252);
            hair.lineTo(212, 243);
            hair.lineTo(237, 267);
            hair.lineTo(230, 296);
            hair.lineTo(220, 277);
            hair.lineTo(205, 269);
            hair.lineTo(184, 277);
            hair.close();
            paint.setColor(0xff383a31);
            canvas.drawPath(hair, paint);
            oval(canvas, 166, 276, 195, 300, 0xff1a1711);
            oval(canvas, 201, 276, 230, 300, 0xff1a1711);
            oval(canvas, 174, 280, 191, 297, 0xff030504);
            oval(canvas, 204, 280, 221, 297, 0xff030504);
            circle(canvas, 186, 284, 1.4f, 0xff777263);
            circle(canvas, 216, 284, 1.4f, 0xff777263);
            lineCapRound(canvas, 170, 303, 163, 313, 2, 0xff514435);
            lineCapRound(canvas, 226, 300, 233, 312, 2, 0xff514435);
            Path grin = new Path();
            grin.moveTo(179, 306);
            grin.lineTo(218, 306);
            grin.lineTo(213, 321);
            grin.lineTo(185, 319);
            grin.close();
            paint.setColor(0xff17120e);
            canvas.drawPath(grin, paint);
            for (int tooth = 0; tooth < 5; tooth++) {
                line(canvas, 184 + tooth * 6, 308, 184 + tooth * 6, 316,
                        0xffd9c9a2, 2);
            }
            lineCapRound(canvas, 198, 319, 194, 327, 2, 0xff514435);
            lineCapRound(canvas, 231, 352, 287, 380, 15, 0xff625a37);
            for (int finger = 0; finger < 3; finger++) {
                float fingerX = 284 + finger * 7;
                lineCapRound(canvas, fingerX, 378 + finger * 2,
                        fingerX + 6, 394 + finger * 2, 4, 0xff8d8053);
                lineCapRound(canvas, fingerX + 6, 394 + finger * 2,
                        fingerX + 4, 399 + finger * 2, 2, 0xffc7ba97);
            }
            canvas.restore();
        }

        private void oval(Canvas canvas, float left, float top, float right,
                          float bottom, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawOval(new RectF(left, top, right, bottom), paint);
        }

        private void drawMonsterSpeech(Canvas canvas) {
            rect(canvas, 347, 76, 864, 143, 0xffd3c7ac, 0xff443b2d, 2);
            Path pointer = new Path();
            pointer.moveTo(405, 143);
            pointer.lineTo(424, 143);
            pointer.lineTo(390, 165);
            pointer.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffd3c7ac);
            canvas.drawPath(pointer, paint);
            text(canvas, "LOOK AT THE COMPUTER.", 605, 117, 15,
                    0xff181612, true);
        }

        private void drawFallingIntoScreen(Canvas canvas, float progress) {
            rect(canvas, 0, 0, 900, 620, (int) ((0x18 + progress * 0x92) * 0x1000000)
                    | 0x00030608);
            for (int ray = 0; ray < 16; ray++) {
                float angle = ray * (float) Math.PI / 8;
                float startX = 448 + (float) Math.cos(angle) * (18 + progress * 35);
                float startY = 265 + (float) Math.sin(angle) * (14 + progress * 26);
                float endX = 448 + (float) Math.cos(angle) * 500;
                float endY = 265 + (float) Math.sin(angle) * 350;
                line(canvas, startX, startY, endX, endY,
                        ray % 2 == 0 ? 0x9979d7b6 : 0x7778a990, 2);
            }
            circle(canvas, 448, 265, 8 + progress * 42, 0x8879d7b6);
            circle(canvas, 448, 265, 3 + progress * 23, 0xffd8ead8);
            if (progress > 0.72f) {
                int alpha = Math.min(0xd0, (int) (0xd0 * (progress - 0.72f) / 0.28f));
                rect(canvas, 0, 0, 900, 620, (alpha << 24) | 0x00020504);
            }
        }

        private void drawIntroProgress(Canvas canvas, int scene, float progress) {
            rect(canvas, 38, 30, 862, 35, 0xaa080b0b);
            rect(canvas, 40, 31, 40 + 820 * ((scene + progress)
                    / (IntroSequence.FALL + 1f)), 34, 0xff8bc4af);
        }

        private void drawIntroCaption(Canvas canvas, int scene) {
            rect(canvas, 38, 513, 783, 559, 0xe50a0d0c, 0xff756348);
            text(canvas, text(INTRO_CAPTIONS[scene]), 410, 541, 9, TEXT, true);
        }

        private void drawIntroSkipButton(Canvas canvas) {
            rect(canvas, 796, 570, 875, 604, 0xe50a0d0c, GOLD, 1);
            text(canvas, "SKIP  >>", 835, 591, 8, TEXT, true);
        }

        private void drawMenu(Canvas canvas) {
            rect(canvas, 0, 0, 900, 620, 0xdc070b0a);
            panel(canvas, 165, 126, 735, 510, 0xf00a0f0e, 0xffb49a68);
            rect(canvas, 165, 126, 735, 132, 0xffb49a68);
            text(canvas, text("main".equals(menuPage) ? "MENU_BADGE" : "SETTINGS"),
                    450, 151, 9, MINT, true);
            line(canvas, 188, 164, 712, 164, 0xff514936, 1);
            text(canvas, text("TITLE"), 450, 196, 27, 0xffe4c990, true);
            text(canvas, text("SUBTITLE"), 450, 224, 11, 0xffab8960, true);
            if ("main".equals(menuPage)) {
                boolean started = state.round > 0 && !state.gameOver;
                drawMenuButton(canvas, 450, 258, text(started ? "RESUME" : "PLAY"), MINT, 420);
                drawMenuButton(canvas, 450, 310, text("NEW_GAME"), GOLD, 420);
                drawMenuButton(canvas, 450, 362, text("SETTINGS"), GOLD, 420);
                drawMenuButton(canvas, 450, 414, text("SYSTEM_STATUS"), GOLD, 420);
                line(canvas, 250, 447, 650, 447, 0xff514936, 1);
                text(canvas, "DEVELOPER  /  TAMBET SARAPU", 450, 473, 9, 0xffab8960, true);
                text(canvas, "OFFLINE BUILD  /  2.44", 450, 498, 8, 0xa5a08c, true);
            } else if ("settings".equals(menuPage)) {
                drawMenuButton(canvas, 450, 266,
                        text("LANGUAGE") + ": "
                                + text("en".equals(language) ? "ENGLISH" : "ESTONIAN"),
                        GOLD, 400);
                drawMenuButton(canvas, 320, 318,
                        text("SOUND") + ": " + text(soundEnabled ? "ON" : "OFF"),
                        soundEnabled ? MINT : GOLD, 240);
                drawMenuButton(canvas, 580, 318,
                        text("HAPTICS") + ": " + text(hapticsEnabled ? "ON" : "OFF"),
                        hapticsEnabled ? MINT : GOLD, 240);
                String difficultyLabel = "easy".equals(difficulty) ? "EASY"
                        : "hard".equals(difficulty) ? "HARD" : "NORMAL";
                drawMenuButton(canvas, 450, 370,
                        text("DIFFICULTY") + ": " + text(difficultyLabel), GOLD, 400);
                drawMenuButton(canvas, 450, 422, text("BACK"), GOLD, 400);
                text(canvas, "DEVELOPER  /  TAMBET SARAPU", 450, 478, 8,
                        0xffab8960, true);
            } else if ("system".equals(menuPage)) {
                text(canvas, "NETWORK", 300, 273, 9, 0xffab8960, true);
                text(canvas, "DISCONNECTED", 600, 273, 9, MINT, true);
                text(canvas, "STORAGE", 300, 315, 9, 0xffab8960, true);
                text(canvas, "LOCAL AUTO-SAVE", 600, 315, 9, MINT, true);
                text(canvas, "BUILD", 300, 357, 9, 0xffab8960, true);
                text(canvas, "ANDROID 2.44", 600, 357, 9, MINT, true);
                text(canvas, "SHOTS", 300, 399, 9, 0xffab8960, true);
                text(canvas, Integer.toString(statsShots), 600, 399, 9, MINT, true);
                text(canvas, "ITEMS", 300, 441, 9, 0xffab8960, true);
                text(canvas, Integer.toString(statsItems), 600, 441, 9, MINT, true);
                drawMenuButton(canvas, 450, 486, text("BACK"), GOLD, 400);
            }
            text(canvas, text("TAP_TO_SELECT"), 450, 495, 9, 0xaaa596, false);
        }

        private void drawMenuStatus(Canvas canvas) {
            panel(canvas, 245, 410, 655, 454, 0xff101816, 0xff514936);
            text(canvas, text("ROOM_STATUS"), 270, 428, 7, MUTED, true, true);
            text(canvas, text("PI5_NODE"), 386, 428, 7, MINT, true);
            text(canvas, text("THINKPAD_NODE"), 524, 428, 7, MINT, true);
            for (int i = 0; i < 12; i++) {
                int color = i % 4 == 0 ? 0xffe0b15f : 0xff74c59c;
                rect(canvas, 269 + i * 30, 438, 289 + i * 30, 442, color);
            }
            text(canvas, text("OFFLINE_READY"), 450, 451, 7, GOLD, true);
        }

        private void drawServerRoomDetails(Canvas canvas) {
            drawServerRackDetails(canvas);
            drawRoomPipes(canvas);
            drawWallRobotSkeleton(canvas);
            drawLongWorkbench(canvas);
            drawWorkbenchCables(canvas);
            drawThinkPad(canvas, 250, 410, false);
            drawThinkPad(canvas, 480, 385, true);
            drawRaspberryPi(canvas, 675, 414);
            drawRaspberryRobotArm(canvas, 802, 452);
        }

        private void drawWallRobotSkeleton(Canvas canvas) {
            float centerX = 825;
            float top = 187;
            canvas.save();

            Path panel = new Path();
            panel.moveTo(centerX - 49, top);
            panel.lineTo(centerX + 45, top + 8);
            panel.lineTo(centerX + 51, top + 178);
            panel.lineTo(centerX - 48, top + 178);
            panel.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0x9a101514);
            canvas.drawPath(panel, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff67583f);
            canvas.drawPath(panel, paint);
            paint.setStyle(Paint.Style.FILL);
            for (float boltY : new float[]{top + 9, top + 167}) {
                circle(canvas, centerX - 39, boltY, 2, GOLD);
                circle(canvas, centerX + 39, boltY, 2, GOLD);
            }

            Path blood = new Path();
            blood.moveTo(centerX - 33, top + 54);
            blood.cubicTo(centerX - 27, top + 73, centerX - 39, top + 86,
                    centerX - 30, top + 105);
            blood.cubicTo(centerX - 24, top + 90, centerX - 23, top + 70,
                    centerX - 33, top + 54);
            blood.moveTo(centerX + 34, top + 77);
            blood.cubicTo(centerX + 27, top + 97, centerX + 39, top + 108,
                    centerX + 30, top + 126);
            blood.cubicTo(centerX + 24, top + 109, centerX + 27, top + 92,
                    centerX + 34, top + 77);
            paint.setColor(0xc58b2025);
            canvas.drawPath(blood, paint);
            circle(canvas, centerX - 39, top + 119, 3, 0x9e9a2930);
            circle(canvas, centerX + 37, top + 139, 2, 0xb09a2930);

            drawHangingCable(canvas, centerX - 34, top, centerX - 26, top + 34);
            drawHangingCable(canvas, centerX + 33, top + 4, centerX + 30, top + 54);
            drawHangingCable(canvas, centerX - 43, top + 18, centerX - 48, top + 99);

            float pulse = 0.72f + 0.28f
                    * (float) Math.sin(SystemClock.uptimeMillis() / 170.0);
            int eyeColor = (0xff << 24) | (Math.round(220 * pulse) << 16)
                    | (Math.round(36 * pulse) << 8) | Math.round(28 * pulse);
            float scale = 0.76f;
            canvas.translate(centerX, top + 99);
            canvas.scale(scale, scale);

            lineCapRound(canvas, -26, -48, -21, -25, 10, 0xff171c1a);
            lineCapRound(canvas, 26, -48, 21, -25, 10, 0xff171c1a);
            lineCapRound(canvas, -26, -48, -21, -25, 6, 0xff8b826f);
            lineCapRound(canvas, 26, -48, 21, -25, 6, 0xff8b826f);
            lineCapRound(canvas, -21, -25, -14, 8, 8, 0xff8b826f);
            lineCapRound(canvas, 21, -25, 14, 8, 8, 0xff8b826f);
            circle(canvas, -26, -48, 7, 0xff242b28);
            circle(canvas, 26, -48, 7, 0xff242b28);
            circle(canvas, -26, -48, 3, 0xffc1a473);
            circle(canvas, 26, -48, 3, 0xffc1a473);

            lineCapRound(canvas, -21, -25, 0, -19, 7, 0xffa99d85);
            lineCapRound(canvas, 0, -19, 21, -25, 7, 0xffa99d85);
            circle(canvas, 0, -13, 9, 0xff202724);
            circle(canvas, -4, -14, 2.4f, eyeColor);
            circle(canvas, 4, -14, 2.4f, eyeColor);
            line(canvas, -5, -8, 5, -8, 0xffc1a473, 2);

            for (int rib = 0; rib < 4; rib++) {
                float y = -2 + rib * 8;
                Path ribPath = new Path();
                ribPath.moveTo(-14, y);
                ribPath.quadTo(-23, y + 3, -18, y + 8);
                ribPath.lineTo(0, y + 10);
                ribPath.lineTo(18, y + 8);
                ribPath.quadTo(23, y + 3, 14, y);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                paint.setStrokeCap(Paint.Cap.ROUND);
                paint.setColor(0xffc0b49a);
                canvas.drawPath(ribPath, paint);
                paint.setStrokeCap(Paint.Cap.BUTT);
                paint.setStyle(Paint.Style.FILL);
            }
            lineCapRound(canvas, 0, -5, 0, 31, 5, 0xffd0ad70);
            circle(canvas, 0, 3, 3, 0xff252b28);
            circle(canvas, 0, 19, 3, 0xff252b28);

            Path pelvis = new Path();
            pelvis.moveTo(-16, 29);
            pelvis.lineTo(0, 25);
            pelvis.lineTo(16, 29);
            pelvis.lineTo(12, 39);
            pelvis.lineTo(0, 43);
            pelvis.lineTo(-12, 39);
            pelvis.close();
            paint.setColor(0xffa99d85);
            canvas.drawPath(pelvis, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff252b28);
            canvas.drawPath(pelvis, paint);
            paint.setStyle(Paint.Style.FILL);

            lineCapRound(canvas, -25, -42, -38, -7, 8, 0xffb7aa91);
            lineCapRound(canvas, -38, -7, -44, 21, 7, 0xffb7aa91);
            lineCapRound(canvas, 25, -42, 37, -5, 8, 0xffb7aa91);
            lineCapRound(canvas, 37, -5, 45, 24, 7, 0xffb7aa91);
            for (float jointX : new float[]{-38, 37}) {
                circle(canvas, jointX, -7, 5, 0xff252b28);
                circle(canvas, jointX, -7, 2, 0xffc1a473);
            }
            lineCapRound(canvas, -10, 39, -15, 70, 9, 0xffb7aa91);
            lineCapRound(canvas, -15, 70, -21, 101, 7, 0xffb7aa91);
            lineCapRound(canvas, 10, 39, 15, 70, 9, 0xffb7aa91);
            lineCapRound(canvas, 15, 70, 21, 101, 7, 0xffb7aa91);
            for (float kneeX : new float[]{-15, 15}) {
                circle(canvas, kneeX, 70, 6, 0xff252b28);
                circle(canvas, kneeX, 70, 2.5f, 0xffc1a473);
            }
            lineCapRound(canvas, -21, 101, -30, 104, 7, 0xffb7aa91);
            lineCapRound(canvas, 21, 101, 30, 104, 7, 0xffb7aa91);
            canvas.restore();
        }

        private void drawHangingCable(Canvas canvas, float x1, float y1,
                                      float x2, float y2) {
            Path cable = new Path();
            cable.moveTo(x1, y1);
            cable.cubicTo(x1 - 4, y1 + 16, x2 + 5, y2 - 16, x2, y2);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(4);
            paint.setColor(0xff111615);
            canvas.drawPath(cable, paint);
            paint.setStrokeWidth(1.2f);
            paint.setColor(0xff8b2025);
            canvas.drawPath(cable, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setStrokeCap(Paint.Cap.BUTT);
            circle(canvas, x1, y1, 3, 0xffc1a473);
        }

        private void drawRoomPipes(Canvas canvas) {
            lineCapRound(canvas, 44, 104, 170, 104, 8, 0xff111716);
            lineCapRound(canvas, 44, 101, 170, 101, 3, 0xff829087);
            lineCapRound(canvas, 731, 104, 856, 104, 8, 0xff111716);
            lineCapRound(canvas, 731, 101, 856, 101, 3, 0xff829087);
            for (float x : new float[]{66, 144, 753, 831}) {
                rect(canvas, x - 3, 94, x + 3, 110, 0xff4a524c, 0xffb49a68);
            }
        }

        private void drawLongWorkbench(Canvas canvas) {
            Path top = new Path();
            top.moveTo(76, 388);
            top.lineTo(824, 388);
            top.lineTo(865, 418);
            top.lineTo(842, 486);
            top.lineTo(58, 486);
            top.lineTo(35, 418);
            top.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff3a2a1e);
            canvas.drawPath(top, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(0xffc19b61);
            canvas.drawPath(top, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, 62, 426, 838, 426, 0xff5d412b, 2);
            line(canvas, 66, 466, 834, 466, 0xff201a15, 2);
            line(canvas, 200, 393, 190, 481, 0xff69492d, 2);
            line(canvas, 700, 393, 710, 481, 0xff69492d, 2);
            for (float x : new float[]{77, 823}) {
                circle(canvas, x, 418, 3, 0xffc19b61);
                circle(canvas, x, 418, 1, 0xff171a17);
                circle(canvas, x, 475, 3, 0xffc19b61);
            }

            Path front = new Path();
            front.moveTo(58, 488);
            front.lineTo(842, 488);
            front.lineTo(820, 530);
            front.lineTo(80, 530);
            front.close();
            paint.setColor(0xff251b16);
            canvas.drawPath(front, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff896943);
            canvas.drawPath(front, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, 83, 498, 817, 498, 0xff4a3626, 2);
            line(canvas, 83, 522, 817, 522, 0xff100f0d, 2);
            rect(canvas, 108, 529, 130, 580, 0xff211914, 0xff6a5034);
            rect(canvas, 770, 529, 792, 580, 0xff211914, 0xff6a5034);
        }

        private void drawWorkbenchCables(Canvas canvas) {
            Path frontCable = new Path();
            frontCable.moveTo(330, 463);
            frontCable.cubicTo(406, 480, 548, 480, 672, 457);
            frontCable.cubicTo(696, 453, 695, 444, 687, 439);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(5);
            paint.setColor(0xff111615);
            canvas.drawPath(frontCable, paint);
            paint.setStrokeWidth(1.5f);
            paint.setColor(0xff8a8b7b);
            canvas.drawPath(frontCable, paint);

            Path rearCable = new Path();
            rearCable.moveTo(560, 420);
            rearCable.cubicTo(610, 398, 646, 411, 681, 431);
            paint.setStrokeWidth(4);
            paint.setColor(0xff111615);
            canvas.drawPath(rearCable, paint);
            paint.setStrokeWidth(1);
            paint.setColor(0xff737b70);
            canvas.drawPath(rearCable, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setStrokeCap(Paint.Cap.BUTT);
        }

        private void drawThinkPad(Canvas canvas, float centerX, float top,
                                  boolean facingRival) {
            drawLaptopStand(canvas, centerX, top + 55);
            if (facingRival) {
                drawRivalThinkPadBack(canvas, centerX, top);
                return;
            }
            rect(canvas, centerX - 80, top, centerX + 80, top + 45,
                    0xff111716, 0xffc1a473, 2);
            rect(canvas, centerX - 73, top + 6, centerX + 73, top + 39,
                    0xff10201e, 0xff59675f);
            rect(canvas, centerX - 67, top + 11, centerX + 67, top + 18, 0xff65232a);
            text(canvas, "LENOVO THINKPAD T480", centerX, top + 17, 5, TEXT, true);
            text(canvas, "ALFRED CONSOLE", centerX, top + 32, 6, MINT, true);
            line(canvas, centerX - 67, top + 41, centerX + 67, top + 41,
                    0xffd0ad70, 1);
            Path base = new Path();
            base.moveTo(centerX - 80, top + 47);
            base.lineTo(centerX + 80, top + 47);
            base.lineTo(centerX + 98, top + 57);
            base.lineTo(centerX - 98, top + 57);
            base.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff292e2a);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(0xffc1a473);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.FILL);
            for (int row = 0; row < 2; row++) {
                for (int key = 0; key < 13; key++) {
                    rect(canvas, centerX - 75 + key * 11, top + 49 + row * 4,
                            centerX - 68 + key * 11, top + 51 + row * 4, 0xff69736c);
                }
            }
            circle(canvas, centerX, top + 54, 2, RED);
        }

        private void drawRivalThinkPadBack(Canvas canvas, float centerX, float top) {
            Path lid = new Path();
            lid.moveTo(centerX - 75, top + 1);
            lid.lineTo(centerX + 75, top + 1);
            lid.lineTo(centerX + 82, top + 42);
            lid.lineTo(centerX - 82, top + 42);
            lid.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff111615);
            canvas.drawPath(lid, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xffc1a473);
            canvas.drawPath(lid, paint);
            paint.setStyle(Paint.Style.FILL);

            Path inset = new Path();
            inset.moveTo(centerX - 68, top + 6);
            inset.lineTo(centerX + 68, top + 6);
            inset.lineTo(centerX + 73, top + 37);
            inset.lineTo(centerX - 73, top + 37);
            inset.close();
            paint.setColor(0xff1a201d);
            canvas.drawPath(inset, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(0xff39433e);
            canvas.drawPath(inset, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, centerX - 59, top + 10, centerX + 59, top + 10,
                    0xff4a534c, 1);

            rect(canvas, centerX + 31, top + 21, centerX + 78, top + 36,
                    0xff080b0b, 0xff424a43);
            text(canvas, "ThinkPad", centerX + 55, top + 32, 7,
                    0xffd5d4cb, true);
            circle(canvas, centerX + 46, top + 22.5f, 1.4f, RED);

            Path base = new Path();
            base.moveTo(centerX - 82, top + 42);
            base.lineTo(centerX + 82, top + 42);
            base.lineTo(centerX + 94, top + 51);
            base.lineTo(centerX - 94, top + 51);
            base.close();
            paint.setColor(0xff292e2a);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(0xffc1a473);
            canvas.drawPath(base, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, centerX - 68, top + 46, centerX + 68, top + 46,
                    0xff69736c, 1);
        }

        private void drawLaptopStand(Canvas canvas, float centerX, float top) {
            lineCapRound(canvas, centerX - 37, top, centerX - 28, top + 14,
                    3, 0xff8b9690);
            lineCapRound(canvas, centerX + 37, top, centerX + 28, top + 14,
                    3, 0xff8b9690);
            line(canvas, centerX - 45, top + 14, centerX + 45, top + 14,
                    0xffc1a473, 3);
            circle(canvas, centerX - 37, top, 2, 0xffd0ad70);
            circle(canvas, centerX + 37, top, 2, 0xffd0ad70);
        }

        private void drawRaspberryRobotArm(Canvas canvas, float x, float y) {
            circle(canvas, x, y, 13, 0xff252b28);
            circle(canvas, x, y, 9, 0xffa58d63);
            circle(canvas, x, y, 4, 0xff29332f);
            lineCapRound(canvas, x, y - 7, x + 17, y - 31, 8, 0xff242b28);
            lineCapRound(canvas, x, y - 7, x + 17, y - 31, 4, 0xffa58d63);
            circle(canvas, x + 17, y - 31, 6, 0xff292e2a);
            circle(canvas, x + 17, y - 31, 2.5f, 0xffd0ad70);
            lineCapRound(canvas, x + 18, y - 31, x + 35, y - 13, 7, 0xff242b28);
            lineCapRound(canvas, x + 18, y - 31, x + 35, y - 13, 3, 0xffa58d63);
            lineCapRound(canvas, x + 35, y - 13, x + 43, y - 20, 3, 0xffd0ad70);
            lineCapRound(canvas, x + 35, y - 13, x + 44, y - 6, 3, 0xffd0ad70);
            circle(canvas, x - 5, y - 11, 2, MINT);
        }

        private void drawRaspberryPi(Canvas canvas, float x, float y) {
            panel(canvas, x, y, x + 120, y + 60, 0xff1a3028, 0xffc2a16a);
            rect(canvas, x + 5, y + 5, x + 115, y + 10, 0xff263d33);
            text(canvas, "RASPBERRY PI 5", x + 60, y + 18, 7, 0xffe4c990, true);
            rect(canvas, x + 39, y + 25, x + 79, y + 48, 0xff101817, 0xff7c8f76);
            rect(canvas, x + 46, y + 31, x + 72, y + 42, 0xff43564b);
            text(canvas, "BCM2712", x + 59, y + 39, 4, TEXT, true);
            for (int pin = 0; pin < 8; pin++) {
                rect(canvas, x + 14 + pin * 5, y + 25, x + 17 + pin * 5, y + 30,
                        0xffd5b16b);
                rect(canvas, x + 14 + pin * 5, y + 44, x + 17 + pin * 5, y + 49,
                        0xffd5b16b);
            }
            rect(canvas, x + 85, y + 27, x + 108, y + 38, 0xff111514, 0xff8e9b86);
            rect(canvas, x + 86, y + 41, x + 105, y + 48, 0xff111514, 0xff8e9b86);
            circle(canvas, x + 110, y + 53, 2, MINT);
        }

        private void drawServerRackDetails(Canvas canvas) {
            for (int row = 0; row < 3; row++) {
                float top = 322 + row * 17;
                rect(canvas, 601, top, 680, top + 13, 0xff161b19, 0xff88734f);
                for (int drive = 0; drive < 4; drive++) {
                    rect(canvas, 607 + drive * 12, top + 3,
                            615 + drive * 12, top + 7, 0xff2e3934);
                    circle(canvas, 674, top + 5, 1.7f,
                            (row + drive) % 3 == 0 ? 0xffe2ad51 : 0xff75d79a);
                }
            }
            text(canvas, "EDGE / NAS", 640, 378, 5, GOLD, true);
        }

        private void drawGame(Canvas canvas) {
            drawNightShiftFX(canvas);
            drawWallImpact(canvas);
            drawRivalThreat(canvas);
            drawShotAnimation(canvas);
            drawCameraLights(canvas);
            drawHeader(canvas);
            drawItemInventory(canvas);
            drawLaptopStatus(canvas);
            drawStatusPanel(canvas);

            if (state.gameOver) {
                panel(canvas, 270, 247, 630, 356, PANEL_DARK, GOLD);
                String result = state.playerHealth > 0 ? text("WIN") : text("LOSE");
                text(canvas, result, 450, 279, 21, state.playerHealth > 0 ? MINT : RED, true);
                text(canvas, text("RESTART"), 450, 313, 11, MINT, true);
                button(canvas, 353, 418, 547, 464, text("RESTART"), MINT);
                return;
            }

            button(canvas, 229, 553, 431, 599, "A  " + text("AIM_RIVAL"), RED);
            button(canvas, 469, 553, 671, 599, "S  " + text("AIM_SELF"), MINT);
        }

        private void drawHeader(Canvas canvas) {
            rect(canvas, 25, 27, 281, 59, 0xff080b0b);
            text(canvas, text("TITLE"), 38, 55, 19, 0xffe4c990, true, true);
            rect(canvas, 765, 27, 876, 60, 0xff080b0b);
            text(canvas, text("ROUND") + " " + state.round, 862, 57, 11, MINT, true, false);
        }

        private void drawItemInventory(Canvas canvas) {
            for (int i = 0; i < ITEM_NAMES.length; i++) {
                float left = 210 + i * 96;
                int count = state.itemCount(ITEM_NAMES[i]);
                int accent = count > 0 ? MINT : 0xff444842;
                rect(canvas, left, 145, left + 86, 188,
                        count > 0 ? 0xcc15201d : 0xcc141715, accent, 1);
                text(canvas, text(ITEM_LABELS[i]), left + 43, 162, 7,
                        count > 0 ? TEXT : MUTED, true);
                text(canvas, "x" + count, left + 43, 179, 9,
                        count > 0 ? MINT : MUTED, true);
            }
        }

        private void drawNightShiftFX(Canvas canvas) {
            long pulse = (cameraTick / 18) % 2;
            int amber = pulse == 0 ? 0x44d0ad70 : 0x22d0ad70;
            int mint = pulse == 0 ? 0x3377c5a5 : 0x2277c5a5;
            rect(canvas, 0, 0, 900, 3, mint);
            rect(canvas, 0, 617, 900, 620, amber);
            rect(canvas, 38, 109, 42, 327, amber);
            rect(canvas, 858, 109, 862, 327, mint);
            circle(canvas, 450, 172, 4, mint);
            circle(canvas, 450, 172, 1.5f, 0xffe7c98a);
        }

        private void drawWallImpact(Canvas canvas) {
            if (wallImpactStartedAt == 0) return;
            long elapsed = SystemClock.uptimeMillis() - wallImpactStartedAt;
            if (elapsed < 120) {
                rect(canvas, 0, 0, 900, 620, 0x66ffe8b4);
                return;
            }

            int alpha = 0xec;
            if (elapsed > 1200) {
                alpha = Math.max(0, (int) (0xec * (WALL_IMPACT_MS - elapsed) / 650f));
            }
            boolean flicker = elapsed < 1450 && (elapsed / 65) % 8 == 1;
            if (flicker) alpha = Math.max(0x70, alpha - 0x65);
            rect(canvas, 0, 0, 900, 620, (alpha << 24) | 0x00050809);

            float tableProgress = clamp((elapsed - 80) / 260f);
            float wallProgress = clamp((elapsed - 340) / 420f);
            float tableEase = tableProgress * tableProgress * (3 - 2 * tableProgress);
            float wallEase = wallProgress * wallProgress * (3 - 2 * wallProgress);
            float x = 450 + 12 * tableEase + 340 * wallEase;
            float y = 274 + 95 * tableEase - 135 * wallEase;
            canvas.save();
            canvas.translate(x, y);
            canvas.rotate(12 * tableEase + 60 * wallEase);
            canvas.scale(1 - 0.42f * wallEase, 1 - 0.42f * wallEase);
            drawRivalSilhouette(canvas);
            canvas.restore();
            if (elapsed > 560 && elapsed < 1140) {
                drawWallSparks(canvas, 805, 220, elapsed);
            }
        }

        private void drawRivalSilhouette(Canvas canvas) {
            Path coat = new Path();
            coat.moveTo(-20, -48);
            coat.lineTo(-29, -23);
            coat.lineTo(-23, 16);
            coat.lineTo(-17, 44);
            coat.lineTo(17, 44);
            coat.lineTo(23, 16);
            coat.lineTo(29, -23);
            coat.lineTo(20, -48);
            coat.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff171b1a);
            canvas.drawPath(coat, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(3);
            paint.setColor(0xffb49a68);
            canvas.drawPath(coat, paint);
            paint.setStyle(Paint.Style.FILL);
            circle(canvas, 0, -62, 15, 0xff171b1a);
            circle(canvas, -5, -63, 2.5f, 0xffff694f);
            circle(canvas, 5, -63, 2.5f, 0xffff694f);
            lineCapRound(canvas, -20, -37, -43, -4, 12, 0xff343b37);
            lineCapRound(canvas, 20, -37, 43, -6, 12, 0xff343b37);
            lineCapRound(canvas, -10, 39, -28, 67, 13, 0xff252b28);
            lineCapRound(canvas, 10, 39, 28, 67, 13, 0xff252b28);
            line(canvas, -12, -15, 12, -15, 0xff6e5940, 2);
        }

        private void drawWallSparks(Canvas canvas, float x, float y, long elapsed) {
            for (int ray = 0; ray < 8; ray++) {
                float angle = ray * (float) Math.PI / 4;
                float inner = 8 + (elapsed % 90) * 0.08f;
                float outer = inner + (ray % 2 == 0 ? 18 : 11);
                line(canvas,
                        x + (float) Math.cos(angle) * inner,
                        y + (float) Math.sin(angle) * inner,
                        x + (float) Math.cos(angle) * outer,
                        y + (float) Math.sin(angle) * outer,
                        ray % 2 == 0 ? 0xffffd477 : 0xfff7f0d7, 2);
            }
            circle(canvas, x, y, 4, 0xffffe8b4);
        }

        private void drawRivalThreat(Canvas canvas) {
            int wounds = GameState.HEALTH - state.rivalHealth;
            if (wounds <= 0) return;
            drawRivalBlindfold(canvas);
            drawRivalGrin(canvas);
            line(canvas, 399, 213, 411, 226, 0xff8d3932, 2 + wounds);
            if (wounds > 1) line(canvas, 489, 211, 500, 224, 0xff8d3932, 2 + wounds);
        }

        private void drawRivalBlindfold(Canvas canvas) {
            Path blindfold = new Path();
            blindfold.moveTo(395, 183);
            blindfold.lineTo(407, 178);
            blindfold.lineTo(419, 182);
            blindfold.lineTo(433, 179);
            blindfold.lineTo(447, 183);
            blindfold.lineTo(462, 180);
            blindfold.lineTo(478, 183);
            blindfold.lineTo(491, 179);
            blindfold.lineTo(503, 186);
            blindfold.lineTo(499, 196);
            blindfold.lineTo(487, 201);
            blindfold.lineTo(472, 198);
            blindfold.lineTo(456, 202);
            blindfold.lineTo(441, 198);
            blindfold.lineTo(425, 201);
            blindfold.lineTo(410, 197);
            blindfold.lineTo(399, 200);
            blindfold.close();

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff171514);
            canvas.drawPath(blindfold, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(0xff795044);
            canvas.drawPath(blindfold, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, 400, 189, 498, 191, 0xff57483e, 1);
            for (int stitch = 0; stitch < 8; stitch++) {
                float x = 405 + stitch * 12;
                line(canvas, x, 182, x + 3, 185, 0xffb5a48c, 1);
                line(canvas, x + 1, 196, x + 4, 199, 0xffb5a48c, 1);
            }
        }

        private void drawRivalGrin(Canvas canvas) {
            Path mouth = new Path();
            mouth.moveTo(428, 219);
            mouth.quadTo(450, 212, 472, 219);
            mouth.lineTo(467, 237);
            mouth.quadTo(450, 245, 433, 237);
            mouth.close();
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff16090a);
            canvas.drawPath(mouth, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xff8d3932);
            canvas.drawPath(mouth, paint);
            paint.setStyle(Paint.Style.FILL);

            Path teeth = new Path();
            for (int tooth = 0; tooth < 6; tooth++) {
                float x = 432 + tooth * 6;
                float depth = tooth % 2 == 0 ? 9 : 7;
                teeth.moveTo(x, 219);
                teeth.lineTo(x + 2.5f, 219 + depth);
                teeth.lineTo(x + 5, 219);
                teeth.close();
                teeth.moveTo(x, 237);
                teeth.lineTo(x + 2.5f, 237 - depth);
                teeth.lineTo(x + 5, 237);
                teeth.close();
            }
            paint.setColor(0xffe3d3af);
            canvas.drawPath(teeth, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(0.8f);
            paint.setColor(0xff6b5243);
            canvas.drawPath(teeth, paint);
            paint.setStyle(Paint.Style.FILL);
            line(canvas, 434, 228, 466, 228, 0xff8d3932, 1);
        }

        private void drawS1Scene(Canvas canvas) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffffffff);
            paint.setFilterBitmap(true);
            canvas.drawBitmap(s1Scene, null,
                    new RectF(0, 0, ScreenTransform.GAME_WIDTH,
                            ScreenTransform.GAME_HEIGHT), paint);
        }

        private void drawBackdrop(Canvas canvas) {
            canvas.drawColor(BG);
        }

        private void drawLaptopStatus(Canvas canvas) {
            long now = SystemClock.uptimeMillis();
            if (roundBriefing.isVisible(now)) {
                rect(canvas, 183, 421, 317, 428, 0xff65232a);
                text(canvas, text("LOAD_CHECK") + " "
                                + roundBriefing.secondsRemaining(now) + "s",
                        250, 426, 4, TEXT, true);
                text(canvas, text("LIVE") + " " + roundBriefing.liveRounds(),
                        218, 441, 6, 0xffef8064, true);
                text(canvas, text("BLANK") + " " + roundBriefing.blankRounds(),
                        280, 441, 6, 0xff78bdeb, true);
                return;
            }
            rect(canvas, 183, 421, 317, 428, 0xff65232a);
            text(canvas, "LENOVO THINKPAD T480", 250, 427, 5, TEXT, true);
            text(canvas, text("YOU"), 184, 438, 5, MINT, true, true);
            text(canvas, text("RIVAL"), 184, 448, 5, RED, true, true);
            for (int i = 0; i < GameState.HEALTH; i++) {
                float x = 211 + i * 13;
                rect(canvas, x, 433, x + 9, 437,
                        i < state.playerHealth ? MINT : 0xff343b37);
                rect(canvas, x, 443, x + 9, 447,
                        i < state.rivalHealth ? RED : 0xff343331);
            }
            text(canvas, state.playerHealth + "/5", 308, 438, 4, TEXT, true);
            text(canvas, state.rivalHealth + "/5", 308, 448, 4, TEXT, true);
        }

        private void drawStatusPanel(Canvas canvas) {
            rect(canvas, 195, 491, 705, 531, 0xff090c0c, 0xff85724e);
            text(canvas, messageForDisplay().toUpperCase(Locale.ROOT),
                    450, 517, 10, 0xffe4c990, true);
        }

        private String messageForDisplay() {
            if (animation != null) {
                long elapsed = SystemClock.uptimeMillis() - animation.startedAt;
                if (elapsed < 550) {
                    return text("rival".equals(animation.shooter) ? "RIVAL_REACH" : "PLAYER_REACH");
                }
                if (elapsed < animation.duration - 280) {
                    if ("rival".equals(animation.shooter)) {
                        return text("rival".equals(animation.target)
                                ? "RIVAL_AIM_SELF" : "RIVAL_AIM_PLAYER");
                    }
                    return text("self".equals(animation.target)
                            ? "PLAYER_AIM_SELF" : "PLAYER_AIM_RIVAL");
                }
                if ("rival".equals(animation.shooter)) {
                    return text("rival".equals(animation.target)
                            ? "RIVAL_FIRE_SELF" : "RIVAL_FIRE_PLAYER");
                }
                return text("self".equals(animation.target)
                        ? "PLAYER_FIRE_SELF" : "PLAYER_FIRE_RIVAL");
            }
            if (aiThinking) return text("RIVAL_TURN");
            return text(message);
        }

        private void drawCameraLights(Canvas canvas) {
            if (!"game".equals(screen) || (state.gameOver && wallImpactStartedAt == 0)) return;
            long tick = cameraTick++;
            for (int led = 0; led < 6; led++) {
                int cycle = (led % 3 == 2) ? 14 : 10;
                boolean on = (tick + led * 3) % cycle < 5;
                if (wallImpactStartedAt != 0) {
                    long flicker = (SystemClock.uptimeMillis() - wallImpactStartedAt) / 85;
                    on &= flicker % 7 == 1 || flicker % 7 == 3;
                }
                int color = on ? (led % 2 == 0 ? 0xff75d79a : 0xffe2ad51) : 0xff28322e;
                int x = led < 3 ? 223 : 262;
                int y = 234 + (led % 3) * 5;
                circle(canvas, x, y, 1.8f, color);
            }
        }

        private void drawShotAnimation(Canvas canvas) {
            if (animation == null) {
                drawEjectedCase(canvas);
                return;
            }
            long elapsedMs = Math.max(0, SystemClock.uptimeMillis() - animation.startedAt);
            float elapsed = elapsedMs / 1000f;
            boolean rival = "rival".equals(animation.shooter);
            float duration = animation.duration / 1000f;
            float reach = Math.min(1f, elapsed / 0.55f);
            float lift = clamp((elapsed - 0.55f) / 1f);
            lift = lift * lift * (3 - 2 * lift);

            float shoulderX = rival ? 526 : 748;
            float shoulderY = rival ? 292 : 594;
            float handX = 437 + (animation.aimX - 437) * lift;
            float handY = 426 + (animation.aimY - 426) * lift;
            float wristX = shoulderX + (handX - shoulderX) * reach;
            float wristY = shoulderY + (handY - shoulderY) * reach;
            float elbowStartX = shoulderX + (437 - shoulderX) * 0.48f;
            float elbowStartY = shoulderY + (426 - shoulderY) * 0.40f;
            float elbowAimX = ArmGeometry.elbowX(
                    shoulderX, handX, rival ? 0 : -28);
            float elbowAimY = ArmGeometry.elbowY(
                    shoulderY, handY, rival ? 12 : 35);
            float elbowX = elbowStartX + (elbowAimX - elbowStartX) * reach;
            float elbowY = elbowStartY + (elbowAimY - elbowStartY) * reach;
            int sleeve = rival ? 0xff454b43 : 0xff353d39;
            int glove = rival ? 0xffa38d67 : 0xff9d8662;
            float weaponAngle = ShotGeometry.angle(animation.shooter, animation.target);

            lineCapRound(canvas, shoulderX, shoulderY, elbowX, elbowY, 29, 0xff151a18);
            lineCapRound(canvas, elbowX, elbowY, wristX, wristY, 29, 0xff151a18);
            lineCapRound(canvas, shoulderX, shoulderY, elbowX, elbowY, 23, sleeve);
            lineCapRound(canvas, elbowX, elbowY, wristX, wristY, 23, sleeve);
            circle(canvas, elbowX, elbowY, 11.5f, sleeve);
            circle(canvas, wristX, wristY, 10, glove);
            if (elapsed >= 0.40f) {
                drawHeldWeapon(canvas, handX, handY, weaponAngle);
            }
            if (elapsed >= 0.34f) drawCasualtyGlove(canvas, handX, handY, glove);
            if (elapsed >= duration - 0.28f && elapsed <= duration - 0.06f) {
                drawMuzzleFlash(canvas, handX, handY, weaponAngle, elapsed);
            }
        }

        private void drawCasualtyGlove(Canvas canvas, float x, float y, int glove) {
            circle(canvas, x, y, 8, 0xff171b19);
            circle(canvas, x, y, 6, glove);
            line(canvas, x + 3, y + 2, x + 11, y + 9, 0xff765238, 4);
        }

        private void drawHeldWeapon(Canvas canvas, float x, float y, float angle) {
            float cosine = (float) Math.cos(angle);
            float sine = (float) Math.sin(angle);
            float[] bodyX = {-8, -8, -6, 6, 8, 8, 14, 9, 2};
            float[] bodyY = {8, -14, -25, -25, -14, 8, 19, 24, 12};
            float[] body = new float[bodyX.length * 2];
            for (int i = 0; i < bodyX.length; i++) {
                body[2 * i] = x + bodyX[i] * cosine - bodyY[i] * sine;
                body[2 * i + 1] = y + bodyX[i] * sine + bodyY[i] * cosine;
            }
            Path outline = polygon(body);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xff202725);
            canvas.drawPath(outline, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2);
            paint.setColor(0xffc1a473);
            canvas.drawPath(outline, paint);
            paint.setStrokeWidth(3);
            for (float offset : new float[]{-3, 3}) {
                drawWeaponLine(canvas, x, y, offset, -23, offset, -53,
                        angle, 0xffb9a17a, 3);
                drawWeaponLine(canvas, x, y, offset, -27, offset, -49,
                        angle, 0xff717a72, 1);
            }
            drawWeaponLine(canvas, x, y, -3, -48, 3, -48, angle, 0xffc7aa78, 2);
            drawWeaponLine(canvas, x, y, -5, -24, 5, -24, angle, 0xffd2bb8c, 2);
            float[][] receiver = {
                    {-5, -18}, {5, -18}, {5, -5}, {3, 1}, {-3, 1}, {-5, -5}
            };
            for (int i = 0; i < receiver.length; i++) {
                drawWeaponLine(canvas, x, y, receiver[i][0], receiver[i][1],
                        receiver[(i + 1) % receiver.length][0],
                        receiver[(i + 1) % receiver.length][1], angle, 0xffc1a473, 1.5f);
            }
            for (float[] bolt : new float[][]{{-3, -14}, {3, -9}, {-2, -4}}) {
                drawWeaponDot(canvas, x, y, bolt[0], bolt[1], angle, 1.8f);
            }
            drawWeaponLine(canvas, x, y, 8, 10, 6, 16, angle, 0xffd3bc8d, 2);
            drawWeaponLine(canvas, x, y, 6, 12, 14, 23, angle, 0xff765238, 6);
            drawWeaponLine(canvas, x, y, 8, 15, 12, 21, angle, 0xffb18b5d, 2);
            paint.setStyle(Paint.Style.FILL);
        }

        private void drawWeaponDot(Canvas canvas, float cx, float cy, float x, float y,
                                   float angle, float radius) {
            float cosine = (float) Math.cos(angle);
            float sine = (float) Math.sin(angle);
            circle(canvas,
                    cx + x * cosine - y * sine,
                    cy + x * sine + y * cosine,
                    radius, 0xffd1bb8c);
        }

        private void drawWeaponLine(Canvas canvas, float cx, float cy, float x1, float y1,
                                    float x2, float y2, float angle, int color, float width) {
            float cosine = (float) Math.cos(angle);
            float sine = (float) Math.sin(angle);
            line(canvas,
                    cx + x1 * cosine - y1 * sine, cy + x1 * sine + y1 * cosine,
                    cx + x2 * cosine - y2 * sine, cy + x2 * sine + y2 * cosine,
                    color, width);
        }

        private void drawMuzzleFlash(Canvas canvas, float cx, float cy, float angle, float elapsed) {
            float muzzleX = cx + (float) Math.sin(angle) * 44;
            float muzzleY = cy - (float) Math.cos(angle) * 44;
            float pulse = 1 + (elapsed * 80 % 1) * 0.25f;
            float[] points = new float[24];
            for (int i = 0; i < 12; i++) {
                float radius = (i % 2 == 0 ? 20 : 8) * pulse;
                float direction = i * (float) Math.PI / 6;
                points[i * 2] = muzzleX + (float) Math.cos(direction) * radius;
                points[i * 2 + 1] = muzzleY + (float) Math.sin(direction) * radius;
            }
            Path flash = polygon(points);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffedb65f);
            canvas.drawPath(flash, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setColor(0xfffff0b0);
            paint.setStrokeWidth(2);
            canvas.drawPath(flash, paint);
            paint.setStyle(Paint.Style.FILL);
            circle(canvas, muzzleX, muzzleY, 5, 0xfffff2b1);
        }

        private Path polygon(float[] points) {
            Path path = new Path();
            if (points.length < 2) return path;
            path.moveTo(points[0], points[1]);
            for (int i = 2; i < points.length; i += 2) {
                path.lineTo(points[i], points[i + 1]);
            }
            path.close();
            return path;
        }

        private void drawEjectedCase(Canvas canvas) {
            if (!lastShotWasLive || lastCaseTime == 0) return;
            float progress = (SystemClock.uptimeMillis() - lastCaseTime) / 720f;
            if (progress >= 1f) {
                lastShotWasLive = false;
                return;
            }
            float x = 485 + 35 * progress;
            float y = 418 - 52 * progress + 48 * progress * progress;
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xffd9a64d);
            canvas.drawOval(x - 4, y - 2.5f, x + 4, y + 2.5f, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(0xffffe39a);
            canvas.drawOval(x - 4, y - 2.5f, x + 4, y + 2.5f, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void lineCapRound(Canvas canvas, float x1, float y1, float x2, float y2,
                                  float width, int color) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setStrokeWidth(width);
            paint.setColor(color);
            canvas.drawLine(x1, y1, x2, y2, paint);
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setStrokeJoin(Paint.Join.MITER);
            paint.setStyle(Paint.Style.FILL);
        }

        private float clamp(float value) {
            return Math.max(0, Math.min(1, value));
        }

        private void updateShotAnimation() {
            if (animation != null
                    && SystemClock.uptimeMillis() - animation.startedAt >= animation.duration) {
                finishShot();
            }
        }

        private void updateWallImpact() {
            if (wallImpactStartedAt != 0
                    && SystemClock.uptimeMillis() - wallImpactStartedAt >= WALL_IMPACT_MS) {
                wallImpactStartedAt = 0;
            }
        }

        private void startWallImpact() {
            wallImpactStartedAt = SystemClock.uptimeMillis();
            playMetalClang();
        }

        private void playMetalClang() {
            if (!soundEnabled || metalClangTrack == null) return;
            if (metalClangTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                metalClangTrack.stop();
            }
            metalClangTrack.setPlaybackHeadPosition(0);
            metalClangTrack.play();
        }

        private void updateIntro() {
            long now = SystemClock.uptimeMillis();
            if (introSequence.isComplete(now)) {
                startNewGame();
                return;
            }
            int scene = introSequence.scene(now);
            if (scene != lastIntroScene) {
                lastIntroScene = scene;
                playIntroCue(scene);
            }
        }

        private void playIntroCue(int scene) {
            if (!soundEnabled) return;
            switch (scene) {
                case IntroSequence.FOREST:
                    startIntroAmbience();
                    break;
                case IntroSequence.HOUSE:
                    playIntroTrack(introCreakTrack);
                    playIntroTrack(introFootstepsTrack);
                    break;
                case IntroSequence.DESK:
                    playIntroTrack(introBootTrack);
                    break;
                case IntroSequence.SEARCH_PARROT:
                    playIntroTrack(introFootstepsTrack);
                    break;
                case IntroSequence.PARROT_BOOT:
                case IntroSequence.SIGNAL_SEARCH:
                    playIntroTrack(introTypingTrack);
                    break;
                case IntroSequence.KERNEL_PANIC:
                    playIntroTrack(introStingerTrack);
                    break;
                case IntroSequence.DOOR_SLAM:
                    playMetalClang();
                    break;
                case IntroSequence.MONSTER:
                    playIntroTrack(introStingerTrack);
                    playIntroTrack(introGrowlTrack);
                    break;
                default:
                    break;
            }
        }

        private void startIntroAmbience() {
            if (!soundEnabled || introAmbienceTrack == null
                    || introAmbienceTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) return;
            introAmbienceTrack.setPlaybackHeadPosition(0);
            introAmbienceTrack.play();
        }

        private void playIntroTrack(AudioTrack track) {
            if (!soundEnabled || track == null) return;
            if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop();
            track.setPlaybackHeadPosition(0);
            track.play();
        }

        private void stopTrack(AudioTrack track) {
            if (track == null) return;
            if (track.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) track.stop();
            if (track.getState() == AudioTrack.STATE_INITIALIZED) {
                track.setPlaybackHeadPosition(0);
            }
        }

        private void stopIntroAudio() {
            stopTrack(metalClangTrack);
            stopTrack(gunShotTrack);
            stopTrack(blankShotTrack);
            stopTrack(reloadTrack);
            stopTrack(itemTrack);
            stopTrack(introAmbienceTrack);
            stopTrack(introCreakTrack);
            stopTrack(introStingerTrack);
            stopTrack(introFootstepsTrack);
            stopTrack(introBootTrack);
            stopTrack(introTypingTrack);
            stopTrack(introGrowlTrack);
        }

        private void beginShot(String shooter, String target) {
            if (animation != null || state.gameOver || !state.turn.equals(shooter)) return;
            lastShotWasLive = state.nextRoundIsLive();
            float aimX;
            float aimY;
            if ("rival".equals(shooter)) {
                aimX = 452;
                aimY = "rival".equals(target) ? 231 : 369;
            } else {
                aimX = "self".equals(target) ? 478 : 451;
                aimY = "self".equals(target) ? 530 : 372;
            }
            animation = new ShotAnimation(shooter, target, aimX, aimY,
                    SystemClock.uptimeMillis(), "rival".equals(shooter)
                            ? RIVAL_SHOT_MS : PLAYER_SHOT_MS);
            if (soundEnabled) {
                playIntroTrack(lastShotWasLive ? gunShotTrack : blankShotTrack);
            }
            invalidate();
        }

        private void finishShot() {
            ShotAnimation completedShot = animation;
            if (completedShot == null) return;
            animation = null;
            statsShots++;
            String result = state.fire(completedShot.shooter, completedShot.target);
            if (result == null) {
                invalidate();
                return;
            }
            message = result;
            lastCaseTime = SystemClock.uptimeMillis();
            playShotFeedback(lastShotWasLive, result);
            if (state.gameOver) {
                if (state.rivalHealth == 0) statsWins++;
                else if (state.playerHealth == 0) statsLosses++;
            }
            if ("DIRECT_HIT".equals(result)) startWallImpact();
            if ("DIRECT_HIT".equals(result) || "RIVAL_SELF_HIT".equals(result)) {
                message = "HIT_RIVAL";
            }
            if ("rival".equals(state.turn)) scheduleAi();
            else if ("reload".equals(state.turn)) scheduleReload();
            saveGameSnapshot();
            invalidate();
        }

        private void button(Canvas canvas, float left, float top, float right, float bottom,
                            String label, int accent) {
            boolean active = "player".equals(state.turn) && !state.gameOver;
            int fill = !active ? 0xff222523 : (accent == RED ? 0xff482520 : 0xff1d332e);
            int border = active ? accent : 0xff42433d;
            rect(canvas, left, top, right, bottom, fill, border, 2);
            text(canvas, label, (left + right) / 2f, (top + bottom) / 2f + 5,
                    11, TEXT, true);
        }

        private void drawSmallButton(Canvas canvas, float left, float top, float right,
                                     float bottom, String label) {
            rect(canvas, left, top, right, bottom, PANEL_DARK, 0xff8d795c);
            text(canvas, label, (left + right) / 2f, (top + bottom) / 2f + 4,
                    10, TEXT, true);
        }

        private void drawMenuButton(Canvas canvas, float centerX, float centerY, String label) {
            drawMenuButton(canvas, centerX, centerY, label, 0xff927d5b);
        }

        private void drawMenuButton(Canvas canvas, float centerX, float centerY,
                                    String label, int color) {
            drawMenuButton(canvas, centerX, centerY, label, color, 300);
        }

        private void drawMenuButton(Canvas canvas, float centerX, float centerY,
                                    String label, int color, float width) {
            rect(canvas, centerX - width / 2f, centerY - 19,
                    centerX + width / 2f, centerY + 19,
                    0xff151a18, color, 1);
            rect(canvas, centerX - width / 2f + 2, centerY - 17,
                    centerX - width / 2f + 5, centerY + 17, color);
            text(canvas, label, centerX, centerY + 5, 12, TEXT, true);
        }

        private void panel(Canvas canvas, float left, float top, float right, float bottom,
                           int fill, int stroke) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(fill);
            canvas.drawRect(left, top, right, bottom, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(stroke);
            canvas.drawRect(left, top, right, bottom, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void rect(Canvas canvas, float left, float top, float right, float bottom, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawRect(left, top, right, bottom, paint);
        }

        private void rect(Canvas canvas, float left, float top, float right, float bottom,
                          int color, int outline) {
            rect(canvas, left, top, right, bottom, color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1);
            paint.setColor(outline);
            canvas.drawRect(left, top, right, bottom, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void rect(Canvas canvas, float left, float top, float right, float bottom,
                          int color, int outline, float strokeWidth) {
            rect(canvas, left, top, right, bottom, color);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(strokeWidth);
            paint.setColor(outline);
            canvas.drawRect(left, top, right, bottom, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void line(Canvas canvas, float x1, float y1, float x2, float y2,
                          int color, float width) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(width);
            paint.setColor(color);
            canvas.drawLine(x1, y1, x2, y2, paint);
            paint.setStyle(Paint.Style.FILL);
        }

        private void circle(Canvas canvas, float x, float y, float radius, int color) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            canvas.drawCircle(x, y, radius, paint);
        }

        private void text(Canvas canvas, String label, float x, float y, float size,
                          int color, boolean bold) {
            text(canvas, label, x, y, size, color, bold, false);
        }

        private void text(Canvas canvas, String label, float x, float y, float size,
                          int color, boolean bold, boolean leftAligned) {
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(color);
            paint.setTextSize(size);
            paint.setTextScaleX(1f);
            paint.setTypeface(bold ? boldTypeface : normalTypeface);
            paint.setTextAlign(leftAligned ? Paint.Align.LEFT : Paint.Align.CENTER);
            canvas.drawText(label, x, y, paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (event.getAction() != MotionEvent.ACTION_UP) return true;
            float x = screenTransform.toGameX(event.getX());
            float y = screenTransform.toGameY(event.getY());
            if (x < 0 || x > 900 || y < 0 || y > 620) return true;
            if ("intro".equals(screen)) {
                if (inside(x, y, 796, 570, 875, 604)) finishIntro();
                performClick();
                return true;
            } else if ("menu".equals(screen)) {
                handleMenuTap(x, y);
                performClick();
                return true;
            }
            if (state.gameOver) {
                if (inside(x, y, 353, 418, 547, 464)) startNewGame();
            } else if (y >= 145 && y <= 188) {
                for (int i = 0; i < ITEM_NAMES.length; i++) {
                    float left = 210 + i * 96;
                    if (inside(x, y, left, 145, left + 86, 188)) {
                        useItem(ITEM_NAMES[i]);
                        break;
                    }
                }
            } else if (inside(x, y, 229, 553, 431, 599)) {
                shoot("rival");
            } else if (inside(x, y, 469, 553, 671, 599)) {
                shoot("self");
            }
            performClick();
            return true;
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }

        private void handleMenuTap(float x, float y) {
            if ("main".equals(menuPage)) {
                if (inside(x, y, 240, 239, 660, 277)) {
                    if (state.round > 0 && !state.gameOver) {
                        screen = "game";
                        resume();
                        invalidate();
                    } else startNewGame();
                } else if (inside(x, y, 240, 291, 660, 329)) {
                    startNewGame();
                } else if (inside(x, y, 240, 343, 660, 381)) {
                    menuPage = "settings";
                } else if (inside(x, y, 240, 395, 660, 433)) {
                    menuPage = "system";
                }
            } else if ("settings".equals(menuPage)) {
                if (inside(x, y, 250, 247, 650, 285)) {
                    language = "en".equals(language) ? "et" : "en";
                    savePreference("language", language);
                } else if (inside(x, y, 200, 299, 440, 337)) {
                    soundEnabled = !soundEnabled;
                    savePreference("sound", soundEnabled);
                } else if (inside(x, y, 460, 299, 700, 337)) {
                    hapticsEnabled = !hapticsEnabled;
                    savePreference("haptics", hapticsEnabled);
                } else if (inside(x, y, 250, 351, 650, 389)) {
                    difficulty = "easy".equals(difficulty) ? "normal"
                            : "normal".equals(difficulty) ? "hard" : "easy";
                    savePreference("difficulty", difficulty);
                } else if (inside(x, y, 250, 403, 650, 441)) {
                    menuPage = "main";
                }
            } else if ("system".equals(menuPage)) {
                if (inside(x, y, 250, 467, 650, 505)) {
                    menuPage = "main";
                }
            }
            invalidate();
        }

        private boolean inside(float x, float y, float left, float top,
                               float right, float bottom) {
            return x >= left && x <= right && y >= top && y <= bottom;
        }

        private void savePreference(String key, String value) {
            getContext().getSharedPreferences("alfred_shot_s2", Context.MODE_PRIVATE)
                    .edit().putString(key, value).apply();
        }

        private void savePreference(String key, boolean value) {
            getContext().getSharedPreferences("alfred_shot_s2", Context.MODE_PRIVATE)
                    .edit().putBoolean(key, value).apply();
        }

        private void restoreGameSnapshot(SharedPreferences preferences) {
            int savedRound = preferences.getInt("game_round", -1);
            if (savedRound < 0) return;
            try {
                state.restoreSnapshot(
                        savedRound,
                        preferences.getInt("game_player_health", GameState.HEALTH),
                        preferences.getInt("game_rival_health", GameState.HEALTH),
                        preferences.getInt("game_chamber_index", 0),
                        preferences.getBoolean("game_over", false),
                        preferences.getString("game_turn", "player"),
                        preferences.getString("game_chamber", "000000"));
                state.restoreItems(
                        preferences.getString("game_items", "00000"),
                        preferences.getBoolean("game_saw", false),
                        preferences.getBoolean("game_cuffed", false));
                message = preferences.getString("game_message", "READY");
            } catch (IllegalArgumentException invalidSnapshot) {
                preferences.edit()
                        .remove("game_round")
                        .remove("game_player_health")
                        .remove("game_rival_health")
                        .remove("game_chamber_index")
                        .remove("game_over")
                        .remove("game_turn")
                        .remove("game_chamber")
                        .remove("game_items")
                        .remove("game_saw")
                        .remove("game_cuffed")
                        .remove("game_message")
                        .apply();
            }
        }

        void saveGameSnapshot() {
            getContext().getSharedPreferences("alfred_shot_s2", Context.MODE_PRIVATE)
                    .edit()
                    .putInt("game_round", state.round)
                    .putInt("game_player_health", state.playerHealth)
                    .putInt("game_rival_health", state.rivalHealth)
                    .putInt("game_chamber_index", state.chamberIndex)
                    .putBoolean("game_over", state.gameOver)
                    .putString("game_turn", state.turn)
                    .putString("game_chamber", state.snapshotChamber())
                    .putString("game_items", state.snapshotItems())
                    .putBoolean("game_saw", state.sawActive)
                    .putBoolean("game_cuffed", state.rivalCuffed)
                    .putString("game_message", message)
                    .putInt("stats_shots", statsShots)
                    .putInt("stats_items", statsItems)
                    .putInt("stats_wins", statsWins)
                    .putInt("stats_losses", statsLosses)
                    .apply();
        }

        private void startNewGame() {
            handler.removeCallbacksAndMessages(null);
            toneGenerator.stopTone();
            stopIntroAudio();
            ((MainActivity) getContext()).hide3DIntro();
            introSequence.skip();
            lastIntroScene = -1;
            aiThinking = false;
            animation = null;
            animationSuspendedAt = 0;
            lastShotWasLive = false;
            wallImpactStartedAt = 0;
            state.newGame();
            roundBriefing.start(state, SystemClock.uptimeMillis());
            screen = "game";
            menuPage = "main";
            message = "READY";
            handler.post(frameTick);
            saveGameSnapshot();
            invalidate();
        }

        private void startIntro() {
            handler.removeCallbacksAndMessages(null);
            toneGenerator.stopTone();
            stopIntroAudio();
            introSequence.start(SystemClock.uptimeMillis());
            lastIntroScene = -1;
            aiThinking = false;
            animation = null;
            animationSuspendedAt = 0;
            lastShotWasLive = false;
            wallImpactStartedAt = 0;
            paused = false;
            screen = "intro";
            menuPage = "main";
            ((MainActivity) getContext()).show3DIntro();
            handler.post(frameTick);
            invalidate();
        }

        private void finishIntro() {
            if (!"intro".equals(screen)) return;
            introSequence.skip();
            startNewGame();
        }

        private void openMenu() {
            roundBriefing.pause(SystemClock.uptimeMillis());
            if (aiTurn != null) handler.removeCallbacks(aiTurn);
            if (reloadTurn != null) handler.removeCallbacks(reloadTurn);
            if (animation != null && animationSuspendedAt == 0) {
                animationSuspendedAt = SystemClock.uptimeMillis();
            }
            aiThinking = false;
            screen = "menu";
            menuPage = "main";
            saveGameSnapshot();
            invalidate();
        }

        private void shoot(String target) {
            if (!"player".equals(state.turn) || state.gameOver || paused || animation != null) return;
            beginShot("player", target);
            if (hapticsEnabled) {
                performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
        }

        private void useItem(String itemName) {
            if (paused || animation != null || !"player".equals(state.turn)) return;
            String result = state.useItem(itemName);
            if (result == null) return;
            statsItems++;
            message = result;
            playIntroTrack(itemTrack);
            if (hapticsEnabled) {
                performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
            }
            if ("BEER_USED".equals(result) && "reload".equals(state.turn)) {
                scheduleReload();
            }
            saveGameSnapshot();
            invalidate();
        }

        private void playShotFeedback(boolean live, String result) {
            if (!soundEnabled) return;
            if (live) {
                playIntroTrack(metalClangTrack);
            } else if (result != null
                    && (result.startsWith("BLANK") || result.startsWith("PLAYER_BLANK")
                    || result.startsWith("RIVAL_BLANK"))) {
                playIntroTrack(blankShotTrack);
            }
        }

        private void scheduleAi() {
            if (paused || state.gameOver || aiThinking || animation != null) return;
            aiThinking = true;
            invalidate();
            aiTurn = () -> {
                aiThinking = false;
                if (paused || state.gameOver || !"rival".equals(state.turn)) return;
                if (state.rivalCuffed) {
                    state.rivalCuffed = false;
                    state.turn = "player";
                    message = "HANDCUFFS_USED";
                    saveGameSnapshot();
                    invalidate();
                    return;
                }
                float playerChance;
                if ("easy".equals(difficulty)) {
                    playerChance = 0.55f;
                } else if ("hard".equals(difficulty)) {
                    playerChance = state.playerHealth <= state.rivalHealth ? 0.82f : 0.72f;
                } else {
                    playerChance = 0.68f;
                }
                playerChance = Math.min(0.9f, playerChance
                        + (GameState.HEALTH - state.rivalHealth) * 0.04f);
                String target = random.nextFloat() < playerChance ? "player" : "rival";
                beginShot("rival", target);
                invalidate();
            };
            handler.postDelayed(aiTurn, 900);
        }

        private void scheduleReload() {
            if (paused || state.gameOver || animation != null) return;
            message = "RELOADING";
            playIntroTrack(reloadTrack);
            invalidate();
            reloadTurn = () -> {
                if (paused || state.gameOver || !"reload".equals(state.turn)) return;
                state.loadChamber();
                state.awardRoundItems();
                roundBriefing.start(state, SystemClock.uptimeMillis());
                message = "RELOADED";
                saveGameSnapshot();
                invalidate();
            };
            handler.postDelayed(reloadTurn, 950);
        }

        private static final class ShotAnimation {
            final String shooter;
            final String target;
            final float aimX;
            final float aimY;
            long startedAt;
            final long duration;

            ShotAnimation(String shooter, String target, float aimX, float aimY,
                          long startedAt, long duration) {
                this.shooter = shooter;
                this.target = target;
                this.aimX = aimX;
                this.aimY = aimY;
                this.startedAt = startedAt;
                this.duration = duration;
            }
        }
    }
}
