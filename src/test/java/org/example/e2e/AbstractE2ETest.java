package org.example.e2e;

import org.example.support.AbstractPostgresTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@Tag("e2e")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class AbstractE2ETest extends AbstractPostgresTest {
    @Value("${local.server.port}")
    private int port;

    protected Api api;

    @BeforeEach
    void initializeApi() {
        api = new Api(port);
    }
}
