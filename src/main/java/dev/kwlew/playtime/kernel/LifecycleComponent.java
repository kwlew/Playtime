package dev.kwlew.playtime.kernel;

public interface LifecycleComponent {
    default void init() {}

    default void start() {}

    default void shutdown() {}
}
