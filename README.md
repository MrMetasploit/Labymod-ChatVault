# ChatVault

Addon for Laby Client (formerly LabyMod) that saves multiplayer chat to text files and lets you
search it in-game.

Logs are stored as plain text in `.minecraft/labymod-neo/chatvault/<server>/<date>.txt`, private
messages included. Saving is off by default.

## Install

Put `chatvault-release.jar` into the `addons` folder of your Laby Client instance
(`%APPDATA%\LabyMod\instances\<id>\addons` on Windows), restart and enable "Save chat" in the
addon settings.

## Build

Requires JDK 25.

```
./gradlew build createReleaseJar
```

The jar ends up in `build/libs`. Run a dev client with `./gradlew :game-runner:client_v26.1.2`.

## License

[MIT](LICENSE)
