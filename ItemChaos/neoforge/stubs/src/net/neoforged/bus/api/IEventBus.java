package net.neoforged.bus.api;

import java.util.function.Consumer;

/** Compile-only stub, see {@code Dist}. */
public interface IEventBus {
    <T extends Event> void addListener(Consumer<T> consumer);

    void register(Object target);
}
