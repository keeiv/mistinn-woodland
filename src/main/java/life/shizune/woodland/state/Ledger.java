package life.shizune.woodland.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What is remembered about a world or a person: marks, which are there or not ({@code name/inkdrop},
 * {@code guest/burr}), and counts ({@code chestnuts}). A ledger never changes; every change makes a new one, so the
 * server and its client may read the same one at once.
 */
public record Ledger(Set<String> marks, Map<String, Integer> counts) {
	public static final Ledger EMPTY = new Ledger(Set.of(), Map.of());

	public static final Codec<Ledger> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, set -> set.stream().sorted().toList()).fieldOf("marks").forGetter(Ledger::marks),
		Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("counts").forGetter(Ledger::counts)
	).apply(i, Ledger::new));

	public static final StreamCodec<ByteBuf, Ledger> STREAM = StreamCodec.composite(
		ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf), Ledger::marks,
		ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT), l -> new HashMap<>(l.counts()),
		Ledger::new);

	public boolean has(final String mark) {
		return this.marks.contains(mark);
	}

	public int count(final String key) {
		return this.counts.getOrDefault(key, 0);
	}

	/** How many marks begin this way. */
	public int many(final String prefix) {
		int many = 0;
		for (String mark : this.marks) {
			if (mark.startsWith(prefix)) {
				many++;
			}
		}
		return many;
	}

	public Ledger with(final String mark) {
		if (this.has(mark)) {
			return this;
		}
		Set<String> next = new HashSet<>(this.marks);
		next.add(mark);
		return new Ledger(next, this.counts);
	}

	public Ledger without(final String mark) {
		if (!this.has(mark)) {
			return this;
		}
		Set<String> next = new HashSet<>(this.marks);
		next.remove(mark);
		return new Ledger(next, this.counts);
	}

	public Ledger with(final String key, final int count) {
		if (this.count(key) == count) {
			return this;
		}
		Map<String, Integer> next = new HashMap<>(this.counts);
		next.put(key, count);
		return new Ledger(this.marks, next);
	}
}
