package com.arcaneguilds.core.network;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BuildCheckTest {
    private static final BuildCheck.Build SERVER = new BuildCheck.Build(BuildCheck.PROTOCOL, "0.8.3", "NeoForge");

    @Test
    void sameBuildStays() {
        assertNull(BuildCheck.verdict(SERVER, new BuildCheck.Build(BuildCheck.PROTOCOL, "0.8.3", "neoforge")));
    }

    @Test
    void otherVersionIsToldWhichToInstall() {
        String why = BuildCheck.verdict(SERVER, new BuildCheck.Build(BuildCheck.PROTOCOL, "0.8.2", "NeoForge"));
        assertNotNull(why);
        assertTrue(why.contains("FairyCraft 0.8.3 for NeoForge"), why);
        assertTrue(why.contains("0.8.2"), why);
    }

    @Test
    void otherLoaderOrProtocolIsTurnedAway() {
        assertNotNull(BuildCheck.verdict(SERVER, new BuildCheck.Build(BuildCheck.PROTOCOL, "0.8.3", "Fabric")));
        assertNotNull(BuildCheck.verdict(SERVER, new BuildCheck.Build(BuildCheck.PROTOCOL - 1, "0.8.3", "NeoForge")));
    }

    @Test
    void silentClientIsToldWhichToInstall() {
        String why = BuildCheck.verdict(SERVER, null);
        assertTrue(why.contains("FairyCraft 0.8.3 for NeoForge"), why);
    }
}
