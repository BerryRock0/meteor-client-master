/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.mc;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * Cross-version wrapper for command suggestion helpers (SharedSuggestionProvider / SuggestionContext).
 */
public final class SuggestionUtils {
    private static final Class<?> OWNER;

    static {
        Class<?> c;
        try {
            c = Class.forName("net.minecraft.commands.suggestions.SuggestionContext");
        } catch (Throwable ignored) {
            try {
                c = Class.forName("net.minecraft.commands.SharedSuggestionProvider");
            } catch (Throwable e) {
                throw new RuntimeException(e);
            }
        }
        OWNER = c;
    }

    private SuggestionUtils() {}

    public static CompletableFuture<Suggestions> suggest(Stream<String> strings, SuggestionsBuilder builder) {
        try {
            Method m = OWNER.getMethod("suggest", Stream.class, SuggestionsBuilder.class);
            return (CompletableFuture<Suggestions>) m.invoke(null, strings, builder);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static CompletableFuture<Suggestions> suggest(Iterable<String> strings, SuggestionsBuilder builder) {
        try {
            Method m = OWNER.getMethod("suggest", Iterable.class, SuggestionsBuilder.class);
            return (CompletableFuture<Suggestions>) m.invoke(null, strings, builder);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    public static <T> void filterResources(Iterable<T> resources, String remaining, Function<T, Identifier> id, java.util.function.Consumer<T> consumer) {
        try {
            Method m = OWNER.getMethod("filterResources", Iterable.class, String.class, Function.class, java.util.function.Consumer.class);
            m.invoke(null, resources, remaining, id, consumer);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static CompletableFuture<Suggestions> suggestResource(Stream<Identifier> ids, SuggestionsBuilder builder) {
        try {
            Method m = OWNER.getMethod("suggestResource", Stream.class, SuggestionsBuilder.class);
            return (CompletableFuture<Suggestions>) m.invoke(null, ids, builder);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static CompletableFuture<Suggestions> suggestCoordinates(String remaining, Collection<?> coordinates, SuggestionsBuilder builder, java.util.function.Predicate<String> validator) {
        try {
            // find method by name with 4 params
            for (Method m : OWNER.getMethods()) {
                if (m.getName().equals("suggestCoordinates") && m.getParameterCount() == 4) {
                    return (CompletableFuture<Suggestions>) m.invoke(null, remaining, coordinates, builder, validator);
                }
            }
            throw new NoSuchMethodException("suggestCoordinates");
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
    }

    public static Collection<?> defaultLocalCoordinates() {
        try {
            Class<?> textCoords = Class.forName(OWNER.getName() + "$TextCoordinates");
            Object def = textCoords.getField("DEFAULT_LOCAL").get(null);
            return java.util.Collections.singleton(def);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }
}
