package de.bedwarstab;

import net.labymod.api.client.gfx.pipeline.renderer.text.FontFlags;
import net.labymod.api.client.gui.screen.state.ScreenCanvas;

/** Zeichnet ueber Laby, verschoben und skaliert. */
final class LabyPainter implements Painter {
    private final ScreenCanvas canvas;
    private float left, top, scale = 1;

    LabyPainter(ScreenCanvas canvas) { this.canvas = canvas; }

    void place(float left, float top, float scale) {
        this.left = left;
        this.top = top;
        this.scale = scale;
    }

    @Override public float width(String text) { return canvas.getTextWidth(text); }

    @Override public void text(String text, float x, float y, int argb) {
        canvas.submitText(text, left + x * scale, top + y * scale, argb, scale, FontFlags.SHADOW);
    }

    @Override public void rect(float x, float y, float width, float height, int argb) {
        canvas.submitRelativeRect(left + x * scale, top + y * scale, width * scale, height * scale, argb);
    }

    @Override public void face(Roster.Player player, float x, float y, float size, int argb) {
        canvas.submitPlayerFace(player.id, left + x * scale, top + y * scale, size * scale, size * scale, argb, true);
    }
}
