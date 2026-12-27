package ru.luckycasino.forge;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/** Балансы всех игроков, сохраняются вместе с миром. */
public final class CasinoData extends SavedData {
    private final CompoundTag players;

    private CasinoData(CompoundTag players) {
        this.players = players;
    }

    public static CasinoData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                tag -> new CasinoData(tag.getCompound("players")),
                () -> new CasinoData(new CompoundTag()),
                "luckycasino");
    }

    public CompoundTag player(String uuid) {
        CompoundTag tag = players.getCompound(uuid);
        players.put(uuid, tag);
        setDirty();
        return tag;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.put("players", players);
        return tag;
    }
}
