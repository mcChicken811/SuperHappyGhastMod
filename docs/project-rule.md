**Created** 2026-12-14 20:07:40 UTC

**Last modified** 2026-12-14 22:09:07 UTC

# Project rules

1. Modify this file (`docs/project-rule.md`) only with the project owner's explicit consent.
2. Include a [journal entry](journal.md) in every commit. Give the date and time in UTC. Describe what changed and why, bugs encountered or fixed, checks run and their results, flaky tests, and anything the next contributor needs to know.
3. Update the relevant documentation in `docs/` before every commit. Include those updates alongside the journal entry.
4. Every project document must begin with **Created** and **Last modified** dates and times in UTC. Keep the original creation timestamp and update **Last modified** whenever the document changes.
5. Keep [the introduction](introduction.md) concise and up to date. After one read, a new agent should understand the project's purpose, current state, open decisions and next steps. Link to supporting documents for details.
6. For each research task assigned to an agent, write a separate Markdown report in `docs/research/`. After the UTC timestamps and report title, begin with an **Abstract** that summarizes the key findings.
7. Keep all project files inside the project directory. Storing project files elsewhere on the computer requires the project owner's explicit permission for each exception. Record each approved exception in the journal.
8. Perform all setup in an isolated, project-local environment. Do not install, upgrade or configure anything in the computer's global setup, such as system packages, globally installed SDKs and tools, shell profiles or user-level tool configuration.
