package sk.gshow;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The auction card: item, timer, top bid and the bidder. */
public final class AuctionHud {
    private AuctionHud() { }

    public static void render(GuiGraphicsExtractor g) {
        Font font = Minecraft.getInstance().font;
        int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        renderCard(g, font, w - 210, State.hudY, 200);
    }

    public static void renderCard(GuiGraphicsExtractor g, Font font, int x, int y, int w) {
        boolean running = Auction.live;
        long left = Auction.secondsLeft();
        long total = Math.max(1, Auction.seconds) * 1000L;
        float p = running ? Auction.progress() : 1f;

        g.fill(x, y, x + w, y + 62, 0xCC101828);
        g.fill(x, y, x + w, y + 2, 0xFFFFC107);
        g.text(font, "AUCTION", x + 6, y + 7, 0xFFFFC107);
        String state = running ? "LIVE" : (State.auctionWinner.isEmpty() ? "READY" : "SOLD");
        g.text(font, state, x + w - 6 - font.width(state), y + 7, running ? 0xFFFF5555 : 0xFF55FF55);

        g.text(font, Auction.item, x + 6, y + 21, 0xFFFFFFFF);
        g.text(font, "min " + Auction.money(Auction.minPrice) + "  -  " + Auction.money(total / 1000),
                x + 6, y + 32, 0xFF9AA0A6);

        String clock = running ? (left / 60) + ":" + String.format("%02d", left % 60) : "-:--";
        g.text(font, clock, x + 6, y + 45, running && left <= 10 ? 0xFFFF5555 : 0xFFFFFFFF);

        String top = Auction.topBidder.isEmpty()
                ? "no bids yet"
                : Auction.money(Auction.topBid) + "  " + Auction.topBidder;
        g.text(font, top, x + 52, y + 45, 0xFFFFD700);
        if (!Auction.topBidder.isEmpty()) Skins.head(g, Skins.resolve(Auction.topBidder), x + w - 20, y + 43, 12);

        int bar = (int) ((w - 12) * p);
        g.fill(x + 6, y + 58, x + w - 6, y + 60, 0xFF2A2A38);
        g.fill(x + 6, y + 58, x + 6 + bar, y + 60, 0xFFFFC107);
    }
}
