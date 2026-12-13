package com.bestclubmanager.service.mapper;

import com.bestclubmanager.dto.PlayerPositionDto;
import com.bestclubmanager.dto.PlayerResponse;
import com.bestclubmanager.dto.TeamResponse;
import com.bestclubmanager.entity.Player;
import com.bestclubmanager.entity.PlayerPosition;
import com.bestclubmanager.entity.Team;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TeamResponseMapperTest {

	private final TeamResponseMapper mapper = new TeamResponseMapper();

	@Test
	void shouldMapTeamWithItsPlayers() {
		Team team = new Team("OGC Nice", "NIC", new BigDecimal("120000000.00"));
		ReflectionTestUtils.setField(team, "id", 1L);
		Player player = new Player("Lucas Martin", PlayerPosition.GK);
		ReflectionTestUtils.setField(player, "id", 10L);

		TeamResponse response = mapper.toResponse(team, List.of(player));

		assertThat(response.id()).isEqualTo(1L);
		assertThat(response.name()).isEqualTo("OGC Nice");
		assertThat(response.acronym()).isEqualTo("NIC");
		assertThat(response.budget()).isEqualByComparingTo("120000000.00");
		assertThat(response.players()).containsExactly(new PlayerResponse(10L, "Lucas Martin", PlayerPositionDto.GK));
	}

	@Test
	void shouldSortPlayersByNameAndIdentifier() {
		Team team = new Team("Order FC", "ORD", new BigDecimal("1000.00"));
		ReflectionTestUtils.setField(team, "id", 3L);
		Player zoe = new Player("Zoe Last", PlayerPosition.FW);
		ReflectionTestUtils.setField(zoe, "id", 11L);
		Player adam = new Player("Adam First", PlayerPosition.GK);
		ReflectionTestUtils.setField(adam, "id", 10L);

		TeamResponse response = mapper.toResponse(team, List.of(zoe, adam));

		assertThat(response.players()).extracting(PlayerResponse::name)
				.containsExactly("Adam First", "Zoe Last");
	}

	@Test
	void shouldMapTeamWithoutPlayers() {
		Team team = new Team("Empty FC", "EMP", BigDecimal.ZERO);
		ReflectionTestUtils.setField(team, "id", 2L);

		TeamResponse response = mapper.toResponse(team, List.of());

		assertThat(response.players()).isEmpty();
	}

	@Test
	void shouldMapPlayerPosition() {
		Player player = new Player("Hugo Bernard", PlayerPosition.DF);
		ReflectionTestUtils.setField(player, "id", 12L);

		PlayerResponse response = mapper.toPlayerResponse(player);

		assertThat(response.id()).isEqualTo(12L);
		assertThat(response.name()).isEqualTo("Hugo Bernard");
		assertThat(response.position()).isEqualTo(PlayerPositionDto.DF);
	}
}
