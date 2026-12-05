package com.animepowers;

import com.animepowers.network.ModNetwork;
import net.minecraftforge.fml.common.Mod;

/**
 * Hauptklasse der Mod "Anime Powers".
 * Aktuell enthalten: Fire Wings. Rasengan und Kamehameha folgen in spaeteren Updates.
 */
@Mod(AnimePowers.MOD_ID)
public class AnimePowers {
    public static final String MOD_ID = "animepowers";

    public AnimePowers() {
        // Netzwerkkanal und Pakete registrieren (laeuft auf Client und Server)
        ModNetwork.register();
    }
}
