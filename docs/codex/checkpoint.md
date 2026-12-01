# Fore25 operational checkpoint

FP-014A authorized after independently verified Binder publication. Architect owns this reviewed snapshot.
VERIFIED = independently checked GitHub state; REPORTED = Codex report; UNKNOWN = not independently established.

## Production and mailbox
- Repository: ssu95a/fore25; local Windows checkout D:\Java\Projects\fore25; remote origin (https://github.com/ssu95a/fore25.git).
- Production branch: migration/java25-correctness; remote SHA VERIFIED b91d23e7b3d36450fc5027cf75cd3a216d2b075b.
- Mailbox branch: agent/codex-mailbox; last reviewed Reply commit c1176e5848cc3fa4f5aa67cd0f583efc345042f8; containing commit is the FP-014A task authorization.
- Active package: FP-014A implementation-ready design; AUTHORIZED, execution not yet confirmed. Codex writer turn after publication. No production edits or shown tests authorized. Binder CLOSED / PUBLISHED; source review accepted in scope, functional gates passed (REPORTED), remote publication VERIFIED.
- Local HEAD b91d23e7b3d36450fc5027cf75cd3a216d2b075b, clean/aligned, no unpublished production commits (REPORTED at publication). Current local tree not independently inspected.

## Published Binder package
- Exact chain independently verified: f7bfda64e79589311f3b6e81f48d730858510d2c -> 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 -> 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a -> 022115bbdb79529b4d0b9c16058b0058b76d87c2 -> ec78f3a715f22db1f593e893e1db1319052c05f4 -> e218b92d7cd56316635c6d2c06cd75e859ccd0f7 -> b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Ahead 6 / behind 0; eight changed files.
- [Final architect review](https://github.com/ssu95a/fore25/blob/3af5d24a9934c37a7c9fafc60ca8b194ca569cb7/docs/codex/checkpoint.md); [publication decision](https://github.com/ssu95a/fore25/blob/5e4f34e4236b8e9ba570b6fa011a088399195ff1/docs/codex/inbox.md); [publication Reply](https://github.com/ssu95a/fore25/blob/c1176e5848cc3fa4f5aa67cd0f583efc345042f8/docs/codex/outbox.md).
- Managed direct binding explicit controller opt-in default false; exact pair ownership, idempotent bind/rebind/detach/pruning; independent Required/validator/calculator ownership retained in scoped tests. Legacy fallback, mapped routes and adapter limits remain. R01/R02/R03 review findings closed in scoped coverage.
- [Final cumulative gates](https://github.com/ssu95a/fore25/blob/453ed6881ecc57251418c204560bba8a92b2ef60/docs/codex/outbox.md): compile/test-compile, six ABI surfaces, focused 6/7/13/17 and 46/13/2, R03 residual 21, real R02 focus-loss 2, four preflights, GUI 80/80, frozen four, external WAIT passed; natural exits 0/0, known TextAreaSkin diagnostics matched. Local execution and artifact identity Codex-reported; no independent JVM run.
- Evidence target/bnd-006e and earlier package directories; preserve target/act-016-fixture and historical REDs. Final artifact manifest SHA-256 428BF1B9F9D87573292E935B1839C38CE2C8B8D106857C87CEF4A97032F45A87; source manifest E202DCC5B60FDCA1A328F3F9EDBAA151379E6A25B7534DF87B89630CEE3C32D3; cumulative patch A848633F2864E45B0CEF6A0379F2A0CD9643EF775A4AE90AD58147C0E51ABBC5.
- [Historical mailbox index](archive/index.md) retains complete decisions/reports by exact SHA. [Protocol](protocol.md) governs subsequent work.

## Deferred / next architecture decisions
- Narrow BND-005 retirement shutdown timeout (13 assertions PASS, forced child -1, runner 1, timeout); cause UNKNOWN. ThreadPoolManager investigation separate, no blanket waiver.
- Managed mapped links, adapter replacement/detach, external IDataSet duplicate behavior and legacy ListView cutover not completed. CTRL-201 ListView deferred; FP-014A design activated, production implementation not authorized; FP-015 later; FP-010 cancelled. Action Phase III closed.
- Architectural FP research and accepted contracts preserved in prior Handoff and historic decisions. Use actual Binder attachment identity, not fieldName alone; ValidMan owns validation/acceptance/calculation chain; FXEntity owns tech/accepted values; Control behavior, Skin presentation; no generic engine or per-control overhead by default. No production FP acceptance implementation yet.
- CTX-001 complete: exact context remaining UNKNOWN; no compaction or deletion performed, compact resume point retained.
- BND-006E explicit desktop release not established before shown gates; recorded protocol lapse. Require explicit current release plus actual focused preflight before future shown groups.

## Next action
Execute [FP-014A](inbox.md#task-fp-014a--implementation-ready-design-of-the-first-accepted-value-vertical-slice): inspect retained next-package and exact source, produce minimal implementation-ready String acceptance slice with concrete decisions, plan and tests. Narrow external offline research only for new blockers; no repeated closed research. STOP for architect review; production implementation requires separate authorization. Preserve exact baseline and evidence. 
