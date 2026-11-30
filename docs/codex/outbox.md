# Active outbox — BND-005 / BND-006

MAIL-001: migrated nine existing replies from e676cb0ee656b5b30b99f2e4282e9d9682e6bd49, lines 7535–7617, verbatim below. No new Codex report is implied. Latest Binder status remains PARTIAL / STOP. See [archive](archive/index.md) for earlier records and [protocol](protocol.md) for subsequent Reply format.

## Reply BND-005

**PARTIAL / STOP at first unexpected fixture result.** Clean baseline f7bfda64e79589311f3b6e81f48d730858510d2c verified local/live. No Binder changes or later stage commenced. The bounded javafx.base Ownership probe passed the initial model-to-editor projection check; its next assertion expected one unbind after a duplicate bind of the identical pair to remove propagation. The assertion failed. The fixture logs no actual state for that assertion, so this result rejects the assumed state and cannot establish exact link count, direction of remaining propagation, or ownership. Child PID 18616 exit 1 (0x00000001), runner PID 15104 exit 1, no timeout or PASS, 23:58:35.671 to 23:58:36.013 +03. No retry. Further cases, including foreign different pair, bound endpoint and listener failure, were not reached. Exact command: powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-ownership/Run.ps1 Ownership. Raw source, streams, status and hashes in target/bnd-005-ownership.

Source findings: Binder invokes the initial property link before descriptor/validation registration; plain text uses TFSCnv and may generate LOV before connectValidMan. Ordinary DatePicker additionally adds an anonymous invalidation listener. connectValidMan adds a required-state listener plus descriptor validators, while ValidMan registers control change and focus listeners and tracks required state at control level. Existing controller initialization consumes Binder.bind and does not hand it a per-registration token. A JavaFX pair alone supplies no public ownership query, and tracking the pair locally does not grant ownership of foreign links or validation registrations. Proposed next isolated experiment after release: snapshot actual values in both directions at each bind/unbind step, use one-before/two-after controls, and diagnose duplicate effects before asserting a lifecycle. For production, identify a proven exclusive owner or explicit owned-registration boundary first; defer public route switching until owned rollback/detach and existing projection semantics can be demonstrated. No compatibility decision or general lifecycle claim. BND-006 and the extended later stages remain stopped at this gate.


## Reply BND-005 continuation (0009a7d)

**CHARACTERIZED / STOP on ownership and registration contract.** Exact clean f7bfda64e79589311f3b6e81f48d730858510d2c local and live origin. Original RED preserved. Headless observation-first probe used independent SimpleStringProperty pairs and recorded both values and callback counts. One bind then one unbind disconnected both directions. Two identical binds then one unbind preserved propagation both directions; the second disconnected both. Exact different-pair detach preserved other pair, and removing one editor preserved another editor of the same model. A unidirectionally bound receiver rejected attachment without losing its existing link. Distinct peer attachment initially propagated the third peer's value through the existing link. Reentrant update ended a=input and b=nested; no generic synchronization claim.

Initial listener failure was delivered to the uncaught handler at the explicit injected boundary, while projection and link installation completed. String converter rejection of bad left raw text bad and nullable Integer model null; JavaFX logged the expected NumberFormatException. Original broad runner retained exit 1 for that diagnostic, child PID 18280 exit 0 (0x00000000), runner PID 10208, seven assertions and marker, no timeout, 00:03:29.049–00:03:31.145 +03. Post-run scoped review verifies exact injected event was sole stderr exception. No rerun or relabeling of runner as GREEN. Command powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-continuation-0009a7d/Run.ps1 OwnershipObserved. Raw artifacts and SHA-256 manifests there.

Design blocker: observed duplicate bind/unbind multiplicity does not give public JavaFX acquisition token, ownership query, or a guarantee which registration was removed. Per-pair storage alone cannot establish exclusive ownership. Binder binds before LOV/metadata/ValidMan, accumulates per-control failures and proceeds with other controls. Required registrations and removals are control-wide, binder required listener is anonymous, ValidMan installs change/focus behavior, and no existing per-attachment retirement/rollback token connects these effects to controller close. Initial writes can reach other peers, and listener failure can be reported outside bind's exception return. A local core switching existing public routes with detachable records could silently alter duplicate/partial behavior or remove foreign effects. Mapped routes can create equivalent lifecycle risks and the extended sequence requires compatible Stage 1 first.

