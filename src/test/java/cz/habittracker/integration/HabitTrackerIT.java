package cz.habittracker.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class HabitTrackerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    @DisplayName("Full flow: create user, create habit, record entries, archive habit")
    void fullFlow_worksAcrossControllerServiceAndDatabase() throws Exception {
        String userResponse = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "jan.novak",
                                  "email": "jan@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long userId = readId(userResponse);

        String habitResponse = mockMvc.perform(post("/api/users/{userId}/habits", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Meditation",
                                  "frequency": "DAILY"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.streak").value(0))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long habitId = readId(habitResponse);

        mockMvc.perform(post("/api/users/{userId}/habits/{habitId}/entries", userId, habitId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "2024-06-14"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/users/{userId}/habits/{habitId}/entries", userId, habitId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "2024-06-15"
                                }
                                """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/users/{userId}/habits/{habitId}/streak", userId, habitId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.streak").value(2));

        mockMvc.perform(patch("/api/users/{userId}/habits/{habitId}/archive", userId, habitId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        mockMvc.perform(post("/api/users/{userId}/habits/{habitId}/entries", userId, habitId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "date": "2024-06-15"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    private Long readId(String json) throws Exception {
        JsonNode node = objectMapper.readTree(json);
        return node.get("id").asLong();
    }
}
