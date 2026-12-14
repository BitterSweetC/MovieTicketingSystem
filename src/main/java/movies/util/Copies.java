package movies.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Immutable snapshots that reject null elements, keys and values. */
public final class Copies {
    private Copies() {}

    public static <T> List<T> list(Collection<? extends T> source) {
        List<T> copy = new ArrayList<>(source.size());
        for (T item : source) {
            copy.add(Objects.requireNonNull(item));
        }
        return Collections.unmodifiableList(copy);
    }

    public static <K, V> Map<K, V> map(Map<K, V> source) {
        Map<K, V> copy = new LinkedHashMap<>();
        for (Map.Entry<? extends K, ? extends V> entry : source.entrySet()) {
            K key = Objects.requireNonNull(entry.getKey());
            V value = Objects.requireNonNull(entry.getValue());
            copy.put(key, value);
        }
        return Collections.unmodifiableMap(copy);
    }
}
