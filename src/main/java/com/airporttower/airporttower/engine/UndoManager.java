package com.airporttower.airporttower.engine;

import com.airporttower.airporttower.ds.stack.ArrayStack;

/**
 * Undo history backed by our custom ArrayStack.
 * Records reversible tower actions and undoes the most recent one (LIFO).
 */
public class UndoManager {

    private final ArrayStack<UndoableAction> history = new ArrayStack<>();

    public void record(UndoableAction action) {
        if (action == null) {
            throw new IllegalArgumentException("UndoableAction must not be null");
        }
        history.push(action);
    }

    /** Undoes the most recent action. Returns false when there is nothing to undo. */
    public boolean undoLast() {
        if (history.isEmpty()) {
            return false;
        }
        UndoableAction last = history.pop();
        last.undo();
        return true;
    }

    public String peekLastDescription() {
        return history.isEmpty() ? null : history.peek().describe();
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }

    public int historySize() {
        return history.size();
    }
}