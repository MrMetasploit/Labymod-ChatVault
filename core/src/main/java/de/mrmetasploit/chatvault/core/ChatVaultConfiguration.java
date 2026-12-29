package de.mrmetasploit.chatvault.core;

import de.mrmetasploit.chatvault.core.gui.ChatLogActivity;
import net.labymod.api.addon.AddonConfig;
import net.labymod.api.client.gui.screen.activity.Activity;
import net.labymod.api.client.gui.screen.widget.widgets.activity.settings.ActivitySettingWidget.ActivitySetting;
import net.labymod.api.client.gui.screen.widget.widgets.input.SwitchWidget.SwitchSetting;
import net.labymod.api.configuration.loader.annotation.ConfigName;
import net.labymod.api.configuration.loader.property.ConfigProperty;
import net.labymod.api.util.MethodOrder;

@ConfigName("settings")
public class ChatVaultConfiguration extends AddonConfig {

  @SwitchSetting
  private final ConfigProperty<Boolean> enabled = new ConfigProperty<>(true);

  @SwitchSetting
  private final ConfigProperty<Boolean> saveChat = new ConfigProperty<>(false);

  @SwitchSetting
  private final ConfigProperty<Boolean> saveColors = new ConfigProperty<>(false);

  @ActivitySetting
  @MethodOrder(after = "saveColors")
  public Activity chatLog() {
    return new ChatLogActivity();
  }

  @Override
  public ConfigProperty<Boolean> enabled() {
    return this.enabled;
  }

  public ConfigProperty<Boolean> saveChat() {
    return this.saveChat;
  }

  public ConfigProperty<Boolean> saveColors() {
    return this.saveColors;
  }
}
