package com.finndog.locatenext.net;

import net.minecraft.server.level.ServerPlayer;

import java.util.function.BiConsumer;

//? if fabric {
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
//?}
//? if fabric && >=1.20.5 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//?}
//? if fabric && <1.20.5 {
/*import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.FriendlyByteBuf;
*///?}
//? if neoforge {
/*import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.PacketDistributor;
*///?}
// Forge's own SimpleChannel needs an explicit channel reference to send on, unlike NeoForge's
// PacketDistributor (no channel concept) or Fabric's connection-bound ServerPlayNetworking. That
// channel is created and its messages registered in the loader entrypoint (see forge/), which is
// also where its API genuinely forked across versions: 1.20.1 predates Forge's own move from
// net.minecraftforge.network.simple.SimpleChannel to net.minecraftforge.network.SimpleChannel plus
// the messageBuilder API, and 1.21.6 replaced FMLJavaModLoadingContext/getModEventBus with
// EventBus 7's bus groups. Confirmed against the real 1.20.1/1.20.4/1.20.6/1.21.1 Forge sources.
//? if forge {
/*import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
*///?}
//? if forge && <1.20.4 {
/*import net.minecraftforge.network.PacketDistributor;
import com.finndog.locatenext.forge.LocateNextForgeLegacy;
*///?}
//? if forge && >=1.20.4 && <1.21.6 {
/*import net.minecraftforge.network.PacketDistributor;
import com.finndog.locatenext.forge.LocateNextForge;
*///?}
// EventBus 7 (1.21.6+) left SimpleChannel/ChannelBuilder/PacketDistributor untouched — confirmed
// against the real 1.21.11 sources — so this send-side shape is identical to the block above it,
// just pointed at LocateNextForgeEventBus7's channel.
//? if forge && >=1.21.6 {
/*import net.minecraftforge.network.PacketDistributor;
import com.finndog.locatenext.forge.LocateNextForgeEventBus7;
*///?}

/**
 * The server half of networking, with the two Fabric eras and NeoForge behind one set of calls.
 *
 * <p>1.20.5 replaced channel-plus-buffer with typed {@code CustomPacketPayload}s and a codec
 * registry. The wire format is identical either way — each payload's own {@code write}/{@code read}
 * is the whole of it — so only registration and sending differ, and they differ here rather than
 * at every call site. The methods are deliberately one-per-payload rather than generic: bridging a
 * channel API and a typed API through one generic signature needs casts and a channel-to-type
 * lookup that buy nothing.
 *
 * <p>One behavioural difference is load-bearing: the old Fabric API invokes handlers on the netty
 * thread, where the new one already dispatches to the main thread. The handlers below therefore hop
 * to the server thread explicitly on the old path — touching player or world state from netty would
 * be a race that only shows up under load.
 *
 * <p>NeoForge has no equivalent of {@link #registerTypes}, {@link #onNavigate} or
 * {@link #onSelectMod} — it registers payload types and handlers together in one step, from the
 * NeoForge entrypoint's {@code RegisterPayloadHandlersEvent} listener. Those three methods are
 * therefore Fabric-only; only {@link #send} has a NeoForge body, since sending is the one call this
 * class needs to make on behalf of loader-agnostic code such as {@code NavigationManager}.
 */
public final class Net {

    private Net() {
    }

