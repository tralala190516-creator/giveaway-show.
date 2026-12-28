package sk.gshow;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.Socket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import javax.net.ssl.SSLSocketFactory;
import net.minecraft.client.Minecraft;

/** Read only chat: Twitch (anonymous) and YouTube (official API with your own key). */
public final class Chat {
    public static volatile String twitchStatus = "Twitch: not connected";
    public static volatile String youtubeStatus = "YouTube: not connected";
    private static volatile int twitchSession, youtubeSession;
    private static volatile Socket socket;

    private static void deliver(String user, String message) {
        Minecraft.getInstance().execute(() -> State.chat(user, message));
    }

    private static void thread(Runnable r) {
        Thread t = new Thread(r, "gshow-chat");
        t.setDaemon(true);
        t.start();
    }

    public static void twitch(String channel) {
        String name = channel.trim().toLowerCase().replaceAll("[^a-z0-9_]", "");
        if (name.isEmpty()) { twitchStatus = "Twitch: type your channel name"; return; }
        int my = ++twitchSession;
        try { if (socket != null) socket.close(); } catch (Exception ignored) { }
        twitchStatus = "Twitch: connecting...";
        thread(() -> {
            try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
                socket = s;
                BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
                Writer out = new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8);
                out.write("NICK justinfan" + (10000 + (int) (Math.random() * 80000)) + "\r\nJOIN #" + name + "\r\n");
                out.flush();
                String line;
                while (my == twitchSession && (line = in.readLine()) != null) {
                    if (line.startsWith("PING")) { out.write("PONG :tmi.twitch.tv\r\n"); out.flush(); continue; }
                    if (line.contains(" JOIN #")) twitchStatus = "Twitch: connected to " + name;
                    int msg = line.indexOf(" PRIVMSG #");
                    int bang = line.indexOf('!');
                    int body = msg < 0 ? -1 : line.indexOf(" :", msg);
                    if (body < 0 || bang < 1) continue;
                    deliver(line.substring(1, bang), line.substring(body + 2));
                }
                if (my == twitchSession) twitchStatus = "Twitch: disconnected";
            } catch (Exception e) {
                if (my == twitchSession) twitchStatus = "Twitch: connection error";
            }
        });
    }

    private static JsonObject get(HttpClient client, String url) throws Exception {
        HttpResponse<String> r = client.send(HttpRequest.newBuilder(URI.create(url)).build(),
                HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("HTTP " + r.statusCode());
        return JsonParser.parseString(r.body()).getAsJsonObject();
    }

    public static void youtube(String video, String key) {
        String id = video.trim();
        if (id.contains("v=")) id = id.substring(id.indexOf("v=") + 2);
        else if (id.contains("/")) id = id.substring(id.lastIndexOf('/') + 1);
        id = id.split("[&?]")[0];
        if (id.isEmpty() || key.isBlank()) { youtubeStatus = "YouTube: need video link and API key"; return; }
        int my = ++youtubeSession;
        String videoId = id;
        youtubeStatus = "YouTube: connecting...";
        thread(() -> {
            try {
                HttpClient client = HttpClient.newHttpClient();
                String k = URLEncoder.encode(key.trim(), StandardCharsets.UTF_8);
                JsonObject v = get(client, "https://www.googleapis.com/youtube/v3/videos?part=liveStreamingDetails&id="
                        + URLEncoder.encode(videoId, StandardCharsets.UTF_8) + "&key=" + k);
                String chatId = v.getAsJsonArray("items").get(0).getAsJsonObject()
                        .getAsJsonObject("liveStreamingDetails").get("activeLiveChatId").getAsString();
                youtubeStatus = "YouTube: connected";
                Instant since = Instant.now();
                String page = "";
                while (my == youtubeSession) {
                    // only ask YouTube while a giveaway is open, the daily quota is limited
                    if (State.phase != State.Phase.JOINING) { Thread.sleep(500); continue; }
                    JsonObject data = get(client, "https://www.googleapis.com/youtube/v3/liveChat/messages?part=snippet,authorDetails&liveChatId="
                            + URLEncoder.encode(chatId, StandardCharsets.UTF_8) + "&key=" + k
                            + (page.isEmpty() ? "" : "&pageToken=" + page));
                    if (data.has("nextPageToken")) page = data.get("nextPageToken").getAsString();
                    for (JsonElement item : data.getAsJsonArray("items")) {
                        JsonObject snippet = item.getAsJsonObject().getAsJsonObject("snippet");
                        if (!snippet.has("displayMessage")) continue;
                        if (Instant.parse(snippet.get("publishedAt").getAsString()).isBefore(since)) continue;
                        deliver(item.getAsJsonObject().getAsJsonObject("authorDetails").get("displayName").getAsString(),
                                snippet.get("displayMessage").getAsString());
                    }
                    Thread.sleep(6000);
                }
            } catch (Exception e) {
                if (my == youtubeSession) youtubeStatus = "YouTube: error (check link, key, and that you are live)";
            }
        });
    }
}
