package com.finndog.locatenext.server;

import com.finndog.locatenext.command.LocateNextCommand;
import com.finndog.locatenext.net.Net;
import com.finndog.locatenext.net.PiecePayload;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import org.jetbrains.annotations.Nullable;
//? if <1.21.5 {
import com.finndog.locatenext.LocateNext;
import com.mojang.datafixers.util.Either;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Works out which structure piece each player is standing in and sends it for the piece HUD.
 *
 * <p>Pieces only exist on the server (the client never receives structure starts), so this has to
 * run here rather than on the client, or it would see nothing on a dedicated server.
 */
public final class PieceTracker {

    /** Server ticks between checks: four times a second, quick enough to follow someone walking. */
    private static final int INTERVAL = 5;

    /**
     * What each player was last sent, so a payload goes out only when the answer changes. Keyed by
     * the player object rather than its UUID: rejoining or respawning makes a new one, which then
     * gets the current answer without anything having to clear the old entry.
     */
    private static final Map<ServerPlayer, PiecePayload> SENT = new WeakHashMap<>();

    private PieceTracker() {
    }

    public static void tick(MinecraftServer server) {
        if (server.getTickCount() % INTERVAL != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            // Only for players who could use the commands: a server that installs LocateNext for
            // its operators shouldn't show everyone else what structure they're standing in.
            boolean shown = NavigationManager.state(player).pieceHud() && LocateNextCommand.canUse(player);
            PiecePayload now = shown ? locate(player) : PiecePayload.NONE;
            if (!now.equals(SENT.get(player)) && Net.send(player, now)) {
                SENT.put(player, now);
            }
        }
    }

    /** The innermost piece whose bounding box contains the player, across every structure there. */
    private static PiecePayload locate(ServerPlayer player) {
        BlockPos pos = player.blockPosition();
        StructureManager structures = Players.level(player).structureManager();
        Registry<Structure> registry = StructureCatalog.registry(Players.server(player));

        Structure bestStructure = null;
        StructurePiece bestPiece = null;
        long bestVolume = Long.MAX_VALUE;
        for (Map.Entry<Structure, LongSet> entry : structures.getAllStructuresAt(pos).entrySet()) {
            List<StructureStart> starts = new ArrayList<>();
            structures.fillStartsForStructure(entry.getKey(), entry.getValue(), starts::add);
            for (StructureStart start : starts) {
                for (StructurePiece piece : start.getPieces()) {
                    BoundingBox box = piece.getBoundingBox();
                    long volume = (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
                    if (volume < bestVolume && box.isInside(pos)) {
                        bestStructure = entry.getKey();
                        bestPiece = piece;
                        bestVolume = volume;
                    }
                }
            }
        }
        if (bestPiece == null) {
            return PiecePayload.NONE;
        }
        ResourceLocation structureId = registry.getKey(bestStructure);
        return new PiecePayload(structureId == null ? "?" : structureId.toString(), pieceId(bestPiece));
    }

    /**
     * A jigsaw piece is named by its template, which is what you'd look up in the mod. Anything
     * else (a jigsaw feature or list element, or a hand-coded piece such as a stronghold room) is
     * named by its registered type, which is the most specific name it has.
     */
    private static String pieceId(StructurePiece piece) {
        if (piece instanceof PoolElementStructurePiece jigsaw) {
            StructurePoolElement element = jigsaw.getElement();
            ResourceLocation template = element instanceof SinglePoolElement single ? template(single) : null;
            if (template != null) {
                return template.toString();
            }
            ResourceLocation type = BuiltInRegistries.STRUCTURE_POOL_ELEMENT.getKey(element.getType());
            if (type != null) {
                return type.toString();
            }
        }
        ResourceLocation type = BuiltInRegistries.STRUCTURE_PIECE.getKey(piece.getType());
        return type == null ? piece.getClass().getSimpleName() : type.toString();
    }

    // 1.21.5 added a public getter for the template. It throws for a template built in code rather
    // than loaded from a file, which no datapack can make, but one bad structure shouldn't take
    // the server tick down with it.
    //? if >=1.21.5 {
    /*@Nullable
    private static ResourceLocation template(SinglePoolElement element) {
        try {
            return element.getTemplateLocation();
        } catch (RuntimeException inlineTemplate) {
            return null;
        }
    }
    *///?}

    // Below 1.21.5 the template is only in a protected field. It's found by its type rather than
    // its name, because the name differs between the mappings each loader runs on (intermediary on
    // Fabric, SRG on Forge 1.20.1), while the type is a library class every loader leaves alone.
    //? if <1.21.5 {
    @Nullable
    private static final Field TEMPLATE = templateField();

    @Nullable
    private static Field templateField() {
        for (Field field : SinglePoolElement.class.getDeclaredFields()) {
            if (field.getType() == Either.class && !Modifier.isStatic(field.getModifiers())) {
                try {
                    field.setAccessible(true);
                    return field;
                } catch (RuntimeException e) {
                    LocateNext.LOGGER.warn("Piece HUD can't read jigsaw templates; showing element types instead", e);
                    return null;
                }
            }
        }
        LocateNext.LOGGER.warn("Piece HUD found no template field; showing element types instead");
        return null;
    }

    @Nullable
    private static ResourceLocation template(SinglePoolElement element) {
        if (TEMPLATE == null) {
            return null;
        }
        try {
            return ((Either<?, ?>) TEMPLATE.get(element)).left()
                    .map(left -> (ResourceLocation) left)
                    .orElse(null);
        } catch (IllegalAccessException e) {
            return null;
        }
    }
    //?}
}
