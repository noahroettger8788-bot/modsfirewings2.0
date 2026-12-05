package com.animepowers.network;

import com.animepowers.AnimePowers;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AnimePowers.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static boolean registered = false;

    private ModNetwork() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.registerMessage(id++, ToggleWingsPacket.class,
                ToggleWingsPacket::encode, ToggleWingsPacket::decode, ToggleWingsPacket::handle);
        CHANNEL.registerMessage(id++, WingsStatePacket.class,
                WingsStatePacket::encode, WingsStatePacket::decode, WingsStatePacket::handle);
    }
}
