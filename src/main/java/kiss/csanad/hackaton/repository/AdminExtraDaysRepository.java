package kiss.csanad.hackaton.repository;

import kiss.csanad.hackaton.entity.AdminExtraDays;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminExtraDaysRepository extends JpaRepository<AdminExtraDays, Long> {

    @Query("select coalesce(sum(a.extraDays), 0) from AdminExtraDays a where a.user.id = :userId and a.year = :year")
    int sumExtraDaysForUserAndYear(@Param("userId") Long userId, @Param("year") int year);
}