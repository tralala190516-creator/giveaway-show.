package sk.gshow;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Pick a block (with search), set the minimum price and the timer. */
public class AuctionScreen extends Screen {
    private static int scroll;

    public AuctionScreen() { super(Component.literal("Auction")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        int cx = width / 2;
        field(cx - 154, 6, 200, Auction.search, v -> {
            Auction.search = v;
            scroll = 0;
            rebuildWidgets();
        });
        button("Min: " + Auction.money(Auction.minPrice), cx + 50, 6, 78, () -> {
            Auction.minPrice = Auction.minPrice >= 100_000_000L ? 100_000L : Auction.minPrice * 10;
            State.save();
            rebuildWidgets();
        });
        button("Time: " + Auction.seconds + "s", cx + 132, 6, 78, () -> {
            Auction.seconds = Auction.seconds >= 600 ? 30 : Auction.seconds + 30;
            State.save();
            rebuildWidgets();
        });

        List<String> list = Auction.matches();
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 3; col++) {
                int index = scroll * 3 + row * 3 + col;
                if (index >= list.size()) break;
                final String block = list.get(index);
                String label = (block.equals(Auction.item) ? "> " : "") + block;
                button(label, cx - 154 + col * 104, 32 + row * 20, 100,
                        () -> { Auction.item = block; rebuildWidgets(); });
            }
        }
        button("Scroll up", cx - 154, 156, 100, () -> { if (scroll > 0) { scroll--; rebuildWidgets(); } });
        button("Scroll down", cx - 50, 156, 100, () -> {
            if (scroll * 3 + 18 < list.size()) { scroll++; rebuildWidgets(); }
        });
        button("START AUCTION", cx + 54, 156, 100, () -> {
            Auction.start();
            minecraft.gui.setScreen(new AuctionLiveScreen());
        });
        button("Back", cx - 154, 180, 100, () -> minecraft.gui.setScreen(new MenuScreen()));
        button("Stop", cx + 54, 180, 100, Auction::stop);
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 18).build());
    }

    private void field(int x, int y, int w, String value, java.util.function.Consumer<String> save) {
        EditBox box = new EditBox(font, x, y, w, 18, Component.empty());
        box.setMaxLength(40);
        box.setValue(value);
        box.setResponder(save);
        addRenderableWidget(box);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        g.centeredText(font, "AUCTION - pick the block you are selling", width / 2, -6, 0xFFFFD700);
        g.text(font, "Block: " + Auction.item, width / 2 - 154, 178, 0xFFFFFFFF);
        if (Auction.live) g.centeredText(font, "An auction is already running", width / 2, 202, 0xFFFF5555);
    }
}
