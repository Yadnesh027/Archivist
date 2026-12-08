package com.archivist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.archivist.project.ProjectRepository;
import com.archivist.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfig.class)
class DatabaseSmokeTest {

    @Autowired
    private UserRepository users;

    @Autowired
    private ProjectRepository projects;

    @Test
    void startsAgainstAFreshDatabaseWithTheMigrationsApplied() {
        assertEquals(0, users.count());
        assertEquals(0, projects.count());
    }
}