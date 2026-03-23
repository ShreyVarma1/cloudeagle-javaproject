package com.github.accessreport.model;

import java.util.List;

public record UserAccess(
        String username,
        List<RepositoryAccess> repositories
) {
}
