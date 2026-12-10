package com.finndog.locatenext.net;

import com.finndog.locatenext.LocateNext;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
// Same split as NavStatePayload: CustomPacketPayload exists from 1.20.4, Type/StreamCodec from 1.20.5.
//? if <1.20.4 {
/*
*///?} else {
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//?}
//? if >=1.20.5 {
import net.minecraft.network.codec.StreamCodec;
//?}

/**
 * Server -> client: the structure piece the player is standing in, for the piece HUD.
 *
 * <p>Sent only when the answer changes. Both fields are empty when the player is in no structure,
 * or has the HUD turned off, which tells the client to draw nothing.
 *
 * @param structure the structure's id, e.g. {@code mvs:ship}
 * @param piece     the piece's template id, e.g. {@code mvs:ship/deck_2}
 */
public record PiecePayload(String structure, String piece)
        //? if <1.20.4 {
        /*
        *///?} else {
        implements CustomPacketPayload
        //?}
{

    public static final PiecePayload NONE = new PiecePayload("", "");

    public static final ResourceLocation ID = LocateNext.id("piece");

    public void write(FriendlyByteBuf buf) {
        buf.writeUtf(this.structure);
        buf.writeUtf(this.piece);
    }

    public static PiecePayload read(FriendlyByteBuf buf) {
        return new PiecePayload(buf.readUtf(), buf.readUtf());
    }

    // Only NeoForge's pre-1.20.5 CustomPacketPayload requires this; harmless as a plain extra
    // method everywhere else.
    public ResourceLocation id() {
        return ID;
    }

    //? if >=1.20.5 {
    public static final CustomPacketPayload.Type<PiecePayload> TYPE =
            new CustomPacketPayload.Type<>(ID);

    public static final StreamCodec<FriendlyByteBuf, PiecePayload> CODEC =
            StreamCodec.of((buf, payload) -> payload.write(buf), PiecePayload::read);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
    //?}
}
