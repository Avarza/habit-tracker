package cz.habittracker.dto;

import cz.habittracker.domain.HabitFrequency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateHabitRequest(
        @NotBlank String name,
        @NotNull HabitFrequency frequency
) {
}
