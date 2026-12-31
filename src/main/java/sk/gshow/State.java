package sk.gshow;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Random;
import net.minecraft.client.Minecraft;

public final class State {
    public enum Phase { IDLE, JOINING, PLAYING, DONE }

    public static final String[] GAMES = {
        "Instant Draw", "Spin the Wheel", "Escape the Police", "Floor is Lava", "Boat Racing",
        "Horse Racing", "Balloon Racing", "Hide and Seek", "Meteor Shower", "TNT Rain",
        "Last to Stand", "Red Light Green Light", "Dalgona (Squid Game)", "Sumo", "Guess the Drawing",
        "Spleef", "Anvil Drop", "Lava Rising", "Block Shuffle", "Ice Boat Race", "Zombie Horde", "One Block"
    };
    public static final int GUESS = 14;

    public static Phase phase = Phase.IDLE;
    public static int game, seconds = 60;
    public static String prize = "Elytra", twitch = "", youtubeVideo = "", youtubeKey = "", word = "";
    public static String text = "", winner = "", auctionWinner = "";
    public static boolean showText = false;
    public static int hudX = -1, hudY = 6, textX = 10, textY = 40;
    public static long joinStart, playStart, doneAt, seed;

    /** name -> time joined */
    public static final Map<String, Long> players = new LinkedHashMap<>();
    /** players shown in the animation; the winner is always the last one standing */
    public static final List<String> cast = new ArrayList<>();
    /** strokes of the drawing: each point is {x, y, newStroke} on a 300x170 canvas */
    public static final List<int[]> strokes = new ArrayList<>();
    private static final Random RANDOM = new Random();

    public static long now() { return System.currentTimeMillis(); }

    public static long playMillis() { return game == 0 ? 3000 : 16000; }

    public static float progress() {
        if (phase == Phase.DONE) return 1;
        if (phase != Phase.PLAYING) return 0;
        return Math.min(1f, (now() - playStart) / (float) playMillis());
    }

    public static void start() {
        players.clear();
        cast.clear();
        winner = "";
        joinStart = now();
        phase = Phase.JOINING;
        save();
    }

    /** One entry per viewer: the same person joining twice never counts twice. */
    public static synchronized boolean join(String name) {
        String clean = name == null ? "" : name.trim();
        if (phase != Phase.JOINING || clean.isEmpty()) return false;
        String key = key(clean);
        // a Minecraft nick and a Twitch nick of the same person must not both count
        for (String existing : players.keySet()) {
            if (key(existing).equals(key)) {
                alias(existing, clean);
                return false;
            }
        }
        players.put(clean, now());
        return true;
    }

    /** Lower case, so MarexoOO and marexooo are one and the same viewer. */
    private static String key(String name) {
        String k = name.toLowerCase().replaceAll("[^a-z0-9_]", "");
        for (String[] known : KNOWN_ALIASES) {
            if (k.equals(known[0]) || k.equals(known[1])) return known[0];
        }
        return k;
    }

    private static void alias(String existing, String other) {
        // remember that these two are one person, for the heads
        Skins.link(existing, other);
        Skins.get(other);
    }

    /** Pairs of names that belong to the same person. marexooo -> marexooo / marek. */
    private static final String[][] KNOWN_ALIASES = {{"marexooo", "marek"}};

    /** One chat message from any platform. */
    public static void chat(String user, String message) {
        String m = message.trim();
        if (phase != Phase.JOINING) return;
        if (game == GUESS) {
            players.putIfAbsent(user, now());
            if (!word.isBlank() && m.equalsIgnoreCase(word.trim())) {
                winner = user;
                phase = Phase.DONE;
                doneAt = now();
            }
            return;
        }
        if (Auction.chat(user, m)) return;
        String[] parts = m.split("\\s+");
        if (!parts[0].equalsIgnoreCase("!join")) return;
        boolean hasName = parts.length > 1 && parts[1].matches("[.]?[A-Za-z0-9_]{3,16}");
        join(hasName ? parts[1] : user);
    }

    public static void draw() {
        if (players.isEmpty()) { phase = Phase.IDLE; return; }
        List<String> all = new ArrayList<>(players.keySet());
        Collections.shuffle(all, RANDOM);
        winner = all.get(0);
        cast.clear();
        cast.addAll(all.subList(0, Math.min(all.size(), 24)));
        Collections.shuffle(cast, RANDOM);
        seed = RANDOM.nextLong();
        playStart = now();
        phase = Phase.PLAYING;
    }

    public static void stop() {
        phase = Phase.IDLE;
        players.clear();
    }

    /** Returns true when the full screen show has to open. */
    public static boolean tick() {
        if (phase == Phase.JOINING) {
            if (now() - joinStart >= seconds * 1000L) {
                if (game == GUESS) { phase = Phase.IDLE; return false; }
                draw();
                return phase == Phase.PLAYING;
            }
        } else if (phase == Phase.PLAYING && now() - playStart >= playMillis()) {
            phase = Phase.DONE;
            doneAt = now();
        }
        return false;
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("giveawayshow.properties");
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("game", "" + game);
        p.setProperty("seconds", "" + seconds);
        p.setProperty("prize", prize);
        p.setProperty("twitch", twitch);
        p.setProperty("youtubeVideo", youtubeVideo);
        p.setProperty("youtubeKey", youtubeKey);
        p.setProperty("text", text);
        p.setProperty("showText", "" + showText);
        p.setProperty("hudX", "" + hudX);
        p.setProperty("hudY", "" + hudY);
        p.setProperty("textX", "" + textX);
        p.setProperty("textY", "" + textY);
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "Giveaway Show");
        } catch (Exception ignored) {
        }
    }

    public static void load() {
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
        } catch (Exception e) {
            return;
        }
        game = Math.floorMod(number(p, "game", 0), GAMES.length);
        seconds = number(p, "seconds", 60);
        prize = p.getProperty("prize", prize);
        twitch = p.getProperty("twitch", "");
        youtubeVideo = p.getProperty("youtubeVideo", "");
        youtubeKey = p.getProperty("youtubeKey", "");
        text = p.getProperty("text", "");
        showText = Boolean.parseBoolean(p.getProperty("showText", "false"));
        hudX = number(p, "hudX", -1);
        hudY = number(p, "hudY", 6);
        textX = number(p, "textX", 10);
        textY = number(p, "textY", 40);
    }

    private static int number(Properties p, String key, int fallback) {
        try {
            return Integer.parseInt(p.getProperty(key, "" + fallback));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
