package com.finndog.locatenext.client;

// Unconditional: most loaders and versions below name the HUD layer with a mod id.
import com.finndog.locatenext.LocateNext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.jetbrains.annotations.Nullable;
//? if >=26.1 {
/*import net.minecraft.client.gui.GuiGraphicsExtractor;
*///?} else {
import net.minecraft.client.gui.GuiGraphics;
//?}

// Each loader's HUD hook, per era. Fabric replaced its callback with a layer registry at 1.21.6.
//? if fabric && <1.21.6 {
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
//?}
//? if fabric && >=1.21.6 {
/*import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
*///?}
//? if neoforge && <1.20.5 {
/*import net.neoforged.neoforge.client.event.RegisterGuiOverlaysEvent;
*///?}
//? if neoforge && >=1.20.5 {
/*import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
*///?}
// Forge dropped its overlay registry at 1.20.6, when vanilla's HUD became layered, and only added
// one back at 1.21.4. In between, nothing hands a mod the HUD's graphics except the event that
// lets mods move the chat box, which fires once per frame while the HUD is drawn.
//? if forge && <1.20.4 {
/*import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
*///?}
//? if forge && >=1.20.4 && <1.21.4 {
/*import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
*///?}
//? if forge && >=1.21.4 {
/*import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
*///?}

/**
 * Draws the structure piece you're standing in, top left, as {@code PiecePayload} reports it.
 *
 * <p>The client can't work this out itself, since structure pieces never leave the server, so it
 * only shows what it was last told. Each loader's HUD hook is registered from here, the same way
 * {@link LocateNextKeys} owns its key mappings; the entrypoints just pass their events in.
 */
public final class PieceHud {

    private static final int X = 4;
    private static final int Y = 4;
    private static final int LINE_HEIGHT = 10;
    /** The debug screen's own backdrop, so the two read as the same kind of thing. */
    private static final int COLOUR_BACKGROUND = 0x90505050;
    private static final int COLOUR_STRUCTURE = 0xFFFFFF55;
    private static final int COLOUR_PIECE = 0xFFFFFFFF;

    private static String structure = "";
    private static String piece = "";
    /**
     * The connection the piece arrived on. A server without LocateNext never sends the empty
     * answer that would clear it, so a piece from the previous server is ignored rather than drawn.
     */
    @Nullable
    private static ClientPacketListener connection;

    private PieceHud() {
    }

    public static void accept(String structure, String piece) {
        PieceHud.structure = structure;
        PieceHud.piece = piece;
        PieceHud.connection = Minecraft.getInstance().getConnection();
    }

    //? if >=26.1 {
    /*public static void render(GuiGraphicsExtractor graphics) {
    *///?} else {
    public static void render(GuiGraphics graphics) {
    //?}
        Minecraft minecraft = Minecraft.getInstance();
        if (structure.isEmpty() || minecraft.getConnection() != connection || hidden(minecraft)) {
            return;
        }
        Font font = minecraft.font;
        int width = Math.max(font.width(structure), font.width(piece));
        graphics.fill(X - 2, Y - 2, X + width + 2, Y + 2 * LINE_HEIGHT, COLOUR_BACKGROUND);
        //? if >=26.1 {
        /*graphics.text(font, structure, X, Y, COLOUR_STRUCTURE, false);
        graphics.text(font, piece, X, Y + LINE_HEIGHT, COLOUR_PIECE, false);
        *///?} else {
        graphics.drawString(font, structure, X, Y, COLOUR_STRUCTURE, false);
        graphics.drawString(font, piece, X, Y + LINE_HEIGHT, COLOUR_PIECE, false);
        //?}
    }

    /**
     * Hidden along with the rest of the HUD (F1), and while the debug screen is up, which fills
     * the same corner. 26.2 moved F1's flag from the options to the HUD itself, and 1.20.2 moved the
     * debug screen's out of the options into its own overlay.
     */
    private static boolean hidden(Minecraft minecraft) {
        //? if >=26.2 {
        /*return minecraft.gui.hud.isHidden() || minecraft.getDebugOverlay().showDebugScreen();
        *///?}
        //? if >=1.20.2 && <26.2 {
        return minecraft.options.hideGui || minecraft.getDebugOverlay().showDebugScreen();
        //?}
        //? if <1.20.2 {
        /*return minecraft.options.hideGui || minecraft.options.renderDebug;
        *///?}
    }

    // ------------------------------------------------------------------ HUD hooks
    // The lambdas differ only in what else the hook passes alongside the graphics: a partial tick
    // or DeltaTracker that this HUD has no use for, the screen size on the oldest overlay APIs,
    // and nothing at all from 26.4 on Fabric and NeoForge.

    //? if fabric && >=26.4 {
    /*public static void register() {
        HudElementRegistry.addLast(LocateNext.id("piece"), PieceHud::render);
    }
    *///?}
    //? if fabric && >=1.21.6 && <26.4 {
    /*public static void register() {
        HudElementRegistry.addLast(LocateNext.id("piece"), (graphics, tick) -> render(graphics));
    }
    *///?}
    //? if fabric && <1.21.6 {
    public static void register() {
        HudRenderCallback.EVENT.register((graphics, tick) -> render(graphics));
    }
    //?}

    //? if neoforge && >=26.4 {
    /*public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LocateNext.id("piece"), PieceHud::render);
    }
    *///?}
    //? if neoforge && >=1.20.5 && <26.4 {
    /*public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LocateNext.id("piece"), (graphics, tick) -> render(graphics));
    }
    *///?}
    //? if neoforge && <1.20.5 {
    /*public static void registerLayer(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll(LocateNext.id("piece"), (gui, graphics, partialTick, width, height) -> render(graphics));
    }
    *///?}

    //? if forge && <1.20.4 {
    /*public static void registerLayer(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("piece", (gui, graphics, partialTick, width, height) -> render(graphics));
    }
    *///?}
    //? if forge && >=1.20.4 && <1.21.4 {
    /*public static void onChatOverlay(CustomizeGuiOverlayEvent.Chat event) {
        render(event.getGuiGraphics());
    }
    *///?}
    // A LayeredDraw.Layer up to 1.21.5, a ForgeLayer after; the same lambda fits both.
    //? if forge && >=1.21.4 {
    /*public static void registerLayer(AddGuiOverlayLayersEvent event) {
        event.getLayeredDraw().add(LocateNext.id("piece"), (graphics, tick) -> render(graphics));
    }
    *///?}
}
