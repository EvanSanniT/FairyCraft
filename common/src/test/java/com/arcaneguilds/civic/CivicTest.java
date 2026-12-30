package com.arcaneguilds.civic;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CivicTest {
    @Test void aGuildKeepsItsTreasuryAndOnlyCurrentRegionalScores() {
        var port = new CompoundTag();
        port.putString("phase", "unrelated");
        assertFalse(Patronage.sponsor(port, 13, "Greenhollow"));
        Patronage.donate(port, 275000);
        assertFalse(Patronage.sponsor(port, 13, ""));
        for (int i = 0; i < 10; i++) assertTrue(Patronage.sponsor(port, 13, "Greenhollow"));
        assertFalse(Patronage.sponsor(port, 13, "Greenhollow"));
        assertEquals(25000, Patronage.balance(port));
        var copy = port.copy();
        assertEquals(10, Patronage.points(copy, 13, "Greenhollow"));
        assertEquals(0, Patronage.points(copy, 13, "Railford"));
        assertEquals(0, Patronage.points(copy, 14, "Greenhollow"));
        assertTrue(Patronage.sponsor(copy, 14, "Railford"));
        assertEquals(0, Patronage.points(copy, 14, "Greenhollow"));
        assertEquals(1, Patronage.points(copy, 14, "Railford"));
        assertEquals(0, Patronage.balance(copy));
        assertEquals("unrelated", copy.getString("phase"));
    }

    @Test void rejectsNegativeAndOverflowingDonations() {
        assertTrue(Patronage.canDonate(0, Patronage.CAP));
        assertFalse(Patronage.canDonate(Patronage.CAP, 1));
        assertFalse(Patronage.canDonate(1, Long.MAX_VALUE));
        assertFalse(Patronage.canDonate(100, -5));
        assertFalse(Patronage.canDonate(10, 0));
    }

    @Test void marketAndHomeSurviveRestartAndStaleQuotesCannotTouchNewStock() {
        UUID seller = UUID.randomUUID();
        var data = new CivicData();
        var bed = new BlockPos(-112, 85, 5222);
        data.register(seller, bed);
        assertFalse(data.list(seller, "Test", "bread", 65, 100));
        assertFalse(data.list(seller, "Test", "bread", 5, -1));
        assertTrue(data.list(seller, "Test", "bread", 5, 100));
        assertFalse(data.list(seller, "Test", "arrow", 3, 200));
        var original = data.offer(seller);
        var restored = CivicData.load(data.save(new CompoundTag(), null), null);
        assertEquals(bed, restored.home(seller));
        assertEquals(original, restored.quote(original.id()));
        restored.remove(original);
        var empty = CivicData.load(restored.save(new CompoundTag(), null), null);
        assertTrue(empty.list(seller, "Test", "arrow", 3, 200));
        empty.remove(original);
        assertNull(empty.quote(original.id()));
        assertEquals("arrow", empty.offer(seller).item());
        assertEquals(1, empty.page(1).size());
        assertTrue(empty.page(2).isEmpty());
    }
}
