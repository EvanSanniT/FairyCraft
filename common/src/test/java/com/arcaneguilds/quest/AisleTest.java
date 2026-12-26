package com.arcaneguilds.quest;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AisleTest {
    private static Aisle on(int seat) {
        var in = new Aisle();
        in.sit(seat);
        return in;
    }

    @Test
    void everySeatIsItsOwn() {
        for (int i = 0; i < RailCar.SEATS; i++) {
            assertEquals(i, Aisle.beside(Aisle.along(i), Aisle.side(i) > 0));
            for (int k = 0; k < i; k++) assertTrue(Aisle.along(i) != Aisle.along(k) || Aisle.side(i) != Aisle.side(k));
        }
    }

    @Test
    void aSeatIsLeftAndTakenByWalking() {
        var in = on(0);
        in.step(0, 1, 0, false, false);
        assertEquals(0, in.seat, "pushing into the window keeps the seat");
        in.step(0, -1, 0, false, false);
        assertTrue(in.seat < 0 && in.walking, "the other way gets up");
        for (int i = 0; i < 20 && in.seat < 0; i++) in.step(0, -1, 0, false, false);
        assertEquals(1, in.seat, "and across the aisle is the seat opposite");
        in.step(0, 1, 0, false, false);
        for (int i = 0; i < 20; i++) in.step(0, -1, 1 << 1, false, false);
        assertEquals(-1, in.seat, "not on somebody's lap");
    }

    @Test
    void theAisleEndsAtAClosedDoorAndGoesOnThroughAnOpenOne() {
        var in = on(2);
        for (int i = 0; i < 200; i++) assertEquals(0, in.step(1, 0, 0, false, false));
        assertEquals(Aisle.END, in.along, 1e-9);
        assertTrue(Math.abs(in.side) <= Aisle.WIDE);
        int went = 0;
        for (int i = 0; i < 200 && went == 0; i++) went = in.step(-1, 0, 0, false, true);
        assertEquals(-1, went);
        assertTrue(in.along > Aisle.END && in.along < Aisle.APART / 2 + .1, "it comes out at the front of the carriage behind: " + in.along);
        assertEquals(RailRoute.CARS[1] - RailRoute.CARS[2], Aisle.APART);
    }

    @Test
    void doingNothingStaysPut() {
        var in = on(4);
        in.step(0, 0, 0, true, true);
        assertEquals(4, in.seat);
        assertFalse(in.walking);
    }
}
