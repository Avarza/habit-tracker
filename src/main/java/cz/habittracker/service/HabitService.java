package cz.habittracker.service;

import cz.habittracker.domain.Habit;
import cz.habittracker.domain.HabitEntry;
import cz.habittracker.domain.HabitFrequency;
import cz.habittracker.domain.HabitStatus;
import cz.habittracker.domain.User;
import cz.habittracker.exception.BusinessRuleException;
import cz.habittracker.exception.ResourceNotFoundException;
import cz.habittracker.repository.HabitEntryRepository;
import cz.habittracker.repository.HabitRepository;
import cz.habittracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class HabitService {

    private final HabitRepository habitRepository;
    private final HabitEntryRepository entryRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    public HabitService(
            HabitRepository habitRepository,
            HabitEntryRepository entryRepository,
            UserRepository userRepository,
            Clock clock
    ) {
        this.habitRepository = habitRepository;
        this.entryRepository = entryRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public Habit createHabit(Long userId, String name, HabitFrequency frequency) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User " + userId + " was not found."));

        if (frequency == null) {
            throw new BusinessRuleException("Habit must define a frequency.");
        }

        Habit habit = new Habit(name, frequency, user);
        user.addHabit(habit);
        return habitRepository.save(habit);
    }

    public HabitEntry recordEntry(Long habitId, LocalDate entryDate) {
        Habit habit = getHabit(habitId);
        LocalDate today = LocalDate.now(clock);

        validateEntryDate(entryDate, today);
        ensureHabitAcceptsEntries(habit);

        if (entryRepository.existsByHabitIdAndEntryDate(habitId, entryDate)) {
            throw new BusinessRuleException("Entry for this habit and date already exists.");
        }

        return entryRepository.save(new HabitEntry(habit, entryDate));
    }

    public Habit archiveHabit(Long habitId) {
        Habit habit = getHabit(habitId);
        ensureHabitCanBeArchived(habit);
        habit.setStatus(HabitStatus.ARCHIVED);
        return habitRepository.save(habit);
    }

    @Transactional(readOnly = true)
    public int calculateStreak(Long habitId) {
        getHabit(habitId);
        List<HabitEntry> entries = entryRepository.findAllByHabitIdOrderByEntryDateDesc(habitId);
        if (entries.isEmpty()) {
            return 0;
        }

        LocalDate expectedDate = entries.get(0).getEntryDate();
        int streak = 0;

        for (HabitEntry entry : entries) {
            if (!entry.getEntryDate().equals(expectedDate)) {
                break;
            }
            streak++;
            expectedDate = expectedDate.minusDays(1);
        }

        return streak;
    }

    @Transactional(readOnly = true)
    public Habit getHabit(Long habitId) {
        return habitRepository.findById(habitId)
                .orElseThrow(() -> new ResourceNotFoundException("Habit " + habitId + " was not found."));
    }

    @Transactional(readOnly = true)
    public Habit getHabitForUser(Long userId, Long habitId) {
        Habit habit = getHabit(habitId);
        if (!habit.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Habit " + habitId + " does not belong to user " + userId + ".");
        }
        return habit;
    }

    @Transactional(readOnly = true)
    public List<Habit> getHabitsForUser(Long userId) {
        return habitRepository.findAllByUserId(userId);
    }

    private void validateEntryDate(LocalDate entryDate, LocalDate today) {
        if (entryDate.isAfter(today)) {
            throw new BusinessRuleException("Cannot record habit completion for a future date.");
        }
    }

    private void ensureHabitAcceptsEntries(Habit habit) {
        if (!habit.isActive()) {
            throw new BusinessRuleException("Archived habit cannot be completed.");
        }
    }

    private void ensureHabitCanBeArchived(Habit habit) {
        if (habit.getStatus() == HabitStatus.ARCHIVED) {
            throw new BusinessRuleException("Habit is already archived.");
        }
    }
}
