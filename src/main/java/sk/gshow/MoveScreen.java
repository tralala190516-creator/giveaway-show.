package sk.gshow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the giveaway panel and your text with the mouse. */
public class MoveScreen extends Screen {
    private int dragging;
    private int offsetX, offsetY;

    public MoveScreen() { super(Component.literal("Move HUD")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int mx = (int) event.x(), my = (int) event.y();
        if (mx >= Hud.x() && mx <= Hud.x() + Hud.W && my >= State.hudY && my <= State.hudY + 90) {
            dragging = 1;
            offsetX = mx - Hud.x();
            offsetY = my - State.hudY;
            return true;
        }
        if (mx >= State.textX - 4 && mx <= State.textX + font.width(State.text) + 4
                && my >= State.textY - 4 && my <= State.textY + 12) {
            dragging = 2;
            offsetX = mx - State.textX;
            offsetY = my - State.textY;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        int x = (int) event.x() - offsetX, y = (int) event.y() - offsetY;
        if (dragging == 1) {
            State.hudX = Math.max(0, x);
            State.hudY = Math.max(0, y);
        } else if (dragging == 2) {
            State.textX = x;
            State.textY = y;
        }
        return dragging != 0 || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragging = 0;
        State.save();
        return super.mouseReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        Hud.panel(g, font);
        Hud.text(g, font);
        g.centeredText(font, "Drag with the mouse, ESC to save", width / 2, height - 20, 0xFFFFD700);
    }
}
