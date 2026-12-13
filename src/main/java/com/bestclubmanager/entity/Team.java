package com.bestclubmanager.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A football team with its transfer budget and its players.
 */
@Entity
@Table(name = "team", uniqueConstraints = @UniqueConstraint(name = "uk_team_acronym", columnNames = "acronym"))
public class Team {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Column(nullable = false, length = 3)
	private String acronym;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal budget;

	@OneToMany(mappedBy = "team", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Player> players = new ArrayList<>();

	/**
	 * Creates an empty team for JPA.
	 */
	protected Team() {
	}

	/**
	 * Creates a team with its required attributes.
	 *
	 * @param name the team name
	 * @param acronym the three-letter team acronym
	 * @param budget the transfer budget
	 */
	public Team(String name, String acronym, BigDecimal budget) {
		this.name = name;
		this.acronym = acronym;
		this.budget = budget;
	}

	/**
	 * Adds a player and keeps both sides of the association consistent.
	 *
	 * @param player the player to add
	 */
	public void addPlayer(Player player) {
		players.add(player);
		player.setTeam(this);
	}

	/**
	 * Returns the team identifier.
	 *
	 * @return the identifier, or null before persistence
	 */
	public Long getId() {
		return id;
	}

	/**
	 * Returns the team name.
	 *
	 * @return the team name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Returns the three-letter team acronym.
	 *
	 * @return the team acronym
	 */
	public String getAcronym() {
		return acronym;
	}

	/**
	 * Returns the transfer budget.
	 *
	 * @return the transfer budget
	 */
	public BigDecimal getBudget() {
		return budget;
	}

	/**
	 * Returns an unmodifiable view of the players registered in the team.
	 *
	 * @return an unmodifiable view of the team players
	 */
	public List<Player> getPlayers() {
		return Collections.unmodifiableList(players);
	}

	/**
	 * Compares teams by identifier, treating transient teams as distinct.
	 *
	 * @param other the object to compare with
	 * @return true when both objects represent the same persisted team
	 */
	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}

		if (!(other instanceof Team team)) {
			return false;
		}

		return id != null && Objects.equals(id, team.getId());
	}

	/**
	 * Returns a constant class-based hash code that remains consistent with equals for Hibernate proxies, whose runtime class differs from the entity class.
	 *
	 * @return the class hash code
	 */
	@Override
	public int hashCode() {
		return Team.class.hashCode();
	}
}
