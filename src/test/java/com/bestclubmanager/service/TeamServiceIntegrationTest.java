package com.bestclubmanager.service;

import com.bestclubmanager.dto.PageResponse;
import com.bestclubmanager.dto.TeamResponse;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class TeamServiceIntegrationTest {

	@Autowired
	private TeamService teamService;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	@Test
	void shouldLoadOnePageWithThreeStatements() {
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		assertThat(statistics.isStatisticsEnabled()).isTrue();
		statistics.clear();

		PageResponse<TeamResponse> response = teamService.findTeams(0, 5, TeamSortField.NAME, Sort.Direction.ASC);

		assertThat(response.content()).hasSize(5);
		assertThat(statistics.getPrepareStatementCount()).isEqualTo(3);
	}
}
