package de.mrmetasploit.chatvault.core.gui;

import de.mrmetasploit.chatvault.core.ChatVaultAddon;
import de.mrmetasploit.chatvault.core.log.ChatLog;
import java.io.IOException;
import java.util.List;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.serializer.legacy.LegacyComponentSerializer;
import net.labymod.api.client.gui.icon.catalog.IconsScreenshot;
import net.labymod.api.client.gui.screen.Parent;
import net.labymod.api.client.gui.screen.activity.Activity;
import net.labymod.api.client.gui.screen.activity.AutoActivity;
import net.labymod.api.client.gui.screen.activity.Link;
import net.labymod.api.client.gui.screen.widget.action.ListSession;
import net.labymod.api.client.gui.screen.widget.widgets.ComponentWidget;
import net.labymod.api.client.gui.screen.widget.widgets.EmptyState;
import net.labymod.api.client.gui.screen.widget.widgets.input.ButtonWidget;
import net.labymod.api.client.gui.screen.widget.widgets.input.TextFieldWidget;
import net.labymod.api.client.gui.screen.widget.widgets.input.dropdown.DropdownWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.FlexibleContentWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.ScrollWidget;
import net.labymod.api.client.gui.screen.widget.widgets.layout.grid.LazyGridWidget;
import net.labymod.api.client.gui.tooltip.Tooltip;
import net.labymod.api.util.I18n;
import org.jetbrains.annotations.Nullable;

@AutoActivity
@Link("chat-log.lss")
public class ChatLogActivity extends Activity {

  private static final int MAX_LINES = 20_000;

  private final ChatVaultAddon addon = ChatVaultAddon.get();
  private final ListSession<ComponentWidget> session = new ListSession<>();

  private List<String> servers = List.of();
  private List<String> days = List.of();
  private List<String> lines = List.of();
  private String server;
  private String day;
  private String query = "";
  private EmptyState emptyState;
  private volatile int searchId;

  private LazyGridWidget<ComponentWidget> lineList;
  private ScrollWidget scroll;

  public ChatLogActivity() {
    try {
      this.servers = this.addon.chatLog().servers();
    } catch (IOException exception) {
      this.addon.logger().error("Failed to list servers", exception);
    }

    if (this.servers.isEmpty()) {
      this.emptyState = EmptyState.empty(Component.translatable("chatvault.gui.empty"))
          .description(Component.translatable("chatvault.gui.emptyDescription"))
          .build();
      return;
    }

    String current = this.addon.currentServer();
    String folder = current == null ? null : ChatLog.folderName(current);
    this.selectServer(this.servers.contains(folder) ? folder : this.servers.get(0));
  }

  @Override
  public void initialize(Parent parent) {
    super.initialize(parent);

    FlexibleContentWidget header = new FlexibleContentWidget();
    header.addId("header");
    if (this.server != null) {
      header.addContent(this.createServerDropdown());
      header.addContent(this.createDayDropdown());
    }
    header.addFlexibleContent(this.createSearchField());
    header.addContent(this.createFolderButton());

    this.lineList = new LazyGridWidget<>(this.session, this.lines.size(), this::createLine);
    this.lineList.addId("lines");
    this.scroll = new ScrollWidget(this.lineList);
    this.scroll.emptyState(() -> this.emptyState);

    FlexibleContentWidget container = new FlexibleContentWidget();
    container.addId("container");
    container.addContent(header);
    container.addFlexibleContent(this.scroll);
    this.document().addChild(container);
  }

  @Override
  public void onCloseScreen() {
    super.onCloseScreen();
    this.searchId++;
  }

  private DropdownWidget<String> createServerDropdown() {
    DropdownWidget<String> dropdown = new DropdownWidget<>();
    dropdown.addId("server");
    this.servers.forEach(dropdown::add);
    dropdown.setSelected(this.server);
    dropdown.setChangeListener(server -> {
      this.selectServer(server);
      this.reload();
    });
    return dropdown;
  }

  private DropdownWidget<String> createDayDropdown() {
    String allDays = I18n.translate("chatvault.gui.allDays");
    DropdownWidget<String> dropdown = new DropdownWidget<>();
    dropdown.addId("day");
    dropdown.add(allDays);
    this.days.forEach(dropdown::add);
    dropdown.setSelected(this.day == null ? allDays : this.day);
    dropdown.setChangeListener(entry -> {
      this.day = entry.equals(allDays) ? null : entry;
      this.search();
    });
    return dropdown;
  }

  private TextFieldWidget createSearchField() {
    TextFieldWidget searchField = new TextFieldWidget();
    searchField.addId("search");
    searchField.placeholder(Component.translatable("chatvault.gui.search"));
    searchField.setText(this.query);
    searchField.updateListener(text -> {
      this.query = text;
      this.search();
    });
    return searchField;
  }

  private ButtonWidget createFolderButton() {
    ButtonWidget button = ButtonWidget.icon(IconsScreenshot.OPEN_FOLDER, this::openFolder);
    button.addId("folder");
    button.tooltip(Tooltip.text(Component.translatable("chatvault.gui.openFolder")));
    return button;
  }

  private void openFolder() {
    String server = this.server;
    this.addon.searchExecutor().execute(() -> {
      try {
        String folder = this.addon.chatLog().folder(server).toString();
        this.labyAPI.minecraft().chatExecutor().openFile(folder);
      } catch (IOException exception) {
        this.addon.logger().error("Failed to open chat log folder", exception);
      }
    });
  }

  /**
   * Turns the legacy color codes from the text files back into a component.
   */
  private ComponentWidget createLine(int index) {
    ComponentWidget line = ComponentWidget.component(
        LegacyComponentSerializer.legacySection().deserialize(this.lines.get(index)));
    line.addId("line");
    return line;
  }

  private void selectServer(String server) {
    this.server = server;
    try {
      this.days = this.addon.chatLog().days(server);
    } catch (IOException exception) {
      this.days = List.of();
      this.addon.logger().error("Failed to list days of " + server, exception);
    }

    this.day = this.days.isEmpty() ? null : this.days.get(0);
    this.search();
  }

  private void search() {
    if (this.server == null) {
      return;
    }

    int id = ++this.searchId;
    String server = this.server;
    String day = this.day;
    String query = this.query.trim();
    this.addon.searchExecutor().execute(() -> {
      if (id != this.searchId) {
        return;
      }

      List<String> result = null;
      try {
        result = this.addon.chatLog().search(server, day, query, MAX_LINES);
      } catch (IOException exception) {
        this.addon.logger().error("Failed to search chat of " + server, exception);
      }

      List<String> lines = result;
      this.labyAPI.minecraft().executeOnRenderThread(() -> {
        if (id == this.searchId) {
          this.showLines(lines);
        }
      });
    });
  }

  private void showLines(@Nullable List<String> lines) {
    this.lines = lines == null ? List.of() : lines;
    this.emptyState = lines == null
        ? EmptyState.error(Component.translatable("chatvault.gui.error")).build()
        : EmptyState.noResults(Component.translatable("chatvault.gui.noResults")).build();

    if (this.lineList == null) {
      return;
    }

    this.lineList.totalEntries(this.lines.size());
    this.lineList.reInitialize();
    this.scroll.refreshEmptyState();
    this.session.setScrollPositionY(Float.MAX_VALUE);
  }
}
