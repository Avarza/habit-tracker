package cz.habittracker.dto;

import cz.habittracker.domain.Habit;
import cz.habittracker.domain.HabitStatus;

public record HabitDto(
        Long id,
        String name,
        String frequency,
        HabitStatus status,
        Long userId,
        int streak
) {

    public static HabitDto from(Habit habit, int streak) {
        return new HabitDto(
                habit.getId(),
                habit.getName(),
                habit.getFrequency().name(),
                habit.getStatus(),
                habit.getUser().getId(),
                streak
        );
    }
}
