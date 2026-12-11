package com.arcaneguilds.world.edolas.lacrima;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** E2.3: the Magic Reserves math, clamping and rates-file loading. */
class ReserveRatesTest {
    @Test
    void shippedFileMatchesPlan() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/data/arcaneguilds/edolas/reserves.json"));
        assertEquals(new ReserveRates(0.001, 0.004, 0.01, 0.002), ReserveRates.parse(json));
    }

    @Test
    void customValuesAreRead() {
        ReserveRates r = ReserveRates.parse("{\"drain_per_charge_spent\":0.5,\"restore_per_ore_mined\":2}");
        assertEquals(0.5, r.chargeSpent());
        assertEquals(2, r.oreMined());
        assertEquals(ReserveRates.DEFAULT.engineShard(), r.engineShard());
    }

    @Test
    void negativeDrainsAreReadAsPositive() {
        assertEquals(0.3, ReserveRates.parse("{\"drain_per_x_ball\":-0.3}").xBall());
    }

    @Test
    void badValuesFallBack() {
        ReserveRates r = ReserveRates.parse("{\"drain_per_charge_spent\":\"lots\",\"drain_per_engine_shard\":500,"
                + "\"drain_per_x_ball\":[1]}");
        assertEquals(ReserveRates.DEFAULT, r);
        assertEquals(ReserveRates.DEFAULT, ReserveRates.parse("not json"));
        assertEquals(ReserveRates.DEFAULT, ReserveRates.parse("[]"));
    }

    @Test
    void applyClamps() {
        assertEquals(100, ReserveRates.apply(99.999, 0.002));
        assertEquals(0, ReserveRates.apply(0.0005, -0.001));
        assertEquals(50.002, ReserveRates.apply(50, 0.002), 1e-9);
        assertEquals(42, ReserveRates.apply(42, Double.NaN));
    }

    @Test
    void tenThousandChargesDrainTenPercent() {
        double p = 100;
        for (int i = 0; i < 10_000; i++) p = ReserveRates.apply(p, -ReserveRates.DEFAULT.chargeSpent());
        assertEquals(90, p, 1e-6);
    }
}
