package ee.alfredgames.shots2;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.opengl.Matrix;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;

final class Intro3DView extends GLSurfaceView {
    private static final long FRAME_DELAY_MS = 42;
    private final Handler renderHandler = new Handler(Looper.getMainLooper());
    private View overlayView;
    private final Runnable renderTick = new Runnable() {
        @Override
        public void run() {
            if (getWindowToken() == null) return;
            requestRender();
            if (overlayView != null) overlayView.invalidate();
            renderHandler.postDelayed(this, FRAME_DELAY_MS);
        }
    };

    Intro3DView(Context context, IntroSequence sequence) {
        super(context);
        setEGLContextClientVersion(2);
        setZOrderMediaOverlay(true);
        setRenderer(new SceneRenderer(sequence));
        setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
    }

    void startRendering() {
        renderHandler.removeCallbacks(renderTick);
        requestRender();
        renderHandler.post(renderTick);
    }

    void setOverlayView(View overlayView) {
        this.overlayView = overlayView;
    }

    @Override
    public void onPause() {
        renderHandler.removeCallbacks(renderTick);
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        startRendering();
    }

    @Override
    protected void onDetachedFromWindow() {
        renderHandler.removeCallbacks(renderTick);
        super.onDetachedFromWindow();
    }

    private static final class SceneRenderer implements GLSurfaceView.Renderer {
        private static final int CUBE = 0;
        private static final int SPHERE = 1;
        private static final int CONE = 2;
        private static final int CYLINDER = 3;
        private static final int MAT_DEFAULT = 0;
        private static final int MAT_WOOD = 1;
        private static final int MAT_LEAVES = 2;
        private static final int MAT_METAL = 3;
        private static final int MAT_SKIN = 4;
        private static final int MAT_CLOTH = 5;
        private static final int MAT_GROUND = 6;
        private static final int MAT_SCREEN = 7;
        private static final int MAT_EYE = 8;
        private static final String TAG = "AlfredShotS2-3D";
        private static final float FOG_R = 0.035f;
        private static final float FOG_G = 0.055f;
        private static final float FOG_B = 0.05f;
        private static final String VERTEX_SHADER =
                "precision mediump float;\n"
                + "uniform mat4 uMvpMatrix;\n"
                + "uniform mat4 uModelMatrix;\n"
                + "uniform vec3 uCameraPosition;\n"
                + "attribute vec3 aPosition;\n"
                + "attribute vec3 aNormal;\n"
                + "attribute vec2 aTexCoord;\n"
                + "uniform vec4 uColor;\n"
                + "varying vec2 vTexCoord;\n"
                + "varying vec3 vWorldPosition;\n"
                + "varying vec3 vWorldNormal;\n"
                + "varying float vDistance;\n"
                + "varying float vAlpha;\n"
                + "void main() {\n"
                + "  vec4 worldPosition = uModelMatrix * vec4(aPosition, 1.0);\n"
                + "  vWorldPosition = worldPosition.xyz;\n"
                + "  vec3 modelScale = vec3(length(uModelMatrix[0].xyz),\n"
                + "      length(uModelMatrix[1].xyz), length(uModelMatrix[2].xyz));\n"
                + "  vWorldNormal = normalize(mat3(uModelMatrix)\n"
                + "      * (aNormal / max(modelScale, vec3(0.001))));\n"
                + "  vTexCoord = aTexCoord;\n"
                + "  vDistance = length(worldPosition.xyz - uCameraPosition);\n"
                + "  vAlpha = uColor.a;\n"
                + "  gl_Position = uMvpMatrix * vec4(aPosition, 1.0);\n"
                + "}\n";
        private static final String FRAGMENT_SHADER =
                "precision mediump float;\n"
                + "uniform vec3 uFogColor;\n"
                + "uniform vec3 uCameraPosition;\n"
                + "uniform vec3 uCameraForward;\n"
                + "uniform vec4 uColor;\n"
                + "uniform float uMaterialType;\n"
                + "uniform float uTime;\n"
                + "uniform sampler2D uScreenTexture;\n"
                + "uniform float uUseTexture;\n"
                + "varying vec2 vTexCoord;\n"
                + "varying vec3 vWorldPosition;\n"
                + "varying vec3 vWorldNormal;\n"
                + "varying float vDistance;\n"
                + "varying float vAlpha;\n"
                + "float hash31(vec3 p) {\n"
                + "  return fract(sin(dot(p, vec3(12.9898, 78.233, 37.719))) * 43758.5453);\n"
                + "}\n"
                + "void main() {\n"
                + "  vec3 p = vWorldPosition;\n"
                + "  vec3 n = normalize(vWorldNormal);\n"
                + "  float broad = 0.5 + 0.25 * sin(p.x * 2.7\n"
                + "      + sin(p.z * 1.9) * 0.8 + p.y * 1.4)\n"
                + "      + 0.25 * cos(p.y * 3.1 - p.z * 2.3);\n"
                + "  float fine = 0.5 + 0.25 * sin(p.x * 19.1\n"
                + "      + sin(p.z * 12.7) * 1.3 + p.y * 16.3)\n"
                + "      + 0.25 * cos(p.y * 22.3 - p.z * 17.1\n"
                + "      + sin(p.x * 9.7));\n"
                + "  vec3 albedo = uColor.rgb * (0.78 + 0.22 * broad);\n"
                + "  vec3 screen = texture2D(uScreenTexture, vTexCoord).rgb * uColor.rgb;\n"
                + "  if (uMaterialType > 7.5) {\n"
                + "    gl_FragColor = vec4(uColor.rgb, vAlpha);\n"
                + "    return;\n"
                + "  }\n"
                + "  if (uUseTexture > 0.5) {\n"
                + "    float screenFlicker = 0.92 + 0.08 * sin(uTime * 31.0);\n"
                + "    gl_FragColor = vec4(screen * screenFlicker, vAlpha);\n"
                + "    return;\n"
                + "  }\n"
                + "  albedo = mix(albedo, screen, uUseTexture);\n"
                + "  if (uMaterialType > 0.5 && uMaterialType < 1.5) {\n"
                + "    float grain = sin((p.x * 17.0 + p.z * 11.0 + broad * 2.0) * 2.0);\n"
                + "    float cracks = step(0.965, hash31(floor(p * vec3(2.0, 29.0, 2.0))));\n"
                + "    albedo *= 0.82 + 0.12 * grain + 0.10 * fine - cracks * 0.28;\n"
                + "  } else if (uMaterialType > 1.5 && uMaterialType < 2.5) {\n"
                + "    albedo *= 0.65 + 0.45 * broad;\n"
                + "  } else if (uMaterialType > 2.5 && uMaterialType < 3.5) {\n"
                + "    float rust = 0.5 + 0.25 * sin(p.x * 34.0\n"
                + "        + sin(p.y * 17.0)) + 0.25 * cos(p.z * 29.0 - p.y * 11.0);\n"
                + "    albedo *= 0.72 + 0.22 * fine + 0.18 * rust;\n"
                + "  } else if (uMaterialType > 3.5 && uMaterialType < 4.5) {\n"
                + "    float mottling = 0.5 + 0.25 * sin(p.x * 11.0\n"
                + "        + sin(p.z * 8.0) * 1.2) + 0.25 * cos(p.y * 17.0 + p.z * 5.0);\n"
                + "    albedo *= 0.82 + 0.24 * mottling;\n"
                + "  } else if (uMaterialType > 4.5 && uMaterialType < 5.5) {\n"
                + "    float weave = sin(p.x * 39.0 + sin(p.z * 9.0))\n"
                + "        * sin(p.y * 31.0 + p.z * 7.0);\n"
                + "    albedo *= 0.88 + 0.045 * weave + 0.08 * fine;\n"
                + "  } else if (uMaterialType > 5.5 && uMaterialType < 6.5) {\n"
                + "    float earth = 0.5 + 0.25 * sin(p.x * 9.0 + p.z * 7.0)\n"
                + "        + 0.25 * cos(p.y * 13.0 - p.z * 11.0);\n"
                + "    albedo *= 0.68 + 0.42 * earth;\n"
                + "  } else if (uMaterialType > 6.5) {\n"
                + "    float scan = 0.94 + 0.06 * sin(p.y * 180.0 + uTime * 2.0);\n"
                + "    albedo *= scan * (0.88 + 0.12 * fine);\n"
                + "  } else {\n"
                + "    albedo *= 0.88 + 0.12 * fine;\n"
                + "  }\n"
                + "  vec3 flashVector = uCameraPosition - p;\n"
                + "  float flashDistance = max(length(flashVector), 0.001);\n"
                + "  vec3 flashDirection = flashVector / flashDistance;\n"
                + "  float beam = smoothstep(0.70, 0.95,\n"
                + "      dot(normalize(uCameraForward), -flashDirection));\n"
                + "  float attenuation = 1.0 / (1.0 + flashDistance * flashDistance * 0.16);\n"
                + "  float flashlight = beam * attenuation * max(dot(n, flashDirection), 0.0);\n"
                + "  vec3 lampVector = vec3(1.0, 3.0, 8.5) - p;\n"
                + "  float lampDistance = max(length(lampVector), 0.001);\n"
                + "  vec3 lampDirection = lampVector / lampDistance;\n"
                + "  float lamp = max(dot(n, lampDirection), 0.0)\n"
                + "      / (1.0 + lampDistance * lampDistance * 0.14);\n"
                + "  vec3 viewDirection = normalize(uCameraPosition - p);\n"
                + "  vec3 halfDirection = normalize(flashDirection + viewDirection);\n"
                + "  float specular = pow(max(dot(n, halfDirection), 0.0), 28.0)\n"
                + "      * flashlight * 0.24;\n"
                + "  float daylight = max(dot(n, normalize(vec3(-0.38, 0.82, -0.41))), 0.0);\n"
                + "  vec3 lit = albedo * (0.16 + daylight * 0.22\n"
                + "      + flashlight * 1.45 + lamp * 0.62)\n"
                + "      + vec3(specular, specular * 0.82, specular * 0.58);\n"
                + "  float fog = clamp((vDistance - 8.0) / 25.0, 0.0, 0.88);\n"
                + "  vec3 color = mix(lit, uFogColor, fog);\n"
                + "  gl_FragColor = vec4(color, vAlpha);\n"
                + "}\n";

