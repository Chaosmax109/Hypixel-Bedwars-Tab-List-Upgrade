package de.bedwarstab;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import net.labymod.api.client.gui.screen.key.InputType;
import net.labymod.api.client.gui.screen.key.Key;
import net.labymod.api.client.gui.screen.key.KeyHandler;
import net.labymod.api.client.gui.screen.widget.widgets.input.TextFieldWidget;
import net.labymod.api.configuration.settings.Setting;
import net.labymod.api.configuration.settings.accessor.SettingAccessor;
import net.labymod.api.configuration.settings.annotation.SettingElement;
import net.labymod.api.configuration.settings.widget.WidgetFactory;

/**
 * Textfeld fuer Geheimnisse. Der Inhalt ist immer maskiert und laesst sich weder aufdecken noch kopieren.
 * Labys eigenes sensitive = true reicht dafuer nicht, es verbirgt nur im Streamer-Modus und hat einen Knopf zum Aufdecken.
 */
@SuppressWarnings("unchecked") // stammt aus Labys Widget-Klassen
public class SecretField extends TextFieldWidget {
    @SettingElement
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface SecretSetting {
        int maxLength() default 64;
    }

    public static class Factory implements WidgetFactory<SecretSetting, TextFieldWidget> {
        @Override public Class<?>[] types() { return new Class<?>[] {String.class}; }
        @Override public Class<SecretSetting> annotationType() { return SecretSetting.class; }

        @Override public TextFieldWidget[] create(Setting setting, SecretSetting annotation, SettingAccessor accessor) {
            // Nur anonyme Unterklassen uebernehmen bei Laby das Aussehen des normalen Textfelds
            TextFieldWidget field = new TextFieldWidget() {
                @Override public String getMarkedText() { return ""; }

                @Override public boolean keyPressed(Key key, InputType type) {
                    return KeyHandler.isCopy(key) || KeyHandler.isCut(key) || super.keyPressed(key, type);
                }
            };
            field.password(true);
            field.maximalLength(annotation.maxLength());
            String saved = accessor.get();
            field.setText(saved == null ? "" : saved);
            field.updateListener(accessor::set);
            // Zuruecksetzen in den Einstellungen leert auch das Feld
            accessor.property().addChangeListener((property, before, now) -> {
                String text = now == null ? "" : now.toString();
                if (!text.equals(field.getText())) field.setText(text);
            });
            return new TextFieldWidget[] {field};
        }
    }
}
