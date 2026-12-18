package com.vintact.vintact;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class VintactApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void connectsToMysql(
			@org.springframework.beans.factory.annotation.Autowired org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
		org.junit.jupiter.api.Assertions.assertEquals(
				Integer.valueOf(1),
				jdbcTemplate.queryForObject("SELECT 1", Integer.class));
	}
}
