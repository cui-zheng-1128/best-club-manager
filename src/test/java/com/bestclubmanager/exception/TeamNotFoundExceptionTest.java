package com.bestclubmanager.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TeamNotFoundExceptionTest {

	@Test
	void shouldExposeTheMissingTeamIdentifier() {
		TeamNotFoundException exception = new TeamNotFoundException(42L);

		assertThat(exception).hasMessage("Team 42 was not found.");
	}
}
