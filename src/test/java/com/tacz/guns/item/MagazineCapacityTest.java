package com.tacz.guns.item;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MagazineCapacityTest {
    @Test void overfullMagazineHasNoSpaceForNewRounds() {
        assertEquals(0, MagazineCapacity.available(30, 129));
        assertEquals(0, MagazineCapacity.accepted(30, 129, 0));
        assertEquals(0, MagazineCapacity.accepted(30, 129, 7));
    }

    @Test void normalAndMalformedCountsAreBoundedWithoutOverflow() {
        assertEquals(5, MagazineCapacity.available(30, 25));
        assertEquals(5, MagazineCapacity.accepted(30, 25, Integer.MAX_VALUE));
        assertEquals(2, MagazineCapacity.accepted(30, 25, 2));
        assertEquals(Integer.MAX_VALUE, MagazineCapacity.available(Integer.MAX_VALUE, -1));
        assertEquals(0, MagazineCapacity.available(-1, Integer.MAX_VALUE));
        assertEquals(0, MagazineCapacity.accepted(30, 0, -1));
    }
}
