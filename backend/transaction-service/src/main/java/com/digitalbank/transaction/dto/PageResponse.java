package com.digitalbank.transaction.dto;

import java.util.List;

/** One page of a long list. The first page is 0. */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
}