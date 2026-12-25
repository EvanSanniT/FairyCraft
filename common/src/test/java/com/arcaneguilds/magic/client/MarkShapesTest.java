package com.arcaneguilds.magic.client;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MarkShapesTest {
    @Test
    void everyShapeIsADrawingWithRoomToChange() {
        for (var shape : MarkShapes.values()) {
            int ink = 0;
            var out = new StringBuilder(shape.label).append('\n');
            var cells = shape.cells();
            for (int i = 0; i < cells.length; i++) {
                if (cells[i]) ink++;
                out.append(cells[i] ? "##" : "  ");
                if (i % 24 == 23) out.append('\n');
            }
            assertTrue(ink > 60 && ink < 420, out.toString());
        }
    }
}
