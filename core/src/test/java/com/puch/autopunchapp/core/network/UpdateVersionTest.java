package com.puch.autopunchapp.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UpdateVersionTest {

    @Test
    public void prereleaseIdentifiers_areComparedNumerically() {
        assertTrue(version("0.8.0-alpha.2").compareTo(version("0.8.0-alpha.1")) > 0);
        assertTrue(version("0.8.0-alpha.10").compareTo(version("0.8.0-alpha.2")) > 0);
        assertTrue(version("0.8.0-beta.1").compareTo(version("0.8.0-alpha.99")) > 0);
        assertTrue(version("0.8.0-rc.1").compareTo(version("0.8.0-beta.9")) > 0);
        assertTrue(version("0.8.0").compareTo(version("0.8.0-rc.1")) > 0);
        assertTrue(version("0.8.1-alpha.1").compareTo(version("0.8.0")) > 0);
        assertTrue(version("0.7.0").compareTo(version("0.7.0-alpha")) > 0);
        assertEquals(0, version("0.7").compareTo(version("0.7.0")));
    }

    @Test
    public void historicalGiteeTags_preservePrereleaseSuffix() {
        UpdateVersion current = UpdateVersion.parseTag("v0.8.0-alpha.2");
        assertNotNull(current);
        assertEquals("0.8.0-alpha.2", current.toString());
        assertTrue(current.isPrerelease());

        UpdateVersion legacyPreview = UpdateVersion.parseTag("AutoPunch-v0.1-alpha");
        assertNotNull(legacyPreview);
        assertEquals("0.1.0-alpha", legacyPreview.toString());
        assertTrue(legacyPreview.isPrerelease());

        UpdateVersion legacyRelease = UpdateVersion.parseTag("AutoPunch-v0.4.1-release");
        assertNotNull(legacyRelease);
        assertEquals("0.4.1", legacyRelease.toString());
        assertFalse(legacyRelease.isPrerelease());

        UpdateVersion shortPreview = UpdateVersion.parseTag("v0.7-alpha");
        assertNotNull(shortPreview);
        assertEquals("0.7.0-alpha", shortPreview.toString());
        assertTrue(shortPreview.isPrerelease());
    }

    @Test
    public void updateInfo_usesSemanticComparison() {
        UpdateInfo alpha2 = info("0.8.0-alpha.2");
        assertTrue(alpha2.isNewerThan("0.8.0-alpha.1"));
        assertFalse(alpha2.isNewerThan("0.8.0-alpha.2"));
        assertFalse(alpha2.isNewerThan("0.8.0"));
        assertFalse(alpha2.isNewerThan("not-a-version"));
    }

    @Test
    public void malformedVersions_areRejected() {
        assertNull(UpdateVersion.parseVersion(null));
        assertNull(UpdateVersion.parseVersion(""));
        assertNull(UpdateVersion.parseVersion("v"));
        assertNull(UpdateVersion.parseVersion("0.x.0"));
        assertNull(UpdateVersion.parseVersion("0.8.0-"));
        assertNull(UpdateVersion.parseVersion("0.8.0-alpha..1"));
        assertNull(UpdateVersion.parseTag("AutoPunch"));
    }

    private static UpdateVersion version(String value) {
        UpdateVersion version = UpdateVersion.parseVersion(value);
        assertNotNull(value, version);
        return version;
    }

    private static UpdateInfo info(String version) {
        return new UpdateInfo(version, "更新说明", "https://example.test/app.apk", "app.apk");
    }
}
