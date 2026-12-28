package sk.gshow;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Full screen animations. The winner is already chosen; everyone else drops out one by one. */
public final class Games {
    private static GuiGraphicsExtractor g;
    private static Font font;
    private static int w, h;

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

    /** When player i drops out, 0..1. */
    private static float outAt(int i) {
        return 0.12f + 0.8f * (rank(i) + 1) / Math.max(1, State.cast.size());
    }

    private static boolean out(int i, float t) {
        return !State.cast.get(i).equals(State.winner) && t >= outAt(i);
    }

    private static void head(int x, int y, String name, boolean dead) {
        int hash = name.hashCode();
        int shirt = dead ? 0xFF555555 : 0xFF000000 | (hash & 0x7F7F7F) | 0x404040;
        g.fill(x - 5, y - 10, x + 5, y, dead ? 0xFF777777 : 0xFFD8A47F);
        g.fill(x - 5, y - 10, x + 5, y - 7, dead ? 0xFF333333 : 0xFF4A2F1B);
        g.fill(x - 3, y - 5, x - 1, y - 3, 0xFF222222);
        g.fill(x + 1, y - 5, x + 3, y - 3, 0xFF222222);
        g.fill(x - 5, y, x + 5, y + 8, shirt);
        g.centeredText(font, name, x, y + 10, dead ? 0xFF888888 : 0xFFFFFFFF);
    }

    private static int gridX(int i) {
        int cols = Math.min(6, State.cast.size());
        return w / 2 - (cols - 1) * 40 + (i % 6) * 80;
    }

    private static int gridY(int i) {
        return 70 + (i / 6) * 42;
    }

    public static void render(GuiGraphicsExtractor graphics, Font f, int width, int height) {
        g = graphics; font = f; w = width; h = height;
        float t = State.progress();
        long ms = State.now();
        g.fill(0, 0, w, h, 0xEE0D0F1A);
        g.centeredText(font, State.GAMES[State.game].toUpperCase(), w / 2, 10, 0xFFFFD700);
        g.centeredText(font, "Prize: " + State.prize, w / 2, 24, 0xFF55FFFF);
        if (State.cast.isEmpty()) return;
        int n = State.cast.size();
        switch (State.game) {
            case 0 -> g.centeredText(font, State.cast.get((int) (ms / 80 % n)), w / 2, h / 2, 0xFFFFFFFF);
            case 1 -> wheel(t, n);
            case 4, 5, 6 -> race(t, n, ms);
            default -> arena(t, n, ms);
        }
    }

    private static void wheel(float t, int n) {
        float eased = 1 - (1 - t) * (1 - t) * (1 - t);
        int win = State.cast.indexOf(State.winner);
        float turn = eased * (float) (Math.PI * 2) * (6 - win / (float) n);
        int cx = w / 2, cy = h / 2 + 10, r = Math.min(w, h) / 2 - 55;
        for (int i = 0; i < n; i++) {
            double a = turn + Math.PI * 2 * i / n - Math.PI / 2;
            int color = 0xFF000000 | (Integer.rotateLeft(0x3366CC, i * 7) & 0xFFFFFF) | 0x303030;
            for (int d = 12; d < r; d += 4) {
                int px = cx + (int) (Math.cos(a) * d), py = cy + (int) (Math.sin(a) * d);
                int s = 2 + d / 16;
                g.fill(px - s, py - s, px + s, py + s, color);
            }
            g.centeredText(font, State.cast.get(i), cx + (int) (Math.cos(a) * (r + 16)),
                    cy + (int) (Math.sin(a) * (r + 12)) - 4, 0xFFFFFFFF);
        }
        g.fill(cx - 3, cy - r - 30, cx + 3, cy - r - 4, 0xFFFF3333);
        g.fill(cx - 10, cy - 10, cx + 10, cy + 10, 0xFFFFD700);
    }

    private static void race(float t, int n, long ms) {
        int count = Math.min(n, 8);
        int win = State.cast.indexOf(State.winner);
        int lane = Math.min(32, (h - 80) / count);
        for (int row = 0; row < count; row++) {
            int i = win < count ? row : (row == count - 1 ? win : row);
            int y = 45 + row * lane;
            float end = i == win ? 1f : 0.7f + rnd(22, i) / 100f;
            float p = end * t + (float) (Math.sin(t * 14 + i * 2) * 0.06 * Math.sin(Math.PI * t));
            p = Math.max(0, Math.min(i == win ? 1f : 0.95f, p));
            int x = 20 + (int) (p * (w - 70));
            int ground = State.game == 4 ? 0xAA1D4E89 : State.game == 5 ? 0xAA5A3D1E : 0x553377AA;
            g.fill(10, y, w - 10, y + lane - 3, ground);
            for (int k = 0; k < lane - 3; k += 6) g.fill(w - 28, y + k, w - 24, y + k + 3, 0xFFFFFFFF);
            int bob = (int) (Math.sin(ms / 110.0 + i) * 2);
            if (State.game == 4) {
                g.fill(x - 12, y + 14 + bob, x + 14, y + 20 + bob, 0xFFB5763A);
                g.fill(x, y + 2 + bob, x + 2, y + 14 + bob, 0xFFDDDDDD);
                g.fill(x + 2, y + 3 + bob, x + 12, y + 11 + bob, 0xFFFFFFFF);
                g.fill(x - 26 - (int) (ms / 60 % 6), y + 18, x - 16, y + 20, 0x88FFFFFF);
            } else if (State.game == 5) {
                g.fill(x - 9, y + 9 + bob, x + 8, y + 17 + bob, 0xFFC68642);
                g.fill(x + 6, y + 2 + bob, x + 13, y + 11 + bob, 0xFFC68642);
                g.fill(x - 8 - bob, y + 17 + bob, x - 5 - bob, y + 23, 0xFF3B2410);
                g.fill(x + 4 + bob, y + 17 + bob, x + 7 + bob, y + 23, 0xFF3B2410);
            } else {
                g.fill(x - 7, y + 1 + bob, x + 7, y + 15 + bob, 0xFF000000 | rnd(0xFFFFFF, i + 9) | 0x606060);
                g.fill(x, y + 15 + bob, x + 1, y + 20 + bob, 0xFFFFFFFF);
                g.fill(x - 4, y + 20 + bob, x + 5, y + 25 + bob, 0xFF8B5A2B);
            }
            g.text(font, State.cast.get(i), 14, y + 4, 0xFFFFFFFF);
        }
    }

