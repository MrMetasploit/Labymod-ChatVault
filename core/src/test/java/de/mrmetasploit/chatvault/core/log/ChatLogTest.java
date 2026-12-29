package de.mrmetasploit.chatvault.core.log;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChatLogTest {

  private static final LocalDateTime DAY_ONE = LocalDateTime.of(2026, 12, 28, 23, 59, 58);
  private static final LocalDateTime DAY_TWO = LocalDateTime.of(2026, 12, 29, 0, 0, 1);

  @TempDir
  Path directory;

  private ChatLog chatLog;

  @BeforeEach
  void setUp() {
    this.chatLog = new ChatLog(this.directory.resolve("logs"));
  }

  @Test
  void writesOneFilePerServerAndDay() throws IOException {
    this.chatLog.append("example.net", DAY_ONE, "<Alex> hi");
    this.chatLog.append("example.net", DAY_TWO, "<Alex> grüße");
    this.chatLog.append("other.net", DAY_TWO, "Welcome");

    assertEquals("[00:00:01] <Alex> grüße\n",
        Files.readString(this.directory.resolve("logs/example.net/2026-12-29.txt")));
    assertEquals(List.of("example.net", "other.net"), this.chatLog.servers());
    assertEquals(List.of("2026-12-29", "2026-12-28"), this.chatLog.days("example.net"));
  }

  @Test
  void splitsMultilineMessagesAndSkipsBlankLines() throws IOException {
    this.chatLog.append("example.net", DAY_TWO, "first\n \nsecond");
    this.chatLog.append("example.net", DAY_TWO, "  ");

    assertEquals(List.of("[00:00:01] first", "[00:00:01] second"),
        this.chatLog.search("example.net", "2026-12-29", "", 10));
  }

  @Test
  void searchIgnoresCaseAndCoversAllDays() throws IOException {
    this.chatLog.append("example.net", DAY_ONE, "<Alex> Diamonds here");
    this.chatLog.append("example.net", DAY_ONE, "<Sam> ok");
    this.chatLog.append("example.net", DAY_TWO, "<Sam> no diamonds left");

    assertEquals(
        List.of("2026-12-28 [23:59:58] <Alex> Diamonds here",
            "2026-12-29 [00:00:01] <Sam> no diamonds left"),
        this.chatLog.search("example.net", null, "DIAMONDS", 10));
    assertEquals(List.of("[23:59:58] <Alex> Diamonds here"),
        this.chatLog.search("example.net", "2026-12-28", "diamonds", 10));
  }

  @Test
  void searchIgnoresColorCodes() throws IOException {
    this.chatLog.append("example.net", DAY_TWO, "§6[VIP] §aDia§bmonds\n§r  ");

    assertEquals(List.of("[00:00:01] §6[VIP] §aDia§bmonds"),
        this.chatLog.search("example.net", "2026-12-29", "diamonds", 10));
    assertTrue(this.chatLog.search("example.net", null, "§a", 10).isEmpty());
  }

  @Test
  void savesMessagesWithBrokenEmojis() throws IOException {
    this.chatLog.append("example.net", DAY_TWO, "nice \uD83D build");

    assertEquals(List.of("[00:00:01] nice ? build"),
        this.chatLog.search("example.net", "2026-12-29", "", 10));
  }

  @Test
  void searchIgnoresCaseOfTurkishLetters() throws IOException {
    this.chatLog.append("example.net", DAY_TWO, "\u0130STANBUL");
    this.chatLog.append("example.net", DAY_TWO, "\u0131\u015f\u0131k");

    assertEquals(1, this.chatLog.search("example.net", "2026-12-29", "istanbul", 10).size());
    assertEquals(1, this.chatLog.search("example.net", "2026-12-29", "I\u015eIK", 10).size());
  }

  @Test
  void createsMissingFolder() throws IOException {
    Path folder = this.chatLog.folder("example.net");

    assertTrue(Files.isDirectory(folder));
    assertEquals(this.chatLog.folder(null), folder.getParent());
  }

  @Test
  void limitKeepsNewestLines() throws IOException {
    this.chatLog.append("example.net", DAY_ONE, "a\nb");
    this.chatLog.append("example.net", DAY_TWO, "c\nd");

    assertEquals(
        List.of("2026-12-28 [23:59:58] b", "2026-12-29 [00:00:01] c", "2026-12-29 [00:00:01] d"),
        this.chatLog.search("example.net", null, "", 3));
    assertEquals(List.of("[00:00:01] d"),
        this.chatLog.search("example.net", "2026-12-29", "", 1));
  }

  @Test
  void handlesMissingDirectory() throws IOException {
    assertTrue(this.chatLog.servers().isEmpty());
    assertTrue(this.chatLog.search("example.net", null, "", 10).isEmpty());
  }

  @Test
  void readsMalformedFiles() throws IOException {
    Path file = this.directory.resolve("logs/example.net/2026-12-29.txt");
    Files.createDirectories(file.getParent());
    Files.write(file, new byte[]{'o', 'k', (byte) 0xFF, '\n'});

    assertEquals(1, this.chatLog.search("example.net", "2026-12-29", "ok", 10).size());
  }

  @Test
  void serverNamesStayInsideLogDirectory() throws IOException {
    for (String server : List.of("..", "../../evil", "..\\evil", "C:\\evil", "/etc", "", "::1")) {
      this.chatLog.append(server, DAY_TWO, "test");
      Path resolved = this.directory.resolve("logs").resolve(ChatLog.folderName(server));
      assertEquals(this.directory.resolve("logs"), resolved.normalize().getParent());
      assertTrue(Files.isRegularFile(resolved.resolve("2026-12-29.txt")), server);
    }

    try (DirectoryStream<Path> entries = Files.newDirectoryStream(this.directory)) {
      for (Path entry : entries) {
        assertEquals(this.directory.resolve("logs"), entry);
      }
    }
    assertEquals("play.example.net", ChatLog.folderName("Play.Example.NET."));
  }
}
