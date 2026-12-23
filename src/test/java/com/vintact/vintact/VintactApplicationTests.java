package com.vintact.vintact;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
class VintactApplicationTests {

	@Autowired WebApplicationContext webApplicationContext;
	@Autowired JdbcTemplate jdbcTemplate;
	MockMvc mockMvc;

	@BeforeEach
	void setUpMockMvc() {
		mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
	}

	@Test
	void contextLoads() {
	}

	@Test
	void connectsToDatabase() {
		org.junit.jupiter.api.Assertions.assertEquals(
				Integer.valueOf(1),
				jdbcTemplate.queryForObject("SELECT 1", Integer.class));
	}

	@Test
	void healthDoesNotRequireDatabase() throws Exception {
		mockMvc.perform(get("/health")).andExpect(status().isOk());
	}

	@Test
	void serviceRecordCanBeClosedAndClosedTableCannotReceiveOrder() throws Exception {
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('Test Wine','Test Producer','RED','Japan',5000)");
		Long wineId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM wines", Long.class);
		jdbcTemplate.update("INSERT INTO my_wines(wine_id,bottle_price) VALUES(?,5000)", wineId);

		mockMvc.perform(post("/service-records/record")
				.param("businessDate", LocalDate.now().toString())
				.param("tableLabel", "TEST-01")
				.param("budgetStatus", "unknown"))
				.andExpect(status().is3xxRedirection());
		Long tableId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM service_tables", Long.class);

		mockMvc.perform(post("/service-records/{id}/close", tableId))
				.andExpect(status().is3xxRedirection());
		org.junit.jupiter.api.Assertions.assertEquals("CLOSED", jdbcTemplate.queryForObject("SELECT status FROM service_tables WHERE id=?", String.class, tableId));

		mockMvc.perform(post("/service-records/{id}/orders", tableId).param("myWineId", "1"))
				.andExpect(status().is3xxRedirection());
		org.junit.jupiter.api.Assertions.assertEquals(0L, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders WHERE service_table_id=?", Long.class, tableId));
	}

	@Test
	void closedTableSalesRemainIncludedInSalesAnalysis() throws Exception {
		LocalDate businessDate = LocalDate.of(2099, 1, 2);
		jdbcTemplate.update("INSERT INTO business_days(business_date) VALUES(?)", businessDate);
		Long businessDayId = jdbcTemplate.queryForObject("SELECT id FROM business_days WHERE business_date=?", Long.class, businessDate);
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('History Wine','Test Producer','RED','Japan',5000)");
		Long wineId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM wines", Long.class);
		jdbcTemplate.update("INSERT INTO service_tables(business_day_id,table_label,visited_at,status,closed_at) VALUES(?,?,CURRENT_TIMESTAMP,'CLOSED',CURRENT_TIMESTAMP)", businessDayId, "HISTORY-01");
		Long tableId = jdbcTemplate.queryForObject("SELECT id FROM service_tables WHERE business_day_id=? AND table_label=?", Long.class, businessDayId, "HISTORY-01");
		jdbcTemplate.update("INSERT INTO orders(service_table_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status) VALUES(?,?,CURRENT_TIMESTAMP,'FIRST',5000,1,0,5000,'CONFIRMED')", tableId, wineId);

		mockMvc.perform(get("/sales-analysis").param("start", businessDate.toString()).param("end", businessDate.toString()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("5,000")));
	}
}
