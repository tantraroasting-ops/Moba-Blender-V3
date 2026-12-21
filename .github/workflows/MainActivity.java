package com.moba.blender;

import android.app.Activity;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;

import android.content.ContentValues;

import android.graphics.Color;

import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;

import android.widget.*;

import android.opengl.GLSurfaceView;
import android.opengl.EGL14;
import android.opengl.EGLExt;

import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import android.provider.MediaStore;
import android.net.Uri;

import java.nio.ByteBuffer;

import javax.microedition.khronos.opengles.GL10;
import javax.microedition.khronos.egl.EGLConfig;

public class MainActivity extends Activity {

    static {
        System.loadLibrary("moba");
    }

    public static native void render(
        float time,
        int width,
        int height,
        float orbit,
        float zoom
    );

    private GLSurfaceView viewport;

    private FrameLayout preview;

    private TextView status;

    private Button playButton;
    private Button exportButton;

    private final StudioRenderer renderer =
        new StudioRenderer();

    private volatile boolean playing = true;

    private volatile float orbit = 0;
    private volatile float zoom = 1;

    private volatile int videoWidth = 1280;
    private volatile int videoHeight = 720;

    private float oldX;
    private float oldY;

    int dp(int value) {

        return (int) (
            value *
            getResources()
                .getDisplayMetrics()
                .density
        );
    }

    TextView label(
        String text,
        int size,
        String color
    ) {

        TextView v = new TextView(this);

        v.setText(text);

        v.setTextSize(size);

        v.setTextColor(
            Color.parseColor(color)
        );

        v.setPadding(
            dp(12), dp(8),
            dp(12), dp(8)
        );

        return v;
    }

    Button button(
        String text,
        String background
    ) {

        Button b = new Button(this);

        b.setText(text);

        b.setTextSize(12);

        b.setAllCaps(false);

        b.setTextColor(Color.WHITE);

        b.setBackgroundColor(
            Color.parseColor(background)
        );

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(
                0,
                dp(48),
                1
            );

        params.setMargins(
            dp(3), dp(3),
            dp(3), dp(3)
        );

        b.setLayoutParams(params);

        return b;
    }

    LinearLayout row() {

        LinearLayout r =
            new LinearLayout(this);

        r.setOrientation(
            LinearLayout.HORIZONTAL
        );

        r.setPadding(
            dp(5), dp(3),
            dp(5), dp(3)
        );

        return r;
    }

