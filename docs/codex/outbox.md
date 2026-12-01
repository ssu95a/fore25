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
