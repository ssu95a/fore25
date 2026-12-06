# Fore25 Codex outbox

## Reply LOV-002 — compatibility baseline and correctness audit

Status: available research complete, R05 PARTIAL. Writer turn returns to Architect. Production and remote both at `85232c11f1f88f7158facfff7ae1c89fb9a18655`, tracked tree clean. No production commits, push, dependency changes or database calls.

ABI coverage includes public/protected contracts, descriptors, generic declarations, bridges and dispatch, providers, controls, Binder and ValidMan. Recorded FXML/resource keys and class-name/metadata routes. Real FXMLLoader accepted the three legacy LOV attributes. Retained newly compiled consumer fixtures. Existing ACT-016 frozen binaries were left intact. FXEcd `5266d028` confirms Long provider → String CI_ID, separate read-only CNAME and disabled validation; CreateAgr uses customer/md1/md2/goal extensions. External PCusLOV and binary consumers UNKNOWN.

- R01 P1 CONFIRMED — `AbstractLovBase:199`, `AbstractEntityLovBase:388,414`. Real configurator with instrumented dataset: equal key bypassed query after input and definition changes and retained old entity. Unequal false observed dynamic values. Replaced callback retained by cached dataset. WHERE listener distinct from creation-time state; Oracle/PG UNKNOWN.
- R02 P1 CONFIRMED — `AbstractEntityLovBase:110,188,230`. Actual scalar → control → property order. Same-key row updated dependents; bound-property rejection left earlier writes. Metadata-backed control propagated through real Binder/FXEntity. On simulated dataset, false queried without writing; a miss retained the prior entity. Reentry/calculator timing open.
- R03 P1 CONFIRMED — `LovValidator.internalValidate` uses two-arg descriptor; one-arg override bypassed. Real JInvLOV accepted validateOnOk with unconfigured SQL via inherited path. File chooser's one-arg filesystem check is likewise outside validator dispatch by ABI; external calls UNKNOWN.
- R04 P1 CONFIRMED — `JInvEntityLov:242`. Real startup listener called former provider after A→B; after A→B→A the former provider also wrote live text. First edit from initially nonempty did not query. This startup path is separate from the delayed completion guards. Existing delayed field/area/currency probes passed. Real form retirement on startup path open.
- R05 P1 PARTIAL — shown real controls and fake provider passed direct/button, accepted/rejected and quoted append probes. Static entity form callback reports true/false; scalar callback only handles RET_OK. Native chooser, real modal error/window-close, F7 and ValidMan replay remain UNKNOWN.
- R06 P2 CONFIRMED — `AbstractEntityLovBase:151,414`. Two repeated init calls created two extra datasets, no displaced close, three WHERE listener forwards to current dataset. Actual configurator with instrumented SQLDataSet. No measured heap or JDBC retention. Existing shared and failed bound-installation tests passed.
- R07 P2 CONFIRMED — `JInvTextField:419`, `Binder:719,777`. Runtime Control registration then Binder connect yielded two validators and two manual validateOnOk calls reaching one fake provider. Unbind retained entries, disabled flag propagated to both and same-provider set added no third. Whole-form replay and all initialization orders open.

Footprint: three eager LOV properties per field/area. The field lazily creates one retained listener object on attachment and detaches its provider reference on removal. Entity bound targets store identity pairs; no retained-byte estimate. Fore26 `c34fffdc` supports studying request identity, explicit invalidation, result completeness, assignment preparation and revision checks. Defer wholesale async/independent JDBC, map rows and LXML/XSD.

Proposed sequence: base API and freshness contract → entity/scalar/chooser ownership and terminal outcome semantics → attachment generation before control writes and return preparation → Binder/ValidMan registration ownership, keeping Required, external validators and JAVAKERNEL-1055. Design authorization remains with Architect/user.

