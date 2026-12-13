package com.bestclubmanager.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TeamControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void shouldListTeamsWithDefaultPagination() throws Exception {
		mockMvc.perform(get("/api/v1/teams"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(20))
				.andExpect(jsonPath("$.totalElements").value(12))
				.andExpect(jsonPath("$.content.length()").value(12))
				.andExpect(jsonPath("$.sort[0]").value("name,asc"))
				.andExpect(jsonPath("$.sort[1]").value("id,asc"));
	}

	@Test
	void shouldSortTeamsByBudgetDescending() throws Exception {
		mockMvc.perform(get("/api/v1/teams")
						.param("page", "0")
						.param("size", "3")
						.param("sort", "budget")
						.param("direction", "desc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].acronym").value("PSG"))
				.andExpect(jsonPath("$.content[1].acronym").value("MON"))
				.andExpect(jsonPath("$.content[2].acronym").value("LYO"))
				.andExpect(jsonPath("$.sort[0]").value("budget,desc"))
				.andExpect(jsonPath("$.sort[1]").value("id,asc"));
	}

	@Test
	void shouldSortTeamsByAcronymAscending() throws Exception {
		mockMvc.perform(get("/api/v1/teams")
						.param("size", "2")
						.param("sort", "acronym")
						.param("direction", "asc"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content[0].acronym").value("BRE"))
				.andExpect(jsonPath("$.content[1].acronym").value("LEN"));
	}

	@Test
	void shouldReturnTeamWithItsPlayers() throws Exception {
		mockMvc.perform(get("/api/v1/teams/1"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.acronym").value("NIC"))
				.andExpect(jsonPath("$.players.length()").value(4))
				.andExpect(jsonPath("$.players[0].position").exists());
	}

	@Test
	void shouldCreateTeamWithPlayersAndReadItBack() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Integration FC",
								  "acronym": "TST",
								  "budget": 50000000.00,
								  "players": [
								    {"name": "John Doe", "position": "FW"},
								    {"name": "Jane Doe", "position": "GK"}
								  ]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/teams/")))
				.andExpect(jsonPath("$.acronym").value("TST"))
				.andExpect(jsonPath("$.players.length()").value(2))
				.andReturn();

		Number id = JsonPath.read(result.getResponse()
				.getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/teams/{id}", id.longValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Integration FC"))
				.andExpect(jsonPath("$.players.length()").value(2));
	}

	@Test
	void shouldReturnCreatedPlayersInStableNameOrder() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Order Integration FC",
								  "acronym": "ORD",
								  "budget": 1000.00,
								  "players": [
								    {"name": "Zoe Last", "position": "FW"},
								    {"name": "Adam First", "position": "GK"}
								  ]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.players[0].name").value("Adam First"))
				.andExpect(jsonPath("$.players[1].name").value("Zoe Last"))
				.andReturn();

		Number id = JsonPath.read(result.getResponse()
				.getContentAsString(), "$.id");

		mockMvc.perform(get("/api/v1/teams/{id}", id.longValue()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.players[0].name").value("Adam First"))
				.andExpect(jsonPath("$.players[1].name").value("Zoe Last"));
	}

	@Test
	void shouldNormalizeBudgetScaleInCreateResponse() throws Exception {
		MvcResult result = mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Scale Integration FC",
								  "acronym": "SCL",
								  "budget": 1e3
								}
								"""))
				.andExpect(status().isCreated())
				.andReturn();

		assertThat(result.getResponse()
				.getContentAsString()).contains("\"budget\":1000.00");
	}

	@Test
	void shouldAcceptBudgetWithTrailingZeros() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Trailing Budget FC",
								  "acronym": "TZB",
								  "budget": 1.230
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.budget").value(1.23));
	}

	@Test
	void shouldRejectBudgetWithMoreThanTwoDecimals() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Too Precise FC",
								  "acronym": "TPF",
								  "budget": 1.005
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("budget"));
	}

	@Test
	void shouldRejectBudgetAboveMaximum() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Budget Above Maximum FC",
								  "acronym": "BGM",
								  "budget": 10000000000000.00
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("budget"));
	}

	@Test
	void shouldRejectExtremeBudgetExponent() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Extreme Budget FC",
								  "acronym": "EXP",
								  "budget": 1e2147483647
								}
								"""))
				.andExpect(status().isBadRequest());
	}

	@Test
	void shouldAcceptFiftyPlayers() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content(teamWithPlayers("Fifty Players FC", "FIF", 50)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.players.length()").value(50));
	}

	@Test
	void shouldRejectTooManyPlayers() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content(teamWithPlayers("Too Many Players FC", "TMP", 51)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("players"));
	}

	@Test
	void shouldNotPropagateQueryStringInLocation() throws Exception {
		mockMvc.perform(post("/api/v1/teams").param("source", "test")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Location Query FC",
								  "acronym": "LQY",
								  "budget": 1.00
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/v1/teams/")))
				.andExpect(header().string("Location", not(containsString("source=test"))));
	}

	@Test
	void shouldCreateTeamWithoutPlayers() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Empty Integration FC",
								  "acronym": "EMP",
								  "budget": 1000000.00
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.acronym").value("EMP"))
				.andExpect(jsonPath("$.players").isEmpty());
	}

	@Test
	void shouldRejectDuplicateAcronym() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Duplicate Nice",
								  "acronym": "NIC",
								  "budget": 1.00
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail", containsString("NIC")));
	}

	@Test
	void shouldRejectUnsupportedSortField() throws Exception {
		mockMvc.perform(get("/api/v1/teams").param("sort", "coach"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.parameter").value("sort"))
				.andExpect(jsonPath("$.detail", containsString("Unsupported sort field")));
	}

	@Test
	void shouldRejectUnsupportedDirection() throws Exception {
		mockMvc.perform(get("/api/v1/teams").param("direction", "sideways"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.parameter").value("direction"))
				.andExpect(jsonPath("$.detail", containsString("Unsupported direction")));
	}

	@Test
	void shouldRejectNegativePageIndex() throws Exception {
		mockMvc.perform(get("/api/v1/teams").param("page", "-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request parameter validation failed."))
				.andExpect(jsonPath("$.errors[0].field").value("page"));
	}

	@Test
	void shouldRejectPageOffsetAboveIntegerLimit() throws Exception {
		mockMvc.perform(get("/api/v1/teams").param("page", "107374183"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.parameter").value("page"));
	}

	@Test
	void shouldRejectSizeAboveMaximum() throws Exception {
		mockMvc.perform(get("/api/v1/teams").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request parameter validation failed."))
				.andExpect(jsonPath("$.errors[0].field").value("size"));
	}

	@Test
	void shouldRejectNonPositiveTeamId() throws Exception {
		mockMvc.perform(get("/api/v1/teams/-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Request parameter validation failed."))
				.andExpect(jsonPath("$.errors[0].field").value("id"));
	}

	@Test
	void shouldRejectInvalidCreationPayload() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": " ",
								  "acronym": "TOOLONG",
								  "budget": -1
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[*].field", hasItems("name", "acronym", "budget")))
				.andExpect(jsonPath("$.errors[*].message", hasItems(
						"name must not be blank",
						"acronym must contain exactly 3 letters",
						"budget must be greater than or equal to 0.00")));
	}

	@Test
	void shouldRejectInvalidPlayerPosition() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Invalid Position FC",
								  "acronym": "IPF",
								  "budget": 1000.00,
								  "players": [
								    {"name": "John Doe", "position": "ST"}
								  ]
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Malformed JSON request or unsupported field value."))
				.andExpect(jsonPath("$.errors[0].field").value("players[0].position"));
	}

	@Test
	void shouldExposeInvalidEnumFieldPathAtSecondIndex() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Invalid Enum Index FC",
								  "acronym": "IEI",
								  "budget": 1.00,
								  "players": [
								    {"name": "Valid Player", "position": "GK"},
								    {"name": "Invalid Player", "position": "ST"}
								  ]
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("players[1].position"));
	}

	@Test
	void shouldRejectNullPlayerEntry() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Null Player FC",
								  "acronym": "NUL",
								  "budget": 1000.00,
								  "players": [null]
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors[0].field").value("players[0]"));
	}

	@Test
	void shouldRejectMalformedJson() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Malformed JSON request or unsupported field value."));
	}

	@Test
	void shouldReturnNotFoundForUnknownTeam() throws Exception {
		mockMvc.perform(get("/api/v1/teams/999999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail", containsString("999999")));
	}

	@Test
	void shouldRejectUnsupportedMethod() throws Exception {
		mockMvc.perform(put("/api/v1/teams/1"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(header().string("Allow", containsString("GET")))
				.andExpect(jsonPath("$.detail").value("HTTP method not supported."));
	}

	@Test
	void shouldRejectUnsupportedContentType() throws Exception {
		mockMvc.perform(post("/api/v1/teams")
						.contentType(MediaType.TEXT_PLAIN)
						.content("not json"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.detail").value("Content type not supported."));
	}

	@Test
	void shouldRejectNotAcceptableResponseType() throws Exception {
		mockMvc.perform(get("/api/v1/teams").accept(MediaType.APPLICATION_XML))
				.andExpect(status().isNotAcceptable());
	}

	@Test
	void shouldExposeOpenApiDocument() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/v1/teams']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams/{id}']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].post.responses['201']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].post.responses['400']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].post.responses['409']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].post.responses['415']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].get.responses['400']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams/{id}'].get.responses['404']").exists())
				.andExpect(jsonPath("$.components.schemas.ApiProblem").exists())
				.andExpect(jsonPath("$.components.schemas.ApiProblem.properties.errors").exists())
				.andExpect(jsonPath("$.components.schemas.TeamCreateCommand.properties.budget.maximum").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].get.responses['200'].content['application/json']").exists())
				.andExpect(jsonPath("$.paths['/api/v1/teams'].get.parameters[?(@.name == 'sort')].schema.enum").exists());
	}

	private static String teamWithPlayers(String name, String acronym, int playerCount) {
		String players = IntStream.range(0, playerCount)
				.mapToObj(index -> "{\"name\":\"Player %d\",\"position\":\"GK\"}".formatted(index))
				.collect(Collectors.joining(","));
		return """
				{
				  "name": "%s",
				  "acronym": "%s",
				  "budget": 1.00,
				  "players": [%s]
				}
				""".formatted(name, acronym, players);
	}
}
