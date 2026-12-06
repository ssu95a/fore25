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
