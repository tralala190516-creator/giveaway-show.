package sk.gshow;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Player heads: downloaded once, then read from disk. */
public final class Skins {
    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Map<String, Identifier> READY = new HashMap<>();
    private static final Map<String, Boolean> LOADING = new HashMap<>();
    /** Bundled heads: name -> file in assets/gshow/skin/name.png */
    private static final String[] BUNDLED = {"marexooo"};
    /** Vygenerovana hlava Marexooo, kreslena do modu. */
    public static final Identifier HERO = Identifier.fromNamespaceAndPath("gshow", "textures/marexooo.png");

    private Skins() { }

    public static void warm() {
        for (String name : BUNDLED) {
            if (!READY.containsKey(name)) register(name, "/assets/gshow/skin/" + name + ".png");
        }
    }

    /** Ready head, or null while it is still loading. */
    public static Identifier get(String name) {
        String key = name.toLowerCase();
        if (READY.containsKey(key)) return READY.get(key);
        if (LOADING.containsKey(key)) return null;
        for (String bundled : BUNDLED) {
            if (bundled.equals(key)) register(key, "/assets/gshow/skin/" + key + ".png");
            if (READY.containsKey(key)) return READY.get(key);
        }
        Path cached = skinDir().resolve(key + ".png");
        if (Files.isRegularFile(cached)) {
            try {
                NativeImage img = NativeImage.read(Files.readAllBytes(cached));
                registerImage(key, head(img));
                return READY.get(key);
            } catch (Exception e) {
                // pokazeny subor, skusime ho stiahnut znova
            }
        }
        LOADING.put(key, Boolean.TRUE);
        POOL.submit(() -> {
            try {
                byte[] uuid = uuid(name);
                byte[] png = uuid == null ? null : skin(uuid);
                if (png != null) {
                    Files.createDirectories(skinDir());
                    Files.write(cached, png);
                    NativeImage full = NativeImage.read(new ByteArrayInputStream(png));
                    NativeImage face = head(full);
                    Minecraft.getInstance().execute(() -> registerImage(key, face));
                }
            } catch (Exception e) {
                // offline: meno zostane bez hlavy
            } finally {
                LOADING.remove(key);
            }
        });
        return null;
    }

    /** Draws the head, or a coloured square when the skin is not here yet. */
    public static void head(GuiGraphicsExtractor g, String name, int x, int y, int size) {
        Identifier id = get(name);
        if (id == null) {
            // not downloaded yet: a dark square, never a coloured one
            g.fill(x, y, x + size, y + size, 0xFF2A2F3A);
            g.fill(x, y, x + size, y + 1, 0xFF3C4453);
            g.centeredText(Minecraft.getInstance().font, "?", x + size / 2, y + size / 2 - 4, 0xFF9AA0A6);
            return;
        }
        g.blit(id, x, y, 0, 0, size, size, 8, 8);
    }

    /** Remembers that a chat name and a Minecraft name are the same person. */
    public static void link(String a, String b) {
        if (a == null || b == null || a.equals(b)) return;
        ALIASES.put(b.toLowerCase(), a.toLowerCase());
        ALIASES.put(a.toLowerCase(), b.toLowerCase());
    }

    /** The head of a linked name, so both names show the same face. */
    public static String resolve(String name) {
        return ALIASES.getOrDefault(name.toLowerCase(), name);
    }

    private static final Map<String, String> ALIASES = new HashMap<>();

    public static int color(String name) {
        int h = Math.abs(name.hashCode());
        return 0xFF000000 | ((70 + (h & 0x7F)) << 16) | ((70 + ((h >> 8) & 0x7F)) << 8) | (70 + ((h >> 16) & 0x7F));
    }

    private static Path skinDir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("gshow").resolve("skins");
    }

    /** Cuts (8,8) 8x8 from the skin and lays the hat layer over it. */
    private static NativeImage head(NativeImage skin) {
        NativeImage out = new NativeImage(8, 8, true);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int face = skin.getPixel(x + 8, y + 8);
                int hat = skin.getPixel(x + 40, y + 8);
                // pixel vracia farbu v ARGB, priehladnost je v hornej osmici bitov
                int alpha = (hat >>> 24) & 0xFF;
                out.setPixel(x, y, alpha > 10 ? hat : face);
            }
        }
        return out;
    }

    private static void register(String key, String resource) {
        try (InputStream in = Skins.class.getResourceAsStream(resource)) {
            if (in == null) return;
            registerImage(key, NativeImage.read(in));
        } catch (Exception e) {
            // bez vlastnej hlavy
        }
    }

    private static void registerImage(String key, NativeImage image) {
        try {
            Identifier id = Identifier.fromNamespaceAndPath("gshow", "head/" + key);
            Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
            READY.put(key, id);
        } catch (Exception e) {
            READY.put(key, null);
        }
    }

    private static byte[] uuid(String name) throws IOException {
        HttpURLConnection c = open("https://api.mojang.com/users/profiles/minecraft/" + name);
        if (c.getResponseCode() != 200) return null;
        JsonObject json = JsonParser.parseString(
                new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        String hex = json.get("id").getAsString();
        byte[] out = new byte[hex.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    private static byte[] skin(byte[] uuid) throws IOException {
        StringBuilder hex = new StringBuilder();
        for (byte b : uuid) hex.append(String.format("%02x", b));
        HttpURLConnection c = open("https://sessionserver.mojang.com/session/minecraft/profile/" + hex);
        if (c.getResponseCode() != 200) return null;
        JsonObject json = JsonParser.parseString(
                new String(c.getInputStream().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        String value = json.getAsJsonArray("properties").get(0).getAsJsonObject().get("value").getAsString();
        String decoded = new String(Base64.getDecoder().decode(value), StandardCharsets.UTF_8);
        String url = JsonParser.parseString(decoded).getAsJsonObject()
                .getAsJsonObject("textures").getAsJsonObject("SKIN").get("url").getAsString();
        HttpURLConnection skin = open(url);
        if (skin.getResponseCode() != 200) return null;
        try (InputStream in = skin.getInputStream()) {
            return in.readAllBytes();
        }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setConnectTimeout(4000);
        c.setReadTimeout(4000);
        return c;
    }
}
