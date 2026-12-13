package com.bestclubmanager.exception;

/**
 * Raised when a requested team does not exist.
 */
public class TeamNotFoundException extends RuntimeException {

	/**
	 * Creates the exception for the missing team.
	 *
	 * @param teamId the team identifier
	 */
	public TeamNotFoundException(long teamId) {
		super("Team %d was not found.".formatted(teamId));
	}
}
