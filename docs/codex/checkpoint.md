# Fore25 operational checkpoint

Updated 2026-11-30 for BND-006D corrective package authorization. Architect owns this reviewed snapshot.
VERIFIED = independently checked GitHub state; REPORTED = Codex report; UNKNOWN = not independently established.

## Production and mailbox
- Repository: ssu95a/fore25; local Windows checkout D:\Java\Projects\fore25; remote origin.
- Production branch: migration/java25-correctness; remote SHA VERIFIED f7bfda64e79589311f3b6e81f48d730858510d2c.
- Mailbox branch: agent/codex-mailbox; last reviewed Reply commit eb95d89babe67acb499bb900cd382b2ff7fa2bec; preceding architect review c9dc886e7c317f3fb7245d30b0a5a992cd903067.
- Historical archived snapshot: e676cb0ee656b5b30b99f2e4282e9d9682e6bd49.
- Active package: BND-005 / BND-006A/B/C/D; active task BND-006D.
- Status: BND-006D AUTHORIZED; previous functional gates passed (reported), review changes required. No production push.
- Codex writer turn after publication. New execution not yet confirmed. Desktop release for new shown gates not confirmed.

## Candidate (REPORTED, not independently inspected)
- 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 BND-005, parent production SHA above.
- 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a BND-006A, parent BND-005.
- 022115bbdb79529b4d0b9c16058b0058b76d87c2 BND-006B, parent BND-006A.
- ec78f3a715f22db1f593e893e1db1319052c05f4 BND-006C, sole parent BND-006B; reported clean local HEAD, committed blobs match tested sources after Git normalization.
- No production push authorized. Preserve all four unpublished commits; no pull/reset/stash/clean/rebase.

## Decisions and reported checks
- [Active Binder decisions](inbox.md); latest BND-006D correction authorization in inbox. Prior [fresh complete cumulative gate authorization](https://github.com/ssu95a/fore25/blob/36f11bf7d9fc6109f94a20af16958c732051d3a5/docs/codex/inbox.md).
- [Latest cumulative PASS Reply](https://github.com/ssu95a/fore25/blob/eb95d89babe67acb499bb900cd382b2ff7fa2bec/docs/codex/outbox.md).
- Fresh offline compile/test-compile (654 production, 4 test sources), five ABI dumps, focused 17/46/13/2, GUI 80/80, three independent focused preflights, four original frozen consumers and external WAIT all passed; natural exits 0/0, no timeout. Two known TextAreaSkin diagnostics matched retained stack payload.
- Fresh rehash: 1313 candidate files (1134 production, 9 test, 170 dependency JARs), 368 frozen/external inputs, five source entries, all 494 historical entries matched. Evidence and manifest SHA-256 values in latest Reply; files not independently inspected.
- Evidence: target/bnd-006c-fresh. Cumulative patch: target/bnd-006c-lifecycle/cumulative-local.patch.
- Historical artifact byte identity remains UNKNOWN; fresh complete gate supersedes missing historical hashes for final candidate, not historical RED.
- [Prior artifact identity STOP](https://github.com/ssu95a/fore25/blob/efe2951978d629edd32d2bd26a606911818b802d/docs/codex/outbox.md).
- [Prior frozen preflight STOP](https://github.com/ssu95a/fore25/blob/e676cb0ee656b5b30b99f2e4282e9d9682e6bd49/docs/codex/outbox.md#L7606-L7617).
- [Narrow retirement deferral](https://github.com/ssu95a/fore25/blob/e676cb0ee656b5b30b99f2e4282e9d9682e6bd49/docs/codex/inbox.md#L5870-L5886): 13 assertions/PASS, forced child -1, runner 1, timeout; root cause UNKNOWN. No diagnostic rerun.

## Blockers and deferred scope
- User supplied cumulative-local.patch, SHA-256 af97d3b091df2a09dbecdc579a688f970e1d35a2286f7538efe1402f41a6ba05 (independently computed). All seven file diffs inspected, five production base blob SHAs independently matched remote f7bfda64. Exact local candidate/compiled artifact identity remains reported, not independently established.
- BND-R01 P1: legacy-to-managed transition may acquire an already legacy-bound pair (e.g. cleared LOV); subsequent exact managed detach can leave legacy propagation. Static finding; characterize and prevent unsafe promotion.
- BND-R02 P1: final Binder validator removal leaves ValidMan focus listener and CONTROL_FOCUS_LISTENER marker; cross-form reuse can retain old owner and block new owner. Legacy mechanism now relevant to managed lifecycle. Characterize and release only acquired effects without disrupting independent validator/calculator ownership or legacy ABI.
- BND-R03 P2: managed dynamic Required adds membership without prior VM_INS/VM_EDIT marking; shared Required/Validatable tracking preservation needs characterization. Static finding, no runtime confirmation yet.
- Deferred: managed mapped attachments, adapter replacement/detach and external IDataSet duplication, legacy ListView cutover, isolated retirement shutdown / future ThreadPoolManager research.
- CTRL-201 and FP-014 design-only; FP-015 later; FP-010 cancelled. Action Phase III closed.

## Next action
Execute authorized BND-006D correction of BND-R01/R02/R03 with focused regressions and fresh full cumulative gate. Preserve existing four local commits and all evidence. Separate local correction commit only on successful gates; independent review and explicit publication approval still required. Preserve previous failures and frozen evidence. After approved publication verify exact remote ancestry/SHA. See [protocol](protocol.md) and [historical index](archive/index.md).
