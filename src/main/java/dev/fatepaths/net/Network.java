package dev.fatepaths.net;

import dev.fatepaths.FatePaths;
import dev.fatepaths.core.Abilities;
import dev.fatepaths.core.Progression;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class Network {
    public static final int SPEND = 0, CLASS = 1, FACTION = 2, ABILITY = 3;

    /** Последнее состояние, присланное сервером (читается только клиентом). */
    public static final dev.fatepaths.core.RpgData CLIENT = new dev.fatepaths.core.RpgData();

    private Network() {}

    public record Sync(CompoundTag data) implements CustomPacketPayload {
        public static final Type<Sync> TYPE = new Type<>(FatePaths.id("sync"));
        public static final StreamCodec<ByteBuf, Sync> CODEC = ByteBufCodecs.COMPOUND_TAG.map(Sync::new, Sync::data);
        @Override public Type<Sync> type() { return TYPE; }
    }

    public record Action(int action, int arg) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(FatePaths.id("action"));
        public static final StreamCodec<ByteBuf, Action> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::action, ByteBufCodecs.VAR_INT, Action::arg, Action::new);
        @Override public Type<Action> type() { return TYPE; }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar r = event.registrar("1");
        r.playToClient(Sync.TYPE, Sync.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> CLIENT.load(payload.data())));
        r.playToServer(Action.TYPE, Action.CODEC, (payload, ctx) -> ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer p)) return;
            switch (payload.action()) {
                case SPEND -> Progression.spendPoint(p, payload.arg());
                case CLASS -> Progression.chooseClass(p, payload.arg());
                case FACTION -> Progression.joinFaction(p, payload.arg());
                case ABILITY -> Abilities.use(p, payload.arg());
                default -> {}
            }
        }));
    }

    public static void sync(ServerPlayer player, CompoundTag data) {
        PacketDistributor.sendToPlayer(player, new Sync(data));
    }

    public static void send(int action, int arg) {
        PacketDistributor.sendToServer(new Action(action, arg));
    }
}
