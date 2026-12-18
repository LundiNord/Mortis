package de.jplag.java_cpg.ai.variables.values.string.regex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * {@link RegexItem} representing multiple characters.
 * @author ujiqk
 * @version 1.0
 */
public class RegexChars extends RegexItem {

    // null: represents an empty-non existent char
    private final List<Character> content;

    /**
     * Constructor for {@link RegexChars}.
     * @param content the list of characters; null represents an empty-non-existent char. The list is copied.
     */
    public RegexChars(List<Character> content) {
        this.content = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(content)));
    }

    /**
     * @return the list of characters; null represents an empty-non-existent char.
     */
    public List<Character> getContent() {
        return content;
    }

    @Override
    public RegexItem merge(@Nullable RegexItem other) {
        List<Character> merged = new ArrayList<>(content);
        switch (other) {
            case null -> merged.add(null);
            case RegexChars o -> merged.addAll(o.getContent());
            case RegexChar o -> merged.add(o.getContent());
            default -> throw new IllegalStateException("Unexpected value: " + other);
        }
        return new RegexChars(merged);
    }

    @NotNull
    @Override
    public Set<Character> possibleChars() {
        Set<Character> chars = new LinkedHashSet<>(content);
        chars.remove(null);
        return chars;
    }

    /**
     * @return whether this regex item can represent an empty string.
     */
    @Override
    public boolean canBeEmpty() {
        return content.contains(null);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof RegexChars other && Objects.equals(new LinkedHashSet<>(content), new LinkedHashSet<>(other.content));
    }

    @Override
    public int hashCode() {
        return new LinkedHashSet<>(content).hashCode();
    }

    @Override
    public String toString() {
        return content.toString();
    }

}
