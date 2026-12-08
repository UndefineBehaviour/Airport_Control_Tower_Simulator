package com.airporttower.airporttower.ds.sorting;

import org.junit.jupiter.api.Test;

import java.util.Comparator;

import static org.junit.jupiter.api.Assertions.*;

class SortingAndSearchTest {

    private static final Comparator<Integer> ASC = Integer::compare;

    @Test
    void everyAlgorithmSortsRandomDataWithDuplicates() {
        for (SortAlgorithm algo : SortAlgorithm.values()) {
            Integer[] data = {5, 2, 9, 1, 5, 6, 0, -3};
            SortingAlgorithms.sort(data, ASC, algo);
            assertArrayEquals(new Integer[]{-3, 0, 1, 2, 5, 5, 6, 9}, data, algo.toString());
        }
    }

    @Test
    void everyAlgorithmHandlesReversedSortedAndEqualData() {
        for (SortAlgorithm algo : SortAlgorithm.values()) {
            Integer[] reversed = {4, 3, 2, 1};
            SortingAlgorithms.sort(reversed, ASC, algo);
            assertArrayEquals(new Integer[]{1, 2, 3, 4}, reversed, algo.toString());

            Integer[] sorted = {1, 2, 3};
            SortingAlgorithms.sort(sorted, ASC, algo);
            assertArrayEquals(new Integer[]{1, 2, 3}, sorted, algo.toString());

            Integer[] equal = {7, 7, 7};
            SortingAlgorithms.sort(equal, ASC, algo);
            assertArrayEquals(new Integer[]{7, 7, 7}, equal, algo.toString());
        }
    }

    @Test
    void everyAlgorithmHandlesEmptyAndSingleElementArrays() {
        for (SortAlgorithm algo : SortAlgorithm.values()) {
            Integer[] empty = {};
            Integer[] one = {7};
            SortingAlgorithms.sort(empty, ASC, algo);
            SortingAlgorithms.sort(one, ASC, algo);
            assertEquals(0, empty.length);
            assertEquals(7, one[0]);
        }
    }

    @Test
    void everyAlgorithmAgreesOnALargerPseudoRandomArray() {
        for (SortAlgorithm algo : SortAlgorithm.values()) {
            Integer[] data = new Integer[200];
            long seed = 12345;
            for (int i = 0; i < data.length; i++) {
                seed = (seed * 1103515245L + 12345L) & 0x7fffffffL;
                data[i] = (int) (seed % 1000);
            }
            SortingAlgorithms.sort(data, ASC, algo);
            for (int i = 1; i < data.length; i++) {
                assertTrue(data[i - 1] <= data[i], algo + " left the array unsorted at " + i);
            }
        }
    }

    @Test
    void descendingComparatorIsRespected() {
        Integer[] data = {3, 1, 2};
        SortingAlgorithms.sort(data, ASC.reversed(), SortAlgorithm.SHELL);
        assertArrayEquals(new Integer[]{3, 2, 1}, data);
    }

    @Test
    void binarySearchFindsPresentValuesAndMissesAbsentOnes() {
        Integer[] a = {1, 3, 5, 7, 9, 11};
        assertEquals(0, SearchAlgorithms.binarySearch(a, 1, ASC));
        assertEquals(5, SearchAlgorithms.binarySearch(a, 11, ASC));
        assertEquals(3, SearchAlgorithms.binarySearch(a, 7, ASC));
        assertEquals(-1, SearchAlgorithms.binarySearch(a, 4, ASC));
        assertEquals(-1, SearchAlgorithms.binarySearch(a, 0, ASC));
        assertEquals(-1, SearchAlgorithms.binarySearch(a, 12, ASC));
        assertEquals(-1, SearchAlgorithms.binarySearch(new Integer[0], 4, ASC));
    }

    @Test
    void linearSearchFindsPresentValuesAndMissesAbsentOnes() {
        Integer[] a = {1, 3, 5, 7, 9, 11};
        assertEquals(4, SearchAlgorithms.linearSearch(a, 9, ASC));
        assertEquals(-1, SearchAlgorithms.linearSearch(a, 8, ASC));
        assertEquals(-1, SearchAlgorithms.linearSearch(new Integer[0], 8, ASC));
    }
}
