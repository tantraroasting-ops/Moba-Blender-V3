#include <jni.h>
#include <GLES/gl.h>
#include <cmath>
#include <algorithm>

#include "scene.cpp"

constexpr float PI = 3.14159265f;

static void color(Color c, float light = 1.0f) {

    glColor4f(
        std::min(1.0f, c.r * light),
        std::min(1.0f, c.g * light),
        std::min(1.0f, c.b * light),
        1.0f
    );
}

static void polygon(
    float bottomRadius,
    float topRadius,
    float height,
    int sides,
    Color c
) {

    float half = height * 0.5f;

    for (int i = 0; i < sides; i++) {

        float a = 2.0f * PI * i / sides;
        float b = 2.0f * PI * (i + 1) / sides;

        float ca = std::cos(a);
        float sa = std::sin(a);

        float cb = std::cos(b);
        float sb = std::sin(b);

        GLfloat face[] = {

            ca * bottomRadius, -half,
            sa * bottomRadius,

            cb * bottomRadius, -half,
            sb * bottomRadius,

            ca * topRadius, half,
            sa * topRadius,

            cb * topRadius, half,
            sb * topRadius
        };

        float shade =
            0.78f +
            0.22f * std::cos(a - 0.7f);

        color(c, shade);

        glVertexPointer(
            3, GL_FLOAT, 0, face
        );

        glDrawArrays(
            GL_TRIANGLE_STRIP, 0, 4
        );

        GLfloat top[] = {

            0, half, 0,

            ca * topRadius, half,
            sa * topRadius,

            cb * topRadius, half,
            sb * topRadius
        };

        color(c, 1.12f);

        glVertexPointer(
            3, GL_FLOAT, 0, top
        );

        glDrawArrays(GL_TRIANGLES, 0, 3);

        GLfloat bottom[] = {

            0, -half, 0,

            ca * bottomRadius, -half,
            sa * bottomRadius,

            cb * bottomRadius, -half,
            sb * bottomRadius
        };

        color(c, 0.6f);

        glVertexPointer(
            3, GL_FLOAT, 0, bottom
        );

        glDrawArrays(GL_TRIANGLES, 0, 3);
    }
}

static void part(
    float x, float y, float z,
    float bottom,
    float top,
    float height,
    Color c,
    int sides = 8
) {

    glPushMatrix();

    glTranslatef(x, y, z);

    polygon(
        bottom, top,
        height, sides, c
    );

    glPopMatrix();
}

static void tree(
    float x,
    float z,
    float size
) {

    glPushMatrix();

    glTranslatef(x, 0, z);

    glScalef(size, size, size);

    part(
        0, 0.6f, 0,
        0.15f, 0.11f, 1.2f,
        {0.39f, 0.23f, 0.12f},
        6
    );

    part(
        0, 1.65f, 0,
        0.85f, 0.0f, 1.8f,
        {0.11f, 0.43f, 0.22f},
        7
    );

    part(
        0, 2.25f, 0,
        0.64f, 0.0f, 1.55f,
        {0.16f, 0.55f, 0.26f},
        7
    );

    glPopMatrix();
}

static void drawLeg(
    float x,
    float angle,
    const AnimationScene& s
) {

    glPushMatrix();

    glTranslatef(x, 1.04f, 0);

    glRotatef(angle, 1, 0, 0);

    // Leg

    part(
        0, -0.32f, 0,
        0.095f, 0.115f, 0.64f,
        {0.12f, 0.11f, 0.20f}
    );

    // Boot

    part(
        0, -0.79f, 0.025f,
        0.12f, 0.14f, 0.44f,
        s.boots
    );

    // Boot cuff

    part(
        0, -0.59f, 0,
        0.16f, 0.16f, 0.13f,
        {0.76f, 0.88f, 0.88f}
    );

    // Foot

    glPushMatrix();

    glTranslatef(0, -0.96f, 0.09f);

    glScalef(1, 0.65f, 1.6f);

    polygon(
        0.13f, 0.13f, 0.18f,
        8, s.boots
    );

    glPopMatrix();

    glPopMatrix();
}

static void drawArm(
    float x,
    float angle,
    float side,
    const AnimationScene& s
) {

    glPushMatrix();

    glTranslatef(x, 1.94f, 0);

    glRotatef(side * 13.0f, 0, 0, 1);

    glRotatef(angle, 1, 0, 0);

    part(
        0, -0.35f, 0,
        0.095f, 0.135f, 0.7f,
        s.hoodie
    );

    part(
        0, -0.71f, 0,
        0.105f, 0.12f, 0.12f,
        {0.53f, 0.64f, 0.31f}
    );

    part(
        0, -0.83f, 0,
        0.065f, 0.09f, 0.15f,
        {0.13f, 0.12f, 0.22f}
    );

    glPopMatrix();
}

