package com.github.accessreport.github;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.accessreport.config.GitHubProperties;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GitHubClient {

    private static final Pattern NEXT_LINK_PATTERN = Pattern.compile("<([^>]+)>;\\s*rel=\"next\"");

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final GitHubProperties properties;

    public GitHubClient(ObjectMapper objectMapper, GitHubProperties properties) {
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public List<JsonNode> listOrganizationRepositories(String organization) {
        String path = "/orgs/" + organization + "/repos?per_page=100&type=all";
        return fetchPaginatedArray(path);
    }

    public List<JsonNode> listRepositoryCollaborators(String organization, String repository) {
        String path = "/repos/" + organization + "/" + repository + "/collaborators?per_page=100&affiliation=all";
        return fetchPaginatedArray(path);
    }

    private List<JsonNode> fetchPaginatedArray(String pathOrUrl) {
        List<JsonNode> aggregated = new ArrayList<>();
        String nextUrl = resolveUrl(pathOrUrl);

        while (nextUrl != null) {
            HttpResponse<String> response = sendGet(nextUrl);

            if (response.statusCode() >= 400) {
                throw new GitHubApiException("GitHub API request failed with status " + response.statusCode()
                        + " for URL: " + nextUrl + " body: " + response.body());
            }

            JsonNode node = readJson(response.body());
            if (!node.isArray()) {
                throw new GitHubApiException("Expected JSON array from GitHub API but got: " + node.getNodeType());
            }

            node.forEach(aggregated::add);
            nextUrl = extractNextLink(response.headers().firstValue("Link"));
        }

        return aggregated;
    }

    private HttpResponse<String> sendGet(String url) {
        if (properties.token() == null || properties.token().isBlank()) {
            throw new GitHubApiException("GitHub token is missing. Set GITHUB_TOKEN environment variable.");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .GET()
                .timeout(Duration.ofSeconds(30))
                .uri(URI.create(url))
                .header("Accept", "application/vnd.github+json")
                .header("Authorization", "Bearer " + properties.token())
                .header("X-GitHub-Api-Version", "2022-11-28")
                .build();

        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GitHubApiException("Failed to call GitHub API", e);
        } catch (IOException e) {
            throw new GitHubApiException("Failed to call GitHub API", e);
        }
    }

    private String resolveUrl(String pathOrUrl) {
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            return pathOrUrl;
        }
        return UriComponentsBuilder.fromUriString(properties.apiBaseUrl())
                .path(pathOrUrl)
                .build()
                .toUriString();
    }

    private String extractNextLink(Optional<String> linkHeader) {
        if (linkHeader.isEmpty()) {
            return null;
        }
        Matcher matcher = NEXT_LINK_PATTERN.matcher(linkHeader.get());
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1);
    }

    private JsonNode readJson(String body) {
        try {
            return objectMapper.readTree(body);
        } catch (IOException e) {
            throw new GitHubApiException("Failed to parse GitHub API response", e);
        }
    }
}
