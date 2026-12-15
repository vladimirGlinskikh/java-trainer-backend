package app.javatrainer.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProgressRepository extends JpaRepository<ProgressEntry, Long> {
    Optional<ProgressEntry> findByLearnerIdAndExerciseId(String learnerId, String exerciseId);

    List<ProgressEntry> findByLearnerId(String learnerId);

    long deleteByLearnerId(String learnerId);

    long deleteByLearnerIdAndExerciseIdIn(String learnerId, Collection<String> exerciseIds);
}
