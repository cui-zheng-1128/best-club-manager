package com.bestclubmanager.repository;

import com.bestclubmanager.entity.Player;
import com.bestclubmanager.entity.Team;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class PlayerRepositoryTest {

	@Autowired
	private TeamRepository teamRepository;

	@Autowired
	private PlayerRepository playerRepository;

	@Test
	void shouldReturnPlayersOfOneTeamInNameOrder() {
		Long teamId = teamId("NIC");

		List<Player> players = playerRepository.findByTeamId(teamId, Sort.by("name"));

		assertThat(players).extracting(Player::getName).containsExactly(
				"Enzo Petit",
				"Hugo Bernard",
				"Lucas Martin",
				"Nathan Moreau"
		);
	}

	@Test
	void shouldReturnPlayersOfSeveralTeamsInNameOrder() {
		List<Long> teamIds = List.of(teamId("NIC"), teamId("PSG"));

		List<Player> players = playerRepository.findByTeamIdIn(teamIds, Sort.by("name"));

		assertThat(players).extracting(Player::getName).containsExactly(
				"Antoine Girard",
				"Enzo Petit",
				"Hugo Bernard",
				"Ibrahim Traore",
				"Lucas Martin",
				"Malik Diallo",
				"Nathan Moreau",
				"Theo Laurent"
		);
	}

	@Test
	void shouldReturnNoPlayerForUnknownTeam() {
		List<Player> players = playerRepository.findByTeamId(999L, Sort.by("name"));

		assertThat(players).isEmpty();
	}

	private Long teamId(String acronym) {
		return teamRepository.findAll()
				.stream()
				.filter(team -> team.getAcronym().equals(acronym))
				.map(Team::getId)
				.findFirst()
				.orElseThrow();
	}
}