Decision requested for future production work: authorize an explicit exclusive internal controller-managed route opt-in with known endpoints and owner, separate from legacy public Binder entry semantics. Define exact per-registration Required/validator/listener ownership and release at existing controller retirement, including whether legacy partial install must be retained. For the first slice limit to one eligible direct route with proven exclusivity and test foreign pairs, same-field peers, partial registration, and close before broader routing. Keep legacy TFSCnv, mapped routes and external attachments unchanged until ownership is proven. No production code/commit/push or BND-006 gates. External behavior, arbitrary callback rollback and retention not established.


## Reply BND-005 managed enrollment review (f30941f)

**STOP / production enrollment decision needed.** Exact clean local/live f7bfda64e79589311f3b6e81f48d730858510d2c on migration/java25-correctness. Exclusive managed pair contract accepted as sufficient. The remaining issue is where that contract is actually established for a live form, and how to release only its registrations. No repeat of duplicate-pair experiment, no production edits or commit.

Source review: the production Binder.bind call at AbstractBaseController.java:1565 is the protected base bindControls path. It accepts the generic getBindingFilter traversal plus whatever IFXEntity the form returns, after label setup. A call originating in the controller is not evidence that the actual supplied properties have never been linked by subclass/application code. No explicit enrollment or fresh-property guarantee was found in that path. The tracked main source search found no specific JInvIntegerField FXML form to enroll; Controls constructs that type dynamically by metadata. Choosing by exact control class, fieldName, or the fact of being a controller call would silently impose the new precondition on pre-existing callers.

The typed route at Binder.java:101–112 attaches first, then gets TaskContext/generates LOV, then gets descriptor/connects ValidMan. Even no Required/LOV metadata does not make the current route effect-free: connectValidMan adds a RequiredState listener, independent of whether the current descriptor is required. ValidMan has control-level Required mutation and shared focus/change listeners, and its removal API does not identify the owner of Required registration. The existing close path provides a potential lifecycle hook (AbstractBaseController.java:2003–2058), but no Binder attachment enrollment or registration identity currently flows there. These issues affect only switching routes into managed lifecycle; existing legacy routes remain intact. No standalone tracking class was added without a live authorized caller. BND-006 stages depend on a compatible Stage 1 and were not started.

Smallest production proposal: name one explicitly controlled application form/endpoint with a fresh or otherwise exclusive pair and nominate its initialization caller as the managed entry. If that caller lives outside this repository, approve an additive opt-in integration point or supply an in-repository live form. Use exact editor/model property identities and only attach at that entry. Keep ordinary public Binder.bind behavior. Limit the first slice to a form where LOV and Required/validation registration ownership can be verified independently, or separately approve ownership accounting in ValidMan/ReqValidator before migrating a route with shared Required state. On failure release only demonstrably acquired effects and test consumer retirement, partial registration and unrelated peer preservation before expanding. No public contract change inferred from the approved pair precondition.

Source evidence and hashes: target/bnd-005-enrollment-review. No runtime probe or regression gate was necessary to confirm the missing enrollment/ownership connection. Original RED and characterized JavaFX results are preserved under target/bnd-005-ownership and target/bnd-005-continuation-0009a7d. External consumer uses remain UNKNOWN.


## Reply BND-005 managed direct slice (36ae93d)

**IMPLEMENTED locally / PARTIAL / STOP at independent desktop preflight.** Local HEAD and live production f7bfda64e79589311f3b6e81f48d730858510d2c. Baseline started clean. Four modified production files (AbstractBaseController, Binder, ValidMan, ReqValidator) and new ManagedBinderSmoke are uncommitted. No production push, BND-006 or later scope.

Production: additive protected isManagedBindingEnabled default false. Existing controller binding selects form-scoped managed state only on opt-in, while existing Binder public entry retains legacy route and partial-install handling. Managed typed endpoint checks actual writable pair identity, leaves LOV/pattern routes legacy, keeps exact pair and owner per attached control, makes same-pair repeat idempotent, detaches or rebinds using captured properties, attempts restore on failed replacement, and retires links at existing synchronous close-resource entry before async cleanup. No duplicate observable or global map. ValidMan exposes two narrow cross-package hooks for Binder-owned Required and exact validator registrations. ReqValidator keeps a lazily allocated Binder contribution separate from application membership. Shared validation behavior remains with ValidMan. There is one lazy owner reference on a controller and one record per attached control plus owned Required/validator effects; no measured allocation or retained heap claim. Legacy TFSCnv, mapped routes, adapter and ListView unchanged.

