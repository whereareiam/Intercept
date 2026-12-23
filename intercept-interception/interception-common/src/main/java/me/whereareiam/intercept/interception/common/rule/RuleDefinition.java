package me.whereareiam.intercept.interception.common.rule;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One rule as written in a file. A field without a value keeps its default.
 */
@Getter
@Setter
class RuleDefinition {
	private @Nullable String pattern;
	private @Nullable String key;
	@JsonSetter(nulls = Nulls.SKIP, contentNulls = Nulls.FAIL)
	private @NotNull Map<String, String> arguments = new LinkedHashMap<>();
	@JsonSetter(nulls = Nulls.SKIP, contentNulls = Nulls.FAIL)
	private @NotNull List<String> in = new ArrayList<>();
	private int priority;
	@JsonSetter(nulls = Nulls.SKIP)
	private @NotNull String replace = "match";
}
