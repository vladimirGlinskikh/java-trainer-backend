package app.javatrainer.progress;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Service
public class ProgressService {
    private final ProgressRepository repository;

    public ProgressService(ProgressRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public ProgressEntry record(String learnerId, String exerciseId, boolean correct) {
        ProgressEntry entry = repository.findByLearnerIdAndExerciseId(learnerId, exerciseId)
                .orElseGet(() -> repository.save(new ProgressEntry(learnerId, exerciseId)));
        entry.setAttempts(entry.getAttempts() + 1);
        if (correct) {
            entry.setSolved(true);
        }
        entry.setUpdatedAt(Instant.now());
        return entry;
    }

    @Transactional(readOnly = true)
    public List<ProgressEntry> list(String learnerId) {
        return repository.findByLearnerId(learnerId);
    }

    @Transactional
    public void reset(String learnerId) {
        repository.deleteByLearnerId(learnerId);
    }

    @Transactional
    public void reset(String learnerId, Collection<String> exerciseIds) {
        if (exerciseIds.isEmpty()) {
            return;
        }
        repository.deleteByLearnerIdAndExerciseIdIn(learnerId, exerciseIds);
    }
}
