package de.bedwarstab;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Berechnet das Layout und zeichnet die Tabliste. Kennt weder Minecraft noch Laby. */
public final class TabRenderer {
    static final int ROW = 11, BACKGROUND = 0xC80A0E16;
    private static final int LINE = 10, TITLE = 13, PAD = 9, GAP = 6, CUT = 5, FACE = 8;
    private static final int PANEL_MIN = 158, COLUMNS = 2, PING_WIDTH = 10;
    private static final int FRAME = 0x55FFFF, MUTED = 0xAAAAAA;
    private final Painter p;
    private final TabView view;
    private final Selection selection;
    private final Map<UUID, float[]> positions = new HashMap<>();
    private final int rows;
    private final float panelWidth, panelHeight, healthWidth;
    public final float width, height;

    TabRenderer(Painter painter, TabView view, Selection selection) {
        this.p = painter;
        this.selection = selection;
        this.view = view;
        int most = 1;
        float widest = PANEL_MIN;
        float health = 0;
        for (TabView.Panel panel : view.panels()) {
            for (TabView.Row row : panel.rows()) if (row.health() != null) health = Math.max(health, p.width(health(row)) + 4);
        }
        healthWidth = health;
        for (TabView.Panel panel : view.panels()) {
            most = Math.max(most, panel.rows().size());
            for (TabView.Row row : panel.rows()) widest = Math.max(widest, rowWidth(panel.team(), row));
        }
        rows = most;
        panelWidth = widest;
        panelHeight = TITLE + rows * ROW + 4;
        int lines = (view.panels().size() + COLUMNS - 1) / COLUMNS;
        float content = COLUMNS * panelWidth + GAP;
        for (List<Span> line : view.header()) content = Math.max(content, width(line));
        for (List<Span> line : view.footer()) content = Math.max(content, width(line));
        content = Math.max(content, followingWidth());
        width = content + 2 * PAD;
        height = 2 * PAD + textHeight(view.header()) + phaseHeight() + lines * (panelHeight + GAP) - GAP + textHeight(view.footer());
    }

    /** Linke obere Ecke jeder Spielerzeile, bekannt nach draw(). */
    Map<UUID, float[]> positions() { return positions; }
    float rowWidth() { return panelWidth - 4; }

    void draw() {
        chamfered(0, 0, width, height, BACKGROUND);
        frame(0, 0, width, height, FRAME, 26);
        float y = PAD;
        y = text(view.header(), y);
        y = phases(y);
        float left = (width - COLUMNS * panelWidth - GAP) / 2;
        for (int i = 0; i < view.panels().size(); i++) {
            boolean alone = i % COLUMNS == 0 && i == view.panels().size() - 1;
            float x = alone ? (width - panelWidth) / 2 : left + i % COLUMNS * (panelWidth + GAP);
            panel(view.panels().get(i), x, y + i / COLUMNS * (panelHeight + GAP));
        }
        y = height - PAD - textHeight(view.footer()) + (view.footer().isEmpty() ? 0 : GAP);
        text(view.footer(), y);
    }

    private static float textHeight(List<List<Span>> lines) { return lines.isEmpty() ? 0 : lines.size() * LINE + GAP - 1; }

    private float phaseHeight() { return view.phases().isEmpty() ? 0 : (view.phases().size() > 1 ? 2 : 1) * LINE + 5 + GAP; }

    private float width(List<Span> spans) {
        float sum = 0;
        for (Span span : spans) sum += p.width(span.text());
        return sum;
    }

    private float spans(List<Span> spans, float x, float y) {
        for (Span span : spans) {
            p.text(span.text(), x, y, 0xFF000000 | span.rgb());
            x += p.width(span.text());
        }
        return x;
    }

    private float text(List<List<Span>> lines, float y) {
        float at = y;
        for (List<Span> line : lines) {
            spans(line, (width - width(line)) / 2, at);
            at += LINE;
        }
        return y + textHeight(lines);
    }

    // --- Phasen ---

    private String following(int i) {
        Phase.Upcoming phase = view.phases().get(i);
        return phase.label() + " ";
    }

    private float followingWidth() {
        float sum = 0;
        for (int i = 1; i < view.phases().size(); i++) {
            sum += p.width(following(i) + Phase.time(view.phases().get(i).seconds())) + (i > 1 ? p.width("  >  ") : 0);
        }
        return sum;
    }

