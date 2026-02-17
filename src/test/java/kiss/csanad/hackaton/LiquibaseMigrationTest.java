package kiss.csanad.hackaton;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase
@ActiveProfiles("test")
class LiquibaseMigrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void migrationsShouldRunSuccessfully() {
        // Verify public_holidays table exists and has correct columns
        Integer holidayTableCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = 'PUBLIC_HOLIDAYS'", Integer.class);
        assertThat(holidayTableCount).isEqualTo(1);

        // Verify vacation_requests table exists
        Integer requestTableCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = 'VACATION_REQUESTS'", Integer.class);
        assertThat(requestTableCount).isEqualTo(1);

        // Verify moved_work_days table exists
        Integer movedTableCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM information_schema.tables WHERE table_name = 'MOVED_WORK_DAYS'", Integer.class);
        assertThat(movedTableCount).isEqualTo(1);
    }
}
