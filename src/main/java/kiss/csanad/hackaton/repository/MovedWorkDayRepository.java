package kiss.csanad.hackaton.repository;

import kiss.csanad.hackaton.entity.MovedWorkDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface MovedWorkDayRepository extends JpaRepository<MovedWorkDay, Long> {
    List<MovedWorkDay> findByDateBetween(LocalDate start, LocalDate end);
}
