package com.vintact.vintact;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("integration")
class MySqlMigrationIT {
    private static final String TABLE_LABEL = "MYSQL-INTEGRATION-TEST";
    private static final LocalDate BUSINESS_DATE = LocalDate.of(2099, 12, 1);

    @Autowired
    JdbcTemplate jdbc;

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM orders WHERE service_table_id IN (SELECT id FROM service_tables WHERE table_label=?)", TABLE_LABEL);
        jdbc.update("DELETE FROM service_tables WHERE table_label=?", TABLE_LABEL);
        jdbc.update("DELETE FROM business_days WHERE business_date=?", BUSINESS_DATE);
        jdbc.update("DELETE FROM wines WHERE name='MySQL Integration Wine'");
    }

    @Test
    void flywayCreatesCoreTablesAndAuditTablesOnMySql() {
        assertEquals(1, tableExists("wines"));
        assertEquals(1, tableExists("service_tables"));
        assertEquals(1, tableExists("orders"));
        assertEquals(1, tableExists("audit_logs"));
        assertEquals(1, tableExists("login_attempts"));
        assertEquals(1, columnExists("orders", "final_amount"));
        assertEquals(1, columnExists("service_tables", "closed_at"));
    }

    @Test
    void mysqlStoresAndAggregatesFinalAmountForClosedTable() {
        jdbc.update("INSERT INTO business_days(business_date) VALUES(?)", BUSINESS_DATE);
        Long dayId = jdbc.queryForObject("SELECT id FROM business_days WHERE business_date=?", Long.class, BUSINESS_DATE);
        jdbc.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('MySQL Integration Wine','Integration','RED','Japan',5000)");
        Long wineId = jdbc.queryForObject("SELECT id FROM wines WHERE name='MySQL Integration Wine'", Long.class);
        jdbc.update("INSERT INTO service_tables(business_day_id,table_label,visited_at,status,closed_at) VALUES(?,?,CURRENT_TIMESTAMP,'CLOSED',CURRENT_TIMESTAMP)", dayId, TABLE_LABEL);
        Long tableId = jdbc.queryForObject("SELECT id FROM service_tables WHERE table_label=?", Long.class, TABLE_LABEL);
        jdbc.update("INSERT INTO orders(service_table_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status) VALUES(?,?,CURRENT_TIMESTAMP,'FIRST',6000,1,1000,5000,'CONFIRMED')", tableId, wineId);

        Long sales = jdbc.queryForObject("SELECT COALESCE(SUM(o.final_amount),0) FROM orders o JOIN service_tables st ON st.id=o.service_table_id WHERE st.table_label=? AND st.status<>'DELETED'", Long.class, TABLE_LABEL);
        assertEquals(5000L, sales);
    }

    private int tableExists(String tableName) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema=DATABASE() AND table_name=?", Integer.class, tableName);
    }

    private int columnExists(String tableName, String columnName) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.columns WHERE table_schema=DATABASE() AND table_name=? AND column_name=?", Integer.class, tableName, columnName);
    }
}
