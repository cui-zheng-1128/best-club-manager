package com.bestclubmanager.entity;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerTest {

	@Test
	void shouldComparePlayersByIdentifier() {
		Player first = player(1L);
		Player same = player(1L);
		Player different = player(2L);
		Player transientPlayer = new Player("Transient Player", PlayerPosition.GK);

		assertThat(first).isEqualTo(same).hasSameHashCodeAs(same);
		assertThat(first).isNotEqualTo(different);
		assertThat(first).isNotEqualTo(transientPlayer);
		assertThat(transientPlayer).isNotEqualTo(first);
		assertThat(first).isEqualTo(first);
		assertThat(first).isNotEqualTo("not a player");
	}

	private Player player(Long id) {
		Player player = new Player("Test Player", PlayerPosition.GK);
		ReflectionTestUtils.setField(player, "id", id);
		return player;
	}
}