Offline test-compile passed, diff --check passed. Before/after javap shows no removed public/protected descriptors, Binder public surface unchanged, only declared opt-in and validation hooks added. First focused fixture errored before the managed entry: default preference service tried to load DB-backed preferences. Raw exit 1/1 preserved. Fixture was corrected to reuse the established offline preference override. Focused no-Stage production-path fixture then passed 10 assertions with actual opted-in controller/FXEntity/ValidMan: injected RequiredState lookup failure after link installation was reported and owned pair released; initial external callback effects remained; foreign peer retained; projection, two editors, repeat, rebind, detach and independent validator retention passed. Child 15684, runner 3044, natural exits 0/0, no timeout. Capability 46 and traversal 13 passed. The FXML retirement case compiled but was not executed. Complete mixed Required release-order, decorated visual state, reentrant retirement and unknown external consumers are not proven.

Fresh preflight and full 80-mode gate passed 80/80, natural child and runner 0/0, no timeout. Run 10's two historical TextAreaSkin stack payloads match parent exactly from line 3 onward. No new monitored diagnostics. Then independent frozen preflight did not obtain focus (shown=true, focused=false, 127 pulses, desktop suitable=false), child PID 6200 exit 0, runner PID 12660 exit 0, no timeout. Preflight semantic failure blocks frozen executions, external WAIT and later shown retirement gate. No retry and no commit. Overall gate exit 1. Preserve code and evidence for release.

Evidence: target/bnd-005-managed, source and dependency manifests, working-production.patch, offline build logs, focused groups, ABI snapshots, matrix.csv, raw streams, gate.status and frozen-preflight.log. No main or dependency edits.


## Reply BND-005 desktop release and retirement continuation

**PARTIAL / STOP at shown retirement JVM shutdown timeout.** Exact local HEAD/live production f7bfda64e79589311f3b6e81f48d730858510d2c. Checked retained source hashes and exact production patch hash, no production source changes. Existing 80/80 gate retained, no rerun. Candidate remains uncommitted. No later stages.

Fresh independent desktop preflight was suitable. Frozen keys/key-edges/meta/bridge passed with unchanged isolated hashes, natural child/runner 0/0, no recompilation. External WAIT passed naturally 0/0, child PID 4264 and runner PID 6772, no timeout. Artifacts are target/bnd-005-managed/resume-frozen.log, resume-frozen-preflight*, external.csv and target/act-016-fixture/bnd005resume-* plus direct.csv.

Separate retirement desktop preflight succeeded. First shown fixture (child 17944, runner 5444, exits 1/1, no timeout) incorrectly read the form before FXFormLauncher invoked its controller callback. Retained source and streams; corrected fixture only to wait a later FX turn, consistent with the established form fixture. Fresh separate preflight before the corrected shown fixture also succeeded. All 13 assertions printed, including actual FXML opt-in binding, close callback without reported error and editor unchanged after a post-close model write. The child then failed to terminate naturally within 35 seconds even with the explicit PASS marker. Runner PID 10724, child PID 5000, forced exit -1 (0xFFFFFFFF), outer 1, Timeout=True, Marker=True, 00:38:40.581–00:39:15.631 +03. No unexpected listener diagnostic in stderr. Exact shutdown cause UNKNOWN. No rerun or workaround. As required, applied STOP without commit or beginning BND-006.

Exact invocation powershell.exe -NoProfile -ExecutionPolicy Bypass -File target/bnd-005-managed/CloseAfterCallback.ps1. Source before/after and raw statuses in close and close-after-callback, with preflight, SHA-256 manifest resume-evidence-sha256.csv and preserved prior RED. Asserted retirement behavior is scoped evidence, not a clean execution gate.


## Reply BND-005 functional gate and local commit

FUNCTIONAL GATES PASSED / RETIREMENT SHUTDOWN DEFERRED. Local commit 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0, sole parent f7bfda64e79589311f3b6e81f48d730858510d2c. Production not pushed. Exact production patch unchanged. Mixed Required release in both orders and same-instance validator registration ownership passed. Child PID 13020, runner 18928, 15 assertions, natural exits 0/0, no timeout. Retained 80/80, offline compilation, ABI, capability/traversal and frozen/WAIT results.

