package de.bedwarstab;

import java.util.Set;
import java.util.UUID;

/** Zustand des Auswahlmodus. hovered ist null ohne Zeile unter der Maus, matches ist null ohne Suchtext. */
public record Selection(UUID hovered, Set<UUID> matches) {
    static final Selection NONE = new Selection(null, null);

    boolean hides(UUID id) { return matches != null && !matches.contains(id); }
}
