package com.arcaneguilds.core.network;

import com.arcaneguilds.magic.MagicKits;
import com.arcaneguilds.magic.UnisonRaids;
import com.arcaneguilds.magic.kit.KitCatalogNbt;
import io.netty.buffer.Unpooled;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class UnisonCatalogTest {
    @Test
    void theFullCatalogAndNamedRaidsFitTheClientDecodeBudget() {
        var kits = MagicKits.bundled();
        var tag = KitCatalogNbt.write(kits, MagicKits.bundledPower(), MagicKits.bundledProgression(), MagicKits.bundledStats());
        UnisonRaids.writeCatalog(tag);
        var bytes = Unpooled.buffer();
        try {
            ModNetwork.Catalog.CODEC.encode(bytes, new ModNetwork.Catalog(tag));
            var read = ModNetwork.Catalog.CODEC.decode(bytes).tag();
            int wire = bytes.writerIndex();
            assertFalse(bytes.isReadable());
            System.out.println("Magic catalog packet: " + wire + " bytes compressed");
            org.junit.jupiter.api.Assertions.assertTrue(wire < 512 * 1024,
                    "the compressed catalog stays well under the 1 MiB payload limit: " + wire);
            assertEquals(tag, read);
            assertEquals(6, read.getList("unison_raids", Tag.TAG_COMPOUND).size());
        } finally {
            bytes.release();
        }
    }
}
