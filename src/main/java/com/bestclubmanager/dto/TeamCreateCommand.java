package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Creation command bound directly from the HTTP request body.
 *
 * @param name    the team name
 * @param acronym the three-letter team acronym
 * @param budget  the transfer budget, normalized by stripping trailing zeros
 * @param players the optional players to register with the team
 */
@Schema(description = "Team creation request")
public record TeamCreateCommand(
		@NotBlank(message = "name must not be blank")
		@Size(max = 100, message = "name must be at most 100 characters") String name,
		@NotBlank(message = "acronym must not be blank")
		@Pattern(regexp = "[A-Za-z]{3}", message = "acronym must contain exactly 3 letters") String acronym,
		@NotNull(message = "budget must not be null")
		@DecimalMin(value = "0.00", message = "budget must be greater than or equal to 0.00")
		@DecimalMax(value = "9999999999999.99", message = "budget must be less than or equal to 9999999999999.99")
		@Digits(integer = 13, fraction = 2, message = "budget must have at most 13 integer digits and 2 decimals")
		@Schema(description = "Transfer budget, at most 2 decimal places", minimum = "0.00", maximum = "9999999999999.99", multipleOf = 0.01)
		BigDecimal budget,
		@Size(max = 50, message = "players must not contain more than 50 entries")
		List<@NotNull(message = "player must not be null") @Valid PlayerCreateCommand> players) {

	/**
	 * Creates a command, strips trailing zeros from the budget so equivalent monetary values are accepted, and copies the player list defensively.
	 *
	 * @param name    the team name
	 * @param acronym the three-letter team acronym
	 * @param budget  the transfer budget
	 * @param players the optional players to register with the team
	 */
	public TeamCreateCommand {
		budget = budget == null
				? null
				: budget.stripTrailingZeros();
		players = players == null
				? List.of()
				: Collections.unmodifiableList(new ArrayList<>(players));
	}
}

