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
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Import(TestSecurityConfig.class)
class VintactApplicationTests {

	@Autowired WebApplicationContext webApplicationContext;
	@Autowired JdbcTemplate jdbcTemplate;
	MockMvc mockMvc;

	@BeforeEach
	void setUpMockMvc() {
		mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).apply(springSecurity()).build();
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
	@WithMockUser(roles = "OWNER")
	void unifiedRecommendationPageKeepsSearchStateInTheUrl() throws Exception {
		mockMvc.perform(get("/recommendations")
				.param("keyword", "URL Wine")
				.param("type", "RED")
				.param("budget", "5000"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("unified-search")))
				.andExpect(content().string(containsString("URL Wine")))
				.andExpect(content().string(containsString("wine-type")));
	}

	@Test
	@WithMockUser(roles = "OWNER")
	void recommendationApiFiltersByWineNameAndProducer() throws Exception {
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('API Search Wine','Unique API Producer','RED','Japan',5000)");
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('API Other Wine','Other Producer','WHITE','Japan',4000)");

		mockMvc.perform(get("/api/recommendations").param("keyword", "Unique API Producer"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("API Search Wine")))
				.andExpect(content().string(org.hamcrest.Matchers.not(containsString("API Other Wine"))));
	}

	@Test
	@WithMockUser(roles = "OWNER")
	void customerSearchApiFindsCustomersByNameOrManagementCode() throws Exception {
		jdbcTemplate.update("INSERT INTO customers(management_name,management_code) VALUES('Customer Search Test','CST-001')");

		mockMvc.perform(get("/api/recommendations/customers").param("keyword", "CST-001"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Customer Search Test")))
				.andExpect(content().string(containsString("CST-001")));
	}

	@Test
	@WithMockUser(roles = "OWNER")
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
		jdbcTemplate.update("INSERT INTO orders(service_table_id,wine_id,ordered_at,order_timing,bottle_price,quantity,discount_amount,final_amount,status) VALUES(?,?,CURRENT_TIMESTAMP,'FIRST',6000,1,1000,5000,'CONFIRMED')", tableId, wineId);

		mockMvc.perform(get("/sales-analysis").param("start", businessDate.toString()).param("end", businessDate.toString()))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("5,000")));
	}

	@Test
	@WithMockUser(roles = "OWNER")
	void orderDiscountIsStoredInFinalAmount() throws Exception {
		LocalDate businessDate = LocalDate.of(2099, 1, 4);
		jdbcTemplate.update("INSERT INTO business_days(business_date) VALUES(?)", businessDate);
		Long businessDayId = jdbcTemplate.queryForObject("SELECT id FROM business_days WHERE business_date=?", Long.class, businessDate);
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('Discount Wine','Test Producer','RED','Japan',6000)");
		Long wineId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM wines", Long.class);
		jdbcTemplate.update("INSERT INTO my_wines(wine_id,bottle_price) VALUES(?,6000)", wineId);
		Long myWineId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM my_wines", Long.class);
		jdbcTemplate.update("INSERT INTO service_tables(business_day_id,table_label,visited_at,status) VALUES(?,?,CURRENT_TIMESTAMP,'ACTIVE')", businessDayId, "DISCOUNT-01");
		Long tableId = jdbcTemplate.queryForObject("SELECT id FROM service_tables WHERE business_day_id=? AND table_label=?", Long.class, businessDayId, "DISCOUNT-01");

		mockMvc.perform(post("/service-records/{id}/orders", tableId)
				.param("myWineId", myWineId.toString())
				.param("discountAmount", "1250"))
				.andExpect(status().is3xxRedirection());

		var order = jdbcTemplate.queryForMap("SELECT bottle_price,discount_amount,final_amount FROM orders WHERE service_table_id=?", tableId);
		assertEquals(6000L, ((Number) order.get("bottle_price")).longValue());
		assertEquals(1250L, ((Number) order.get("discount_amount")).longValue());
		assertEquals(4750L, ((Number) order.get("final_amount")).longValue());
	}

	@Test
	@WithMockUser(roles = "OWNER")
	void serviceRecordRollsBackWhenOrderDataCannotBeStored() throws Exception {
		LocalDate businessDate = LocalDate.of(2099, 1, 5);
		jdbcTemplate.update("INSERT INTO wines(name,producer,wine_type,country,reference_price) VALUES('Rollback Wine','Test Producer','RED','Japan',5000)");
		Long wineId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM wines", Long.class);

		assertThrows(Exception.class, () -> mockMvc.perform(post("/service-records/record")
				.param("businessDate", businessDate.toString())
				.param("tableLabel", "ROLLBACK-01")
				.param("budgetStatus", "unknown")
				.param("proposalWineId", wineId.toString())
				.param("proposalPrice", "10000000000000")
				.param("proposalStatus", "DECLINED")
				.param("proposalQuantity", "1")));

		assertEquals(0L, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM service_tables st JOIN business_days bd ON bd.id=st.business_day_id WHERE bd.business_date=? AND st.table_label=?",
				Long.class, businessDate, "ROLLBACK-01"));
	}

	@Test
	@WithMockUser(roles = "OWNER")
	void invalidWineIsRejectedBeforeServiceRecordIsSaved() throws Exception {
		LocalDate businessDate = LocalDate.of(2099, 1, 3);

		mockMvc.perform(post("/service-records/record")
				.param("businessDate", businessDate.toString())
				.param("tableLabel", "INVALID-01")
				.param("budgetStatus", "unknown")
				.param("directWineId", "999999")
				.param("directActualPrice", "5000")
				.param("directQuantity", "1"))
				.andExpect(status().is3xxRedirection());

		org.junit.jupiter.api.Assertions.assertEquals(0L,
				jdbcTemplate.queryForObject("SELECT COUNT(*) FROM service_tables WHERE table_label=?", Long.class, "INVALID-01"));
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void staffCannotManageUsers() throws Exception {
		mockMvc.perform(post("/users").param("username", "blocked").param("password", "long-password-123").param("role", "STAFF"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(roles = "STAFF")
	void staffCannotCloseTable() throws Exception {
		mockMvc.perform(post("/service-records/{id}/close", 999999L))
				.andExpect(status().isForbidden());
	}
}