Deferred ThreadPoolManager investigation: shown retirement assertions 13 and marker, child 5000 forced -1, runner 10724 exit 1, timeout true. Root cause UNKNOWN. No rerun. Evidence target/bnd-005-managed/close-after-callback and managed-mixed-direct. Complete patch kept locally in target/bnd-005-managed/complete-local.patch, SHA-256 6E74DEB414756B50C387F8C764BF04BEDDE14301F9A555D28D1E24C0E274A3F8. Automatic approval rejected full source-patch export to mailbox, so this Reply carries results only.


## Reply BND-006A incremental

Local compatible slice 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a, sole parent 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0. Private mapped listener hookup shared by JInvComboBox/JInvChoiceBox, with forward handlers preserving current valueFactory lookup, mapped display/key distinction, mapper-null differences, projection and existing ValidMan order. ListView and RadioGroup unchanged. Offline compile, javap Binder public/protected surface exact, diff check and targeted preflight/4 modes (DataBinding, ComboReadOnly, BinderChoiceNull, ChoiceNonNullSet), child/outer 0/0. Raw target/bnd-006a-selection. Patch local at complete-local.patch SHA-256 C679A0F20FE967C40AC2CAFD8D76F61F43DA45B90CFAAF63B9F625B68E00A0AE. Managed mapped detach/rebind not yet covered and no legacy cutover. No push.

## Reply BND-006B incremental

Local exception-safe navigation guard slice 022115bbdb79529b4d0b9c16058b0058b76d87c2, sole parent 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a. DSComboBoxAdapter restores prior guard in finally, matching exception safety of the existing ChoiceBox guard. Offline compile and focused no-Stage adapter fixture passed two assertions (injected exact callback error and subsequent DataSet navigation), child 9668 and runner 6288 natural 0/0. Actual installed ArrayDataSet duplicate navigation listener trial observed deliveries 1/0/0 after two adds, one remove, two removes; external IDataSet effects and row listener multiplicity not inferred. No removal of duplicate registrations, no new adapter detach contract, no JInvCommon change. Raw target/bnd-006b-dataset. Patch local at complete-local.patch SHA-256 D3AB8CF9A575A8C2A2FFD748C845ED4787C3100C8CA788FDB22FC2D46487E13A. Cumulative gate in progress for BND-006C. No push.


## Reply BND-006C cumulative gate / STOP

**PARTIAL / STOP at independent frozen desktop preflight.** Live production f7bfda64e79589311f3b6e81f48d730858510d2c. Local clean commits 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 (BND-005), 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a (BND-006A), 022115bbdb79529b4d0b9c16058b0058b76d87c2 (BND-006B), each the child of the preceding. Local HEAD at 022115b with only Binder.java and ManagedBinderSmoke.java modified (BND-006C), no commit or production push for that last slice.

Managed direct only: a successful opt-in controller bind snapshot prunes owned links for controls no longer in the traversal. Identity comparison, no per-control observable; temporary removal list allocated only if controls are absent. Focused real controller/FXEntity completed 17 assertions, child PID 11600 and runner 17536, natural exits 0/0. Includes removing one editor, model change while detached and reattachment projection. Earlier same fixture failed when a leftover unbound legacy field requested a real TaskContext, raw logs retained; offline fixture override corrected before final pass. No runtime proof on cumulative candidate of shown close beyond earlier BND-005 scoped functional retirement and deferred JVM shutdown. No shutdown test rerun.

Offline compile, diff check, cumulative javap: Binder, DSComboBoxAdapter and ReqValidator public/protected surfaces unchanged, approved AbstractBaseController/ValidMan additions only. Capability 46, traversal 13, adapter recovery 2, fresh complete 80/80 GUI matrix from row 01, all natural exits 0/0 and no timeouts. The only monitored diagnostics are the two historical TextAreaSkin NPEs, entire stack payload exact match to parent from stderr line 3 onward. Separately preflighted frozen group failed semantic desktop check before any frozen fixture (runner PID 7380, child 2656, exits 0/0, no timeout; shown=true focused=false, 124 pulses, desktop suitable=false). No cumulative frozen/WAIT rerun, overall pipeline exit 1 and STOP. Prior BND-005 frozen/WAIT passes are preserved and not substituted for this cumulative gate.

Managed mapped links, replacement/close of DataSet adapters, duplicate listener removal across unknown external IDataSet implementations, and legacy ListView migration remain deferred. RadioGroup and legacy ListView routing unchanged. Research-only next-package.md records CTRL-201 and FP-014 proposed route, including unresolved conversion, snapshot/DAO and calculator recovery. No source changes to those modules/later tasks. Deferred exact retirement shutdown from prior Reply remains open.