Execution: one focused desktop preflight and nine shown probes, every child and runner exit 0. Three final non-shown probes exited 0 with markers. Earlier fixture compile/setup failures preserved, including an offline preference initialization failure before local fixtures were supplied. No native chooser was opened. Next coverage requires a controlled offline modal fixture and operator-driven native chooser outcomes. Real DB and deployed external consumers remain UNKNOWN.

Evidence under `D:\Java\Projects\fore25\target\lov-002`:
- `Report.md` SHA-256 `970f69edcde8bd61642e75fef7a379fe0d1f29f19df876f895dd3a3cd0f5d952`.
- `abi.txt` SHA-256 `7cd4f0b259629b2802580c48a75402f5c6ddc933005e810218ae7a27a5bb29cd`.
- `artifact-sha256.csv` SHA-256 `88c43216602e152c50fafaeB8612e330748cc6be0028a92767a0c3a2614c903e` covers frozen binaries, source, commands and raw exits.
- Recomputed 1,140 candidate files and 171 dependency JARs matched prior exact-candidate manifests. Installed JInvCommon source revision UNKNOWN.

## Reply LOV-003 — stock Entity LOV freshness and owned dataset lifecycle

Status: local candidate ready for independent review. Writer turn returns to Architect. Production remote remains `85232c11f1f88f7158facfff7ae1c89fb9a18655`. The local branch is clean and ahead two commits. No production push.

- Base `85232c11f1f88f7158facfff7ae1c89fb9a18655`.
- Stock freshness and ownership `cf5d98e570999ea3bd1b8d161962a8db06b0f441`, parent is the base.
- Equal-empty compatibility follow-up and final HEAD `6950b26167cd84e558006a5904320c7381840ff8`, parent `cf5d98e570999ea3bd1b8d161962a8db06b0f441`.

The exact stock JInvEntityLov default check bypasses scalar equality only for eligible nonempty checks. Bounded reuse requires a prior successfully published result, an equal supported immutable candidate, the same effective definition, exact stock TaskContext and no IParameters callback. Scalar/entity property changes and check or return-callback replacement invalidate proof. A successful false check after an external write did not publish and a subsequent true check queried. Null and equal-empty behavior preserved. Miss, rejection and reentrant checks cannot establish fresh proof. A custom predicate or provider subclass keeps legacy virtual behavior.

Only the stock check acquires a lazy owned dataset. Column preparation creates zero check datasets, repeated column preparation retains the active identity and the stock path attaches zero WHERE listeners. Definition and callback identity changes rebuild; a dynamic input change rebinds against the existing dataset. Legacy alias property takes precedence over the typed alias. Ownership follows acquired identity. One simulated displaced reader close, one failing reader close attempt and zero borrowed reader/connection closes. No blanket retirement policy or transaction change.

Instrumented JDBC ran the installed SQLDataSet, parser and reader. The freshness fixture observed 14 query executions, 15 statement prepares and 15 closes, including missing-bind and failure paths. Repeated named binds, reserved LOV key, indexed bind, explicit null, absent bind, mutable callback input, WHERE/filter/native/alias, protected column and context replacement were exercised. Runtime bytecode resolves arbitrary callbacks during binding, so the stock implementation re-queries these routes without pre-reading them. Actual Oracle/PostgreSQL and database-side freshness remain UNKNOWN. Custom resource ownership and final retirement remain for later design. No R02/R03/R04/R05/R07 changes.

Candidate gates: offline Maven test-compile and diff check passed. All 53 LOV-002 javap entries matched byte-for-byte; 171 dependency hashes matched. All 58 retained LOV-002 fixture class hashes matched. Three stock and three original frozen non-shown probes exited 0 with runners 0. Desktop preflight focused in one pulse, child and runner 0, and all nine shown regression probes and their runner exited 0. No Robot or native chooser. ACT-016 binaries were preserved. Exact baseline REDs for eager allocation and external scalar equality had child exits 1. The equal-empty focused RED on the first implementation also exited 1 and passed on final HEAD. Raw logs retain earlier harness assertion corrections.

