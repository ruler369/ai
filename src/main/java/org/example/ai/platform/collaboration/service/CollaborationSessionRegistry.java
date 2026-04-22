package org.example.ai.platform.collaboration.service;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CollaborationSessionRegistry {

    private final Map<String, CollaborationSession> sessions = new ConcurrentHashMap<>();

    public CollaborationSession register(WebSocketSession session,
                                         Long projectId,
                                         Long paperId,
                                         Long userId,
                                         String username,
                                         String displayName) {
        CollaborationSession collaborationSession = new CollaborationSession(
                session.getId(),
                projectId,
                paperId,
                userId,
                username,
                displayName,
                session
        );
        sessions.put(session.getId(), collaborationSession);
        return collaborationSession;
    }

    public CollaborationSession remove(String sessionId) {
        return sessions.remove(sessionId);
    }

    public CollaborationSession findBySessionId(String sessionId) {
        return sessions.get(sessionId);
    }

    public int countByPaperId(Long paperId) {
        return (int) sessions.values().stream().filter(session -> session.paperId().equals(paperId)).count();
    }

    public Collection<CollaborationSession> findByPaperId(Long paperId) {
        return sessions.values().stream().filter(session -> session.paperId().equals(paperId)).toList();
    }

    public record CollaborationSession(String sessionId,
                                       Long projectId,
                                       Long paperId,
                                       Long userId,
                                       String username,
                                       String displayName,
                                       WebSocketSession session) {
    }
}
