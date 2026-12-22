package dev.kwlew.playtime.kernel;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class Bootstrap {
    private enum State { NEW, STARTING, RUNNING, STOP_REQUESTED, STOPPED }

    private final Registry registry = new Registry();
    private final Logger logger;
    private State state = State.NEW;

    public Bootstrap(Logger logger) {
        this.logger = Objects.requireNonNull(logger, "logger");
        registry.register(Registry.class, registry);
        registry.register(Logger.class, logger);
    }

    public void init(Consumer<Registry> configure) {
        if (state != State.NEW) {
            throw new IllegalStateException("Cannot initialize bootstrap in state " + state);
        }
        state = State.STARTING;
        try {
            configure.accept(registry);
            registry.seal();
            checkStarting();

            List<LifecycleComponent> components = registry.getAll().stream()
                    .filter(LifecycleComponent.class::isInstance)
                    .map(LifecycleComponent.class::cast)
                    .toList();
            for (LifecycleComponent component : components) {
                component.init();
                checkStarting();
            }
            for (LifecycleComponent component : components) {
                component.start();
                checkStarting();
            }
            state = State.RUNNING;
        } catch (RuntimeException | Error failure) {
            stop(failure);
            throw failure;
        }
    }

    private void checkStarting() {
        if (state == State.STOP_REQUESTED) {
            throw new IllegalStateException("Shutdown requested during startup");
        }
    }

    public void shutdown() {
        switch (state) {
            case NEW, RUNNING -> stop(null);
            case STARTING -> state = State.STOP_REQUESTED;
            case STOP_REQUESTED, STOPPED -> { }
        }
    }

    private void stop(Throwable startupFailure) {
        state = State.STOPPED;
        registry.seal();
        for (Object instance : registry.getAllReversed()) {
            if (instance instanceof LifecycleComponent component) {
                try {
                    component.shutdown();
                } catch (RuntimeException | Error failure) {
                    if (startupFailure != null && startupFailure != failure) {
                        startupFailure.addSuppressed(failure);
                    } else {
                        logger.log(Level.SEVERE, "Error shutting down " + instance.getClass().getName(), failure);
                    }
                }
            }
        }
    }

    public Registry registry() {
        return registry;
    }
}
