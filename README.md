# Spell Sayer

A RuneLite plugin that plays your own audio files when you cast the spells you choose. It works with
every spellbook, and you pick the spells and sounds in a sidebar panel.

## Getting started

1. In RuneLite, open the **Plugin Hub**, search for **Spell Sayer** and install it. If it isn't listed yet,
   you can [run it from source](#running-from-source).
2. Click the speaker icon (**Spell Sayer**) in the sidebar.
3. Search for a spell, e.g. `greater ghost`.
4. Open the menu under its name and pick **Choose a file...**
5. Click **Play** to hear it, then cast the spell.

No sounds are included, so you need at least one `.wav` file.

## Using the panel

- With the search box empty, the panel lists the spells that have a sound.
- Sounds you've added appear in every spell's menu, so you can reuse them.
- Pick **No sound** to turn a spell off.
- To change the volume, click the wrench icon, search for **Spell Sayer**, and click its gear icon.

## Sound files

Files must be 16-bit PCM WAV. MP3 and OGG won't play, but you can convert them with
[Audacity](https://www.audacityteam.org/) (export as WAV, Signed 16-bit PCM) or ffmpeg:

```
ffmpeg -i input.mp3 -c:a pcm_s16le sound.wav
```

Chosen files are copied to `.runelite/plugin-data/spell-sayer` in your home folder, so they keep working if
you move the original. To remove a sound from the menus, delete it from there.

## When sounds play

A sound plays when a spell is actually cast, not just clicked:

- **Most spells:** when you gain Magic xp after clicking the spell, or while autocasting it.
- **Home teleports:** when your character starts the teleport, even if it's interrupted later.
- **Spells that repeat from one click**, such as String Jewellery, play once.
- **The minigame teleport** isn't supported.

## Troubleshooting

If you don't hear anything, check that the plugin is on, the volume is above 0, and **Play** works in the panel.
If **Play** works but casting a spell doesn't, please open an issue and say which spell it was.

## Running from source

This starts a separate development copy of RuneLite with the plugin loaded.

1. Install [JDK 11 (Temurin)](https://adoptium.net/temurin/releases/?version=11). On an Apple Silicon Mac
   choose `aarch64`; on an Intel Mac or Windows PC choose `x64`. On Windows, turn on
   **Set JAVA_HOME variable** in the installer, then open a new PowerShell window.
2. Clone this repo, or download the ZIP and extract it.
3. In the project folder, run:

   Windows (PowerShell):

   ```powershell
   .\gradlew.bat run
   ```

   Mac (Terminal):

   ```bash
   export JAVA_HOME=$(/usr/libexec/java_home -v 11)
   sh ./gradlew run
   ```

4. If you use a Jagex account, hover over the sidebar icons to find **Jagex Accounts**, click it, then click
   **Add Jagex Account**. Log in, select your character, then click **Play Now** on the login screen. Don't use
   the username and password boxes. See
   [RuneLite's guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) for pictures.

If you see `Unsupported class file major version`, your Java is too new, so use JDK 11.

When a cast is detected, a line like `Cast Vengeance, sound: sound.wav` appears in the PowerShell or Terminal window.

### Development

`gradlew test` runs the tests. `SpellRepository` reads the spell list from the game cache, `CastDetector`
decides when a spell was cast, and `SpellSayerPanel` is the sidebar.
