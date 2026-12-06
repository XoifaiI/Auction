package dev.jack.algorithms;

import java.util.Comparator;

/// Top down merge sort, for search results. It's n log n on any input, and it's stable.
public final class MergeSort {

    private MergeSort() {}

    public static <T> void sort(T[] items, Comparator<? super T> order) {
        if (items.length < 2) {
            return;
        }

        // Cloning keeps the runtime type of items, so the buffer needs no unchecked cast.
        var buffer = items.clone();
        sortRange(items, buffer, 0, items.length, order);
    }

    /// Sorts items[start, end), using the same range of buffer as scratch space.
    private static <T> void sortRange(T[] items, T[] buffer, int start, int end, Comparator<? super T> order) {
        if (end - start < 2) {
            return;
        }

        var middle = (start + end) >>> 1;
        sortRange(items, buffer, start, middle, order);
        sortRange(items, buffer, middle, end, order);
        merge(items, buffer, start, middle, end, order);
    }

    private static <T> void merge(T[] items, T[] buffer, int start, int middle, int end, Comparator<? super T> order) {
        for (int i = start; i < end; i++) {
            buffer[i] = items[i];
        }

        var left = start;
        var right = middle;
        for (int i = start; i < end; i++) {
            // Taking from the left on a tie is what keeps it stable.
            if (right >= end || (left < middle && order.compare(buffer[left], buffer[right]) <= 0)) {
                items[i] = buffer[left];
                left += 1;
            } else {
                items[i] = buffer[right];
                right += 1;
            }
        }
    }
}
