package kiss.csanad.hackaton.repository;

import kiss.csanad.hackaton.entity.VacationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VacationRequestRepository extends JpaRepository<VacationRequest, Long> {
    List<VacationRequest> findByUserId(Long userId);

    List<VacationRequest> findByUserIdAndStatus(Long userId, String status);

    List<VacationRequest> findByUserIdAndStatusAndType(Long userId, String status, String type);

    List<VacationRequest> findByStatus(String status);
}
