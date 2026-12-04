package com.reservaya.backend.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record NominatimResultado(
        String lat,
        String lon,
        @JsonProperty("display_name") String displayName
) {
}