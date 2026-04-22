package org.example.ai.platform;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PlatformFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rejectsProjectCreationWithoutToken() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Distributed Systems Reading Group","description":"Weekly paper review"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void supportsAuthProjectPaperCommentSemanticSearchAssistantAndDashboardFlow() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"alice",
                                  "email":"alice@example.com",
                                  "displayName":"Alice",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value("alice"));

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier":"alice",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String token = com.jayway.jsonpath.JsonPath.read(loginResult.getResponse().getContentAsString(), "$.token");

        MvcResult projectResult = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Distributed Systems Reading Group",
                                  "description":"Weekly paper review"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Distributed Systems Reading Group"))
                .andReturn();

        Number projectId = com.jayway.jsonpath.JsonPath.read(projectResult.getResponse().getContentAsString(), "$.id");

        MockMultipartFile raftFile = new MockMultipartFile(
                "file",
                "raft-notes.md",
                "text/markdown",
                ("# Raft\n" +
                        "Raft is a distributed consensus algorithm.\n\n" +
                        "It focuses on leader election, log replication, and safety.\n\n" +
                        "Teams often compare it with Paxos when discussing engineering tradeoffs.").getBytes()
        );

        MvcResult raftUploadResult = mockMvc.perform(multipart("/api/projects/{projectId}/papers", projectId.longValue())
                        .file(raftFile)
                        .param("title", "Raft Notes")
                        .param("category", "consensus")
                        .param("authorsText", "Alice")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Raft Notes"))
                .andExpect(jsonPath("$.category").value("consensus"))
                .andReturn();

        Number raftPaperId = com.jayway.jsonpath.JsonPath.read(raftUploadResult.getResponse().getContentAsString(), "$.id");

        MockMultipartFile mlFile = new MockMultipartFile(
                "file",
                "vision-notes.md",
                "text/markdown",
                ("# Vision Transformers\n" +
                        "Vision transformers apply self-attention to image patches.\n\n" +
                        "The method is strong for large-scale visual representation learning.").getBytes()
        );

        mockMvc.perform(multipart("/api/projects/{projectId}/papers", projectId.longValue())
                        .file(mlFile)
                        .param("title", "Vision Notes")
                        .param("category", "vision")
                        .param("authorsText", "Alice")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Vision Notes"));

        mockMvc.perform(get("/api/projects/{projectId}/papers/{paperId}", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Raft Notes"));

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/comments", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content":"Please compare Raft with Paxos for our next meeting."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Please compare Raft with Paxos for our next meeting."))
                .andExpect(jsonPath("$.author.displayName").value("Alice"));

        mockMvc.perform(get("/api/projects/{projectId}/papers/{paperId}/comments", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("Please compare Raft with Paxos for our next meeting."));

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/comments", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "content":"@AI Please summarize the key engineering focus of Raft for the team thread."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("@AI Please summarize the key engineering focus of Raft for the team thread."));

        mockMvc.perform(get("/api/projects/{projectId}/papers/{paperId}/comments", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[2].author.username").value("ai-assistant"))
                .andExpect(jsonPath("$[2].author.displayName").value("AI Assistant"))
                .andExpect(jsonPath("$[2].content").value(org.hamcrest.Matchers.containsString("Raft")));

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/assistant/summary", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tool").value("summary"))
                .andExpect(jsonPath("$.content").isNotEmpty())
                .andExpect(jsonPath("$.keywords[0]").isNotEmpty())
                .andExpect(jsonPath("$.citations[0].page").value(1));

        mockMvc.perform(post("/api/search/library")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "query":"distributed consensus algorithm"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.query").value("distributed consensus algorithm"))
                .andExpect(jsonPath("$.results[0].paperTitle").value("Raft Notes"))
                .andExpect(jsonPath("$.results[0].snippet").value(org.hamcrest.Matchers.containsString("distributed consensus algorithm")))
                .andExpect(jsonPath("$.results[0].citations[0].locator").isNotEmpty());

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/assistant/qa", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question":"What does Raft focus on?"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tool").value("qa"))
                .andExpect(jsonPath("$.content").isNotEmpty())
                .andExpect(jsonPath("$.citations[0].quote").value(org.hamcrest.Matchers.containsString("leader election")));

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/assistant/qa", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tool").value("qa"))
                .andExpect(jsonPath("$.content").isNotEmpty());

        mockMvc.perform(post("/api/projects/{projectId}/papers/{paperId}/assistant/latex", projectId.longValue(), raftPaperId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "selectedText":"a / b",
                                  "formulaImageBase64":"iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
                                  "formulaMimeType":"image/png"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tool").value("latex"))
                .andExpect(jsonPath("$.content").value(org.hamcrest.Matchers.containsString("\\frac{a}{b}")));

        mockMvc.perform(get("/api/dashboard/overview")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.projectCount").value(1))
                .andExpect(jsonPath("$.paperCount").value(2))
                .andExpect(jsonPath("$.memberCount").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.commentCount").value(3))
                .andExpect(jsonPath("$.questionCount").value(greaterThanOrEqualTo(4)))
                .andExpect(jsonPath("$.weeklyActivity[0].date").isNotEmpty())
                .andExpect(jsonPath("$.keywordCloud[0].term").isNotEmpty());
    }

    @Test
    void allowsInvitingMemberWithAtPrefixedUsername() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"owner_user",
                                  "email":"owner_user@example.com",
                                  "displayName":"Owner User",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"bob",
                                  "email":"bob@example.com",
                                  "displayName":"Bob",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isOk());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identifier":"owner_user",
                                  "password":"Password123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        String token = com.jayway.jsonpath.JsonPath.read(loginResult.getResponse().getContentAsString(), "$.token");

        MvcResult projectResult = mockMvc.perform(post("/api/projects")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Invite Test Project",
                                  "description":"Invite flow regression test"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();

        Number projectId = com.jayway.jsonpath.JsonPath.read(projectResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/projects/{projectId}/members", projectId.longValue())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username":"@bob",
                                  "role":"editor"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[*].username").value(hasItem("bob")));
    }
}
