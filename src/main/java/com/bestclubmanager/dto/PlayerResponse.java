package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Player representation exposed by the API.
 *
 * @param id the player identifier
 * @param name the player name
 * @param position the player position
 */
@Schema(description = "Player registered in a team")
public record PlayerResponse(Long id, String name, PlayerPositionDto position) {
}
