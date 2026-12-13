package com.bestclubmanager.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.jdbc.SqlGroup;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@SqlGroup({
		@Sql(statements = "delete from team where acronym = 'CMT'", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD),
		@Sql(statements = "delete from team where acronym = 'CMT'", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
})
class TeamCreationCommitIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldCommitTeamAndPlayersBeforeReadingThemBack() throws Exception {
		MvcResult createResult = mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Commit Integration FC",
								  "acronym": "CMT",
								  "budget": 1000.00,
								  "players": [
								    {"name": "John Doe", "position": "FW"}
								  ]
								}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		Number id = JsonPath.read(createResult.getResponse()
				.getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/teams/{id}", id.longValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.acronym").value("CMT"))
				.andExpect(jsonPath("$.players.length()").value(1));
	}
}
