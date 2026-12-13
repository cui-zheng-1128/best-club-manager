package com.bestclubmanager.exception;

/**
 * Raised when a query parameter does not match the API contract.
 */
public class InvalidQueryParameterException extends RuntimeException {

	/**
	 * The rejected parameter name.
	 */
	private final String parameter;

	/**
	 * Creates the exception for the rejected query parameter.
	 *
	 * @param parameter the parameter name
	 * @param message the validation message
	 */
	public InvalidQueryParameterException(String parameter, String message) {
		super(message);
		this.parameter = parameter;
	}

	/**
	 * Returns the name of the rejected parameter.
	 *
	 * @return the parameter name
	 */
	public String getParameter() {
		return parameter;
	}
}
