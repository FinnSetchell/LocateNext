package com.finndog.locatenext.forge;

// Forge 1.21.6+ client entrypoint. EventBus 7 moved RegisterKeyMappingsEvent and TickEvent onto
// their own static buses (RegisterKeyMappingsEvent.BUS, TickEvent.ClientTickEvent.Post.BUS), so they
// are wired by hand here. The mod's constructor calls init() on the client only: Forge fires
// RegisterKeyMappingsEvent while it reads the options, before client setup, so a listener added at
// client setup misses it and the keys work but never show in Controls or get saved. The piece HUD's
// layer has the same timing: Forge asks for layers once, when the HUD is first built. Kept as a whole
// separate file rather than an inner version split, since Stonecutter does not resolve //? markers
// nested inside another //? block.
//? if forge && >=1.21.6 {

/*import com.finndog.locatenext.client.LocateNextKeys;
import com.finndog.locatenext.client.PieceHud;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

public final class LocateNextForgeClientEventBus7 {

    private LocateNextForgeClientEventBus7() {
    }

    public static void init() {
        LocateNextKeys.create();
        RegisterKeyMappingsEvent.BUS.addListener(LocateNextKeys::registerAll);
        TickEvent.ClientTickEvent.Post.BUS.addListener(tick -> LocateNextKeys.tick());
        AddGuiOverlayLayersEvent.BUS.addListener(PieceHud::registerLayer);
    }
}
*///?}
