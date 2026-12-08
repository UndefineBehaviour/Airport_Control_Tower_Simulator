package com.airporttower.airporttower.web.dto;

/** The flight hash table as text, plus its size figures. */
public record HashTableView(int capacity, int size, double loadFactor, String dump) {
}
