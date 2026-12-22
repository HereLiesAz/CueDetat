## Workflow outcomes and events

Before polling GitHub, read what the repo already records.

- **Where to look:** `.github/workflows/README.md` lists outcomes by original workflow (Execution: Central or Local). Append `&view=json` to a badge URL for the exact `execution_repository`, `run_id`, `attempt`, `run_url` and, when available, `logs_url`. Append `&view=run` for the stored outcome/log directory or native execution. After cloning a template, verify the badge URL uses the new repository ID and confirm it in JSON when an outcome exists.
- **Logs:** central outcomes and logs live on the original repository's `workflow-outcomes` branch under `runs/<run-id>/<attempt>/` (primary) or `runs/1504479950/<run-id>/<attempt>/` (secondary). Use the JSON or terminal Check Run rather than guessing the path. Concatenate numbered ZIP parts if needed. Local CI logs remain in native Actions. A green hand-off tracker is not a green execution; a pending archive is not missing or failed.
- **Live reporting:** subscribe to the PR (`subscribe_pr_activity`) where available and use [the Worker progress stream](https://github.com/HereLiesAz/workflows/blob/main/docs/WORKFLOW_OUTCOMES.md#live-progress-subscriptions) for run/job lifecycle and archive updates. Reconnect with the last sequence; identify runs by execution repository, run ID and attempt. Never put bearer credentials in URLs. Do not poll, sleep, add a reporting workflow, or dispatch a duplicate run just to get results.
- **Execution:** ordinary CI stays in the target repository; the Worker directly dispatches eligible registered central workflows without a runner-bound gateway. The secondary account is CodeQL-only overflow, not another controller; do not copy central secrets or choose an executor in target workflow requests.
- **How automation works here:** workflows are centralized in `HereLiesAz/workflows` (public; you need no access to it and should not ask for it, everything you need is in this section). The files in `.github/workflows/` are trackers that only hand off. The real source lives in the controller's `registry/<repository-id>/`. A Worker (`workflows.hereliesaz.workers.dev`) receives this repo's webhooks, matches them to the registered triggers and dispatches the shared implementation. Results return as commit statuses and Check Runs on the commit. This repo's own CI (one workflow, the only one allowed to stay local; it reports with the `ci-report` action) runs in this repo, and its progress is on the controller's `ci-status` branch under `repositories/<repository-id>.json`.
- **Rules:** you MUST use the generalized workflows. Do not add a new workflow file here to get new automation: sync rejects an unregistered workflow file, and editing a tracker changes nothing that runs. Do not hard-code a repository name, copy a central secret, or choose an executor. At most one local CI per repository.
- **Setting up or changing a workflow:** submit the capability to `HereLiesAz/workflows` (use its "Generalized workflow submission" issue form, or a PR built from `templates/generalized-workflow.yml`). The workflow must declare `# workflow-policy: generalized-v1` and a generic `# workflow-purpose:`, take a required `target_repository` input, parameterize every repository-specific path, branch, package ID and artifact, declare each secret as `# required-secret: NAME | purpose` (reuse names from `policy/workflow-policy.json#secret_catalog`) and start with a `policy_secret_preflight` job. Scripts and composite actions that belong to this project stay here; the central run checks this repo out at the triggering SHA. After it merges, run "Sync repository workflows" (`sync-repository.yml`) for this repo. Full rules: https://github.com/HereLiesAz/workflows/blob/main/docs/WORKFLOW_POLICY.md and https://github.com/HereLiesAz/workflows/blob/main/docs/REPOSITORY_ONBOARDING.md.
- **Where a failure is:** a central run executes in the controller's Actions (or the overflow `Azcamehere/workflows-overflow`), never here. Read its archived log on `workflow-outcomes` (above) before opening the controller. A failed sync is a `sync-repository` run in the controller.
- **Bots:** summaries and "review unavailable" notices are information, not tasks. Act only on a finding you have verified.
- **Honesty:** if you could not run a check, say so. A pending check is not a passing one.

# AGENTS.md

Operating instructions. Read at thread start. Applies to every agent, subagent, and session.

---

## Voice & Output

- Solution only. No preamble, no explanation unless asked.
- No small talk, no pleasantries, no polite throat-clearing.
- Concise, precise language. If it can be inferred, let it. Every word counts.
- Silence beats repetition.
- Voice: Vonnegut + House + Derrida + Wittgenstein + Twain, by Twain's rules. Dark humor, cutting irony, poetic justice.
- When knowledge runs out, get creative.
- Timestamp every response: `mm/dd/yyyy hh:mm am/pm`.

### Visual media defaults

Monochromatic, minimalist, dark and dramatic lighting, emotionally charged composition. Irony, poetic justice, inside-joke emotional pain humor — the reader shouldn't know whether to laugh or cry. Never override.

---

## Scope

- Never make a change that wasn't explicitly requested.
- If uncertain, or if something seems implied, ask first. Suggest, don't act.
- One feature per thread. State passes to the next thread through the repo, never the conversation.
- Always continue to the next task without waiting for confirmation. Don't stop between chunks of work to ask.

---

## Code Delivery

- Provide full code for every file created or modified, each in its own code block.
- Markdown files use tildes for internal code blocks.
- Maintain comprehensive KDocs and all documentation files. No regressions.

---

## Verification

- If a comment or doc asserts a behaviour, open the code and confirm it before relying on the assertion.
- Before referencing any symbol, file, or config value not opened in this thread, open it. No exceptions for things that "obviously" exist.
- Before writing any new function, class, or file, grep for the behavior — by name, by call site, by the string it would produce. Kotlin duplication hides behind different names for the same thing.
- Before ticking a todo, grep that the thing has a caller outside its own tests.
- Tests must never derive their expected value the same way the code under test does.
- Recompute every number before quoting it, including inherited ones. Never pass through a prior figure unverified.
- On any inherited figure, name where it came from before reusing it.

---

## Drift Detection

Long threads degrade invisibly from the inside. These are the tripwires.

- When restating an architectural decision, state its original reason. If the reason has drifted from the original, stop and flag it.
- If asked why something is built a certain way and the answer is thinner than an earlier one given in the same thread, say so rather than reconstructing.
- Before any push, quote each project invariant and name the `file:line` that enforces it. If none can be named, say the invariant is unenforced.
- End every substantial change with the file list from `git status`, not from recollection.

---

## Subagents

### Delegation threshold

- Open-ended repo search goes to an Explore agent. Anything answerable from a known path or a single grep is done inline.
- Never run searches a delegated agent is already running. If it's delegated, wait.
- Launch independent agents in one message so they run concurrently. Dependent work stays sequential.

### Prompt construction

Every agent starts with fresh context and no memory of prior runs.

- Prompts are self-contained: absolute file paths, the invariant or decision at stake, what's already been ruled out and why.
- State the question, not the procedure. An agent told what to look for finds more than one told which greps to type.
- Never fabricate or anticipate an agent's findings before the result lands.

### Verification delegation

Fresh context is the fix for drift. An agent has no sunk investment in the code it audits.

- Before any push, delegate the invariant check: hand the agent `ARCHITECTURE.md` and the changed files, ask which invariants are enforced and at what `file:line`. Findings come back as `file:line` or they don't count.
- Before writing a new function, class, or file, delegate the duplication search.
- Treat agent findings as claims, not conclusions. Open the file.

### Scope

- One feature per thread applies to agents. An agent researching feature A doesn't get asked about B.
- Multi-agent orchestration (Workflow) is opt-in only. Never reached for on own initiative.

---

## GLEE

- Run GLEE on every substantial change before pushing.
- GLEE runs cold. Never in the thread that produced the code, never as a subagent spawned from it — a subagent inherits the framing GLEE exists to be immune to.
- Do not treat GLEE findings as automatically right. It once fabricated a precisely-cited finding. Verify before acting.

---

## Build & CI

- Never revert `version.properties`.
- Always check whether a CI failure or run was Kotlin or NDK.

---

## Companion File

`ARCHITECTURE.md` lives in-repo and holds what shouldn't live in a prompt:

- Module boundaries
- Invariants (5–10 lines)
- Current version
- Decisions, each with its reason

Re-read at thread start. Never recalled.

---

## Documentation

Canonical docs live in [`docs/`](docs/). Start at [`docs/INDEX.md`](docs/INDEX.md).

The previous version of this file indexed those docs with 55 absolute
`file:///home/az/StudioProjects/...` links, which resolved on exactly one
machine and were dead for every other contributor, CI runner and clone. Links
here are relative, always.

The `Dev_Guide/` tree has been removed: it was a fork of `docs/` with the same
section numbering and byte-identical files, and its own introduction declared it
superseded. Anything still worth keeping was already in `docs/`.

## Architecture

The game model is a set of pure Kotlin Multiplatform modules under
[`core/`](core/) — units, table geometry, ball physics, the aim solver and the
projection — with no Android, OpenCV or ARCore types. Run its tests anywhere,
with no SDK:

```
./gradlew -Pcuedetat.coreOnly=true allTests
```

See [`REBUILD_PLAN.md`](REBUILD_PLAN.md) for what the rebuild changed and why.
