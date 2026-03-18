package cz.habittracker.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(
        name = "habit_entries",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_habit_date",
                columnNames = {"habit_id", "entry_date"}   // business pravidlo č. 2 – idempotence
        )
)
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class HabitEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "habit_id", nullable = false)
    private Habit habit;

    @NotNull
    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    public HabitEntry(Habit habit, LocalDate entryDate) {
        this.habit     = habit;
        this.entryDate = entryDate;
    }
}