    @Override
    protected void onCreate(Bundle state) {

        super.onCreate(state);

        LinearLayout root =
            new LinearLayout(this);

        root.setOrientation(
            LinearLayout.VERTICAL
        );

        root.setBackgroundColor(
            Color.parseColor("#101119")
        );

        root.setOnApplyWindowInsetsListener(
            (v, insets) -> {

                v.setPadding(
                    insets.getSystemWindowInsetLeft(),
                    insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(),
                    insets.getSystemWindowInsetBottom()
                );

                return insets;
            }
        );

        TextView title = label(
            "◆  MOBA BLENDER  V3",
            21,
            "#AA8AFF"
        );

        title.setGravity(Gravity.CENTER);

        root.addView(title);

        root.addView(
            label(
                "3D ANIMATION STUDIO  /  C++",
                11,
                "#989CAF"
            )
        );

        preview = new FrameLayout(this);

        preview.setBackgroundColor(
            Color.BLACK
        );

        root.addView(
            preview,
            new LinearLayout.LayoutParams(
                -1, 0, 1
            )
        );

        viewport = new GLSurfaceView(this);

        viewport.setEGLContextClientVersion(1);

        viewport.setEGLConfigChooser(
            (egl, display) -> {

                int[] attributes = {

                    0x3024, 8,
                    0x3023, 8,
                    0x3022, 8,
                    0x3025, 16,

                    0x3040, 1,
                    0x3033, 4,

                    0x3142, 1,

                    0x3038
                };

                EGLConfig[] configs =
                    new EGLConfig[1];

                int[] count = new int[1];

                boolean found =
                    egl.eglChooseConfig(
                        display,
                        attributes,
                        configs,
                        1,
                        count
                    );

                if (!found || count[0] == 0) {

                    attributes[12] = 0x3038;

                    egl.eglChooseConfig(
                        display,
                        attributes,
                        configs,
                        1,
                        count
                    );
                }

                if (count[0] == 0) {

                    throw new RuntimeException(
                        "No usable EGL config"
                    );
                }

                return configs[0];
            }
        );

        viewport.setRenderer(renderer);

        preview.addView(viewport);

        preview.addOnLayoutChangeListener(
            (v,l,t,r,b,ol,ot,or,ob) ->
                resizePreview()
        );

        viewport.setOnTouchListener(
            (view, event) -> {

                float x = event.getX();
                float y = event.getY();

                if (
                    event.getAction() ==
                    MotionEvent.ACTION_MOVE
                ) {

                    orbit += (x - oldX) * 0.45f;

                    zoom += (y - oldY) * 0.003f;

                    zoom = Math.max(
                        0.65f,
                        Math.min(2.1f, zoom)
                    );
                }

                oldX = x;
                oldY = y;

                return true;
            }
        );

        status = label(
            "●  READY   •   1280 × 720",
            13,
            "#56E8AF"
        );

        root.addView(status);

        LinearLayout controls = row();

        playButton = button(
            "Pause",
            "#7050DB"
        );

        playButton.setOnClickListener(v -> {

            playing = !playing;

            playButton.setText(
                playing ? "Pause" : "Play"
            );
        });

        controls.addView(playButton);

        Button restart = button(
            "Restart",
            "#282B3A"
        );

        restart.setOnClickListener(v -> {

            viewport.queueEvent(
                () -> renderer.time = 0
            );
        });

        controls.addView(restart);

        Button camera = button(
            "Camera",
            "#282B3A"
        );

        camera.setOnClickListener(v -> {

            orbit = 0;
            zoom = 1;
        });

        controls.addView(camera);

        root.addView(controls);

        LinearLayout ratios = row();

        addRatio(ratios, "16:9", 1280, 720);

        addRatio(ratios, "9:16", 720, 1280);

        addRatio(ratios, "1:1", 720, 720);

        addRatio(ratios, "4:5", 720, 900);

        root.addView(ratios);

        LinearLayout exportRow = row();

        exportButton = button(
            "EXPORT MP4  •  12 SEC",
            "#176BD8"
        );

        exportButton.setOnClickListener(v -> {

            exportButton.setEnabled(false);

            status.setText(
                "Preparing video..."
            );

            viewport.queueEvent(
                () -> renderer.startExport()
            );
        });

        exportRow.addView(exportButton);

        root.addView(exportRow);

        root.addView(
            label(
                "Drag horizontally to rotate • Vertically to zoom",
                11,
                "#8A8FA6"
            )
        );

        setContentView(root);
    }

    void addRatio(
        LinearLayout parent,
        String title,
        int width,
        int height
    ) {

        Button b = button(
            title,
            "#292C40"
        );

        b.setOnClickListener(v -> {

            if (renderer.recording) {
                return;
            }

            videoWidth = width;
            videoHeight = height;

            status.setText(
                "●  " + width + " × " + height
            );

            resizePreview();
        });

        parent.addView(b);
    }

    void resizePreview() {

        int width = preview.getWidth();
        int height = preview.getHeight();

        if (width == 0 || height == 0) {
            return;
        }

        float ratio =
            (float) videoWidth / videoHeight;

        int w = width;
        int h = (int) (w / ratio);

        if (h > height) {

            h = height;
            w = (int) (h * ratio);
        }

        FrameLayout.LayoutParams p =
            new FrameLayout.LayoutParams(
                w, h, Gravity.CENTER
            );

        viewport.setLayoutParams(p);
    }

    @Override
    protected void onPause() {

        super.onPause();

        viewport.queueEvent(
            () -> renderer.cancelExport()
        );

        viewport.onPause();
    }

    @Override
    protected void onResume() {

        super.onResume();

        viewport.onResume();
    }

