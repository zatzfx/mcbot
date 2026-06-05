package me.creepermaxcz.mcbots;

import net.lenni0451.commons.httpclient.HttpClient;
import net.raphimc.minecraftauth.MinecraftAuth;
import net.raphimc.minecraftauth.step.java.session.StepFullJavaSession;
import net.raphimc.minecraftauth.step.msa.StepMsaDeviceCode;
import org.geysermc.mcprotocollib.auth.GameProfile;
import org.geysermc.mcprotocollib.network.ProxyInfo;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.data.status.ServerStatusInfo;
import org.apache.commons.cli.*;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.xbill.DNS.Lookup;
import org.xbill.DNS.Record;
import org.xbill.DNS.SRVRecord;
import org.xbill.DNS.Type;

import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.stream.Collectors;


public class Main {

    public static boolean coloredChat = true;
    static ArrayList<Bot> bots = new ArrayList<>();
    private static int triedToConnect;
    private static int botCount;
    private static boolean isMainListenerMissing = true;
    private static final SecureRandom random = new SecureRandom();
    private static int delayMin = 4000;
    private static int delayMax = 5000;
    private static boolean minimal = false;
    private static boolean mostMinimal = false;
    public static ArrayList<String> joinMessages = new ArrayList<>();

    public static String prompt = "?";

    public static int autoRespawnDelay = 100;

    private static boolean useProxies = false;
    private static final ArrayList<InetSocketAddress> proxies = new ArrayList<>();
    private static int proxyIndex = 0;
    private static int proxyCount = 0;
    private static ProxyInfo.Type proxyType;

    // Bedrock (Floodgate) support
    // When --bedrock is used, the bot will use the Floodgate username prefix "."
    // so that servers with Geyser+Floodgate accept them as Bedrock players.
    public static boolean bedrockMode = false;
    private static final String FLOODGATE_PREFIX = ".";
    // Default Bedrock port
    private static final int DEFAULT_BEDROCK_PORT = 19132;

    private static final String CLIENT_ID = "8bef943e-5a63-429e-a93a-96391d2e32a9";

    private static Timer timer = new Timer();
    private static final HashSet<Bot> controlledBots = new HashSet<>();

