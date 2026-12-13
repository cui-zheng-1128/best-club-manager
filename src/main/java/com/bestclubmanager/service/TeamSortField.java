package com.bestclubmanager.service;

import com.bestclubmanager.exception.InvalidQueryParameterException;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Sort fields accepted by the team listing endpoint.
 */
public enum TeamSortField {

	/**
	 * Sort by team name.
	 */
	NAME("name"),

	/**
	 * Sort by team acronym.
	 */
	ACRONYM("acronym"),

	/**
	 * Sort by transfer budget.
	 */
	BUDGET("budget");

	private final String property;

	/**
	 * Creates a sort field with its JPA property name.
	 *
	 * @param property the JPA property name
	 */
	TeamSortField(String property) {
		this.property = property;
	}

	/**
	 * Returns the JPA property name used for sorting.
	 *
	 * @return the property name
	 */
	public String property() {
		return property;
	}

	/**
	 * Resolves a sort field from its API name, ignoring case.
	 *
	 * @param value the requested API name
	 * @return the matching sort field
	 * @throws InvalidQueryParameterException when the name is not supported
	 */
	public static TeamSortField fromApiName(String value) {
		return Arrays.stream(values())
				.filter(field -> field.property.equalsIgnoreCase(value))
				.findFirst()
				.orElseThrow(() -> new InvalidQueryParameterException("sort", "Unsupported sort field '%s'. Allowed values: %s.".formatted(value, allowedValues())));
	}

	/**
	 * Returns the comma-separated list of supported API names.
	 *
	 * @return the supported sort field names
	 */
	public static String allowedValues() {
		return Arrays.stream(values())
				.map(TeamSortField::property)
				.collect(Collectors.joining(", "));
	}
}
