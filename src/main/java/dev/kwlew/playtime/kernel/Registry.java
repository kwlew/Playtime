package dev.kwlew.playtime.kernel;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.StringJoiner;

public final class Registry {
    private final Map<Class<?>, Object> instances = new HashMap<>();
    private final List<Object> ordered = new ArrayList<>();
    private final Set<Object> tracked = Collections.newSetFromMap(new IdentityHashMap<>());
    private final List<Class<?>> path = new ArrayList<>();
    private boolean sealed;

    public <T> void register(Class<T> type, T instance) {
        checkRegistration(type);
        store(type, type.cast(Objects.requireNonNull(instance, "instance")));
    }

    public <T> void bind(Class<T> abstraction, Class<? extends T> implementation) {
        checkRegistration(abstraction);
        if (abstraction == implementation) {
            throw new IllegalArgumentException("Use resolve() for " + abstraction.getName());
        }
        register(abstraction, resolve(implementation.asSubclass(abstraction)));
    }

    private void checkRegistration(Class<?> type) {
        Objects.requireNonNull(type, "type");
        checkConfigurable();
        if (instances.containsKey(type)) {
            throw new IllegalStateException("Already registered " + type.getName());
        }
    }

    private void checkConfigurable() {
        if (sealed) {
            throw new IllegalStateException("Registry is sealed");
        }
        if (!path.isEmpty()) {
            throw new IllegalStateException("Cannot change registrations while constructing " + describePath());
        }
    }

    private void store(Class<?> type, Object instance) {
        instances.put(type, instance);
        if (tracked.add(instance)) {
            ordered.add(instance);
        }
    }

    public void seal() {
        if (!sealed) {
            checkConfigurable();
            sealed = true;
            tracked.clear();
        }
    }

    public <T> T get(Class<T> type) {
        Object instance = instances.get(type);
        if (instance == null) {
            throw new IllegalStateException("No registered instance for " + type.getName());
        }
        return type.cast(instance);
    }

    public <T> T resolve(Class<T> type) {
        Objects.requireNonNull(type, "type");
        Object existing = instances.get(type);
        if (existing != null) {
            return type.cast(existing);
        }
        if (sealed) {
            throw new IllegalStateException("Registry is sealed, cannot construct " + type.getName());
        }
        if (path.contains(type)) {
            throw new IllegalStateException("Circular dependency in " + describePath() + " -> " + type.getSimpleName());
        }

        path.add(type);
        try {
            if (type.isInterface() || Modifier.isAbstract(type.getModifiers()) || type.isEnum()
                    || type.isPrimitive() || type.isArray() || type.getPackageName().startsWith("java.")) {
                throw failure("Register an explicit value or implementation for " + type.getName());
            }
            Constructor<?> constructor = selectConstructor(type);
            if (!constructor.trySetAccessible()) {
                throw failure("Inaccessible constructor " + constructor);
            }
            Class<?>[] parameters = constructor.getParameterTypes();
            Object[] arguments = new Object[parameters.length];
            for (int i = 0; i < parameters.length; i++) {
                arguments[i] = resolve(parameters[i]);
            }

            T instance = type.cast(constructor.newInstance(arguments));
            store(type, instance);
            return instance;
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("Constructor failed for " + describePath(), e.getCause());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Cannot construct " + describePath(), e);
        } finally {
            path.removeLast();
        }
    }

    private Constructor<?> selectConstructor(Class<?> type) {
        Constructor<?> annotated = null;
        Constructor<?> largest = null;
        boolean tied = false;
        for (Constructor<?> candidate : type.getDeclaredConstructors()) {
            if (candidate.isAnnotationPresent(Inject.class)) {
                if (annotated != null) {
                    throw failure("Multiple @Inject constructors");
                }
                annotated = candidate;
            }
            if (largest == null || candidate.getParameterCount() > largest.getParameterCount()) {
                largest = candidate;
                tied = false;
            } else if (candidate.getParameterCount() == largest.getParameterCount()) {
                tied = true;
            }
        }
        if (annotated != null) {
            return annotated;
        }
        if (largest == null || tied) {
            throw failure("Mark exactly one constructor with @Inject");
        }
        return largest;
    }

    private IllegalStateException failure(String reason) {
        return new IllegalStateException(reason + " while resolving " + describePath());
    }

    private String describePath() {
        StringJoiner names = new StringJoiner(" -> ");
        for (Class<?> type : path) {
            names.add(type.getSimpleName());
        }
        return names.toString();
    }

    public List<Object> getAll() {
        return List.copyOf(ordered);
    }

    public List<Object> getAllReversed() {
        List<Object> reversed = new ArrayList<>(ordered);
        Collections.reverse(reversed);
        return Collections.unmodifiableList(reversed);
    }
}
