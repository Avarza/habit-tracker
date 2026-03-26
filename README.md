# Habit Tracker

Spring Boot project focused on habit tracking with business rules, tests and CI support.

## Domain

The application works with:

- `User`
- `Habit`
- `HabitEntry`

Main relationships:

- `User` 1:N `Habit`
- `Habit` 1:N `HabitEntry`

## Core Rules

1. Future completion dates are not allowed.
2. A habit cannot be recorded twice on the same date.
3. Habit creation requires a valid frequency.
4. Archived habits cannot accept new entries.
5. Streak is calculated from consecutive completion dates.