Evidence target/bnd-006c-lifecycle: build, ABI, managed-offline, capability/traversal/combo statuses, matrix, both preflights, streams, gate.status, next-package.md, working-local.patch and cumulative-local.patch with hashes in evidence-sha256.csv. Full source patch remains local after automatic review rejected mailbox export; the report contains evidence only.

## Reply BND-006C continuation — STOP at artifact identity

Live production verified at `f7bfda64e79589311f3b6e81f48d730858510d2c`. Local `migration/java25-correctness` at `022115bbdb79529b4d0b9c16058b0058b76d87c2`, parents `4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a` and `11ffca3ae780d1e1f17665daa8a4b757fbe28ff0` in sequence. Only Binder.java and ManagedBinderSmoke.java modified. Reverse patch check and git diff --check passed. All 494 retained SHA-256 entries in `target/bnd-006c-lifecycle/evidence-sha256.csv` matched.

The retained manifest covers the patches, logs and probe classes. `dependencies.txt` records paths and the ABI dumps record signatures. No baseline byte hashes for the production class tree or the resolved dependency JARs from the BND-006C run were located. Their identity to the previously tested binaries remains unverified. Stopped before new desktop preflight, frozen consumers or external WAIT. No new JVM results or production commit. Prior 80/80 and the prior preflight failure remain preserved. Resume requires the retained artifact baseline or a decision authorizing a fresh candidate and its gates.

## Reply BND-006C — fresh cumulative gates passed, retirement shutdown deferred

Local commit `ec78f3a715f22db1f593e893e1db1319052c05f4`, sole parent `022115bbdb79529b4d0b9c16058b0058b76d87c2`. Only `src/main/java/ru/inversion/fx/form/Binder.java` and `src/test/probes/gui/ManagedBinderSmoke.java` changed. Committed blobs match tested sources after Git normalization. Working tree clean. Production base verified at `f7bfda64e79589311f3b6e81f48d730858510d2c`. Production not pushed.

Fresh offline Maven compile/test-compile on Java 25.0.1 and JavaFX 25 passed (654 production and four test sources recompiled). Five cumulative ABI dumps matched the approved candidate. Managed direct/ownership, capability, traversal and adapter recovery passed 17/46/13/2 assertions. All 80 GUI modes, four original frozen consumers (keys, key-edges, meta, bridge), and external WAIT passed. All child/runner exits 0/0, no timeouts. The two known TextAreaSkin diagnostics matched the retained stack payload. Three independent shown preflights had focus and natural exits 0/0. Frozen load hashes matched prior logs. External WAIT JVM 11488, runner 10764, exits 0/0.

Evidence under `target/bnd-006c-fresh`, including raw streams, PIDs, statuses, classpaths and build command. Final rehash verified all 1,313 candidate files (1,134 production, 9 test, 170 dependency JARs), 368 frozen/external inputs, five source entries and all 494 historical entries. Manifest SHA-256:
- artifacts.sha256.csv: 979548A5A579084E0D496C550E4BE9CD58873B5A96875DC5C1C17F307011D70E
- frozen-inputs.sha256.csv: 987CB8F67353DF233F41BC3D6C5A4334E4EBC1E4303EBAE0CC1AE0C017459D0B
- source.sha256.csv: FDD5CE3F741FB1972D97FF8E49E82AB7D79D54F51DF1C25F4EBA539ACC0CDE1F
- matrix.csv: 1C4F1F0BA0CF60167676DE48A19B42E9032346B55FBC1B7BF9F80418688D49CE
- direct.csv: D0773199F4C78AACE52DA84EBA7866E40BD5C27A78DDA85B2ADFF205AE410BA1
- external.csv: 559EA91575198BB70356D2867A23E5829D1E0A933E7018D4FA8077E94D3203E0

Historic binary identity remains UNKNOWN. The isolated BND-005 retirement shutdown remains deferred (13 assertions and PASS marker, prior forced child -1, runner 1, timeout). No diagnostic rerun. Managed mapped routes, adapter replacement/detach and legacy ListView cutover remain deferred. Cumulative patch stays at `target/bnd-006c-lifecycle/cumulative-local.patch` for authorized review. STOP awaiting architect review and explicit production publication approval.

