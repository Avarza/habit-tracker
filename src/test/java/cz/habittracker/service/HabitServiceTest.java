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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HabitServiceTest {

    @Mock
    private HabitRepository habitRepository;

    @Mock
    private HabitEntryRepository entryRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private Clock clock;

    @InjectMocks
    private HabitService habitService;

    private static final LocalDate TODAY = LocalDate.of(2024, 6, 15);
    private static final LocalDate TOMORROW = TODAY.plusDays(1);
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);

    private User user;
    private Habit activeHabit;
    private Habit archivedHabit;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(
                TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault()
        );
        lenient().when(clock.instant()).thenReturn(fixedClock.instant());
        lenient().when(clock.getZone()).thenReturn(fixedClock.getZone());

        user = new User("jan.novak", "jan@example.com");
        user.setId(1L);

        activeHabit = new Habit("Meditation", HabitFrequency.DAILY, user);
        activeHabit.setId(10L);

        archivedHabit = new Habit("Running", HabitFrequency.DAILY, user);
        archivedHabit.setId(11L);
        archivedHabit.setStatus(HabitStatus.ARCHIVED);
    }

    @Nested
    @DisplayName("Future date rule")
    class FutureDateRule {

        @Test
        void recordEntry_futureDateThrowsException() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));

            assertThatThrownBy(() -> habitService.recordEntry(10L, TOMORROW))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("future");
        }

        @Test
        void recordEntry_todayIsAllowed() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.existsByHabitIdAndEntryDate(10L, TODAY)).thenReturn(false);
            HabitEntry saved = new HabitEntry(activeHabit, TODAY);
            saved.setId(1L);
            when(entryRepository.save(any(HabitEntry.class))).thenReturn(saved);

            HabitEntry result = habitService.recordEntry(10L, TODAY);

            assertThat(result.getEntryDate()).isEqualTo(TODAY);
            verify(entryRepository).save(any(HabitEntry.class));
        }
    }

    @Nested
    @DisplayName("Idempotence rule")
    class IdempotenceRule {

        @Test
        void recordEntry_duplicateOnSameDayThrowsException() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.existsByHabitIdAndEntryDate(10L, TODAY)).thenReturn(true);

            assertThatThrownBy(() -> habitService.recordEntry(10L, TODAY))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        void recordEntry_differentDayIsAllowed() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.existsByHabitIdAndEntryDate(10L, YESTERDAY)).thenReturn(false);
            when(entryRepository.save(any(HabitEntry.class))).thenAnswer(invocation -> invocation.getArgument(0));

            HabitEntry result = habitService.recordEntry(10L, YESTERDAY);

            assertThat(result.getEntryDate()).isEqualTo(YESTERDAY);
        }
    }

    @Nested
    @DisplayName("Habit creation rule")
    class HabitCreationRule {

        @Test
        void createHabit_nullFrequencyThrowsException() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(user));

            assertThatThrownBy(() -> habitService.createHabit(1L, "Workout", null))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("frequency");
        }

        @Test
        void createHabit_validFrequencySucceeds() {
            when(userRepository.findById(1L)).thenReturn(Optional.of(user));
            when(habitRepository.save(any(Habit.class))).thenAnswer(invocation -> {
                Habit habit = invocation.getArgument(0);
                habit.setId(99L);
                return habit;
            });

            Habit result = habitService.createHabit(1L, "Workout", HabitFrequency.DAILY);

            assertThat(result.getFrequency()).isEqualTo(HabitFrequency.DAILY);
            assertThat(result.getStatus()).isEqualTo(HabitStatus.ACTIVE);
        }
    }

    @Nested
    @DisplayName("Archived habit rule")
    class ArchivedHabitRule {

        @Test
        void recordEntry_archivedHabitThrowsException() {
            when(habitRepository.findById(11L)).thenReturn(Optional.of(archivedHabit));

            assertThatThrownBy(() -> habitService.recordEntry(11L, TODAY))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("Archived");
        }

        @Test
        void archiveHabit_changesStatusToArchived() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(habitRepository.save(any(Habit.class))).thenAnswer(invocation -> invocation.getArgument(0));

            Habit result = habitService.archiveHabit(10L);

            assertThat(result.getStatus()).isEqualTo(HabitStatus.ARCHIVED);
        }

        @Test
        void archiveHabit_alreadyArchivedThrowsException() {
            when(habitRepository.findById(11L)).thenReturn(Optional.of(archivedHabit));

            assertThatThrownBy(() -> habitService.archiveHabit(11L))
                    .isInstanceOf(BusinessRuleException.class)
                    .hasMessageContaining("already archived");
        }
    }

    @Nested
    @DisplayName("Streak calculation rule")
    class StreakCalculationRule {

        @Test
        void calculateStreak_noEntriesReturnsZero() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.findAllByHabitIdOrderByEntryDateDesc(10L)).thenReturn(List.of());

            assertThat(habitService.calculateStreak(10L)).isZero();
        }

        @Test
        void calculateStreak_threeConsecutiveDaysReturnsThree() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.findAllByHabitIdOrderByEntryDateDesc(10L)).thenReturn(List.of(
                    new HabitEntry(activeHabit, TODAY),
                    new HabitEntry(activeHabit, YESTERDAY),
                    new HabitEntry(activeHabit, TODAY.minusDays(2))
            ));

            assertThat(habitService.calculateStreak(10L)).isEqualTo(3);
        }

        @Test
        void calculateStreak_breaksOnGap() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.findAllByHabitIdOrderByEntryDateDesc(10L)).thenReturn(List.of(
                    new HabitEntry(activeHabit, TODAY),
                    new HabitEntry(activeHabit, TODAY.minusDays(2))
            ));

            assertThat(habitService.calculateStreak(10L)).isEqualTo(1);
        }

        @Test
        void calculateStreak_canStartYesterday() {
            when(habitRepository.findById(10L)).thenReturn(Optional.of(activeHabit));
            when(entryRepository.findAllByHabitIdOrderByEntryDateDesc(10L)).thenReturn(List.of(
                    new HabitEntry(activeHabit, YESTERDAY),
                    new HabitEntry(activeHabit, TODAY.minusDays(2))
            ));

            assertThat(habitService.calculateStreak(10L)).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("Not found cases")
    class NotFoundCases {

        @Test
        void recordEntry_missingHabitThrowsException() {
            when(habitRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> habitService.recordEntry(99L, TODAY))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        void createHabit_missingUserThrowsException() {
            when(userRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> habitService.createHabit(99L, "Workout", HabitFrequency.DAILY))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }
}