    private float phases(float y) {
        if (view.phases().isEmpty()) return y;
        Phase.Upcoming next = view.phases().get(0);
        boolean soon = next.seconds() <= 30;
        spansCentered(List.of(new Span(view.phaseTitle() + "  ", MUTED), new Span(next.label().toUpperCase(Locale.ROOT) + "  ", next.rgb()),
                new Span(Phase.time(next.seconds()), soon ? 0xFF5555 : 0xFFFFFF)), y);
        float barWidth = 150, barX = (width - barWidth) / 2, barY = y + LINE;
        p.rect(barX, barY, barWidth, 2, 0x40FFFFFF);
        if (next.progress() > 0) p.rect(barX, barY, barWidth * next.progress(), 2, 0xFF000000 | next.rgb());
        if (view.phases().size() > 1) {
            float x = (width - followingWidth()) / 2, lineY = barY + 5;
            for (int i = 1; i < view.phases().size(); i++) {
                Phase.Upcoming phase = view.phases().get(i);
                if (i > 1) x = spans(List.of(new Span("  >  ", 0x555555)), x, lineY);
                x = spans(List.of(new Span(following(i), phase.rgb()), new Span(Phase.time(phase.seconds()), MUTED)), x, lineY);
            }
        }
        return y + phaseHeight();
    }

    private void spansCentered(List<Span> spans, float y) { spans(spans, (width - width(spans)) / 2, y); }

    // --- Teams ---

    private void panel(TabView.Panel panel, float x, float y) {
        Team team = panel.team();
        boolean out = panel.state().eliminated();
        chamfered(x, y, panelWidth, panelHeight, 0x70000000);
        frame(x, y, panelWidth, panelHeight, out ? 0x555555 : team.rgb, 14);
        String title = "[" + team.letter + "] " + team.name() + " TEAM";
        p.text(title, x + (panelWidth - p.width(title)) / 2, y + 3, 0xFF000000 | (out ? 0x777777 : team.rgb));
        String state = panel.state().bed() ? "\u2714" : out ? "\u2718" : String.valueOf(panel.state().alive());
        p.text(state, x + panelWidth - 6 - p.width(state), y + 3, panel.state().bed() ? 0xFF55FF55 : out ? 0xFFFF5555 : 0xFFFFAA00);
        p.rect(x + 1, y + TITLE - 1, panelWidth - 2, 1, 0xFF000000 | mix(out ? 0x555555 : team.rgb, 0.55f));
        for (int i = 0; i < panel.rows().size(); i++) row(team, panel.rows().get(i), x, y + TITLE + 1 + i * ROW, out);
    }

    private static String name(TabView.Row row) { return row.player().name; }

    private float rowWidth(Team team, TabView.Row row) {
        float sum = 4 + FACE + 3 + p.width("[" + team.letter + "] " + name(row)) + 12 + healthWidth + PING_WIDTH + 5;
        if (row.threat()) sum += p.width("\u26a0 ");
        if (row.stats() != null) sum += p.width(level(row.stats()) + " ") + p.width("FKDR " + row.stats().fkdrText()) + 4;
        return sum;
    }

    private static String health(TabView.Row row) { return row.health() + "\u2764"; }
    static int healthColor(int health) { return health > 14 ? 0x55FF55 : health > 7 ? 0xFFFF55 : 0xFF5555; }
    private static String level(Stats stats) { return "[" + stats.level() + "\u272b]"; }

