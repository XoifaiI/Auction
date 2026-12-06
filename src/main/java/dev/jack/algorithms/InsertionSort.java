package dev.jack.algorithms;

import java.util.Comparator;

/// Insertion sort, for the bid lists. It's stable and sorts in place. It's slow on shuffled input,
/// but bid lists are short, and a lot's bids are already in order, so it only goes through them
/// once.
///
/// Search results come out of the hash table in no useful order, so those use merge sort instead.
public final class InsertionSort {

    private InsertionSort() {}

    public static <T> void sort(T[] items, Comparator<? super T> order) {
        for (int next = 1; next < items.length; next++) {
            var item = items[next];
            var hole = next;
            // Using > rather than >= keeps equal items in their original order.
            while (hole > 0 && order.compare(items[hole - 1], item) > 0) {
                items[hole] = items[hole - 1];
                hole -= 1;
            }
            items[hole] = item;
        }
    }
}
