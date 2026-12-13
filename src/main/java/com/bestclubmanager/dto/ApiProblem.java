package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;
import java.util.List;

/**
 * RFC 9457 problem detail including the validation extensions returned by the API.
 *
 * @param title the problem title
 * @param status the HTTP status code
 * @param detail the problem detail
 * @param instance the request URI
 * @param parameter the rejected query parameter, when applicable
 * @param errors the field-level validation errors, when applicable
 */
@Schema(name = "ApiProblem", description = "RFC 9457 problem detail with optional validation extensions")
public record ApiProblem(String title, Integer status, String detail, URI instance, String parameter, List<FieldError> errors) {

	/**
	 * A field-level validation error.
	 *
	 * @param field the rejected field or parameter
	 * @param message the validation message
	 */
	@Schema(name = "ApiProblemFieldError")
	public record FieldError(String field, String message) {
	}
}
