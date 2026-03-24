package cz.habittracker.controller;

import cz.habittracker.domain.Habit;
import cz.habittracker.domain.HabitFrequency;
import cz.habittracker.domain.HabitStatus;
import cz.habittracker.domain.User;
import cz.habittracker.exception.BusinessRuleException;
import cz.habittracker.service.HabitService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HabitController.class)
@Import(cz.habittracker.exception.GlobalExceptionHandler.class)
class HabitControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private HabitService habitService;

    @Test
    @DisplayName("POST /api/users/{userId}/habits creates a habit")
    void createHabit_returnsCreatedHabit() throws Exception {
        User user = new User("jan.novak", "jan@example.com");
        user.setId(1L);

        Habit habit = new Habit("Meditation", HabitFrequency.DAILY, user);
        habit.setId(10L);
        habit.setStatus(HabitStatus.ACTIVE);

        when(habitService.createHabit(1L, "Meditation", HabitFrequency.DAILY)).thenReturn(habit);
        when(habitService.calculateStreak(10L)).thenReturn(0);

        mockMvc.perform(post("/api/users/1/habits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("name", "Meditation", "frequency", "DAILY"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.name").value("Meditation"))
                .andExpect(jsonPath("$.frequency").value("DAILY"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.streak").value(0));
    }

    @Test
    @DisplayName("POST /entries returns 400 for business rule violation")
    void recordEntry_returnsBadRequestForBusinessRule() throws Exception {
        User user = new User("jan.novak", "jan@example.com");
        user.setId(1L);
        Habit habit = new Habit("Meditation", HabitFrequency.DAILY, user);
        habit.setId(10L);

        when(habitService.getHabitForUser(1L, 10L)).thenReturn(habit);
        when(habitService.recordEntry(eq(10L), any(LocalDate.class)))
                .thenThrow(new BusinessRuleException("Cannot record habit completion for a future date."));

        mockMvc.perform(post("/api/users/1/habits/10/entries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("date", "2024-06-16"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Business Rule Violation"));
    }

    @Test
    @DisplayName("PATCH /archive returns archived habit")
    void archiveHabit_returnsArchivedHabit() throws Exception {
        User user = new User("jan.novak", "jan@example.com");
        user.setId(1L);
        Habit habit = new Habit("Meditation", HabitFrequency.DAILY, user);
        habit.setId(10L);
        habit.setStatus(HabitStatus.ARCHIVED);

        when(habitService.getHabitForUser(1L, 10L)).thenReturn(habit);
        when(habitService.archiveHabit(10L)).thenReturn(habit);
        when(habitService.calculateStreak(10L)).thenReturn(4);

        mockMvc.perform(patch("/api/users/1/habits/10/archive"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.streak").value(4));
    }

    @Test
    @DisplayName("GET /streak returns current streak")
    void getStreak_returnsCurrentStreak() throws Exception {
        User user = new User("jan.novak", "jan@example.com");
        user.setId(1L);
        Habit habit = new Habit("Meditation", HabitFrequency.DAILY, user);
        habit.setId(10L);

        when(habitService.getHabitForUser(1L, 10L)).thenReturn(habit);
        when(habitService.calculateStreak(10L)).thenReturn(3);

        mockMvc.perform(get("/api/users/1/habits/10/streak"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.streak").value(3));
    }
}
