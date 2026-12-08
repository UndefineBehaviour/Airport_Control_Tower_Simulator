package com.airporttower.airporttower.engine;

/** One reversible step stored on the undo stack. Owner: Part 2. */
public interface UndoableAction {
    void undo();
    String describe();
}
