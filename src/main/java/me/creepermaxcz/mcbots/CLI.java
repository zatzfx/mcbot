package me.creepermaxcz.mcbots;

import org.geysermc.mcprotocollib.network.ProxyInfo;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import java.io.File;

/**
 * Interactive CLI wizard — replaces flag-based startup.
 * Run with: java -jar mc-bots.jar --cli
 * Help:     java -jar mc-bots.jar --cli help
 */
public class CLI {

    private Terminal terminal;
    private LineReader reader;

    public CLI() throws Exception {
        terminal = TerminalBuilder.builder().system(true).build();
        reader = LineReaderBuilder.builder()
                .terminal(terminal)
                .parser(new org.jline.reader.impl.DefaultParser())
                .build();
    }

    /** Entry point — print help or run wizard */
    public void run(boolean showHelp) throws Exception {
        clearScreen();
        printBanner();

        if (showHelp) {
            printHelp();
            return;
        }

        runWizard();
    }

    // ──────────────────────────────────────────────
    //  WIZARD
    // ──────────────────────────────────────────────

    private void runWizard() throws Exception {
        println("");
        println("  Interactive setup — press Enter to accept [default]");
        println("  Type 'help' at any prompt for more info.");
        println("");

        // ── Server address ──────────────────────────────────────
        String server = prompt("  🌐 Server address [IP:port]", null);
        if (server == null || server.isBlank()) {
            println("  ✖  Server address is required.");
            System.exit(1);
        }

        // ── Mode ────────────────────────────────────────────────
        println("");
        println("  ─── Edition ──────────────────────────────────────");
        println("    1) Java Edition (default, port 25565)");
        println("    2) Bedrock Edition via Geyser+Floodgate (port 19132)");
        String modeInput = prompt("  Choice", "1");
        boolean bedrock = "2".equals(modeInput);

        // ── Bot count ────────────────────────────────────────────
        println("");
        int botCount = promptInt("  🤖 Number of bots", 1, 1, 9999);

        // ── Nick style ───────────────────────────────────────────
        println("");
        println("  ─── Nickname style ───────────────────────────────");
        println("    1) Random (default)");
        println("    2) Real-looking names");
        println("    3) Custom prefix  (e.g. BOT_  →  BOT_xT4kWq...)");
        println("    4) Load from file");
        String nickStyleInput = prompt("  Choice", "1");

        boolean realNicks = false;
        String nickPrefix = "";
        String nicksFile = null;

        switch (nickStyleInput.trim()) {
            case "2":
                realNicks = true;
                break;
            case "3":
                nickPrefix = prompt("  Prefix (1-8 chars)", "BOT_");
                if (nickPrefix == null) nickPrefix = "BOT_";
                // Clamp prefix length
                if (nickPrefix.length() > 8) nickPrefix = nickPrefix.substring(0, 8);
                println("  ✔ Bots will be named: " + nickPrefix + "<random>  (e.g. " + nickPrefix + "xT4kWq)");
                break;
            case "4":
                nicksFile = prompt("  Path to nicks file", "nicks.txt");
                if (!new File(nicksFile).exists()) {
                    println("  ✖  File not found: " + nicksFile);
                    System.exit(1);
                }
                break;
            default:
                break;
        }

        // Bedrock always prepends "." to nickname
        if (bedrock) {
            nickPrefix = "." + nickPrefix;
        }

        // ── Connection delay ────────────────────────────────────
        println("");
        println("  ─── Connection delay ─────────────────────────────");
        int delayMin = promptInt("  Min delay (ms)", 4000, 0, 60000);
        int delayMax = promptInt("  Max delay (ms)", delayMin + 1000, delayMin + 1, 120000);

        // ── Features ────────────────────────────────────────────
        println("");
        println("  ─── Optional features ────────────────────────────");
        boolean gravity   = promptYN("  Gravity simulation (bots fall down)", false);
        boolean antiAfk   = promptYN("  Anti-AFK (swing + rotate yaw)", false);
        int respawnDelay  = 100;
        boolean autoRespawn = promptYN("  Auto-respawn on death", true);
        if (autoRespawn) {
            respawnDelay = promptInt("  Respawn delay (ms)", 100, 0, 30000);
        } else {
            respawnDelay = -1;
        }

        // ── Join messages ────────────────────────────────────────
        println("");
        String joinMsg = prompt("  📨 Join command/message on connect (leave blank to skip)", "");
        // Supports && separator

        // ── Mode flags ───────────────────────────────────────────
        println("");
        println("  ─── Run mode ─────────────────────────────────────");
        println("    1) Normal (receive chat, control bots)  [default]");
        println("    2) Minimal (no chat listener)");
        println("    3) Most minimal (fastest, no control at all)");
        String runModeInput = prompt("  Choice", "1");
        boolean minimal = "2".equals(runModeInput) || "3".equals(runModeInput);
        boolean mostMinimal = "3".equals(runModeInput);

        // ── Proxy ────────────────────────────────────────────────
        println("");
        boolean useProxy = promptYN("  Use proxy list", false);
        String proxyFile = null;
        ProxyInfo.Type proxyType = null;
        if (useProxy) {
            proxyFile = prompt("  Proxy list path or URL", "proxies.txt");
            println("  Proxy type:");
            println("    1) SOCKS5 (default)");
            println("    2) SOCKS4");
            String pt = prompt("  Choice", "1");
            proxyType = "2".equals(pt) ? ProxyInfo.Type.SOCKS4 : ProxyInfo.Type.SOCKS5;
        }

        // ── Colored chat ─────────────────────────────────────────
        println("");
        boolean colored = promptYN("  Colored chat output", true);

        // ── Summary ──────────────────────────────────────────────
        println("");
        println("  ╔═══════════════════════════════════════════════╗");
        println("  ║              CONFIGURATION SUMMARY            ║");
        println("  ╠═══════════════════════════════════════════════╣");
        println("  ║  Server  : " + padR(server, 35) + "║");
        println("  ║  Edition : " + padR(bedrock ? "Bedrock (Geyser+Floodgate)" : "Java", 35) + "║");
        println("  ║  Bots    : " + padR(String.valueOf(botCount), 35) + "║");
        println("  ║  Nicks   : " + padR(descNicks(nickStyleInput, nickPrefix, nicksFile), 35) + "║");
        println("  ║  Delay   : " + padR(delayMin + " – " + delayMax + " ms", 35) + "║");
        println("  ║  Mode    : " + padR(descMode(runModeInput), 35) + "║");
        println("  ║  Gravity : " + padR(gravity ? "Yes" : "No", 35) + "║");
        println("  ║  Anti-AFK: " + padR(antiAfk ? "Yes" : "No", 35) + "║");
        println("  ║  Respawn : " + padR(autoRespawn ? respawnDelay + " ms" : "Disabled", 35) + "║");
        if (joinMsg != null && !joinMsg.isBlank()) {
            println("  ║  JoinMsg : " + padR(joinMsg.length() > 35 ? joinMsg.substring(0, 32) + "..." : joinMsg, 35) + "║");
        }
        println("  ╚═══════════════════════════════════════════════╝");
        println("");

        boolean confirm = promptYN("  ▶  Start bots?", true);
        if (!confirm) {
            println("  Aborted.");
            return;
        }

        // ── Build args array and hand off to Main ─────────────────
        java.util.List<String> argList = new java.util.ArrayList<>();

        argList.add("-s"); argList.add(server);
        argList.add("-c"); argList.add(String.valueOf(botCount));
        argList.add("-d"); argList.add(String.valueOf(delayMin)); argList.add(String.valueOf(delayMax));

        if (bedrock)     argList.add("-b");
        if (realNicks)   argList.add("-r");
        if (!nickPrefix.isEmpty() && !bedrock) { argList.add("-p"); argList.add(nickPrefix); }
        if (bedrock && nickPrefix.length() > 1) {
            // Strip the "." we prepended and pass the user part as -p
            argList.add("-p"); argList.add(nickPrefix.substring(1));
        }
        if (nicksFile != null) { argList.add("--nicks"); argList.add(nicksFile); }
        if (gravity)     argList.add("-g");
        if (antiAfk)     argList.add("-a");
        if (!colored)    argList.add("-n");
        if (minimal)     argList.add("-m");
        if (mostMinimal) { argList.remove("-m"); argList.add("-x"); }
        argList.add("-ar"); argList.add(String.valueOf(respawnDelay));
        if (joinMsg != null && !joinMsg.isBlank()) { argList.add("-j"); argList.add(joinMsg); }
        if (useProxy && proxyFile != null) {
            argList.add("-l"); argList.add(proxyFile);
            argList.add("-t"); argList.add(proxyType == ProxyInfo.Type.SOCKS4 ? "SOCKS4" : "SOCKS5");
        }

        println("");
        Main.main(argList.toArray(new String[0]));
    }