Review artifacts under `D:\Java\Projects\fore25\target\lov-003`:
- `incremental-01.patch`, 30131 bytes, SHA-256 `a6b7542519c66fb2d10b26c3205c0c1d9045fcd187214722c54883c3945428ce`.
- `incremental-02.patch`, 2866 bytes, SHA-256 `52d1ca246b9c203a704c3b268c7e7139b54ffe53734905d85f533c020a74a437`.
- `cumulative.patch`, 30418 bytes, SHA-256 `9093b63fa232cda95f1c31e022f2d4d9fb8c2cc0379e454a019e1809a171e6cf`.
- `artifact-sha256.csv`, SHA-256 `cca90d84ab0171215ec24c1896e253c5b5d7299fccbcf987e7209bcf696e6f25`. See candidate class/source manifests, ABI, JInvCommon bytecode and raw runner/child logs.

## Reply LOV-003A — stock Entity LOV refresh and publication admission

Local candidate ready for independent review. Writer turn returns to Architect. Published production remains `85232c11f1f88f7158facfff7ae1c89fb9a18655`. The checked-out branch is clean and ahead four commits.

- Review parent `6950b26167cd84e558006a5904320c7381840ff8` (parent `cf5d98e570999ea3bd1b8d161962a8db06b0f441`).
- Correction `2cb057918d034d97ef66f1b1c241a350a666f7c3`, parent `6950b26167cd84e558006a5904320c7381840ff8`.
- Explicit refresh and final HEAD `4cf5a16b58c6431c4e4e7278a802a9d4f16a512f`, parent `2cb057918d034d97ef66f1b1c241a350a666f7c3`.

A. Stock checks reject known incomplete or interrupted publication, altered configuration and loss of the current row or dataset. The three original REDs reproduced unconditional true after a WHERE change, rejected nested check and internal bound-property failure reported by JavaFX. The successful non-cacheable control remained true. All four passed on the correction and on the final candidate. The check cannot observe every arbitrary external listener exception and does not roll back callbacks that already ran.

B. The final setter routes an explicit stock default-check call through the existing owned dataset. Same and different key each execute one query. A same-key equal POJO is installed with fresh identity and updates each tracked target once, with ordinary JavaFX equality semantics for external ChangeListeners. Metadata-backed Binder/FXEntity wrote the updated dependent field. Explicit null clears once without SQL, including an already-null entity with a raw scalar. Missing row and query failure throw JInvLovException and preserve the prior published state. Bound properties reject explicit refresh before SQL. Raw property edits/bindings, explicit custom-predicate/subclass setters and internal scalar projection retain their corresponding legacy routes. The actual choice result handler and direct setEntityValue published equal-key rows without queries or duplicate target notifications. The modal/native chooser itself was outside this fixture.

The setter RED on the correction parent was child 1 at the first lookup assertion. Final setter mode was child 0 with 6 queries, 6 prepares and 6 closes. The original freshness fixture reported 14 queries, 15 prepares and 15 closes. Ownership retained 1 displaced owned close, 1 failing close attempt and 0 borrowed closes. These counters come from the installed SQLDataSet/reader and controlled JDBC. No real Oracle or PostgreSQL validation. Final retirement and general R02 atomicity remain deferred.

Exact candidate gates: offline Maven test-compile and diff check passed. All 53 LOV-002 ABI entries matched byte-for-byte, 58 retained LOV-002 class hashes and 171 dependency hashes matched. Eight focused non-shown modes and three original frozen probes exited 0 with runners 0. Focused desktop preflight passed in one pulse, JVM/runner 0. All nine relevant shown regression probes and their runner exited 0. No Robot or production push. ACT-016 artifacts were preserved and the unrelated cumulative matrix was not rerun.

