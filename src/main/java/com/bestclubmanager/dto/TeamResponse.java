package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

/**
 * Team representation exposed by the API.
 *
 * @param id the team identifier
 * @param name the team name
 * @param acronym the three-letter team acronym
 * @param budget the transfer budget
 * @param players the players registered in the team
 */
@Schema(description = "Team with its players")
public record TeamResponse(Long id, String name, String acronym, BigDecimal budget, List<PlayerResponse> players) {
}
