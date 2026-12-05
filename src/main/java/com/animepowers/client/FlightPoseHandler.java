package com.animepowers.client;

import com.animepowers.AnimePowers;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Flug-Koerperhaltung: Waehrend die Fire Wings aktiv sind, neigt sich der ganze Spieler um die Huefte
 * nach vorn (Superhelden-Flug). Der Kopf wird gegengedreht, damit er weiter in Blickrichtung schaut.
 * Die Fluegel haengen am Koerper und kippen automatisch mit. Gilt fuer alle Spieler im Multiplayer.
 */
@Mod.EventBusSubscriber(modid = AnimePowers.MOD_ID, value = Dist.CLIENT)
public final class FlightPoseHandler {
    /** Drehpunkt (Huefte) in Bloecken ueber den Fuessen. */
    private static final float PIVOT_Y = 0.9F;

    // Pre und Post laufen pro Spieler direkt nacheinander, daher reichen statische Zwischenspeicher.
    private static Player tiltedPlayer;
    private static float savedXRot;
    private static float savedXRotO;

    private FlightPoseHandler() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPre(RenderPlayerEvent.Pre event) {
        if (event.isCanceled()) {
            return; // dann gibt es kein Post-Event, wir duerfen nichts veraendern
        }
        Player player = event.getEntity();
        ClientWingsState.Anim anim = ClientWingsState.get(player.getUUID());
        if (anim == null) {
            return;
        }
        float tilt = Mth.lerp(event.getPartialTick(), anim.tiltO, anim.tilt);
        if (tilt < 0.5F) {
            return;
        }

        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();

        // Drehung um die Querachse des Spielers: erst in den Koerper-Frame drehen, kippen, zurueckdrehen
        float yaw = 180.0F - Mth.rotLerp(event.getPartialTick(), player.yBodyRotO, player.yBodyRot);
        poseStack.translate(0.0F, PIVOT_Y, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-tilt));
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.translate(0.0F, -PIVOT_Y, 0.0F);

        // Kopfneigung kompensieren (nur waehrend dieses Render-Aufrufs)
        tiltedPlayer = player;
        savedXRot = player.getXRot();
        savedXRotO = player.xRotO;
        player.setXRot(savedXRot - tilt);
        player.xRotO = savedXRotO - tilt;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPost(RenderPlayerEvent.Post event) {
        if (tiltedPlayer != null && tiltedPlayer == event.getEntity()) {
            tiltedPlayer.setXRot(savedXRot);
            tiltedPlayer.xRotO = savedXRotO;
            tiltedPlayer = null;
            event.getPoseStack().popPose();
        }
    }
}
