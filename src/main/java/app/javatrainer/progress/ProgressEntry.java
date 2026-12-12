package app.javatrainer.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(name = "progress", uniqueConstraints = @UniqueConstraint(columnNames = {"learnerId", "exerciseId"}))
public class ProgressEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 36)
    private String learnerId;

    @Column(nullable = false, length = 80)
    private String exerciseId;

    @Column(nullable = false)
    private boolean solved;

    @Column(nullable = false)
    private int attempts;

    @Column(nullable = false)
    private Instant updatedAt;

    protected ProgressEntry() {
    }

    public ProgressEntry(String learnerId, String exerciseId) {
        this.learnerId = learnerId;
        this.exerciseId = exerciseId;
        this.updatedAt = Instant.now();
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public boolean isSolved() {
        return solved;
    }

    public void setSolved(boolean solved) {
        this.solved = solved;
    }

    public int getAttempts() {
        return attempts;
    }

    public void setAttempts(int attempts) {
        this.attempts = attempts;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
