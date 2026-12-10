package com.finndog.locatenext.forge;

// The piece HUD's hook for the nodes LocateNextForgeClient covers (1.20.4 to 1.21.5). Forge's HUD
// hook changed inside that range, at 1.21.4 (see PieceHud), and a subscriber has to name its
// event's type, so this is a whole class per era rather than a split nested inside
// LocateNextForgeClient, since Stonecutter does not resolve //? markers nested inside another
// //? block. Both are scanned when the mod is constructed, which is before Forge builds the HUD.
//? if forge && >=1.20.4 && <1.21.4 {

/*import com.finndog.locatenext.LocateNext;
import com.finndog.locatenext.client.PieceHud;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LocateNext.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class LocateNextForgeClientHud {

    private LocateNextForgeClientHud() {
    }

    @SubscribeEvent
    public static void onChatOverlay(CustomizeGuiOverlayEvent.Chat event) {
        PieceHud.onChatOverlay(event);
    }
}
*///?}

//? if forge && >=1.21.4 && <1.21.6 {

/*import com.finndog.locatenext.LocateNext;
import com.finndog.locatenext.client.PieceHud;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LocateNext.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LocateNextForgeClientHud {

    private LocateNextForgeClientHud() {
    }

    @SubscribeEvent
    public static void onAddGuiOverlayLayers(AddGuiOverlayLayersEvent event) {
        PieceHud.registerLayer(event);
    }
}
*///?}
