package ru.luckycasino.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import ru.luckycasino.core.SlotMath;
import ru.luckycasino.forge.net.Network;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Всё, что меняет баланс, происходит здесь, на сервере. */
public final class CasinoService {
    public static final int OPEN = 0, SPIN = 1, BUY = 2, SELL = 3;
    public static final int[] BETS = {100, 200, 500, 1000};
    private static final Random RANDOM = new Random();

    public static void handle(ServerPlayer p, int action, int slot, int arg) {
        if (!p.isAlive()) return;
        CompoundTag d = CasinoData.get(p.server).player(p.getStringUUID());
        SlotMath.Result result = null;
        long win = 0;
        int rate = CasinoConfig.CHIPS_PER_EMERALD.get();

        if (action == SPIN && slot >= 0 && slot < 4) {
            long now = p.server.getTickCount();
            long since = now - d.getLong("lastSpin");
            if (since >= 0 && since < 10) return;
            int free = d.getInt("free" + slot);
            int bet = free > 0 ? d.getInt("freeBet" + slot) : BETS[Math.floorMod(arg, BETS.length)];
            long balance = d.getLong("balance");
            if (free <= 0 && balance < bet) {
                Network.sendState(p, false, slot, -1, List.of(), 1);
                return;
            }
            d.putLong("lastSpin", now);
            if (free > 0) d.putInt("free" + slot, free - 1);
            else balance -= bet;

            result = SlotMath.spin(slot, free > 0, d.getInt("acc" + slot), RANDOM);
            win = (long) bet * result.units() / 100 * CasinoConfig.PAYOUT[slot].get() / 100;
            d.putLong("balance", balance + win);
            d.putInt("acc" + slot, result.accumulated());

            if (result.bonus()) {
                if (free <= 0) {
                    d.putInt("free" + slot, SlotMath.BONUS_SPINS);
                    d.putInt("freeBet" + slot, bet);
                    d.putInt("used" + slot, SlotMath.BONUS_SPINS);
                    d.putInt("acc" + slot, 0);
                } else if (d.getInt("used" + slot) < 50) {
                    d.putInt("free" + slot, d.getInt("free" + slot) + SlotMath.RETRIGGER);
                    d.putInt("used" + slot, d.getInt("used" + slot) + SlotMath.RETRIGGER);
                }
            }
            d.putLong("spins", d.getLong("spins") + 1);
            d.putLong("won", d.getLong("won") + win);
            d.putLong("best", Math.max(d.getLong("best"), win));
        } else if (action == BUY) {
            int want = arg == 10 ? 10 : 1;
            int have = p.getInventory().clearOrCountMatchingItems(
                    s -> s.is(Items.EMERALD), 0, p.inventoryMenu.getCraftSlots());
            if (have >= want) {
                p.getInventory().clearOrCountMatchingItems(
                        s -> s.is(Items.EMERALD), want, p.inventoryMenu.getCraftSlots());
                d.putLong("balance", d.getLong("balance") + (long) want * rate);
            }
        } else if (action == SELL) {
            long balance = d.getLong("balance");
            int emeralds = (int) Math.min(balance / rate, 2304);
            d.putLong("balance", balance - (long) emeralds * rate);
            while (emeralds > 0) {
                int n = Math.min(64, emeralds);
                ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, n));
                emeralds -= n;
            }
        }
        p.inventoryMenu.broadcastChanges();
        Network.sendState(p, action == OPEN, slot,
                result == null ? 0 : win,
                result == null ? new ArrayList<>() : result.frames(),
                result == null ? 1 : result.multiplier());
    }

    private CasinoService() {}
}
