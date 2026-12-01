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
