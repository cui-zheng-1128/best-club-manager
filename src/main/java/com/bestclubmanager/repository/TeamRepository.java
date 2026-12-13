package com.bestclubmanager.repository;

import com.bestclubmanager.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Persistence gateway for teams.
 */
public interface TeamRepository extends JpaRepository<Team, Long> {

	/**
	 * Checks whether a team already uses the given acronym.
	 *
	 * @param acronym the acronym to check
	 * @return true when a team with this acronym exists
	 */
	boolean existsByAcronym(String acronym);
}
