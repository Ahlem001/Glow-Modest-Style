package tn.iit.glow.planner.client.rest;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** Page Spring Data renvoyee par le Catalog : on ne lit que "content". */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CatalogPageDto(List<CatalogProductDto> content) {
}
