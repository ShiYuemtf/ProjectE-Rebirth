package moze_intel.projecte;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import moze_intel.projecte.config.ProjectEConfig;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionProviderCheck;

/**
 * Permission nodes for the ProjectEF commands.
 *
 * <p>Unlike the version this was ported from, no external permission api is required: every node maps onto a vanilla permission level. Servers that want finer
 * control can place a {@code permissions.json} file inside the {@code ProjectE} config directory that maps a node (or a node prefix, see {@link #load()}) to the
 * permission level a player needs to run the command.</p>
 */
public class PEPermissions {

	private static final String PERMISSIONS_FILE = "permissions.json";
	private static final Map<String, Integer> OVERRIDES = new HashMap<>();

	//26.3: permissions are Permission objects checked against CommandSourceStack#permissions() instead of integer levels
	private static final Permission LEVEL_ALL = new Permission.HasCommandLevel(PermissionLevel.ALL);
	private static final Permission LEVEL_GAMEMASTERS = new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS);

	//Commands
	public static final CommandPermissionNode COMMAND = new CommandPermissionNode(node("command"), LEVEL_ALL);

	public static final CommandPermissionNode COMMAND_REMOVE_EMC = nodeOpCommand("remove_emc");
	public static final CommandPermissionNode COMMAND_RESET_EMC = nodeOpCommand("reset_emc");
	public static final CommandPermissionNode COMMAND_SET_EMC = nodeOpCommand("set_emc");
	public static final CommandPermissionNode COMMAND_SHOW_BAG = nodeOpCommand("show_bag");
	public static final CommandPermissionNode COMMAND_EMC = nodeOpCommand("emc");
	public static final CommandPermissionNode COMMAND_EMC_ADD = nodeSubCommand(COMMAND_EMC, "add");
	public static final CommandPermissionNode COMMAND_EMC_REMOVE = nodeSubCommand(COMMAND_EMC, "remove");
	public static final CommandPermissionNode COMMAND_EMC_SET = nodeSubCommand(COMMAND_EMC, "set");
	public static final CommandPermissionNode COMMAND_EMC_TEST = nodeSubCommand(COMMAND_EMC, "test");
	public static final CommandPermissionNode COMMAND_EMC_GET = nodeSubCommand(COMMAND_EMC, "get");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE = nodeOpCommand("knowledge");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_CLEAR = nodeSubCommand(COMMAND_KNOWLEDGE, "clear");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_LEARN = nodeSubCommand(COMMAND_KNOWLEDGE, "learn");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_UNLEARN = nodeSubCommand(COMMAND_KNOWLEDGE, "unlearn");
	public static final CommandPermissionNode COMMAND_KNOWLEDGE_TEST = nodeSubCommand(COMMAND_KNOWLEDGE, "test");

	private static String node(String nodeName) {
		return PECore.MODID + "." + nodeName;
	}

	private static CommandPermissionNode nodeOpCommand(String nodeName) {
		return new CommandPermissionNode(node("command." + nodeName), LEVEL_GAMEMASTERS);
	}

	private static CommandPermissionNode nodeSubCommand(CommandPermissionNode parent, String nodeName) {
		//Because sub commands can assume that the parent was checked before getting to them, the sub node only exists in case someone
		// wants to do more restricting than the parent node allows
		return new CommandPermissionNode(parent.node() + "." + nodeName, parent.fallbackPermission()); //26.3: permission levels are Permission objects
	}

	/**
	 * Reads {@code ProjectE/permissions.json}. The file is optional and may look like:
	 * <pre>{@code
	 * {
	 *   "projecte.command": 0,
	 *   "projecte.command.set_emc": 3,
	 *   "projecte.command.": 2
	 * }
	 * The number is a command level: 0 = everyone, 2 = gamemasters, 3 = admins, 4 = owners.
	 * }</pre>
	 * Exact node matches win over the longest matching prefix, and a prefix entry applies to every node that starts with it.
	 */
	public static void load() {
		OVERRIDES.clear();
		Path file = ProjectEConfig.CONFIG_DIR.resolve(PERMISSIONS_FILE);
		if (!Files.exists(file)) {
			return;
		}
		try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			JsonElement parsed = JsonParser.parseReader(reader);
			if (!parsed.isJsonObject()) {
				PECore.LOGGER.warn("Ignoring {} as it does not contain a json object", file);
				return;
			}
			JsonObject json = parsed.getAsJsonObject();
			for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
				if (entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isNumber()) {
					OVERRIDES.put(entry.getKey(), entry.getValue().getAsInt());
				} else {
					PECore.LOGGER.warn("Ignoring permission node {} as its value is not a number", entry.getKey());
				}
			}
		} catch (IOException | RuntimeException e) {
			PECore.LOGGER.error("Failed to read permission overrides from {}", file, e);
		}
	}

	private static final Permission[] LEVELS = { levelFromId(0), levelFromId(1), levelFromId(2), levelFromId(3), levelFromId(4) };

	private static Permission levelFromId(int id) {
		return switch (PermissionLevel.byId(id)) {
			case ALL -> LEVEL_ALL;
			case MODERATORS -> new Permission.HasCommandLevel(PermissionLevel.MODERATORS);
			case GAMEMASTERS -> new Permission.HasCommandLevel(PermissionLevel.GAMEMASTERS);
			case ADMINS -> new Permission.HasCommandLevel(PermissionLevel.ADMINS);
			case OWNERS -> new Permission.HasCommandLevel(PermissionLevel.OWNERS);
		};
	}

	private static Permission requiredPermission(String node, Permission fallback) {
		Integer exact = OVERRIDES.get(node);
		if (exact != null) {
			return LEVELS[Math.clamp(exact, 0, LEVELS.length - 1)];
		}
		int bestLength = -1;
		Permission permission = fallback;
		for (Map.Entry<String, Integer> entry : OVERRIDES.entrySet()) {
			String prefix = entry.getKey();
			if (prefix.length() > bestLength && node.startsWith(prefix)) {
				bestLength = prefix.length();
				permission = LEVELS[Math.clamp(entry.getValue(), 0, LEVELS.length - 1)];
			}
		}
		return permission;
	}

	public record CommandPermissionNode(String node, Permission fallbackPermission) {

		/** Command level 0-4 of this node, used by the emc command tree. */
		public int fallbackLevel() {
			return fallbackPermission instanceof Permission.HasCommandLevel level ? level.level().id() : 0;
		}

		/**
		 * {@code ArgumentBuilder#requires} in 26.4 only accepts a vanilla {@code PermissionProviderCheck} (or fabric's
		 * {@code PermissionPredicates}); anything else is rejected by the fabric command api's node-permission conversion.
		 */
		public PermissionProviderCheck<CommandSourceStack> providerCheck() {
			return new PermissionProviderCheck<>(new PermissionCheck.Require(requiredPermission(node, fallbackPermission)));
		}

		public boolean test(CommandSourceStack source) {
			return source.permissions().hasPermission(requiredPermission(node, fallbackPermission)); //26.3: CommandSourceStack#hasPermission(int) was replaced by a PermissionSet
		}
	}
}
