package sk.gshow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Draw with the mouse; chat guesses the word. */
public class CanvasScreen extends Screen {
    private static final int CW = 300, CH = 170;
    private static int color = 0xFF000000;
    private static final int[] COLORS = {0xFF000000, 0xFFE03030, 0xFF30A030, 0xFF3060E0, 0xFFE0C020, 0xFF8B5A2B};
    private static final String[] NAMES = {"Black", "Red", "Green", "Blue", "Yellow", "Brown"};

    public CanvasScreen() { super(Component.literal("Guess the Drawing")); }

    @Override
    public boolean isPauseScreen() { return false; }

    private int left() { return Math.max(0, (width - CW) / 2); }

    @Override
    protected void init() {
        for (int i = 0; i < COLORS.length; i++) {
            final int index = i;
            addRenderableWidget(Button.builder(Component.literal(NAMES[i]), b -> color = COLORS[index])
                    .bounds(left() + i * 43, CH + 32, 42, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Clear"), b -> State.strokes.clear())
                .bounds(left() + 258, CH + 32, 42, 18).build());
    }

    private boolean add(double mx, double my, int newStroke) {
        int x = (int) mx - left(), y = (int) my - 26;
        if (x < 0 || y < 0 || x >= CW || y >= CH) return false;
        State.strokes.add(new int[] {x, y, newStroke, color});
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (add(event.x(), event.y(), 1)) return true;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (add(event.x(), event.y(), 0)) return true;
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int l = left();
        g.fill(l, 26, l + CW, 26 + CH, 0xFFF4F4F4);
        int[] last = null;
        for (int[] p : State.strokes) {
            int steps = last == null || p[2] == 1 ? 0 : Math.max(Math.abs(p[0] - last[0]), Math.abs(p[1] - last[1]));
            for (int s = 0; s <= steps; s++) {
                int x = steps == 0 ? p[0] : last[0] + (p[0] - last[0]) * s / steps;
                int y = steps == 0 ? p[1] : last[1] + (p[1] - last[1]) * s / steps;
                g.fill(l + x - 1, 26 + y - 1, l + x + 2, 26 + y + 2, p[3]);
            }
            last = p;
        }
        String title = State.phase == State.Phase.DONE ? State.winner + " guessed it: " + State.word
                : "GUESS THE DRAWING - type your guess in chat";
        g.centeredText(font, title, width / 2, 10, 0xFFFFD700);
    }
}