## Reply BND-006D — offline corrections verified / STOP before shown tests

Verified remote production `f7bfda64e79589311f3b6e81f48d730858510d2c`, clean starting HEAD `ec78f3a715f22db1f593e893e1db1319052c05f4`, exact chain through 022115b / 4eefafe / 11ffca3, and prior manifests. The five-file candidate is local and uncommitted. No production push.

- R01 RED: real legacy value propagation survived traversal removal while the accidentally enrolled managed validator disappeared. The test switched a typed editor's binding endpoint eligibility. Corrected Binder records its own legacy pair on opted-in fallback after pair installation, including before later setup can fail. The pair stays on its legacy route for the lifetime of the control. Six assertions passed, including repeated bind, rejection of managed-to-LOV and no residual link after removing the rejected managed attachment.
- R02 RED: focus marker persisted after detach and the reused control delivered zero change callbacks to the new manager. Corrected ValidMan releases the exact Binder-acquired focus/value listeners when the last legitimate owner goes away. Seven offline assertions passed, including one new-manager callback, no stale change callback, both validator release orders and retained calculator execution. Pre-existing legacy/application listener installations remain outside Binder ownership. Actual shown focus-loss verification is pending.
- R03 RED: transitioning to REQUIRED in VM_EDIT left the required style absent. Corrected Required decoration tracks editability independently of VALIDATABLE and follows last Required membership. Thirteen assertions passed, including VM_NONE / VM_EDIT / VM_INS, optional and required MODEL, mixed ownership, editability and reattach.

Fresh offline compile/test-compile, six public/protected ABI comparisons and diff check passed. All three red counterexamples exited 1 naturally. Corrected findings and the existing managed lifecycle probe (6/7/13/17 assertions), plus capability/traversal/adapter (46/13/2), passed with child/runner 0/0 and no timeouts. First fixture attempt preserved; R02 required an explicit control-supplied Binder validator for a real registration.

Changed files: `Binder.java`, `ValidMan.java`, `ReqValidator.java`, `ValidViewDecorator.java`, `ManagedBinderSmoke.java`. Footprint: one flag on opted-in legacy fallback controls, lazy entries only for Binder-installed validation listeners, one scoped editability listener only during Binder-managed Required decoration when supported. No new state on ordinary legacy controls.

Evidence: `target/bnd-006d`, including `red-verified`, `green`, dedicated raw streams/status files, preserved BND-006C build directories and 1,313 verified earlier entries.
- Candidate artifact manifest SHA-256 `51DDB4805C2FC724405AC61D468A239A10F6947E7DD3EB8BD245A81E7018225C` (1,313 entries).
- Candidate source manifest SHA-256 `3A6E3D2794256BD42641EBA03E97D1B64FC96B05DF4176BFC139F46C5FEB1154`.
- Incremental patch SHA-256 `C90286CABF348A45874DFD97E1D69DDF6CABB66A62D48672807935D03B4F6B1E`.
- Cumulative patch SHA-256 `E0547D1E654E2EA0F13380D0D058027E9B154278ABE8ABBE710EC4A1FE07294D`.

STOP at the shown gate because desktop release for this task has not been confirmed. No new shown preflight, focus-loss probe, 80-mode matrix, frozen/WAIT or BND-006D commit. Prior narrow retirement shutdown deferral and deferred managed routes remain in effect. Retain the candidate and continue with fresh preflight once desktop release is confirmed.

## Reply BND-006D — cumulative gates passed, retirement shutdown deferred

Local commit `e218b92d7cd56316635c6d2c06cd75e859ccd0f7`, sole parent `ec78f3a715f22db1f593e893e1db1319052c05f4`. Committed blobs match the tested normalized sources and the tree is clean. Files: Binder.java, ReqValidator.java, ValidMan.java, ValidViewDecorator.java, ManagedBinderSmoke.java. Production remains at `f7bfda64e79589311f3b6e81f48d730858510d2c`; no production push.

R01 verified (6 assertions): opted-in fallback keeps its legacy pair; rejected managed-to-LOV switch preserves the managed link and detaches cleanly thereafter.
R02 verified (7 offline plus 2 shown assertions): former Binder-owned marker and change callback released, independent validator/calculator ownership preserved, and real focus loss in the new form delivered one validation with expected changed/validated flags. Shown runner 12032 / JVM 17704, natural 0/0, no timeout. Pre-existing legacy/application listener installations remain outside Binder ownership.
R03 verified (13 assertions): mode-appropriate dynamic Required, descriptor and editability transitions, mixed contributions, reattachment and VALIDATABLE tracking.

