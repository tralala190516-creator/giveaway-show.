package sk.gshow;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Full screen animations. Every player is an actor: a head from the skin with a body,
 * that walks, dodges and falls. The winner is already drawn; the others drop out one by one.
 */
public final class Games {
    private static GuiGraphicsExtractor g;
    private static Font font;
    private static int w, h;
    private static final int ACTOR_H = 26;

    private static int rnd(int n, long salt) {
        long x = (State.seed + salt) * 0x9E3779B97F4A7C15L;
        x ^= x >>> 31;
        return (int) Math.floorMod(x, Math.max(1, n));
    }

    /** Order of elimination: 0 goes first, the winner gets the highest number. */
    private static int rank(int i) {
        int win = State.cast.indexOf(State.winner);
        if (i == win) return State.cast.size() - 1;
        return i < win ? i : i - 1;
    }

    private static float outAt(int i) {
        return 0.12f + 0.78f * (rank(i) + 1) / Math.max(1, State.cast.size());
    }

    private static boolean out(int i, float t) {
        return !State.cast.get(i).equals(State.winner) && t >= outAt(i);
    }

    /** One actor: head from the skin, coloured body, two legs that move. */
    private static void actor(int x, int y, String name, boolean dead, long phase) {
        int skin = Skins.color(name);
        int stride = dead ? 0 : (int) Math.abs(Math.sin(phase / 120.0)) * 3;
        // shadow on the ground
        g.fill(x - 7, y - 1, x + 7, y + 2, 0x66000000);
        // legs
        g.fill(x - 5, y - 8, x - 1, y, skin);
        g.fill(x + 1, y - 8 + stride, x + 5, y - 8 + 8, skin);
        // arms
        g.fill(x - 10, y - 24, x - 6, y - 12, skin);
        g.fill(x + 6, y - 24, x + 10, y - 12, skin);
        // body
        g.fill(x - 6, y - 24, x + 6, y - 8, 0xFF000000 | (skin & 0x7F7F7F) | 0x505050);
        // head
        Skins.head(g, Skins.resolve(name), x - 6, y - 38, 12);
        if (dead) {
            g.fill(x - 8, y - 40, x + 8, y, 0x88FF3333);
            g.centeredText(font, "x", x, y - 34, 0xFFFFFFFF);
        }
        g.centeredText(font, name, x, y + 3, dead ? 0xFF888888 : 0xFFFFFFFF);
    }

    private static int gridX(int i) {
        int cols = Math.min(6, State.cast.size());
        return w / 2 - (cols - 1) * 45 + (i % 6) * 90;
    }

    private static int gridY(int i) {
        return 96 + (i / 6) * 52;
    }

    public static void render(GuiGraphicsExtractor graphics, Font f, int width, int height) {
        g = graphics; font = f; w = width; h = height;
        float t = State.progress();
        long ms = State.now();
        g.fill(0, 0, w, h, 0xEE0D0F1A);
        back(t, ms);
        g.centeredText(font, State.GAMES[State.game].toUpperCase(), w / 2, 10, 0xFFFFD700);
        g.centeredText(font, "Prize: " + State.prize, w / 2, 24, 0xFF55FFFF);
        if (State.cast.isEmpty()) return;
        switch (State.game) {
            case 0 -> g.centeredText(font, State.cast.get((int) (ms / 80 % State.cast.size())), w / 2, h / 2, 0xFFFFFFFF);
            case 1 -> wheel(t, ms);
            case 4, 5, 6 -> race(t, ms);
            default -> arena(t, ms);
        }
        int alive = 0;
        for (int i = 0; i < State.cast.size(); i++) if (!out(i, t)) alive++;
        g.centeredText(font, "Alive: " + alive + " / " + State.cast.size(), w / 2, h - 14, 0xFFFFFFFF);
    }

