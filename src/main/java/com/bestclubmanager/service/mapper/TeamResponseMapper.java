package com.bestclubmanager.service.mapper;

import com.bestclubmanager.dto.PlayerPositionDto;
import com.bestclubmanager.dto.PlayerResponse;
import com.bestclubmanager.dto.TeamResponse;
import com.bestclubmanager.entity.Player;
import com.bestclubmanager.entity.Team;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Maps persistence entities to API response models.
 */
@Component
public class TeamResponseMapper {

	private static final Comparator<Player> PLAYER_ORDER = Comparator.comparing(Player::getName).thenComparing(Player::getId, Comparator.nullsLast(Comparator.naturalOrder()));

	/**
	 * Creates the response mapper.
	 */
	public TeamResponseMapper() {
	}

	/**
	 * Maps a team and its players to the API representation.
	 *
	 * @param team    the team entity
	 * @param players the players belonging to the team
	 * @return the team response, with players sorted by name and identifier
	 */
	public TeamResponse toResponse(Team team, List<Player> players) {
		List<PlayerResponse> playerResponses = players.stream()
				.sorted(PLAYER_ORDER)
				.map(this::toPlayerResponse)
				.toList();
		return new TeamResponse(team.getId(), team.getName(), team.getAcronym(), team.getBudget(), playerResponses);
	}

	/**
	 * Maps a player entity to the API representation.
	 *
	 * @param player the player entity
	 * @return the player response
	 */
	public PlayerResponse toPlayerResponse(Player player) {
		PlayerPositionDto position = PlayerPositionDto.valueOf(player.getPosition().name());
		return new PlayerResponse(player.getId(), player.getName(), position);
	}
}
