package com.animepowers.server;

import com.animepowers.AnimePowers;
import com.animepowers.network.ModNetwork;
import com.animepowers.network.WingsStatePacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Serverseitige Logik der Fire Wings: Toggle, Cooldown, Flugrechte, Fallschaden-Schutz
 * und Synchronisation an alle Spieler, die den Besitzer sehen koennen.
 */
@Mod.EventBusSubscriber(modid = AnimePowers.MOD_ID)
public final class WingsManager {
    /** 3 Sekunden Cooldown nach dem Deaktivieren. */
    public static final int COOLDOWN_TICKS = 60;
    /** Fluggeschwindigkeit mit Fluegeln (Vanilla-Creative: 0.05). */
    public static final float FLY_SPEED = 0.07F;
    public static final float DEFAULT_FLY_SPEED = 0.05F;

    private static final Map<UUID, State> STATES = new HashMap<>();

    private static final class State {
        boolean active;
        long cooldownUntil;
        boolean safeLanding;
    }

    private WingsManager() {
    }

    // ------------------------------------------------------------------ Toggle

    public static void toggle(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        State state = STATES.computeIfAbsent(player.getUUID(), id -> new State());
        if (state.active) {
            deactivate(player, state);
        } else {
            activate(player, state);
        }
    }

    private static void activate(ServerPlayer player, State state) {
        long now = player.level().getGameTime();
        if (now < state.cooldownUntil) {
            int seconds = (int) Math.ceil((state.cooldownUntil - now) / 20.0D);
            player.displayClientMessage(
                    Component.translatable("message.animepowers.fire_wings.cooldown", seconds), true);
            return;
        }

        state.active = true;
        state.safeLanding = false;

        Abilities abilities = player.getAbilities();
        if (!player.isCreative()) {
            abilities.mayfly = true;
            abilities.flying = true;
        }
        abilities.setFlyingSpeed(FLY_SPEED);
        player.onUpdateAbilities();

        // kleiner Startimpuls, wenn der Spieler am Boden steht
        if (player.onGround()) {
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, 0.45D, motion.z);
            player.hurtMarked = true;
        }
        player.fallDistance = 0.0F;

        player.level().playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1.0F, 0.9F);

        sendState(player, true);
    }

    private static void deactivate(ServerPlayer player, State state) {
        state.active = false;
        state.cooldownUntil = player.level().getGameTime() + COOLDOWN_TICKS;
        state.safeLanding = !player.onGround();

        restoreAbilities(player);

        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRE_EXTINGUISH,
                SoundSource.PLAYERS, 1.0F, 1.0F);

        sendState(player, false);
    }

    /** Nimmt Flugrechte und Geschwindigkeit zurueck (Creative/Spectator behalten ihre Rechte). */
    private static void restoreAbilities(ServerPlayer player) {
        Abilities abilities = player.getAbilities();
        abilities.setFlyingSpeed(DEFAULT_FLY_SPEED);
        if (!player.isCreative() && !player.isSpectator()) {
            abilities.mayfly = false;
            abilities.flying = false;
        }
        player.onUpdateAbilities();
    }

    private static void sendState(ServerPlayer player, boolean active) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new WingsStatePacket(player.getUUID(), active));
    }

    // ------------------------------------------------------------------ Events

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide()) {
            return;
        }
        if (!(event.player instanceof ServerPlayer player)) {
            return;
        }
        State state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }

        if (state.active) {
            if (player.isSpectator()) {
                deactivate(player, state);
                return;
            }
            // Falls etwas anderes (z.B. Gamemode-Wechsel) die Flugrechte zurueckgesetzt hat
            Abilities abilities = player.getAbilities();
            if (!player.isCreative() && !abilities.mayfly) {
                abilities.mayfly = true;
                abilities.flying = true;
                player.onUpdateAbilities();
            }
            if (abilities.getFlyingSpeed() != FLY_SPEED) {
                abilities.setFlyingSpeed(FLY_SPEED);
                player.onUpdateAbilities();
            }
            player.fallDistance = 0.0F;
        } else {
            if (state.safeLanding && player.onGround()) {
                state.safeLanding = false;
            }
            // Eintrag aufraeumen, wenn nichts mehr offen ist
            if (!state.safeLanding && player.level().getGameTime() >= state.cooldownUntil) {
                STATES.remove(player.getUUID());
            }
        }
    }

    /** Kein Fallschaden mit Fluegeln und bis zur Landung nach dem Deaktivieren in der Luft. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        State state = STATES.get(player.getUUID());
        if (state != null && (state.active || state.safeLanding)) {
            event.setCanceled(true);
            state.safeLanding = false;
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State state = STATES.remove(player.getUUID());
            if (state != null && state.active) {
                sendState(player, false);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        STATES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State state = STATES.remove(player.getUUID());
            if (state != null && state.active) {
                // Flugrechte zuruecksetzen, bevor der Spieler gespeichert wird
                restoreAbilities(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // Nach einem Absturz koennten noch Fluegel-Werte gespeichert sein: bereinigen
        Abilities abilities = player.getAbilities();
        if (Math.abs(abilities.getFlyingSpeed() - FLY_SPEED) < 0.0001F && !STATES.containsKey(player.getUUID())) {
            restoreAbilities(player);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            State state = STATES.get(player.getUUID());
            if (state != null && state.active) {
                sendState(player, true);
            }
        }
    }

    /** Ein Spieler sieht einen anderen Spieler neu: Fluegel-Status mitschicken. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer viewer) {
            State state = STATES.get(target.getUUID());
            if (state != null && state.active) {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer),
                        new WingsStatePacket(target.getUUID(), true));
            }
        }
    }
}
