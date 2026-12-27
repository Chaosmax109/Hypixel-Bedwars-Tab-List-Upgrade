package de.bedwarstab;

import java.lang.annotation.Annotation;
import java.util.HashMap;
import net.labymod.api.client.gui.screen.key.InputType;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.configuration.settings.annotation.SettingElement;
import net.labymod.core.configuration.settings.widget.DefaultWidgetRegistry;

/** Prueft, dass Laby fuer den API-Key das verborgene Feld findet und nicht auf ein lesbares ausweicht. */
public class SecretFieldTest {
    public static void main(String[] args) throws Exception {
        Object registry = HitMapTest.create(DefaultWidgetRegistry.class);
        LabySelection.field(DefaultWidgetRegistry.class, "registry").set(registry, new HashMap<>());
        ((DefaultWidgetRegistry) registry).register(SecretField.class);
        int settings = 0;
        for (Annotation annotation : BedwarsTabConfig.class.getDeclaredField("apiKey").getAnnotations()) {
            if (!annotation.annotationType().isAnnotationPresent(SettingElement.class)) continue;
            settings++;
            check(((DefaultWidgetRegistry) registry).getWidgetTypeByAnnotation(annotation) == SecretField.class, "falsches Feld fuer den Key");
            SecretField.Factory factory = SecretField.Factory.class.getConstructor().newInstance();
            check(factory.annotationType() == annotation.annotationType() && factory.types()[0] == String.class, "Factory passt nicht");
        }
        check(settings == 1, "der Key braucht genau ein Feld");
        Class<?> field = Class.forName("de.bedwarstab.SecretField$Factory$1", false, SecretFieldTest.class.getClassLoader());
        check(field.isAnonymousClass(), "Feld verliert Labys Aussehen");
        field.getDeclaredMethod("getMarkedText");
        field.getDeclaredMethod("keyPressed", Key.class, InputType.class);
        System.out.println("API-Key-Feld ist verborgen eingebunden");
    }

    static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
