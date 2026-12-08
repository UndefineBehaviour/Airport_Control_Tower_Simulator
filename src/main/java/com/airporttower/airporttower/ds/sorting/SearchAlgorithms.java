package com.airporttower.airporttower.ds.sorting;

import java.util.Comparator;

/**
 * Searching algorithms from Module 1. Both return the index of a matching element, or -1 when
 * nothing matches. Binary search only works on an array sorted with the same comparator.
 * Owner: Student 2.
 */
public class SearchAlgorithms {

    private SearchAlgorithms() { }

    /** Linear search. O(n). */
    public static <T> int linearSearch(T[] a, T key, Comparator<T> c) {
        for (int i = 0; i < a.length; i++) {
            if (c.compare(a[i], key) == 0) {
                return i;
            }
        }
        return -1;
    }

    /** Binary search. O(log n). With duplicates it returns one of the matching positions. */
    public static <T> int binarySearch(T[] sorted, T key, Comparator<T> c) {
        int low = 0;
        int high = sorted.length - 1;
        while (low <= high) {
            int mid = low + (high - low) / 2;
            int result = c.compare(sorted[mid], key);
            if (result == 0) {
                return mid;
            } else if (result < 0) {
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return -1;
    }
}