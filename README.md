# Minecraft Bot Stress Tester

🤖 A simple open source app written in Java for stress testing Minecraft servers with bots (fake players).  
💥 Can also be used to test plugins or minigames.  
✔️ **MC version supported: 1.21.7** (compatible with servers running 1.21.x)  
🪨 **Bedrock support** via Geyser + Floodgate (see `--bedrock` flag)

> For older MC versions, check the [releases](https://github.com/crpmax/mc-bots/releases).

---

## 🆒 Features

- ✅ Connect as many bots as you want
- ✅ **Java Edition** support (offline & online/premium)
- ✅ **Bedrock Edition** support via Geyser + Floodgate (`--bedrock`)
- ✅ SOCKS4 / SOCKS5 proxy support (file or URL)
- ✅ Colored or plain chat output
- ✅ Configurable connection delay
- ✅ Send messages or commands on join
- ✅ Random, real-looking, or custom nicknames
- ✅ Online (premium) account support via Microsoft login (Java only)
- ✅ Control all or selected bots from CLI
- ✅ Anti-AFK: swing hand + rotate yaw automatically
- ✅ Gravity simulation
- ✅ Auto-respawn on death

---

## 📦 Requirements

- Java 17 or newer
- Download the latest pre-compiled JAR from [releases](https://github.com/crpmax/mc-bots/releases)

---

## 🚀 Usage

```
java -jar mc-bots.jar -s <server> [options]
```

While running, type any text in the terminal to send it as a chat message from all bots.  
Prefix with `.` or `!` to run a console command instead.

---

## ⚡ Options

| Flag | Long form | Argument | Description |
|------|-----------|----------|-------------|
| `-s` | `--server` | `IP[:port]` | **(Required)** Server address. Port defaults to `25565` (Java) or `19132` (Bedrock) |
| `-c` | `--count` | `<n>` | Number of bots to connect (default: `1`) |
| `-d` | `--delay` | `<min> <max>` | Connection delay range in ms (default: `4000 5000`) |
| `-p` | `--prefix` | `<prefix>` | Nickname prefix, e.g. `BOT_` |
| `-r` | `--real` | — | Generate real-looking nicknames |
| `—` | `--nicks` | `<file>` | Load nicknames from a file (one per line) |
| `-j` | `--join-msg` | `<msg>` | Messages/commands to send on join, separated by `&&`. Incompatible with `-m` / `-x` |
| `-n` | `--nocolor` | — | Disable colored terminal output |
| `-m` | `--minimal` | — | Minimal mode — no listeners, no chat receive |
| `-x` | `--most-minimal` | — | Most minimal mode — no listeners, no control, no chat |
| `-g` | `--gravity` | — | Simulate gravity (bots fall down periodically) |
| `-a` | `--anti-afk` | — | Anti-AFK mode — swing hand and rotate yaw every 3 seconds |
| `-o` | `--online` | — | Use online (premium) account — Microsoft OAuth login (Java only) |
| `-b` | `--bedrock` | — | **Bedrock mode** — connect via Geyser+Floodgate, sets port to `19132` by default |
| `-ar` | `--auto-respawn` | `<ms>` | Auto-respawn delay in ms after death (default: `100`, set `-1` to disable) |
| `-t` | `--proxy-type` | `SOCKS4\|SOCKS5` | Proxy type (use with `-l`) |
| `-l` | `--proxy-list` | `<path\|url>` | Path or URL to proxy list file (`host:port` per line) |

---

## 🪨 Bedrock Mode

To connect bots as Bedrock players, your target server must have **[Geyser](https://geysermc.org/)** and **[Floodgate](https://wiki.geysermc.org/floodgate/)** installed.

How it works:
- Bots are assigned a Floodgate username prefix (`.`) so the server recognizes them as Bedrock players
- Default port is set to `19132` (standard Bedrock port via Geyser)
- SRV lookup is skipped (not used by Bedrock)
- Online mode (`-o`) is not supported in Bedrock mode

```
java -jar mc-bots.jar -s play.example.com -b -c 10
```

Custom port (if Geyser is on a different port):
```
java -jar mc-bots.jar -s play.example.com:19133 -b -c 10
```

---

## 🧪 Examples

**Basic — connect 10 Java bots:**
```
java -jar mc-bots.jar -s play.example.com -c 10
```

**10 Bedrock bots:**
```
java -jar mc-bots.jar -s play.example.com -b -c 10
```

**30 bots with staggered delay and prefix:**
```
java -jar mc-bots.jar -s 192.168.0.1:25565 -c 30 -p BOT_ -d 4000 5000 -r
```

**Anti-AFK + gravity on a survival server:**
```
java -jar mc-bots.jar -s play.example.com -c 5 -g -a
```

**Send a command on join:**
```
java -jar mc-bots.jar -s play.example.com -j "/register pass123 pass123&&/login pass123"
```

**Online mode (premium) with Microsoft login:**
```
java -jar mc-bots.jar -s play.example.com -o
```

**Most minimal — max bots, no overhead:**
```
java -jar mc-bots.jar -s play.example.com -c 200 -x
```

**Using SOCKS5 proxies:**
```
java -jar mc-bots.jar -s play.example.com -c 50 -t SOCKS5 -l proxies.txt
```

---

## 🖥️ Console Commands

Commands must be prefixed with `.` or `!`. Without a prefix, input is sent as chat.

| Command | Description |
|---------|-------------|
| `.list` / `.ls` | List all connected bots |
| `.control <nick>` / `.ctrl <nick>` | Select one or more bots to control (separate nicks with spaces) |
| `.exit [limit]` / `.leave [limit]` | Disconnect all bots, or a specific number |

---

## 🔨 Building from Source

Requires Gradle (wrapper included):

```
./gradlew clean build
```

Output JAR: `build/libs/mc-bots-<version>.jar`

**Dependencies:**
- MCProtocolLib `1.21.7-1` — [OpenCollab](https://repo.opencollab.dev/maven-releases/)
- MinecraftAuth `4.1.0` — Microsoft authentication
- commons-cli, JColor, dnsjava, JLine, SLF4J NOP

---

## ⚠️ Disclaimer

**This tool is for educational and server testing purposes only.  
I am not responsible for any misuse or abuse.**
