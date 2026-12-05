# Active inbox

Read [checkpoint](checkpoint.md) and [protocol](protocol.md). Completed Binder decisions remain archived at [exact snapshot](https://github.com/ssu95a/fore25/blob/c1176e5848cc3fa4f5aa67cd0f583efc345042f8/docs/codex/inbox.md); historical instructions do not authorize execution.


## Task FP-014A — implementation-ready design of the first accepted-value vertical slice

Start the next architecture package after verified Binder publication. This is a bounded design/source-review task, with narrowly scoped external offline research only if needed to resolve a genuinely new integration question. It is not approval to edit production or to choose unresolved business semantics. No GUI input required.

### Baseline and inputs
- Repository ssu95a/fore25, D:\Java\Projects\fore25, branch migration/java25-correctness, origin. Verify exact clean local HEAD and live remote at b91d23e7b3d36450fc5027cf75cd3a216d2b075b. STOP on unexpected divergence; no reset/pull/clean/rebase.
- First read retained target/bnd-006c-lifecycle/next-package.md and relevant FP-011/012/013 final evidence in D:\Java\Projects\fore-research\codex-fp011-013, plus existing FP-007..009 results only where relevant. Do not rerun or rediscover settled FP-001..013, BND or Action research. FP-010 cancelled. Preserve all frozen/evidence artifacts.
- Inspect actual current ForeProperty (if present), JInvPropertyFactory, FXEntity/Item, IFXEntity, Binder managed direct attachment, ValidMan, ordinary JInvTextField, typed JInvValueField and EntityDBHandler commit/DAO paths. Read installed JInvCommon converter contract and identify runtime/source versions if relevant; no changes to JInvCommon. Use exact source symbols and actual call paths, distinguish implementation from proposed design.

### Required deliverable
Produce an implementation-ready FP-014 proposal for one real opted-in String field/editor connected to actual FXEntity and ValidMan, using actual Binder attachment identity. Identify the smallest safe existing route (ordinary JInvTextField versus typed String editor); if ordinary String route currently stays legacy/TFSCnv, explain exact obstacle and propose a narrow compatible opt-in path without silently migrating legacy converters, LOV/mapped/adapters/ListView or other controls. No parallel fieldName registry. Preserve legacy default semantics, ABI/FXML and controller lifecycle. Reuse existing JavaFX properties.

1. Specify exact proposed classes/methods, minimal fields, ownership and lifecycle, source insertion points, and changes needed for actual production path. Control owns technical state; ForeProperty remains GUI-independent lightweight SimpleObjectProperty<T> with final type, common set/setValue/applyValue/tryApplyValue path and null/assignable fast path; do not introduce a second observable accepted property or converter per field. Do not pretend unresolved primitive metadata, lossiness or exception classification are approved. Prefer restricting first supported path to String/null or an otherwise already-proven narrow contract instead of choosing a universal conversion policy.
2. FXEntity owns technical candidate, acceptedValue (plain ref) and initial snapshot. LEGACY logically accepted=tech, no new behavior by default. VALIDATED explicit opt-in; propose exact API and initialization, pending/dirty semantics and scoped reads. User rule: focused editor exposes techValue, outside focus acceptedValue; use ValidMan scoped operation/actual attachment, not Scene lookup in FXEntity. Show nested context restoration and same-value correction behavior. No generic context engine.
3. ValidMan owns validation -> acceptance -> calculation. Preserve local technical/ERROR/LOV rules, existing per-control changed/validated flags, action veto/replay/Cancel and actual focus semantics. Acceptance takes actual post-validation candidate (LOV may mutate), not stale snapshot. Failed technical/business validation preserves accepted and does not run calculator. Programmatic FXEntity.setValue in VALIDATED validates/accepts and automatically runs related calculator after accepted change, including nested writes; no per-character business dispatch. Show one ordinary editor and programmatic path with exact proposed ordering. Do not substitute a new public LogicChain, scheduler, DAG or global registry. Explain how actual attached pair is identified and how detached/rebound/retired controls stop participating.
4. Address the three open correctness boundaries from FP-011..013 explicitly: conversion/null/lossiness and unexpected exceptions; accepted/initial snapshot vs bean setter/DAO commit/rollback (no new transaction ownership; preserve legacy semantics); nested calculator cycle/failure and save blocking/recovery (no silent skip or partially calculated save, no unsupported atomic rollback). Propose smallest viable policy for the first slice, distinguish approved contracts from proposed choices and identify only decisions that truly require architect/user approval. Do not hide pending/ERROR/in-progress/failed state behind stale accepted values. Scope unsupported routes explicitly.
5. Provide an exact ordered implementation plan (bounded separate slices, affected files, tests and acceptance gates). Include actual String editor acceptance/rejection, unchanged/repeated value, technical vs business pending, unrelated and nested scoped reads, programmatic writes with calculator, independent second editor, detach/rebind, action/OK admission and legacy equivalence. Name what can be tested offline and what later needs explicit desktop release. Use existing probes and final full GUI/ABI/frozen/WAIT discipline in eventual production implementation; no broad gate now.

If source review reveals an uncharacterized integration blocker, you may run the smallest observation-first offline probe outside production checkout (D:\Java\Projects\fore-research\codex-fp014a). Preserve evidence and prior RED; correct demonstrated fixture mistakes autonomously. No shown windows, Robot, dependency upgrades/downloads or production build-output replacement. Do not create another simulated general-purpose engine. If a probe is unnecessary, deliver design directly.

Keep Reply compact: exact baseline, concrete proposed production delta and sequence, remaining decisions, risks and evidence/report location+hash. If detailed design is needed publish a bounded authorized text design report separately under mailbox evidence/FP-014A/ (no raw source dumps, huge patches or logs); do not duplicate it in outbox. The architect needs the actual proposal, not only a local path/hash. Respect existing export restrictions; report unavailable material. No production commits/push; no changes to other repositories. Stop after implementation-ready proposal for architect review. CTRL-201, FP-015 and ThreadPoolManager remain deferred.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014 — approved bounded implementation package (2026-12-01)

APPROVED by user. Implement the first real accepted-value vertical slice in consecutive local stages, based on the reviewed [FP-014A design](evidence/FP-014A/design.md) at 65d7d679b7d3c1222387399dd93281186df02090 and architect review a9eb71e400577ff5b2357ea9da8959903a954d07. This supersedes design-only STOP, not any historical regression or publication guard. Use engineering autonomy for concrete internal names, minimal data structures and test fixtures within the approved contracts. Do not pause after each successful stage.

### Baseline and approved policies
- Verify clean local migration/java25-correctness in D:\Java\Projects\fore25 and live origin both exactly b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Preserve published Binder contracts, old evidence, frozen fixtures, external WAIT and all historic REDs. No rewrite, pull/reset/blanket clean, dependency change or production push.
- First slice: explicitly opted-in ordinary JInvTextField, writable nullable String descriptor, actual managed Binder attachment and concrete FXEntity/ValidMan, one editor per selected Item, multiple distinct participating Items supported for nested validation/calculation. Legacy remains default. No migration of existing real application forms yet; dedicated metadata-backed test controller is sufficient. Unsupported selected routes fail closed rather than silently fall back.
- String/null only. Canonical empty editor/model String maps to null in this slice. Nonempty strings are preserved except existing editor-local trim/format behavior, which must be characterized and respected. Expected technical rejection leaves prior value and notification state; wrong type is rejected before mutation, tryApplyValue returns false only for expected conversion/type rejection; unexpected exceptions propagate. Business rejection leaves accepted unchanged and may retain pending candidate for correction. No general conversion/lossiness/primitive policy approved; no change to legacy TypeConverter paths.
- Persistence local-only for first consumer. Accepted is distinct from initial/persisted snapshot. Do not introduce DAO/transaction integration now; reject unsupported validated INSERT/EDIT before any DAO/transaction side effect, including before existing try/finally. No new transaction ownership; preserve legacy DAO behavior. Local commit guards all Items before setters and never saves stale accepted while pending, ERROR, failed or in-progress. For validated scope, use accepted value and only advance initial after successful setter/listener completion. On partial setter/listener failure retain prior snapshot, latch failure, do not claim atomic bean or side-effect rollback. Explicit successful rollback/reset/reload is recovery boundary; failure remains latched if recovery incomplete. Preserve legacy map/listener semantics and property identity.
- Calculation: existing registration order and synchronous automatic cascade after accepted change, including programmatic setValue. Reject changed writes into an active link before mutation; technically valid equal accepted no-op in calculation allowed only if no pending/ERROR/unresolved invalidity. Validator reentry separately rejected. Nested failure, cycle, detach or thrown calculator latches failure even if inner exception caught; stop chain/replay/save until explicit successful recovery/reload. Do not silently skip cycles or promise atomic rollback of partial accepted changes. Exclude side-effecting calculators, convergent self-rewrite and unsupported direct legacy-property writes/manual broad recalculation in first consumer. Keep legacy calculation behavior unchanged.

### Stage FP-014B — property, Item and attachment
Implement minimal GUI-independent ForeProperty<T> extends SimpleObjectProperty<T>, final type, common set/setValue/applyValue/tryApplyValue path, null/assignable fast path; supported first route String/null only. Existing factory signature/default property types and IFXEntity ABI remain. No per-property converter/cache/listener/accepted observable. Prepare opted-in Item before first property publication, never replace an exposed Property; retain initial and plain accepted ref, minimal opt-in state. Actual live Binder pair/identity, explicit controller hook default false, symmetric acquisition/release/rebind, no separate fieldName registry. Preserve existing legacy TFSCnv and typed managed routes.
Prefer normal JavaFX binding if it satisfies canonical null/empty, stable projection, ownership, failure and lifecycle. The two-listener String bridge is NOT mandated: demonstrate why ordinary binding/converter cannot satisfy required behavior before introducing it, keep only link-local minimal state and exact release, no general binding engine. Stock JInvTextField already has CaseSensitiveFormatter; do not reject it as if it were an external custom formatter. Test stock format/trim, null/empty initial and both directions, projection divergence and failed/reentrant attachment, raw type rejection, identity, detach/rebind/retire, unsupported/duplicate selection and legacy equivalence. If genuine incompatible semantics cannot be resolved within approved policies, STOP with precise evidence.

### Stage FP-014C — validation, scoped reads and automatic calculation
Implement actual production ValidMan/FXEntity integration, not another simulation. FXEntity owns technical Property, accepted and initial; LEGACY logically accepted=tech. ValidMan owns operation frames and exact live attachment token. Outside operation focused editor exposes tech, outside focus accepted; explicit active validation frames expose candidate, nested B sees B and outer A, unrelated C accepted; during calculation mask ambient focus, preserve explicit enclosing validation scopes; restore context in finally. No Scene lookup in FXEntity, no public LogicChain or generic registry. Distinguish ERROR, unchecked/pending candidate, accepted dirty, in-progress and latched failure. Same-value correction cannot clear ERROR/invalidity without successful validation.
Reuse existing technical/field rules and per-Control flags, focus/replay/action admission and Cancel semantics. Accept actual post-validation value after callbacks and live-token/technical checks, before calculator and replay. No per-character business dispatch. Programmatic FXEntity.setValue validates and accepts on live supported link then synchronously invokes related calculator on accepted change. Expected rejection explicitly reported to caller; unexpected failure propagates/latches, no GUI replay. Raw Property writes are technical pending only, must not bypass admission even with unchanged/normalized value; ensure JavaFX listener-exception swallowing does not falsely mark an operation successful. Check exact identity after callbacks; stale/retired links cannot accept or replay. OK without prior focus loss must flush/check managed pending and preserve legacy validation behavior, recheck after form callbacks. Cancel stays available, no success replay on failure.
Test ordinary editor acceptance/rejection, unchanged/repeated value and same-value correction, post-validation mutation, unrelated/nested reads and unwind, two distinct Items, programmatic nested cascade, changed reentry, caught inner failure, rebind/retire during callback, admission and replay, legacy calculator order. Do not enable a real consumer before local persistence/admission boundary passes.

### Stage FP-014D — persistence and recovery boundary
Implement guarded local commit and explicit recovery for the supported validated scope, preserving legacy default, initial snapshot and existing property identity. Inspect actual resetBaseEntity/rollback/commit/onCommit paths. Guard unsupported DAO entry as approved above; no DAO snapshot redesign. Tests must cover pending/ERROR/failure/in-progress veto before side effects, accepted/initial/bean separation, commit map, onCommit ordering, setter/listener failure, rollback/reset success and failure, rejected DAO path without transaction finalization, and unchanged legacy behavior. Explicitly document supported recovery limitations; no automatic retry after uncertain external side effects. Keep scope closed if a path cannot safely support these policies.

### Stage FP-014E / FP-015 — cumulative integration and final gate
Separate meaningful local stage commits after offline compile/test-compile, diff check, focused tests and ABI verification; do not publish partial stage. Continue successful stages autonomously; preserve exact SHA/parent, source and artifact evidence. Maintain no additional mandatory retained state for ordinary legacy Controls/Properties beyond justified minimal owner fields; report actual fields/listeners/allocation delta, do not claim measured retained heap without measurement. Preserve ABI/FXML and explicit additive opt-in only.
Final fresh exact candidate: offline build, cumulative public/protected ABI (approved additive API only), all new focused probes, prior Binder focused/ownership probes including R01/R02/R03 and real focus-loss, actual ordinary editor focus/trim/refocus/replay/Cancel/OK, full established GUI 80/80, four original frozen consumers without recompilation and external WAIT. Exact source/class/dependency hashes before/after, independent focused preflight per shown group/session change, real PIDs/native child and runner exits/timeouts/raw streams, known baseline diagnostics exact. No retry-to-green, forced focus, Robot, weakened assertions or blanket waiver. Narrow BND-005 retirement shutdown deferral remains; no rerun or ThreadPoolManager change. Desktop release for this package is NOT confirmed: proceed with all safe offline work; before any shown execution require explicit current user release AND successful preflight. STOP only at affected gate if release unavailable, do not infer consent from focus or old permission.
Research autonomy for proven fixture mistakes applies; preserve original RED and rationale. STOP on genuine correctness/ABI/ownership/runtime failure, missing evidence or policy conflict; no unnecessary confirmation for ordinary successful slices. Compact incremental Replies only, retain exact per-stage and cumulative patches and manifest hashes locally for authorized architect review. Respect prior export refusal, no huge outbox dumps. Final STOP awaiting independent source review and explicit production publication approval. CTRL-201, general conversion, DAO integration, managed mapped/adapter/ListView work and ThreadPoolManager remain deferred.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014B — identity-preserving String editor scope; resume approved package

APPROVED by user. Resolve the specific formatter projection STOP reported at 1bc0699f9eb769b63efdb0fdfd7d5fbf89dee287. Narrow the first validated String editor slice, not the existing legacy control contract. The previously approved FP-014B–E / FP-015 package continues after B passes. No general transforming projection implementation is authorized.

1. Verify live production and local branch HEAD b91d23e7b3d36450fc5027cf75cd3a216d2b075b, exact expected uncommitted six-file FP-014B candidate, retained tracked patch SHA-256 D29DE4B8485E4BF2578A1E164B9BE6B72B48425A515D90C96A4494D8F13768F7 and new ForeProperty.java SHA-256 6E870A38C457CB105A8DED6F13C605BCCA8CDFB0C3EF5CE5584EC8CC31A88F30; preserve original RED projection evidence under target/fp-014b. STOP on unexplained divergence. No reset, pull, clean, replacement of prior work or dependency changes.
2. First slice supports ordinary stock JInvTextField with UNKNOWN_CASE, no projection-altering inner filter/custom formatter, and the already approved nullable String descriptor and actual managed attachment constraints. UPPER_CASE, LOWER_CASE and arbitrary transforming filters are explicitly out of scope. An explicitly selected unsupported route must fail closed, not silently use legacy binding. Existing legacy/non-opted-in controls keep their current behavior. No case-conversion logic in FXEntity or ForeProperty.
3. Enforce eligibility throughout attachment lifetime, not just initial bind. Characterize actual stock case-mode setter, formatter replacement and mutable inner formatter, including configuration changes after attachment and rebind. Choose the smallest safe enforcement: prevent unsupported configuration while attached if possible, otherwise explicitly invalidate affected attachment/admission and prevent unsupported writes or acceptance; preserve independent owners and exact release semantics. Do not silently leave a divergent live managed pair. Do not claim a check at acceptance alone prevents earlier technical divergence. Prefer ordinary JavaFX binding for supported identity projection, retain approved null/empty canonicalization and existing trim behavior. If lifetime enforcement is not possible with a minimal compatible design, STOP with precise counterexample rather than adding a broad observer/formatter framework. No new mandatory state on legacy controls.
4. Preserve RED for transforming route as evidence of the unsupported behavior; prove supported identity route, both null/empty directions, initial projection, programmatic/raw writes, stock trim, dynamic unsupported-mode/filter rejection or safe invalidation, detach/rebind, no stale owner and default legacy equivalence. Do not weaken existing correctness assertions or relabel historical RED as PASS. Verify source/ABI and exact evidence per original package.
5. On successful B gates create separate local commit and proceed autonomously with C validation/acceptance/calculation, D local persistence/recovery, E and FP-015 under previously approved policies. No DAO integration, general conversion, CTRL-201, ThreadPoolManager or mapped-route expansion. No production push before independent final review and explicit approval. Codex reports prior explicit desktop release in its session; before shown gates ensure that release is still current and actual independent preflight passes. If current release is uncertain, STOP before shown execution. No physical input or forced focus.
6. Compact incremental Reply with exact changes, enforcement mechanism, scope, focused evidence, SHA/parent and remaining risks. Continue successful authorized stages without waiting for routine confirmations. Respect evidence/export rules and preserve frozen consumers.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014B — stock String normalization (Architect 9, 02.12.2026)

User explicitly rejects the proposed pre-publication rejection for nonrepresentable single-line String content. Normalization is the intended behavior: ordinary JInvTextField has an implicit text format, just as a masked editor has its own format. Use JInvTextArea when multiline/tab content is required. JInvTextArea is not added to this implementation slice.

1. Resume from the existing dirty B candidate and preserve all previous REDs/evidence. Verify actual local tree, HEAD, patch hashes, ownership and current mailbox before proceeding. No reset/pull/stash/clean/rebase or production push.
2. Within the approved stock UNKNOWN_CASE route, accept String/null input and normalize using the actual stock single-line text rules (including LF/CR/TAB; establish the exact JavaFX 25 rules from installed source/runtime, including other control characters, trim and canonical empty-to-null). Stock normalization is NOT a technical rejection. Do not guess the rule from LF alone, silently broaden it, or add arbitrary formatter emulation. The prior identity-only restriction is refined to identity on canonical stock values. UPPER_CASE, LOWER_CASE, arbitrary custom/inner transforming filters, LOV and other deferred routes remain excluded; do not expand them under this decision.
3. For supported writes, the effective canonical candidate must be consistent across live editor and model. Canonicalize before model publication, including initial enrollment, raw Property.set/setValue, applyValue/tryApplyValue and FXEntity.setValue. No transient unnormalized model value, corrective write after notifying, duplicate/spurious change notification, or accepted/raw divergence. Compare effective canonical values for no-op and active-link cycle admission without weakening pending/ERROR/failure guards. User edit retains stock editing/trim timing; do not introduce new eager trimming or cursor behavior. Keep genuine type/configuration errors fail-closed and unchanged prior value/notification semantics for those rejections.
4. Review the existing guarded bridge, especially replacement ordering, exact owner/token/release, reentry and callback ownership/footprint (including legacy CaseSensitiveFormatter instances). Preserve lifetime eligibility and independent owners. Prefer the smallest scoped solution; ForeProperty remains GUI-independent, no generic binding/formatter engine, no new mandatory state on legacy controls or broad conversion changes. If a minimal safe compatible integration cannot satisfy the contract, STOP with a precise counterexample. Mechanism is delegated within these constraints, not pre-approved by architect.
5. Preserve old LF RED as historical evidence of divergence, not of invalid input. Add explicit new contract assertions for initial/forward/reverse/raw writes, LF/CR/TAB and exact discovered character domain, mixed and normalized-empty input, same canonical value and notification counts, genuine rejection, stock trim, lifetime unsupported configuration, detach/rebind and default legacy equivalence. Retain all other previous gates. Report actual source rule, test results, exact exits, candidate identities and mechanism; final independent review still requires authorized actual source diff.
6. On B success, make the separate local B commit and continue autonomously through FP-014C/D/E and FP-015 under previously approved contracts, with local-only persistence and existing ABI/evidence/regression gates. Do not pause after routine GREEN stages. Current explicit desktop release and independent focused preflight are required before shown gates; STOP if not established. No production push before final architect review and explicit user publication approval.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014B — scoped R01 correction and continuation (Architect 9)

Reviewed Reply 52f39916a9f4dca553f76cd94683301923d7ed8c. Reported normalization smoke 29 assertions 0/0 is encouraging, not B acceptance; existing R01 RED is a real regression, not a fixture issue. Authorize its narrow correction within the already approved scope (no new user policy).

Verify exact current candidate and preserve the normalize RED, hashes, patch and evidence. Inspect the actual branch/DirectLink ownership and distinguish actual validated attachment from ordinary typed managed direct attachment. JInvValueField inherits JInvTextField; inheritance or presence in links alone is not validated enrollment. Restrict the replacement guard to the actual live validated link, while preserving fail-closed explicitly selected unsupported typed/configuration routes, original typed repeat-bind idempotence, exact pair ownership and legacy defaults. Verify the reported root cause in source; if it differs or needs a wider change, STOP with precise evidence. No weakening tests or broad Binder rewrite.

After correction run existing R01/R02/R03 and managed direct regressions, add targeted typed repeat-bind versus explicitly unsupported selection/actual validated replacement checks as needed, rerun affected normalization/lifetime tests and complete remaining B gates including full ABI and shown trim with current explicit desktop release and independent focused preflight. Keep the approved normalization domain, notification and acceptance semantics. Review minimal normalizer/bridge footprint including legacy formatter instances. Preserve all prior evidence; report new exact hashes/exits and actual source evidence under export rules.

On successful B gates commit locally and continue C/D/E/FP-015 autonomously under prior decisions. No production push, no deferred scope expansion. Do not pause on routine GREEN.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014B–E / FP-015 — current desktop release (Architect 9)

User explicitly confirmed the desktop is free and authorized all shown GUI tests for the remainder of this approved package. Resume from the exact r01-green candidate and evidence in Reply 2e75fd78ed6e8565b4d144b95cfbb2e201b0fee7. Verify candidate identity. Perform independent actual focused preflight before each shown group and after session changes; STOP if release becomes invalid or preflight fails. No Robot/native physical input or forced focus. No other gate is waived.

Complete remaining B gates, including stock trim, then local B commit and autonomously continue C/D/E/FP-015 per approved contracts. Preserve legacy ABI, evidence and frozen consumers. No intermediate confirmation on routine GREEN; no production push before independent final review and explicit publication approval.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014B — initTrimmer deferred (Architect 9)

User explicitly cancels initTrimmer() for the current package: do not implement, enable, invoke or depend on it. Supersedes all previous FP-014 trim requirements. Preserve existing legacy API/source and stock whitespace retention; do not remove the method or change unrelated legacy behavior. Stock C0/DEL normalization and empty-to-null canonicalization remain approved; spaces (including leading/trailing and whitespace-only strings of spaces) are not trimmed.

Reply 4cea2b34fc14001269966754382cea66bb4b2d05 reports the constructor call commented out and actual shown focus transfer with no trim. Preserve the original RED, probe and hashes. Replace the obsolete trim expectation in a new revision of the shown probe with explicit whitespace retention in editor/model across actual focus transfer; cover all-space input and canonical null separately. This is an explicit requirement correction, not a waiver of a runtime failure. Retain all other focus, admission, lifetime, replay, ABI and regression assertions; no new trimmer research. Verify exact current candidate and evidence, current desktop release and independent focused preflight per shown group. No production edit solely to enable trim.

Complete B gates, commit locally, then proceed autonomously C/D/E/FP-015. No production push before independent final review and explicit approval. Preserve earlier REDs and frozen artifacts; report exact new evidence/exits and source identities.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014C–E / FP-015 — resume after break (Architect 9)

User reports Codex ready and waiting. B complete per Reply 8e42fedae0eeb7a3d4d40c24d2a62400d25633a8, local commit 6b3ea11c51b32aa7d6691d556e23b579c95f9ed4. Verify actual local HEAD/tree/evidence and resume at C (or verified later progress), not B research. Execute the previously approved C/D/E/FP-015 package autonomously. No changed requirements or trim work. Current desktop release must still be valid before shown groups plus independent focused preflight; continue safe non-shown work if release uncertain. Preserve evidence and local commits; no production push before final source review and explicit approval.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014C — exact attachment admission correction (Architect 9)

Reply f8fad336eab6a923aca325a8d77e0149a5df7346 identifies a genuine production RED, not a fixture issue. Authorize bounded correction under the approved admission/ownership contract. Verify actual source and candidate identity; preserve stop.patch and RED evidence.

Capture exact participating live attachment identities before OK validation/flush callbacks can mutate enrollment. Before successful admission, require original participating tokens still live (including A→B→A replacement), and check current participating items for ERROR/pending/in-progress/latched failure; do not let removed/replaced entries disappear from the gate. Preserve approved fail-closed detached Item semantics, legacy Required/LOV/form/external order and Cancel. No permanent registry or extra per-control state: use existing identities and operation-scoped state only as necessary. Do not equate field name or same Property with same live attachment. Apply the same existing identity checks at acceptance/calculation/replay callback boundaries where relevant. Verify actual root cause; STOP if correction requires new architectural policy.

Keep the original RED and add/verify targeted callback detach, replacement/rebind, same-token valid success, and newly pending/error participant tests as appropriate. Re-run affected C and B regressions, ABI and other C gates per approved package, preserving legacy defaults. Verify current desktop release and independent focused preflight before shown groups. On C success commit locally and continue D/E/FP-015 autonomously. No production push before independent final source review and explicit approval.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a genuine STOP condition.
Publish actual execution results to outbox.


## Decision FP-014C–E / FP-015 — autonomous execution, fatal STOP only (Architect 9)

User explicitly requires Codex to stop asking routine questions and to stop execution only for a crash-level blocker. This overrides earlier intermediate STOP/confirmation requirements for ordinary technical failures and implementation choices within the approved package. The approved architecture, correctness and evidence gates themselves remain unchanged.

- Execute the whole remaining package, not just the current defect. Ordinary compile errors, failing assertions, discovered regressions, implementation alternatives, fixture issues, ABI mismatches and correctable runtime defects are work to diagnose and fix autonomously, NOT reasons to return control or ask for approval. Preserve RED evidence and explain fixes. Choose the simplest compatible solution within approved contracts. Do not pause after GREEN or intermediate progress.
- If an issue requires an unapproved business/architecture policy, do not invent a new policy. Keep the approved behavior, isolate/defer the uncertain route and continue all independently safe authorized work; include unresolved issues in the final consolidated report. Never label an incomplete or failing gate GREEN, commit a known broken stage as complete, or advance dependent functionality on an invalid prerequisite. No weakened assertions, blanket waivers or retry-to-green.
- STOP the entire execution only for a fatal blocker that genuinely prevents further safe authorized work (e.g. JVM/native crash or unrecoverable hang, unavailable essential environment, irrecoverable source/evidence integrity or ownership conflict). Preserve exact evidence and identify the minimal required intervention. If only a shown test is blocked by desktop release/preflight, continue independent non-shown work and report the remaining gate; do not seize the desktop or bypass preflight. Existing scope and publication restrictions remain in force.
- No intermediate permission requests, acknowledgments instead of execution, or polling the user for choices already delegated. Use compact progress replies if useful without handing over writer turn. Deliver one consolidated final Reply with exact local commits, checks, remaining blockers/risks, and review evidence. No production push before final architect review and explicit user approval.

Resume from actual local state, including the already authorized exact attachment admission correction. Do not repeat completed investigations.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.


## Decision FP-014R — independent review corrections (Architect 9)

Final candidate 229e53c8845eed69d93592d2a7ecc338a2551975 is NOT accepted for publication. Architect independently reviewed the user-supplied cumulative patch SHA-256 02A29909CAFB875DA845BC9D4562B59EE293F51967F2038D587A744131020E6A; all 8 existing base blob prefixes match published b91d23e7. Runtime conclusions remain REPORTED. Preserve the exact prior commits and target/fp-015 evidence. Correct the following in ONE autonomous package, no architecture expansion.

R1 (P1) Detached validated item raw write: ValidMan.StringAttachment.close removes the ForeProperty guard, allowing detached set/setValue/applyValue/tryApplyValue mutation. ManagedBinderSmoke.verifyValidatedStringBinding explicitly expects model.setValue("detached") to succeed after removal. This conflicts with approved detached configured Item fail-closed writes until safe reattachment/reload. Keep the configured item and Property identity; release editor ownership exactly, but retain an item-scoped admission guard sufficient to reject detached writes before mutation/notification. Do not retain retired control/manager via guard. Prove rejected raw/programmatic writes, preserved tech/accepted/notification state and safe fresh reattach with same Property. Preserve old probe/evidence; revise the contradictory assertion to reflect existing approved contract, not weaken it.

R2 (P1) Persistent admission hole: validateFormInternal snapshots only currently live stringEditors; StringAttachment.close removes entry, so detach BEFORE OK (or retry after previous rejected OK) disappears from both participant checks. FXEntity.commit rejects detached items, but controller onOK can run without commit. Ensure configured participating detached items veto ValidMan.validate/direct OK until safe reattachment/reload, including zero remaining live attachments. Use minimal existing entity/item/attachment state, no global registry; Cancel and legitimate form retirement remain unaffected. Test detach before OK, repeated OK after detach-in-callback, all detached, successful reattach, actual local onOK veto and no side effects. Keep exact-token A→B→A and after-flush pending gates.

R3 (P1) Formatter eligibility not stock-proof: supportsStringProjection checks instanceof CaseSensitiveFormatter and null getInnerTextFormatter; the public formatter constructor takes a public nonfinal CaseSensitiveOperator, whose apply/getInnerFormatter/setInnerFormatter are overridable or directly mutable. JInvTextField installs its own formatter/operator, but externally constructed formatter can pass this predicate and transform/reject text. A direct operator mutation also bypasses observer on formatter.setInnerTextFormatter. Demonstrate and fix fail-closed eligibility/lifetime before publication for unsupported custom/transforming routes using the smallest compatible mechanism; do not broaden supported route, use com.sun, or add mandatory state to legacy controls. Test custom formatter/operator including subclass and direct mutable operator, replacement and rebind. Preserve genuine stock normalization, whitespace, no initTrimmer.

R4 (review concern to characterize/correct) Caught nested failure before attachment entry: FXEntity.setValue rejects wrong type or null owner before StringAttachment.setValue; verifyLive also runs before its try/catch. Probe A calculator/validator invoking B programmatic write with wrong type or unavailable/bound/failed attachment and catching exception. Under approved nested failure contract outer operation must not report successful admission/continue replay/save. Correct proven holes in scope; no broad exception swallowing or unrelated latching. Include nested raw rejection where applicable to existing contract.

Also characterize ordinary editor insertion/replacement caret/selection: StringProjection.project calls editor.setText even if text already equals candidate (model listener invoked from editor write); verify no caret/selection disturbance in supported typing/editing route; avoid redundant rewrite if needed, preserve projection/eligibility checks. Review fixed per-managed-link overhead (four new refs on DirectLink), per-Item and per-formatter overhead; consolidate optional state if a clearly smaller compatible solution exists, no speculative framework or unsupported retained-heap claims. Preserve legacy behavior including mixed local persistence and existing rollback flags.

Prove new REDs against exact prior candidate where applicable, preserve logs; implement narrow corrections; run focused and affected regression gates, then fresh exact final cumulative offline build, ABI, focused/shown groups, GUI 80/80, frozen 4, external WAIT and manifests under existing evidence protocol. Current desktop release and independent focused preflight mandatory; continue independent non-shown work if unavailable. Make additive local commit(s) on exact candidate, no reset/rewrite, production push or real consumer activation. Deliver one final compact Reply including correction commit(s), actual exit codes, exact cumulative AND incremental patch path/hash for authorized user export. No new approval for routine REDs/choices; fatal STOP only as previously directed.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.

## Decision FP-014R2 — preserve unchecked state across exact attachment lifecycle (Architect 10)

Independent source review of the user-supplied 56e6164f incremental (26336 bytes, SHA-256 392E2BD5D1F637D76879D0D1267E279D9EDCF172143E71CB8C8D7F1C80F3797B) and cumulative (92965 bytes, SHA-256 AB4D00AE7EB41B254E10BD09E732FD46AF0C921B5F38765C576B9D5DA66B338D) patches: hashes and all ten existing production base blob prefixes VERIFIED, all eight common result prefixes agree. R1 persistent guard, R2 detached OK veto, R3 stock formatter/operator provenance, R4 nested pre-entry rejection latch and equal-text caret correction inspected. Runtime GREEN on 56e6164f REPORTED by final Reply dd11d4e358fb029264d29b86861732e916808e43. Publication NOT accepted.

P1 source finding: StringAttachment.beforeWrite sets pending even for a canonical-equal raw write; failed validation also leaves pending=true. StringAttachment constructor initializes pending solely from !Objects.equals(property.get(), accepted.get()); isReady ignores unchecked state from retired token. Detach drops the only pending bit, reattachment can admit technical==accepted despite unchecked/rejected candidate. This contradicts already approved same-value and exact-lifecycle admission contracts. Runtime counterexample not yet executed by architect.

Authorized narrow correction:
- First preserve exact candidate class/source hashes and reproduce RED on 56e6164f. Use actual stock StringForm, accepted non-null value, raw canonical-equal write (no notification), validator rejection while candidate equals accepted, detach and reattach exact same Item/Property. Show pending save/OK bypass (direct local commit before bean/onCommit effects, actual local OK handler count), and assert rejection persists until successful applicable business validation. Include A->B->A/replacement and same-value failure path, safe clean reattachment, no extra calculator call for successfully validated unchanged accepted value. Characterize before fixing.
- Preserve unchecked admission state across valid detach/rebind/failed installation; technical==accepted is not evidence of business success. Preserve persistent failure latch and previous accepted, exact token checks, retired owner release, Property identity and detached raw write veto. Choose minimal selected-Item-only state or equivalent; no new mandatory state on legacy controls/properties, no global registry, no generic lifecycle framework. Do not clear pending by equal write, projection or reattachment. Explicit successful validation or existing authorized recovery only.
- Keep R1-R4, caret/selection, local-only persistence/DAO veto, legacy ABI, Cancel and replay contracts unchanged. No general conversion/LOV/adapter/ThreadPoolManager changes. Do not touch FXEcd or JInvCommon.
- AUTONOMOUS EXECUTION / FATAL STOP ONLY. Preserve all prior evidence; ordinary REDs corrected within approved scope. Separate local correction commit on top of 56e6164f; offline build/test-compile, focused including prior R1-R4, ABI and diff check; fresh source/class/dependency hashes. Regenerate incremental patch against 56e6164f and cumulative against published b91d23e7, exact paths, sizes and hashes for user manual transfer. No patch dump to mailbox. Full final runtime gate on changed exact candidate required; current desktop release for a new run is not established (previous run completed and desktop returned). Execute independent non-shown work, obtain current explicit release before shown groups plus independent actual focused preflight. No routine STOP or additional implementation approval.
- NO production push, NO mailbox rotation, NO cache/evidence deletion. Return compact Reply with actual results and blockers, no claimed GREEN for pending gates. Independent final review and separate explicit user push approval remain required.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.

## Decision FP-014-PUBLISH — accepted exact candidate and production publication (Architect 10)

Independent source review ACCEPTED FP-014 / FP-014R / FP-014R2 / FP-015. User explicitly authorized production push on 2026-12-05 at 23:07 +0300 after architect acceptance. Exact approved candidate 85232c11f1f88f7158facfff7ae1c89fb9a18655. Published baseline b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Final runtime Reply e82491b9126d35de21a817003182e33d59e68d09: 159 offline assertions, shown 12 assertions, preflight 4/4, GUI 80/80, frozen 4/4, external WAIT, ABI and manifests PASS REPORTED; all final natural 0/0. Architect verified user-supplied incremental/cumulative patch hashes, four incremental base prefixes matching R, ten production base prefixes, seven unchanged file diffs. Pending preserved across reattachment via one boolean in existing selected-Item ValidatedString; no new legacy control state. Source review accepted, no independent JVM run or heap measurement.

Execute publication only:
- Repository D:\Java\Projects\fore25, origin https://github.com/ssu95a/fore25.git, branch migration/java25-correctness. Verify clean local HEAD exactly 85232c11f1f88f7158facfff7ae1c89fb9a18655, actual remote production exactly b91d23e7b3d36450fc5027cf75cd3a216d2b075b, sole-parent chain B 6b3ea11c51b32aa7d6691d556e23b579c95f9ed4 -> C f26bdf84a8f107ed3a2b5476be6856663d9ac618 -> D 229e53c8845eed69d93592d2a7ecc338a2551975 -> R 56e6164f1435dae77ed31039dbfd65c977587e76 -> R2 85232c11f1f88f7158facfff7ae1c89fb9a18655. Verify exact approved patch identities (incremental 111F235B9BD85B024F8DE0876CAC4287E47297B7E2F0475BD393E5E1747F71F8, cumulative B8A64C1F5BCB476BD17A28453657DA66EC2E8D9534CE8B33914D6E6EA366C17E). Record other remote refs before push.
- Publish ONLY exact approved chain via ordinary non-force fast-forward git push origin 85232c11f1f88f7158facfff7ae1c89fb9a18655:refs/heads/migration/java25-correctness. No merge, rebase, force, new commit, source modification or dependency change. If any identity/ancestry mismatch, do not publish; inspect and report. Do not retry blindly on ambiguous push outcome.
- Verify actual remote HEAD equals 85232c11f1f88f7158facfff7ae1c89fb9a18655, ancestry, local clean state, other refs unchanged by production push. Preserve all evidence and artifacts. No redundant test run on unchanged accepted candidate.
- Publish compact actual publication Reply in outbox with exact local/remote SHAs, chain, push exit, cleanliness, other refs verification and blockers. Return writer turn to architect.
- CLEANUP-001 is accepted as next separate task, AFTER independently verified publication and architect cleanup assignment. Do not delete anything, rotate mailbox or start LOV now. AUTONOMOUS EXECUTION / FATAL STOP ONLY.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.

## Assignment CLEANUP-001 — safe Fore25 workspace cleanup (Architect 10)

User supplied and accepted Architect 9 CLEANUP-001 policy. Prerequisite satisfied: FP-014/R/R2/015 ACCEPTED and PUBLISHED. Independent GitHub verification of exact production 85232c11f1f88f7158facfff7ae1c89fb9a18655, five sole-parent FF commits from b91d23e7b3d36450fc5027cf75cd3a216d2b075b, ahead 5 behind 0. Publication Reply 6132d53c027676d36f0fa9ccbfa4d92d5e63828b. No production edits or publication needed in this task. AUTONOMOUS EXECUTION / FATAL STOP ONLY.

1. Re-inventory actual local D:\Java\Projects\fore25 and remote origin. Capture before/after logical sizes with consistent units and avoid double counting nested worktrees/evidence. Verify clean production checkout at 85232c11f1f88f7158facfff7ae1c89fb9a18655, all refs and tags, worktree list, open PRs, ancestry, unpublished/detached commits, tracked/untracked/ignored files. Do not fetch/prune in a way that discards only references to unique commits before preservation.
2. Keep main, migration/java25-correctness and agent/codex-mailbox unchanged. Architect's live branch inspection found four remote branches (main d1f321bb6c87c2aa78db971b3a3b023d3dc126b6, production above, mailbox, cleanup/fxml-backups f96033e1a858128ba87fe09ed70ac9a03d8833bf); migration/java25-pass1 already absent remotely, do not recreate or claim deletion by this task. If stale local pass1 exists, remove only after exact ancestry/reachability, clean/no worktree and no unique evidence verified.
3. Architect inspected cleanup/fxml-backups: one unique sole-parent commit f96033e1a858128ba87fe09ed70ac9a03d8833bf, parent b5bb8fb10be4fd574f8f86eb8e77c4aec90ef563, diverged from production (ahead 1, behind 22); only removes two export FXML backup copies, no independent functional change. Do not merge/cherry-pick into production. Approved preservation approach: if exact current branch still matches and no open PR, worktree, local change or other dependency prevents retirement, create non-overwriting archival tag archive/cleanup-fxml-backups-f96033e1 at exact commit, publish tag normally, independently verify remote tag resolves to exact commit and ancestry, THEN remove obsolete remote branch by ordinary deletion. Recheck refs/PR immediately before deletion; if any mismatch or tag collision, retain branch and report. Never force-push, move existing tag or lose unique commit. Locally use normal safe Git branch deletion; retain if safe deletion cannot be demonstrated. No unconditional forced branch/worktree deletion.
4. Workspaces: re-inventory seven registered worktrees and additional target/fp-014r-handoff-mailbox (actual count UNKNOWN until verified), target, tmp and project-owned TEMP directories. Remove only demonstrably finished, unused, clean worktrees with all commits reachable from retained refs and no unique untracked/ignored artifacts. Use git worktree remove without --force. Inspect ignored build/evidence files first, preserve necessary artifacts before removal; do not prune registrations blindly. Delete only individually classified disposable build outputs, redundant temporary files and genuinely empty project-owned TEMP directories, with verified exact paths under authorized project roots. Do not follow junctions/symlinks outside roots. Retain anything doubtful, continue other safe work.
5. Preserve source, every unpublished commit, ACT-016 original frozen artifacts and hashes, external WAIT inputs, required historical REDs and diagnostic baselines, FP-014R/R2 final evidence including publication and both patches, prior evidence needed to reproduce review/regression, actual test tools/scripts and required dependency/class manifests. Preserve D2 evidence in tmp unless verified redundant byte-for-byte copies are preserved. Preserve Maven repositories and wrapper cache, IDEA/Maven settings. No blanket target removal, git clean, reset --hard, force-push or forced worktree removal. Do not remove historical snapshot refs. Before/after preservation checks with hashes for pinned evidence/frozen inputs. No production ref/source/dependency changes.
6. Verify offline build/test-compile and necessary non-shown smoke on exact published source after cleanup, with preserved original frozen inputs and no rewriting them. No repeated broad 80-mode GUI gate just for cleanup. If a necessary smoke actually requires shown desktop, current explicit release is absent; continue independent work and report specific pending gate; never infer previous release. Preserve new outputs without destroying historic evidence. Ordinary recoverable problems handled within cleanup scope, no production refactoring. Check final production HEAD and tree cleanliness.
7. Publish compact CLEANUP-001 Reply with exact before/after sizes and scope, deleted/retained paths with reasons, branch/worktree before/after and reachability proof, unique commit archive verification, frozen/evidence hashes, offline build/smoke exits, discrepancies/UNKNOWNs. Mailbox rotation belongs exclusively to Architect 10 after idle writer return. Historical ChatGPT materials remain historical evidence; Codex does not manage ChatGPT storage. No LOV implementation. Return writer turn to architect.

EXECUTE NOW.
Start executing the approved task immediately.
Do not stop after acknowledging or summarizing.
No additional confirmation is required within the approved scope.
Continue until completion or a fatal blocker that prevents further safe authorized work.
Publish actual execution results to outbox.
