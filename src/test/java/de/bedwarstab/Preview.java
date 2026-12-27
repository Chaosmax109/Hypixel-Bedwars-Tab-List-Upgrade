package de.bedwarstab;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;

/** Zeichnet die Tabliste mit der echten Minecraft-Schrift in PNGs und prueft, dass nichts ueber den Rand ragt. */
public class Preview {
    static final int SCREEN_W = 960, SCREEN_H = 540, ZOOM = 2;
    static BufferedImage ascii;

    static class Image implements Painter {
        final Graphics2D g;
        float left, top, scale = 1, maxX, maxY, minX, minY;
        Image(Graphics2D g) { this.g = g; }

        int glyph(char c) {
            if (c == ' ') return 4;
            if (c > 126) return 8;
            int cell = ascii.getWidth() / 16;
            for (int x = cell - 1; x >= 0; x--) for (int y = 0; y < cell; y++) {
                if (ascii.getRGB(c % 16 * cell + x, c / 16 * cell + y) >>> 24 != 0) return (x + 1) * 8 / cell + 1;
            }
            return 0;
        }

        @Override public float width(String text) { return text.chars().map(c -> glyph((char) c)).sum(); }

        @Override public void text(String text, float x, float y, int argb) {
            draw(text, x + 1, y + 1, argb & 0xFF000000 | (argb >> 2 & 0x3F3F3F));
            draw(text, x, y, argb);
            bounds(x, y, width(text), 8);
        }

