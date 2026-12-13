package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Player position exposed by the API, decoupled from the persistence model.
 */
@Schema(description = "Player position accepted and returned by the API")
public enum PlayerPositionDto {

	/**
	 * Goalkeeper.
	 */
	GK,

	/**
	 * Defender.
	 */
	DF,

	/**
	 * Midfielder.
	 */
	MF,

	/**
	 * Forward.
	 */
	FW
}