Reused exact offline compile/test-compile, six unchanged ABI surfaces, focused 6/7/13/17 and capability/traversal/adapter 46/13/2. All four fresh independent shown preflights confirmed focus. GUI 80/80, four original frozen consumers and external WAIT passed with child/runner 0/0 and no timeouts. Two known TextAreaSkin diagnostics matched the retained payload. Frozen load hashes matched prior logs. External WAIT runner 1624 / JVM 10836, natural 0/0.

Evidence `target/bnd-006d`, including raw streams, PIDs, statuses, classpaths, and `completion-verification.txt`. Post-gate verified 1,313 candidate outputs/dependency entries, 368 frozen/external inputs, 12 managed probe artifacts and eight source entries. Historical source rows for Binder and ManagedBinderSmoke verified at parent HEAD. SHA-256:
- `artifacts.sha256.csv`: 51DDB4805C2FC724405AC61D468A239A10F6947E7DD3EB8BD245A81E7018225C
- `source.sha256.csv`: 3A6E3D2794256BD42641EBA03E97D1B64FC96B05DF4176BFC139F46C5FEB1154
- `incremental-local.patch`: C90286CABF348A45874DFD97E1D69DDF6CABB66A62D48672807935D03B4F6B1E
- `cumulative-local.patch`: E0547D1E654E2EA0F13380D0D058027E9B154278ABE8ABBE710EC4A1FE07294D
- `matrix.csv`: 1F912C76954F4DED6E4DCB2DCA8451512B16EF76C6CFA1BA20E9164620BFD8C1
- `direct.csv`: B77302055C722617F3FB1E5CFC6E26E2E86A932A0D6690E3772A9CFB82B1EB80
- `external.csv`: D9427DB9F8C594334A52A4F7DB647D8F1F3673156DBDCE5A1F60E6F3C975DC4A

Original isolated retirement shutdown timeout remains deferred (13 assertions, forced child -1, runner 1); no diagnostic rerun. Managed mapped routes, adapter replacement/detach and legacy ListView cutover remain deferred. Exact patches retained locally for authorized independent review. STOP awaiting architect review and explicit production publication approval.

## Reply CTX-001 — context assessment and resume point

Context sufficient for this service task. Exact remaining tokens and compaction history UNKNOWN in the exposed runtime. No compaction or truncation warning surfaced during this task. The durable resume point below covers the current risk of losing conversational state. No agent tool to compact this chat or clear model-side cache was exposed. No disposable files with established safe deletion scope were identified. No compaction, file deletion or cache purge performed. A new session is unnecessary for the current review handoff.

Verified clean local migration/java25-correctness at e218b92d7cd56316635c6d2c06cd75e859ccd0f7. Five unpublished commits in order: 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0, 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a, 022115bbdb79529b4d0b9c16058b0058b76d87c2, ec78f3a715f22db1f593e893e1db1319052c05f4, e218b92d7cd56316635c6d2c06cd75e859ccd0f7. Verified published base f7bfda64e79589311f3b6e81f48d730858510d2c.

