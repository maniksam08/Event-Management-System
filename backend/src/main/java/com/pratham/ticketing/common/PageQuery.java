package com.pratham.ticketing.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * Which page of a list to return, bound from ?page=&size= (page counts from 0).
 * Size is capped so no request can ask for the whole table at once.
 */
public record PageQuery(@Min(0) Integer page, @Min(1) @Max(MAX_SIZE) Integer size) {

    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;
    public static final PageQuery FIRST = new PageQuery(0, DEFAULT_SIZE);

    public PageRequest toPageRequest(Sort sort) {
        return PageRequest.of(page == null ? 0 : page, size == null ? DEFAULT_SIZE : size, sort);
    }
}
