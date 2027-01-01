package sk.gshow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ShowScreen extends Screen {
    public ShowScreen() { super(Component.literal("Giveaway Show")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        if (State.game == State.GUESS) g.fill(0, 0, width, height, 0xEE0D0F1A);
        else Games.render(g, font, width, height);
        if (State.phase != State.Phase.DONE) return;
        long since = State.now() - State.doneAt;
        for (int i = 0; i < 120; i++) {
            int x = (int) Math.floorMod(i * 7919L, (long) width);
            int y = (int) Math.floorMod(i * 104729L + since / (6 + i % 5), (long) height);
            g.fill(x, y, x + 3, y + 5, 0xFF000000 | (i * 2654435) | 0x505050);
        }
        float pop = Math.min(1f, since / 400f);
        float scale = 1 + 2 * pop + (float) Math.sin(since / 150.0) * 0.1f;
        g.fill(0, height / 2 - 34, width, height / 2 + 34, 0xDD000000);
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 16);
        g.pose().scale(scale, scale);
        g.centeredText(font, State.winner, 0, 0, (since / 200) % 2 == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
        g.pose().popMatrix();
        g.blit(Skins.HERO, width / 2 - 44, height / 2 + 22, 0, 0, 20, 20, 20, 20);
        g.centeredText(font, "WINS " + State.prize + "!", width / 2 + 12, height / 2 + 28, 0xFF55FF55);
        g.centeredText(font, "Press ESC to close, K to reopen", width / 2, height - 12, 0xFF777777);
    }

    @Override
    public void onClose() {
        Arena.clear();
        if (State.phase == State.Phase.DONE) State.phase = State.Phase.IDLE;
        super.onClose();
    }
}
