package com.bestclubmanager.exception;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InvalidQueryParameterExceptionTest {

	@Test
	void shouldExposeTheParameterAndMessage() {
		InvalidQueryParameterException exception = new InvalidQueryParameterException("sort", "Unsupported sort field.");

		assertThat(exception.getParameter()).isEqualTo("sort");
		assertThat(exception).hasMessage("Unsupported sort field.");
	}
}
