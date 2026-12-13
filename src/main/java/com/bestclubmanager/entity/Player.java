package com.bestclubmanager.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * A player registered in a team.
 */
@Entity
@Table(name = "player")
public class Player {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 100)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private PlayerPosition position;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "team_id", nullable = false)
	private Team team;

	/**
	 * Creates an empty player for JPA.
	 */
	protected Player() {
	}

	/**
	 * Creates a player with its required attributes.
	 *
	 * @param name     the player name
	 * @param position the player position
	 */
	public Player(String name, PlayerPosition position) {
		this.name = name;
		this.position = position;
	}

	/**
	 * Assigns the owning team and is called by {@link Team#addPlayer(Player)}.
	 *
	 * @param team the owning team
	 */
	void setTeam(Team team) {
		this.team = team;
	}

	/**
	 * Returns the player identifier.
	 *
	 * @return the identifier, or null before persistence
	 */
	public Long getId() {
		return id;
	}

	/**
	 * Returns the player name.
	 *
	 * @return the player name
	 */
	public String getName() {
		return name;
	}

	/**
	 * Returns the player position.
	 *
	 * @return the player position
	 */
	public PlayerPosition getPosition() {
		return position;
	}

	/**
	 * Returns the team that owns the player.
	 *
	 * @return the owning team
	 */
	public Team getTeam() {
		return team;
	}

	/**
	 * Compares players by identifier, treating transient players as distinct.
	 *
	 * @param other the object to compare with
	 * @return true when both objects represent the same persisted player
	 */
	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (!(other instanceof Player player)) {
			return false;
		}
		return id != null && Objects.equals(id, player.getId());
	}

	/**
	 * Returns a constant class-based hash code that remains consistent with equals for Hibernate proxies, whose runtime class differs from the entity class.
	 *
	 * @return the class hash code
	 */
	@Override
	public int hashCode() {
		return Player.class.hashCode();
	}
}
