package com.bestclubmanager.controller;

import com.bestclubmanager.exception.DuplicateTeamAcronymException;
import com.bestclubmanager.exception.InvalidBudgetException;
import com.bestclubmanager.exception.InvalidQueryParameterException;
import com.bestclubmanager.exception.TeamNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.net.URI;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static java.util.Objects.requireNonNullElse;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR;
import static org.springframework.http.HttpStatus.METHOD_NOT_ALLOWED;
import static org.springframework.http.HttpStatus.NOT_ACCEPTABLE;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNSUPPORTED_MEDIA_TYPE;
import static org.springframework.http.ProblemDetail.forStatusAndDetail;

/**
 * Translates application exceptions into RFC 9457 problem details.
 */
@RestControllerAdvice
public class BestClubManagerExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(BestClubManagerExceptionHandler.class);

	/**
	 * Creates the exception handler.
	 */
	public BestClubManagerExceptionHandler() {
	}

	/**
	 * Handles invalid request bodies and returns field-level validation errors.
	 */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail handleMethodArgumentNotValid(MethodArgumentNotValidException exception, HttpServletRequest request) {
		List<Map<String, Object>> errors = exception.getBindingResult()
				.getFieldErrors()
				.stream()
				.map(error -> Map.<String, Object>of("field", error.getField(), "message", requireNonNullElse(error.getDefaultMessage(), "invalid value")))
				.toList();

		ProblemDetail problem = buildProblem(BAD_REQUEST, "Request validation failed.", request);
		problem.setProperty("errors", errors);
		return problem;
	}

	/**
	 * Handles invalid request parameters and returns field-level validation errors.
	 */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ProblemDetail handleHandlerMethodValidation(HandlerMethodValidationException exception, HttpServletRequest request) {
		List<Map<String, Object>> errors = exception.getParameterValidationResults()
				.stream()
				.flatMap(result -> result.getResolvableErrors()
						.stream()
						.map(error -> Map.<String, Object>of(
								"field", requireNonNullElse(result.getMethodParameter().getParameterName(), "parameter"),
								"message", requireNonNullElse(error.getDefaultMessage(), "invalid value"))))
				.toList();

		ProblemDetail problem = buildProblem(BAD_REQUEST, "Request parameter validation failed.", request);
		problem.setProperty("errors", errors);
		return problem;
	}

	/**
	 * Handles constraint violations raised outside request body validation.
	 */
	@ExceptionHandler(ConstraintViolationException.class)
	ProblemDetail handleConstraintViolation(ConstraintViolationException exception, HttpServletRequest request) {
		List<Map<String, Object>> errors = exception.getConstraintViolations()
				.stream()
				.map(violation -> Map.<String, Object>of(
						"field", getLeafName(violation.getPropertyPath()),
						"message", violation.getMessage()))
				.toList();

		ProblemDetail problem = buildProblem(BAD_REQUEST, "Request validation failed.", request);
		problem.setProperty("errors", errors);
		return problem;
	}

	/**
	 * Handles malformed JSON and unsupported field values, exposing the offending path when Jackson reports one.
	 */
	@ExceptionHandler(HttpMessageNotReadableException.class)
	ProblemDetail handleUnreadableMessage(HttpMessageNotReadableException exception, HttpServletRequest request) {
		ProblemDetail problem = buildProblem(BAD_REQUEST, "Malformed JSON request or unsupported field value.", request);
		if (exception.getCause() instanceof InvalidFormatException invalidFormatException) {
			problem.setProperty("errors", List.of(Map.of("field", describeField(invalidFormatException), "message", "invalid value")));
		}
		return problem;
	}

	/**
	 * Handles parameters that cannot be converted to the expected type.
	 */
	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException exception, HttpServletRequest request) {
		return buildProblem(BAD_REQUEST, "Invalid value for parameter '%s'.".formatted(exception.getName()), request);
	}

	/**
	 * Handles unsupported query parameters and exposes the rejected parameter name.
	 */
	@ExceptionHandler(InvalidQueryParameterException.class)
	ProblemDetail handleInvalidQueryParameter(InvalidQueryParameterException exception, HttpServletRequest request) {
		ProblemDetail problem = buildProblem(BAD_REQUEST, exception.getMessage(), request);
		problem.setProperty("parameter", exception.getParameter());
		return problem;
	}

	/**
	 * Handles budgets that cannot be represented with two decimals.
	 */
	@ExceptionHandler(InvalidBudgetException.class)
	ProblemDetail handleInvalidBudget(InvalidBudgetException exception, HttpServletRequest request) {
		return buildProblem(BAD_REQUEST, exception.getMessage(), request);
	}

	/**
	 * Handles duplicate team acronyms.
	 */
	@ExceptionHandler(DuplicateTeamAcronymException.class)
	ProblemDetail handleDuplicateAcronym(DuplicateTeamAcronymException exception, HttpServletRequest request) {
		return buildProblem(CONFLICT, exception.getMessage(), request);
	}

	/**
	 * Handles requests for unknown teams.
	 */
	@ExceptionHandler(TeamNotFoundException.class)
	ProblemDetail handleTeamNotFound(TeamNotFoundException exception, HttpServletRequest request) {
		return buildProblem(NOT_FOUND, exception.getMessage(), request);
	}

	/**
	 * Handles database constraint violations, mapping unique conflicts to 409 and other integrity errors to 400.
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception, HttpServletRequest request) {
		String sqlState = getSqlState(exception);
		log.warn("Database constraint violation: sqlState={}", sqlState);
		log.debug("Database constraint violation details", exception);
		if ("23505".equals(sqlState)) {
			return buildProblem(CONFLICT, "The request conflicts with an existing resource.", request);
		}
		return buildProblem(BAD_REQUEST, "The request violates a database constraint.", request);
	}

	/**
	 * Handles requests for unknown resources.
	 */
	@ExceptionHandler(NoResourceFoundException.class)
	ProblemDetail handleNoResourceFound(HttpServletRequest request) {
		return buildProblem(NOT_FOUND, "Resource not found.", request);
	}

	/**
	 * Handles unsupported HTTP methods and exposes the supported methods in the Allow header.
	 */
	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	ResponseEntity<ProblemDetail> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception, HttpServletRequest request) {
		ProblemDetail problem = buildProblem(METHOD_NOT_ALLOWED, "HTTP method not supported.", request);
		ResponseEntity.BodyBuilder response = ResponseEntity.status(METHOD_NOT_ALLOWED);
		Set<HttpMethod> supportedMethods = exception.getSupportedHttpMethods();
		if (supportedMethods != null) {
			response.allow(supportedMethods.toArray(HttpMethod[]::new));
		}
		return response.body(problem);
	}

	/**
	 * Handles unsupported request content types.
	 */
	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	ProblemDetail handleMediaTypeNotSupported(HttpServletRequest request) {
		return buildProblem(UNSUPPORTED_MEDIA_TYPE, "Content type not supported.", request);
	}

	/**
	 * Handles requests whose acceptable response type cannot be produced, returning an empty 406 because the client cannot accept a JSON problem response.
	 */
	@ExceptionHandler(HttpMediaTypeNotAcceptableException.class)
	ResponseEntity<Void> handleMediaTypeNotAcceptable() {
		return ResponseEntity.status(NOT_ACCEPTABLE).build();
	}

	/**
	 * Handles unexpected errors without leaking technical details.
	 */
	@ExceptionHandler(Exception.class)
	ProblemDetail handleUnexpectedError(Exception exception, HttpServletRequest request) {
		log.error("Unexpected error while processing request", exception);
		return buildProblem(INTERNAL_SERVER_ERROR, "An unexpected error occurred.", request);
	}

	private static String describeField(InvalidFormatException exception) {
		StringBuilder field = new StringBuilder();
		for (JacksonException.Reference reference : exception.getPath()) {
			if (reference.getPropertyName() != null) {
				if (!field.isEmpty()) {
					field.append('.');
				}
				field.append(reference.getPropertyName());
			} else if (reference.getIndex() >= 0) {
				field.append('[').append(reference.getIndex()).append(']');
			}
		}
		return field.isEmpty() ? "request" : field.toString();
	}

	private static String getSqlState(DataIntegrityViolationException exception) {
		Throwable cause = exception.getMostSpecificCause();
		return cause instanceof SQLException sqlException ? sqlException.getSQLState() : null;
	}

	private static String getLeafName(Path path) {
		String name = "parameter";
		for (Path.Node node : path) {
			if (node.getName() != null) {
				name = node.getName();
			}
		}
		return name;
	}

	private static ProblemDetail buildProblem(HttpStatus status, String detail, HttpServletRequest request) {
		ProblemDetail problem = forStatusAndDetail(status, detail);
		problem.setTitle(status.getReasonPhrase());
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}
}
