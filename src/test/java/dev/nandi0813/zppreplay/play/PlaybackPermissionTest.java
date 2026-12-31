package dev.nandi0813.zppreplay.play;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PlaybackPermissionTest {

    @Test
    void archiveOnlyReplaysRequireTheSavedReplayPermission() {
        assertTrue(PlaybackManager.canWatch(false, true, false, false, false, true));
        assertFalse(PlaybackManager.canWatch(false, true, true, true, false, false));
        assertFalse(PlaybackManager.canWatch(false, true, false, false, true, false));
    }

    @Test
    void savingAReplayKeepsTheNormalAccessAndAddsTheSavedPermission() {
        assertTrue(PlaybackManager.canWatch(true, true, true, true, false, false));
        assertTrue(PlaybackManager.canWatch(true, true, false, false, true, false));
        assertTrue(PlaybackManager.canWatch(true, true, false, false, false, true));
        assertFalse(PlaybackManager.canWatch(true, true, false, true, false, false));
    }

    @Test
    void regularReplaysKeepTheirExistingPermissionRules() {
        assertTrue(PlaybackManager.canWatch(true, false, true, true, false, false));
        assertTrue(PlaybackManager.canWatch(true, false, false, false, true, false));
        assertFalse(PlaybackManager.canWatch(true, false, false, true, false, true));
    }
}
