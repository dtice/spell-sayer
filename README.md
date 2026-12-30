# Spell Sayer

A RuneLite plugin that plays your own audio files when you cast the spells you choose. It works with
every spellbook, and you pick the spells and sounds in a sidebar panel.

The plugin isn't on the Plugin Hub, so it won't appear in your normal RuneLite. You start a
development copy of RuneLite from this folder instead, using the steps below.

## Setup

### 1. Install Java

Install [JDK 11 (Temurin)](https://adoptium.net/temurin/releases/?version=11) for your system.
On an Apple Silicon Mac choose `aarch64`; on an Intel Mac or Windows PC choose `x64`.

On Windows, turn on **Set JAVA_HOME variable** in the installer, then open a new PowerShell window.

### 2. Get the project

Clone this repo, or download the ZIP and extract it. Then open PowerShell (Windows) or Terminal (Mac)
and `cd` into the project folder, which is the one containing `build.gradle`.

### 3. Start RuneLite with the plugin

Windows:

```powershell
.\gradlew.bat run
```

Mac:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 11)
sh ./gradlew run
```

The first run downloads Gradle and RuneLite, so it takes longer. Keep the window open while you play,
and use the same command each time you want the plugin.

### 4. Log in

If you use a Jagex account:

1. In the RuneLite window you just started, click the Jagex accounts button in the sidebar.
2. Click **Add Jagex Account** and log in with your own account.
3. Select your character, then click **Play Now** on the login screen.

Next time, you only need to select your character and click **Play Now**.
See [RuneLite's guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) for pictures.

Never share login files from your `.runelite` folder. They can give someone access to your account.

### 5. Choose your sounds

No sounds are included, so you need at least one `.wav` file.

1. Click the speaker icon (**Spell Sayer**) in RuneLite's sidebar.
2. Search for a spell, e.g. `greater ghost`.
3. Open the menu under its name and pick **Choose a file...**
4. Click **Play** to hear it, then cast the spell in-game.

## Using the panel

- With the search box empty, the panel lists the spells that have a sound.
- Sounds you've added appear in every spell's menu, so you can reuse them.
- Pick **No sound** to turn a spell off.
- To change the volume, click the wrench icon, search for **Spell Sayer**, and click its gear icon.

Files must be 16-bit PCM WAV. MP3 and OGG won't play, but you can convert them with
[Audacity](https://www.audacityteam.org/) (export as WAV, Signed 16-bit PCM) or ffmpeg:

```
ffmpeg -i input.mp3 -c:a pcm_s16le sound.wav
```

Chosen files are copied to `.runelite/plugin-data/spell-sayer` in your home folder. To remove a sound
from the menus, delete it from there.

## How casts are detected

A sound plays when you click a spell and then gain Magic xp, or gain Magic xp while autocasting. This means:

- Home teleports and the minigame teleport aren't listed, because they give no xp.
- Spells that repeat from one click, such as String Jewellery, play once.

## Troubleshooting

- **`JAVA_HOME is not set` or `java` not found:** install JDK 11, then open a new window and try again.
- **`Unsupported class file major version`:** your Java is too new. Use JDK 11.
- **`Permission denied` on Mac:** include `sh`, as in `sh ./gradlew run`.
- **No sound:** check that the plugin is on, the volume is above 0, and **Play** works in the panel.
  Then cast the spell and look for a line like `Cast Vengeance, sound: sound.wav` in the PowerShell or
  Terminal window. If it's missing, the cast wasn't detected, so report which spell it was.

## Development

`gradlew test` runs the tests. `SpellRepository` reads the spell list from the game cache, `CastDetector`
decides when a spell was cast, and `SpellSayerPanel` is the sidebar.