    /** The place each game happens in. */
    private static void back(float t, long ms) {
        switch (State.game) {
            case 3 -> {
                int top = h - (int) ((h - 80) * t * 0.55f) - 10;
                for (int x = 0; x < w; x += 8) {
                    int wave = (int) (Math.sin(ms / 200.0 + x / 24.0) * 4);
                    g.fill(x, top + wave, x + 8, h, 0xCCFF5500);
                    g.fill(x, top + wave, x + 8, top + wave + 3, 0xFFFFCC00);
                }
                g.centeredText(font, "FLOOR IS LAVA", w / 2, 38, 0xFFFF6600);
            }
            case 13 -> {
                int ring = (int) (w * 0.42f * (1 - t * 0.55f));
                g.fill(w / 2 - ring, 70, w / 2 + ring, h - 26, 0x778B6231);
                g.fill(w / 2 - ring - 3, 67, w / 2 + ring + 3, 70, 0xFF6B4A16);
                g.fill(w / 2 - ring - 3, h - 26, w / 2 + ring + 3, h - 23, 0xFF6B4A16);
            }
            case 11 -> {
                boolean green = (ms / 900) % 2 == 0;
                g.fill(w / 2 - 70, 38, w / 2 + 70, 54, green ? 0xFF22AA22 : 0xFFCC2222);
                g.centeredText(font, green ? "GREEN LIGHT - RUN" : "RED LIGHT - FREEZE", w / 2, 41, 0xFFFFFFFF);
                g.fill(w - 30, 60, w - 26, h - 20, 0x66FFFFFF);
            }
            case 7 -> {
                for (int i = 0; i < 14; i++) {
                    int x = 30 + rnd(w - 80, i * 13);
                    int y = 70 + rnd(h - 150, i * 29);
                    g.fill(x, y, x + 42, y + 34, 0xDD2E6B2E);
                    g.fill(x + 8, y - 6, x + 34, y, 0xDD3C8C3C);
                }
            }
            case 6 -> {
                g.fill(0, 0, w, h, 0xEE223355);
                for (int i = 0; i < 30; i++) {
                    int x = (int) ((rnd(w, i * 7) + ms / (30 + i)) % w);
                    int y = 40 + rnd(h - 90, i * 11);
                    g.fill(x, y, x + 9, y + 7, 0x88FFFFFF);
                }
            }
            default -> {
                for (int i = 0; i < 40; i++) {
                    g.fill(rnd(w, i * 17), 40 + rnd(h - 90, i * 23), rnd(w, i * 17) + 2, 40 + rnd(h - 90, i * 23) + 2, 0x66AAAAFF);
                }
            }
        }
    }

    private static void wheel(float t, long ms) {
        int n = State.cast.size();
        float eased = 1 - (1 - t) * (1 - t) * (1 - t);
        int win = State.cast.indexOf(State.winner);
        float turn = eased * (float) (Math.PI * 2) * (6 - win / (float) n) + t * 12;
        int cx = w / 2, cy = h / 2 + 10, r = Math.min(w, h) / 2 - 60;
        for (int i = 0; i < n; i++) {
            double a = turn + Math.PI * 2 * i / n - Math.PI / 2;
            int color = 0xFF000000 | (Integer.rotateLeft(0x3366CC, i * 7) & 0xFFFFFF) | 0x303030;
            for (int d = 10; d < r; d += 5) {
                int px = cx + (int) (Math.cos(a) * d), py = cy + (int) (Math.sin(a) * d);
                int s = 1 + d / 18;
                g.fill(px - s, py - s, px + s, py + s, color);
            }
            int hx = cx + (int) (Math.cos(a) * (r + 18));
            int hy = cy + (int) (Math.sin(a) * (r + 14));
            Skins.head(g, Skins.resolve(State.cast.get(i)), hx - 5, hy - 5, 10);
            g.centeredText(font, State.cast.get(i), hx, hy + 7, 0xFFFFFFFF);
        }
        g.fill(cx - 3, cy - r - 34, cx + 3, cy - r - 6, 0xFFFF3333);
        g.fill(cx - 12, cy - 12, cx + 12, cy + 12, 0xFFFFD700);
        g.fill(cx - 4, cy - 4, cx + 4, cy + 4, 0xFFAA8800);
    }

    private static void race(float t, long ms) {
        int n = Math.min(State.cast.size(), 8);
        int win = State.cast.indexOf(State.winner);
        int lane = Math.min(40, (h - 90) / Math.max(1, n));
        int ground = State.game == 4 ? 0xAA1D4E89 : State.game == 5 ? 0xAA5A3D1E : 0x553377AA;
        for (int row = 0; row < n; row++) {
            int i = win < n ? row : (row == n - 1 ? win : row);
            int y = 70 + row * lane + lane - 8;
            g.fill(10, y - 6, w - 10, y + 3, ground);
            for (int k = 0; k < 3; k++) g.fill(w - 30 + k * 3, y - 6 + k * 3, w - 24 + k * 3, y - 3 + k * 3, 0x88FFFFFF);
            float end = i == win ? 1f : 0.7f + rnd(22, i) / 100f;
            float p = end * t + (float) (Math.sin(t * 14 + i * 2) * 0.05 * Math.sin(Math.PI * t));
            p = Math.max(0, Math.min(i == win ? 1f : 0.95f, p));
            int x = 40 + (int) (p * (w - 110));
            int bob = (int) (Math.sin(ms / 110.0 + i) * 2);
            if (State.game == 4) {
                g.fill(x - 14, y + bob, x + 16, y + 6 + bob, 0xFFB5763A);
                g.fill(x - 14, y + bob, x + 16, y + 2 + bob, 0xFF8B5A2B);
                g.fill(x - 26 - (int) (ms / 60 % 8), y + 4 + bob, x - 14, y + 6 + bob, 0x88AADDFF);
                Skins.head(g, Skins.resolve(State.cast.get(i)), x - 5, y - 16 + bob, 10);
            } else if (State.game == 5) {
                g.fill(x - 12, y - 4 + bob, x + 10, y + 6 + bob, 0xFFC68642);
                g.fill(x + 8, y - 12 + bob, x + 15, y - 2 + bob, 0xFFC68642);
                g.fill(x - 11 - bob, y + 6 + bob, x - 8 - bob, y + 12, 0xFF3B2410);
                g.fill(x + 5 + bob, y + 6 + bob, x + 8 + bob, y + 12, 0xFF3B2410);
                g.fill(x - 4, y - 16 + bob, x + 4, y - 6 + bob, 0xFF000000 | (Skins.color(State.cast.get(i)) & 0xFFFFFF));
                Skins.head(g, Skins.resolve(State.cast.get(i)), x - 5, y - 28 + bob, 10);
            } else {
                g.fill(x - 9, y - 8 + bob, x + 9, y + 4 + bob, 0xFF000000 | rnd(0xFFFFFF, i + 9) | 0x606060);
                g.fill(x, y - 22 + bob, x + 1, y - 8 + bob, 0xFFFFFFFF);
                g.fill(x - 5, y - 28 + bob, x + 5, y - 18 + bob, 0xFF000000 | rnd(0xFFFFFF, i + 3) | 0x808080);
                Skins.head(g, Skins.resolve(State.cast.get(i)), x - 5, y - 40 + bob, 10);
            }
            g.text(font, State.cast.get(i), 16, y - 18, 0xFFFFFFFF);
        }
    }

