# Issue tracker: YouTrack

Issues and specs for this repo live in YouTrack. Use the `YouTrack` MCP tools for all operations.

## Project

The project key for this repository is `LS`.

## Conventions

- **Create an issue**: Use `mcp_YouTrack_create_issue` with `project: "LS"`, `summary`, and `description`.
- **Read an issue**: Use `mcp_YouTrack_get_issue` with the `issueId` (e.g., `LS-123`).
- **List issues**: Use `mcp_YouTrack_search_issues` with a query like `project: LS #Unresolved`.
- **Search for issues**: Use `mcp_YouTrack_search_issues` with YouTrack query syntax.
- **Comment on an issue**: Use `mcp_YouTrack_add_issue_comment`.
- **Update an issue**: Use `mcp_YouTrack_update_issue` to change summary, description, or custom fields.
- **Change assignee**: Use `mcp_YouTrack_change_issue_assignee`.
- **Link issues**: Use `mcp_YouTrack_link_issues` (e.g., `subtask of`, `relates to`, `depends on`).
- **Tag issues**: Use `mcp_YouTrack_manage_issue_tags`.
- **Log work**: Use `mcp_YouTrack_log_work`.

## Pull requests as a triage surface

**PRs as a request surface: no.**

## When a skill says "publish to the issue tracker"

Create a YouTrack issue in project `LS`.

## When a skill says "fetch the relevant ticket"

Read the issue from YouTrack using its ID.
