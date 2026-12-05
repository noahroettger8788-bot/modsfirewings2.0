package com.animepowers.network;

import com.animepowers.client.ClientWingsState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Server -> Client: Fire Wings eines Spielers sind an oder aus. Wird an alle gesendet, die den Spieler sehen. */
public class WingsStatePacket {
    private final UUID playerId;
    private final boolean active;

    public WingsStatePacket(UUID playerId, boolean active) {
        this.playerId = playerId;
        this.active = active;
    }

    public static void encode(WingsStatePacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeBoolean(msg.active);
    }

    public static WingsStatePacket decode(FriendlyByteBuf buf) {
        return new WingsStatePacket(buf.readUUID(), buf.readBoolean());
    }

    public static void handle(WingsStatePacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientWingsState.setActive(msg.playerId, msg.active)));
        ctx.setPacketHandled(true);
    }
}
