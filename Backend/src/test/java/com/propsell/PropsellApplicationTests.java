package com.propsell;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

/** Smoke test: the whole app wires together with the in memory adapters (no database tables used). */
@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {"propsell.persistence=memory", "spring.datasource.url=jdbc:h2:mem:smoke;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
class PropsellApplicationTests {

    @Test
    void contextLoadsWithMemoryAdapters() {
    }
}
