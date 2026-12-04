package com.reservaya.backend.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import com.reservaya.backend.exception.ApiException;

public record PageResponse<T>(boolean success, List<T> data, Pagination pagination) {

    public record Pagination(long totalRecords, int page, int limit, int totalPages, String nextPage) {
    }

    public static <T> PageResponse<T> de(Page<T> pagina, int page, int limit, String rutaBase) {
        String siguiente = pagina.hasNext() ? rutaBase + "?page=" + (page + 1) + "&limit=" + limit : null;
        return new PageResponse<>(true, pagina.getContent(),
                new Pagination(pagina.getTotalElements(), page, limit, pagina.getTotalPages(), siguiente));
    }

    public static int pagina(int page) {
        if (page < 1) {
            throw ApiException.solicitudInvalida("INVALID_PAGINATION", "El número de página debe ser 1 o mayor.");
        }
        return page;
    }

    public static int limite(int limit) {
        if (limit < 1 || limit > 100) {
            throw ApiException.solicitudInvalida("INVALID_PAGINATION", "El límite debe estar entre 1 y 100.");
        }
        return limit;
    }
}