package de.bedwarstab;

import net.labymod.api.addon.AddonConfig;
import net.labymod.api.client.gui.screen.widget.widgets.input.SliderWidget.SliderSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.TextFieldWidget.TextFieldSetting;
import net.labymod.api.configuration.loader.annotation.ConfigName;
import net.labymod.api.configuration.loader.property.ConfigProperty;
import net.labymod.api.configuration.settings.annotation.SettingSection;

@ConfigName("settings")
public class BedwarsTabConfig extends AddonConfig {
    @SwitchSetting
    private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(true);

    @SettingSection("display")
    @SwitchSetting
    private final ConfigProperty<Boolean> showPhases = new ConfigProperty<>(true);

    @SwitchSetting
    private final ConfigProperty<Boolean> showTexts = new ConfigProperty<>(true);

    @SliderSetting(min = 50, max = 150, steps = 5)
    private final ConfigProperty<Integer> scale = new ConfigProperty<>(100);

    @SettingSection("stats")
    @SwitchSetting
    private final ConfigProperty<Boolean> showStats = new ConfigProperty<>(true);

    @TextFieldSetting(maxLength = 64, sensitive = true)
    private final ConfigProperty<String> apiKey = new ConfigProperty<>("");

    @SwitchSetting
    private final ConfigProperty<Boolean> warn = new ConfigProperty<>(true);

    @SliderSetting(min = 0.5f, max = 10, steps = 0.1f)
    private final ConfigProperty<Float> warnFkdr = new ConfigProperty<>(1.2f);

    @Override public ConfigProperty<Boolean> enabled() { return enabled; }
    ConfigProperty<Boolean> showPhases() { return showPhases; }
    ConfigProperty<Boolean> showTexts() { return showTexts; }
    ConfigProperty<Integer> scale() { return scale; }
    ConfigProperty<Boolean> showStats() { return showStats; }
    ConfigProperty<String> apiKey() { return apiKey; }
    ConfigProperty<Boolean> warn() { return warn; }
    ConfigProperty<Float> warnFkdr() { return warnFkdr; }
}
