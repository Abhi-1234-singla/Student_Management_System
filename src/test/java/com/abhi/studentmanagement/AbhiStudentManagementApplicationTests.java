package com.abhi.studentmanagement;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests for {@link AbhiStudentManagementApplication}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AbhiStudentManagementApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${spring.security.user.name}")
    private String authUsername;

    @Value("${spring.security.user.password}")
    private String authPassword;

    @Test
    void helloEndpointReturnsMessage() throws Exception {
        mockMvc.perform(get("/hello"))
                .andExpect(status().isOk())
                .andExpect(content().string("Hello, Spring Boot!"));
    }

    @Test
    void invalidStudentDataReturnsBadRequest() throws Exception {
        String invalidJson = """
                {
                    "name": "",
                    "email": "not-an-email"
                }
                """;

        mockMvc.perform(post("/students")
                        .with(httpBasic(authUsername, authPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.name").value("Student name is required"))
                .andExpect(jsonPath("$.email").value("Please provide a valid email address"));
    }

    @Test
    void unauthenticatedStudentsEndpointReturnsUnauthorized() throws Exception {
        mockMvc.perform(get("/students"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentCrudPaginationSortingSearchAndCoursesFlow() throws Exception {
        String zaraJson = """
                {
                    "name": "Zara Khan",
                    "email": "zara@example.com"
                }
                """;
        String abhiJson = """
                {
                    "name": "Abhi Sharma",
                    "email": "abhi@example.com"
                }
                """;

        MvcResult createdZara = mockMvc.perform(post("/students")
                        .with(httpBasic(authUsername, authPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(zaraJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Zara Khan"))
                .andReturn();

        MvcResult createdAbhi = mockMvc.perform(post("/students")
                        .with(httpBasic(authUsername, authPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(abhiJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Abhi Sharma"))
                .andReturn();

        JsonNode abhiNode = objectMapper.readTree(createdAbhi.getResponse().getContentAsString());
        int abhiId = abhiNode.get("id").asInt();
        int zaraId = objectMapper.readTree(createdZara.getResponse().getContentAsString()).get("id").asInt();

        // Add course to Abhi
        String courseJson = """
                {
                    "courseName": "Spring Boot",
                    "credits": 4
                }
                """;
        mockMvc.perform(post("/students/{studentId}/courses", abhiId)
                        .with(httpBasic(authUsername, authPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(courseJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseName").value("Spring Boot"))
                .andExpect(jsonPath("$.credits").value(4));

        // Verify courses endpoint
        mockMvc.perform(get("/courses")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].courseName").value("Spring Boot"));

        // Verify sorting by name (Abhi comes before Zara)
        mockMvc.perform(get("/students/sort/name")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Abhi Sharma"))
                .andExpect(jsonPath("$[1].name").value("Zara Khan"));

        // Verify pagination
        mockMvc.perform(get("/students/page?page=0&size=1")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2));

        // Verify derived query searches
        mockMvc.perform(get("/students/search/name/{name}", "Abhi Sharma")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("abhi@example.com"));

        mockMvc.perform(get("/students/search/name/contains/{keyword}", "Shar")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Abhi Sharma"));

        mockMvc.perform(get("/students/search/email/{email}", "zara@example.com")
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Zara Khan"));

        // Verify update and get by ID
        String updatedAbhiJson = """
                {
                    "name": "Abhi Updated",
                    "email": "abhi.updated@example.com"
                }
                """;
        mockMvc.perform(put("/students/{id}", abhiId)
                        .with(httpBasic(authUsername, authPassword))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedAbhiJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Abhi Updated"));

        mockMvc.perform(get("/students/{id}", abhiId)
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.courses[0].courseName").value("Spring Boot"));

        // Verify delete and 404 on missing ID
        mockMvc.perform(delete("/students/{id}", zaraId)
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/students/{id}", zaraId)
                        .with(httpBasic(authUsername, authPassword)))
                .andExpect(status().isNotFound());
    }
}