    /** Police, lava, hide and seek, meteors, TNT, last to stand, red light, dalgona, sumo. */
    private static void arena(float t, long ms) {
        boolean green = State.game == 11 && (ms / 900) % 2 == 0;
        for (int i = 0; i < State.cast.size(); i++) {
            boolean dead = out(i, t);
            float since = dead ? t - outAt(i) : 0;
            int x = gridX(i);
            int y = gridY(i);
            if (!dead) x += (int) (Math.sin(ms / 130.0 + i * 3) * 2);
            if (State.game == 3 && dead) y += (int) Math.min(70, since * 600);
            if (State.game == 11 && !dead) {
                // the run: they only move while the light is green
                y -= (int) (Math.abs(Math.sin(ms / 90.0 + i)) * 4);
                x += green ? (int) (t * 120) : 0;
            }
            if (State.game == 13 && dead) x += (x < w / 2 ? -1 : 1) * (int) (since * 1500);
            actor(x, y, State.cast.get(i), dead, ms + i * 90);
            if (State.game == 12) {
                float cut = dead ? outAt(i) : t;
                g.fill(x - 15, y - 52, x + 15, y - 48, 0xFF7A5A22);
                g.fill(x - 15, y - 52, x - 15 + (int) (30 * cut), y - 48, 0xFFE0A84A);
                if (dead) g.centeredText(font, "CRACK!", x, y - 62, 0xFFFF5555);
            }
            boolean loser = !State.cast.get(i).equals(State.winner);
            float until = outAt(i) - t;
            if (loser && (State.game == 8 || State.game == 9) && until > 0 && until < 0.09f) {
                int fy = y - (int) (until * 2200);
                if (State.game == 8) {
                    g.fill(x - 7, fy - 7, x + 7, fy + 7, 0xFFFF6600);
                    g.fill(x + 4, fy - 22, x + 11, fy - 8, 0x88FFCC00);
                } else {
                    g.fill(x - 8, fy - 8, x + 8, fy + 8, (ms / 100) % 2 == 0 ? 0xFFDD2222 : 0xFFFFFFFF);
                    g.centeredText(font, "TNT", x, fy - 4, 0xFF000000);
                }
            }
            if (dead && since < 0.06f) {
                int s = 6 + (int) (since * 600);
                g.fill(x - s, y - s - 20, x + s, y + s - 20, 0x88FFAA00);
            }
        }
        if (State.game == 2 || State.game == 7) {
            int target = -1;
            for (int i = 0; i < State.cast.size(); i++) {
                if (!out(i, t) && !State.cast.get(i).equals(State.winner)
                        && (target < 0 || outAt(i) < outAt(target))) target = i;
            }
            String role = State.game == 2 ? "POLICE" : "SEEKER";
            int cx = w / 2, cy = h - 60;
            if (target >= 0) {
                float near = Math.max(0, Math.min(1, 1 - (outAt(target) - t) * State.cast.size() / 0.8f));
                cx = (int) (w / 2 + (gridX(target) - w / 2) * near);
                cy = (int) (h - 60 + (gridY(target) - h + 60) * near);
            }
            actor(cx, cy, role, false, ms / 2);
            g.fill(cx - 7, y0(cx, cy) - 2, cx + 7, y0(cx, cy) + 1, 0x66000000);
            if (State.game == 2) {
                g.fill(cx - 7, cy - 44, cx + 7, cy - 40, 0xFF2244CC);
                g.fill(cx - 4, cy - 48, cx + 4, cy - 44, (ms / 200) % 2 == 0 ? 0xFFFF2222 : 0xFF2288FF);
            }
        }
    }

    private static int y0(int cx, int cy) {
        return cy;
    }
}
