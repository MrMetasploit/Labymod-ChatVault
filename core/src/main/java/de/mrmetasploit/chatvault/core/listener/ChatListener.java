package de.mrmetasploit.chatvault.core.listener;

import de.mrmetasploit.chatvault.core.ChatVaultAddon;
import de.mrmetasploit.chatvault.core.ChatVaultConfiguration;
import net.labymod.api.Laby;
import net.labymod.api.client.chat.ChatMessage;
import net.labymod.api.event.Subscribe;
import net.labymod.api.event.client.chat.ChatReceiveEvent;

public class ChatListener {

  private final ChatVaultAddon addon;

  public ChatListener(ChatVaultAddon addon) {
    this.addon = addon;
  }

  @Subscribe
  public void onChatReceive(ChatReceiveEvent event) {
    ChatVaultConfiguration configuration = this.addon.configuration();
    if (!configuration.enabled().get() || !configuration.saveChat().get()) {
      return;
    }

    String server = this.addon.currentServer();
    if (server == null) {
      return;
    }

    ChatMessage message = event.chatMessage();
    this.addon.save(server, configuration.saveColors().get()
        ? ColorCodeWriter.write(message.originalComponent())
        : Laby.references().textColorStripper().stripColorCodes(message.getOriginalPlainText()));
  }
}
