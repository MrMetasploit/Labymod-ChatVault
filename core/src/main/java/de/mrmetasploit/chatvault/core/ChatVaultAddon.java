package de.mrmetasploit.chatvault.core;

import de.mrmetasploit.chatvault.core.listener.ChatListener;
import de.mrmetasploit.chatvault.core.log.ChatLog;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.labymod.api.Constants;
import net.labymod.api.addon.LabyAddon;
import net.labymod.api.client.network.server.ServerData;
import net.labymod.api.models.addon.annotation.AddonMain;
import org.jetbrains.annotations.Nullable;

@AddonMain
public class ChatVaultAddon extends LabyAddon<ChatVaultConfiguration> {

  private static ChatVaultAddon instance;

  // The launcher uses a separate game directory per instance, only labymod-neo is shared
  private final ChatLog chatLog = new ChatLog(
      Constants.Files.LABYMOD_DIRECTORY.resolve("chatvault"));
  // Single thread to keep messages in order, separate from searches as those can take seconds
  private final ExecutorService saveExecutor = createExecutor("ChatVault Save");
  private final ExecutorService searchExecutor = createExecutor("ChatVault Search");

  public ChatVaultAddon() {
    instance = this;
  }

  @Override
  protected void enable() {
    this.registerSettingCategory();
    this.registerListener(new ChatListener(this));
  }

  @Override
  protected Class<ChatVaultConfiguration> configurationClass() {
    return ChatVaultConfiguration.class;
  }

  public void save(String server, String message) {
    LocalDateTime time = LocalDateTime.now();
    this.saveExecutor.execute(() -> {
      try {
        this.chatLog.append(server, time, message);
      } catch (IOException exception) {
        this.logger().error("Failed to save chat message", exception);
      }
    });
  }

  public @Nullable String currentServer() {
    ServerData server = this.labyAPI().serverController().getCurrentServerData();
    if (server == null || this.labyAPI().minecraft().isSingleplayer()) {
      return null;
    }
    return server.address().toString();
  }

  public ChatLog chatLog() {
    return this.chatLog;
  }

  public ExecutorService searchExecutor() {
    return this.searchExecutor;
  }

  public static ChatVaultAddon get() {
    return instance;
  }

  private static ExecutorService createExecutor(String name) {
    return Executors.newSingleThreadExecutor(runnable -> {
      Thread thread = new Thread(runnable, name);
      thread.setDaemon(true);
      return thread;
    });
  }
}