Resume from the [BND-006D final Reply](https://github.com/ssu95a/fore25/commit/dfac8968261d1376ce089d9e27181af4217e0a41). Reported offline build/ABI/focused gates, four preflights, GUI 80/80, four original frozen consumers and external WAIT passed. Retirement JVM shutdown diagnosis remains deferred (13 assertions, forced child -1, runner 1, timeout); cause UNKNOWN. Evidence and hashes in target/bnd-006d. Review files incremental-local.patch (SHA-256 C90286CABF348A45874DFD97E1D69DDF6CABB66A62D48672807935D03B4F6B1E) and cumulative-local.patch (SHA-256 E0547D1E654E2EA0F13380D0D058027E9B154278ABE8ABBE710EC4A1FE07294D) remain local. Preserve target/act-016-fixture and historical evidence, respect prior export refusal.

CTX-001 complete. BND-006D remains STOP awaiting independent source review and explicit production publication approval.

## Reply BND-006E — residual R03 reproduced and corrected; cumulative gates passed

Local commit `b91d23e7b3d36450fc5027cf75cd3a216d2b075b`, sole parent `e218b92d7cd56316635c6d2c06cd75e859ccd0f7`. Committed blobs match tested sources after Git normalization. Tree clean. Production base `f7bfda64e79589311f3b6e81f48d730858510d2c`; no production push. Changed ValidMan.java, ValidViewDecorator.java, ManagedBinderSmoke.java.

RED on exact BND-006D: both release orders, with and without independent validator, restored stale Required CSS and label style after editable false/true despite no remaining membership. Existing legacy REQUIRED tracker outlived removal of Binder's separate mark. The exact focused fixture exited 1 naturally (runner 5040/JVM 17348, no timeout). Corrected mixed-owner final removal resets the legacy REQUIRED tracking slot or restores VALIDATABLE tracking if an independent validator survives. Legacy-only removal remains on its original path. No new retained per-control state, listener or registry.

GREEN same fixture: 21 assertions across all four cases, including retained Required while one owner remains, absence after final removal, CSS/label transitions, and editability behavior with surviving validator. Runner 5676/JVM 608, natural 0/0. Fresh offline compile/test-compile, six unchanged ABI surfaces and diff check passed. Existing R01/R02/R03/managed 6/7/13/17 and capability/traversal/adapter 46/13/2 passed. Actual shown R02 focus-loss 2 assertions passed (runner 2852/JVM 18276). Four independent shown preflights confirmed focus. GUI 80/80, all four original frozen consumers and external WAIT passed. All gate child/runner exits 0/0, no timeouts. Known TextAreaSkin diagnostics matched historical payload; frozen load hashes matched prior logs. External WAIT runner 15744/JVM 2152.

Evidence under `target/bnd-006e`, including RED/GREEN raw streams, PIDs, statuses, classpaths and completion-verification.txt. Final rehash verified 1,313 candidate outputs and dependencies, 368 frozen/external inputs, 12 managed probe artifacts and six source entries. Earlier BND-006D build files preserved and reverified. SHA-256:
- artifacts.sha256.csv: 428BF1B9F9D87573292E935B1839C38CE2C8B8D106857C87CEF4A97032F45A87
- source.sha256.csv: E202DCC5B60FDCA1A328F3F9EDBAA151379E6A25B7534DF87B89630CEE3C32D3
- incremental-local.patch: DD9AAFA31BE13F07C054C38E4C4DF9B182C07F0592BD2562831BF6B3BA4ED56D
- cumulative-local.patch: A848633F2864E45B0CEF6A0379F2A0CD9643EF775A4AE90AD58147C0E51ABBC5
- matrix.csv: FA9DC5017B079E4DAB431EA806DC26E3AA0C0A71538DAA599D800AF96854D68E
- direct.csv: CF69B6D799729411D6A1278358A101E89CC9ECCDCDF299B1578F55FC6CA898AB
- external.csv: BE0748AAFE602FDEA31ECEF60CF8AA49826FA69197BDD84890E579812B23A656

Narrow BND-005 retirement shutdown timeout remains deferred and its diagnosis UNKNOWN (13 assertions, forced child -1, runner 1); no diagnostic rerun. Previously deferred routes unchanged in scope. Exact patches remain local for authorized review. STOP awaiting independent source review and explicit production publication approval.

## Reply BND-PUBLISH — exact fast-forward verified

Pushed only refs/heads/migration/java25-correctness to origin (https://github.com/ssu95a/fore25.git). Ordinary fast-forward exited 0. Live git ls-remote verified before f7bfda64e79589311f3b6e81f48d730858510d2c and after b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Local HEAD was b91d23e7b3d36450fc5027cf75cd3a216d2b075b before and after, clean and now aligned with origin.

Verified the six sole-parent links in order from the published base: 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0, 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a, 022115bbdb79529b4d0b9c16058b0058b76d87c2, ec78f3a715f22db1f593e893e1db1319052c05f4, e218b92d7cd56316635c6d2c06cd75e859ccd0f7, b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Verified retained patch hashes and reverse applicability, plus six source entries, 1,313 candidate outputs/dependency entries, 12 managed probe artifacts and 368 frozen/external inputs in target/bnd-006e. No new tests or GUI runs. Prior evidence and frozen fixtures preserved.

BND-006E shown-gate protocol lapse recorded: explicit desktop release was not established. BND-005 retirement shutdown timeout remains narrowly deferred and its cause UNKNOWN. Managed mapped routes, adapter replacement/detach and legacy ListView cutover remain deferred. STOP awaiting independent remote verification and the next decision.