static void drawCharacter(
    const AnimationScene& s
) {

    glPushMatrix();

    glTranslatef(
        s.characterX,
        s.characterY,
        s.characterZ
    );

    glRotatef(
        s.bodyRotation, 0, 1, 0
    );

    // Legs

    drawLeg(-0.145f, s.leftLeg, s);
    drawLeg(0.145f, s.rightLeg, s);

    // Hoodie

    part(
        0, 1.48f, 0,
        0.41f, 0.29f, 1.05f,
        s.hoodie,
        9
    );

    // Collar

    part(
        0, 1.99f, 0,
        0.31f, 0.23f, 0.19f,
        {0.31f, 0.41f, 0.18f}
    );

    // Arms

    drawArm(
        -0.31f,
        s.leftArm,
        -1, s
    );

    drawArm(
        0.31f,
        s.rightArm,
        1, s
    );

    // Neck

    part(
        0, 2.10f, 0,
        0.11f, 0.11f, 0.24f,
        s.skin
    );

    // Head

    glPushMatrix();

    glTranslatef(0, 2.42f, 0);

    glRotatef(
        s.headRotation, 0, 1, 0
    );

    // Back hair

    part(
        0, -0.06f, -0.14f,
        0.335f, 0.33f, 0.84f,
        s.hair,
        10
    );

    // Face

    part(
        0, 0, 0.055f,
        0.245f, 0.32f, 0.55f,
        s.skin,
        10
    );

    // Top hair

    part(
        0, 0.29f, 0,
        0.355f, 0.22f, 0.23f,
        s.hair,
        10
    );

    // Hair strands

    for (int side : {-1, 1}) {

        part(
            side * 0.29f,
            -0.06f,
            0.14f,
            0.045f,
            0.095f,
            0.59f,
            s.hair,
            6
        );

        // Eye white

        part(
            side * 0.115f,
            0.025f,
            0.333f,
            0.052f,
            0.055f,
            0.09f,
            {0.94f, 0.96f, 1.0f},
            8
        );

        // Eye pupil

        part(
            side * 0.115f,
            0.025f,
            0.369f,
            0.034f,
            0.035f,
            0.07f,
            {0.07f, 0.10f, 0.15f},
            8
        );
    }

    // Mouth

    glPushMatrix();

    glTranslatef(0, -0.135f, 0.323f);

    glScalef(2.4f, 0.7f, 1.0f);

    polygon(
        0.025f, 0.025f, 0.035f,
        7,
        {0.78f, 0.25f, 0.21f}
    );

    glPopMatrix();

    glPopMatrix();

    glPopMatrix();
}

extern "C"
JNIEXPORT void JNICALL
Java_com_moba_blender_MainActivity_render(
    JNIEnv*,
    jclass,
    jfloat time,
    jint width,
    jint height,
    jfloat orbit,
    jfloat zoom
) {

    if (width <= 0 || height <= 0) {
        return;
    }

    AnimationScene s = animate(time);

    glViewport(0, 0, width, height);

    glClearColor(
        s.sky.r,
        s.sky.g,
        s.sky.b,
        1.0f
    );

    glClear(
        GL_COLOR_BUFFER_BIT |
        GL_DEPTH_BUFFER_BIT
    );

    glEnable(GL_DEPTH_TEST);

    glEnableClientState(GL_VERTEX_ARRAY);

    glDisable(GL_CULL_FACE);

    glMatrixMode(GL_PROJECTION);

    glLoadIdentity();

    float aspect =
        static_cast<float>(width) / height;

    float top = 0.043f;

    glFrustumf(
        -top * aspect,
        top * aspect,
        -top,
        top,
        0.1f,
        100.0f
    );

    glMatrixMode(GL_MODELVIEW);

    glLoadIdentity();

    glTranslatef(
        0,
        -1.46f,
        -s.cameraDistance * zoom
    );

    glRotatef(5, 1, 0, 0);

    glRotatef(
        s.cameraAngle + orbit,
        0, 1, 0
    );

    // Ground

    part(
        0, -0.07f, 0,
        35, 35, 0.12f,
        s.ground,
        24
    );

    // Forest

    if (s.forest) {

        for (int i = 0; i < 8; i++) {

            float x = 2.6f + i * 1.5f;

            float z = -2.0f - i * 0.85f;

            float size =
                0.85f + (i % 3) * 0.2f;

            tree(x, z, size);

            tree(
                -x,
                z - 0.7f,
                size
            );
        }
    }

    // Character contact shadow

    glPushMatrix();

    glTranslatef(
        s.characterX,
        0.004f,
        s.characterZ
    );

    glScalef(1.0f, 1.0f, 0.65f);

    polygon(
        0.48f, 0.48f, 0.006f,
        16,
        {0.23f, 0.43f, 0.22f}
    );

    glPopMatrix();

    drawCharacter(s);

    glDisableClientState(GL_VERTEX_ARRAY);
}
