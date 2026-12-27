package de.bedwarstab;

/** Zeichenflaeche. Im Spiel steckt Laby dahinter, im Test ein Bild. Farben sind ARGB. */
public interface Painter {
    float width(String text);
    void text(String text, float x, float y, int argb);
    void rect(float x, float y, float width, float height, int argb);
    void face(Roster.Player player, float x, float y, float size, int argb);
}
