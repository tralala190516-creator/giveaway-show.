package sk.gshow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The auction itself, shown over the game and on its own screen. */
public class AuctionLiveScreen extends Screen {
    public AuctionLiveScreen() { super(Component.literal("Auction")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Stop auction"), b -> {
            Auction.stop();
            minecraft.gui.setScreen(new MenuScreen());
        }).bounds(width / 2 - 50, height - 30, 100, 18).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        AuctionHud.renderCard(g, font, width / 2 - 150, height / 2 - 70, 300);
        g.centeredText(font, "Chat: !bid <amount>   -   !buy to take it now", width / 2, height / 2 + 78, 0xFFAAAAAA);
    }
}
