package com.freelook;

import dev.xavier.stein.loader.api.Keys;

/**
 * Persistent configuration for Freelook, stored in {@code config/freelook.json}.
 */
public final class FreelookConfig {

    /** Key code (LWJGL 2 key code, or negative mouse button code {@code button - 100}). */
    public int key = Keys.KEY_R;

    /** {@code false} = Hold to look around, {@code true} = Press to turn on and off. */
    public boolean toggleMode = false;

    /**
     * Camera perspective when Freelook is active:
     * 0 = Third person, behind;
     * 1 = Keep the current view;
     * 2 = Third person, front;
     * 3 = First person.
     */
    public int cameraMode = 0;

    /** Invert vertical camera movement (up and down). */
    public boolean invertPitch = false;

    /** Invert horizontal camera movement (left and right). */
    public boolean invertYaw = false;

    /** Hide the crosshair while Freelook is active. */
    public boolean hideCrosshair = false;

    /** Keep the crosshair visible and centered on the player's head in third person. */
    public boolean keepCrosshairOnHead = true;

    /** Apply frame-rate-independent smoothing to camera rotation while looking around. */
    public boolean smoothCamera = false;

    /** Smoothly zoom out into Freelook when activated (exact inverse of Smooth return). */
    public boolean smoothEnter = false;

    /** Smoothly return the camera to the player's view when Freelook turns off. */
    public boolean smoothReturn = false;

    /** Shared animation speed multiplier for Smooth enter and Smooth return. */
    public double smoothSpeed = 1.0;

    /** Horizontal sensitivity multiplier. */
    public double yawSensitivity = 1.0;

    /** Vertical sensitivity multiplier. */
    public double pitchSensitivity = 1.0;
}