    public static void main(String[] args) throws Exception {

        // ── Interactive CLI mode ──────────────────────────────────────────────
        if (args.length >= 1 && args[0].equalsIgnoreCase("--cli")) {
            boolean showHelp = args.length >= 2 && args[1].equalsIgnoreCase("help");
            new CLI().run(showHelp);
            return;
        }

        // No args at all → also launch wizard
        if (args.length == 0) {
            new CLI().run(false);
            return;
        }

        Options options = new Options();

        options.addOption("c", "count", true, "bot count");

        Option addressOption = new Option("s", "server", true, "server IP[:port]");
        addressOption.setRequired(true);
        options.addOption(addressOption);

        Option delayOption = new Option("d", "delay", true, "connection delay (ms) <min> <max>");
        delayOption.setArgs(2);
        options.addOption(delayOption);

        options.addOption("r", "real", false, "generate real looking nicknames");
        options.addOption("n", "nocolor", false, "dont color & format incoming chat messages");
        options.addOption("p", "prefix", true, "bot nick prefix");
        options.addOption("m", "minimal", false, "minimal run without any listeners");
        options.addOption("x", "most-minimal", false, "minimal run without any control, just connect the bots");
        options.addOption("j", "join-msg", true, "join messages / commands, separated by &&");

        options.addOption("l", "proxy-list", true, "Path or URL to proxy list file with proxy:port on every line");
        options.addOption("t", "proxy-type", true, "Proxy type: SOCKS4 or SOCKS5");

        options.addOption(null, "nicks", true, "Path to nicks file with nick on every line");

        options.addOption("g", "gravity", false, "Try to simulate gravity by falling down");
        options.addOption("a", "anti-afk", false, "Enable anti-AFK: swing hand and rotate yaw periodically");

        options.addOption("o", "online", false, "Use online mode (premium) account");

        options.addOption("ar", "auto-respawn", true, "Set autorespawn delay (-1 to disable)");

        // Bedrock / Floodgate support
        options.addOption("b", "bedrock", false,
                "Bedrock mode: connect to a server running Geyser+Floodgate. " +
                "Adds Floodgate prefix to bot usernames and defaults port to " + DEFAULT_BEDROCK_PORT + ".");

        CommandLineParser parser = new DefaultParser();
        CommandLine cmd = null;

        try {
            cmd = parser.parse(options, args);
        } catch (ParseException e) {
            HelpFormatter formatter = new HelpFormatter();
            formatter.printHelp("mcbots", e.getMessage(), options, "\nhttps://github.com/crpmax/mc-bots", true);
            System.exit(1);
        }

        autoRespawnDelay = Integer.parseInt(cmd.getOptionValue("ar", "100"));

        // --- Bedrock mode ---
        bedrockMode = cmd.hasOption("b");
        if (bedrockMode) {
            Log.info("Bedrock mode enabled. Bots will connect as Floodgate (Bedrock) players.");
            Log.info("Make sure target server has Geyser + Floodgate installed.");
        }

        if (cmd.hasOption('t') && cmd.hasOption('l')) {
            String typeStr = cmd.getOptionValue('t').toUpperCase();

            try {
                proxyType = ProxyInfo.Type.valueOf(typeStr);
            } catch (IllegalArgumentException e) {
                Log.error("Invalid proxy type, use SOCKS4 or SOCKS5.");
                System.exit(1);
            }

            String proxyPath = cmd.getOptionValue("l");

            try {
                try {
                    URL url = new URL(proxyPath);
                    BufferedReader read = new BufferedReader(new InputStreamReader(url.openStream()));
                    Log.info("Reading proxies from URL");
                    String line;
                    while ((line = read.readLine()) != null) {
                        try {
                            String[] parts = line.trim().split(":");
                            if (parts.length == 2) {
                                int port = Integer.parseInt(parts[1]);
                                proxies.add(new InetSocketAddress(parts[0], port));
                                proxyCount++;
                            }
                        } catch (Exception ignored) {}
                    }
                    read.close();
                } catch (MalformedURLException e) {
                    Log.info("Specified proxy file is not a URL, trying to read file");
                    Scanner scanner = new Scanner(new File(proxyPath));
                    while (scanner.hasNextLine()) {
                        try {
                            String[] parts = scanner.nextLine().trim().split(":");
                            if (parts.length == 2) {
                                int port = Integer.parseInt(parts[1]);
                                proxies.add(new InetSocketAddress(parts[0], port));
                                proxyCount++;
                            }
                        } catch (Exception ignored) {}
                    }
                    scanner.close();
                }
            } catch (FileNotFoundException e) {
                Log.error("Invalid proxy list file path.");
                System.exit(1);
            }

            if (proxyCount > 0) {
                useProxies = true;
                Log.info("Loaded " + proxyCount + " valid proxies");
            } else {
                Log.error("No valid proxies loaded");
                System.exit(1);
            }
        }

        botCount = Integer.parseInt(cmd.getOptionValue('c', "1"));

        minimal = cmd.hasOption('m');
        if (cmd.hasOption('x')) {
            minimal = mostMinimal = true;
        }

        if (cmd.hasOption('d')) {
            String[] delays = cmd.getOptionValues('d');
            delayMin = Integer.parseInt(delays[0]);
            delayMax = delayMin + 1;
            if (delays.length == 2) {
                delayMax = Integer.parseInt(delays[1]);
            }
            if (delayMax <= delayMin) {
                throw new IllegalArgumentException("delay max must not be equal or lower than delay min");
            }
        }

        String address = cmd.getOptionValue('s');
        coloredChat = !cmd.hasOption('n');

        if (cmd.hasOption('j')) {
            String[] messages = cmd.getOptionValue('j').split("&&");
            for (String msg : messages) {
                joinMessages.add(msg.trim());
            }
        }

        // Default port: Bedrock=19132, Java=25565
        int port = bedrockMode ? DEFAULT_BEDROCK_PORT : 25565;

        if (address.contains(":")) {
            String[] split = address.split(":", 2);
            address = split[0];
            port = Integer.parseInt(split[1]);
        } else if (!bedrockMode) {
            // Only do SRV lookup for Java edition servers
            try {
                Record[] records = new Lookup("_minecraft._tcp." + address, Type.SRV).run();
                if (records != null) {
                    for (Record record : records) {
                        SRVRecord srv = (SRVRecord) record;
                        address = srv.getTarget().toString().replaceFirst("\\.$", "");
                        port = srv.getPort();
                    }
                }
            } catch (Exception e) {
                Log.warn("SRV lookup failed, using default port.");
            }
        }

        boolean realNicknames = cmd.hasOption('r');

        NickGenerator nickGen = new NickGenerator();

        // In Bedrock mode, always use the Floodgate prefix "." before nick
        String nickPrefix = cmd.getOptionValue('p', "");
        if (bedrockMode) {
            // Floodgate prefix must be first
            nickPrefix = FLOODGATE_PREFIX + nickPrefix;
        }

        if (cmd.hasOption("nicks")) {
            Log.info("Loading nicknames from specified file");
            int nicksCount = nickGen.loadFromFile(cmd.getOptionValue("nicks"));

            if (nicksCount == 0) {
                Log.error("No valid nicknames loaded");
                System.exit(1);
            }

            if (nicksCount < botCount) {
                Log.warn("Nickname count is lower than bot count!");
                Thread.sleep(3000);
            }
        } else {
            nickGen.setReal(realNicknames);
        }

        nickGen.setPrefix(nickPrefix);

        InetSocketAddress inetAddr = new InetSocketAddress(
            InetAddress.getByName(address).getHostAddress(),
            port
        );

        Log.info("IP:", inetAddr.getHostString());
        Log.info("Port: " + inetAddr.getPort());
        Log.info("Bot count: " + botCount);
        Log.info("Mode: " + (bedrockMode ? "Bedrock (Floodgate)" : "Java"));

        // Get and print server info (Java only — Bedrock ping uses different protocol)
        if (!bedrockMode) {
            try {
                ServerInfo serverInfo = new ServerInfo(inetAddr);
                serverInfo.requestInfo();
                ServerStatusInfo statusInfo = serverInfo.getStatusInfo();
                if (statusInfo != null) {
                    Log.info(
                            "Server version: "
                                    + statusInfo.getVersionInfo().getVersionName()
                                    + " (" + statusInfo.getVersionInfo().getProtocolVersion()
                                    + ")"
                    );
                    Log.info("Player Count: " + statusInfo.getPlayerInfo().getOnlinePlayers()
                            + " / " + statusInfo.getPlayerInfo().getMaxPlayers());
                    Log.info();
                } else {
                    Log.warn("Could not retrieve server status. Server may be offline or unreachable.");
                }
            } catch (Exception e) {
                Log.warn("Server ping failed: " + e.getMessage());
            }
        } else {
            Log.info("Skipping Java ping for Bedrock mode.");
            Log.info();
        }

        MinecraftProtocol sharedProtocol = null;
        if (cmd.hasOption("o")) {
            if (bedrockMode) {
                Log.warn("Online mode (-o) is not supported in Bedrock mode. Ignoring.");
            } else {
                Log.warn("Online mode enabled. The bot count will be set to 1.");
                botCount = 1;

                HttpClient httpClient = MinecraftAuth.createHttpClient();
                StepFullJavaSession.FullJavaSession javaSession =
                        MinecraftAuth.JAVA_DEVICE_CODE_LOGIN.getFromInput(
                                httpClient, new StepMsaDeviceCode.MsaDeviceCodeCallback(
                                        msaDeviceCode -> {
                                            Log.info("Authorize your Microsoft account on " + msaDeviceCode.getDirectVerificationUri());
                                            Log.info("Waiting for authorization.");
                                        }));

                Log.info("Logged in with username: " + javaSession.getMcProfile().getName());

                GameProfile gameProfile = new GameProfile(
                        javaSession.getMcProfile().getId(),
                        javaSession.getMcProfile().getName()
                );
                sharedProtocol = new MinecraftProtocol(
                        gameProfile,
                        javaSession.getMcProfile().getMcToken().getAccessToken()
                );
            }
        }

        final MinecraftProtocol onlineProtocol = sharedProtocol;

        new Thread(() -> {
            for (int i = 0; i < botCount; i++) {
                try {
                    ProxyInfo proxyInfo = null;
                    if (useProxies) {
                        InetSocketAddress proxySocket = proxies.get(proxyIndex);

                        if (!minimal) {
                            Log.info(
                                    "Using proxy: (" + proxyIndex + ")",
                                    proxySocket.getHostString() + ":" + proxySocket.getPort()
                            );
                        }

                        proxyInfo = new ProxyInfo(proxyType, proxySocket);

                        if (proxyIndex < (proxyCount - 1)) {
                            proxyIndex++;
                        } else {
                            proxyIndex = 0;
                        }
                    }

                    Bot bot;
                    if (onlineProtocol != null) {
                        bot = new Bot(onlineProtocol, inetAddr, proxyInfo);
                    } else {
                        bot = new Bot(new MinecraftProtocol(nickGen.nextNick()), inetAddr, proxyInfo);
                    }

                    bot.start();

                    if (!mostMinimal) bots.add(bot);

                    triedToConnect++;

                    if (isMainListenerMissing && !isMinimal()) {
                        isMainListenerMissing = false;
                        bot.registerMainListener();
                    }

                    if (i < botCount - 1) {
                        long delay = getRandomDelay();
                        Log.info("Waiting", delay + "", "ms");
                        Thread.sleep(delay);
                    }

                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }).start();

        if (cmd.hasOption("g")) {
            timer.scheduleAtFixedRate(new TimerTask() {
                @Override
                public void run() {
                    bots.forEach(Bot::fallDown);
                }
            }, 1000L, 500L);
        }

        if (cmd.hasOption("a")) {
            timer.scheduleAtFixedRate(new TimerTask() {
                @Override
                public void run() {
                    bots.forEach(Bot::antiAfk);
                }
            }, 2000L, 3000L);
        }

        Terminal terminal = TerminalBuilder.builder().build();
        LineReader lineReader = LineReaderBuilder.builder()
                .terminal(terminal)
                .parser(new org.jline.reader.impl.DefaultParser())
                .build();

        prompt = "ALL";

        while (true) {
            String line;
            try {
                line = lineReader.readLine();
            } catch (UserInterruptException e) {
                System.exit(0);
                break;
            }
            if (line.isEmpty()) {
                continue;
            }

            if (line.startsWith("!") || line.startsWith(".")) {
                String command = line.substring(1);
                String[] split = command.split(" ");
                String commandName = split[0];

                if (commandName.equalsIgnoreCase("control") || commandName.equalsIgnoreCase("ctrl")) {
                    if (split.length >= 2) {
                        controlledBots.clear();
                        int newBotCount = 0;

                        for (int i = 1; i < split.length; i++) {
                            String searchedName = split[i];
                            Bot bot = findBotByName(searchedName);

                            if (bot != null) {
                                controlledBots.add(bot);
                                newBotCount++;
                            } else {
                                Log.warn("Bot not found: " + searchedName);
                            }
                        }

                        if (newBotCount > 0) {
                            String botNames = controlledBots.stream()
                                    .map(Bot::getNickname)
                                    .collect(Collectors.joining(", "));

                            if (newBotCount == 1) {
                                Log.info("Now controlling 1 bot: " + botNames);
                            } else {
                                Log.info("Now controlling " + newBotCount + " bots: " + botNames);
                            }
                        } else {
                            Log.warn("No bots found.");
                        }
                    } else {
                        controlledBots.clear();
                        Log.info("No bots selected - now controlling all bots.");
                    }
                } else if (commandName.equalsIgnoreCase("list") || commandName.equalsIgnoreCase("ls")) {
                    Log.info("There are " + bots.size() + " bots connected:");
                    for (Bot bot : bots) {
                        Log.info(bot.getNickname(), bot.hasMainListener() ? "[MainListener]" : "");
                    }
                } else if (commandName.equalsIgnoreCase("leave") || commandName.equalsIgnoreCase("exit")) {
                    int limit = -1;
                    if (split.length >= 2) {
                        try {
                            limit = Integer.parseInt(split[1]);
                        } catch (NumberFormatException e) {
                            limit = 0;
                            Log.warn("Invalid limit.");
                        }
                    }

                    int i = 0;
                    if (!controlledBots.isEmpty()) {
                        Log.info("Disconnecting controlled bots.");
                        for (Bot bot : controlledBots) {
                            if (i++ == limit) break;
                            bot.disconnect();
                        }
                    } else {
                        Log.info("Disconnecting all bots.");
                        for (Bot bot : bots) {
                            if (i++ == limit) break;
                            bot.disconnect();
                        }
                    }
                } else {
                    Log.warn("Invalid command");
                }
            } else if (!controlledBots.isEmpty()) {
                controlledBots.forEach(bot -> bot.sendChat(line));
            } else {
                bots.forEach(bot -> bot.sendChat(line));
            }

            Thread.sleep(50);
        }
    }

    public static synchronized void renewMainListener() {
        bots.get(0).registerMainListener();
    }

    public static synchronized void removeBot(Bot bot) {
        bots.remove(bot);
        controlledBots.remove(bot);
        if (bot.hasMainListener()) {
            Log.info("Bot with MainListener removed");
            isMainListenerMissing = true;
        }
        if (!bots.isEmpty()) {
            if (isMainListenerMissing && !isMinimal()) {
                Log.info("Renewing MainListener");
                renewMainListener();
                isMainListenerMissing = false;
            }
        } else {
            if (triedToConnect == botCount) {
                Log.error("All bots disconnected, exiting");
                System.exit(0);
            }
        }
    }

    public static long getRandomDelay() {
        return random.nextInt(delayMax - delayMin) + delayMin;
    }

    public static boolean isMinimal() {
        return minimal;
    }

    public static Bot findBotByName(String text) {
        for (Bot bot : bots) {
            if (bot.getNickname().regionMatches(true, 0, text, 0, text.length())) {
                return bot;
            }
        }
        return null;
    }

    public static String getPrompt() {
        int count = controlledBots.size();
        if (count == 0) {
            return "ALL";
        } else if (count == 1) {
            return controlledBots.iterator().next().getNickname();
        } else {
            return count + " BOTS";
        }
    }
}
