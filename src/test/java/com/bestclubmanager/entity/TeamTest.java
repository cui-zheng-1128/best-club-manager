package com.bestclubmanager.entity;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeamTest {

	@Test
	void shouldExposeUnmodifiablePlayers() {
		Team team = new Team("Test FC", "TST", BigDecimal.ONE);

		assertThatThrownBy(() -> team.getPlayers().add(new Player("John Doe", PlayerPosition.FW))).isInstanceOf(UnsupportedOperationException.class);
	}

	@Test
	void shouldCompareTeamsByIdentifier() {
		Team first = team(1L);
		Team same = team(1L);
		Team different = team(2L);
		Team transientTeam = new Team("Transient FC", "TRN", BigDecimal.ONE);

		assertThat(first).isEqualTo(same).hasSameHashCodeAs(same);
		assertThat(first).isNotEqualTo(different);
		assertThat(first).isNotEqualTo(transientTeam);
		assertThat(transientTeam).isNotEqualTo(first);
		assertThat(first).isEqualTo(first);
		assertThat(first).isNotEqualTo("not a team");
	}

	private Team team(Long id) {
		Team team = new Team("Test FC", "TST", BigDecimal.ONE);
		ReflectionTestUtils.setField(team, "id", id);
		return team;
	}
}
