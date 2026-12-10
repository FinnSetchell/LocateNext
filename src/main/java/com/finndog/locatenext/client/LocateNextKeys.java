package com.finndog.locatenext.client;

import com.finndog.locatenext.net.NavigatePayload;
import com.mojang.blaze3d.platform.InputConstants;
// Unconditional: 1.21.9's keybind Category is built from a mod id, below the 26.1 module rename.
import com.finndog.locatenext.LocateNext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
// 26.3 dropped GLFW entirely (Minecraft's windowing moved to SDL) and InputConstants gained its
// own KEY_* constants, so GLFW's raw key codes are only needed below that.
//? if <26.3 {
import org.lwjgl.glfw.GLFW;
//?}

//? if fabric {
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//?}
// 26.1 renamed Fabric's module from key-binding to key-mapping, matching vanilla's own name.
//? if fabric && >=26.1 {
/*import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
*///?}
//? if fabric && <26.1 {
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//?}
//? if neoforge {
/*import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
*///?}
// Forge's own RegisterKeyMappingsEvent is a distinct type from NeoForge's, but registers the same
// way (event.register(KeyMapping)), so the create()/registerAll() body just below is shared.
//? if forge {
/*import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
*///?}

/**
 * Arrow keys drive the cursor. They are unbound in vanilla, so this steals nothing — and holding
 * one repeats naturally through {@code consumeClick}.
 *
 * <p>Fabric creates, registers and hooks the tick loop for these all in {@link #register}. NeoForge
 * can only register a {@link KeyMapping} from inside {@code RegisterKeyMappingsEvent}, so there the
 * client entrypoint calls {@link #create} eagerly and {@link #registerAll} from that event, then
 * hooks {@link #tick} itself from {@code ClientTickEvent.Post}.
 */
public final class LocateNextKeys {

    // 1.21.9 made the category a registered value keyed by an Identifier rather than a bare
    // translation key, so the lang file carries both spellings.
    //? if >=1.21.9 {
    /*private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LocateNext.id("main"));
    *///?} else {
    private static final String CATEGORY = "key.categories.locatenext";
    //?}

    private static KeyMapping next;
    private static KeyMapping prev;
    private static KeyMapping variantNext;
    private static KeyMapping variantPrev;
    private static KeyMapping menu;
    private static KeyMapping pieceHud;

    private LocateNextKeys() {
    }

    // 26.3 dropped GLFW's raw key codes for InputConstants' own KEY_* constants and renamed the
    // KEYSYM key type to KEYBOARD; see the import note above. Shared by every loader below.
    //? if >=26.3 {
    /*private static final InputConstants.Type KEY_TYPE = InputConstants.Type.KEYBOARD;
    private static final int KEY_RIGHT = InputConstants.KEY_RIGHT;
    private static final int KEY_LEFT = InputConstants.KEY_LEFT;
    private static final int KEY_UP = InputConstants.KEY_UP;
    private static final int KEY_DOWN = InputConstants.KEY_DOWN;
    private static final int KEY_BACKSLASH = InputConstants.KEY_BACKSLASH;
    *///?} else {
    private static final InputConstants.Type KEY_TYPE = InputConstants.Type.KEYSYM;
    private static final int KEY_RIGHT = GLFW.GLFW_KEY_RIGHT;
    private static final int KEY_LEFT = GLFW.GLFW_KEY_LEFT;
    private static final int KEY_UP = GLFW.GLFW_KEY_UP;
    private static final int KEY_DOWN = GLFW.GLFW_KEY_DOWN;
    private static final int KEY_BACKSLASH = GLFW.GLFW_KEY_BACKSLASH;
    //?}
    /** The piece HUD toggle ships unbound: the command covers it, and every free key is someone's. */
    private static final int UNBOUND = InputConstants.UNKNOWN.getValue();

    //? if fabric {
    public static void register() {
        next = bind("key.locatenext.next", KEY_RIGHT);
        prev = bind("key.locatenext.prev", KEY_LEFT);
        variantNext = bind("key.locatenext.variant_next", KEY_UP);
        variantPrev = bind("key.locatenext.variant_prev", KEY_DOWN);
        menu = bind("key.locatenext.screen", KEY_BACKSLASH);
        pieceHud = bind("key.locatenext.piece_hud", UNBOUND);

        ClientTickEvents.END_CLIENT_TICK.register(client -> tick());
    }

