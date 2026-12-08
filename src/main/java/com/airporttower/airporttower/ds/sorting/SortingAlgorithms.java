package com.airporttower.airporttower.ds.sorting;

import java.util.Comparator;

/**
 * Sorting algorithms from Module 1, written by hand. Used by FlightRegistry to sort flights
 * by time, delay or priority. All methods sort the array in place. Owner: Student 2.
 */
public class SortingAlgorithms {

    private SortingAlgorithms() { }

    /** Sorts with the chosen algorithm. */
    public static <T> void sort(T[] a, Comparator<T> c, SortAlgorithm algorithm) {
        switch (algorithm) {
            case BUBBLE -> bubbleSort(a, c);
            case INSERTION -> insertionSort(a, c);
            case SELECTION -> selectionSort(a, c);
            case SHELL -> shellSort(a, c);
        }
    }

    /** Bubble sort with early exit. Best O(n) on sorted input, average and worst O(n^2). */
    public static <T> void bubbleSort(T[] a, Comparator<T> c) {
        check(a, c);
        boolean swapped = true;
        for (int pass = 0; pass < a.length - 1 && swapped; pass++) {
            swapped = false;
            for (int i = 0; i < a.length - 1 - pass; i++) {
                if (c.compare(a[i], a[i + 1]) > 0) {
                    swap(a, i, i + 1);
                    swapped = true;
                }
            }
        }
    }

    /** Insertion sort. Best O(n), average and worst O(n^2). Good for small or nearly sorted data. */
    public static <T> void insertionSort(T[] a, Comparator<T> c) {
        check(a, c);
        for (int i = 1; i < a.length; i++) {
            T key = a[i];
            int j = i - 1;
            while (j >= 0 && c.compare(a[j], key) > 0) {
                a[j + 1] = a[j];
                j--;
            }
            a[j + 1] = key;
        }
    }

    /** Selection sort. O(n^2) comparisons always, but at most n-1 swaps. */
    public static <T> void selectionSort(T[] a, Comparator<T> c) {
        check(a, c);
        for (int i = 0; i < a.length - 1; i++) {
            int min = i;
            for (int j = i + 1; j < a.length; j++) {
                if (c.compare(a[j], a[min]) < 0) {
                    min = j;
                }
            }
            if (min != i) {
                swap(a, i, min);
            }
        }
    }

    /** Shell sort with gaps n/2, n/4, ... 1. Roughly O(n^1.5) with this gap sequence. */
    public static <T> void shellSort(T[] a, Comparator<T> c) {
        check(a, c);
        for (int gap = a.length / 2; gap > 0; gap /= 2) {
            for (int i = gap; i < a.length; i++) {
                T temp = a[i];
                int j = i;
                while (j >= gap && c.compare(a[j - gap], temp) > 0) {
                    a[j] = a[j - gap];
                    j -= gap;
                }
                a[j] = temp;
            }
        }
    }

    private static <T> void swap(T[] a, int i, int j) {
        T temp = a[i];
        a[i] = a[j];
        a[j] = temp;
    }

    private static <T> void check(T[] a, Comparator<T> c) {
        if (a == null || c == null) {
            throw new IllegalArgumentException("Array and comparator must not be null");
        }
    }
}