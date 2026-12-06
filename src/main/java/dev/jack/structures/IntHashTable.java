package dev.jack.structures;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/// A hash table from int keys to values, using Fibonacci hashing and linear probing.
///
/// If a key's slot is taken it goes in the next free one, and lookups follow the same path. The
/// table doubles before it's half full, which keeps lookups to a slot or two on average (Knuth vol.
/// 3, 6.4). Fibonacci hashing spreads ids handed out in order so evenly that they hardly ever
/// collide. Nothing is ever removed, so there are no deletion markers. An empty slot is a null
/// value, so any int can be a key, including 0.
public final class IntHashTable<V> implements Iterable<V> {

    /// 2^32 divided by the golden ratio, Knuth's multiplier for Fibonacci hashing.
    private static final int GOLDEN_RATIO_MULTIPLIER = 0x9E3779B9;

    /// Starts at 16 slots.
    private static final int INITIAL_BITS = 4;

    private int bits = INITIAL_BITS;
    private int[] keys = new int[1 << INITIAL_BITS];
    private @Nullable Object[] values = new Object[1 << INITIAL_BITS];
    private int size;

    public int size() {
        return size;
    }

    /// Replaces the value if the key is already there.
    public void put(int key, V value) {
        if ((size + 1) * 2 > keys.length) {
            grow();
        }

        var slot = slotFor(key);
        while (values[slot] != null) {
            if (keys[slot] == key) {
                values[slot] = value;
                return;
            }
            slot = nextSlot(slot);
        }

        keys[slot] = key;
        values[slot] = value;
        size += 1;
    }

    public Optional<V> find(int key) {
        var slot = slotFor(key);
        while (values[slot] != null) {
            if (keys[slot] == key) {
                return Optional.of(valueAt(slot));
            }
            slot = nextSlot(slot);
        }

        return Optional.empty();
    }

    @Override
    public Iterator<V> iterator() {
        return new Iterator<>() {
            private int slot = firstFilledFrom(0);

            @Override
            public boolean hasNext() {
                return slot < values.length;
            }

            @Override
            public V next() {
                if (slot >= values.length) {
                    throw new NoSuchElementException("every value has been visited");
                }

                var value = valueAt(slot);
                slot = firstFilledFrom(slot + 1);
                return value;
            }
        };
    }

    private int slotFor(int key) {
        // The multiply is meant to overflow. The slot is the top bits of the 32-bit result.
        return (key * GOLDEN_RATIO_MULTIPLIER) >>> (32 - bits);
    }

    private int nextSlot(int slot) {
        // Capacity is a power of two, so the mask wraps the last slot back to 0.
        return (slot + 1) & (keys.length - 1);
    }

    private int firstFilledFrom(int slot) {
        var next = slot;
        while (next < values.length && values[next] == null) {
            next += 1;
        }
        return next;
    }

    /// Slots depend on the capacity, so every entry has to be placed again.
    private void grow() {
        var oldKeys = keys;
        var oldValues = values;

        bits += 1;
        keys = new int[1 << bits];
        values = new Object[1 << bits];
        for (int i = 0; i < oldKeys.length; i++) {
            var value = oldValues[i];
            if (value == null) {
                continue;
            }

            var slot = slotFor(oldKeys[i]);
            while (values[slot] != null) {
                slot = nextSlot(slot);
            }
            keys[slot] = oldKeys[i];
            values[slot] = value;
        }
    }

    @SuppressWarnings({"unchecked", "NullAway"}) // only called on a filled slot, which holds a V from put
    private V valueAt(int slot) {
        return (V) values[slot];
    }
}
