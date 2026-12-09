package org.delcom.ifs25028springbootquizmaker.adapter.repository;

import java.lang.reflect.Proxy;
import java.sql.SQLException;
import java.util.UUID;
import javax.sql.DataSource;
import org.h2.jdbcx.JdbcDataSource;

final class TestDb {

    private TestDb() {
    }

    /** Database H2 in-memory baru (nama unik) lengkap dengan skema. */
    static DataSource create() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        SchemaInitializer.initialize(dataSource);
        return dataSource;
    }

    /** DataSource yang selalu gagal, untuk menguji penanganan error. */
    static DataSource broken() {
        return (DataSource) Proxy.newProxyInstance(TestDb.class.getClassLoader(),
                new Class<?>[] {DataSource.class}, (proxy, method, args) -> {
                    throw new SQLException("database rusak");
                });
    }
}