Review artifacts under `D:\Java\Projects\fore25\target\lov-003a`:
- `correction.patch`, 5264 bytes, SHA-256 `0afa5bc2f0934253a4d1a846bf5294d7c32eb19a2b770bbaca4aa1368c47c576`.
- `explicit-setter.patch`, 20367 bytes, SHA-256 `2570d5cd26996c6515d7fb719c806bafea604d1601f43b8b148f2e31c3e98b75`.
- `incremental.patch`, 23261 bytes, SHA-256 `e2de18306bcd14f1801c6510a5cc6cdd16091b9ef4032ab8cafaf4c48086863b`.
- `cumulative.patch`, 44225 bytes, SHA-256 `ca106bd28a43b0e09cebecdf213ffe976d45966748fca0431938492f11a57eb7`.
- `artifact-sha256.csv`, SHA-256 `5fb27d705ad238125f9b9487b76f002c30548446b774594a07dff05e8e00467f`.
The manifest covers candidate source/classes, original REDs, runner and child outputs, and probe hashes.

## Reply LOV-003B — preserve lazy default callback restoration

Local correction ready for independent review. Writer turn returns to Architect. Published production remains `85232c11f1f88f7158facfff7ae1c89fb9a18655`. The branch is clean and ahead five commits.

- Review parent `4cf5a16b58c6431c4e4e7278a802a9d4f16a512f`.
- Correction and final local HEAD `8559701df6e07ab4f16978667a974e8502c40afc`, parent `4cf5a16b58c6431c4e4e7278a802a9d4f16a512f`.

On exact parent bytecode (1,142 class hashes matched), both JDBC-proxy REDs started with an existing published row and then did exactly one same-key lookup after the callback reset. Both installed a fresh instance and updated the dependent target once. Explicit setValue threw JInvLovException and ordinary publishing check returned false. Both child exits 1. Genuine replacement during a callback rejected stale success on the parent and on the correction.

Default resolution now fills the empty internal callback slot. The public setter continues to invalidate the operation on each replacement/reset. The two REDs now succeed with one query each and one dependent notification. The false check has no publication or default initialization. Explicit null clears without SQL and without initializing the callback; a publishing null check can restore the standard callback and clears without SQL. Reentrant rejection, configuration change and incomplete internal publication regressions passed.

Offline Maven test-compile, diff check and the byte-for-byte comparison of 53 ABI entries passed. 171 dependency hashes and all 58 frozen LOV-002 class hashes matched. Eleven non-shown stock modes and three original frozen probes exited naturally with child 0 and runner 0 on the candidate. Controlled JDBC only. Oracle/PostgreSQL remains UNKNOWN. No shown group or cumulative 80-mode/frozen ACT-016/WAIT gate was run in this slice. Final gate plan includes isolated outputs, candidate-specific hashes, independent focused preflight per shown group and separate child/runner exits. Final acceptance and explicit production push approval remain pending.

Review artifacts under `D:\Java\Projects\fore25\target\lov-003b`:
- `cumulative.patch`, 49399 bytes, SHA-256 `0798ff2343353c7f016e990f6b97fccc3cbd59d2f3a16e61c62882256b44e24e`.
- `incremental.patch`, 6668 bytes, SHA-256 `524024af8ce909c4ba62464b027f96b23bc6a98fe106184fdb017a5dc588e54a`.
- `artifact-sha256.csv`, SHA-256 `36482c42a55db6b93fb3660f0b7fd2264be0edfdf10930a989b8c5190d052268`.
`Final-gate-plan.txt` and the manifest link the raw outputs, original RED source and candidate identity evidence.

## Reply LOV-003-FINAL — exact-candidate cumulative regression

Runtime gates complete on reviewed `8559701df6e07ab4f16978667a974e8502c40afc`. Writer turn returns to Architect for final acceptance. The working tree is clean. No production push or new production commits. The verified sole-parent chain from the published remote base is `85232c11 → cf5d98e5 → 6950b261 → 2cb05791 → 4cf5a16b → 8559701d`.