        void draw(String text, float x, float y, int argb) {
            int cell = ascii.getWidth() / 16;
            for (char c : text.toCharArray()) {
                if (c > 126) {
                    g.setColor(new Color(argb, true));
                    g.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 1).deriveFont(8 * scale));
                    g.drawString(String.valueOf(c), left + x * scale, top + (y + 7) * scale);
                } else if (c != ' ') {
                    BufferedImage tinted = new BufferedImage(cell, cell, BufferedImage.TYPE_INT_ARGB);
                    for (int i = 0; i < cell * cell; i++) {
                        if (ascii.getRGB(c % 16 * cell + i % cell, c / 16 * cell + i / cell) >>> 24 != 0) tinted.setRGB(i % cell, i / cell, argb);
                    }
                    g.drawImage(tinted, Math.round(left + x * scale), Math.round(top + y * scale), Math.round(8 * scale), Math.round(8 * scale), null);
                }
                x += glyph(c);
            }
        }

        @Override public void rect(float x, float y, float width, float height, int argb) {
            g.setColor(new Color(argb, true));
            g.fill(new Rectangle2D.Float(left + x * scale, top + y * scale, width * scale, height * scale));
            bounds(x, y, width, height);
        }

        @Override public void face(Roster.Player player, float x, float y, float size, int argb) {
            rect(x, y, size, size, argb & 0xFF000000 | 0x8A5A3C);
            rect(x, y, size, 2, argb & 0xFF000000 | player.name.hashCode() & 0x7F7F7F);
            rect(x + 1, y + 4, 2, 1, 0xFFFFFFFF);
            rect(x + 5, y + 4, 2, 1, 0xFFFFFFFF);
        }

        void bounds(float x, float y, float width, float height) {
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x + width);
            maxY = Math.max(maxY, y + height);
        }
    }

    static Roster.Player player(String name, Team team) {
        Roster.Player player = new Roster.Player(UUID.nameUUIDFromBytes(name.getBytes()), name, team);
        player.online = true;
        player.ping = 40;
        return player;
    }

    static TabView view(int teams, int size, boolean withStats, String phase, int seconds) {
        String[] names = {"BlueFox", "LapisKnight42", "ExamplePlayer", "GreenPixel", "RedPanda", "SampleRunner", "YellowDuck123", "SunnyBuilder", "AquaCat", "Wave22", "SnowOwl7", "Cloud_Walker_9", "PinkRocket99", "Rosie8", "StoneAge", "GrayGolem", "SixteenCharsName"};
        int[] levels = {39, 6, 309, 611, 92, 53, 26, 31, 10, 11, 1, 22, 17, 24, 47, 435, 1234};
        double[] ratios = {0.2, 0.4, 0.8, 2.1, 0.7, 0.2, 0.1, 0.4, 0.4, 0.2, 1.0, 0.3, 2.0, 0.2, 0.3, 1.2, 12.4};
        Team own = Team.GREEN;
        List<TabView.Panel> panels = new ArrayList<>();
        Map<Team, Sidebar.TeamState> states = new EnumMap<>(Team.class);
        int n = 0;
        for (Team team : List.of(Team.values()).subList(0, teams)) {
            boolean late = phase.startsWith("Sudden");
            Sidebar.TeamState state = new Sidebar.TeamState(!late, late && team != Team.RED ? 1 : 0, team == own);
            List<TabView.Row> rows = new ArrayList<>();
            for (int i = 0; i < size; i++, n++) {
                int k = n % names.length;
                Roster.Player player = player(names[k], team);
                if (late && i > 0) player.finalKilled = true;
                if (n == 5) player.online = false;
                if (n == 7) player.ping = 700;
                Stats stats = withStats ? new Stats(levels[k], ratios[k]) : null;
                rows.add(new TabView.Row(player, stats, player.online && !player.finalKilled ? new int[] {20, 13, 6, 24, 0}[n % 5] : null, n == size * 1, withStats && team != own && ratios[k] >= 1.2));
            }
            panels.add(new TabView.Panel(team, state, rows));
        }
        return new TabView(Span.lines("\u00a7fYou are playing on \u00a7e\u00a7lMC.HYPIXEL.NET"),
                Span.lines("\u00a7fKills: \u00a7b0 \u00a78| \u00a7fFinal Kills: \u00a7b0 \u00a78| \u00a7fBeds Broken: \u00a7b0\n\u00a7aRanks, Boosters & MORE! \u00a7c\u00a7lSTORE.HYPIXEL.NET"),
                "NEXT PHASE", Phase.upcoming(phase, seconds, 4), panels);
    }

    static void render(String file, TabView view, Selection selection) throws Exception {
        BufferedImage image = new BufferedImage(SCREEN_W * ZOOM, SCREEN_H * ZOOM, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(0x7AA8E8), 0, image.getHeight(), new Color(0x4E8A3A)));
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.setComposite(AlphaComposite.SrcOver);
        Image painter = new Image(g);
        TabRenderer renderer = new TabRenderer(painter, view, selection);
        float scale = Math.min(1, Math.min((SCREEN_W - 16) / renderer.width, (SCREEN_H - 16) / renderer.height));
        painter.scale = scale * ZOOM;
        painter.left = (SCREEN_W - renderer.width * scale) / 2 * ZOOM;
        painter.top = 8 * ZOOM;
        renderer.draw();
        if (painter.minX < 0 || painter.minY < 0 || painter.maxX > renderer.width + 0.01f || painter.maxY > renderer.height + 0.01f) {
            throw new AssertionError(file + " ragt ueber den Rand");
        }
        int x = (int) painter.left - 16, w = Math.min(image.getWidth() - x, (int) (renderer.width * painter.scale) + 32);
        int h = Math.min(image.getHeight(), (int) (renderer.height * painter.scale) + 32);
        ImageIO.write(image.getSubimage(x, 0, w, h), "png", new File(file));
        System.out.println(file + ": " + renderer.width + " x " + renderer.height + ", Skalierung " + scale);
    }

    public static void main(String[] args) throws Exception {
        try (ZipFile jar = new ZipFile(args[0])) {
            ascii = ImageIO.read(jar.getInputStream(jar.getEntry("assets/minecraft/textures/font/ascii.png")));
        }
        render(args[1] + "/doubles.png", view(8, 2, true, "Diamond II", 345), Selection.NONE);
        TabView doubles = view(8, 2, true, "Diamond II", 345);
        UUID hovered = player("YellowDuck123", Team.YELLOW).id;
        render(args[1] + "/auswahl.png", doubles, new Selection(hovered, null));
        render(args[1] + "/suche.png", doubles, new Selection(hovered, java.util.Set.of(hovered)));
        render(args[1] + "/solo.png", view(8, 1, true, "Emerald II", 200), Selection.NONE);
        render(args[1] + "/viererteams.png", view(4, 4, true, "Sudden Death", 25), Selection.NONE);
        render(args[1] + "/4v4-ohne-key.png", view(2, 4, false, "Bed gone", 500), Selection.NONE);
    }
}
