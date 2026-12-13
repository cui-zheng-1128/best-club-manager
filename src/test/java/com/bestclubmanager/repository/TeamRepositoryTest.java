package com.bestclubmanager.repository;

import com.bestclubmanager.entity.Player;
import com.bestclubmanager.entity.PlayerPosition;
import com.bestclubmanager.entity.Team;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class TeamRepositoryTest {

	@Autowired
	private TeamRepository teamRepository;

	@Autowired
	private EntityManager entityManager;

	@Test
	void shouldSortByBudgetDescendingWithStableIdentifierTieBreaker() {
		Sort sort = Sort.by(Sort.Direction.DESC, "budget").and(Sort.by(Sort.Direction.ASC, "id"));

		Page<Team> page = teamRepository.findAll(PageRequest.of(0, 3, sort));

		assertThat(page.getContent()).extracting(Team::getAcronym).containsExactly("PSG", "MON", "LYO");
	}

	@Test
	void shouldSortByNameAscending() {
		Page<Team> page = teamRepository.findAll(PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "name")));

		assertThat(page.getContent()).extracting(Team::getName).containsExactly("AS Monaco", "FC Metz");
	}

	@Test
	void shouldSortByAcronymAscending() {
		Page<Team> page = teamRepository.findAll(PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "acronym")));

		assertThat(page.getContent()).extracting(Team::getAcronym).containsExactly("BRE", "LEN");
	}

	@Test
	void shouldEnforceUniqueAcronym() {
		Team duplicate = new Team("Duplicate FC", "PSG", new BigDecimal("1.00"));

		assertThatThrownBy(() -> teamRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldEnforceNonNegativeBudget() {
		Team invalid = new Team("Invalid FC", "INV", new BigDecimal("-1.00"));

		assertThatThrownBy(() -> teamRepository.saveAndFlush(invalid))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldPersistPlayersWithTheirTeam() {
		Team team = new Team("Test FC", "TST", new BigDecimal("50000000.00"));
		team.addPlayer(new Player("John Doe", PlayerPosition.FW));
		team.addPlayer(new Player("Jane Doe", PlayerPosition.GK));

		Team saved = teamRepository.saveAndFlush(team);
		entityManager.clear();

		Team reloaded = teamRepository.findById(saved.getId()).orElseThrow();
		assertThat(reloaded.getPlayers()).hasSize(2);
	}
}
