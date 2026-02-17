package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.AdminExtraDaysDto;
import kiss.csanad.hackaton.entity.AdminExtraDays;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.repository.AdminExtraDaysRepository;
import kiss.csanad.hackaton.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class AdminExtraDaysService {

    private final AdminExtraDaysRepository adminExtraDaysRepository;
    private final UserRepository userRepository;

    public AdminExtraDaysService(AdminExtraDaysRepository adminExtraDaysRepository, UserRepository userRepository) {
        this.adminExtraDaysRepository = adminExtraDaysRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public AdminExtraDaysDto addExtraDays(Long userId, int extraDays, String note) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        AdminExtraDays entry = new AdminExtraDays();
        entry.setUser(user);
        entry.setExtraDays(extraDays);
        entry.setNote(note);
        entry.setYear(LocalDate.now().getYear());

        AdminExtraDays saved = adminExtraDaysRepository.save(entry);
        return new AdminExtraDaysDto(
                saved.getId(),
                saved.getUser().getId(),
                saved.getExtraDays(),
                saved.getNote(),
                saved.getYear(),
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public int getExtraDaysForYear(Long userId, int year) {
        return adminExtraDaysRepository.sumExtraDaysForUserAndYear(userId, year);
    }
}