package ru.luckycasino.forge;

import net.minecraftforge.common.ForgeConfigSpec;

public final class CasinoConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.IntValue[] PAYOUT = new ForgeConfigSpec.IntValue[4];
    public static final ForgeConfigSpec.IntValue CHIPS_PER_EMERALD;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        String[] names = {"fruits", "sweet", "storm", "miner"};
        for (int i = 0; i < 4; i++) {
            PAYOUT[i] = b.comment("Payout scale in percent, 100 = about 95% RTP")
                    .defineInRange(names[i] + "Payout", 100, 10, 105);
        }
        CHIPS_PER_EMERALD = b.defineInRange("chipsPerEmerald", 100, 1, 10000);
        SPEC = b.build();
    }

    private CasinoConfig() {}
}
