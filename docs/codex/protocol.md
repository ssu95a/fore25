# Architect / Codex mailbox protocol — MAIL-001

Approved by user on 2026-11-30. Scope: mailbox infrastructure only; existing production contracts and STOP conditions unchanged.

## Files and authority
- checkpoint.md: compact architect-reviewed operational state, updated on meaningful review or decision. Use full SHA and provenance VERIFIED / REPORTED / UNKNOWN. Do not use a self-referential commit SHA; record last reviewed evidence SHA and resolve current branch HEAD from Git.
- inbox.md: active package tasks and decisions. Architect appends. Prior commands retained for context are NOT new execution orders. Latest explicit decisions supersede earlier ones within their scope; an unresolved genuine fatal blocker remains until safely resolved or expressly released; routine REDs are not STOPs.
- outbox.md: active package replies. Codex appends. No reprinting history. Intermediate progress replies do not relinquish the writer turn unless explicitly marked STOP or complete.
- archive/index.md: immutable historical package/snapshot references (append-only). Git history is the archive; no copied megabytes. Historical decisions and replies retain their original commits and exact snapshot links. Never rotate active work.
- evidence/: separate, selectively published review material only. Local evidence is retained; a local path/hash is not independent review. Respect any export refusal, access controls and confidentiality; no bypass.

## Read
1. Check production and mailbox HEAD. If mailbox HEAD matches last seen, do not fetch inbox/outbox again. Local execution is UNKNOWN unless reported/verified.
2. If advanced, compare previous and new SHA; check ancestry and changed file list first. Read only new active-task Reply/Decision ranges at exact immutable refs. Filter in functions.exec before displaying tool results; never output complete large mailbox files. Do not repeatedly load unchanged source/patches/logs.
3. For correctness review, inspect changed-file list, then necessary code/patch/evidence at exact candidate. Expand only as needed; do not substitute summaries or hashes for actual review. Report unavailable material as a blocker.
4. Short user updates; maintain checkpoint and prepare handoff before major new stages or context risk. No invented context-window percentages.

## Write / turn ownership
- Architect writes Task/Decision/checkpoint only after Codex has relinquished the turn or explicit coordination establishes no concurrent write. Codex writes Reply during its assigned turn. No simultaneous writers; intermediate Reply alone is not permission to interrupt an active package.
- Before writing, read current mailbox HEAD; construct append/change on that exact base, preserve existing active records. Publish a fast-forward commit only with expected HEAD; no force push, no history rewrite. Unexpected divergence, conflict, failed lease or ambiguous publication = STOP, inspect before any new action. Do not retry blindly.
- Checkpoint changes may accompany an architect decision or review in the same commit. A rotation is permitted only at an agreed idle boundary, after completed package(s), with current active records kept exactly, verified historical links and a single atomic mailbox branch commit. Verify ancestry, path scope, active content and production HEAD afterward.
- Never modify production or a dirty production checkout for mailbox administration. Codex must not pull/reset/rebase/stash/clean the production branch to consume mailbox. Use read-only Git object access or an existing separate mailbox workflow.
- Routine Reply: Task ID, status (PASS/GREEN only for actually satisfied gates; PARTIAL/STOP/DEFERRED as applicable), SHA + parent, changed files, test summary and actual relevant exits, blockers/residual risks, evidence location + hashes. Retain complete raw evidence, source identity and logs locally. Suggested 20–60 lines; extend when needed for correctness. No automatic full patches, matrices, ABI dumps or stacks in outbox. This changes transport only: full diff is still required for final architect review; provide separately through authorized means when requested. Prior exact evidence obligations and STOP/deferral boundaries remain.
- AUTONOMOUS EXECUTION / FATAL STOP ONLY: continue approved work and autonomously diagnose/correct ordinary REDs, compile errors, ABI/runtime regressions and proven fixture errors within approved contracts, preserving original evidence. No routine approvals. New business/architecture policy is not implied; isolate the affected route and continue independent safe work. Stop the entire package only for a fatal blocker preventing further safe authorized work (crash, unrecoverable hang, evidence integrity/ownership conflict, unavailable critical environment). Explicit current desktop release and independent actual focused preflight are required before each shown group and after session change; missing release blocks shown work only, not independent offline work. Final independent review and explicit production push approval remain mandatory. Strict production regression, ABI, ownership, data integrity, actual natural exit, focus-capable independent preflight, frozen artifacts and exact baseline diagnostic gates remain. No retry-to-green, forced focus, blanket waiver or frozen recompile. No production push before final review and explicit approval.

Every NEW execution or continuation decision ends with:
```
EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.
```

## Size and cadence
Targets, not hard truncation limits: checkpoint <=8 KiB; protocol <=12 KiB; inbox/outbox <=32 KiB each. Rotate at completed-package idle boundary; retain active contracts verbatim if larger. No new mailbox software or extra services required.
