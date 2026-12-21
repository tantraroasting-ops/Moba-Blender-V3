#pragma once

#include <cmath>

struct Color {
    float r, g, b;
};

struct AnimationScene {

    float characterX = 0.0f;
    float characterY = 0.0f;
    float characterZ = 0.0f;

    float bodyRotation = 0.0f;
    float headRotation = 0.0f;

    float leftArm = 0.0f;
    float rightArm = 0.0f;

    float leftLeg = 0.0f;
    float rightLeg = 0.0f;

    float cameraAngle = 0.0f;
    float cameraDistance = 6.0f;

    Color sky = {0.48f, 0.81f, 0.96f};

    Color hair = {0.61f, 0.19f, 0.11f};

    Color hoodie = {0.39f, 0.51f, 0.23f};

    Color skin = {0.98f, 0.75f, 0.59f};

    Color boots = {0.52f, 0.31f, 0.12f};

    Color ground = {0.33f, 0.64f, 0.32f};

    bool forest = true;
};

// Duration in seconds
constexpr float DURATION = 12.0f;

// Main animation function

AnimationScene animate(float time) {

    AnimationScene scene;

    float t = std::fmod(time, DURATION);

    // 0 - 5 seconds: Walking

    if (t < 5.0f) {

        float walk = std::sin(t * 8.0f);

        scene.characterZ = -2.0f + t * 0.4f;

        scene.leftLeg = walk * 30.0f;

        scene.rightLeg = -walk * 30.0f;

        scene.leftArm = -walk * 25.0f;

        scene.rightArm = walk * 25.0f;

        scene.characterY =
            std::abs(walk) * 0.065f;
    }

    // 5 - 7 seconds: Look around

    else if (t < 7.0f) {

        scene.headRotation =
            std::sin((t - 5.0f) * 3.14159f)
            * 32.0f;
    }

    // 7 - 10 seconds: Wave hand

    else if (t < 10.0f) {

        scene.rightArm =
            -125.0f +
            std::sin((t - 7.0f) * 7.0f)
            * 22.0f;

        scene.headRotation =
            std::sin(t * 3.0f) * 8.0f;
    }

    // 10 - 12 seconds: Jump

    else {

        float jump = (t - 10.0f) / 2.0f;

        scene.characterY =
            std::sin(jump * 3.14159f)
            * 0.85f;

        scene.leftArm = -45.0f;

        scene.rightArm = -45.0f;
    }

    // Cinematic camera movement

    scene.cameraAngle =
        std::sin(t * 0.35f) * 12.0f;

    scene.cameraDistance =
        6.0f + std::cos(t * 0.45f) * 0.25f;

    return scene;
}
