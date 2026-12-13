package com.bestclubmanager.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

/**
 * Stable pagination envelope used for every paged endpoint.
 *
 * @param content       the requested page content
 * @param page          the zero-based page index
 * @param size          the requested page size
 * @param totalElements the total number of matching elements
 * @param totalPages    the total number of pages
 * @param first         whether this page is the first one
 * @param last          whether this page is the last one
 * @param sort          the effective sort applied by the server
 * @param <T>           the element type
 */
@Schema(description = "Paged API response")
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean first, boolean last, List<String> sort) {
}
