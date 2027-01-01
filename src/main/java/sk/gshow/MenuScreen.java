package sk.gshow;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private static int tab;
    private String manual = "";

    public MenuScreen() { super(Component.literal("Giveaway Show")); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    protected void init() {
        int cx = width / 2;
        button("Giveaways", cx - 154, 4, 100, () -> { tab = 0; rebuildWidgets(); });
        button("Tools", cx - 50, 4, 100, () -> { tab = 1; rebuildWidgets(); });
        button("Text to Screen", cx + 54, 4, 100, () -> { tab = 2; rebuildWidgets(); });
        button("Auction", cx - 258, 4, 100, () -> minecraft.gui.setScreen(new AuctionScreen()));
        if (tab == 0) {
            int rows = (State.GAMES.length + 2) / 3;
            for (int i = 0; i < State.GAMES.length; i++) {
                final int index = i;
                button((i == State.game ? "> " : "") + State.GAMES[i], cx - 154 + (i % 3) * 104, 28 + (i / 3) * 20, 100,
                        () -> { State.game = index; rebuildWidgets(); });
            }
            // ovladanie az pod vsetkymi hrami
            int y1 = 28 + rows * 20 + 10;
            int y2 = y1 + 24;
            int y3 = y2 + 24;
            field(cx - 104, y1, 130, State.prize, v -> State.prize = v);
            button("Time: " + State.seconds + "s", cx + 30, y1, 60, () -> {
                State.seconds = State.seconds >= 300 ? 15 : State.seconds + 15;
                rebuildWidgets();
            });
            button("START", cx + 94, y1, 60, () -> {
                State.start();
                minecraft.gui.setScreen(State.game == State.GUESS ? new CanvasScreen() : null);
            });
            field(cx - 104, y2, 130, manual, v -> manual = v);
            button("Add player", cx + 30, y2, 60, () -> { State.join(manual.trim()); rebuildWidgets(); });
            button("Draw now", cx + 94, y2, 60, () -> {
                if (State.phase == State.Phase.JOINING && State.game != State.GUESS) {
                    State.draw();
                    Arena.build();
                    minecraft.gui.setScreen(new ShowScreen());
                }
            });
            if (State.game == State.GUESS) {
                field(cx - 104, y3, 130, State.word, v -> State.word = v);
                button("Canvas", cx + 30, y3, 60, () -> minecraft.gui.setScreen(new CanvasScreen()));
            }
            button("Cancel", cx + 94, y3, 60, State::stop);
        } else if (tab == 1) {
            field(cx - 60, 32, 130, State.twitch, v -> State.twitch = v);
            button("Connect Twitch", cx + 74, 32, 100, () -> { Chat.twitch(State.twitch); State.save(); });
            field(cx - 60, 60, 130, State.youtubeVideo, v -> State.youtubeVideo = v);
            button("Paste API key", cx - 60, 84, 130, () -> {
                State.youtubeKey = minecraft.keyboardHandler.getClipboard().trim();
                State.save();
            });
            button("Connect YouTube", cx + 74, 60, 100, () -> {
                Chat.youtube(State.youtubeVideo, State.youtubeKey);
                State.save();
            });
            button("Move HUD", cx - 60, 116, 130, () -> minecraft.gui.setScreen(new MoveScreen()));
        } else {
            field(cx - 154, 40, 308, State.text, v -> State.text = v);
            button("Show: " + (State.showText ? "ON" : "OFF"), cx - 154, 66, 150, () -> {
                State.showText = !State.showText;
                State.save();
                rebuildWidgets();
            });
            button("Move HUD", cx + 4, 66, 150, () -> minecraft.gui.setScreen(new MoveScreen()));
        }
    }

    private void button(String label, int x, int y, int bw, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, bw, 18).build());
    }

    private void field(int x, int y, int bw, String value, java.util.function.Consumer<String> save) {
        EditBox box = new EditBox(font, x, y, bw, 18, Component.empty());
        box.setMaxLength(100);
        box.setValue(value);
        box.setResponder(save);
        addRenderableWidget(box);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        int cx = width / 2;
        // hlavicka modu: vygenerovana hlava Marexooo
        g.blit(Skins.HERO, cx - 178, 30, 0, 0, 22, 22, 22, 22);
        g.text(font, "SHOW LIVE", cx - 150, 37, 0xFFFFD700);
        if (tab == 0) {
            int rows = (State.GAMES.length + 2) / 3;
            int y1 = 28 + rows * 20 + 10;
            g.text(font, "Prize", cx - 150, y1 + 5, 0xFFFFFFFF);
            g.text(font, "Name", cx - 150, y1 + 29, 0xFFFFFFFF);
            if (State.game == State.GUESS) g.text(font, "Word", cx - 150, y1 + 53, 0xFFFFFFFF);
        } else if (tab == 1) {
            g.text(font, "Channel", cx - 154, 37, 0xFFFFFFFF);
            g.text(font, "YT live link", cx - 154, 65, 0xFFFFFFFF);
            g.text(font, State.youtubeKey.isEmpty() ? "no key yet" : "key saved (hidden)", cx + 74, 89, 0xFFAAAAAA);
            g.centeredText(font, Chat.twitchStatus, cx, 142, 0xFF55FF55);
            g.centeredText(font, Chat.youtubeStatus, cx, 155, 0xFF55FF55);
            g.centeredText(font, "TikTok: no official chat API - use Add player", cx, 168, 0xFFAAAAAA);
        }
    }

    @Override
    public void onClose() {
        State.save();
        super.onClose();
    }
}
