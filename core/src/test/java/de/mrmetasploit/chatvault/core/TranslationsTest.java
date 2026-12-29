package de.mrmetasploit.chatvault.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

class TranslationsTest {

  private static final Path DIRECTORY = Path.of("src/main/resources/assets/chatvault/i18n");

  @Test
  void allLanguagesHaveTheSameKeys() throws IOException {
    Set<String> expected = this.keys(DIRECTORY.resolve("en_us.json"));

    try (DirectoryStream<Path> files = Files.newDirectoryStream(DIRECTORY, "*.json")) {
      for (Path file : files) {
        assertEquals(expected, this.keys(file), file.toString());
      }
    }
  }

  private Set<String> keys(Path file) throws IOException {
    Set<String> keys = new TreeSet<>();
    this.collect(JsonParser.parseString(Files.readString(file)), "", keys);
    return keys;
  }

  private void collect(JsonElement element, String path, Set<String> keys) {
    if (!element.isJsonObject()) {
      assertFalse(element.getAsString().isBlank(), path);
      keys.add(path);
      return;
    }

    for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
      this.collect(entry.getValue(), path + "." + entry.getKey(), keys);
    }
  }
}
