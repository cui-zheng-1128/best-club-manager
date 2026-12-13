package com.bestclubmanager.service;

import com.bestclubmanager.dto.PageResponse;
import com.bestclubmanager.dto.PlayerCreateCommand;
import com.bestclubmanager.dto.TeamCreateCommand;
import com.bestclubmanager.dto.TeamResponse;
import com.bestclubmanager.entity.Player;
import com.bestclubmanager.entity.PlayerPosition;
import com.bestclubmanager.entity.Team;
import com.bestclubmanager.exception.DuplicateTeamAcronymException;
import com.bestclubmanager.exception.InvalidBudgetException;
import com.bestclubmanager.exception.InvalidQueryParameterException;
import com.bestclubmanager.exception.TeamNotFoundException;
import com.bestclubmanager.repository.PlayerRepository;
import com.bestclubmanager.repository.TeamRepository;
import com.bestclubmanager.service.mapper.TeamResponseMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

/**
 * Application service that owns team use cases and transaction boundaries.
 */
@Service
@Transactional(readOnly = true)
public class TeamService {

	private static final Logger log = LoggerFactory.getLogger(TeamService.class);
	private static final Sort PLAYER_SORT = Sort.by("name").and(Sort.by("id"));

	private final TeamRepository teamRepository;
	private final PlayerRepository playerRepository;
	private final TeamResponseMapper responseMapper;

	/**
	 * Creates the service with its persistence gateways and response mapper.
	 *
	 * @param teamRepository   the team repository
	 * @param playerRepository the player repository
	 * @param responseMapper   the response mapper
	 */
	public TeamService(TeamRepository teamRepository, PlayerRepository playerRepository, TeamResponseMapper responseMapper) {
		this.teamRepository = teamRepository;
		this.playerRepository = playerRepository;
		this.responseMapper = responseMapper;
	}

	/**
	 * Returns one page of teams with their players.
	 *
	 * <p>
	 * The players are loaded with one secondary query for the whole page, which keeps the query count constant and avoids N+1 selects and in-memory pagination from a collection fetch join.
	 * </p>
	 *
	 * @param page      the zero-based page index
	 * @param size      the page size
	 * @param sortField the requested sort field
	 * @param direction the requested sort direction
	 * @return a stable pagination envelope
	 * @throws InvalidQueryParameterException when the page offset exceeds the JPA limit
	 */
	public PageResponse<TeamResponse> findTeams(int page, int size, TeamSortField sortField, Sort.Direction direction) {
		long offset = (long) page * size;
		if (offset > Integer.MAX_VALUE) {
			throw new InvalidQueryParameterException("page", "page is too large for the requested size.");
		}

		log.debug("Loading teams page={} size={} sort={} direction={}", page, size, sortField.property(), direction);
		Sort sort = Sort.by(direction, sortField.property()).and(Sort.by(Sort.Direction.ASC, "id"));
		Page<Team> teamPage = teamRepository.findAll(PageRequest.of(page, size, sort));

		List<Long> teamIds = teamPage.getContent()
				.stream()
				.map(Team::getId)
				.toList();
		Map<Long, List<Player>> playersByTeam = teamIds.isEmpty()
				? Map.of()
				: playerRepository.findByTeamIdIn(teamIds, PLAYER_SORT)
						.stream()
						.collect(Collectors.groupingBy(player -> player.getTeam().getId(), LinkedHashMap::new, Collectors.toList()));
		List<TeamResponse> content = teamPage.getContent()
				.stream()
				.map(team -> responseMapper.toResponse(team, playersByTeam.getOrDefault(team.getId(), List.of())))
				.toList();

		return new PageResponse<>(content, teamPage.getNumber(), teamPage.getSize(), teamPage.getTotalElements(), teamPage.getTotalPages(), teamPage.isFirst(), teamPage.isLast(), describeSort(sort));
	}

	/**
	 * Returns a single team with its players.
	 *
	 * @param teamId the team identifier
	 * @return the team representation
	 * @throws TeamNotFoundException when no team has the given identifier
	 */
	public TeamResponse getTeam(long teamId) {
		log.debug("Loading team id={}", teamId);
		Team team = teamRepository.findById(teamId).orElseThrow(() -> new TeamNotFoundException(teamId));
		List<Player> players = playerRepository.findByTeamId(teamId, PLAYER_SORT);
		return responseMapper.toResponse(team, players);
	}

	/**
	 * Creates a team with optional players.
	 *
	 * @param command the validated creation command
	 * @return the created team
	 * @throws DuplicateTeamAcronymException when the acronym is already used by another team
	 * @throws InvalidBudgetException when the budget cannot be represented with two decimals
	 */
	@Transactional
	public TeamResponse createTeam(TeamCreateCommand command) {
		String acronym = command.acronym().trim().toUpperCase(Locale.ROOT);

		if (teamRepository.existsByAcronym(acronym)) {
			throw new DuplicateTeamAcronymException(acronym);
		}

		Team team = new Team(command.name().trim(), acronym, normalizeBudget(command.budget()));
		for (PlayerCreateCommand playerCommand : command.players()) {
			team.addPlayer(new Player(playerCommand.name().trim(), PlayerPosition.valueOf(playerCommand.position().name())));
		}

		Team savedTeam = teamRepository.save(team);
		log.info("Created team id={} acronym={} players={}", savedTeam.getId(), savedTeam.getAcronym(), savedTeam.getPlayers().size());
		return responseMapper.toResponse(savedTeam, savedTeam.getPlayers());
	}

	private static BigDecimal normalizeBudget(BigDecimal budget) {
		try {
			return budget.setScale(2, RoundingMode.UNNECESSARY);
		} catch (ArithmeticException exception) {
			throw new InvalidBudgetException("budget must have at most 2 decimals.");
		}
	}

	private List<String> describeSort(Sort sort) {
		return StreamSupport.stream(sort.spliterator(), false)
				.map(order -> order.getProperty() + "," + order.getDirection().name().toLowerCase(Locale.ROOT))
				.toList();
	}
}
