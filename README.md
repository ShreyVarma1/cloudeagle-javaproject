# GitHub Organization Access Report Service

This project provides an API that connects to GitHub and generates an aggregated report of which users have access to which repositories in a given organization.

## What it does

- Authenticates to GitHub using a Personal Access Token (PAT)
- Fetches organization repositories
- Fetches collaborators for each repository
- Aggregates data into a user-centric report (`user -> repositories`)
- Exposes a JSON API endpoint

## Tech stack

- Java 17
- Spring Boot 3
- Maven

## Authentication setup

Set a GitHub token in an environment variable named `GITHUB_TOKEN`.

Recommended token scope:
- `read:org`
- Repository read access (or broader, depending on org visibility/permissions)

PowerShell example:

```powershell
$env:GITHUB_TOKEN="your_token_here"
```

## Run locally

```bash
mvn spring-boot:run
```

Default server port: `8080`

### Windows quick start (no global Maven needed)

This project includes `start.ps1` which:
- downloads Maven locally to `.tools` if missing
- asks for your GitHub token (or uses `GITHUB_TOKEN`)
- starts the server

Run:

```powershell
.\start.ps1
```

Or pass token directly:

```powershell
.\start.ps1 -GitHubToken "your_token_here"
```

## API endpoint

### Get access report

`GET /api/access-report?org=<organizationName>`

Example:

```bash
curl "http://localhost:8080/api/access-report?org=your-org"
```

Response shape:

```json
{
  "organization": "your-org",
  "generatedAt": "2026-03-23T16:00:00Z",
  "repositoryCount": 123,
  "userCount": 456,
  "users": [
    {
      "username": "alice",
      "repositories": [
        { "repository": "repo-a", "permission": "admin" },
        { "repository": "repo-b", "permission": "read" }
      ]
    }
  ]
}
```

## Design decisions and assumptions

- Uses GitHub REST API with pagination (`per_page=100`) to handle large orgs.
- Repository collaborator fetches are parallelized with a fixed-size thread pool (`github.max-parallel-requests`) to reduce total runtime.
- Aggregation is user-centric to match reporting requirement.
- If GitHub API errors occur, endpoint returns `502 Bad Gateway` with details.
- Assumes token has permission to read collaborator data for repositories in the org.

## Configuration

Available settings in `src/main/resources/application.yml`:

- `github.token` from `GITHUB_TOKEN` env variable
- `github.api-base-url` default `https://api.github.com`
- `github.max-parallel-requests` default `10`
