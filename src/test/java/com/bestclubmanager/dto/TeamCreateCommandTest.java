package com.bestclubmanager.dto;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class TeamCreateCommandTest {

	@Test
	void shouldStripTrailingZerosFromBudget() {
		TeamCreateCommand command = new TeamCreateCommand("Trailing FC", "TRL", new BigDecimal("1.230"), null);

		assertThat(command.budget()).isEqualByComparingTo("1.23");
		assertThat(command.budget().scale()).isEqualTo(2);
	}

	@Test
	void shouldReplaceNullPlayersWithEmptyList() {
		TeamCreateCommand command = new TeamCreateCommand("Empty FC", "EMP", BigDecimal.ONE, null);

		assertThat(command.players()).isEmpty();
	}
}
