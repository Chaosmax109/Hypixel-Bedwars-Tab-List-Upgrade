package de.bedwarstab;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Prueft gegen die installierte Laby-Version, ob alle internen Teile noch da sind und Mausposition und Zeile zusammenpassen. */
public class HitMapTest {
    static final String PACKAGE = "net.labymod.core.client.gui.screen.activity.activities.ingame.playerlist.";

    static Object create(Class<?> type) throws Exception {
        var unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type);
    }

    static Class<?> type(String name) throws Exception { return Class.forName(PACKAGE + name, false, HitMapTest.class.getClassLoader()); }

    static void set(Object target, String name, Object value) throws Exception { LabySelection.field(target.getClass(), name).set(target, value); }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) throws Exception {
        Object model = create(type("PlayerListModel"));
        Constructor<?> newRows = type("PlayerListRows").getDeclaredConstructors()[0];
        newRows.setAccessible(true);
        Object rows = newRows.newInstance(null, null, null);
        Constructor<?> newMap = type("PlayerListHitMap").getDeclaredConstructors()[0];
        newMap.setAccessible(true);
        Object hitMap = newMap.newInstance(rows);
        set(model, "rows", rows);
        set(model, "hitMap", hitMap);
        set(model, "view", create(type("PlayerListView")));
        Map<Object, UUID> ids = new HashMap<>();
        LabySelection selection = new LabySelection(type("PlayerListOverlay"), null, model, null) {
            @Override UUID idOf(Object row) { return ids.get(row); } // echte Spieler gibt es nur im laufenden Spiel
        };

        List<Object> list = (List<Object>) LabySelection.field(rows.getClass(), "rows").get(rows);
        Map<UUID, float[]> positions = new HashMap<>();
        Map<UUID, Object> expected = new HashMap<>();
        for (int i = 0; i < 16; i++) {
            UUID id = new UUID(0x4000L, i);
            Object row = create(type("PlayerListRow"));
            ids.put(row, id);
            list.add(row);
            if (i == 15) continue; // nicht in der Bedwars-Liste
            positions.put(id, new float[] {10 + i % 2 * 220, 50 + i / 2 * TabRenderer.ROW});
            expected.put(id, row);
        }
        float left = 254, top = 8, scale = 0.8f;
        selection.write(left, top, scale, 452, 263, 200, TabRenderer.ROW, positions);
        Method rowAt = LabySelection.method(hitMap.getClass(), "rowAt", float.class, float.class);
        for (UUID id : positions.keySet()) {
            float[] at = positions.get(id);
            Object found = rowAt.invoke(hitMap, left + (at[0] + 100) * scale, top + (at[1] + 5) * scale);
            if (found != expected.get(id)) throw new AssertionError("falsche Zeile fuer " + id);
        }
        if (rowAt.invoke(hitMap, left + 1, top + 1) != null) throw new AssertionError("Treffer neben den Zeilen");
        Method onList = LabySelection.method(hitMap.getClass(), "isOnList", float.class, float.class);
        if (!(boolean) onList.invoke(hitMap, left + 451 * scale, top + 262 * scale) || (boolean) onList.invoke(hitMap, left + 453 * scale, top + 5)) {
            throw new AssertionError("Listengrenzen stimmen nicht");
        }
        System.out.println("Auswahl passt zur installierten Laby-Version (" + positions.size() + " Zeilen)");
    }
}
