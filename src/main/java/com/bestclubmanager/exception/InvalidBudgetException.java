package com.bestclubmanager.exception;

/**
 * Raised when a budget cannot be represented with two decimals.
 */
public class InvalidBudgetException extends RuntimeException {

	/**
	 * Creates the exception for an invalid budget.
	 *
	 * @param message the validation message
	 */
	public InvalidBudgetException(String message) {
		super(message);
	}
}
