package org.example.ai.chat.controller;

import org.example.ai.chat.service.ChatService;
import org.example.ai.platform.activity.mapper.ResearchActivityMapper;
import org.example.ai.platform.comment.mapper.PaperCommentMapper;
import org.example.ai.platform.paper.mapper.PaperMapper;
import org.example.ai.platform.project.mapper.ProjectMapper;
import org.example.ai.platform.project.mapper.ProjectMemberMapper;
import org.example.ai.platform.security.JwtAuthenticationFilter;
import org.example.ai.platform.user.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
@AutoConfigureMockMvc(addFilters = false)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatService chatService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private UserMapper userMapper;

    @MockBean
    private ProjectMapper projectMapper;

    @MockBean
    private ProjectMemberMapper projectMemberMapper;

    @MockBean
    private PaperMapper paperMapper;

    @MockBean
    private PaperCommentMapper paperCommentMapper;

    @MockBean
    private ResearchActivityMapper researchActivityMapper;

    @Test
    void streamsMessageAndDoneEvents() throws Exception {
        doAnswer(invocation -> {
            invocation.<java.util.function.Consumer<String>>getArgument(3).accept("hello world");
            invocation.<Runnable>getArgument(4).run();
            return null;
        }).when(chatService).streamChat(eq("Explain this paper"), isNull(), isNull(), any(), any(), any());

        MvcResult mvcResult = mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Explain this paper"}
                                """))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, startsWith(MediaType.TEXT_EVENT_STREAM_VALUE)))
                .andExpect(content().string(containsString("event:message")))
                .andExpect(content().string(containsString("data:{\"content\":\"hello world\"}")))
                .andExpect(content().string(containsString("event:done")))
                .andExpect(content().string(containsString("data:[DONE]")));
    }

    @Test
    void rejectsBlankMessages() throws Exception {
        mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"   "}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void emitsReadableErrorWhenExceptionMessageIsBlank() throws Exception {
        doAnswer(invocation -> {
            invocation.<java.util.function.Consumer<Throwable>>getArgument(5).accept(new RuntimeException(""));
            return null;
        }).when(chatService).streamChat(eq("Explain this paper"), isNull(), isNull(), any(), any(), any());

        MvcResult mvcResult = mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Explain this paper"}
                                """))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("event:error")))
                .andExpect(content().string(containsString("data:Upstream AI request failed without details")))
                .andExpect(content().string(containsString("event:done")))
                .andExpect(content().string(containsString("data:[DONE]")));
    }

    @Test
    void emitsModelNotFoundGuidance() throws Exception {
        class ModelNotFoundException extends RuntimeException {
            ModelNotFoundException() {
                super("");
            }
        }

        doAnswer(invocation -> {
            invocation.<java.util.function.Consumer<Throwable>>getArgument(5).accept(new ModelNotFoundException());
            return null;
        }).when(chatService).streamChat(eq("Explain this paper"), isNull(), isNull(), any(), any(), any());

        MvcResult mvcResult = mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message":"Explain this paper"}
                                """))
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Model not found")))
                .andExpect(content().string(containsString("/compatible-mode/v1")))
                .andExpect(content().string(containsString("app.ai.model-name")));
    }
}
