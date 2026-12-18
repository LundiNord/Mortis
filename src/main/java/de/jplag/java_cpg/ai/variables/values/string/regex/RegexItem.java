package de.jplag.java_cpg.ai.variables.values.string.regex;

import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Simplified regex syntax with only single or multiple characters. Items are immutable: they can be shared between
 * string values.
 * @author ujiqk
 * @version 1.0
 */
public abstract class RegexItem {

    /**
     * Merges two regex items.
     * @param one the first regex item.
     * @param two the second regex item.
     * @return the merged regex item.
     */
    public static RegexItem merge(@NotNull RegexItem one, @NotNull RegexItem two) {
        return one.merge(two);
    }

    /**
     * Merges this regex item with another regex item. Neither item is changed.
     * @param other the other regex item, null for an absent char.
     * @return the merged regex item.
     */
    public abstract RegexItem merge(@Nullable RegexItem other);

    /**
     * @return the chars this item can be; does not contain the absent char.
     */
    @NotNull
    public abstract Set<Character> possibleChars();

    /**
     * @return whether this item can be absent.
     */
    public abstract boolean canBeEmpty();

}