    // ──────────────────────────────────────────────
    //  HELP
    // ──────────────────────────────────────────────

    private void printHelp() {
        println("");
        println("  ┌─────────────────────────────────────────────────────────┐");
        println("  │  mc-bots  —  Interactive CLI Help                       │");
        println("  └─────────────────────────────────────────────────────────┘");
        println("");
        println("  USAGE");
        println("    java -jar mc-bots.jar --cli          Launch interactive wizard");
        println("    java -jar mc-bots.jar --cli help     Show this help screen");
        println("    java -jar mc-bots.jar -s <ip> ...    Classic flag-based mode");
        println("");
        println("  WIZARD STEPS");
        println("    1. Server address  — IP or IP:port");
        println("    2. Edition         — Java or Bedrock (Geyser+Floodgate)");
        println("    3. Bot count       — how many bots to spawn");
        println("    4. Nickname style:");
        println("         Random        — 16-char alphanumeric");
        println("         Real          — human-looking names from built-in list");
        println("         Custom prefix — e.g. BOT_ → BOT_xT4kWq (head customizable)");
        println("         From file     — load your own nick list");
        println("    5. Delay           — random delay between each bot connecting");
        println("    6. Features        — gravity, anti-AFK, auto-respawn");
        println("    7. Join message    — command/message sent after connecting");
        println("    8. Run mode        — normal / minimal / most-minimal");
        println("    9. Proxy           — optional SOCKS4/5 proxy list");
        println("   10. Confirm & start");
        println("");
        println("  BEDROCK MODE");
        println("    Select edition '2' in the wizard. Your server must have");
        println("    Geyser + Floodgate installed. Bots get the '.' Floodgate prefix.");
        println("");
        println("  NICK PREFIX (custom head)");
        println("    Choose nick style '3' and enter any prefix (max 8 chars).");
        println("    Example: BOT_  →  BOT_xT4kWq, BOT_mQ8pRz, ...");
        println("    In Bedrock mode the '.' Floodgate prefix is added automatically.");
        println("");
        println("  IN-GAME CONSOLE COMMANDS (after bots start)");
        println("    .list / .ls              List all connected bots");
        println("    .ctrl <name> [name...]   Control specific bot(s)");
        println("    .leave / .exit [n]       Disconnect all or n bots");
        println("    <text>                   Send chat from all / selected bots");
        println("");
        println("  CLASSIC FLAGS (skip wizard)");
        println("    -s  --server      IP[:port]        (required)");
        println("    -c  --count       <n>              bot count");
        println("    -p  --prefix      <prefix>         nick prefix (e.g. BOT_)");
        println("    -b  --bedrock                      Bedrock mode");
        println("    -r  --real                         real-looking nicks");
        println("    -g  --gravity                      gravity sim");
        println("    -a  --anti-afk                     anti-AFK");
        println("    -o  --online                       Microsoft login (Java only)");
        println("    -m  --minimal                      no listeners");
        println("    -x  --most-minimal                 no control");
        println("    -d  --delay       <min> <max>      connect delay ms");
        println("    -j  --join-msg    <msg&&msg>        join messages");
        println("    -t  --proxy-type  SOCKS4|SOCKS5");
        println("    -l  --proxy-list  <path|url>");
        println("    -ar --auto-respawn <ms>            respawn delay");
        println("    -n  --nocolor                      disable colors");
        println("        --nicks       <file>           custom nick list");
        println("");
    }

