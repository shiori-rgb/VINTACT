package com.vintact.vintact.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vintact.vintact.domain.Wine;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

@Service
public class VinoFyiClient {
    private final RestClient client = RestClient.builder().baseUrl("https://vinofyi.com").build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<VinoFyiResult> search(String query) {
        if (query == null || query.isBlank()) return List.of();
        try {
            String body = client.get().uri(uri -> uri.path("/api/search/").queryParam("q", query).build())
                    .retrieve().body(String.class);
            JsonNode results = objectMapper.readTree(body).path("results");
            List<VinoFyiResult> wines = new ArrayList<>();
            for (JsonNode result : results) {
                if ("wine".equals(result.path("type").asText())) {
                    wines.add(new VinoFyiResult(result.path("name").asText(), result.path("slug").asText()));
                }
            }
            return wines;
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public Wine detail(String slug) {
        if (slug == null || slug.isBlank()) return null;
        try {
            String body = client.get().uri("/api/wine/{slug}/", slug).retrieve().body(String.class);
            JsonNode wineNode = objectMapper.readTree(body);
            Wine wine = new Wine();
            wine.setName(wineNode.path("name").asText());
            wine.setOriginalName(wineNode.path("name").asText());
            wine.setProducer(wineNode.path("winery").path("name").asText());
            wine.setWineType(normalizeType(wineNode.path("wine_type").asText()));
            wine.setCountry(wineNode.path("country").asText());
            wine.setRegion(wineNode.path("region").asText());
            return wine;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String normalizeType(String type) {
        return switch (type.toLowerCase()) {
            case "red" -> "RED";
            case "white" -> "WHITE";
            case "rose", "rosé" -> "ROSE";
            case "sparkling" -> "SPARKLING";
            case "orange", "orange wine" -> "ORANGE";
            default -> type.toUpperCase();
        };
    }

    public record VinoFyiResult(String name, String slug) {}
}
