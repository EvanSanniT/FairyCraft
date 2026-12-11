package com.arcaneguilds.world;

import com.arcaneguilds.world.edolas.EdolasData;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Edolas world data survives a save and load, and a save without it still loads. */
class EdolasSaveTest {
    @Test
    void roundTrip() {
        var data = new EdolasData();
        data.setArrival(new BlockPos(-192, 80, -128));
        data.setGate(new BlockPos(10, 70, 20));
        data.setGateLevel(25);
        data.setRift(0, new BlockPos(100, 64, 0));
        data.setRift(2, new BlockPos(-100, 64, 50));
        var loaded = EdolasData.load(data.save(new CompoundTag(), null), null);
        assertEquals(new BlockPos(-192, 80, -128), loaded.storedArrival());
        assertEquals(new BlockPos(10, 70, 20), loaded.gate());
        assertEquals(25, loaded.gateLevel());
        assertEquals(3, loaded.rifts().size());
        assertEquals(new BlockPos(100, 64, 0), loaded.rifts().get(0));
        assertNull(loaded.rifts().get(1), "an unplaced rift stays empty");
        assertEquals(new BlockPos(-100, 64, 50), loaded.rifts().get(2));
    }

    @Test
    void emptyTagLoadsDefaults() {
        var loaded = EdolasData.load(new CompoundTag(), null);
        assertNull(loaded.storedArrival());
        assertNull(loaded.gate());
        assertEquals(EdolasData.DEFAULT_GATE_LEVEL, loaded.gateLevel());
        assertTrue(loaded.rifts().isEmpty());
    }
}
