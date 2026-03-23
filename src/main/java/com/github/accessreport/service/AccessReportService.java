package com.github.accessreport.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.github.accessreport.config.GitHubProperties;
import com.github.accessreport.github.GitHubClient;
import com.github.accessreport.model.AccessReportResponse;
import com.github.accessreport.model.RepositoryAccess;
import com.github.accessreport.model.UserAccess;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
public class AccessReportService {

    private final GitHubClient gitHubClient;
    private final ExecutorService executorService;

    public AccessReportService(GitHubClient gitHubClient, GitHubProperties gitHubProperties) {
        this.gitHubClient = gitHubClient;
        this.executorService = Executors.newFixedThreadPool(gitHubProperties.maxParallelRequests());
    }

    @PreDestroy
    public void cleanup() {
        executorService.shutdown();
    }

    public AccessReportResponse buildReport(String organization) {
        if (organization == null || organization.isBlank()) {
            throw new IllegalArgumentException("Organization name must not be blank.");
        }

        List<JsonNode> repositories = gitHubClient.listOrganizationRepositories(organization);
        Map<String, List<RepositoryAccess>> userToRepos = new ConcurrentHashMap<>();

        List<CompletableFuture<Void>> tasks = repositories.stream()
                .map(repo -> CompletableFuture.runAsync(
                        () -> aggregateCollaborators(organization, repo, userToRepos),
                        executorService))
                .toList();

        CompletableFuture.allOf(tasks.toArray(new CompletableFuture[0])).join();

        List<UserAccess> users = userToRepos.entrySet().stream()
                .map(entry -> new UserAccess(
                        entry.getKey(),
                        entry.getValue().stream()
                                .sorted(Comparator.comparing(RepositoryAccess::repository))
                                .toList()))
                .sorted(Comparator.comparing(UserAccess::username))
                .toList();

        return new AccessReportResponse(
                organization,
                Instant.now(),
                repositories.size(),
                users.size(),
                users
        );
    }

    private void aggregateCollaborators(String organization, JsonNode repository, Map<String, List<RepositoryAccess>> userToRepos) {
        String repositoryName = repository.path("name").asText();
        if (repositoryName.isBlank()) {
            return;
        }

        List<JsonNode> collaborators = gitHubClient.listRepositoryCollaborators(organization, repositoryName);
        for (JsonNode collaborator : collaborators) {
            String username = collaborator.path("login").asText();
            if (username.isBlank()) {
                continue;
            }

            String permission = extractPermission(collaborator.path("permissions"));
            RepositoryAccess access = new RepositoryAccess(repositoryName, permission);

            userToRepos.compute(username, (key, existing) -> {
                List<RepositoryAccess> updated = existing == null ? new ArrayList<>() : new ArrayList<>(existing);
                updated.add(access);
                return updated;
            });
        }
    }

    private String extractPermission(JsonNode permissionsNode) {
        if (permissionsNode.path("admin").asBoolean(false)) {
            return "admin";
        }
        if (permissionsNode.path("maintain").asBoolean(false)) {
            return "maintain";
        }
        if (permissionsNode.path("push").asBoolean(false)) {
            return "write";
        }
        if (permissionsNode.path("triage").asBoolean(false)) {
            return "triage";
        }
        if (permissionsNode.path("pull").asBoolean(false)) {
            return "read";
        }
        return "unknown";
    }
}
