package de.mrmetasploit.chatvault.core.listener;

import java.util.ArrayDeque;
import java.util.Deque;
import net.labymod.api.Laby;
import net.labymod.api.client.component.Component;
import net.labymod.api.client.component.flattener.FlattenerListener;
import net.labymod.api.client.component.format.Style;
import net.labymod.api.client.component.format.Style.Merge.Strategy;
import net.labymod.api.client.component.serializer.legacy.LegacyComponentSerializer;

/**
 * Writes a component with legacy color codes, the only way to keep colors in a plain text file.
 * LabyMod's own serializer lets colors run into the following uncolored text.
 */
class ColorCodeWriter implements FlattenerListener {

  private final StringBuilder builder = new StringBuilder();
  private final Deque<Style> styles = new ArrayDeque<>();

  static String write(Component component) {
    ColorCodeWriter writer = new ColorCodeWriter();
    Laby.references().componentRenderer().getFlattener().flatten(component, writer);
    return writer.builder.toString();
  }

  @Override
  public void push(Component source) {
    Style style = source.style();
    if (!this.styles.isEmpty()) {
      style = style.merge(this.styles.peek(), Strategy.IF_ABSENT_ON_TARGET);
    }
    this.styles.push(style);
  }

  @Override
  public void component(String text) {
    Style style = this.styles.peek();
    String[] lines = text.split("\n", -1);
    for (int i = 0; i < lines.length; i++) {
      if (i > 0) {
        this.builder.append('\n');
      }

      if (!lines[i].isEmpty()) {
        if (style.getColor() == null && this.builder.indexOf("§") != -1) {
          this.builder.append("§r");
        }
        this.builder.append(
            LegacyComponentSerializer.legacySection().serialize(Component.text(lines[i], style)));
      }
    }
  }

  @Override
  public void pop(Component source) {
    this.styles.pop();
  }
}
