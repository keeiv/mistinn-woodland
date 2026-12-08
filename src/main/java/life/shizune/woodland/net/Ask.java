package life.shizune.woodland.net;

import io.netty.buffer.ByteBuf;
import life.shizune.woodland.Woodland;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A client asks for something: an answer in a talk, something bought, sold or made, the creative switch. */
public record Ask(String what, String about, int many) implements CustomPacketPayload {
	public static final Type<Ask> TYPE = new Type<>(Woodland.id("ask"));
	public static final StreamCodec<ByteBuf, Ask> CODEC = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8, Ask::what,
		ByteBufCodecs.STRING_UTF8, Ask::about,
		ByteBufCodecs.VAR_INT, Ask::many,
		Ask::new);

	@Override
	public Type<Ask> type() {
		return TYPE;
	}
}
