package moze_intel.projecte.rendering;

import java.util.function.Function;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public class PERenderType {

	private PERenderType() {
	}

	/**
	 * Render type used to draw a single textured quad for an entity sprite.
	 */
	public static final Function<Identifier, RenderType> SPRITE_RENDERER = Util.memoize((java.util.function.Function<Identifier, RenderType>) id -> RenderTypes.entityCutout(id));

	/**
	 * Render type used to draw textured and colored quads for the "Yue" render layer.
	 */
	public static final Function<Identifier, RenderType> YEU_RENDERER = Util.memoize((java.util.function.Function<Identifier, RenderType>) id -> RenderTypes.entityTranslucent(id));

	/**
	 * Render type used to draw translucent colored quads for the transmutation overlay.
	 */
	//26.4: RenderType#create became package-private, so reuse vanilla's untextured debug quad type
	public static final RenderType TRANSMUTATION_OVERLAY = RenderTypes.debugQuads();
}
