package com.bestclubmanager.exception;

/**
 * Raised when a team acronym is already used by another team.
 */
public class DuplicateTeamAcronymException extends RuntimeException {

	/**
	 * Creates the exception for the conflicting acronym.
	 *
	 * @param acronym the acronym already used by another team
	 */
	public DuplicateTeamAcronymException(String acronym) {
		super("A team with acronym '%s' already exists.".formatted(acronym));
	}
}
