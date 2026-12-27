package ru.luckycasino.forge.net;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.luckycasino.forge.CasinoData;
import ru.luckycasino.forge.CasinoService;
import ru.luckycasino.forge.LuckyCasino;
import ru.luckycasino.forge.client.CasinoScreen;

import java.util.ArrayList;
import java.util.List;

public final class Network {
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(LuckyCasino.MOD_ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public record Action(int action, int slot, int arg) {}

    /** win = -1 означает, что не хватило фишек. */
    public record State(boolean open, long balance, int[] free, long spins, long won, long best,
                        int slot, long win, List<int[]> frames, int multiplier) {}

    public static void register() {
        CHANNEL.registerMessage(0, Action.class,
                (m, b) -> {
                    b.writeVarInt(m.action());
                    b.writeVarInt(m.slot());
                    b.writeVarInt(m.arg());
                },
                b -> new Action(b.readVarInt(), b.readVarInt(), b.readVarInt()),
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> {
                        ServerPlayer p = ctx.get().getSender();
                        if (p != null) CasinoService.handle(p, m.action(), m.slot(), m.arg());
                    });
                    ctx.get().setPacketHandled(true);
                });
        CHANNEL.registerMessage(1, State.class, Network::encode, Network::decode,
                (m, ctx) -> {
                    ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(
                            Dist.CLIENT, () -> () -> CasinoScreen.accept(m)));
                    ctx.get().setPacketHandled(true);
                });
    }

    private static void encode(State s, FriendlyByteBuf b) {
        b.writeBoolean(s.open());
        b.writeLong(s.balance());
        b.writeVarIntArray(s.free());
        b.writeLong(s.spins());
        b.writeLong(s.won());
        b.writeLong(s.best());
        b.writeInt(s.slot());
        b.writeLong(s.win());
        b.writeVarInt(s.frames().size());
        for (int[] f : s.frames()) b.writeVarIntArray(f);
        b.writeVarInt(s.multiplier());
    }

    private static State decode(FriendlyByteBuf b) {
        boolean open = b.readBoolean();
        long balance = b.readLong();
        int[] free = b.readVarIntArray();
        long spins = b.readLong(), won = b.readLong(), best = b.readLong();
        int slot = b.readInt();
        long win = b.readLong();
        int n = b.readVarInt();
        List<int[]> frames = new ArrayList<>();
        for (int i = 0; i < n; i++) frames.add(b.readVarIntArray());
        return new State(open, balance, free, spins, won, best, slot, win, frames, b.readVarInt());
    }

    public static void sendState(ServerPlayer p, boolean open, int slot, long win,
                                 List<int[]> frames, int multiplier) {
        CompoundTag d = CasinoData.get(p.server).player(p.getStringUUID());
        int[] free = new int[4];
        for (int i = 0; i < 4; i++) free[i] = d.getInt("free" + i);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new State(open, d.getLong("balance"), free,
                d.getLong("spins"), d.getLong("won"), d.getLong("best"), slot, win, frames, multiplier));
    }

    public static void toServer(int action, int slot, int arg) {
        CHANNEL.sendToServer(new Action(action, slot, arg));
    }

    private Network() {}
}