    /** Fabric only — called once on both sides during mod init, before any receiver is registered. */
    public static void registerTypes() {
        // 26.1 renamed these to match vanilla's clientbound/serverbound wording.
        //? if fabric && >=26.1 {
        /*PayloadTypeRegistry.clientboundPlay().register(StructureIndexPayload.TYPE, StructureIndexPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(NavStatePayload.TYPE, NavStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PiecePayload.TYPE, PiecePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(NavigatePayload.TYPE, NavigatePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SelectModPayload.TYPE, SelectModPayload.CODEC);
        *///?}
        //? if fabric && >=1.20.5 && <26.1 {
        PayloadTypeRegistry.playS2C().register(StructureIndexPayload.TYPE, StructureIndexPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(NavStatePayload.TYPE, NavStatePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(PiecePayload.TYPE, PiecePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(NavigatePayload.TYPE, NavigatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(SelectModPayload.TYPE, SelectModPayload.CODEC);
        //?}
        // Below 1.20.5 on Fabric: nothing to declare — the old API keys packets by channel id at
        // receiver registration. On NeoForge: nothing to declare here at all — see the class doc.
    }

    // NeoForge and Forge make a channel optional for both directions at once, so the flag is only
    // set on a dedicated server: clients without the mod can join it, while a client that has the
    // mod keeps refusing servers that lack it, because ClientNet sends without a channel check.
    //? if neoforge && <1.21.9 {
    /*public static boolean dedicatedServer() {
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
    }
    *///?}
    //? if neoforge && >=1.21.9 {
    /*public static boolean dedicatedServer() {
        return FMLEnvironment.getDist() == Dist.DEDICATED_SERVER;
    }
    *///?}
    //? if forge {
    /*public static boolean dedicatedServer() {
        return FMLEnvironment.dist == Dist.DEDICATED_SERVER;
    }
    *///?}

    /** Fabric only. */
    public static void onNavigate(BiConsumer<ServerPlayer, NavigatePayload> handler) {
        //? if fabric && >=1.20.5 {
        ServerPlayNetworking.registerGlobalReceiver(NavigatePayload.TYPE, (payload, context) ->
                handler.accept(context.player(), payload));
        //?}
        //? if fabric && <1.20.5 {
        /*ServerPlayNetworking.registerGlobalReceiver(NavigatePayload.ID,
                (server, player, listener, buf, sender) -> {
                    NavigatePayload payload = NavigatePayload.read(buf);
                    server.execute(() -> handler.accept(player, payload));
                });
        *///?}
    }

    /** Fabric only. */
    public static void onSelectMod(BiConsumer<ServerPlayer, SelectModPayload> handler) {
        //? if fabric && >=1.20.5 {
        ServerPlayNetworking.registerGlobalReceiver(SelectModPayload.TYPE, (payload, context) ->
                handler.accept(context.player(), payload));
        //?}
        //? if fabric && <1.20.5 {
        /*ServerPlayNetworking.registerGlobalReceiver(SelectModPayload.ID,
                (server, player, listener, buf, sender) -> {
                    SelectModPayload payload = SelectModPayload.read(buf);
                    server.execute(() -> handler.accept(player, payload));
                });
        *///?}
    }

    public static void send(ServerPlayer player, StructureIndexPayload payload) {
        //? if fabric && >=1.20.5 {
        if (ServerPlayNetworking.canSend(player, StructureIndexPayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        //?}
        //? if fabric && <1.20.5 {
        /*if (ServerPlayNetworking.canSend(player, StructureIndexPayload.ID)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            payload.write(buf);
            ServerPlayNetworking.send(player, StructureIndexPayload.ID, buf);
        }
        *///?}
        //? if neoforge && >=1.20.5 {
        /*if (player.connection.hasChannel(StructureIndexPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
        *///?}
        //? if neoforge && <1.20.5 {
        /*if (player.connection.isConnected(StructureIndexPayload.ID)) {
            PacketDistributor.PLAYER.with(player).send(payload);
        }
        *///?}
        //? if forge && <1.20.4 {
        /*if (LocateNextForgeLegacy.CHANNEL.isRemotePresent(player.connection.connection)) {
            LocateNextForgeLegacy.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
        *///?}
        //? if forge && >=1.20.4 && <1.21.6 {
        /*if (LocateNextForge.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForge.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        }
        *///?}
        //? if forge && >=1.21.6 {
        /*if (LocateNextForgeEventBus7.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForgeEventBus7.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        }
        *///?}
    }

    public static void send(ServerPlayer player, NavStatePayload payload) {
        //? if fabric && >=1.20.5 {
        if (ServerPlayNetworking.canSend(player, NavStatePayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
        }
        //?}
        //? if fabric && <1.20.5 {
        /*if (ServerPlayNetworking.canSend(player, NavStatePayload.ID)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            payload.write(buf);
            ServerPlayNetworking.send(player, NavStatePayload.ID, buf);
        }
        *///?}
        //? if neoforge && >=1.20.5 {
        /*if (player.connection.hasChannel(NavStatePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
        *///?}
        //? if neoforge && <1.20.5 {
        /*if (player.connection.isConnected(NavStatePayload.ID)) {
            PacketDistributor.PLAYER.with(player).send(payload);
        }
        *///?}
        //? if forge && <1.20.4 {
        /*if (LocateNextForgeLegacy.CHANNEL.isRemotePresent(player.connection.connection)) {
            LocateNextForgeLegacy.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
        }
        *///?}
        //? if forge && >=1.20.4 && <1.21.6 {
        /*if (LocateNextForge.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForge.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        }
        *///?}
        //? if forge && >=1.21.6 {
        /*if (LocateNextForgeEventBus7.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForgeEventBus7.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
        }
        *///?}
    }

    /**
     * Unlike the other sends, reports whether the payload went out. The piece HUD only sends when
     * its answer changes, so it must not record an answer as sent while the client can't yet take
     * it: on 1.20.1 the client announces its channels a few ticks after joining.
     */
    public static boolean send(ServerPlayer player, PiecePayload payload) {
        //? if fabric && >=1.20.5 {
        if (ServerPlayNetworking.canSend(player, PiecePayload.TYPE)) {
            ServerPlayNetworking.send(player, payload);
            return true;
        }
        //?}
        //? if fabric && <1.20.5 {
        /*if (ServerPlayNetworking.canSend(player, PiecePayload.ID)) {
            FriendlyByteBuf buf = PacketByteBufs.create();
            payload.write(buf);
            ServerPlayNetworking.send(player, PiecePayload.ID, buf);
            return true;
        }
        *///?}
        //? if neoforge && >=1.20.5 {
        /*if (player.connection.hasChannel(PiecePayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, payload);
            return true;
        }
        *///?}
        //? if neoforge && <1.20.5 {
        /*if (player.connection.isConnected(PiecePayload.ID)) {
            PacketDistributor.PLAYER.with(player).send(payload);
            return true;
        }
        *///?}
        //? if forge && <1.20.4 {
        /*if (LocateNextForgeLegacy.CHANNEL.isRemotePresent(player.connection.connection)) {
            LocateNextForgeLegacy.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
            return true;
        }
        *///?}
        //? if forge && >=1.20.4 && <1.21.6 {
        /*if (LocateNextForge.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForge.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
            return true;
        }
        *///?}
        //? if forge && >=1.21.6 {
        /*if (LocateNextForgeEventBus7.CHANNEL.isRemotePresent(player.connection.getConnection())) {
            LocateNextForgeEventBus7.CHANNEL.send(payload, PacketDistributor.PLAYER.with(player));
            return true;
        }
        *///?}
        return false;
    }
}