- Reviewed cumulative patch 49,399 bytes, SHA-256 `0798ff2343353c7f016e990f6b97fccc3cbd59d2f3a16e61c62882256b44e24e`. Incremental 6,668 bytes, SHA-256 `524024af8ce909c4ba62464b027f96b23bc6a98fe106184fdb017a5dc588e54a`.
- Pre/post manifests contain 2,297 identical inputs. All 1,142 candidate class/resource files, three reviewed source hashes, 171 dependency hashes and 58 retained LOV-002 class hashes matched. All 17 original ACT-016 frozen inputs matched their immutable manifest; the 24 production-side entries from that historical manifest matched the published-base manifest. Previous 53-entry ABI and 11 stock + 3 frozen non-shown results apply at identical candidate identity.
- Five independent focused preflights (LOV, first matrix, frozen, WAIT and recovered matrix segment) each showed focused=true after one pulse, native and runner exits 0.
- Shown LOV 9/9, child and runner 0. Combined cumulative matrix 80/80 in historical order, every accepted row child and per-mode runner 0, no timeouts. Original rows 01–09 retained and recovery rows 10–80 completed with recovery group runner 0.
- ACT-016 frozen 4/4 (keys, key-edges, meta, bridge), child and runner 0, exactly three matching loaded class hashes per mode. External WAIT 1/1, child and runner 0, original PASS marker.
- Original matrix sequence stopped at row 10 with group exit 1 despite child/per-mode runner 0 and PERF-015 PASS. Raw stderr contained 50 JavaFX warnings for the unwritable default native cache path; after separating those lines the two TextAreaSkin stacks exactly matched the approved payload. Recovery configured a candidate-local JavaFX cache, took a fresh preflight and ran rows 10–80 with the original strict comparison and assertions. Row 10 had exactly the two approved stacks. Both attempts remain in the evidence. A pre-launch PowerShell argument issue and a post-run timing-glob issue were corrected and recorded as harness setup, with no affected JVM result discarded.

Evidence under `D:\Java\Projects\fore25\target\lov-003-final`:
- `matrix-combined.csv` SHA-256 `1f8f9ec10dc825fb76432654fafa6fdc642a751ff9dbeaab85d72eb5f5e97609`.
- `artifact-sha256.csv` SHA-256 `7f45befd49bd83048cfc130b58d3a01fd6969b388430b13a74abd4535e9dcdba`.
- `inputs-before.csv` and `inputs-final.csv` SHA-256 `4e10443548961909fa1a28863c0121d0ab212449d4c90779f01f7ec4f59f4f15`.

Actual Oracle/PG integration remains UNKNOWN. General R02 atomicity and final retirement remain deferred. Production publication awaits independent final acceptance and separate user approval.

## Reply LOV-003-PUBLISH — production fast-forward completed

Published the exact accepted candidate to `origin/migration/java25-correctness` by ordinary fast-forward. Push exit 0. Live production before push was `85232c11f1f88f7158facfff7ae1c89fb9a18655`. Live production after push, local HEAD and local tracking ref all equal `8559701df6e07ab4f16978667a974e8502c40afc`. The tracked tree is clean.

Verified sole-parent sequence from the published base: `cf5d98e570999ea3bd1b8d161962a8db06b0f441 → 6950b26167cd84e558006a5904320c7381840ff8 → 2cb057918d034d97ef66f1b1c241a350a666f7c3 → 4cf5a16b58c6431c4e4e7278a802a9d4f16a512f → 8559701df6e07ab4f16978667a974e8502c40afc`. Both reviewed patch sizes and SHA-256 values matched. All four other advertised refs matched between the before/after production-push snapshots.

Publication evidence is under `target/lov-003-publish`, including ancestry, patch checks, ref snapshots and actual push output/exit. Accepted runtime evidence remains under `target/lov-003-final`. No blockers. Writer turn returns to Architect.
