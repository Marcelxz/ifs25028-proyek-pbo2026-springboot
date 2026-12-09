package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class SchemaInitializerTest {

    @Test
    void initializeCanBeCalledRepeatedly() {
        DataSource dataSource = TestDb.create();
        assertDoesNotThrow(() -> SchemaInitializer.initialize(dataSource));
    }

    @Test
    void initializeWrapsDatabaseError() {
        assertThrows(RepositoryException.class, () -> SchemaInitializer.initialize(TestDb.broken()));
    }
}