    private void row(Team team, TabView.Row row, float x, float y, boolean teamOut) {
        boolean out = teamOut || row.out(), dim = out || !row.player().online;
        int alpha = selection.hides(row.player().id) ? 0x38000000 : dim ? 0x80000000 : 0xFF000000;
        positions.put(row.player().id, new float[] {x + 2, y});
        if (row.self()) p.rect(x + 2, y, panelWidth - 4, ROW - 1, 0x50AAAA00);
        else if (row.threat() && !out) p.rect(x + 2, y, panelWidth - 4, ROW - 1, 0x60C03040);
        if (row.player().id.equals(selection.hovered())) p.rect(x + 2, y, panelWidth - 4, ROW - 1, 0x50FFFFFF);
        float textY = y + 1.5f, at = x + 4;
        p.face(row.player(), at, y + 1, FACE, alpha | 0xFFFFFF);
        at += FACE + 3;
        if (row.threat() && !out) at = span("\u26a0 ", at, textY, alpha | 0xFF5555);
        at = span("[" + team.letter + "] ", at, textY, alpha | team.rgb);
        if (row.stats() != null) {
            String level = level(row.stats());
            if (row.stats().level() < 1000) at = span(level, at, textY, alpha | row.stats().levelColor(0));
            else for (int i = 0; i < level.length(); i++) at = span(level.substring(i, i + 1), at, textY, alpha | row.stats().levelColor(i));
            at = span(" ", at, textY, 0);
        }
        float nameX = at;
        at = span(name(row), at, textY, alpha | (dim ? 0x999999 : team.rgb));
        if (out) p.rect(nameX - 1, textY + 3.5f, at - nameX + 1, 1, 0xC0FF5555);
        float right = x + panelWidth - 5 - PING_WIDTH;
        ping(row.player(), right, y + 1.5f, alpha);
        if (row.health() != null) p.text(health(row), right - 4 - p.width(health(row)), textY, alpha | healthColor(row.health()));
        right -= healthWidth;
        if (row.stats() == null) return;
        String fkdr = row.stats().fkdrText();
        right -= 4 + p.width(fkdr);
        p.text(fkdr, right, textY, alpha | row.stats().fkdrColor());
        p.text("FKDR ", right - p.width("FKDR "), textY, alpha | 0x888888);
    }

    private float span(String text, float x, float y, int argb) {
        if (!text.isBlank()) p.text(text, x, y, argb);
        return x + p.width(text);
    }

    private void ping(Roster.Player player, float x, float y, int alpha) {
        int ping = player.ping;
        int bars = !player.online || ping < 0 ? 0 : ping < 150 ? 5 : ping < 300 ? 4 : ping < 600 ? 3 : ping < 1000 ? 2 : 1;
        int color = bars >= 4 ? 0x55FF55 : bars == 3 ? 0xFFFF55 : 0xFF5555;
        for (int i = 0; i < 5; i++) {
            float height = 3 + i;
            p.rect(x + i * 2, y + 7 - height, 1, height, i < bars ? alpha | color : 0x50FFFFFF);
        }
    }

    // --- Rahmen ---

    /** Flaeche mit abgeschraegten Ecken. */
    private void chamfered(float x, float y, float width, float height, int argb) {
        for (int i = 0; i < CUT; i++) {
            p.rect(x + CUT - i, y + i, width - 2 * (CUT - i), 1, argb);
            p.rect(x + CUT - i, y + height - 1 - i, width - 2 * (CUT - i), 1, argb);
        }
        p.rect(x, y + CUT, width, height - 2 * CUT, argb);
    }

    /** Duenner Rahmen mit kraeftigen Ecken. */
    private void frame(float x, float y, float width, float height, int rgb, int corner) {
        int thin = 0xFF000000 | mix(rgb, 0.45f), strong = 0xFF000000 | rgb;
        float right = x + width, bottom = y + height;
        p.rect(x + CUT, y, width - 2 * CUT, 1, thin);
        p.rect(x + CUT, bottom - 1, width - 2 * CUT, 1, thin);
        p.rect(x, y + CUT, 1, height - 2 * CUT, thin);
        p.rect(right - 1, y + CUT, 1, height - 2 * CUT, thin);
        float side = Math.min(corner * 0.6f, (height - 2 * CUT) / 2);
        for (int i = 0; i < CUT; i++) {
            float dx = CUT - 1 - i;
            p.rect(x + dx, y + i, 2, 1, strong);
            p.rect(right - dx - 2, y + i, 2, 1, strong);
            p.rect(x + dx, bottom - 1 - i, 2, 1, strong);
            p.rect(right - dx - 2, bottom - 1 - i, 2, 1, strong);
        }
        p.rect(x + CUT, y, corner, 1, strong);
        p.rect(right - CUT - corner, y, corner, 1, strong);
        p.rect(x + CUT, bottom - 1, corner, 1, strong);
        p.rect(right - CUT - corner, bottom - 1, corner, 1, strong);
        p.rect(x, y + CUT, 1, side, strong);
        p.rect(right - 1, y + CUT, 1, side, strong);
        p.rect(x, bottom - CUT - side, 1, side, strong);
        p.rect(right - 1, bottom - CUT - side, 1, side, strong);
    }

    private static int mix(int rgb, float factor) {
        return (int) ((rgb >> 16 & 255) * factor) << 16 | (int) ((rgb >> 8 & 255) * factor) << 8 | (int) ((rgb & 255) * factor);
    }
}