    // Independent, mutually exclusive conditions rather than an if/elif/else chain; see the same
    // note on LocateNextSavedData#get.
    private static KeyMapping bind(String translationKey, int key) {
        //? if >=26.1 {
        /*return KeyMappingHelper.registerKeyMapping(new KeyMapping(translationKey, KEY_TYPE, key, CATEGORY));
        *///?}
        //? if <26.1 {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(translationKey, KEY_TYPE, key, CATEGORY));
        //?}
    }
    //?}

    // NeoForge and Forge register the same way, through their own RegisterKeyMappingsEvent types
    // (see the imports above). Two sibling blocks rather than one `||` condition, and no //? markers
    // inside them: Stonecutter does not resolve markers nested inside another conditional's
    // commented-out region (see the neoforge/ entrypoint files for the same rule).
    //? if neoforge {
    /*public static void create() {
        next = new KeyMapping("key.locatenext.next", KEY_TYPE, KEY_RIGHT, CATEGORY);
        prev = new KeyMapping("key.locatenext.prev", KEY_TYPE, KEY_LEFT, CATEGORY);
        variantNext = new KeyMapping("key.locatenext.variant_next", KEY_TYPE, KEY_UP, CATEGORY);
        variantPrev = new KeyMapping("key.locatenext.variant_prev", KEY_TYPE, KEY_DOWN, CATEGORY);
        menu = new KeyMapping("key.locatenext.screen", KEY_TYPE, KEY_BACKSLASH, CATEGORY);
        pieceHud = new KeyMapping("key.locatenext.piece_hud", KEY_TYPE, UNBOUND, CATEGORY);
    }

    public static void registerAll(RegisterKeyMappingsEvent event) {
        event.register(next);
        event.register(prev);
        event.register(variantNext);
        event.register(variantPrev);
        event.register(menu);
        event.register(pieceHud);
    }
    *///?}

    //? if forge {
    /*public static void create() {
        next = new KeyMapping("key.locatenext.next", KEY_TYPE, KEY_RIGHT, CATEGORY);
        prev = new KeyMapping("key.locatenext.prev", KEY_TYPE, KEY_LEFT, CATEGORY);
        variantNext = new KeyMapping("key.locatenext.variant_next", KEY_TYPE, KEY_UP, CATEGORY);
        variantPrev = new KeyMapping("key.locatenext.variant_prev", KEY_TYPE, KEY_DOWN, CATEGORY);
        menu = new KeyMapping("key.locatenext.screen", KEY_TYPE, KEY_BACKSLASH, CATEGORY);
        pieceHud = new KeyMapping("key.locatenext.piece_hud", KEY_TYPE, UNBOUND, CATEGORY);
    }

    public static void registerAll(RegisterKeyMappingsEvent event) {
        event.register(next);
        event.register(prev);
        event.register(variantNext);
        event.register(variantPrev);
        event.register(menu);
        event.register(pieceHud);
    }
    *///?}

    public static void tick() {
        // A screen being open means the arrows belong to that screen, not to us. 26.1 dropped
        // Minecraft's public screen field; the guard is redundant there anyway, because vanilla
        // only feeds key presses to KeyMapping while no screen has input.
        //? if >=26.1 {
        /*if (Minecraft.getInstance().player == null) {
            return;
        }
        *///?} else {
        if (Minecraft.getInstance().player == null || Minecraft.getInstance().screen != null) {
            return;
        }
        //?}
        while (next.consumeClick()) {
            ClientStructureIndex.navigate(NavigatePayload.OP_NEXT);
        }
        while (prev.consumeClick()) {
            ClientStructureIndex.navigate(NavigatePayload.OP_PREV);
        }
        while (variantNext.consumeClick()) {
            ClientStructureIndex.navigate(NavigatePayload.OP_VARIANT_NEXT);
        }
        while (variantPrev.consumeClick()) {
            ClientStructureIndex.navigate(NavigatePayload.OP_VARIANT_PREV);
        }
        while (pieceHud.consumeClick()) {
            ClientStructureIndex.navigate(NavigatePayload.OP_TOGGLE_PIECE_HUD);
        }
        if (menu.consumeClick()) {
            //? if >=26.1 {
            /*Minecraft.getInstance().setScreenAndShow(new LocateNextScreen());
            *///?} else {
            Minecraft.getInstance().setScreen(new LocateNextScreen());
            //?}
        }
    }
}
