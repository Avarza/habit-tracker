package cz.habittracker.controller;

import cz.habittracker.domain.Habit;
import cz.habittracker.domain.HabitEntry;
import cz.habittracker.dto.CreateHabitRequest;
import cz.habittracker.dto.HabitDto;
import cz.habittracker.dto.RecordHabitEntryRequest;
import cz.habittracker.service.HabitService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users/{userId}/habits")
public class HabitController {

    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HabitDto createHabit(@PathVariable Long userId, @Valid @RequestBody CreateHabitRequest request) {
        Habit habit = habitService.createHabit(userId, request.name(), request.frequency());
        return toDto(habit);
    }

    @GetMapping
    public List<HabitDto> getHabits(@PathVariable Long userId) {
        return habitService.getHabitsForUser(userId).stream().map(this::toDto).toList();
    }

    @PostMapping("/{habitId}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> recordEntry(
            @PathVariable Long userId,
            @PathVariable Long habitId,
            @Valid @RequestBody RecordHabitEntryRequest request
    ) {
        Habit habit = habitService.getHabitForUser(userId, habitId);
        HabitEntry entry = habitService.recordEntry(habit.getId(), request.date());
        return Map.of(
                "habitId", habit.getId(),
                "entryId", entry.getId(),
                "date", entry.getEntryDate()
        );
    }

    @GetMapping("/{habitId}/streak")
    public Map<String, Integer> getStreak(@PathVariable Long userId, @PathVariable Long habitId) {
        habitService.getHabitForUser(userId, habitId);
        return Map.of("streak", habitService.calculateStreak(habitId));
    }

    @PatchMapping("/{habitId}/archive")
    public HabitDto archiveHabit(@PathVariable Long userId, @PathVariable Long habitId) {
        habitService.getHabitForUser(userId, habitId);
        return toDto(habitService.archiveHabit(habitId));
    }

    private HabitDto toDto(Habit habit) {
        return HabitDto.from(habit, habitService.calculateStreak(habit.getId()));
    }
}