    class StudioRenderer
        implements GLSurfaceView.Renderer {

        int width;
        int height;

        float time;

        long previous;

        volatile boolean recording = false;

        MediaCodec encoder;

        MediaMuxer muxer;

        Surface inputSurface;

        android.opengl.EGLDisplay display;

        android.opengl.EGLContext context;

        android.opengl.EGLSurface screen;

        android.opengl.EGLSurface videoSurface;

        ParcelFileDescriptor outputFile;

        Uri outputUri;

        int track = -1;

        boolean muxerStarted;

        int frame;

        int exportWidth;
        int exportHeight;

        float exportOrbit;
        float exportZoom;

        static final int FPS = 30;
        static final int TOTAL_FRAMES = 360;

        @Override
        public void onSurfaceCreated(
            GL10 gl,
            EGLConfig config
        ) {

            previous = System.nanoTime();
        }

        @Override
        public void onSurfaceChanged(
            GL10 gl,
            int w,
            int h
        ) {

            width = w;
            height = h;
        }

        @Override
        public void onDrawFrame(GL10 gl) {

            long now = System.nanoTime();

            float dt = Math.min(
                0.1f,
                (now - previous) / 1_000_000_000f
            );

            previous = now;

            if (playing && !recording) {
                time += dt;
            }

            if (recording) {

                try {

                    time = frame / (float) FPS;

                    encodeFrame();

                } catch (Exception e) {

                    finishExport(
                        false,
                        e.toString()
                    );
                }
            }

            render(
                time,
                width,
                height,
                orbit,
                zoom
            );
        }

        void startExport() {

            if (recording) {
                return;
            }

            try {

                exportWidth = videoWidth;
                exportHeight = videoHeight;

                exportOrbit = orbit;
                exportZoom = zoom;

                frame = 0;
                track = -1;
                muxerStarted = false;

                ContentValues values =
                    new ContentValues();

                values.put(
                    MediaStore.Video.Media.DISPLAY_NAME,
                    "Moba_" +
                    System.currentTimeMillis() +
                    ".mp4"
                );

                values.put(
                    MediaStore.Video.Media.MIME_TYPE,
                    "video/mp4"
                );

                values.put(
                    MediaStore.Video.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_MOVIES +
                    "/MobaBlender"
                );

                values.put(
                    MediaStore.Video.Media.IS_PENDING,
                    1
                );

                outputUri =
                    getContentResolver().insert(
                        MediaStore.Video.Media
                            .EXTERNAL_CONTENT_URI,
                        values
                    );

                if (outputUri == null) {

                    throw new Exception(
                        "Cannot create output"
                    );
                }

                outputFile =
                    getContentResolver()
                        .openFileDescriptor(
                            outputUri, "rw"
                        );

                if (outputFile == null) {

                    throw new Exception(
                        "Cannot open output"
                    );
                }

                muxer = new MediaMuxer(
                    outputFile.getFileDescriptor(),
                    MediaMuxer.OutputFormat
                        .MUXER_OUTPUT_MPEG_4
                );

                MediaFormat format =
                    MediaFormat.createVideoFormat(
                        "video/avc",
                        exportWidth,
                        exportHeight
                    );

                format.setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo
                        .CodecCapabilities
                        .COLOR_FormatSurface
                );

                format.setInteger(
                    MediaFormat.KEY_BIT_RATE,
                    6000000
                );

                format.setInteger(
                    MediaFormat.KEY_FRAME_RATE,
                    FPS
                );

                format.setInteger(
                    MediaFormat.KEY_I_FRAME_INTERVAL,
                    1
                );

                encoder =
                    MediaCodec.createEncoderByType(
                        "video/avc"
                    );

                encoder.configure(
                    format,
                    null,
                    null,
                    MediaCodec.CONFIGURE_FLAG_ENCODE
                );

                inputSurface =
                    encoder.createInputSurface();

                encoder.start();

                display =
                    EGL14.eglGetCurrentDisplay();

                context =
                    EGL14.eglGetCurrentContext();

                screen =
                    EGL14.eglGetCurrentSurface(
                        EGL14.EGL_DRAW
                    );

                int[] id = new int[1];

                EGL14.eglQueryContext(
                    display,
                    context,
                    EGL14.EGL_CONFIG_ID,
                    id,
                    0
                );

                int[] attrs = {

                    EGL14.EGL_CONFIG_ID,
                    id[0],

                    EGL14.EGL_NONE
                };

                android.opengl.EGLConfig[] cfg =
                    new android.opengl.EGLConfig[1];

                int[] count = new int[1];

                EGL14.eglChooseConfig(
                    display,
                    attrs,
                    0,
                    cfg,
                    0,
                    1,
                    count,
                    0
                );

                if (count[0] == 0) {

                    throw new Exception(
                        "Export EGL unavailable"
                    );
                }

                videoSurface =
                    EGL14.eglCreateWindowSurface(
                        display,
                        cfg[0],
                        inputSurface,
                        new int[]{
                            EGL14.EGL_NONE
                        },
                        0
                    );

                if (
                    videoSurface ==
                    EGL14.EGL_NO_SURFACE
                ) {

                    throw new Exception(
                        "Recording surface failed"
                    );
                }

                recording = true;

            } catch (Exception e) {

                finishExport(
                    false,
                    e.toString()
                );
            }
        }

