package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Player creation command nested in a team creation request.
 *
 * @param name the player name
 * @param position the player position
 */
@Schema(description = "Player creation request")
public record PlayerCreateCommand(
		@NotBlank(message = "name must not be blank") @Size(max = 100, message = "name must be at most 100 characters") String name,
		@NotNull(message = "position must not be null") PlayerPositionDto position) {
}
