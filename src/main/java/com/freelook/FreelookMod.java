package com.freelook;

import dev.xavier.stein.loader.api.Keys;
import dev.xavier.stein.loader.api.ModConfig;
import dev.xavier.stein.loader.api.Option;
import dev.xavier.stein.loader.api.Page;
import dev.xavier.stein.loader.api.SteinMod;
import dev.xavier.stein.loader.api.event.CameraSetup;
import dev.xavier.stein.loader.api.event.Events;
import dev.xavier.stein.loader.api.event.FrameStart;
import dev.xavier.stein.loader.api.event.KeyInput;
import dev.xavier.stein.loader.api.event.MouseInput;
import dev.xavier.stein.loader.api.event.MouseLook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityPlayerSP;

/**
 * Zero-delay Freelook mod for Stein Loader (Minecraft 1.8.9).
 *
 * <p>Input and state transitions run on {@link FrameStart}, {@link KeyInput.Post}, and {@link
 * MouseInput.Post} rather than waiting for a 50ms client tick, giving immediate per-frame
 * response. When {@code keepCrosshairOnHead} is enabled, camera angles are applied in {@code
 * EntityRenderer.orientCamera} so the camera orbits around the player's head; when disabled, {@link
 * CameraSetup} pivots around the camera instead.
 */
public final class FreelookMod implements SteinMod {

    static final String ID = "freelook";

    private static final String[] KEY_MODES = {
        "Hold to look around",
        "Press to turn on and off"
    };

    static final String[] CAMERA_MODES = {
        "Third person, behind",
        "Keep the current view",
        "Third person, front",
        "First person"
    };

    private static final float MOUSE_SCALE = 0.15F;
    private static final float DEFAULT_THIRD_PERSON_DISTANCE = 4.0F;
    // Stay outside the player's head/body hitbox so the camera never clips inside for a frame.
    private static final float MIN_TRANSITION_DISTANCE = 0.85F;
    private static final float BASE_TRANSITION_DURATION = 0.18F;
    private static final float SMOOTH_CAMERA_SPEED = 22.0F;

    static final ModConfig<FreelookConfig> CONFIG = ModConfig.of(ID, FreelookConfig.class);

    private static volatile boolean active;
    private static volatile boolean entering;
    private static volatile boolean returning;

    private static volatile float currentYaw;
    private static volatile float currentPitch;

    private int previousPerspective;
    private boolean savedPerspective;

    private float targetYaw;
    private float targetPitch;
    private float returnStartYaw;
    private float returnStartPitch;
    private float transitionProgress = 1.0F;
    private long lastFrameNanos;

    public FreelookMod() {
        Events.on(FrameStart.class, e -> onFrameStart());
        Events.on(KeyInput.Post.class, this::onKeyInput);
        Events.on(MouseInput.Post.class, this::onMouseInput);
        Events.on(MouseLook.class, this::onMouseLook);
        Events.on(CameraSetup.class, this::onCameraSetup);
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isOrbitAroundHead() {
        return (active || returning) && CONFIG.get().keepCrosshairOnHead;
    }

    public static float getCameraYaw() {
        return currentYaw;
    }

    public static float getCameraPitch() {
        return currentPitch;
    }

    public static boolean shouldHideCrosshair() {
        return (active || returning) && CONFIG.get().hideCrosshair;
    }

    public static boolean shouldKeepCrosshairOnHead() {
        FreelookConfig cfg = CONFIG.get();
        return (active || returning) && !cfg.hideCrosshair && cfg.keepCrosshairOnHead;
    }

    private void onFrameStart() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null) {
            resetState(mc);
            return;
        }

        long now = System.nanoTime();
        float dt =
                lastFrameNanos == 0L
                        ? 0.016F
                        : Math.min(0.1F, Math.max(0.0F, (now - lastFrameNanos) / 1_000_000_000.0F));
        lastFrameNanos = now;

        FreelookConfig cfg = CONFIG.get();

