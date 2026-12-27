package ru.luckycasino.core;

import java.util.Random;

/** Проверка отдачи: миллион платных спинов на каждый слот вместе с бонусами. */
public final class Simulate {
    public static void main(String[] args) {
        String[] names = {"Fruits", "Sweet", "Storm", "Miner"};
        Random r = new Random(42);
        int spins = 1_000_000;
        for (int slot = 0; slot < 4; slot++) {
            long sum = 0;
            for (int i = 0; i < spins; i++) {
                SlotMath.Result res = SlotMath.spin(slot, false, 0, r);
                sum += res.units();
                if (!res.bonus()) continue;
                int left = SlotMath.BONUS_SPINS, used = left, acc = 0;
                while (left-- > 0) {
                    SlotMath.Result f = SlotMath.spin(slot, true, acc, r);
                    sum += f.units();
                    acc = f.accumulated();
                    if (f.bonus() && used < 50) {
                        left += SlotMath.RETRIGGER;
                        used += SlotMath.RETRIGGER;
                    }
                }
            }
            System.out.printf("%s RTP = %.2f%%%n", names[slot], sum / (double) spins);
        }
    }
}
