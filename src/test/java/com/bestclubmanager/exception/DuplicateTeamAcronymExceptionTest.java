package com.bestclubmanager.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DuplicateTeamAcronymExceptionTest {

	@Test
	void shouldExposeTheConflictingAcronym() {
		DuplicateTeamAcronymException exception = new DuplicateTeamAcronymException("NIC");

		assertThat(exception).hasMessage("A team with acronym 'NIC' already exists.");
	}
}