    // ──────────────────────────────────────────────
    //  PROMPT HELPERS
    // ──────────────────────────────────────────────

    private String prompt(String label, String defaultVal) {
        String display = (defaultVal != null && !defaultVal.isEmpty())
                ? label + " [" + defaultVal + "]: "
                : label + ": ";
        try {
            String line = reader.readLine(display);
            if (line == null) return defaultVal;
            line = line.trim();
            if (line.equalsIgnoreCase("help")) {
                println("  (Type your value and press Enter, or press Enter to use the default)");
                return prompt(label, defaultVal);
            }
            return line.isEmpty() ? defaultVal : line;
        } catch (UserInterruptException e) {
            System.exit(0);
            return defaultVal;
        }
    }

    private int promptInt(String label, int defaultVal, int min, int max) {
        while (true) {
            String raw = prompt(label, String.valueOf(defaultVal));
            try {
                int val = Integer.parseInt(raw);
                if (val < min || val > max) {
                    println("  ✖  Enter a number between " + min + " and " + max);
                    continue;
                }
                return val;
            } catch (NumberFormatException e) {
                println("  ✖  Please enter a valid number.");
            }
        }
    }

    private boolean promptYN(String label, boolean defaultVal) {
        String def = defaultVal ? "Y/n" : "y/N";
        String raw = prompt(label + " [" + def + "]", defaultVal ? "y" : "n");
        return raw.equalsIgnoreCase("y") || raw.equalsIgnoreCase("yes");
    }