        void encodeFrame() throws Exception {

            drain(false);

            boolean current =
                EGL14.eglMakeCurrent(
                    display,
                    videoSurface,
                    videoSurface,
                    context
                );

            if (!current) {

                throw new Exception(
                    "Cannot activate recorder"
                );
            }

            try {

                render(
                    frame / (float) FPS,
                    exportWidth,
                    exportHeight,
                    exportOrbit,
                    exportZoom
                );

                EGLExt.eglPresentationTimeANDROID(
                    display,
                    videoSurface,
                    frame * 1000000000L / FPS
                );

                if (
                    !EGL14.eglSwapBuffers(
                        display,
                        videoSurface
                    )
                ) {

                    throw new Exception(
                        "Encoder swap failed"
                    );
                }

            } finally {

                EGL14.eglMakeCurrent(
                    display,
                    screen,
                    screen,
                    context
                );
            }

            frame++;

            if (frame % 10 == 0) {

                int progress =
                    frame * 100 / TOTAL_FRAMES;

                runOnUiThread(
                    () -> status.setText(
                        "Rendering " +
                        progress + "%"
                    )
                );
            }

            if (frame >= TOTAL_FRAMES) {

                encoder.signalEndOfInputStream();

                drain(true);

                finishExport(
                    true,
                    "Saved: Movies/MobaBlender"
                );
            }
        }

        void drain(boolean end)
            throws Exception {

            MediaCodec.BufferInfo info =
                new MediaCodec.BufferInfo();

            long deadline =
                System.currentTimeMillis() + 10000;

            while (true) {

                int index =
                    encoder.dequeueOutputBuffer(
                        info,
                        end ? 10000 : 0
                    );

                if (
                    index ==
                    MediaCodec.INFO_TRY_AGAIN_LATER
                ) {

                    if (!end) {
                        return;
                    }

                    if (
                        System.currentTimeMillis()
                        > deadline
                    ) {

                        throw new Exception(
                            "Encoder timeout"
                        );
                    }

                    continue;
                }

                if (
                    index ==
                    MediaCodec.INFO_OUTPUT_FORMAT_CHANGED
                ) {

                    track = muxer.addTrack(
                        encoder.getOutputFormat()
                    );

                    muxer.start();

                    muxerStarted = true;

                    continue;
                }

                if (index < 0) {
                    continue;
                }

                ByteBuffer data =
                    encoder.getOutputBuffer(index);

                if (
                    (info.flags &
                    MediaCodec.BUFFER_FLAG_CODEC_CONFIG)
                    != 0
                ) {

                    info.size = 0;
                }

                if (
                    info.size > 0 &&
                    data != null &&
                    muxerStarted
                ) {

                    data.position(info.offset);

                    data.limit(
                        info.offset + info.size
                    );

                    muxer.writeSampleData(
                        track,
                        data,
                        info
                    );
                }

                boolean done =
                    (info.flags &
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    != 0;

                encoder.releaseOutputBuffer(
                    index,
                    false
                );

                if (done) {
                    return;
                }
            }
        }

        void cancelExport() {

            if (recording) {

                finishExport(
                    false,
                    "Export cancelled"
                );
            }
        }

        void finishExport(
            boolean success,
            String message
        ) {

            recording = false;

            try {

                if (
                    videoSurface != null &&
                    videoSurface !=
                    EGL14.EGL_NO_SURFACE
                ) {

                    EGL14.eglDestroySurface(
                        display,
                        videoSurface
                    );
                }

            } catch (Exception ignored) {}

            videoSurface = null;

            try {

                if (encoder != null) {
                    encoder.stop();
                }

            } catch (Exception ignored) {}

            try {

                if (encoder != null) {
                    encoder.release();
                }

            } catch (Exception ignored) {}

            encoder = null;

            if (inputSurface != null) {

                inputSurface.release();

                inputSurface = null;
            }

            try {

                if (
                    muxer != null &&
                    muxerStarted
                ) {
                    muxer.stop();
                }

            } catch (Exception e) {

                success = false;

                message = "Video finalization failed";
            }

            try {

                if (muxer != null) {
                    muxer.release();
                }

            } catch (Exception ignored) {}

            muxer = null;

            try {

                if (outputFile != null) {
                    outputFile.close();
                }

            } catch (Exception ignored) {}

            outputFile = null;

            try {

                if (outputUri != null) {

                    if (success) {

                        ContentValues values =
                            new ContentValues();

                        values.put(
                            MediaStore.Video.Media
                                .IS_PENDING,
                            0
                        );

                        getContentResolver().update(
                            outputUri,
                            values,
                            null,
                            null
                        );

                    } else {

                        getContentResolver().delete(
                            outputUri,
                            null,
                            null
                        );
                    }
                }

            } catch (Exception ignored) {}

            outputUri = null;

            final String result = message;

            runOnUiThread(() -> {

                exportButton.setEnabled(true);

                status.setText(result);

                Toast.makeText(
                    MainActivity.this,
                    result,
                    Toast.LENGTH_LONG
                ).show();
            });
        }
    }
}
