package cz.habittracker.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record RecordHabitEntryRequest(@NotNull LocalDate date) {
}
