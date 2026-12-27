package ru.luckycasino.forge;

import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import ru.luckycasino.forge.net.Network;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LuckyCasino.MOD_ID)
public final class LuckyCasino {
    public static final String MOD_ID = "luckycasino";

    public LuckyCasino() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(modBus);
        Network.register();
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CasinoConfig.SPEC);
    }
}
