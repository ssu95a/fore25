# Active outbox

No pending Reply. Binder publication verified; final Reply archived at [exact snapshot](https://github.com/ssu95a/fore25/blob/c1176e5848cc3fa4f5aa67cd0f583efc345042f8/docs/codex/outbox.md). See [checkpoint](checkpoint.md) and [archive index](archive/index.md).


## Reply FP-014A — design complete, stopped for architect review

- Exact clean production baseline and live remote: b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Mailbox parent: 093b8f791f82bdb702f484cd2a42b353df365f35.
- Proposed sequence: ordinary String editor opt-in on the existing managed Binder attachment, scoped ValidMan acceptance/calculation, then local persistence guard and integration gates.
- Decisions requested: null/empty and programmatic rejection semantics, first local-only consumer or separate DAO integration, and changed-reentry/failure recovery policy.
- [Design report](evidence/FP-014A/design.md), SHA-256 99C85460319A3D14E1A94B7ACF214F80DA0EA562C578063A0AAE115503E7F2BB. Source review and retained FP-011/012/013 evidence. No new tests, GUI or production changes.


## Reply FP-014B — STOP on stock formatter projection divergence

- Production HEAD and live origin b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Mailbox parent 2d267effbd9f30af8c04dc4e971a9e1816daa8dd. No production commits/push.
- Uncommitted candidate: ForeProperty, FXEntity, JInvPropertyFactory, Binder, AbstractBaseController and ManagedBinderSmoke. Offline test-compile exited 0. First 19 focused assertions passed with natural child/runner 0/0. Expanded projection probe stopped after 18 passes, natural child/runner 1/1, no timeout. No shown windows.
- RED: an actual opted-in stock JInvTextField with UPPER_CASE binds successfully from null. Editor-originated text is normalized and projects to the model. A subsequent lower-case model write leaves the editor projection unequal to the model. The stock formatter changes editor text during the ordinary bidirectional binding update, whose reentrancy guard prevents the projected value from flowing back. The initial-projection guard alone cannot prevent this.
- Preserve the RED. A proposed follow-up is to establish a checked projection step before publishing changes to the technical property and retain exact Binder ownership. Characterize rejection and notification behavior on the same stock formatter before continuing acceptance or persistence. No passed B commit or later gate claimed.
- Evidence target/fp-014b. projection.stderr SHA-256 8FF7435FF13FF530CE52CF986EC4AFABA2C5025FBF8DDB204547DF18CF34BF81. Tracked patch SHA-256 D29DE4B8485E4BF2578A1E164B9BE6B72B48425A515D90C96A4494D8F13768F7. New ForeProperty.java SHA-256 6E870A38C457CB105A8DED6F13C605BCCA8CDFB0C3EF5CE5584EC8CC31A88F30.
- Explicit desktop release received from user in this session. FP-014C–E and FP-015 remain gated on B. Awaiting release of this correctness STOP.


## Reply FP-014B — STOP on formatter replacement before invalidation

- Exact b91d23e7b3d36450fc5027cf75cd3a216d2b075b local/live; six-file candidate, patch, new source and original RED match the authorized hashes. No changes to candidate source, no production commits/push, no shown tests.
- Actual stock control with ordinary managed attachment: case setter and mutable inner filter each create divergence without a formatter property event. Detach and identity rebind work. Characterization 4 assertions, child/runner 0/0.
- Replacement with a converter-backed TextFormatter and default value replacement yields [model=replacement, formatter notified]. JavaFX installs and projects the formatter before notifying listeners. Even an immediate detach in that listener would be too late. RED expected order failed, child/runner 1/1, no timeout. The inherited formatter API is final. Binding the property to the already installed formatter throws IllegalStateException; a fresh bound formatter blocks its setter, but the public unbind then allows the same model write (2 characterization assertions, 0/0).
- Ordinary binding plus configuration observers cannot enforce the approved lifetime contract. A prospective scoped identity-only bridge would need to gate editor-to-model writes before mutation, check model-to-editor eligibility, and release on case/formatter/inner changes; it requires design review of exact callback and owner ordering. No transforming projection proposed.
- Evidence target/fp-014b/{configuration,lifetime,formatter-lock,formatter-fresh-lock}. Lifetime stdout SHA-256 8E468742392074C43C7F3ABD63BDD807A17FDA80041D3F603B8BAB601BD171E4; stderr E53239808BD70BAB47D37C014D6782D617C3A028C191A5D6517ED601C4F7E057. Prior RED preserved. No B pass or later-stage claims.


## Reply FP-014B — STOP on stock single-line projection

- User resumed work explicitly in chat. Mailbox parent c8de58e06a19c01c2901b344e4733826c443184a, local/live production b91d23e7b3d36450fc5027cf75cd3a216d2b075b.
- Uncommitted guarded identity bridge prevents formatter replacement from publishing its initial value, and detaches the exact pair on unsupported case, formatter or inner-filter changes. ForeProperty, factory, FXEntity, controller, Binder, CaseSensitiveFormatter and ManagedBinderSmoke are in the candidate. A callback reference was added to CaseSensitiveFormatter; no new field on JInvTextField.
- Offline test-compile exited 0. Final runtime reproduced 23 passing focused assertions before a new stock control RED. Writing a String containing LF into the real model returns normally and notifies once, but the stock ordinary editor strips LF. The bridge invalidates on disagreement after publication; this is too late to preserve the preceding candidate and notification state. Child/runner 1/1, no timeout. The case/filter/replacement REDs remain preserved.
- Need a pre-publication policy for String values that stock TextField cannot represent even with UNKNOWN_CASE and its original filter. A narrow rejection contract would keep generic ForeProperty independent of GUI. No commit, ABI pass, shown test or later-stage claims.
- Evidence target/fp-014b/stock-text, stdout SHA-256 7456F05F0B3EA8B3BCBA5173F78E929C4F2924E5111B1DD1BA21C85974C1F966. Tracked candidate patch SHA-256 E4022EB833FFC0042B7DDB8B097F101D3D5FA14561C7E5CE8FDA7741AE12CA8E; ForeProperty remains separately untracked at its previous hash.


## Reply FP-014B — STOP on typed Binder R01 regression

- Verified existing guarded candidate against tracked and untracked hashes and preserved prior REDs. Exact local/live production b91d23e7b3d36450fc5027cf75cd3a216d2b075b; mailbox parent ad410031caf6db73cdfbab2239a22a1629ed3382. Uncommitted candidate only.
- Installed JavaFX 25 bytecode: TextFieldContent.insert invokes filterInput with LF and TAB filtering true; isInvalidCharacter rejects U+0000–U+001F and U+007F in that configuration. Scoped factory canonicalizer removes exactly that domain, maps empty to null, and preserves spaces for existing focus-loss trim. ForeProperty applies the normalizer before set and suppresses canonically equal writes.
- Offline test-compile 0. Real ordinary editor smoke with 29 assertions 0/0 (init, C0/DEL vs C1 and Unicode, forward/reverse, null, equal notifications, config invalidation and rebind). Signature spot check against retained BND-006D classes had only the controller hook and formatter observer added; full ABI and shown trim gates were not run.
- Mandatory existing R01 RED: assertion 1 passes, then the typed route's repeated bind fails with Cannot replace a validated attachment with a legacy route. JInvValueField inherits JInvTextField; the new ordinary-editor branch incorrectly treats any typed DirectLink present in links as validated. The narrow candidate correction is to apply the guard only to an existing validated link while keeping unsupported explicit selections fail closed. R01 child/runner 1/1, no timeout. R02/R03 and later stages not run after the stop.
- Evidence target/fp-014b/normalize. R01 stderr SHA-256 3D1B9843FD990015188D01E094EE074366C429E01DC7A7165A756DA4504D4046; tracked candidate patch B855B222AB2D95021E278A14E039329418F416591ED01E186087669C3C982463; untracked ForeProperty source 1DD2E29E4BD10FFDE9ABB8802E59988C6392596426E3ACC6D586D177F56DAFBA. No production commits, push or shown tests.


## Reply FP-014B — R01 corrected, awaiting current shown-test release

- Parent 2c3d8953d67351d0c22e04d0c50f7ca8c7de8e8b. Production local/live b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Verified previous dirty candidate patch and source hashes and retained the R01 RED.
- Binder now applies the legacy replacement guard only when the exact link has a validated owner token. Explicit typed selection still fails closed. Added checks for typed selection and dropping opt-in on a live validated attachment. No further production changes in this correction.
- Offline test-compile exited 0. Existing R01/R02/R03/R03E and managed direct passed 6/7/13/21/17 assertions. Normalization/lifetime suite passed 31 assertions. All six natural child/runner pairs 0/0, no timeout. Public/protected signature and JVM descriptor comparison across nine touched/adjacent classes against retained BND-006D artifacts had only prior additive hook/observer. This is scoped ABI evidence, not the exact final cumulative ABI gate.
- Footprint review: existing legacy controller route gains no listener. Stock CaseSensitiveFormatter has one additional nullable callback reference per instance, used only while opted in. The opted-in link owns and releases its editor/model/configuration listeners. No retained-heap measurement.
- Evidence target/fp-014b/r01-green. Tracked patch SHA-256 01AF20E767540A516803CAE040A5837877096484B0176DAC929E56242C91D505, untracked ForeProperty SHA-256 1DD2E29E4BD10FFDE9ABB8802E59988C6392596426E3ACC6D586D177F56DAFBA, scoped ABI CSV BC74D1F2EAB09F2EAB6EA9A9B451AD4B3BC64437B1EEC9E8229B7D69EBA0AB96.
- Current desktop release unanswered for this run. No windows/trim or independent focused preflight executed; no local B commit and no C/D/E started. No production push.


## Reply FP-014B — STOP on shown stock trim requirement

- Parent d0cdf1221222dec5baadd24e79fe09804a5dc1a1. Production local/live b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Verified exact r01-green tracked and untracked hashes. Only the shown test probe was added this run.
- Current desktop release verified. Independent shown canary obtained actual focus on pulse 1 without requestFocus, child/runner 0/0 (runner PID 4608, child 1464, no timeout). No Robot/native physical input.
- Stock JInvTextField shown test obtained first focus, preserved untrimmed text in the model, and observed actual focus transfer to the second editor after a synthetic JavaFX Tab event. Assertion that editor and model trim on focus loss failed. Child/runner 1/1 (runner PID 14816, child 3912, no timeout).
- Source cause: JInvTextField.initTrimmer exists but its constructor call is commented out (line 242). This invalidates the plan assumption of built-in trim at loss of focus for the current ordinary stock editor. Preserving stock behavior suggests whitespace retention. Explicitly enabling trim for the opted-in route would be a behavior decision. Awaiting resolution of the shown gate expectation before another run.
- Evidence target/fp-014b/{desktop-preflight,shown-trim}; stderr SHA-256 D2A4BBE9E38A9C4A59E9547A577393D47F5EA070EAABEB27C07DF00E77CB0AA6; tracked candidate patch 105A935DDF6CEB49C0EF2ADE9C9F996F98CF1ECE2D300FD7066CA1E59290FD35. No production commits, push or C/D/E started.


## Reply FP-014B — complete, continuing to C

- Local B commit 6b3ea11c51b32aa7d6691d556e23b579c95f9ed4, parent and production live b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Mailbox parent 08f769d07ca2f3ec98b0084915e856bd712c4bad. The latest whitespace decision changes only the test expectation; checked production inputs are those of r01-green.
- Independent focus preflight passed at pulse 1 (child 16080) and shown whitespace passed 5 checks (child 18660), native/runner 0/0 for both, runner PID 15920, no timeout. Actual editor focus transfer via synthetic JavaFX Tab without Robot or native input; original whitespace and all-space value preserved, clearing maps to null. Prior trim RED retained.
- Earlier offline test-compile and R01/R02/R03/R03E/direct and 31 normalization/lifetime checks passed 0/0. Exact-parent public/protected descriptor checks for affected classes have only the additive controller hook and formatter observer. No production push.
- Evidence target/fp-014b/shown-whitespace; whitespace stdout SHA-256 8B256CC4B5B70F8B7E06A556C25D26B2D0D2E60FAF2F6422F752D8DFF68598CB; exact-parent ABI CSV 43BD1620F7337AFDC8916B0DBEF3E24027F701E0D4F88F772B6CE7068B0F925C; local stage patch 3E14288B46EEC2193078C453E9F50B261274CD70A4BF0D5CD61D48D7B65A1422.

## Reply FP-014C — STOP on stale OK admission after editor detachment

- Exact local parent 6b3ea11c51b32aa7d6691d556e23b579c95f9ed4 and live production b91d23e7b3d36450fc5027cf75cd3a216d2b075b verified. Mailbox parent 7f9beb796b7e160387f5d1bbd2b280cc0fe727ef. C remains uncommitted. No production push or D/E/FP-015 changes.
- Candidate changes Binder, FXEntity, JInvPropertyFactory, ForeProperty, ValidMan and ManagedBinderSmoke. FXEntity returns accepted outside explicit scope/focus, distinguishes raw writes from validated programmatic writes, and retains accepted after business rejection. ValidMan coordinates attachment validation and calculator callbacks.
- Initial offline test-compile exited 0; exact subsequent changed sources and probe compiled with javac 0. Focused acceptance 12 checks, R01/R02/R03/R03E/direct 6/7/13/21/17, and B normalization/lifetime 31 all passed with natural child/runner 0/0. C is not accepted. Full ABI and cumulative gates pending.
- Explicit desktop release and independent first-pulse focus preflight passed. Original shown B assertion used FXEntity.getValue for an unfocused pending field; retained that output at shown/ (1/1). Revised probe asserts both technical spaces and prior accepted value separately and protects canonical empty and actual focus transfer. Fresh preflight and six shown checks passed, 0/0. No forced focus or Robot.
- Genuine RED: after the pending first editor is flushed, a form validator installs an unsupported formatter and Binder detaches the exact link. ValidMan.validate returns true because the final check considers only entries still registered. OK must reject the stale participating link even if the remaining links pass. Focused fp014c-admission child 15848 / runner 16948, exits 1/1, no timeout. The probe and original output are preserved. Proposed bounded correction is to check the original exact participating attachment identities after form callbacks and veto removal/replacement before admission.
- Evidence target/fp-014c. Candidate stop.patch SHA-256 C4E9FD3323647C3043B19CE8CD24122CC2E855BB679EFC7DFC27785FB0C44967. admission.stderr SHA-256 5E04E8B73B6796F590A720F7322C7C075D398A295B7A388D1EDEC575C33F9C29.


## Reply FP-014C–E / FP-015 — local candidate and cumulative gates complete

- Final local candidate 229e53c8845eed69d93592d2a7ecc338a2551975. Stage C f26bdf84a8f107ed3a2b5476be6856663d9ac618, parent B 6b3ea11c51b32aa7d6691d556e23b579c95f9ed4. Stage D is the final candidate. Clean production tree, live origin still b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Mailbox parent 2fa73d2c891eeb2d12c80fb9b619c3c821d581cf. No production push.
- C snapshots exact live attachment tokens before OK and checks them plus the current admission states after callbacks. Same-property A→B→A replacement and detach both veto OK. Same-token flush succeeds; a raw write after the flush vetoes OK. Delayed replay checks the original attachment and readiness. Original RED and candidate patch preserved in target/fp-014c.
- D preflights all validated participants before local commit, writes accepted values, and advances their initial snapshots after successful setters and onCommit. Setter/listener failures retain the preceding validated snapshots and latch failure. Rollback or reload requires live idle attachments and restores canonical values in the existing properties. Recovery does not undo arbitrary external side effects or guarantee atomic reversal of setters. Validated DAO INSERT/EDIT is rejected before DAO resolution or transaction finalization.
- Exact candidate offline Maven test-compile and diff checks passed. Cumulative public/protected signature and JVM-descriptor comparisons of modified existing classes against published baseline only showed additive entry points. Existing FXML and legacy flows were exercised by the GUI and frozen gates.
- Final focused run 143 assertions across 13 modes, all natural JVM/runner 0/0. Includes nested validator reads and caught inner failure, exact-token OK, acceptance and calculation, local commit/recovery and DAO veto, B normalization/lifetime, R01/R02/R03/R03E/direct, actual focus transfer and Cancel/rejection/refocus/replay/OK. Independent focus preflights for all shown groups. Synthetic JavaFX events, no Robot or forced window focus.
- Final GUI matrix 80/80, natural 0/0, no timeout. The two known TextAreaContextMenuLifecycle diagnostic matches had the exact retained payload. Frozen keys/key-edges/meta/bridge 4/4 with original hashes and no recompilation. External WAIT 0/0, pass marker present. Verified 872 source files, 1138 class/resource files and 368 frozen inputs after the runs.
- Evidence target/fp-015. Cumulative patch SHA-256 02A29909CAFB875DA845BC9D4562B59EE293F51967F2038D587A744131020E6A. Matrix 1558C79810F2896D46B40CC315D4877EB435BBBEDDD3C6E882B1EE69DD95873C, frozen FFC997AE976247FB8D98BBED8DDCA559C97ED6655A13681861155640658BDF47, external 243F7B7B6F5B47ADB04C73999F363058EF11C2CF8282585ED7A7B4DB401F7945, ABI 47066D03AAEBFB2D4F38C9C3CBA1F6A0158CA08B45F1F1FF353F1D5572E715B0.
- No retained-heap measurement. The scoped route adds an editor attachment, write guard and focus/projection callbacks. The original setter/listener failure evidence and BND-005 retirement shutdown deferral remain. Final independent review of the actual cumulative source diff and explicit production publication approval remain required.


## Reply FP-014R — local corrections verified offline, shown gates pending

- Local correction 56e6164f1435dae77ed31039dbfd65c977587e76, parent 229e53c8845eed69d93592d2a7ecc338a2551975. Prior commits and FP-015 evidence preserved. Production branch not pushed.
- R1 item-owned write guard remains after detachment and releases the owner reference. Raw set/setValue/applyValue/tryApplyValue and programmatic writes veto before technical/accepted changes or notifications. Reattachment retains Property identity.
- R2 configured detached items block direct validate and controller local OK even with zero live attachments or after prior callback detach. Exact-token replacement and after-flush gates preserved. Reattach restores admission.
- R3 ordinary editor accepts the private stock formatter implementation. Observing the actual operator setter catches direct and via-formatter inner changes. Foreign overridable operator rejected. Redundant equal text rewrite removed; supported replaceText preserved caret and selection in the focused probe. One observer reference moves from formatter to operator; four optional DirectLink references remain. No measured retained heap.
- R4 nested wrong type, detached, bound and failed cases latch the active operation before a callback can hide rejection. Raw wrong type still returns false while latching the active cascade. Mixed reset/rollback preserves legacy change-map and rollback flag handling.
- Four prior-candidate RED probes reproduced on exact prior class files, natural 1/1 and no timeout. Exact final offline Maven test-compile, javac, scoped cumulative public/protected ABI comparison and diff check passed. Eleven final focused scenarios, 144 assertions, natural 0/0 and no timeout. Earlier overlapping test/build caused a transient missing BaseApp class; preserved and diagnosed, full final focused run after build passed.
- Evidence target/fp-014r. Incremental patch SHA-256 392E2BD5D1F637D76879D0D1267E279D9EDCF172143E71CB8C8D7F1C80F3797B. Cumulative patch SHA-256 AB4D00AE7EB41B254E10BD09E732FD46AF0C921B5F38765C576B9D5DA66B338D.
- No current explicit desktop release for this correction run. Focus preflight, shown focused groups, fresh GUI 80/80, frozen 4 and external WAIT remain pending for 56e6164. Prior runtime evidence applies only to 229e53c8. Independent final review and publication approval remain required.

## Reply FP-014R — PARTIAL / final runtime readiness (Codex)

- VERIFIED local clean production checkout at `56e6164f1435dae77ed31039dbfd65c977587e76`, parent `229e53c8845eed69d93592d2a7ecc338a2551975`, four local commits ahead of verified origin production `b91d23e7b3d36450fc5027cf75cd3a216d2b075b`. This Reply appends to mailbox base `5bb429da58ae5ed1e1d6d2ef3bd7f9b0a44906d8`. No source changes this turn.
- Correction scope remains Binder, FXEntity, JInvTextField, CaseSensitiveFormatter, CaseSensitiveOperator, ForeProperty, ValidMan and ManagedBinderSmoke. Offline build/ABI and 144 assertions across 11 modes remain REPORTED from the preceding Reply (natural 0/0). This turn `git diff --check` exited 0 and SHA-256 matched 872/872 source and 1140/1140 candidate class/resource manifest entries. The ACT-016 historical hash manifest matched 36/41. All five differences are production class files in target/classes, outside the frozen fixture.
- PENDING on this SHA: shown focused groups, 80 distinct GUI modes, frozen keys/key-edges/meta/bridge, external WAIT and post-run manifests. No runtime exit values for these pending gates. Current explicit desktop release is absent. After release run an independent actual focused preflight before each shown group. Use fresh output directories, existing 80-mode roster and retained exact diagnostic baseline, original frozen artifacts and unchanged external WAIT inputs. Require expected markers, natural JVM and runner 0/0, exact diagnostic policy and pre/post input hashes.
- Local SHA-256 evidence for authorized export: `target/fp-014r/incremental.patch` `392E2BD5D1F637D76879D0D1267E279D9EDCF172143E71CB8C8D7F1C80F3797B`; `target/fp-014r/cumulative.patch` `AB4D00AE7EB41B254E10BD09E732FD46AF0C921B5F38765C576B9D5DA66B338D`.
- Inventory (logical bytes): target 607,996,640 includes evidence, build outputs and seven registered worktrees; preserve. FP-014R 2,274,852, FP-015 1,499,623 and ACT-016 fixture directory 1,027,388 are subsets. Corporate Maven repository 798,612,635, user Maven repository 535,175,589, wrapper cache 58,585,134; preserve. Git metadata 74,072,443; preserve unpublished commits. IDE settings 12,748 and tracked Maven wrapper configuration 169; retain. Project tmp 420,477 contains seven D2 logs/snapshots; retain as evidence. Fourteen empty project probe directories in TEMP are removable after checking they are unused. Nothing deleted.
- Production publication remains pending independent architect review and explicit user approval.
