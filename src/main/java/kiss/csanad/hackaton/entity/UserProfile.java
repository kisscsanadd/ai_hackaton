package kiss.csanad.hackaton.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "user_profiles")
@Getter
@Setter
public class UserProfile {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "birth_year", nullable = false)
    private Integer birthYear;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "children_count", nullable = false)
    private Integer childrenCount = 0;

    @Column(name = "disabled_children_count", nullable = false)
    private Integer disabledChildrenCount = 0;

    @Column(name = "personal_disability", nullable = false)
    private Boolean personalDisability = false;

    @Column(name = "hazardous_work", nullable = false)
    private Boolean hazardousWork = false;
}
