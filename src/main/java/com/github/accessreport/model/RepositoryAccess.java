package com.github.accessreport.model;

public record RepositoryAccess(
        String repository,
        String permission
) {
}
