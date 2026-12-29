package de.mrmetasploit.chatvault.core.log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

public class ChatLog {

  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
  /**
   * Legacy color codes are part of the file format if the user saves colors.
   */
  private static final Pattern COLOR_CODE = Pattern.compile("§.");
  private static final String EXTENSION = ".txt";

  private final Path directory;

  public ChatLog(Path directory) {
    this.directory = directory;
  }

  public void append(String server, LocalDateTime time, String message) throws IOException {
    StringBuilder builder = new StringBuilder();
    for (String line : message.split("\\R")) {
      if (!stripColors(line).isBlank()) {
        builder.append('[').append(TIME_FORMAT.format(time)).append("] ").append(line).append('\n');
      }
    }

    if (builder.isEmpty()) {
      return;
    }

    Path file = this.file(server, time.toLocalDate().toString());
    Files.createDirectories(file.getParent());
    // Files.writeString would reject messages with broken surrogate pairs
    Files.write(file, builder.toString().getBytes(StandardCharsets.UTF_8),
        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
  }

  public List<String> servers() throws IOException {
    List<String> servers = new ArrayList<>();
    if (Files.isDirectory(this.directory)) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(
          this.directory, Files::isDirectory)) {
        for (Path path : stream) {
          servers.add(path.getFileName().toString());
        }
      }
    }

    Collections.sort(servers);
    return servers;
  }

  /**
   * Returns the logged days of a server, newest first.
   */
  public List<String> days(String server) throws IOException {
    List<String> days = new ArrayList<>();
    Path serverDirectory = this.directory.resolve(folderName(server));
    if (Files.isDirectory(serverDirectory)) {
      try (DirectoryStream<Path> stream = Files.newDirectoryStream(
          serverDirectory, "*" + EXTENSION)) {
        for (Path path : stream) {
          String name = path.getFileName().toString();
          days.add(name.substring(0, name.length() - EXTENSION.length()));
        }
      }
    }

    days.sort(Collections.reverseOrder());
    return days;
  }

  /**
   * Returns the newest matching lines in chronological order.
   *
   * @param day the day to search, or null for all days
   */
  public List<String> search(String server, @Nullable String day, String query, int limit)
      throws IOException {
    if (day != null) {
      return newest(this.matches(server, day, query, ""), limit);
    }

    List<String> result = new ArrayList<>();
    for (String loggedDay : this.days(server)) {
      List<String> matches = this.matches(server, loggedDay, query, loggedDay + " ");
      result.addAll(0, newest(matches, limit - result.size()));
      if (result.size() >= limit) {
        break;
      }
    }
    return result;
  }

  private List<String> matches(String server, String day, String query, String prefix)
      throws IOException {
    Pattern pattern = Pattern.compile(
        query, Pattern.LITERAL | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    List<String> matches = new ArrayList<>();
    // Files.newBufferedReader would fail on malformed input
    try (BufferedReader reader = new BufferedReader(new InputStreamReader(
        Files.newInputStream(this.file(server, day)), StandardCharsets.UTF_8))) {
      String line;
      while ((line = reader.readLine()) != null) {
        if (pattern.matcher(stripColors(line)).find()) {
          matches.add(prefix + line);
        }
      }
    }
    return matches;
  }

  /**
   * Returns the existing folder of a server, or the folder of all logs if the server is null.
   */
  public Path folder(@Nullable String server) throws IOException {
    Path folder = server == null ? this.directory : this.directory.resolve(folderName(server));
    Files.createDirectories(folder);
    return folder.toRealPath();
  }

  private Path file(String server, String day) {
    return this.directory.resolve(folderName(server)).resolve(day + EXTENSION);
  }

  private static String stripColors(String line) {
    return line.indexOf('§') == -1 ? line : COLOR_CODE.matcher(line).replaceAll("");
  }

  private static List<String> newest(List<String> lines, int limit) {
    return lines.subList(Math.max(0, lines.size() - limit), lines.size());
  }

  public static String folderName(String server) {
    String name = server.toLowerCase(Locale.ROOT)
        .replaceAll("[^\\p{L}\\p{N}._-]", "_")
        .replaceAll("^\\.+|\\.+$", "");
    return name.isEmpty() ? "unknown" : name;
  }
}
