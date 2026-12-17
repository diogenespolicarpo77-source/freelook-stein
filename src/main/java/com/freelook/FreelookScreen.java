package com.freelook;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;

/**
 * Fallback configuration screen opened from the Stein Loader mod list's Configure button.
 */
final class FreelookScreen extends GuiScreen {

    private final GuiScreen parent;

    FreelookScreen(Object parent) {
        this.parent = (GuiScreen) parent;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int x = width / 2 - 100;
        int y = height / 2 - 100;

        buttonList.add(new GuiButton(1, x, y, modeLabel()));
        buttonList.add(new GuiButton(2, x, y + 22, cameraLabel()));
        buttonList.add(new GuiButton(3, x, y + 44, invertPitchLabel()));
        buttonList.add(new GuiButton(4, x, y + 66, invertYawLabel()));
        buttonList.add(new GuiButton(5, x, y + 88, crosshairLabel()));
        buttonList.add(new GuiButton(8, x, y + 110, crosshairOnHeadLabel()));
        buttonList.add(new GuiButton(6, x, y + 132, smoothCameraLabel()));
        buttonList.add(new GuiButton(9, x, y + 154, smoothEnterLabel()));
        buttonList.add(new GuiButton(7, x, y + 176, smoothReturnLabel()));
        buttonList.add(new GuiButton(0, x, y + 202, "Done"));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        FreelookConfig cfg = FreelookMod.CONFIG.get();
        switch (button.id) {
            case 1 -> {
                cfg.toggleMode = !cfg.toggleMode;
                button.displayString = modeLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 2 -> {
                cfg.cameraMode = (cfg.cameraMode + 1) % FreelookMod.CAMERA_MODES.length;
                button.displayString = cameraLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 3 -> {
                cfg.invertPitch = !cfg.invertPitch;
                button.displayString = invertPitchLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 4 -> {
                cfg.invertYaw = !cfg.invertYaw;
                button.displayString = invertYawLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 5 -> {
                cfg.hideCrosshair = !cfg.hideCrosshair;
                button.displayString = crosshairLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 6 -> {
                cfg.smoothCamera = !cfg.smoothCamera;
                button.displayString = smoothCameraLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 7 -> {
                cfg.smoothReturn = !cfg.smoothReturn;
                button.displayString = smoothReturnLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 8 -> {
                cfg.keepCrosshairOnHead = !cfg.keepCrosshairOnHead;
                button.displayString = crosshairOnHeadLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            case 9 -> {
                cfg.smoothEnter = !cfg.smoothEnter;
                button.displayString = smoothEnterLabel();
                FreelookMod.CONFIG.saveSoon();
            }
            default -> mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRendererObj, "Freelook", width / 2, height / 2 - 118, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private static String modeLabel() {
        return "Mode: " + (FreelookMod.CONFIG.get().toggleMode ? "Toggle" : "Hold");
    }

    private static String cameraLabel() {
        int i = FreelookMod.CONFIG.get().cameraMode;
        String name =
                i >= 0 && i < FreelookMod.CAMERA_MODES.length
                        ? FreelookMod.CAMERA_MODES[i]
                        : "?";
        return "Camera: " + name;
    }

    private static String invertPitchLabel() {
        return "Invert up and down: " + onOff(FreelookMod.CONFIG.get().invertPitch);
    }

    private static String invertYawLabel() {
        return "Invert left and right: " + onOff(FreelookMod.CONFIG.get().invertYaw);
    }

    private static String crosshairLabel() {
        return "Hide crosshair: " + onOff(FreelookMod.CONFIG.get().hideCrosshair);
    }

    private static String crosshairOnHeadLabel() {
        return "Keep crosshair on head: " + onOff(FreelookMod.CONFIG.get().keepCrosshairOnHead);
    }

    private static String smoothCameraLabel() {
        return "Smooth camera: " + onOff(FreelookMod.CONFIG.get().smoothCamera);
    }

    private static String smoothEnterLabel() {
        return "Smooth enter: " + onOff(FreelookMod.CONFIG.get().smoothEnter);
    }

    private static String smoothReturnLabel() {
        return "Smooth return: " + onOff(FreelookMod.CONFIG.get().smoothReturn);
    }

    private static String onOff(boolean v) {
        return v ? "ON" : "OFF";
    }
}
