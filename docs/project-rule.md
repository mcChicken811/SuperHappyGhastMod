**Created** 2026-12-14 20:07:40 UTC

**Last modified** 2026-12-16 15:50:29 UTC

# Project rules

1. Modify this file (`docs/project-rule.md`) only with the project owner's explicit consent.
2. Include a [journal entry](journal.md) in every commit. Give the date and time in UTC. Describe what changed and why, bugs encountered or fixed, checks run and their results, flaky tests, and anything the next contributor needs to know.
3. Update the relevant documentation in `docs/` before every commit. Include those updates alongside the journal entry.
4. Every project document must begin with **Created** and **Last modified** dates and times in UTC. Keep the original creation timestamp and update **Last modified** whenever the document changes.
5. Keep [the introduction](introduction.md) concise and up to date. After one read, a new agent should understand the project's purpose, current state, open decisions and next steps. Link to supporting documents for details.
6. For each research task assigned to an agent, write a separate Markdown report in `docs/research/`. After the UTC timestamps and report title, begin with an **Abstract** that summarizes the key findings.
7. Keep all project files inside the project directory. Storing project files elsewhere on the computer requires the project owner's explicit permission for each exception. Record each approved exception in the journal.
8. Perform all setup in an isolated, project-local environment. Do not install, upgrade or configure anything in the computer's global setup, such as system packages, globally installed SDKs and tools, shell profiles or user-level tool configuration.
9. Write a design report in `docs/research/` for each major design, such as a new feature or a significant change to how one works. Name it `<topic>-design-<YYYY-MM-DD>.md`, for example [`ghast-armor-design-2026-12-15.md`](research/ghast-armor-design-2026-12-15.md). Follow Rule 6's format. Cover the behaviour, the design and the alternatives considered, which choices the owner made and which the agent made by default, how it was verified, and its limits. Link the report from the introduction's documentation index and the relevant requirements.
10. Follow vanilla's or Fabric's own code where possible, to stay compatible with other mods. Before writing something new, check how Minecraft and the Fabric API handle it, and use their methods, events and data formats. Where neither fits, keep your own code and mixins small, and say why in the design report or the journal.
11. Start every agent by having it read [the introduction](introduction.md) and the other documents in `docs/` that its task touches, these rules included. It must understand the project before it starts to work. Say so in its prompt.
12. Don't fork the conversation into agents. Start fresh agents, which learn what they need from the introduction and `docs/`. This depends on those documents being well maintained (Rules 3 and 5).
13. Keep the agents' prompt cache at one hour. `.claude/settings.json` sets it with `"subagentPromptCacheTtl": "1h"`. Check that it is still there before starting agents.
