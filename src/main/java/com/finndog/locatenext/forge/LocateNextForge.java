package com.finndog.locatenext.forge;

// Forge 1.20.4-1.21.5 common entrypoint (>=1.20.4, below the 1.21.6 EventBus 7 rewrite — see
// LocateNextForgeEventBus7 for that sibling). Forge's own networking moved from
// net.minecraftforge.network.simple.SimpleChannel to net.minecraftforge.network.SimpleChannel at
// 1.20.4, replacing the plain registerMessage(...) convenience method with the messageBuilder
// API and swapping send(target, msg) for send(msg, target) — see LocateNextForgeLegacy for the
// <1.20.4 sibling this duplicates the command/sync wiring of. Kept as a whole separate file rather
// than an inner version split, since Stonecutter does not resolve //? markers nested inside
// another //? block.
//? if forge && >=1.20.4 && <1.21.6 {

/*import com.finndog.locatenext.LocateNext;
import com.finndog.locatenext.client.ClientStructureIndex;
import com.finndog.locatenext.client.PieceHud;
import com.finndog.locatenext.command.LocateNextCommand;
import com.finndog.locatenext.net.NavStatePayload;
import com.finndog.locatenext.net.NavigatePayload;
import com.finndog.locatenext.net.Net;
import com.finndog.locatenext.net.PiecePayload;
import com.finndog.locatenext.net.SelectModPayload;
import com.finndog.locatenext.net.StructureIndexPayload;
import com.finndog.locatenext.server.NavigationManager;
import com.finndog.locatenext.server.PieceTracker;
import com.finndog.locatenext.server.Players;
import com.finndog.locatenext.server.StructureCatalog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.SimpleChannel;

// Forge entrypoint (common — loaded on the dedicated server too). Payload registration lives here,
// same as the <1.20.4 sibling; only the channel-building and message-builder calls changed shape
// (see Net#send and CHANNEL below).
@Mod(LocateNext.MOD_ID)
public final class LocateNextForge {

    public static final SimpleChannel CHANNEL = createChannel();

    private static SimpleChannel createChannel() {
        ChannelBuilder builder = ChannelBuilder
                .named(LocateNext.id("main"))
                .networkProtocolVersion(1);
        if (Net.dedicatedServer()) {
            builder = builder.optional();
        }
        return builder.simpleChannel();
    }

    public LocateNextForge() {
        registerPayloads();

        MinecraftForge.EVENT_BUS.addListener(this::onRegisterCommands);
        MinecraftForge.EVENT_BUS.addListener(this::onDatapackSync);
        MinecraftForge.EVENT_BUS.addListener(this::onServerTick);

        LocateNext.LOGGER.info("LocateNext ready — /locatenext mod <modid>, then arrow keys.");
    }

    private static void registerPayloads() {
        int id = 0;
        CHANNEL.messageBuilder(NavigatePayload.class, id++)
                .encoder(NavigatePayload::write)
                .decoder(NavigatePayload::read)
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        NavigationManager.navigate(player, payload);
                    }
                })
                .add();

        CHANNEL.messageBuilder(SelectModPayload.class, id++)
                .encoder(SelectModPayload::write)
                .decoder(SelectModPayload::read)
                .consumerMainThread((payload, context) -> {
                    ServerPlayer player = context.getSender();
                    if (player != null) {
                        NavigationManager.selectMod(player, payload.namespace());
                    }
                })
                .add();

        CHANNEL.messageBuilder(StructureIndexPayload.class, id++)
                .encoder(StructureIndexPayload::write)
                .decoder(StructureIndexPayload::read)
                .consumerMainThread((payload, context) -> ClientStructureIndex.accept(payload.structures()))
                .add();

        CHANNEL.messageBuilder(NavStatePayload.class, id++)
                .encoder(NavStatePayload::write)
                .decoder(NavStatePayload::read)
                .consumerMainThread((payload, context) -> ClientStructureIndex.acceptState(payload.namespace(), payload.index()))
                .add();

        // PieceHud has client-only imports, unlike ClientStructureIndex. That's still safe here:
        // the JVM only resolves it when the handler runs, which is only ever on a client.
        CHANNEL.messageBuilder(PiecePayload.class, id)
                .encoder(PiecePayload::write)
                .decoder(PiecePayload::read)
                .consumerMainThread((payload, context) -> PieceHud.accept(payload.structure(), payload.piece()))
                .add();
    }

    private void onServerTick(TickEvent.ServerTickEvent.Post event) {
        PieceTracker.tick(event.getServer());
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        LocateNextCommand.register(event.getDispatcher());
    }

    // Fires both on a fresh player join and on a /reload, covering the same two cases Fabric
    // handles with ServerPlayConnectionEvents.JOIN and ServerLifecycleEvents.END_DATA_PACK_RELOAD.
    private void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) {
            ServerPlayer player = event.getPlayer();
            sendIndex(player);
            NavigationManager.syncState(player);
            return;
        }
        for (ServerPlayer player : event.getPlayerList().getPlayers()) {
            sendIndex(player);
            refreshSelection(player);
        }
    }

    private static void sendIndex(ServerPlayer player) {
        com.finndog.locatenext.net.Net.send(player, new StructureIndexPayload(StructureCatalog.allIds(Players.server(player))));
    }

    // Rebuilds a player's list against the reloaded registry, keeping their position if possible.
    private static void refreshSelection(ServerPlayer player) {
        var state = NavigationManager.state(player);
        if (!state.hasSelection()) {
            return;
        }
        var structures = StructureCatalog.byNamespace(Players.server(player)).get(state.namespace());
        if (structures == null || structures.isEmpty()) {
            state.clear();
        } else {
            state.reselect(structures);
        }
        NavigationManager.markDirty(player);
        NavigationManager.syncState(player);
    }
}
*///?}
