package ru.luckycasino.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Правила слотов на чистой Java: без импортов Minecraft. Выплаты в сотых долях ставки. */
public final class SlotMath {
    public static final int FRUITS = 0, SWEET = 1, STORM = 2, MINER = 3;
    public static final int BONUS_SPINS = 10, RETRIGGER = 5, CAP = 100000;

    public static final int[] FRUIT_W = {30, 25, 20, 13, 8, 4};
    public static final int[] FRUIT3 = {790,1270,1570,3160,6310,15780};
    public static final int CHERRY2 = 160;
    private static final int[] GRID_W = {18, 17, 16, 14, 12, 10, 8, 6, 2};
    private static final int BOMB_W = 3;
    public static final int[][] SWEET_PAY = {{50,150,380},{60,180,520},{80,200,780},{100,250,1040},{130,380,1550},{200,520,2070},{250,780,3100},{520,2070,7760}};
    public static final int[][] STORM_PAY = {{30,80,190},{30,90,260},{40,100,380},{50,130,510},{70,190,770},{100,260,1020},{130,380,1530},{260,1020,3840}};
    private static final int[][] MULTS = {{2,50},{3,25},{5,15},{10,7},{25,2},{100,1}};
    private static final int GOD_PERCENT = 20;
    private static final int[] MINE_W = {22, 20, 17, 14, 11, 8, 5};
    public static final int[][] MINE_PAY = {{480,1290,3210},{640,1610,4820},{800,2410,8030},{1290,4020,12870},{1610,6430,24110},{3210,12870,48230},{4820,24110,120570}};
    private static final int[][] LINES = {{1,1,1,1,1},{0,0,0,0,0},{2,2,2,2,2},{0,1,2,1,0},{2,1,0,1,2},
            {0,0,1,2,2},{2,2,1,0,0},{1,0,0,0,1},{1,2,2,2,1},{0,1,1,1,0}};

    /** frames: поле после каждого каскада; grid[ряд * ширина + колонка]. */
    public record Result(int units, List<int[]> frames, int multiplier, boolean bonus, int accumulated) {}

    private static int pick(Random r, int[] weights, int extra) {
        int total = extra;
        for (int w : weights) total += w;
        int x = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) {
            x -= weights[i];
            if (x < 0) return i;
        }
        return weights.length;
    }

    private static int multiplier(Random r) {
        int x = r.nextInt(100);
        for (int[] m : MULTS) {
            x -= m[1];
            if (x < 0) return m[0];
        }
        return 2;
    }

    public static Result spin(int slot, boolean free, int accumulated, Random r) {
        return switch (slot) {
            case FRUITS -> fruits(r);
            case MINER -> miner(r);
            default -> grid(slot, free, accumulated, r);
        };
    }

    private static Result fruits(Random r) {
        int[] g = new int[3];
        int cherries = 0;
        for (int i = 0; i < 3; i++) {
            g[i] = pick(r, FRUIT_W, 0);
            if (g[i] == 0) cherries++;
        }
        int units = g[0] == g[1] && g[1] == g[2] ? FRUIT3[g[0]] : cherries == 2 ? CHERRY2 : 0;
        return new Result(units, List.of(g), 1, false, 0);
    }

    private static Result grid(int slot, boolean free, int acc, Random r) {
        int extra = slot == SWEET && free ? BOMB_W : 0;
        int[][] pay = slot == SWEET ? SWEET_PAY : STORM_PAY;
        int[] g = new int[30];
        for (int i = 0; i < 30; i++) g[i] = pick(r, GRID_W, extra);
        List<int[]> frames = new ArrayList<>();
        frames.add(g.clone());
        long total = 0;
        int god = 0;
        boolean won = true;
        while (won) {
            won = false;
            for (int s = 0; s < 8; s++) {
                int n = 0;
                for (int v : g) if (v == s) n++;
                if (n < 8) continue;
                total += pay[s][n < 10 ? 0 : n < 12 ? 1 : 2];
                won = true;
                for (int i = 0; i < 30; i++) if (g[i] == s) g[i] = pick(r, GRID_W, extra);
            }
            if (won) {
                frames.add(g.clone());
                if (slot == STORM && r.nextInt(100) < GOD_PERCENT) god += multiplier(r);
            }
        }
        int mult = 1;
        if (total > 0 && slot == SWEET && free) {
            int bombs = 0;
            for (int v : g) if (v == 9) bombs += multiplier(r);
            if (bombs > 0) mult = bombs;
        } else if (total > 0 && slot == STORM && god > 0) {
            if (free) {
                acc += god;
                mult = acc;
            } else {
                mult = god;
            }
        }
        int scatters = 0;
        for (int v : g) if (v == 8) scatters++;
        return new Result((int) Math.min(total * mult, CAP), frames, mult,
                scatters >= (free ? 3 : 4), acc);
    }

    private static Result miner(Random r) {
        int[] g = new int[15];
        for (int i = 0; i < 15; i++) g[i] = pick(r, MINE_W, 0);
        int total = 0;
        for (int[] line : LINES) {
            int symbol = 6, n = 0;
            for (int c = 0; c < 5; c++) {
                int x = g[line[c] * 5 + c];
                if (x != 6 && symbol != 6 && x != symbol) break;
                if (x != 6) symbol = x;
                n++;
            }
            if (n >= 3) total += MINE_PAY[symbol][n - 3];
        }
        return new Result(total / LINES.length, List.of(g), 1, false, 0);
    }
}
