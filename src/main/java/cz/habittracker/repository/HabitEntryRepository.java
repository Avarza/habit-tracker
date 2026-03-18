package cz.habittracker.repository;

import cz.habittracker.domain.HabitEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface HabitEntryRepository extends JpaRepository<HabitEntry, Long> {

    boolean existsByHabitIdAndEntryDate(Long habitId, LocalDate date);

    Optional<HabitEntry> findByHabitIdAndEntryDate(Long habitId, LocalDate date);

    /** Vrátí všechny záznamy pro daný habit seřazené od nejnovějšího – používá se pro výpočet streaku */
    List<HabitEntry> findAllByHabitIdOrderByEntryDateDesc(Long habitId);

    List<HabitEntry> findAllByHabitIdAndEntryDateBetween(Long habitId, LocalDate from, LocalDate to);
}