    // ──────────────────────────────────────────────
    //  DISPLAY HELPERS
    // ──────────────────────────────────────────────

    private void printBanner() {
        println("  ╔══════════════════════════════════════════════════╗");
        println("  ║        ███╗   ███╗ ██████╗    ██████╗  ██████╗ ████████╗  ║");
        println("  ║        ████╗ ████║██╔════╝    ██╔══██╗██╔═══██╗╚══██╔══╝  ║");
        println("  ║        ██╔████╔██║██║         ██████╔╝██║   ██║   ██║     ║");
        println("  ║        ██║╚██╔╝██║██║         ██╔══██╗██║   ██║   ██║     ║");
        println("  ║        ██║ ╚═╝ ██║╚██████╗    ██████╔╝╚██████╔╝   ██║     ║");
        println("  ║        ╚═╝     ╚═╝ ╚═════╝    ╚═════╝  ╚═════╝    ╚═╝     ║");
        println("  ║                  Minecraft Bot Stress Tester               ║");
        println("  ║            Java ✔  |  Bedrock (Floodgate) ✔               ║");
        println("  ╚══════════════════════════════════════════════════╝");
        println("                                              v1.3.0 by crpmax");
    }

    private void clearScreen() {
        // ANSI clear screen
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    private void println(String s) {
        System.out.println(s);
    }

    private String padR(String s, int len) {
        if (s.length() >= len) return s.substring(0, len);
        return s + " ".repeat(len - s.length());
    }

    private String descNicks(String choice, String prefix, String file) {
        switch (choice) {
            case "2": return "Real-looking";
            case "3": return "Prefix: " + prefix + "<random>";
            case "4": return "From file: " + file;
            default:  return "Random";
        }
    }

    private String descMode(String choice) {
        switch (choice) {
            case "2": return "Minimal";
            case "3": return "Most minimal";
            default:  return "Normal";
        }
    }
}
