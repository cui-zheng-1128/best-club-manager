package com.bestclubmanager.controller;

import com.bestclubmanager.dto.ApiProblem;
import com.bestclubmanager.dto.PageResponse;
import com.bestclubmanager.dto.TeamCreateCommand;
import com.bestclubmanager.dto.TeamResponse;
import com.bestclubmanager.exception.InvalidQueryParameterException;
import com.bestclubmanager.service.TeamService;
import com.bestclubmanager.service.TeamSortField;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * HTTP entry point for team operations.
 */
@RestController
@RequestMapping(value = "/api/v1/teams", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Teams", description = "Football team management")
public class TeamController {

	private final TeamService teamService;

	/**
	 * Creates the controller with the team application service.
	 *
	 * @param teamService the service that handles team use cases
	 */
	public TeamController(TeamService teamService) {
		this.teamService = teamService;
	}

	/**
	 * Lists teams with their players, using server-side pagination and sorting.
	 *
	 * @param page      the zero-based page index
	 * @param size      the page size, capped at 100
	 * @param sort      the sort field: name, acronym or budget
	 * @param direction the sort direction: asc or desc
	 * @return one page of teams
	 */
	@GetMapping
	@Operation(summary = "List teams", description = "Returns a paginated list of teams with their players, sorting is restricted to name, acronym and budget.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "One page of teams"),
			@ApiResponse(responseCode = "400", description = "Invalid pagination or sort parameter", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "405", description = "HTTP method not supported", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "406", description = "The requested response media type is not supported", content = @Content),
			@ApiResponse(responseCode = "500", description = "Unexpected error", content = @Content(schema = @Schema(implementation = ApiProblem.class)))
	})
	public PageResponse<TeamResponse> findTeams(
			@Parameter(description = "Zero-based page index", example = "0")
			@RequestParam(defaultValue = "0")
			@Min(value = 0, message = "page must be greater than or equal to 0") int page,
			@Parameter(description = "Page size, between 1 and 100", example = "20")
			@RequestParam(defaultValue = "20")
			@Min(value = 1, message = "size must be greater than or equal to 1")
			@Max(value = 100, message = "size must be less than or equal to 100") int size,
			@Parameter(description = "Sort field: name, acronym or budget", example = "name", schema = @Schema(allowableValues = {"name", "acronym", "budget"}, defaultValue = "name"))
			@RequestParam(defaultValue = "name") String sort,
			@Parameter(description = "Sort direction: asc or desc", example = "asc", schema = @Schema(allowableValues = {"asc", "desc"}, defaultValue = "asc"))
			@RequestParam(defaultValue = "asc") String direction) {
		TeamSortField sortField = TeamSortField.fromApiName(sort);
		Sort.Direction sortDirection = parseDirection(direction);
		return teamService.findTeams(page, size, sortField, sortDirection);
	}

	/**
	 * Returns a single team with its players.
	 *
	 * @param id the team identifier
	 * @return the requested team
	 */
	@GetMapping("/{id}")
	@Operation(summary = "Get a team", description = "Returns a single team with its players.")
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "The requested team"),
			@ApiResponse(responseCode = "400", description = "Invalid team identifier", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "404", description = "Team not found", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "405", description = "HTTP method not supported", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "406", description = "The requested response media type is not supported", content = @Content),
			@ApiResponse(responseCode = "500", description = "Unexpected error", content = @Content(schema = @Schema(implementation = ApiProblem.class)))
	})
	public TeamResponse getTeam(@Parameter(description = "Team identifier") @PathVariable @Positive(message = "id must be positive") long id) {
		return teamService.getTeam(id);
	}

	/**
	 * Creates a team, optionally with its players.
	 *
	 * @param command the validated creation command
	 * @return the created team with a Location header
	 */
	@PostMapping
	@Operation(summary = "Create a team", description = "Creates a team with an optional list of players, name, acronym and budget fields are mandatory.")
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Team created", content = @Content(schema = @Schema(implementation = TeamResponse.class))),
			@ApiResponse(responseCode = "400", description = "Invalid request body", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "405", description = "HTTP method not supported", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "406", description = "The requested response media type is not supported", content = @Content),
			@ApiResponse(responseCode = "409", description = "Duplicate team acronym or unique constraint conflict", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "415", description = "Unsupported content type", content = @Content(schema = @Schema(implementation = ApiProblem.class))),
			@ApiResponse(responseCode = "500", description = "Unexpected error", content = @Content(schema = @Schema(implementation = ApiProblem.class)))
	})
	public ResponseEntity<TeamResponse> createTeam(@Valid @RequestBody TeamCreateCommand command) {
		TeamResponse createdTeam = teamService.createTeam(command);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.replaceQuery(null)
				.path("/{id}")
				.buildAndExpand(createdTeam.id())
				.toUri();
		return ResponseEntity.created(location)
				.body(createdTeam);
	}

	private Sort.Direction parseDirection(String direction) {
		try {
			return Sort.Direction.fromString(direction);
		} catch (IllegalArgumentException exception) {
			throw new InvalidQueryParameterException("direction", "Unsupported direction '%s'. Allowed values: asc, desc.".formatted(direction));
		}
	}
}
