package sk.gshow;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Giveaway panel and custom text, drawn over the game. */
public final class Hud {
    public static final int W = 178;

    public static int x() {
        int screen = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        return State.hudX < 0 ? screen - W - 6 : State.hudX;
    }

    public static void render(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        text(g, font);
        if (State.phase == State.Phase.JOINING) panel(g, font);
        if (Auction.live || !State.auctionWinner.isEmpty()) AuctionHud.render(g);
    }

    public static void text(GuiGraphicsExtractor g, Font font) {
        if (!State.showText || State.text.isBlank()) return;
        g.fill(State.textX - 4, State.textY - 4, State.textX + font.width(State.text) + 4, State.textY + 12, 0x99000000);
        g.text(font, State.text, State.textX, State.textY, 0xFFFFFFFF);
    }

    public static void panel(GuiGraphicsExtractor g, Font font) {
        int x = x(), y = State.hudY;
        List<String> names = new ArrayList<>(State.players.keySet());
        int shown = Math.min(7, names.size());
        int h = 82 + shown * 13 + (names.size() > shown ? 12 : 0);
        g.fill(x, y, x + W, y + h, 0xCC101828);
        g.fill(x, y, x + W, y + 2, 0xFF33B5E5);
        g.text(font, "GIVEAWAY", x + 6, y + 7, 0xFF33B5E5);
        String entries = "Entries: " + names.size();
        g.text(font, entries, x + W - 6 - font.width(entries), y + 7, 0xFFFFFFFF);

        boolean live = State.phase == State.Phase.JOINING;
        long left = live ? Math.max(0, (State.joinStart + State.seconds * 1000L - State.now() + 999) / 1000) : State.seconds;
        g.pose().pushMatrix();
        g.pose().translate(x + 6, y + 20);
        g.pose().scale(2f, 2f);
        g.text(font, (left / 60) + ":" + String.format("%02d", left % 60), 0, 0,
                left <= 10 ? 0xFFFF5555 : 0xFFFFFFFF);
        g.pose().popMatrix();

        boolean guess = State.game == State.GUESS;
        g.text(font, "Type in chat", x + 66, y + 20, 0xFF9AA0A6);
        g.text(font, guess ? "your guess!" : "!join <username>", x + 66, y + 31, 0xFFFF66CC);
        g.text(font, "Prize: " + State.prize, x + 6, y + 45, 0xFF55FFFF);

        int bar = live ? (int) ((W - 12) * Math.max(0, 1 - (State.now() - State.joinStart) / (State.seconds * 1000f))) : W - 12;
        g.fill(x + 6, y + 58, x + W - 6, y + 61, 0xFF2A2A38);
        g.fill(x + 6, y + 58, x + 6 + bar, y + 61, 0xFF33B5E5);

        for (int i = 0; i < shown; i++) {
            String name = names.get(names.size() - 1 - i);
            long age = (State.now() - State.players.get(name)) / 1000;
            String when = age < 3 ? "now" : age + "s";
            int slide = (int) Math.max(0, 30 - (State.now() - State.players.get(name)) / 8);
            int rowY = y + 68 + i * 13;
            g.fill(x + 4 + slide, rowY, x + 7 + slide, rowY + 7, Skins.color(name));
            g.text(font, name, x + 11 + slide, rowY + 1, 0xFFFFFFFF);
            g.text(font, when, x + W - 6 - font.width(when), rowY, 0xFF9AA0A6);
        }
        if (names.size() > shown) g.text(font, "+" + (names.size() - shown) + " more", x + 6, y + 70 + shown * 13, 0xFF9AA0A6);
    }
}
