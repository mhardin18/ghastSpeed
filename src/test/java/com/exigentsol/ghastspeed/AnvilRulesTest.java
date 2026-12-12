package com.exigentsol.ghastspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AnvilRulesTest {

    @Test
    void levels() {
        assertEquals(1, HarnessAnvil.combinedLevel(0, 1, 3));
        assertEquals(3, HarnessAnvil.combinedLevel(2, 2, 3));
        assertEquals(3, HarnessAnvil.combinedLevel(3, 3, 3), "no level past the maximum by combining");
        assertEquals(3, HarnessAnvil.combinedLevel(3, 1, 3));
        assertEquals(5, HarnessAnvil.combinedLevel(1, 5, 3), "a higher level from a book is kept");
    }

    @Test
    void cost() {
        assertEquals(4 * 3, HarnessAnvil.cost(8, true, 3, 0, 0, false));
        assertEquals(8 * 3 + 1 + 3 + 1, HarnessAnvil.cost(8, false, 3, 1, 3, true));
        assertEquals(1, HarnessAnvil.cost(1, true, 1, 0, 0, false), "at least 1 from a book");
        assertEquals(7, HarnessAnvil.nextPenalty(3, 1));
    }

    @Test
    void roman() {
        assertEquals("I", GhastSpeed.roman(1));
        assertEquals("IV", GhastSpeed.roman(4));
        assertEquals("X", GhastSpeed.roman(10));
        assertEquals("0", GhastSpeed.roman(0));
    }

    @Test
    void percentFormat() {
        assertEquals("25", HarnessBoost.fmt(25));
        assertEquals("12.5", HarnessBoost.fmt(12.5));
    }
}
