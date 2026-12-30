package com.puch.autopunchapp.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class ReleaseSelectorTest {

    @Test
    public void previewChannel_offersNextPrerelease() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("0.8.0-alpha.1"),
                info("0.8.0-alpha.2"),
                info("0.8.0-alpha.10"),
                info("0.7.0")
        );

        UpdateInfo selected = ReleaseSelector.selectBest(candidates, "0.8.0-alpha.2", true);
        assertEquals("0.8.0-alpha.10", selected.getVersionName());
    }

    @Test
    public void stableChannel_skipsPreviewVersions() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("0.8.0-alpha.2"),
                info("0.8.0"),
                info("0.8.1-beta.1"),
                info("0.8.2-rc.1")
        );

        UpdateInfo selected = ReleaseSelector.selectBest(candidates, "0.5.0", false);
        assertEquals("0.8.0", selected.getVersionName());
    }

    @Test
    public void previewChannel_offersStableReleaseOverCurrentPrerelease() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("0.8.0-alpha.2"),
                info("0.8.0")
        );

        UpdateInfo selected = ReleaseSelector.selectBest(candidates, "0.8.0-alpha.2", true);
        assertEquals("0.8.0", selected.getVersionName());
    }

    @Test
    public void latestEqualOrOlderVersions_doNotTriggerUpdate() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("0.8.0-alpha.1"),
                info("0.8.0-alpha.2"),
                info("0.8.0-beta.1")
        );

        assertNull(ReleaseSelector.selectBest(candidates, "0.8.0-alpha.2", false));
        assertNull(ReleaseSelector.selectBest(candidates, "0.8.0-beta.1", true));
        assertNull(ReleaseSelector.selectBest(candidates, "1.0.0", true));
        assertNull(ReleaseSelector.selectBest(Collections.emptyList(), "0.8.0", true));
    }

    @Test
    public void highestSemanticVersionWins_regardlessOfApiOrder() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("0.8.0"),
                info("0.8.0-alpha.2"),
                info("0.9.0-beta.1")
        );

        assertEquals("0.9.0-beta.1",
                ReleaseSelector.selectBest(candidates, "0.8.0", true).getVersionName());
        assertEquals("0.8.0",
                ReleaseSelector.selectBest(candidates, "0.8.0-alpha.2", false).getVersionName());
    }

    @Test
    public void malformedCurrentVersionOrCandidates_areIgnored() {
        List<UpdateInfo> candidates = Arrays.asList(
                info("invalid"),
                null,
                info("0.9.0")
        );

        assertEquals("0.9.0",
                ReleaseSelector.selectBest(candidates, "0.8.0", false).getVersionName());
        assertNull(ReleaseSelector.selectBest(candidates, "invalid", false));
    }

    private static UpdateInfo info(String version) {
        return new UpdateInfo(version, "更新说明", "https://example.test/app.apk", "app.apk");
    }
}
