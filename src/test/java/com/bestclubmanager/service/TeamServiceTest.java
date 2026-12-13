package com.bestclubmanager.service;

import com.bestclubmanager.dto.PageResponse;
import com.bestclubmanager.dto.PlayerCreateCommand;
import com.bestclubmanager.dto.PlayerPositionDto;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeamServiceTest {

	@Mock
	private TeamRepository teamRepository;

	@Mock
	private PlayerRepository playerRepository;

	private TeamService teamService;

	@BeforeEach
	void setUp() {
		teamService = new TeamService(teamRepository, playerRepository, new TeamResponseMapper());
	}

	@Test
	void shouldCreateTeamWithPlayers() {
		TeamCreateCommand command = new TeamCreateCommand(
				" OGC Nice ",
				"nic",
				new BigDecimal("120000000.00"),
				List.of(new PlayerCreateCommand(" Lucas Martin ", PlayerPositionDto.GK))
		);
		when(teamRepository.existsByAcronym("NIC")).thenReturn(false);
		when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> {
			Team team = invocation.getArgument(0);
			ReflectionTestUtils.setField(team, "id", 7L);
			ReflectionTestUtils.setField(team.getPlayers().getFirst(), "id", 11L);
			return team;
		});

		TeamResponse response = teamService.createTeam(command);

		assertThat(response.id()).isEqualTo(7L);
		assertThat(response.name()).isEqualTo("OGC Nice");
		assertThat(response.acronym()).isEqualTo("NIC");
		assertThat(response.players()).singleElement().satisfies(player -> {
			assertThat(player.id()).isEqualTo(11L);
			assertThat(player.name()).isEqualTo("Lucas Martin");
			assertThat(player.position()).isEqualTo(PlayerPositionDto.GK);
		});
		verify(teamRepository).existsByAcronym("NIC");
		verify(teamRepository).save(any(Team.class));
	}

	@Test
	void shouldNormalizeBudgetScaleWhenCreatingTeam() {
		TeamCreateCommand command = new TeamCreateCommand(
				"Scale FC",
				"SCL",
				new BigDecimal("1E+3"),
				List.of()
		);
		when(teamRepository.existsByAcronym("SCL")).thenReturn(false);
		when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> {
			Team team = invocation.getArgument(0);
			ReflectionTestUtils.setField(team, "id", 9L);
			return team;
		});

		TeamResponse response = teamService.createTeam(command);

		assertThat(response.budget()).isEqualTo(new BigDecimal("1000.00"));
	}

	@Test
	void shouldCreateTeamWithoutPlayersWhenPlayerListIsNull() {
		TeamCreateCommand command = new TeamCreateCommand(
				"Empty FC",
				"EMP",
				new BigDecimal("1000000.00"),
				null
		);
		when(teamRepository.existsByAcronym("EMP")).thenReturn(false);
		when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> {
			Team team = invocation.getArgument(0);
			ReflectionTestUtils.setField(team, "id", 8L);
			return team;
		});

		TeamResponse response = teamService.createTeam(command);

		assertThat(response.players()).isEmpty();
	}

	@Test
	void shouldAcceptBudgetWithTrailingZeros() {
		TeamCreateCommand command = new TeamCreateCommand(
				"Trailing FC",
				"TRL",
				new BigDecimal("1.230"),
				List.of()
		);
		when(teamRepository.existsByAcronym("TRL")).thenReturn(false);
		when(teamRepository.save(any(Team.class))).thenAnswer(invocation -> {
			Team team = invocation.getArgument(0);
			ReflectionTestUtils.setField(team, "id", 12L);
			return team;
		});

		TeamResponse response = teamService.createTeam(command);

		assertThat(response.budget()).isEqualTo(new BigDecimal("1.23"));
	}

	@Test
	void shouldRejectBudgetWithMoreThanTwoDecimals() {
		TeamCreateCommand command = new TeamCreateCommand(
				"Invalid Budget FC",
				"IBF",
				new BigDecimal("1.005"),
				List.of()
		);

		assertThatThrownBy(() -> teamService.createTeam(command))
				.isInstanceOf(InvalidBudgetException.class)
				.hasMessageContaining("2 decimals");
	}

	@Test
	void shouldRejectPageOffsetAboveIntegerLimit() {
		assertThatThrownBy(() -> teamService.findTeams(Integer.MAX_VALUE, 20, TeamSortField.NAME, Sort.Direction.ASC))
				.isInstanceOf(InvalidQueryParameterException.class)
				.hasMessageContaining("page");
	}

	@Test
	void shouldRejectDuplicateAcronymBeforeSaving() {
		TeamCreateCommand command = new TeamCreateCommand(
				"Duplicate Nice",
				"nic",
				new BigDecimal("1.00"),
				List.of()
		);
		when(teamRepository.existsByAcronym("NIC")).thenReturn(true);

		assertThatThrownBy(() -> teamService.createTeam(command))
				.isInstanceOf(DuplicateTeamAcronymException.class)
				.hasMessageContaining("NIC");

		verify(teamRepository, never()).save(any(Team.class));
	}

	@Test
	void shouldListTeamsWithTheirPlayers() {
		Team nice = team(1L, "OGC Nice", "NIC", "120000000.00");
		Team paris = team(2L, "Paris Saint-Germain", "PSG", "850000000.00");
		Player nicePlayer = player(10L, "Lucas Martin", PlayerPosition.GK, nice);
		Player parisPlayer = player(11L, "Theo Laurent", PlayerPosition.GK, paris);
		Page<Team> page = new PageImpl<>(List.of(paris, nice), PageRequest.of(0, 2), 2);
		when(teamRepository.findAll(any(Pageable.class))).thenReturn(page);
		when(playerRepository.findByTeamIdIn(anyList(), any(Sort.class))).thenReturn(List.of(nicePlayer, parisPlayer));

		PageResponse<TeamResponse> response = teamService.findTeams(0, 2, TeamSortField.BUDGET, Sort.Direction.DESC);

		assertThat(response.content()).hasSize(2);
		assertThat(response.content().get(0).acronym()).isEqualTo("PSG");
		assertThat(response.content().get(0).players()).hasSize(1);
		assertThat(response.content().get(1).acronym()).isEqualTo("NIC");
		assertThat(response.content().get(1).players()).hasSize(1);
		assertThat(response.totalElements()).isEqualTo(2);
		verify(playerRepository).findByTeamIdIn(anyList(), any(Sort.class));
	}

	@Test
	void shouldApplyStableSortWithIdentifierTieBreaker() {
		Page<Team> page = new PageImpl<>(List.of(), PageRequest.of(0, 20), 0);
		when(teamRepository.findAll(any(Pageable.class))).thenReturn(page);

		teamService.findTeams(0, 20, TeamSortField.NAME, Sort.Direction.DESC);

		ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
		verify(teamRepository).findAll(pageableCaptor.capture());
		assertThat(pageableCaptor.getValue().getSort()).containsExactly(
				new Sort.Order(Sort.Direction.DESC, "name"),
				new Sort.Order(Sort.Direction.ASC, "id")
		);
		assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
		assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
	}

	@Test
	void shouldSkipPlayerQueryWhenPageIsEmpty() {
		Page<Team> page = new PageImpl<>(List.of(), PageRequest.of(4, 20), 12);
		when(teamRepository.findAll(any(Pageable.class))).thenReturn(page);

		PageResponse<TeamResponse> response = teamService.findTeams(4, 20, TeamSortField.NAME, Sort.Direction.ASC);

		assertThat(response.content()).isEmpty();
		assertThat(response.first()).isFalse();
		verify(playerRepository, never()).findByTeamIdIn(anyList(), any(Sort.class));
	}

	@Test
	void shouldReturnTeamWithPlayers() {
		Team team = team(1L, "OGC Nice", "NIC", "120000000.00");
		Player player = player(10L, "Lucas Martin", PlayerPosition.GK, team);
		when(teamRepository.findById(1L)).thenReturn(Optional.of(team));
		when(playerRepository.findByTeamId(eq(1L), any(Sort.class))).thenReturn(List.of(player));

		TeamResponse response = teamService.getTeam(1L);

		assertThat(response.acronym()).isEqualTo("NIC");
		assertThat(response.players()).hasSize(1);
	}

	@Test
	void shouldRejectUnknownTeam() {
		when(teamRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> teamService.getTeam(99L))
				.isInstanceOf(TeamNotFoundException.class)
				.hasMessageContaining("99");
	}

	private Team team(Long id, String name, String acronym, String budget) {
		Team team = new Team(name, acronym, new BigDecimal(budget));
		ReflectionTestUtils.setField(team, "id", id);
		return team;
	}

	private Player player(Long id, String name, PlayerPosition position, Team team) {
		Player player = new Player(name, position);
		ReflectionTestUtils.setField(player, "id", id);
		ReflectionTestUtils.setField(player, "team", team);
		return player;
	}
}
