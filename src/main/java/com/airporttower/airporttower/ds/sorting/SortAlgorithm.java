package com.airporttower.airporttower.ds.sorting;

/** The four sorting algorithms of Module 1. The Flights screen lets the user pick one. Owner: Student 2. */
public enum SortAlgorithm {
    BUBBLE("Bubble sort"),
    INSERTION("Insertion sort"),
    SELECTION("Selection sort"),
    SHELL("Shell sort");

    private final String label;

    SortAlgorithm(String label) { this.label = label; }

    @Override
    public String toString() { return label; }
}