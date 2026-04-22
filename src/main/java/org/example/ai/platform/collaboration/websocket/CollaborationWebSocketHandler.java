package org.example.ai.platform.collaboration.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import org.example.ai.platform.collaboration.dto.CollaborationEvent;
import org.example.ai.platform.collaboration.dto.CollaborationMessage;
import org.example.ai.platform.collaboration.service.CollaborationEventService;
import org.example.ai.platform.collaboration.service.CollaborationSessionRegistry;
import org.example.ai.platform.paper.model.PaperEntity;
import org.example.ai.platform.paper.service.PaperService;
import org.example.ai.platform.security.JwtTokenService;
import org.example.ai.platform.user.model.UserEntity;
import org.example.ai.platform.user.service.UserService;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@Component
public class CollaborationWebSocketHandler extends TextWebSocketHandler {

    private final ObjectMapper objectMapper;
    private final JwtTokenService jwtTokenService;
    private final UserService userService;
    private final PaperService paperService;
    private final CollaborationSessionRegistry collaborationSessionRegistry;
    private final CollaborationEventService collaborationEventService;

    public CollaborationWebSocketHandler(ObjectMapper objectMapper,
                                         JwtTokenService jwtTokenService,
                                         UserService userService,
                                         PaperService paperService,
                                         CollaborationSessionRegistry collaborationSessionRegistry,
                                         CollaborationEventService collaborationEventService) {
        this.objectMapper = objectMapper;
        this.jwtTokenService = jwtTokenService;
        this.userService = userService;
        this.paperService = paperService;
        this.collaborationSessionRegistry = collaborationSessionRegistry;
        this.collaborationEventService = collaborationEventService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        ConnectionContext context = authenticate(session.getUri());
        PaperEntity paper = paperService.requirePaper(context.projectId(), context.paperId(), context.userId());
        UserEntity user = userService.getRequiredUser(context.userId());

        CollaborationSessionRegistry.CollaborationSession registered = collaborationSessionRegistry.register(
                session,
                context.projectId(),
                paper.getId(),
                user.getId(),
                user.getUsername(),
                user.getDisplayName()
        );

        broadcast(
                paper.getId(),
                collaborationEventService.presence(
                        "join",
                        registered.projectId(),
                        registered.paperId(),
                        registered.userId(),
                        registered.username(),
                        registered.displayName(),
                        collaborationSessionRegistry.countByPaperId(registered.paperId())
                )
        );
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        CollaborationSessionRegistry.CollaborationSession collaborationSession = requireSession(session.getId());
        CollaborationMessage payload = objectMapper.readValue(message.getPayload(), CollaborationMessage.class);

        if (!"highlight".equals(payload.type())) {
            return;
        }

        broadcast(
                collaborationSession.paperId(),
                collaborationEventService.highlight(
                        collaborationSession.projectId(),
                        collaborationSession.paperId(),
                        collaborationSession.userId(),
                        collaborationSession.username(),
                        collaborationSession.displayName(),
                        payload.locator(),
                        payload.selectedText(),
                        collaborationSessionRegistry.countByPaperId(collaborationSession.paperId())
                )
        );
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        CollaborationSessionRegistry.CollaborationSession removed = collaborationSessionRegistry.remove(session.getId());
        if (removed != null) {
            broadcast(
                    removed.paperId(),
                    collaborationEventService.presence(
                            "leave",
                            removed.projectId(),
                            removed.paperId(),
                            removed.userId(),
                            removed.username(),
                            removed.displayName(),
                            collaborationSessionRegistry.countByPaperId(removed.paperId())
                    )
            );
        }
        super.afterConnectionClosed(session, status);
    }

    private void broadcast(Long paperId, CollaborationEvent event) throws IOException {
        String payload = objectMapper.writeValueAsString(event);
        TextMessage outbound = new TextMessage(payload);
        for (CollaborationSessionRegistry.CollaborationSession collaborationSession : collaborationSessionRegistry.findByPaperId(paperId)) {
            if (collaborationSession.session().isOpen()) {
                collaborationSession.session().sendMessage(outbound);
            }
        }
    }

    private CollaborationSessionRegistry.CollaborationSession requireSession(String sessionId) {
        CollaborationSessionRegistry.CollaborationSession session = collaborationSessionRegistry.findBySessionId(sessionId);
        if (session == null) {
            throw new IllegalStateException("Unknown collaboration session");
        }
        return session;
    }

    private ConnectionContext authenticate(URI uri) {
        Map<String, String> parameters = queryParams(uri);
        String token = parameters.get("token");
        if (!StringUtils.hasText(token)) {
            throw new IllegalArgumentException("Missing websocket token");
        }

        Claims claims = jwtTokenService.parse(token);
        Long userId = claims.get("userId", Long.class);
        Long projectId = Long.valueOf(parameters.get("projectId"));
        Long paperId = Long.valueOf(parameters.get("paperId"));
        return new ConnectionContext(userId, projectId, paperId);
    }

    private Map<String, String> queryParams(URI uri) {
        Map<String, String> values = new HashMap<>();
        String query = uri == null ? null : uri.getQuery();
        if (!StringUtils.hasText(query)) {
            return values;
        }
        for (String pair : query.split("&")) {
            String[] segments = pair.split("=", 2);
            if (segments.length == 2) {
                values.put(segments[0], segments[1]);
            }
        }
        return values;
    }

    private record ConnectionContext(Long userId, Long projectId, Long paperId) {
    }
}