    /** Police, lava, hide and seek, meteors, TNT, last to stand, red light, dalgona, sumo. */
    private static void arena(float t, int n, long ms) {
        boolean green = State.game == 11 && (ms / 900) % 2 == 0;
        if (State.game == 3) {
            int top = h - (int) ((h - 70) * t * 0.55f) - 12;
            for (int x = 0; x < w; x += 8) {
                int wave = (int) (Math.sin(ms / 200.0 + x / 24.0) * 4);
                g.fill(x, top + wave, x + 8, h, 0xCCFF5500);
                g.fill(x, top + wave, x + 8, top + wave + 3, 0xFFFFCC00);
            }
        }
        if (State.game == 11) {
            g.fill(w / 2 - 60, 38, w / 2 + 60, 52, green ? 0xFF22AA22 : 0xFFCC2222);
            g.centeredText(font, green ? "GREEN LIGHT" : "RED LIGHT", w / 2, 41, 0xFFFFFFFF);
        }
        if (State.game == 13) {
            int ring = (int) (w * 0.45f * (1 - t * 0.6f));
            g.fill(w / 2 - ring, 55, w / 2 + ring, h - 20, 0x668B6231);
        }
        for (int i = 0; i < n; i++) {
            boolean dead = out(i, t);
            float since = dead ? t - outAt(i) : 0;
            int x = gridX(i), y = gridY(i);
            int jitter = dead ? 0 : (int) (Math.sin(ms / 130.0 + i * 3) * 2);
            x += jitter;
            if (State.game == 3 && dead) y += (int) Math.min(60, since * 500);
            if (State.game == 11 && !dead && green) y -= (int) (Math.abs(Math.sin(ms / 90.0 + i)) * 5);
            if (State.game == 13 && dead) x += (x < w / 2 ? -1 : 1) * (int) (since * 1400);
            head(x, y, State.cast.get(i), dead);
            if (State.game == 12) {
                float cut = dead ? outAt(i) : t;
                g.fill(x - 14, y - 16, x + 14, y - 13, 0xFF7A5A22);
                g.fill(x - 14, y - 16, x - 14 + (int) (28 * cut), y - 13, 0xFFE0A84A);
                if (dead) g.centeredText(font, "CRACK!", x, y - 26, 0xFFFF5555);
            }
            // what knocks a player out, falling just before and flashing just after
            float until = outAt(i) - t;
            boolean loser = !State.cast.get(i).equals(State.winner);
            if (loser && (State.game == 8 || State.game == 9) && until > 0 && until < 0.08f) {
                int fy = y - (int) (until * 1800);
                if (State.game == 8) {
                    g.fill(x - 6, fy - 6, x + 6, fy + 6, 0xFFFF6600);
                    g.fill(x + 4, fy - 20, x + 10, fy - 8, 0x88FFCC00);
                } else {
                    g.fill(x - 7, fy - 7, x + 7, fy + 7, (ms / 100) % 2 == 0 ? 0xFFDD2222 : 0xFFFFFFFF);
                    g.centeredText(font, "TNT", x, fy - 4, 0xFF000000);
                }
            }
            if (dead && since < 0.05f) {
                int s = 6 + (int) (since * 500);
                g.fill(x - s, y - s, x + s, y + s, 0x88FFAA00);
            }
            if (State.game == 7 && !dead) {
                g.fill(x - 14, y - 2, x + 14, y + 9, 0xDD2E6B2E);
                g.fill(x - 9, y - 7, x + 9, y - 2, 0xDD3C8C3C);
            }
            if (State.game == 6 || State.game == 10) {
                g.fill(x - 14, y + 20, x + 14, y + 23, dead ? 0x22FFFFFF : 0xFF888888);
            }
        }
        if (State.game == 2 || State.game == 7) {
            // police officer or seeker walking to the next player to be caught
            int target = -1;
            for (int i = 0; i < n; i++) {
                if (!out(i, t) && !State.cast.get(i).equals(State.winner)
                        && (target < 0 || outAt(i) < outAt(target))) target = i;
            }
            if (target >= 0) {
                float near = Math.max(0, Math.min(1, 1 - (outAt(target) - t) / (0.8f / n)));
                int x = (int) (w / 2 + (gridX(target) - w / 2) * near);
                int y = (int) (h - 40 + (gridY(target) - h + 40) * near);
                head(x, y, State.game == 2 ? "POLICE" : "SEEKER", false);
                g.fill(x - 6, y - 14, x + 6, y - 10, State.game == 2 ? 0xFF2244CC : 0xFF222222);
                if (State.game == 2) g.fill(x - 3, y - 17, x + 3, y - 14, (ms / 200) % 2 == 0 ? 0xFFFF2222 : 0xFF2288FF);
            }
        }
        int alive = 0;
        for (int i = 0; i < n; i++) if (!out(i, t)) alive++;
        g.centeredText(font, "Alive: " + alive + " / " + n, w / 2, h - 16, 0xFFFFFFFF);
    }
}
