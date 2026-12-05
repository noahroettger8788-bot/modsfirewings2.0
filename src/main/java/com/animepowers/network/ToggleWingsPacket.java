package com.animepowers.network;

import com.animepowers.server.WingsManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> Server: "Ich habe die Fire-Wings-Taste gedrueckt." Enthaelt keine Daten. */
public class ToggleWingsPacket {

    public ToggleWingsPacket() {
    }

    public static void encode(ToggleWingsPacket msg, FriendlyByteBuf buf) {
    }

    public static ToggleWingsPacket decode(FriendlyByteBuf buf) {
        return new ToggleWingsPacket();
    }

    public static void handle(ToggleWingsPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                WingsManager.toggle(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
