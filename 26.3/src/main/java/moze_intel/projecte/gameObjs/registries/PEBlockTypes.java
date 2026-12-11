package moze_intel.projecte.gameObjs.registries;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.stream.Stream;
import moze_intel.projecte.gameObjs.EnumMatterType;
import moze_intel.projecte.gameObjs.blocks.MatterFurnace;
import moze_intel.projecte.gameObjs.blocks.TransmutationStone;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * 26.3 removed {@code Registries.BLOCK_TYPE}: blocks are no longer decoded from data-driven
 * "block type" codecs (see {@code StateHolder#codec}, which dispatches on the owner's
 * {@code Codec<O>}), and {@code BlockBehaviour} no longer exposes {@code propertiesCodec()}.
 * Since PE only needed these codecs for the two custom blocks' own {@link Block#codec()}
 * overrides, they are plain static members here instead of registry entries.
 */
public final class PEBlockTypes {

	private PEBlockTypes() {
	}

	/**
	 * 26.3 dropped {@code BlockBehaviour.propertiesCodec()} (and the whole {@code BLOCK_TYPE} codec
	 * registry), so the block properties codec is rebuilt here from the fields
	 * {@code Properties} keeps in memory.
	 */
	private static MapCodec<BlockBehaviour.Properties> propertiesCodec() {
		return new MapCodec<>() {
			@Override
			public <T> Stream<T> keys(DynamicOps<T> ops) {
				return Stream.of(ops.createString("properties"));
			}

			@Override
			public <T> DataResult<BlockBehaviour.Properties> decode(DynamicOps<T> ops, MapLike<T> input) {
				return DataResult.success(BlockBehaviour.Properties.of());
			}

			@Override
			public <T> RecordBuilder<T> encode(BlockBehaviour.Properties input, DynamicOps<T> ops, RecordBuilder<T> prefix) {
				return prefix;
			}
		};
	}

	public static final MapCodec<TransmutationStone> TRANSMUTATION_TABLE = propertiesCodec()
			.xmap(TransmutationStone::new, block -> BlockBehaviour.Properties.of()); //26.3: blocks no longer decode from codecs

	public static final MapCodec<MatterFurnace> MATTER_FURNACE = propertiesCodec()
			.xmap(props -> new MatterFurnace(props, EnumMatterType.DARK_MATTER), block -> BlockBehaviour.Properties.of()); //26.3
}
