package org.example.ai.platform.collaboration;

import org.example.ai.platform.collaboration.dto.CollaborationEvent;
import org.example.ai.platform.collaboration.service.CollaborationEventService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CollaborationEventServiceTest {

    private final CollaborationEventService collaborationEventService = new CollaborationEventService();

    @Test
    void createsPresenceEventWithTrimmedUserMetadata() {
        CollaborationEvent event = collaborationEventService.presence(
                "join",
                3L,
                7L,
                11L,
                "alice",
                " Alice ",
                2
        );

        assertEquals("presence", event.type());
        assertEquals("join", event.action());
        assertEquals(3L, event.projectId());
        assertEquals(7L, event.paperId());
        assertEquals(11L, event.userId());
        assertEquals("Alice", event.displayName());
        assertEquals(2, event.activeUsers());
    }

    @Test
    void createsHighlightEventWithSafeExcerpt() {
        CollaborationEvent event = collaborationEventService.highlight(
                3L,
                7L,
                11L,
                "alice",
                "Alice",
                " paragraph 2 ",
                "  Raft focuses on leader election and log replication across nodes.  ",
                4
        );

        assertEquals("highlight", event.type());
        assertEquals("paragraph 2", event.locator());
        assertTrue(event.selectedText().startsWith("Raft focuses on leader election"));
        assertEquals(4, event.activeUsers());
    }
}
