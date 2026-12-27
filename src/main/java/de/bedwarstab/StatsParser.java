package de.bedwarstab;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Liest die Antwort von api.hypixel.net/v2/player. */
final class StatsParser {
    private StatsParser() { }

    /** null, wenn Hypixel den Spieler nicht kennt. */
    static Stats parse(String json) {
        JsonObject player = object(JsonParser.parseString(json).getAsJsonObject(), "player");
        if (player == null) return null;
        JsonObject all = object(player, "stats"), bedwars = all == null ? null : object(all, "Bedwars");
        return Stats.of(number(object(player, "achievements"), "bedwars_level"),
                number(bedwars, "final_kills_bedwars"), number(bedwars, "final_deaths_bedwars"));
    }

    private static JsonObject object(JsonObject parent, String key) {
        JsonElement value = parent.get(key);
        return value != null && value.isJsonObject() ? value.getAsJsonObject() : null;
    }

    private static int number(JsonObject parent, String key) {
        JsonElement value = parent == null ? null : parent.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsInt() : 0;
    }
}
