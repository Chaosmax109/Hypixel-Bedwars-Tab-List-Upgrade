package de.bedwarstab;

/** Die acht Teams in der Reihenfolge, in der sie angezeigt werden. */
public enum Team {
    BLUE('B', '9', 0x5555FF), GREEN('G', 'a', 0x55FF55), RED('R', 'c', 0xFF5555), YELLOW('Y', 'e', 0xFFFF55),
    AQUA('A', 'b', 0x55FFFF), WHITE('W', 'f', 0xFFFFFF), PINK('P', 'd', 0xFF55FF), GRAY('S', '8', 0xAAAAAA);

    public final char letter;
    public final char colorCode;
    public final int rgb;

    Team(char letter, char colorCode, int rgb) {
        this.letter = letter;
        this.colorCode = colorCode;
        this.rgb = rgb;
    }

    static Team byLetter(char letter) {
        for (Team team : values()) if (team.letter == letter) return team;
        return null;
    }

    static Team byColorCode(char code) {
        for (Team team : values()) if (team.colorCode == code) return team;
        return null;
    }
}
