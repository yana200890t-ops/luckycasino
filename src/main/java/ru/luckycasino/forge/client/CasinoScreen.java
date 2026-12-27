package ru.luckycasino.forge.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.luckycasino.core.SlotMath;
import ru.luckycasino.forge.CasinoService;
import ru.luckycasino.forge.net.Network;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CasinoScreen extends Screen {
    private static final int W = 320, H = 230, PROFILE = 4, RULES = 5;
    private static final Item[][] SYMBOLS = {
            {Items.SWEET_BERRIES, Items.APPLE, Items.CARROT, Items.MELON_SLICE, Items.GOLDEN_CARROT, Items.GOLDEN_APPLE},
            {Items.APPLE, Items.SWEET_BERRIES, Items.MELON_SLICE, Items.COOKIE, Items.BREAD, Items.PUMPKIN_PIE,
                    Items.HONEY_BOTTLE, Items.CAKE, Items.NETHER_STAR, Items.TNT},
            {Items.FEATHER, Items.ARROW, Items.SHIELD, Items.GOLDEN_HELMET, Items.CLOCK, Items.TRIDENT,
                    Items.HEART_OF_THE_SEA, Items.LIGHTNING_ROD, Items.NETHER_STAR},
            {Items.COAL, Items.COPPER_INGOT, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD, Items.TNT}};
    private static final int[] COLS = {3, 6, 6, 5}, ROWS = {1, 5, 5, 3};

    private record Button(int x, int y, int w, int h, String text, boolean active, Runnable action) {}

    private final Random random = new Random();
    private final List<Button> buttons = new ArrayList<>();
    private Network.State state;
    private int tab, bet, ticks = -1;
    private boolean auto, waiting;
    private int[] shown;
    private Network.State pending;
    private int pause;
    private float scale;
    private int left, top;

    private CasinoScreen(Network.State state) {
        super(Component.translatable("gui.luckycasino.title"));
        this.state = state;
    }

    public static void accept(Network.State s) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof CasinoScreen screen) screen.receive(s);
        else if (s.open()) mc.setScreen(new CasinoScreen(s));
    }

    private void receive(Network.State s) {
        waiting = false;
        if (s.win() < 0) {
            auto = false;
            ticks = -1;
            state = s;
        } else if (!s.frames().isEmpty()) {
            pending = s;
            ticks = 0;
        } else {
            state = s;
        }
    }

    private static String tr(String key, Object... args) {
        return I18n.get("gui.luckycasino." + key, args);
    }

    private static void sound(SoundEvent event, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, pitch));
    }

    private boolean busy() {
        return waiting || pending != null;
    }

    private void spin() {
        if (busy() || tab > 3) return;
        waiting = true;
        ticks = 0;
        Network.toServer(CasinoService.SPIN, tab, bet);
    }

    private void select(int t) {
        if (busy()) return;
        tab = t;
        auto = false;
        shown = null;
        state = new Network.State(false, state.balance(), state.free(), state.spins(), state.won(),
                state.best(), t, 0, List.of(), 1);
    }

    @Override
    public void tick() {
        if (ticks >= 0) ticks++;
        if (pending != null) {
            int frame = (ticks - 16) / 8;
            if (ticks < 16) {
                if (ticks % 3 == 0) sound(SoundEvents.NOTE_BLOCK_HAT.value(), 0.8F + ticks / 20F);
            } else if (frame < pending.frames().size()) {
                if ((ticks - 16) % 8 == 0) sound(SoundEvents.NOTE_BLOCK_BELL.value(), 1F + frame * 0.1F);
                shown = pending.frames().get(frame);
            } else {
                state = pending;
                pending = null;
                ticks = -1;
                pause = 20;
                if (state.win() > 0) sound(SoundEvents.PLAYER_LEVELUP, 1F);
            }
        } else if (auto && !waiting && --pause <= 0) {
            spin();
        }
    }

    private void add(int x, int y, int w, String text, boolean active, Runnable action) {
        buttons.add(new Button(x, y, w, 16, text, active, action));
    }

    private void layout() {
        buttons.clear();
        String[] tabs = {"fruits", "sweet", "storm", "miner", "profile", "rules"};
        for (int i = 0; i < tabs.length; i++) {
            int t = i;
            add(4 + i * 52, 4, 50, tr(tabs[i]), !busy() && tab != i, () -> select(t));
        }
        add(4, 190, 70, tr("buy", 1), !busy(), () -> Network.toServer(CasinoService.BUY, -1, 1));
        add(4, 208, 70, tr("buy", 10), !busy(), () -> Network.toServer(CasinoService.BUY, -1, 10));
        add(78, 208, 70, tr("sell"), !busy(), () -> Network.toServer(CasinoService.SELL, -1, 0));
        if (tab > 3) return;
        add(78, 190, 70, tr("bet", CasinoService.BETS[bet]), !busy(), () -> bet = (bet + 1) % CasinoService.BETS.length);
        add(160, 190, 74, tr("spin"), !busy() && !auto, this::spin);
        add(238, 190, 78, tr(auto ? "stop" : "auto"), true, () -> {
            auto = !auto;
            pause = 0;
        });
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        // окно подстраивается под любой масштаб интерфейса
        scale = Math.min(1F, Math.min((width - 8F) / W, (height - 8F) / H));
        left = (int) ((width - W * scale) / 2);
        top = (int) ((height - H * scale) / 2);
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        layout();

        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        g.fill(0, 0, W, H, 0xF0201428);
        g.renderOutline(0, 0, W, H, 0xFFE0B020);

        for (Button b : buttons) {
            boolean hover = b.active && mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h;
            g.fill(b.x, b.y, b.x + b.w, b.y + b.h, !b.active ? 0xFF443844 : hover ? 0xFFC08820 : 0xFF7A3060);
            g.drawCenteredString(font, b.text, b.x + b.w / 2, b.y + 4, 0xFFFFFF);
        }
        g.drawString(font, tr("balance", state.balance()), 8, 26, 0xFFD040);
        if (tab == PROFILE) {
            g.drawString(font, tr("spins", state.spins()), 20, 60, 0xFFFFFF);
            g.drawString(font, tr("won", state.won()), 20, 76, 0xFFFFFF);
            g.drawString(font, tr("best", state.best()), 20, 92, 0xFFFFFF);
        } else if (tab == RULES) {
            int y = 44;
            for (String key : new String[]{"rule1", "rule2", "rule3", "rule4", "rule5"}) {
                for (var line : font.split(Component.translatable("gui.luckycasino." + key), W - 24)) {
                    g.drawString(font, line, 12, y, 0xFFFFFF);
                    y += 10;
                }
                y += 6;
            }
        } else {
            drawReels(g);
        }
        g.pose().popPose();
    }

    private void drawReels(GuiGraphics g) {
        int cols = COLS[tab], rows = ROWS[tab], cell = 26;
        int x0 = (W - cols * cell) / 2, y0 = 40 + (130 - rows * cell) / 2;
        boolean rolling = waiting || (pending != null && ticks < 16);
        for (int i = 0; i < cols * rows; i++) {
            int x = x0 + i % cols * cell, y = y0 + i / cols * cell;
            g.fill(x + 1, y + 1, x + cell - 1, y + cell - 1, 0xFF3C2C48);
            int s;
            if (rolling) s = random.nextInt(SYMBOLS[tab].length);
            else if (shown != null && i < shown.length) s = shown[i];
            else s = i % SYMBOLS[tab].length;
            g.renderItem(new ItemStack(SYMBOLS[tab][s]), x + 5, y + 5);
        }
        if (state.free()[tab] > 0) g.drawString(font, tr("free", state.free()[tab]), 180, 26, 0x60E0FF);
        if (!busy()) {
            if (state.win() < 0) g.drawCenteredString(font, tr("poor"), W / 2, 175, 0xFF6060);
            else if (state.win() > 0) {
                String text = tr("win", state.win());
                if (state.multiplier() > 1) text += "  x" + state.multiplier();
                g.drawCenteredString(font, text, W / 2, 175, 0x60FF60);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        double mx = (mouseX - left) / scale, my = (mouseY - top) / scale;
        for (Button b : buttons) {
            if (b.active && mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + b.h) {
                sound(SoundEvents.UI_BUTTON_CLICK.value(), 1F);
                b.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
