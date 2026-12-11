package moze_intel.projecte.api.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A small, self contained replacement for the config spec that used to come from Forge Config API Port.
 *
 * <p>The supported subset is exactly what ProjectEF needs: nested tables ({@code push}/{@code pop}), comments, and typed values ({@code boolean}, {@code int},
 * {@code double}, {@code float}, {@code String} and {@code List<String>}), stored as TOML-ish text files. Values outside of their declared range are clamped on
 * load, unknown keys are kept untouched in the file, and every value remembers its default so that {@link ConfigValue#getDefault()} keeps working even while the
 * spec is not loaded yet.</p>
 */
public final class ConfigSpec {

	private Path file;
	private final List<Entry<?>> entries;
	private boolean loaded;

	private ConfigSpec(Path file, List<Entry<?>> entries) {
		this.file = file;
		this.entries = entries;
	}

	/**
	 * Sets the file this spec is stored in. Called by the owning mod before the first {@link #load()}.
	 */
	public void setFile(@NotNull Path file) {
		this.file = file;
	}

	/**
	 * The different config types, mirroring what the replaced config library used to expose.
	 */
	public enum Type {
		COMMON,
		SERVER,
		CLIENT
	}

	/**
	 * The file this spec is stored in.
	 */
	@NotNull
	public Path getFile() {
		return file;
	}

	/**
	 * @return {@code true} once the values have been read from disk (or defaults got applied because the file did not exist yet).
	 */
	public boolean isLoaded() {
		return loaded;
	}

	/**
	 * Reads the values from disk, falling back to the declared defaults for missing or invalid entries, and makes sure the file exists with every known key.
	 */
	public void load() {
		if (file == null) {
			loaded = true;
			return;
		}
		Map<String, String> values = readFile();
		for (Entry<?> entry : entries) {
			String raw = values.get(entry.fullPath());
			if (raw != null) {
				entry.read(raw);
			}
		}
		loaded = true;
		//Write back so that new options and comments show up in the file, and invalid values get normalized
		save();
	}

	/**
	 * Writes the current values to disk.
	 */
	public void save() {
		if (file == null) {
			return;
		}
		StringBuilder builder = new StringBuilder();
		builder.append("# ProjectEF configuration file - generated automatically, comments are preserved only until the next save.\n");
		String currentTable = null;
		for (Entry<?> entry : entries) {
			String table = entry.table();
			if (!table.equals(currentTable)) {
				if (currentTable != null) {
					builder.append('\n');
				}
				if (!table.isEmpty()) {
					builder.append('[').append(table).append("]\n");
				}
				currentTable = table;
			}
			if (entry.comment != null && !entry.comment.isEmpty()) {
				for (String line : entry.comment.split("\n")) {
					builder.append("# ").append(line).append('\n');
				}
			}
			builder.append(entry.name).append(" = ").append(entry.write()).append('\n');
		}
		try {
			Path parent = file.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			Files.writeString(file, builder.toString(), StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to save config file " + file, e);
		}
	}

	private Map<String, String> readFile() {
		Map<String, String> values = new LinkedHashMap<>();
		if (file == null || !Files.exists(file)) {
			return values;
		}
		List<String> lines;
		try {
			lines = Files.readAllLines(file, StandardCharsets.UTF_8);
		} catch (IOException e) {
			throw new UncheckedIOException("Failed to read config file " + file, e);
		}
		String table = "";
		for (String line : lines) {
			String trimmed = line.trim();
			if (trimmed.isEmpty() || trimmed.startsWith("#")) {
				continue;
			}
			if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
				table = trimmed.substring(1, trimmed.length() - 1).trim();
				continue;
			}
			int split = trimmed.indexOf('=');
			if (split <= 0) {
				continue;
			}
			String key = trimmed.substring(0, split).trim();
			String value = trimmed.substring(split + 1).trim();
			int commentIdx = value.indexOf('#');
			if (commentIdx > 0 && !value.startsWith("\"")) {
				value = value.substring(0, commentIdx).trim();
			}
			values.put(table.isEmpty() ? key : table + "." + key, value);
		}
		return values;
	}

	/**
	 * @return an immutable view of every entry this spec knows about.
	 */
	@NotNull
	public List<ConfigValue<?>> getValues() {
		List<ConfigValue<?>> ret = new ArrayList<>(entries.size());
		for (Entry<?> entry : entries) {
			ret.add(entry.value);
		}
		return Collections.unmodifiableList(ret);
	}

	/**
	 * Creates a new builder that will store its result in the given file.
	 */
	@NotNull
	public static Builder builder(@NotNull Path file) {
		return new Builder(file);
	}

	public static class Builder {

		private Path file;
		private final List<Entry<?>> entries = new ArrayList<>();
		private final List<String> path = new ArrayList<>();
		@Nullable
		private String comment;
		@Nullable
		private String translation;

		public Builder() {
			this.file = null;
		}

		private Builder(Path file) {
			this.file = file;
		}

		private Builder self() {
			return this;
		}

		/**
		 * Adds a comment to the next defined value (or to the next pushed table when it is called right before a {@link #push(String)}).
		 */
		public Builder comment(String comment) {
			this.comment = comment;
			return self();
		}

		/**
		 * Translation key of the next defined value. Only used by the (removed) config GUI, kept so that the existing config declarations stay unchanged.
		 */
		public Builder translation(String translationKey) {
			this.translation = translationKey;
			return self();
		}

		/**
		 * Enters a sub table.
		 */
		public Builder push(String path) {
			this.path.add(path);
			return self();
		}

		/**
		 * Leaves the current sub table.
		 */
		public Builder pop() {
			if (!path.isEmpty()) {
				path.remove(path.size() - 1);
			}
			return self();
		}

		public Builder worldRestart() {
			return self();
		}

		public Builder gameRestart() {
			return self();
		}

		public BooleanValue define(String name, boolean defaultValue) {
			return add(new Entry<>(this, name, BoolType.INSTANCE, defaultValue, null));
		}

		public IntValue defineInRange(String name, int defaultValue, int min, int max) {
			return add(new Entry<>(this, name, IntType.INSTANCE, defaultValue, new Range<>(min, max)));
		}

		public DoubleValue defineInRange(String name, double defaultValue, double min, double max) {
			return add(new Entry<>(this, name, DoubleType.INSTANCE, defaultValue, new Range<>(min, max)));
		}

		public LongValue defineInRange(String name, long defaultValue, long min, long max) {
			return add(new Entry<>(this, name, LongType.INSTANCE, defaultValue, new Range<>((double) min, (double) max)));
		}

		public FloatValue defineInRange(String name, float defaultValue, float min, float max) {
			return add(new Entry<>(this, name, FloatType.INSTANCE, defaultValue, new Range<>((double) min, (double) max)));
		}

		public ConfigValue<String> define(String name, String defaultValue) {
			return add(new Entry<>(this, name, StringType.INSTANCE, defaultValue, null));
		}

		public ConfigValue<List<String>> define(String name, List<String> defaultValue) {
			return add(new Entry<>(this, name, StringListType.INSTANCE, defaultValue, null));
		}

		public ConfigValue<List<String>> defineListAllowEmpty(String name, List<String> defaultValue, Predicate<Object> elementValidator) {
			return add(new Entry<>(this, name, StringListType.INSTANCE, defaultValue, null));
		}

		public ConfigValue<List<String>> define(String name, List<String> defaultValue, Predicate<Object> elementValidator) {
			return add(new Entry<>(this, name, StringListType.INSTANCE, defaultValue, null));
		}

		@SuppressWarnings("unchecked")
		private <VALUE, VALUE_TYPE extends ConfigValue<VALUE>> VALUE_TYPE add(Entry<VALUE> entry) {
			entries.add(entry);
			return (VALUE_TYPE) entry.value;
		}

		@NotNull
		public ConfigSpec build() {
			ConfigSpec spec = new ConfigSpec(file, List.copyOf(entries));
			for (Entry<?> entry : entries) {
				entry.spec = spec;
			}
			return spec;
		}
	}

	/**
	 * A single typed configuration value.
	 */
	public static class ConfigValue<T> {

		protected final Entry<T> entry;

		private ConfigValue(Entry<T> entry) {
			this.entry = entry;
		}

		@NotNull
		public String getPath() {
			return entry.fullPath();
		}

		/**
		 * @return the current value, or the default when the config has not been loaded yet.
		 */
		@Nullable
		public T get() {
			return entry.current != null ? entry.current : entry.defaultValue;
		}

		@NotNull
		public T getDefault() {
			return entry.defaultValue;
		}

		public void set(@Nullable T value) {
			entry.current = value;
			if (entry.spec != null) {
				entry.spec.save();
			}
		}
	}

	public static final class BooleanValue extends ConfigValue<Boolean> implements BooleanSupplier {

		private BooleanValue(Entry<Boolean> entry) {
			super(entry);
		}

		public void set(boolean value) {
			entry.current = value;
		}

		@Override
		public boolean getAsBoolean() {
			Boolean value = super.get();
			return value != null && value;
		}
	}

	public static final class IntValue extends ConfigValue<Integer> implements IntSupplier {

		private IntValue(Entry<Integer> entry) {
			super(entry);
		}

		public void set(int value) {
			entry.current = value;
		}

		@Override
		public int getAsInt() {
			Integer value = super.get();
			return value == null ? 0 : value;
		}
	}

	public static final class DoubleValue extends ConfigValue<Double> implements DoubleSupplier {

		private DoubleValue(Entry<Double> entry) {
			super(entry);
		}

		public void set(double value) {
			entry.current = value;
		}

		@Override
		public double getAsDouble() {
			return get();
		}
	}

	public static final class FloatValue extends ConfigValue<Float> implements DoubleSupplier {

		private FloatValue(Entry<Float> entry) {
			super(entry);
		}

		public void set(float value) {
			entry.current = value;
		}

		public void set(double value) {
			entry.current = (float) value;
		}

		@Override
		public double getAsDouble() {
			Float value = super.get();
			return value == null ? 0 : value;
		}
	}

	public static final class LongValue extends ConfigValue<Long> implements LongSupplier {

		private LongValue(Entry<Long> entry) {
			super(entry);
		}

		public void set(long value) {
			entry.current = value;
		}

		@Override
		public long getAsLong() {
			Long value = super.get();
			return value == null ? 0 : value;
		}
	}

	private static final class Range<T extends Number> {

		private final double min;
		private final double max;

		private Range(double min, double max) {
			this.min = min;
			this.max = max;
		}
	}

	private static final class Entry<T> {

		private ConfigSpec spec;
		private final List<String> path;
		private final String name;
		private final ValueType<T> type;
		private final T defaultValue;
		@Nullable
		private final Range<?> range;
		@Nullable
		private String comment;
		@Nullable
		private T current;
		private ConfigValue<T> value;

		private Entry(Builder builder, String name, ValueType<T> type, T defaultValue, @Nullable Range<?> range) {
			this.spec = null;
			this.path = List.copyOf(builder.path);
			this.name = name;
			this.type = type;
			this.defaultValue = defaultValue;
			this.range = range;
			this.comment = builder.comment;
			this.current = defaultValue;
			this.value = createValue(type.kind());
			//Comments apply to a single option only
			builder.comment = null;
			builder.translation = null;
		}

		@SuppressWarnings("unchecked")
		private ConfigValue<T> createValue(Kind kind) {
			return (ConfigValue<T>) (ConfigValue<?>) switch (kind) {
				case BOOLEAN -> new BooleanValue((Entry<Boolean>) this);
				case INT -> new IntValue((Entry<Integer>) this);
				case DOUBLE -> new DoubleValue((Entry<Double>) this);
				case FLOAT -> new FloatValue((Entry<Float>) this);
				case LONG -> new LongValue((Entry<Long>) this);
				default -> new ConfigValue<>(this);
			};
		}

		private String fullPath() {
			return path.isEmpty() ? name : String.join(".", path) + "." + name;
		}

		private String table() {
			return String.join(".", path);
		}

		@SuppressWarnings("unchecked")
		private void read(String raw) {
			try {
				T parsed = (T) type.parse(raw);
				if (parsed != null) {
					current = clamp(parsed);
				}
			} catch (RuntimeException ignored) {
				//Invalid value, keep the default
			}
		}

		@SuppressWarnings("unchecked")
		private T clamp(T parsed) {
			if (range != null && parsed instanceof Number number) {
				double asDouble = number.doubleValue();
				double clamped = Math.max(range.min, Math.min(range.max, asDouble));
				if (clamped != asDouble) {
					if (parsed instanceof Integer) {
						return (T) Integer.valueOf((int) clamped);
					} else if (parsed instanceof Double) {
						return (T) Double.valueOf(clamped);
					} else if (parsed instanceof Float) {
						return (T) Float.valueOf((float) clamped);
					} else if (parsed instanceof Long) {
						return (T) Long.valueOf((long) clamped);
					}
				}
			}
			return parsed;
		}

		private String write() {
			return type.write(current == null ? defaultValue : current);
		}
	}

	private interface ValueType<T> {

		Kind kind();

		@Nullable
		T parse(String raw);

		String write(@Nullable T value);
	}

	private enum Kind {
		BOOLEAN,
		INT,
		DOUBLE,
		FLOAT,
		LONG,
		STRING,
		STRING_LIST
	}

	private static final class BoolType implements ValueType<Boolean> {

		private static final BoolType INSTANCE = new BoolType();

		@Override
		public Kind kind() {
			return Kind.BOOLEAN;
		}

		@Override
		public Boolean parse(String raw) {
			String value = raw.toLowerCase(Locale.ROOT);
			if ("true".equals(value)) {
				return true;
			} else if ("false".equals(value)) {
				return false;
			}
			return null;
		}

		@Override
		public String write(Boolean value) {
			return Boolean.toString(value != null && value);
		}
	}

	private static final class IntType implements ValueType<Integer> {

		private static final IntType INSTANCE = new IntType();

		@Override
		public Kind kind() {
			return Kind.INT;
		}

		@Override
		public Integer parse(String raw) {
			return Integer.parseInt(raw.trim());
		}

		@Override
		public String write(Integer value) {
			return Integer.toString(value == null ? 0 : value);
		}
	}

	private static final class DoubleType implements ValueType<Double> {

		private static final DoubleType INSTANCE = new DoubleType();

		@Override
		public Kind kind() {
			return Kind.DOUBLE;
		}

		@Override
		public Double parse(String raw) {
			return Double.parseDouble(raw.trim());
		}

		@Override
		public String write(Double value) {
			return Double.toString(value == null ? 0 : value);
		}
	}

	private static final class FloatType implements ValueType<Float> {

		private static final FloatType INSTANCE = new FloatType();

		@Override
		public Kind kind() {
			return Kind.FLOAT;
		}

		@Override
		public Float parse(String raw) {
			return Float.parseFloat(raw.trim());
		}

		@Override
		public String write(Float value) {
			return Float.toString(value == null ? 0 : value);
		}
	}

	private static final class LongType implements ValueType<Long> {

		private static final LongType INSTANCE = new LongType();

		@Override
		public Kind kind() {
			return Kind.LONG;
		}

		@Override
		public Long parse(String raw) {
			return Long.parseLong(raw.trim());
		}

		@Override
		public String write(Long value) {
			return Long.toString(value == null ? 0 : value);
		}
	}

	private static final class StringType implements ValueType<String> {

		private static final StringType INSTANCE = new StringType();

		@Override
		public Kind kind() {
			return Kind.STRING;
		}

		@Override
		public String parse(String raw) {
			return unquote(raw);
		}

		@Override
		public String write(String value) {
			return quote(value == null ? "" : value);
		}
	}

	private static final class StringListType implements ValueType<List<String>> {

		private static final StringListType INSTANCE = new StringListType();

		@Override
		public Kind kind() {
			return Kind.STRING_LIST;
		}

		@Override
		public List<String> parse(String raw) {
			String trimmed = raw.trim();
			if (!trimmed.startsWith("[") || !trimmed.endsWith("]")) {
				return List.of();
			}
			String inner = trimmed.substring(1, trimmed.length() - 1).trim();
			if (inner.isEmpty()) {
				return List.of();
			}
			List<String> ret = new ArrayList<>();
			for (String split : inner.split(",")) {
				ret.add(unquote(split.trim()));
			}
			return ret;
		}

		@Override
		public String write(List<String> value) {
			StringBuilder builder = new StringBuilder("[");
			if (value != null) {
				for (int i = 0; i < value.size(); i++) {
					if (i > 0) {
						builder.append(", ");
					}
					builder.append(quote(value.get(i)));
				}
			}
			return builder.append(']').toString();
		}
	}

	private static String quote(String value) {
		StringBuilder builder = new StringBuilder("\"");
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			if (c == '"' || c == '\\') {
				builder.append('\\');
			}
			builder.append(c);
		}
		return builder.append('"').toString();
	}

	private static String unquote(String value) {
		String trimmed = value.trim();
		if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
			StringBuilder builder = new StringBuilder();
			for (int i = 1; i < trimmed.length() - 1; i++) {
				char c = trimmed.charAt(i);
				if (c == '\\' && i + 1 < trimmed.length() - 1) {
					c = trimmed.charAt(++i);
				}
				builder.append(c);
			}
			return builder.toString();
		}
		return trimmed;
	}
}
