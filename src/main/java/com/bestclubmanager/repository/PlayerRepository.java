package com.bestclubmanager.repository;

import com.bestclubmanager.entity.Player;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

/**
 * Persistence gateway for players.
 */
public interface PlayerRepository extends JpaRepository<Player, Long> {

	/**
	 * Returns the players of a team in the requested order.
	 *
	 * @param teamId the team identifier
	 * @param sort the requested player order
	 * @return the players belonging to the team
	 */
	List<Player> findByTeamId(Long teamId, Sort sort);

	/**
	 * Returns the players of several teams in the requested order.
	 *
	 * @param teamIds the team identifiers
	 * @param sort the requested player order
	 * @return the players belonging to the given teams
	 */
	List<Player> findByTeamIdIn(Collection<Long> teamIds, Sort sort);
}