        if (mc.currentScreen != null) {
            if (!cfg.toggleMode && active) {
                deactivate(mc, player);
            }
        } else if (!cfg.toggleMode) {
            boolean down = cfg.key != Keys.KEY_NONE && Keys.isDown(cfg.key);
            if (down && !active) {
                activate(mc, player);
            } else if (!down && active) {
                deactivate(mc, player);
            }
        }

        float duration = BASE_TRANSITION_DURATION / (float) Math.max(0.1, cfg.smoothSpeed);
        float step = dt / duration;

        if (active) {
            if (cfg.smoothCamera) {
                float alpha = 1.0F - (float) Math.exp(-SMOOTH_CAMERA_SPEED * dt);
                currentYaw = lerpAngle(currentYaw, targetYaw, alpha);
                currentPitch = currentPitch + (targetPitch - currentPitch) * alpha;
            } else {
                currentYaw = targetYaw;
                currentPitch = targetPitch;
            }

            if (entering) {
                transitionProgress = Math.min(1.0F, transitionProgress + step);
                float eased = smoothstep(transitionProgress);
                float dist =
                        MIN_TRANSITION_DISTANCE
                                + (DEFAULT_THIRD_PERSON_DISTANCE - MIN_TRANSITION_DISTANCE)
                                        * eased;
                applyDistance(mc, dist);
                if (transitionProgress >= 1.0F) {
                    entering = false;
                    applyDistance(mc, DEFAULT_THIRD_PERSON_DISTANCE);
                }
            }
        } else if (returning) {
            transitionProgress = Math.max(0.0F, transitionProgress - step);
            float eased = smoothstep(transitionProgress);
            float k = 1.0F - eased;

            currentYaw = lerpAngle(returnStartYaw, player.rotationYaw, k);
            currentPitch = returnStartPitch + (player.rotationPitch - returnStartPitch) * k;

            if (savedPerspective && previousPerspective == 0 && mc.gameSettings.thirdPersonView != 0) {
                float dist =
                        MIN_TRANSITION_DISTANCE
                                + (DEFAULT_THIRD_PERSON_DISTANCE - MIN_TRANSITION_DISTANCE)
                                        * eased;
                applyDistance(mc, dist);
            }

            if (transitionProgress <= 0.0F) {
                returning = false;
                restorePerspective(mc);
            }
        }
    }

    private void onKeyInput(KeyInput.Post e) {
        FreelookConfig cfg = CONFIG.get();
        if (!cfg.toggleMode || cfg.key <= 0 || !e.down() || e.repeat() || e.key() != cfg.key) {
            return;
        }
        toggleFromInput();
    }

    private void onMouseInput(MouseInput.Post e) {
        FreelookConfig cfg = CONFIG.get();
        if (!cfg.toggleMode || cfg.key >= 0 || !e.down() || e.button() < 0) {
            return;
        }
        if ((e.button() - 100) == cfg.key) {
            toggleFromInput();
        }
    }

    private void toggleFromInput() {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayerSP player = mc.thePlayer;
        if (player == null || mc.theWorld == null || mc.currentScreen != null) {
            return;
        }
        if (active) {
            deactivate(mc, player);
        } else {
            activate(mc, player);
        }
    }

    private void onMouseLook(MouseLook e) {
        if (!active) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen != null) {
            return;
        }

        FreelookConfig cfg = CONFIG.get();
        float yawSign = cfg.invertYaw ? -1.0F : 1.0F;
        float pitchSign = cfg.invertPitch ? 1.0F : -1.0F;

        targetYaw += e.yaw() * MOUSE_SCALE * yawSign * (float) cfg.yawSensitivity;
        targetPitch += e.pitch() * MOUSE_SCALE * pitchSign * (float) cfg.pitchSensitivity;
        targetPitch = clampPitch(targetPitch);

        if (!cfg.smoothCamera) {
            currentYaw = targetYaw;
            currentPitch = targetPitch;
        }

        e.cancel();
    }

    private void onCameraSetup(CameraSetup e) {
        if ((!active && !returning) || CONFIG.get().keepCrosshairOnHead) {
            return;
        }
        e.yaw(currentYaw);
        e.pitch(currentPitch);
    }

    private void activate(Minecraft mc, EntityPlayerSP player) {
        FreelookConfig cfg = CONFIG.get();
        boolean wasReturning = returning;
        if (!wasReturning) {
            previousPerspective = mc.gameSettings.thirdPersonView;
            savedPerspective = true;
            currentYaw = player.rotationYaw;
            currentPitch = player.rotationPitch;
            transitionProgress = previousPerspective == 0 ? 0.0F : 1.0F;
        }
        targetYaw = currentYaw;
        targetPitch = clampPitch(currentPitch);
        returning = false;
        active = true;

        applyCameraMode(mc, cfg.cameraMode);

        boolean isThirdPersonNow = mc.gameSettings.thirdPersonView != 0;
        if (cfg.smoothEnter && isThirdPersonNow && transitionProgress < 1.0F) {
            entering = true;
            float eased = smoothstep(transitionProgress);
            float dist =
                    MIN_TRANSITION_DISTANCE
                            + (DEFAULT_THIRD_PERSON_DISTANCE - MIN_TRANSITION_DISTANCE) * eased;
            applyDistance(mc, dist);
        } else {
            entering = false;
            transitionProgress = 1.0F;
            applyDistance(mc, DEFAULT_THIRD_PERSON_DISTANCE);
        }
    }

    private void deactivate(Minecraft mc, EntityPlayerSP player) {
        active = false;
        entering = false;
        if (CONFIG.get().smoothReturn) {
            returnStartYaw = currentYaw;
            returnStartPitch = currentPitch;
            if (!savedPerspective || previousPerspective != 0) {
                transitionProgress = 1.0F;
            }
            returning = true;
        } else {
            returning = false;
            transitionProgress = 1.0F;
            currentYaw = player.rotationYaw;
            currentPitch = player.rotationPitch;
            restorePerspective(mc);
        }
    }

    private void deactivateImmediate() {
        Minecraft mc = Minecraft.getMinecraft();
        active = false;
        entering = false;
        returning = false;
        transitionProgress = 1.0F;
        restorePerspective(mc);
    }

    private void resetState(Minecraft mc) {
        active = false;
        entering = false;
        returning = false;
        savedPerspective = false;
        transitionProgress = 1.0F;
        lastFrameNanos = 0L;
        applyDistance(mc, DEFAULT_THIRD_PERSON_DISTANCE);
    }

    private void applyCameraMode(Minecraft mc, int mode) {
        switch (mode) {
            case 0 -> mc.gameSettings.thirdPersonView = 1; // Third person, behind
            case 2 -> mc.gameSettings.thirdPersonView = 2; // Third person, front
            case 3 -> mc.gameSettings.thirdPersonView = 0; // First person
            default -> {
                // 1 = Keep the current view
            }
        }
    }

    private void restorePerspective(Minecraft mc) {
        if (savedPerspective) {
            mc.gameSettings.thirdPersonView = previousPerspective;
            savedPerspective = false;
        }
        applyDistance(mc, DEFAULT_THIRD_PERSON_DISTANCE);
    }

    private static void applyDistance(Minecraft mc, float distance) {
        if (mc != null && mc.entityRenderer != null) {
            mc.entityRenderer.thirdPersonDistance = distance;
            mc.entityRenderer.thirdPersonDistanceTemp = distance;
        }
    }

    private static float smoothstep(float t) {
        float c = Math.max(0.0F, Math.min(1.0F, t));
        return c * c * (3.0F - 2.0F * c);
    }

    private static float clampPitch(float pitch) {
        return Math.max(-90.0F, Math.min(90.0F, pitch));
    }

    private static float wrapDegrees(float deg) {
        deg %= 360.0F;
        if (deg >= 180.0F) {
            deg -= 360.0F;
        }
        if (deg < -180.0F) {
            deg += 360.0F;
        }
        return deg;
    }

    private static float lerpAngle(float from, float to, float alpha) {
        return from + wrapDegrees(to - from) * alpha;
    }

    @Override
    public void onPage(Page page) {
        FreelookConfig cfg = CONFIG.get();
        page.title("Freelook").icon("screen");

        page.option(
                Option.cycle(
                                "The key",
                                KEY_MODES,
                                () -> cfg.toggleMode ? 1 : 0,
                                i -> {
                                    cfg.toggleMode = i == 1;
                                    deactivateImmediate();
                                    CONFIG.saveSoon();
                                })
                        .withKey(
                                () -> cfg.key,
                                k -> {
                                    cfg.key = k;
                                    CONFIG.saveSoon();
                                }));

        page.option(
                Option.cycle(
                        "Camera",
                        CAMERA_MODES,
                        () -> cfg.cameraMode,
                        v -> {
                            cfg.cameraMode = v;
                            CONFIG.saveSoon();
                        }));

        page.option(
                Option.toggle(
                        "Invert up and down",
                        () -> cfg.invertPitch,
                        v -> {
                            cfg.invertPitch = v;
                            CONFIG.saveSoon();
                        }));

        page.option(
                Option.toggle(
                        "Invert left and right",
                        () -> cfg.invertYaw,
                        v -> {
                            cfg.invertYaw = v;
                            CONFIG.saveSoon();
                        }));

        page.option(
                Option.toggle(
                        "Hide the crosshair while looking around",
                        () -> cfg.hideCrosshair,
                        v -> {
                            cfg.hideCrosshair = v;
                            CONFIG.saveSoon();
                        }));

        page.option(
                Option.toggle(
                                "Keep crosshair on head",
                                () -> cfg.keepCrosshairOnHead,
                                v -> {
                                    cfg.keepCrosshairOnHead = v;
                                    CONFIG.saveSoon();
                                })
                        .describe(
                                "Orbits around your head with fixed crosshair; when off, pivots around the camera"));

        page.option(
                Option.toggle(
                                "Smooth camera movement",
                                () -> cfg.smoothCamera,
                                v -> {
                                    cfg.smoothCamera = v;
                                    CONFIG.saveSoon();
                                })
                        .describe(
                                "Applies frame-rate-independent smoothing to camera rotation"));

        page.option(
                Option.toggle(
                                "Smooth enter",
                                () -> cfg.smoothEnter,
                                v -> {
                                    cfg.smoothEnter = v;
                                    CONFIG.saveSoon();
                                })
                        .describe(
                                "Smoothly zooms out when activating Freelook (inverse of Smooth return)"));

        page.option(
                Option.toggle(
                        "Smooth return",
                        () -> cfg.smoothReturn,
                        v -> {
                            cfg.smoothReturn = v;
                            CONFIG.saveSoon();
                        }));

        page.option(
                Option.slider(
                        "Smooth speed",
                        0.5,
                        2.5,
                        0.1,
                        () -> cfg.smoothSpeed,
                        v -> {
                            cfg.smoothSpeed = v;
                            CONFIG.saveSoon();
                        },
                        v -> String.format("%.1fx", v)));

        page.option(
                Option.slider(
                        "Yaw sensitivity",
                        0.1,
                        3.0,
                        0.1,
                        () -> cfg.yawSensitivity,
                        v -> {
                            cfg.yawSensitivity = v;
                            CONFIG.saveSoon();
                        },
                        v -> String.format("%.1fx", v)));

        page.option(
                Option.slider(
                        "Pitch sensitivity",
                        0.1,
                        3.0,
                        0.1,
                        () -> cfg.pitchSensitivity,
                        v -> {
                            cfg.pitchSensitivity = v;
                            CONFIG.saveSoon();
                        },
                        v -> String.format("%.1fx", v)));

        page.restore(
                () -> {
                    deactivateImmediate();
                    CONFIG.reset();
                });
    }

    @Override
    public Object configScreen(Object parent) {
        return new FreelookScreen(parent);
    }

    @Override
    public void onSuspend() {
        deactivateImmediate();
    }
}