        private final IntroSequence sequence;
        private final List<Prop> props = new ArrayList<>();
        private final float[] projection = new float[16];
        private final float[] view = new float[16];
        private final float[] viewProjection = new float[16];
        private final float[] model = new float[16];
        private final float[] modelViewProjection = new float[16];
        private Mesh[] meshes;
        private int program;
        private int positionAttribute;
        private int normalAttribute;
        private int texCoordAttribute;
        private int modelUniform;
        private int mvpUniform;
        private int colorUniform;
        private int cameraUniform;
        private int cameraForwardUniform;
        private int materialUniform;
        private int timeUniform;
        private int screenTextureUniform;
        private int useTextureUniform;
        private int fogUniform;
        private int screenTexture;
        private int lastScreenScene = -1;
        private long lastScreenUpdate;
        private int surfaceWidth = 1;
        private int surfaceHeight = 1;

        SceneRenderer(IntroSequence sequence) {
            this.sequence = sequence;
        }

        @Override
        public void onSurfaceCreated(javax.microedition.khronos.opengles.GL10 unused,
                                     javax.microedition.khronos.egl.EGLConfig config) {
            GLES20.glClearColor(FOG_R, FOG_G, FOG_B, 1);
            GLES20.glEnable(GLES20.GL_DEPTH_TEST);
            GLES20.glDepthFunc(GLES20.GL_LEQUAL);
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            GLES20.glDisable(GLES20.GL_CULL_FACE);

            program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
            if (program == 0) return;
            positionAttribute = GLES20.glGetAttribLocation(program, "aPosition");
            normalAttribute = GLES20.glGetAttribLocation(program, "aNormal");
            texCoordAttribute = GLES20.glGetAttribLocation(program, "aTexCoord");
            modelUniform = GLES20.glGetUniformLocation(program, "uModelMatrix");
            mvpUniform = GLES20.glGetUniformLocation(program, "uMvpMatrix");
            colorUniform = GLES20.glGetUniformLocation(program, "uColor");
            cameraUniform = GLES20.glGetUniformLocation(program, "uCameraPosition");
            cameraForwardUniform = GLES20.glGetUniformLocation(program, "uCameraForward");
            materialUniform = GLES20.glGetUniformLocation(program, "uMaterialType");
            timeUniform = GLES20.glGetUniformLocation(program, "uTime");
            screenTextureUniform = GLES20.glGetUniformLocation(program, "uScreenTexture");
            useTextureUniform = GLES20.glGetUniformLocation(program, "uUseTexture");
            fogUniform = GLES20.glGetUniformLocation(program, "uFogColor");
            int[] textureHandles = new int[1];
            GLES20.glGenTextures(1, textureHandles, 0);
            screenTexture = textureHandles[0];
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, screenTexture);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER,
                    GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER,
                    GLES20.GL_LINEAR);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S,
                    GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T,
                    GLES20.GL_CLAMP_TO_EDGE);
            GLES20.glUseProgram(program);
            GLES20.glUniform1i(screenTextureUniform, 0);
            lastScreenScene = -1;
            meshes = new Mesh[]{cubeMesh(), sphereMesh(), coneMesh(), cylinderMesh()};
            createWorld();
        }

        @Override
        public void onSurfaceChanged(javax.microedition.khronos.opengles.GL10 unused,
                                     int width, int height) {
            surfaceWidth = Math.max(1, width);
            surfaceHeight = Math.max(1, height);
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight);
            Matrix.perspectiveM(projection, 0, 62,
                    surfaceWidth / (float) surfaceHeight, 0.08f, 90);
        }

        @Override
        public void onDrawFrame(javax.microedition.khronos.opengles.GL10 unused) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
            if (program == 0 || meshes == null || !sequence.isRunning()) return;

            long now = SystemClock.uptimeMillis();
            int scene = sequence.scene(now);
            float progress = sequence.sceneProgress(now);
            float[] camera = cameraForScene(scene, progress, now);
            Matrix.setLookAtM(view, 0,
                    camera[0], camera[1], camera[2],
                    camera[3], camera[4], camera[5],
                    0, 1, 0);
            Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0);

            GLES20.glUseProgram(program);
            GLES20.glUniform3f(cameraUniform, camera[0], camera[1], camera[2]);
            float forwardX = camera[3] - camera[0];
            float forwardY = camera[4] - camera[1];
            float forwardZ = camera[5] - camera[2];
            float forwardLength = (float) Math.sqrt(forwardX * forwardX
                    + forwardY * forwardY + forwardZ * forwardZ);
            GLES20.glUniform3f(cameraForwardUniform, forwardX / forwardLength,
                    forwardY / forwardLength, forwardZ / forwardLength);
            GLES20.glUniform1f(timeUniform, now / 1000f);
            GLES20.glUniform3f(fogUniform, FOG_R, FOG_G, FOG_B);
            for (Prop prop : props) drawProp(prop);
            drawDoor(scene, progress);
            drawComputerScreen(scene, now);
            if (scene == IntroSequence.MONSTER) drawMonster(progress, now);
        }

        private void createWorld() {
            props.clear();
            add(CUBE, 0, -0.18f, -8, 42, 0.35f, 36, 0xff111a15, MAT_GROUND);
            add(CUBE, 0, 0.01f, -8, 2.8f, 0.05f, 35, 0xff29291f, MAT_GROUND);

            float[] treeZ = {-18, -14, -10, -6, -2, 2};
            float[] treeX = {-5.6f, 5.2f, -6.5f, 6.3f, -5.2f, 5.7f};
            for (int i = 0; i < treeZ.length; i++) {
                float height = 0.86f + (i % 3) * 0.12f;
                add(CYLINDER, treeX[i], 1.8f * height, treeZ[i],
                        0.32f * height, 3.6f * height, 0.32f * height,
                        0xff30271d, MAT_WOOD);
                add(CONE, treeX[i], 3.9f * height, treeZ[i],
                        2.25f * height, 3.1f * height, 2.25f * height,
                        0xff10241a, MAT_LEAVES);
                add(CONE, treeX[i], 5.25f * height, treeZ[i],
                        1.55f * height, 2.7f * height, 1.55f * height,
                        0xff14291d, MAT_LEAVES);
                float farX = -treeX[i] * 1.48f;
                add(CYLINDER, farX, 1.5f * height, treeZ[i] - 1.2f,
                        0.28f * height, 3.0f * height, 0.28f * height,
                        0xff29241b, MAT_WOOD);
                add(CONE, farX, 3.9f * height, treeZ[i] - 1.2f,
                        2.1f * height, 3.2f * height, 2.1f * height,
                        0xff0d1d16, MAT_LEAVES);
            }

            add(CUBE, -2.55f, 1.5f, 0, 2.9f, 3, 0.3f, 0xff423728, MAT_WOOD);
            add(CUBE, 2.55f, 1.5f, 0, 2.9f, 3, 0.3f, 0xff423728, MAT_WOOD);
            add(CUBE, 0, 2.85f, 0, 2.2f, 0.35f, 0.3f, 0xff29251d, MAT_WOOD);
            add(CUBE, -4, 1.8f, 6, 0.3f, 3.6f, 12, 0xff302a21, MAT_WOOD);
            add(CUBE, 4, 1.8f, 6, 0.3f, 3.6f, 12, 0xff29271f, MAT_WOOD);
            add(CUBE, 0, 1.8f, 12, 8, 3.6f, 0.3f, 0xff302b23, MAT_WOOD);
            add(CUBE, 0, -0.02f, 6, 8, 0.18f, 12, 0xff201d17, MAT_WOOD);
            for (int board = 0; board < 8; board++) {
                add(CUBE, -3.5f + board, 0.082f, 6, 0.018f, 0.01f, 11.6f,
                        0xff493d2d, MAT_WOOD);
            }
            for (int beam = 0; beam < 6; beam++) {
                add(CUBE, 0, 3.48f, 1 + beam * 2, 8, 0.18f, 0.2f,
                        0xff211d17, MAT_WOOD);
            }
            for (int plank = 0; plank < 10; plank++) {
                float z = 0.55f + plank * 1.12f;
                add(CUBE, -3.82f, 1.8f, z, 0.035f, 3.1f, 0.045f,
                        plank % 2 == 0 ? 0xff42382a : 0xff30281f, MAT_WOOD);
                add(CUBE, 3.82f, 1.8f, z, 0.035f, 3.1f, 0.045f,
                        plank % 2 == 0 ? 0xff342d23 : 0xff25231e, MAT_WOOD);
            }
            add(CUBE, -2, 4.05f, 6, 4.8f, 0.24f, 12.5f, 0xff211e18,
                    MAT_WOOD, 0, 0, 29);
            add(CUBE, 2, 4.05f, 6, 4.8f, 0.24f, 12.5f, 0xff1a1915,
                    MAT_WOOD, 0, 0, -29);
            add(CUBE, 3.82f, 2.1f, 4.1f, 0.1f, 1.2f, 1.6f,
                    0xff1a2722, MAT_METAL);
            add(CUBE, -3.82f, 2.1f, 8.5f, 0.1f, 1.2f, 1.6f,
                    0xff19251f, MAT_METAL);
            add(CUBE, -3.18f, 1.55f, 2.4f, 1.05f, 3.1f, 0.82f,
                    0xff171d1a, MAT_METAL);
            add(CUBE, -3.18f, 1.55f, 6.2f, 1.05f, 3.1f, 0.82f,
                    0xff151b18, MAT_METAL);
            add(CUBE, 3.18f, 1.55f, 2.4f, 1.05f, 3.1f, 0.82f,
                    0xff171d1a, MAT_METAL);
            add(CUBE, 3.18f, 1.55f, 6.2f, 1.05f, 3.1f, 0.82f,
                    0xff151b18, MAT_METAL);
            for (int rack = 0; rack < 4; rack++) {
                float rackZ = rack == 0 || rack == 1 ? 2.4f : 6.2f;
                float rackX = rack % 2 == 0 ? -3.18f : 3.18f;
                for (int server = 0; server < 5; server++) {
                    float y = 0.55f + server * 0.52f;
                    add(CUBE, rackX, y, rackZ - 0.43f, 0.88f, 0.34f, 0.05f,
                            0xff242c27, MAT_METAL);
                    for (int light = 0; light < 3; light++) {
                        add(CUBE, rackX - 0.32f + light * 0.27f, y,
                                rackZ - 0.462f, 0.045f, 0.025f, 0.012f,
                                (server + light + rack) % 3 == 0 ? 0xff74db98
                                        : 0xffca7044, MAT_SCREEN);
                    }
                }
            }
            addSegment(-3.15f, 0.12f, 2.4f, -2.7f, 0.08f, 5.1f,
                    0.032f, 0xff151812, MAT_METAL);
            addSegment(-2.7f, 0.08f, 5.1f, -1.3f, 0.08f, 7.2f,
                    0.032f, 0xff151812, MAT_METAL);
            addSegment(3.15f, 0.12f, 2.4f, 2.45f, 0.08f, 5.0f,
                    0.032f, 0xff151812, MAT_METAL);
            addSegment(2.45f, 0.08f, 5.0f, 1.2f, 0.08f, 8.8f,
                    0.032f, 0xff151812, MAT_METAL);
            for (int wire = 0; wire < 5; wire++) {
                float z = 1.8f + wire * 1.45f;
                addSegment(-3.55f, 3.28f - wire * 0.04f, z,
                        -1.8f - wire * 0.18f, 2.45f - wire * 0.08f, z + 0.7f,
                        0.018f, 0xff0d100e, MAT_METAL);
            }

            add(CUBE, 0.2f, 0.88f, 10.1f, 5.2f, 0.18f, 2.5f,
                    0xff63482f, MAT_WOOD);
            add(CUBE, -1.95f, 0.3f, 10.65f, 0.22f, 0.62f, 0.22f,
                    0xff43372a, MAT_WOOD);
            add(CUBE, 2.35f, 0.3f, 10.65f, 0.22f, 0.62f, 0.22f,
                    0xff43372a, MAT_WOOD);
            add(CUBE, 0.2f, 0.55f, 11.15f, 4.8f, 0.45f, 0.18f,
                    0xff382d22, MAT_WOOD);
            add(CYLINDER, 1.2f, 3.25f, 8.5f, 0.035f, 0.55f, 0.035f,
                    0xff292b27, MAT_METAL);
            add(SPHERE, 1.2f, 2.96f, 8.5f, 0.11f, 0.18f, 0.11f,
                    0xffc48d46, MAT_METAL);
            add(CYLINDER, -2.35f, 1.14f, 9.2f, 0.12f, 0.26f, 0.12f,
                    0xff383a34, MAT_METAL);
            add(CUBE, -2.35f, 1.28f, 9.2f, 0.25f, 0.04f, 0.25f,
                    0xff524737, MAT_WOOD);

            add(CUBE, -0.85f, 1.92f, 10, 2.6f, 1.75f, 0.85f,
                    0xff484d47, MAT_METAL);
            add(CUBE, -0.85f, 1.12f, 9.51f, 2.3f, 0.22f, 0.07f,
                    0xff292b26, MAT_METAL);
            add(CUBE, -0.85f, 1.01f, 10, 0.65f, 0.12f, 0.55f,
                    0xff50564e, MAT_METAL);
            for (int vent = 0; vent < 8; vent++) {
                add(CUBE, -1.7f + vent * 0.24f, 1.08f, 9.47f,
                        0.12f, 0.018f, 0.012f, 0xff090b09, MAT_METAL);
            }
            for (int row = 0; row < 3; row++) {
                for (int key = 0; key < 9; key++) {
                    add(CUBE, -1.45f + key * 0.15f, 1.005f, 8.72f + row * 0.12f,
                            0.11f, 0.025f, 0.065f, 0xff6b6454, MAT_METAL);
                }
            }
            add(CUBE, 1.75f, 1.82f, 10.05f, 1.65f, 1.22f, 0.14f,
                    0xff171c19, MAT_METAL);
            add(CYLINDER, 1.75f, 1.2f, 9.99f, 0.035f, 1.55f, 0.035f,
                    0xff303733, MAT_METAL, 0, 0, 90);
            add(CUBE, 1.1f, 1.03f, 9.55f, 0.12f, 0.12f, 0.72f,
                    0xff343a34, MAT_METAL);
            add(CUBE, 2.4f, 1.03f, 9.55f, 0.12f, 0.12f, 0.72f,
                    0xff343a34, MAT_METAL);
            add(CUBE, 1.75f, 1.14f, 9.55f, 1.9f, 0.1f, 1,
                    0xff202622, MAT_METAL);
            add(CUBE, 1.75f, 1.197f, 9.55f, 1.62f, 0.014f, 0.78f,
                    0xff111714, MAT_DEFAULT);
            add(CUBE, 1.75f, 1.207f, 9.22f, 0.56f, 0.012f, 0.16f,
                    0xff292f2b, MAT_METAL);
            add(CUBE, 1.75f, 1.214f, 9.32f, 0.58f, 0.012f, 0.018f,
                    0xff7c7055, MAT_METAL);
            for (int row = 0; row < 5; row++) {
                for (int key = 0; key < 12; key++) {
                    float keyX = 1.18f + key * 0.103f;
                    float keyZ = 9.39f + row * 0.105f;
                    add(CUBE, keyX, 1.215f, keyZ, 0.073f, 0.018f, 0.061f,
                            (row == 0 && key == 11) ? 0xff81704d : 0xff626a63,
                            MAT_METAL);
                }
            }
            add(SPHERE, 1.75f, 1.232f, 9.6f, 0.035f, 0.018f, 0.035f,
                    0xffbd382b, MAT_METAL);
            add(CUBE, -3.25f, 1.45f, 5, 1.15f, 2.9f, 0.65f,
                    0xff30261c, MAT_WOOD);
            for (int shelf = 0; shelf < 4; shelf++) {
                add(CUBE, -3.25f, 0.55f + shelf * 0.68f, 4.62f,
                        1.08f, 0.07f, 0.72f, 0xff493a2a);
            }
            for (int book = 0; book < 8; book++) {
                float bookX = -3.68f + book * 0.12f;
                float bookHeight = 0.23f + (book % 3) * 0.04f;
                add(CUBE, bookX, 0.72f + bookHeight * 0.5f, 4.52f,
                        0.085f, bookHeight, 0.16f,
                        book % 2 == 0 ? 0xff654438 : 0xff3d5244, MAT_WOOD);
            }
            add(CUBE, -3, 1.34f, 4.25f, 0.34f, 0.1f, 0.16f,
                    0xff3f7752, MAT_METAL);
            addSegment(-0.2f, 1.0f, 10.2f, 0.3f, 0.48f, 11.45f,
                    0.025f, 0xff111411, MAT_METAL);
            addSegment(0.3f, 0.48f, 11.45f, 1.2f, 0.12f, 11.65f,
                    0.022f, 0xff171715, MAT_METAL);
            addSegment(0.55f, 1.0f, 9.6f, 1.45f, 0.35f, 11.5f,
                    0.018f, 0xff211d17, MAT_METAL);
        }

        private float[] cameraForScene(int scene, float progress, long now) {
            float tremble = (float) Math.sin(now / 19.0) * 0.025f;
            float walkBob = (float) Math.abs(Math.sin(now / 190.0)) * 0.035f;
            switch (scene) {
                case IntroSequence.FOREST:
                    return new float[]{tremble, 1.65f - walkBob, -16 + progress * 3.6f,
                            0, 1.55f, -0.3f};
                case IntroSequence.HOUSE:
                    return new float[]{tremble, 1.65f - walkBob, -4 + progress * 7.2f,
                            0, 1.55f, 7};
                case IntroSequence.DESK:
                    return new float[]{tremble, 1.65f - walkBob, 7.2f + progress * 2.0f,
                            -0.6f, 1.8f, 9.5f};
                case IntroSequence.SEARCH_PARROT:
                    return new float[]{-1.6f - progress * 0.6f, 1.55f, 6.2f,
                            -3, 1.3f, 4.4f};
                case IntroSequence.DOOR_SLAM:
                    return new float[]{tremble, 1.65f, 4.5f,
                            0, 1.55f, -1};
                case IntroSequence.MONSTER:
                    return new float[]{0.72f + tremble, 1.65f, 8.65f,
                            1.45f, 1.85f, 5.25f};
                case IntroSequence.FALL:
                    return new float[]{-0.85f, 1.65f, 8.65f + progress * 0.72f,
                            -0.85f, 1.85f, 9.55f};
                default:
                    return new float[]{tremble, 1.65f, 6.6f,
                            -0.75f, 1.85f, 9.6f};
            }
        }

        private void drawDoor(int scene, float progress) {
            float open;
            if (scene == IntroSequence.HOUSE) {
                open = Math.min(1, progress * 1.5f);
            } else if (scene < IntroSequence.HOUSE) {
                open = 0;
            } else if (scene < IntroSequence.DOOR_SLAM) {
                open = 1;
            } else if (scene == IntroSequence.DOOR_SLAM) {
                open = 1 - progress;
            } else {
                open = 0;
            }
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, -1.05f, 0, 0.16f);
            Matrix.rotateM(model, 0, -96 * open, 0, 1, 0);
            Matrix.translateM(model, 0, 1.05f, 1.25f, 0);
            Matrix.scaleM(model, 0, 2.1f, 2.5f, 0.16f);
            drawMesh(CUBE, model, 0xff29251d, MAT_WOOD);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, -1.05f, 0, 0.16f);
            Matrix.rotateM(model, 0, -96 * open, 0, 1, 0);
            Matrix.translateM(model, 0, 1.73f, 1.25f, 0.12f);
            Matrix.scaleM(model, 0, 0.08f, 0.18f, 0.08f);
            drawMesh(CUBE, model, 0xffb49a68, MAT_METAL);
        }

        private void drawComputerScreen(int scene, long now) {
            if (scene != lastScreenScene
                    || ((scene == IntroSequence.DESK
                            || scene == IntroSequence.KERNEL_PANIC)
                            && now - lastScreenUpdate > 120)) {
                updateScreenTexture(scene, now);
            }
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, -0.85f, 1.92f, 9.48f);
            Matrix.scaleM(model, 0, 2.34f, 1.48f, 0.012f);
            drawMesh(CUBE, model, 0xffd5f0d9, MAT_SCREEN, true);
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, 1.75f, 1.82f, 9.95f);
            Matrix.scaleM(model, 0, 1.42f, 0.98f, 0.012f);
            drawMesh(CUBE, model, 0xffd5f0d9, MAT_SCREEN, true);
        }

        private void updateScreenTexture(int scene, long now) {
            Bitmap bitmap = Bitmap.createBitmap(1024, 512, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(2, 2);
            Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
            text.setTypeface(Typeface.create("monospace", Typeface.BOLD));
            text.setTextSize(25);
            text.setColor(0xffa5e5bb);
            int background = scene >= IntroSequence.KERNEL_PANIC
                    ? 0xff260907
                    : scene >= IntroSequence.PARROT_BOOT ? 0xff12251b : 0xff030a07;
            canvas.drawColor(background);

            if (scene == IntroSequence.DESK) {
                text.setTextAlign(Paint.Align.CENTER);
                text.setTextSize(34);
                int bootStage = (int) ((now / 900) % 5);
                switch (bootStage) {
                    case 0:
                        canvas.drawText("NO SIGNAL", 256, 138, text);
                        break;
                    case 1:
                        canvas.drawText("LENOVO THINKPAD", 256, 112, text);
                        text.setTextSize(22);
                        canvas.drawText("POWER ON  |  BIOS ROM", 256, 155, text);
                        break;
                    case 2:
                        canvas.drawText("LENOVO BIOS", 256, 112, text);
                        text.setTextSize(22);
                        canvas.drawText("CPU ........ OK", 256, 153, text);
                        canvas.drawText("MEMORY ..... OK", 256, 184, text);
                        canvas.drawText("HDD-1 ...... OK", 256, 215, text);
                        break;
                    default:
                        canvas.drawText("LENOVO BIOS", 256, 112, text);
                        text.setTextSize(22);
                        canvas.drawText("BOOT DEVICE: HDD-1", 256, 155, text);
                        canvas.drawText((bootStage == 4 ? "_ " : "") + "PRESS ENTER", 256, 205, text);
                        break;
                }
            } else if (scene == IntroSequence.PHOENIX) {
                text.setTextSize(31);
                canvas.drawText("PHOENIX DIAGNOSTICS", 24, 43, text);
                text.setTextSize(23);
                canvas.drawText("SYSTEM CHECK   ........ PASS", 24, 98, text);
                canvas.drawText("MEMORY TEST    ........ PASS", 24, 139, text);
                canvas.drawText("STORAGE        ........ FOUND", 24, 180, text);
                canvas.drawText("BOOT DEVICE    ........ READY", 24, 221, text);
            } else if (scene == IntroSequence.DEBIAN) {
                text.setTextSize(31);
                canvas.drawText("Debian GNU/Linux", 24, 57, text);
                text.setTextSize(23);
                canvas.drawText("Starting X.org server...", 24, 112, text);
                canvas.drawText("Starting XFCE desktop...", 24, 157, text);
                canvas.drawText((now / 500) % 2 == 0 ? "Loading local desktop... _" :
                        "Loading local desktop...", 24, 202, text);
            } else if (scene == IntroSequence.PASSWORD) {
                text.setTextSize(29);
                canvas.drawText("night-house login:", 24, 73, text);
                text.setTextSize(24);
                canvas.drawText("Password: ********", 24, 125, text);
                canvas.drawText((now / 550) % 2 == 0 ? "Authentication accepted_" :
                        "Authentication accepted", 24, 174, text);
                canvas.drawText("Starting XFCE", 24, 214, text);
            } else if (scene == IntroSequence.SEARCH_PARROT) {
                canvas.drawText("LOCAL FILE SEARCH", 24, 46, text);
                text.setTextSize(21);
                canvas.drawText("SEARCHING FOR PARROT USB...", 24, 99, text);
                canvas.drawText("DEVICE FOUND: WORKSHOP DRAWER", 24, 142, text);
                canvas.drawText("SOURCE: HOUSE / OFFLINE", 24, 188, text);
            } else if (scene == IntroSequence.PARROT_BOOT) {
                text.setColor(0xffb6d2bc);
                canvas.drawRect(0, 0, 512, 28, text);
                text.setColor(0xff112019);
                canvas.drawText("PARROT OS  /  LOCAL SESSION", 16, 20, text);
                text.setColor(0xff8ad39f);
                canvas.drawText("DESKTOP READY", 24, 100, text);
                canvas.drawText("FILES   TERMINAL   SYSTEM", 24, 148, text);
                canvas.drawText("Offline mode", 24, 202, text);
            } else if (scene == IntroSequence.SIGNAL_SEARCH) {
                canvas.drawText("LOCAL SIGNAL SEARCH", 24, 46, text);
                text.setTextSize(21);
                canvas.drawText("SEARCHING HOUSE FILES...", 24, 99, text);
                canvas.drawText("ECHO DETECTED: BASEMENT", 24, 142, text);
                canvas.drawText("SOURCE: LOCAL / OFFLINE", 24, 188, text);
            } else if (scene == IntroSequence.FALL) {
                text.setTextAlign(Paint.Align.CENTER);
                text.setTextSize(27);
                text.setColor(0xffe6f4e8);
                canvas.drawText("LOOK AT THE COMPUTER.", 256, 133, text);
            } else if (scene >= IntroSequence.KERNEL_PANIC) {
                text.setColor(0xffff6651);
                text.setTextSize(37);
                canvas.drawText("KERNEL PANIC", 24, 91, text);
                text.setTextSize(24);
                canvas.drawText("SYSTEM HALTED", 24, 143, text);
                canvas.drawText("LOCAL SESSION LOST", 24, 190, text);
            }

            Paint scanline = new Paint();
            scanline.setColor(0x26000000);
            for (int y = 2; y < 256; y += 4) canvas.drawLine(0, y, 512, y, scanline);
            Paint border = new Paint();
            border.setColor(0x4535a05c);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(3);
            canvas.drawRect(2, 2, 510, 254, border);

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, screenTexture);
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0);
            bitmap.recycle();
            lastScreenScene = scene;
            lastScreenUpdate = now;
        }

        private void drawMonster(float progress, long now) {
            float lunge = Math.min(1, progress * 1.5f);
            float x = 1.45f - lunge * 0.12f;
            float z = 5.45f + lunge * 0.58f;
            float breath = 1 + (float) Math.sin(now / 430.0) * 0.018f;
            float headBob = (float) Math.sin(now / 610.0) * 0.025f;
            int skin = 0xff94856d;
            int coat = 0xff20231f;
            drawObject(SPHERE, x, 0.09f, z, 1.45f, 0.025f, 0.82f,
                    0x72000000, MAT_DEFAULT);
            drawObject(CYLINDER, x, 1.08f, z,
                    0.48f * breath, 1.48f, 0.39f, coat, MAT_CLOTH);
            drawObject(SPHERE, x, 1.64f, z,
                    0.72f, 0.48f, 0.43f, coat, MAT_CLOTH);
            drawObject(CUBE, x, 0.55f, z + 0.04f,
                    0.86f, 0.43f, 0.13f, 0xff292a24, MAT_CLOTH);
            drawObject(CUBE, x - 0.25f, 1.38f, z + 0.36f,
                    0.18f, 0.62f, 0.045f, 0xff514a3b, MAT_CLOTH, 0, 0, -12);
            drawObject(CUBE, x + 0.25f, 1.38f, z + 0.36f,
                    0.18f, 0.62f, 0.045f, 0xff514a3b, MAT_CLOTH, 0, 0, 12);
            drawObject(CUBE, x, 1.83f, z + 0.27f,
                    0.74f, 0.22f, 0.23f, 0xff34352e, MAT_CLOTH);
            for (int button = 0; button < 4; button++) {
                drawObject(SPHERE, x, 1.49f - button * 0.22f, z + 0.43f,
                        0.028f, 0.028f, 0.018f, 0xff927a51, MAT_METAL);
            }
            for (int tear = 0; tear < 5; tear++) {
                drawObject(CUBE, x - 0.38f + tear * 0.19f,
                        0.4f + (tear % 2) * 0.06f, z + 0.09f,
                        0.12f, 0.42f + (tear % 3) * 0.08f, 0.12f,
                        tear % 2 == 0 ? 0xff151815 : 0xff343229, MAT_CLOTH,
                        0, 0, (tear - 2) * 5);
            }

            drawObject(CYLINDER, x - 0.58f, 1.12f, z,
                    0.22f, 1.05f, 0.22f, 0xff292b26, MAT_CLOTH, 0, 0, -17);
            drawObject(CYLINDER, x + 0.58f, 1.12f, z,
                    0.22f, 1.05f, 0.22f, 0xff292b26, MAT_CLOTH, 0, 0, 17);
            for (int hand = -1; hand <= 1; hand += 2) {
                float handX = x + hand * 0.72f;
                drawObject(SPHERE, handX, 0.48f, z + 0.08f,
                        0.14f, 0.18f, 0.13f, skin, MAT_SKIN);
                for (int finger = 0; finger < 4; finger++) {
                    drawObject(CYLINDER, handX + (finger - 1.5f) * 0.055f,
                            0.3f, z + 0.1f, 0.025f, 0.2f, 0.025f,
                            0xff766b58, MAT_SKIN, 0, 0, (finger - 1) * 4);
                }
            }

            drawObject(CYLINDER, x, 2.0f, z + 0.02f,
                    0.2f, 0.36f, 0.2f, skin, MAT_SKIN);
            drawObject(SPHERE, x, 2.45f + headBob, z,
                    0.59f, 0.73f, 0.5f, skin, MAT_SKIN);
            drawObject(SPHERE, x, 2.19f + headBob, z + 0.12f,
                    0.39f, 0.31f, 0.37f, 0xff88775f, MAT_SKIN);
            drawObject(SPHERE, x - 0.39f, 2.42f + headBob, z + 0.04f,
                    0.15f, 0.2f, 0.13f, 0xff7c705d, MAT_SKIN);
            drawObject(SPHERE, x + 0.39f, 2.42f + headBob, z + 0.04f,
                    0.15f, 0.2f, 0.13f, 0xff7c705d, MAT_SKIN);
            drawObject(SPHERE, x, 2.88f + headBob, z - 0.06f,
                    0.61f, 0.25f, 0.49f, 0xff282821, MAT_CLOTH);
            for (int strand = 0; strand < 7; strand++) {
                float strandX = x - 0.48f + strand * 0.16f;
                drawObject(CYLINDER, strandX, 2.76f + headBob - (strand % 3) * 0.08f,
                        z + 0.06f, 0.045f, 0.35f + (strand % 3) * 0.1f, 0.045f,
                        strand % 2 == 0 ? 0xff181a17 : 0xff39382f, MAT_CLOTH,
                        0, 0, (strand - 3) * 6);
            }
            for (int cheek = -1; cheek <= 1; cheek += 2) {
                drawObject(CUBE, x + cheek * 0.35f, 2.32f + headBob, z + 0.39f,
                        0.16f, 0.018f, 0.012f, 0xff574038, MAT_SKIN,
                        0, 0, cheek * 8);
            }

            drawObject(SPHERE, x - 0.19f, 2.5f + headBob, z + 0.39f,
                    0.17f, 0.12f, 0.07f, 0xff211914, MAT_CLOTH);
            drawObject(SPHERE, x + 0.19f, 2.5f + headBob, z + 0.39f,
                    0.17f, 0.12f, 0.07f, 0xff211914, MAT_CLOTH);
            drawObject(CUBE, x - 0.21f, 2.5f + headBob, z + 0.44f,
                    0.58f, 0.15f, 0.045f, 0xff171614, MAT_CLOTH, 0, 0, -4);
            drawObject(CUBE, x + 0.41f, 2.5f + headBob, z + 0.44f,
                    0.3f, 0.15f, 0.045f, 0xff171614, MAT_CLOTH, 0, 0, 5);
            drawObject(CUBE, x - 0.61f, 2.43f + headBob, z + 0.19f,
                    0.22f, 0.07f, 0.06f, 0xff28231e, MAT_CLOTH, 0, 0, -24);
            drawObject(CUBE, x + 0.61f, 2.45f + headBob, z + 0.17f,
                    0.23f, 0.06f, 0.06f, 0xff28231e, MAT_CLOTH, 0, 0, 18);

            float eyePulse = 0.68f + 0.32f * (float) Math.sin(now / 180.0);
            int eyeRed = (int) (185 * eyePulse);
            int eyeColor = 0xff000000 | (eyeRed << 16) | 0x000a05;
            drawObject(SPHERE, x + 0.19f, 2.5f + headBob, z + 0.51f,
                    0.048f, 0.038f, 0.025f, eyeColor, MAT_EYE);
            drawObject(SPHERE, x, 2.35f + headBob, z + 0.48f,
                    0.08f, 0.11f, 0.09f, 0xff9a886e, MAT_SKIN, -7, 0, 0);
            drawObject(SPHERE, x - 0.035f, 2.3f + headBob, z + 0.55f,
                    0.018f, 0.014f, 0.012f, 0xff17100d, MAT_CLOTH);
            drawObject(SPHERE, x + 0.035f, 2.3f + headBob, z + 0.55f,
                    0.018f, 0.014f, 0.012f, 0xff17100d, MAT_CLOTH);
            drawObject(SPHERE, x, 2.13f + headBob, z + 0.38f,
                    0.25f, 0.14f, 0.12f, 0xff261511, MAT_CLOTH);
            drawObject(CUBE, x, 2.22f + headBob, z + 0.49f,
                    0.34f, 0.035f, 0.035f, 0xff603a30, MAT_SKIN);
            drawObject(CUBE, x, 2.04f + headBob, z + 0.49f,
                    0.34f, 0.035f, 0.035f, 0xff57332a, MAT_SKIN);
            for (int tooth = 0; tooth < 6; tooth++) {
                float toothX = x - 0.125f + tooth * 0.05f;
                float toothHeight = (tooth == 2 || tooth == 4) ? 0.072f : 0.052f;
                int toothColor = tooth == 1 ? 0xff8e8067 : 0xffd8caa7;
                drawObject(CONE, toothX, 2.175f + headBob, z + 0.53f,
                        0.033f, toothHeight, 0.027f, toothColor, MAT_SKIN, 0, 0, 180);
                if (tooth % 2 == 0) {
                    drawObject(CONE, toothX + 0.018f, 2.095f + headBob, z + 0.52f,
                            0.03f, 0.053f, 0.025f, 0xffc7b995, MAT_SKIN);
                }
            }
            for (int scar = 0; scar < 3; scar++) {
                drawObject(CUBE, x - 0.42f + scar * 0.12f,
                        2.66f + headBob, z + 0.3f,
                        0.11f, 0.018f, 0.012f, 0xff68463a,
                        MAT_SKIN, 0, 0, (scar - 1) * 7);
            }
        }

        private void add(int mesh, float x, float y, float z,
                         float sx, float sy, float sz, int color) {
            add(mesh, x, y, z, sx, sy, sz, color,
                    materialForColor(color), 0, 0, 0);
        }

        private void add(int mesh, float x, float y, float z,
                         float sx, float sy, float sz, int color, int material) {
            add(mesh, x, y, z, sx, sy, sz, color, material, 0, 0, 0);
        }

        private void add(int mesh, float x, float y, float z,
                         float sx, float sy, float sz, int color,
                         float rx, float ry, float rz) {
            add(mesh, x, y, z, sx, sy, sz, color,
                    materialForColor(color), rx, ry, rz);
        }

        private void add(int mesh, float x, float y, float z,
                         float sx, float sy, float sz, int color, int material,
                         float rx, float ry, float rz) {
            props.add(new Prop(mesh, x, y, z, sx, sy, sz, color, material, rx, ry, rz));
        }

        private void addSegment(float x1, float y1, float z1,
                                float x2, float y2, float z2,
                                float radius, int color, int material) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float dz = z2 - z1;
            float horizontal = (float) Math.sqrt(dx * dx + dy * dy);
            float length = (float) Math.sqrt(horizontal * horizontal + dz * dz);
            float rotateX = (float) Math.toDegrees(Math.atan2(dz, horizontal));
            float rotateZ = (float) -Math.toDegrees(Math.atan2(dx, dy));
            add(CYLINDER, (x1 + x2) * 0.5f, (y1 + y2) * 0.5f, (z1 + z2) * 0.5f,
                    radius, length, radius, color, material, rotateX, 0, rotateZ);
        }

        private void drawObject(int mesh, float x, float y, float z,
                                float sx, float sy, float sz, int color) {
            drawObject(mesh, x, y, z, sx, sy, sz, color,
                    materialForColor(color), 0, 0, 0);
        }

        private void drawObject(int mesh, float x, float y, float z,
                                float sx, float sy, float sz, int color, int material) {
            drawObject(mesh, x, y, z, sx, sy, sz, color, material, 0, 0, 0);
        }

        private void drawObject(int mesh, float x, float y, float z,
                                float sx, float sy, float sz, int color,
                                float rx, float ry, float rz) {
            drawObject(mesh, x, y, z, sx, sy, sz, color,
                    materialForColor(color), rx, ry, rz);
        }

        private void drawObject(int mesh, float x, float y, float z,
                                float sx, float sy, float sz, int color, int material,
                                float rx, float ry, float rz) {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, x, y, z);
            Matrix.rotateM(model, 0, rx, 1, 0, 0);
            Matrix.rotateM(model, 0, ry, 0, 1, 0);
            Matrix.rotateM(model, 0, rz, 0, 0, 1);
            Matrix.scaleM(model, 0, sx, sy, sz);
            drawMesh(mesh, model, color, material);
        }

        private void drawProp(Prop prop) {
            Matrix.setIdentityM(model, 0);
            Matrix.translateM(model, 0, prop.x, prop.y, prop.z);
            Matrix.rotateM(model, 0, prop.rx, 1, 0, 0);
            Matrix.rotateM(model, 0, prop.ry, 0, 1, 0);
            Matrix.rotateM(model, 0, prop.rz, 0, 0, 1);
            Matrix.scaleM(model, 0, prop.sx, prop.sy, prop.sz);
            drawMesh(prop.mesh, model, prop.color, prop.material);
        }

        private void drawMesh(int meshIndex, float[] modelMatrix, int color) {
            drawMesh(meshIndex, modelMatrix, color, materialForColor(color));
        }

        private void drawMesh(int meshIndex, float[] modelMatrix, int color, int material) {
            drawMesh(meshIndex, modelMatrix, color, material, false);
        }

        private void drawMesh(int meshIndex, float[] modelMatrix, int color, int material,
                              boolean useTexture) {
            Mesh mesh = meshes[meshIndex];
            Matrix.multiplyMM(modelViewProjection, 0, viewProjection, 0, modelMatrix, 0);
            GLES20.glUniformMatrix4fv(modelUniform, 1, false, modelMatrix, 0);
            GLES20.glUniformMatrix4fv(mvpUniform, 1, false, modelViewProjection, 0);
            GLES20.glUniform1f(materialUniform, material);
            GLES20.glUniform1f(useTextureUniform, useTexture ? 1 : 0);
            GLES20.glUniform4f(colorUniform,
                    ((color >> 16) & 255) / 255f,
                    ((color >> 8) & 255) / 255f,
                    (color & 255) / 255f,
                    ((color >>> 24) & 255) / 255f);
            if (useTexture) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, screenTexture);
            }
            mesh.vertices.position(0);
            GLES20.glVertexAttribPointer(positionAttribute, 3, GLES20.GL_FLOAT,
                    false, 8 * 4, mesh.vertices);
            mesh.vertices.position(3);
            GLES20.glVertexAttribPointer(normalAttribute, 3, GLES20.GL_FLOAT,
                    false, 8 * 4, mesh.vertices);
            mesh.vertices.position(6);
            GLES20.glVertexAttribPointer(texCoordAttribute, 2, GLES20.GL_FLOAT,
                    false, 8 * 4, mesh.vertices);
            GLES20.glEnableVertexAttribArray(positionAttribute);
            GLES20.glEnableVertexAttribArray(normalAttribute);
            GLES20.glEnableVertexAttribArray(texCoordAttribute);
            if (((color >>> 24) & 255) < 255) GLES20.glDepthMask(false);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount);
            if (((color >>> 24) & 255) < 255) GLES20.glDepthMask(true);
        }

        private int materialForColor(int color) {
            int red = (color >> 16) & 255;
            int green = (color >> 8) & 255;
            int blue = color & 255;
            if (red < 48 && green < 48 && blue < 48) return MAT_CLOTH;
            if (green > red * 1.18f && green > blue * 1.08f) return MAT_LEAVES;
            if (Math.abs(red - green) < 24 && Math.abs(green - blue) < 24
                    && red > 70) return MAT_METAL;
            if (red > green * 1.14f && red > blue * 1.12f) return MAT_WOOD;
            return MAT_DEFAULT;
        }

        private static Mesh cubeMesh() {
            List<Float> data = new ArrayList<>();
            face(data, new float[]{0, 0, -1},
                    new float[]{-.5f, -.5f, -.5f}, new float[]{-.5f, .5f, -.5f},
                    new float[]{.5f, .5f, -.5f}, new float[]{.5f, -.5f, -.5f});
            face(data, new float[]{0, 0, 1},
                    new float[]{-.5f, -.5f, .5f}, new float[]{.5f, -.5f, .5f},
                    new float[]{.5f, .5f, .5f}, new float[]{-.5f, .5f, .5f});
            face(data, new float[]{-1, 0, 0},
                    new float[]{-.5f, -.5f, .5f}, new float[]{-.5f, .5f, .5f},
                    new float[]{-.5f, .5f, -.5f}, new float[]{-.5f, -.5f, -.5f});
            face(data, new float[]{1, 0, 0},
                    new float[]{.5f, -.5f, -.5f}, new float[]{.5f, .5f, -.5f},
                    new float[]{.5f, .5f, .5f}, new float[]{.5f, -.5f, .5f});
            face(data, new float[]{0, 1, 0},
                    new float[]{-.5f, .5f, -.5f}, new float[]{-.5f, .5f, .5f},
                    new float[]{.5f, .5f, .5f}, new float[]{.5f, .5f, -.5f});
            face(data, new float[]{0, -1, 0},
                    new float[]{-.5f, -.5f, .5f}, new float[]{-.5f, -.5f, -.5f},
                    new float[]{.5f, -.5f, -.5f}, new float[]{.5f, -.5f, .5f});
            return mesh(data);
        }

        private static Mesh sphereMesh() {
            List<Float> data = new ArrayList<>();
            int rings = 18;
            int sectors = 24;
            for (int ring = 0; ring < rings; ring++) {
                float v0 = ring / (float) rings;
                float v1 = (ring + 1) / (float) rings;
                float theta0 = (float) (Math.PI * v0);
                float theta1 = (float) (Math.PI * v1);
                for (int sector = 0; sector < sectors; sector++) {
                    float u0 = sector / (float) sectors;
                    float u1 = (sector + 1) / (float) sectors;
                    float[] a = spherePoint(theta0, u0);
                    float[] b = spherePoint(theta1, u0);
                    float[] c = spherePoint(theta1, u1);
                    float[] d = spherePoint(theta0, u1);
                    vertex(data, a, a);
                    vertex(data, b, b);
                    vertex(data, c, c);
                    vertex(data, a, a);
                    vertex(data, c, c);
                    vertex(data, d, d);
                }
            }
            return mesh(data);
        }

        private static Mesh coneMesh() {
            List<Float> data = new ArrayList<>();
            int sectors = 20;
            for (int i = 0; i < sectors; i++) {
                double a = 2 * Math.PI * i / sectors;
                double b = 2 * Math.PI * (i + 1) / sectors;
                float[] bottomA = {(float) Math.cos(a) * 0.5f, -0.5f,
                        (float) Math.sin(a) * 0.5f};
                float[] bottomB = {(float) Math.cos(b) * 0.5f, -0.5f,
                        (float) Math.sin(b) * 0.5f};
                float[] tip = {0, 0.5f, 0};
                float[] normalA = {(float) Math.cos(a), 0.5f, (float) Math.sin(a)};
                float[] normalB = {(float) Math.cos(b), 0.5f, (float) Math.sin(b)};
                vertex(data, bottomA, normalA);
                vertex(data, tip, new float[]{0, 1, 0});
                vertex(data, bottomB, normalB);
                vertex(data, new float[]{0, -0.5f, 0}, new float[]{0, -1, 0});
                vertex(data, bottomB, new float[]{0, -1, 0});
                vertex(data, bottomA, new float[]{0, -1, 0});
            }
            return mesh(data);
        }

        private static Mesh cylinderMesh() {
            List<Float> data = new ArrayList<>();
            int sectors = 16;
            for (int i = 0; i < sectors; i++) {
                double a = 2 * Math.PI * i / sectors;
                double b = 2 * Math.PI * (i + 1) / sectors;
                float ax = (float) Math.cos(a) * 0.5f;
                float az = (float) Math.sin(a) * 0.5f;
                float bx = (float) Math.cos(b) * 0.5f;
                float bz = (float) Math.sin(b) * 0.5f;
                float[] lowA = {ax, -0.5f, az};
                float[] highA = {ax, 0.5f, az};
                float[] highB = {bx, 0.5f, bz};
                float[] lowB = {bx, -0.5f, bz};
                float[] normalA = {ax * 2, 0, az * 2};
                float[] normalB = {bx * 2, 0, bz * 2};
                vertex(data, lowA, normalA);
                vertex(data, highA, normalA);
                vertex(data, highB, normalB);
                vertex(data, lowA, normalA);
                vertex(data, highB, normalB);
                vertex(data, lowB, normalB);
            }
            return mesh(data);
        }

        private static float[] spherePoint(float theta, float u) {
            double phi = 2 * Math.PI * u;
            float sinTheta = (float) Math.sin(theta);
            float roughness = 1 + 0.018f * (float) Math.sin(theta * 5 + phi * 3)
                    * (float) Math.sin(phi * 2 - theta * 4);
            return new float[]{roughness * sinTheta * (float) Math.cos(phi),
                    roughness * (float) Math.cos(theta),
                    roughness * sinTheta * (float) Math.sin(phi)};
        }

        private static void face(List<Float> data, float[] normal,
                                 float[] a, float[] b, float[] c, float[] d) {
            vertex(data, a, normal);
            vertex(data, b, normal);
            vertex(data, c, normal);
            vertex(data, a, normal);
            vertex(data, c, normal);
            vertex(data, d, normal);
        }

        private static void vertex(List<Float> data, float[] position, float[] normal) {
            for (float value : position) data.add(value);
            for (float value : normal) data.add(value);
            data.add(0.5f - position[0]);
            data.add(0.5f - position[1]);
        }

        private static Mesh mesh(List<Float> values) {
            float[] data = new float[values.size()];
            for (int i = 0; i < values.size(); i++) data[i] = values.get(i);
            FloatBuffer buffer = ByteBuffer.allocateDirect(data.length * 4)
                    .order(ByteOrder.nativeOrder()).asFloatBuffer();
            buffer.put(data).position(0);
            return new Mesh(buffer, data.length / 8);
        }

        private static int createProgram(String vertexSource, String fragmentSource) {
            int vertex = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource);
            int fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource);
            if (vertex == 0 || fragment == 0) return 0;
            int result = GLES20.glCreateProgram();
            GLES20.glAttachShader(result, vertex);
            GLES20.glAttachShader(result, fragment);
            GLES20.glLinkProgram(result);
            int[] linked = new int[1];
            GLES20.glGetProgramiv(result, GLES20.GL_LINK_STATUS, linked, 0);
            GLES20.glDeleteShader(vertex);
            GLES20.glDeleteShader(fragment);
            if (linked[0] == 0) {
                Log.e(TAG, "3D intro shader link failed: " + GLES20.glGetProgramInfoLog(result));
                GLES20.glDeleteProgram(result);
                return 0;
            }
            return result;
        }

        private static int compileShader(int type, String source) {
            int shader = GLES20.glCreateShader(type);
            GLES20.glShaderSource(shader, source);
            GLES20.glCompileShader(shader);
            int[] compiled = new int[1];
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0);
            if (compiled[0] == 0) {
                Log.e(TAG, "3D intro shader compile failed: " + GLES20.glGetShaderInfoLog(shader));
                GLES20.glDeleteShader(shader);
                return 0;
            }
            return shader;
        }

        private static final class Mesh {
            final FloatBuffer vertices;
            final int vertexCount;

            Mesh(FloatBuffer vertices, int vertexCount) {
                this.vertices = vertices;
                this.vertexCount = vertexCount;
            }
        }

        private static final class Prop {
            final int mesh;
            final float x;
            final float y;
            final float z;
            final float sx;
            final float sy;
            final float sz;
            final int color;
            final int material;
            final float rx;
            final float ry;
            final float rz;

            Prop(int mesh, float x, float y, float z, float sx, float sy, float sz,
                 int color, int material, float rx, float ry, float rz) {
                this.mesh = mesh;
                this.x = x;
                this.y = y;
                this.z = z;
                this.sx = sx;
                this.sy = sy;
                this.sz = sz;
                this.color = color;
                this.material = material;
                this.rx = rx;
                this.ry = ry;
                this.rz = rz;
            }
        }
    }
}
