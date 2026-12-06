package dev.jack.structures;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.function.IntFunction;
import org.jspecify.annotations.Nullable;

/// A growable array standing in for ArrayList, which the brief doesn't allow. It doubles when full, and
/// removing from the middle shifts the rest down one.
public final class DynamicArray<E> implements Iterable<E> {

    private static final int INITIAL_CAPACITY = 8;

    private @Nullable Object[] elements = new Object[INITIAL_CAPACITY];
    private int size;

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public void add(E element) {
        if (size == elements.length) {
            grow();
        }

        elements[size] = element;
        size += 1;
    }

    public E get(int index) {
        requireIndex(index);
        return elementAt(index);
    }

    public E last() {
        if (size == 0) {
            throw new IllegalStateException("the array is empty, so it has no last element");
        }

        return elementAt(size - 1);
    }

    public E removeAt(int index) {
        requireIndex(index);

        var removed = elementAt(index);
        for (int i = index; i < size - 1; i++) {
            elements[i] = elements[i + 1];
        }
        size -= 1;
        // Clear the freed slot so the array doesn't keep the removed element alive.
        elements[size] = null;
        return removed;
    }

    /// A copy, so it can be sorted without changing this array.
    public E[] toArray(IntFunction<E[]> newArray) {
        var copy = newArray.apply(size);
        for (int i = 0; i < size; i++) {
            copy[i] = elementAt(i);
        }
        return copy;
    }

    @Override
    public Iterator<E> iterator() {
        return new Iterator<>() {
            private int next = 0;

            @Override
            public boolean hasNext() {
                return next < size;
            }

            @Override
            public E next() {
                if (next >= size) {
                    throw new NoSuchElementException("no element after index " + (next - 1));
                }

                var element = elementAt(next);
                next += 1;
                return element;
            }
        };
    }

    private void grow() {
        @Nullable Object[] larger = new Object[elements.length * 2];
        for (int i = 0; i < size; i++) {
            larger[i] = elements[i];
        }
        elements = larger;
    }

    private void requireIndex(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("index must be from 0 to " + (size - 1) + ", got " + index);
        }
    }

    @SuppressWarnings({"unchecked", "NullAway"}) // every slot below size holds an E put there by add
    private E elementAt(int index) {
        return (E) elements[index];
    }
}
