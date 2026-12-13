package com.bestclubmanager.controller;

import com.bestclubmanager.exception.DuplicateTeamAcronymException;
import com.bestclubmanager.exception.InvalidBudgetException;
import com.bestclubmanager.exception.InvalidQueryParameterException;
import com.bestclubmanager.exception.TeamNotFoundException;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class BestClubManagerExceptionHandlerTest {

	private BestClubManagerExceptionHandler handler;

	@BeforeEach
	void setUp() {
		handler = new BestClubManagerExceptionHandler();
	}

	@Test
	void shouldHandleInvalidRequestBody() throws Exception {
		BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "request");
		bindingResult.addError(new FieldError("request", "name", "name must not be blank"));
		MethodParameter parameter = new MethodParameter(Probe.class.getDeclaredMethod("probe", String.class), 0);

		ProblemDetail problem = handler.handleMethodArgumentNotValid(
				new MethodArgumentNotValidException(parameter, bindingResult),
				request()
		);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getDetail()).isEqualTo("Request validation failed.");
		assertThat(problem.getProperties()).containsKey("errors");
	}

	@Test
	void shouldHandleConstraintViolation() {
		ProblemDetail problem = handler.handleConstraintViolation(new ConstraintViolationException(Set.of()), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getProperties()).containsKey("errors");
	}

	@Test
	void shouldHandleUnreadableMessage() {
		HttpMessageNotReadableException exception = new HttpMessageNotReadableException("bad", null, new MockHttpInputMessage(new byte[0]));

		ProblemDetail problem = handler.handleUnreadableMessage(exception, request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getDetail()).isEqualTo("Malformed JSON request or unsupported field value.");
	}

	@Test
	void shouldExposeInvalidFieldPath() {
		InvalidFormatException cause = new InvalidFormatException(null, "invalid value", "ST", String.class);
		cause.prependPath(new JacksonException.Reference(null, "position"));
		HttpMessageNotReadableException exception = new HttpMessageNotReadableException("bad", cause, new MockHttpInputMessage(new byte[0]));

		ProblemDetail problem = handler.handleUnreadableMessage(exception, request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getProperties()).containsKey("errors");
		assertThat(problem.getProperties().get("errors").toString()).contains("position");
	}

	@Test
	void shouldHandleTypeMismatch() {
		MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
				"abc",
				Integer.class,
				"size",
				null,
				new NumberFormatException("abc")
		);

		ProblemDetail problem = handler.handleTypeMismatch(exception, request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getDetail()).isEqualTo("Invalid value for parameter 'size'.");
	}

	@Test
	void shouldHandleInvalidQueryParameter() {
		ProblemDetail problem = handler.handleInvalidQueryParameter(
				new InvalidQueryParameterException("sort", "Unsupported sort field."),
				request()
		);

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getProperties()).containsEntry("parameter", "sort");
	}

	@Test
	void shouldHandleDuplicateAcronym() {
		ProblemDetail problem = handler.handleDuplicateAcronym(new DuplicateTeamAcronymException("NIC"), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
		assertThat(problem.getDetail()).contains("NIC");
	}

	@Test
	void shouldHandleUnknownTeam() {
		ProblemDetail problem = handler.handleTeamNotFound(new TeamNotFoundException(42L), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
		assertThat(problem.getDetail()).contains("42");
	}

	@Test
	void shouldHandleDataIntegrityViolationAsBadRequest() {
		ProblemDetail problem = handler.handleDataIntegrityViolation(new DataIntegrityViolationException("constraint"), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getDetail()).isEqualTo("The request violates a database constraint.");
	}

	@Test
	void shouldHandleUniqueConstraintViolationAsConflict() {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("unique", new SQLException("duplicate", "23505"));

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception, request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
		assertThat(problem.getDetail()).isEqualTo("The request conflicts with an existing resource.");
	}

	@Test
	void shouldHandleCheckConstraintViolationAsBadRequest() {
		DataIntegrityViolationException exception = new DataIntegrityViolationException("check", new SQLException("check", "23513"));

		ProblemDetail problem = handler.handleDataIntegrityViolation(exception, request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
	}

	@Test
	void shouldHandleInvalidBudget() {
		ProblemDetail problem = handler.handleInvalidBudget(new InvalidBudgetException("budget must have at most 2 decimals."), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST.value());
		assertThat(problem.getDetail()).isEqualTo("budget must have at most 2 decimals.");
	}

	@Test
	void shouldHandleUnknownResource() {
		ProblemDetail problem = handler.handleNoResourceFound(request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.NOT_FOUND.value());
		assertThat(problem.getDetail()).isEqualTo("Resource not found.");
	}

	@Test
	void shouldHandleUnsupportedMethod() {
		HttpRequestMethodNotSupportedException exception = new HttpRequestMethodNotSupportedException("PATCH", List.of("GET", "POST"));

		ResponseEntity<ProblemDetail> response = handler.handleMethodNotSupported(exception, request());

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.METHOD_NOT_ALLOWED);
		assertThat(response.getBody()).isNotNull();
		assertThat(response.getBody().getDetail()).isEqualTo("HTTP method not supported.");
		assertThat(response.getHeaders().getAllow()).contains(HttpMethod.GET);
	}

	@Test
	void shouldHandleUnsupportedContentType() {
		ProblemDetail problem = handler.handleMediaTypeNotSupported(request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.UNSUPPORTED_MEDIA_TYPE.value());
		assertThat(problem.getDetail()).isEqualTo("Content type not supported.");
	}

	@Test
	void shouldHandleNotAcceptableResponseType() {
		ResponseEntity<Void> response = handler.handleMediaTypeNotAcceptable();

		assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_ACCEPTABLE);
	}

	@Test
	void shouldHandleUnexpectedError() {
		ProblemDetail problem = handler.handleUnexpectedError(new RuntimeException("boom"), request());

		assertThat(problem.getStatus()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR.value());
		assertThat(problem.getDetail()).isEqualTo("An unexpected error occurred.");
	}

	@Test
	void shouldExposeProblemInstanceFromRequestUri() {
		ProblemDetail problem = handler.handleTeamNotFound(new TeamNotFoundException(42L), request());

		assertThat(problem.getInstance()).hasToString("/api/v1/teams/42");
	}

	private MockHttpServletRequest request() {
		return new MockHttpServletRequest("GET", "/api/v1/teams/42");
	}

	private static class Probe {
		void probe(String value) {
		}
	}
}
