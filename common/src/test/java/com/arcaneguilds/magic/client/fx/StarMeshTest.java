package com.arcaneguilds.magic.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Step 2.20: the flat star used by Heavenly Body's star disc and orbiting stars. */
class StarMeshTest {
    @Test
    void fivePointStarHasTopBottomAndSides() {
        FxMesh star = Primitives.star(5, .45);
        // 10 rim points top and bottom, plus a centre each side.
        assertEquals(22, star.vertexCount());
        // A fan on top, one below and a side quad for each of the 10 rim edges.
        assertEquals(30, star.faceCount());
    }
}
