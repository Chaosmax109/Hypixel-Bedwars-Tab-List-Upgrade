package de.bedwarstab;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Verbindet die Bedwars-Liste mit dem Auswahlmodus von Labys Tabliste. Laby sucht die Zeile unter der Maus in einer
 * Tabelle mit Positionen, die sonst seine eigene Liste fuellt. Das ist keine oeffentliche API, daher Reflection.
 */
class LabySelection {
    /** Zeilen ohne Gegenstueck in der Bedwars-Liste liegen ausserhalb des Bildschirms. */
    private static final float AWAY = -100000;

    private final Object overlay, view, rows, hitMap, strip;
    private final Method isListOpen, isInteractive, isSessionView, filter, hoveredKey;
    private final Method invalidate, update, size, get, user, key;
    private final Method begin, setRow, setListBounds, prepare, height, setRect, place;
    private final Field userId;

    LabySelection(Object overlay) throws ReflectiveOperationException {
        this(overlay.getClass(), overlay, field(overlay.getClass(), "model").get(overlay), field(overlay.getClass(), "strip").get(overlay));
    }

    LabySelection(Class<?> list, Object overlay, Object model, Object strip) throws ReflectiveOperationException {
        this.overlay = overlay;
        this.strip = strip;
        view = field(model.getClass(), "view").get(model);
        rows = field(model.getClass(), "rows").get(model);
        hitMap = field(model.getClass(), "hitMap").get(model);
        isListOpen = method(list, "isListOpen");
        isInteractive = method(list, "isInteractive");
        Class<?> viewType = field(model.getClass(), "view").getType();
        isSessionView = method(viewType, "isSessionView");
        filter = method(viewType, "filter");
        hoveredKey = method(viewType, "hoveredKey");
        Class<?> rowsType = field(model.getClass(), "rows").getType();
        invalidate = method(rowsType, "invalidate");
        update = method(rowsType, "update");
        size = method(rowsType, "size");
        get = method(rowsType, "get", int.class);
        user = method(get.getReturnType(), "user");
        key = method(get.getReturnType(), "key");
        userId = field(user.getReturnType(), "uniqueId");
        Class<?> hitType = field(model.getClass(), "hitMap").getType();
        begin = method(hitType, "begin", float.class, float.class, float.class, int.class, int.class, int.class);
        setRow = method(hitType, "setRow", int.class, float.class, float.class);
        setListBounds = method(hitType, "setListBounds", float.class, float.class, float.class, float.class);
        Class<?> stripType = field(list, "strip").getType();
        prepare = method(stripType, "prepare", float.class, boolean.class);
        height = method(stripType, "height");
        setRect = method(stripType, "setRect", float.class, float.class, float.class, float.class);
        place = method(stripType, "place", float.class, float.class, float.class);
    }

    static Field field(Class<?> type, String name) throws ReflectiveOperationException {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    static Method method(Class<?> type, String name, Class<?>... parameters) throws ReflectiveOperationException {
        Method method = type.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    boolean isListOpen() throws ReflectiveOperationException { return (boolean) isListOpen.invoke(overlay); }
    boolean isActive() throws ReflectiveOperationException { return (boolean) isInteractive.invoke(overlay); }
    boolean isSessionView() throws ReflectiveOperationException { return (boolean) isSessionView.invoke(view); }

    /** Laesst Laby seine Zeilen neu zusammenstellen, damit Suche und neue Spieler beruecksichtigt sind. */
    Selection read() throws ReflectiveOperationException {
        invalidate.invoke(rows);
        update.invoke(rows);
        String text = (String) filter.invoke(view);
        Set<UUID> matches = text == null || text.isBlank() ? null : new HashSet<>();
        Object hoveredRow = hoveredKey.invoke(view);
        UUID hovered = null;
        int count = (int) size.invoke(rows);
        for (int i = 0; i < count; i++) {
            Object row = get.invoke(rows, i);
            UUID id = idOf(row);
            if (id == null) continue;
            if (matches != null) matches.add(id);
            if (hoveredRow != null && hoveredRow.equals(key.invoke(row))) hovered = id;
        }
        return new Selection(hovered, matches);
    }

    UUID idOf(Object row) throws ReflectiveOperationException {
        Object entry = user.invoke(row);
        return entry == null ? null : (UUID) userId.get(entry); // Teamzeilen haben keinen Spieler
    }

    /** positions enthaelt die linke obere Ecke jeder Zeile, relativ zu left und top und noch unskaliert. */
    void write(float left, float top, float scale, float width, float listHeight, float rowWidth, int rowHeight, Map<UUID, float[]> positions)
            throws ReflectiveOperationException {
        int count = (int) size.invoke(rows);
        begin.invoke(hitMap, left, top, scale, count, (int) rowWidth, rowHeight);
        for (int i = 0; i < count; i++) {
            UUID id = idOf(get.invoke(rows, i));
            float[] position = id == null ? null : positions.get(id);
            setRow.invoke(hitMap, i, position == null ? AWAY : position[0], position == null ? AWAY : position[1]);
        }
        setListBounds.invoke(hitMap, 0f, 0f, width, listHeight);
    }

    /** Hoehe der Leiste mit Suche und Reitern. */
    float prepareStrip(float width) throws ReflectiveOperationException {
        prepare.invoke(strip, width, true);
        return (float) height.invoke(strip);
    }

    void placeStrip(float left, float top, float right, float bottom) throws ReflectiveOperationException {
        setRect.invoke(strip, left, top, right, bottom);
        place.invoke(strip, 1f, 0f, 0f);
    }
}
