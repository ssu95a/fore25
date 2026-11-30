# Fore25 operational checkpoint

Updated for explicit user Binder publication approval. Architect owns this reviewed snapshot.
VERIFIED = independently checked GitHub state; REPORTED = Codex report; UNKNOWN = not independently established.

## Production and mailbox
- Repository: ssu95a/fore25; local Windows checkout D:\Java\Projects\fore25; remote origin.
- Production branch: migration/java25-correctness; remote SHA VERIFIED f7bfda64e79589311f3b6e81f48d730858510d2c.
- Mailbox branch: agent/codex-mailbox; last reviewed Reply commit 453ed6881ecc57251418c204560bba8a92b2ef60.
- Historical archived snapshot: e676cb0ee656b5b30b99f2e4282e9d9682e6bd49.
- Active package: BND-005 / BND-006A/B/C/D/E.
- Status: FUNCTIONAL GATES PASSED / RETIREMENT SHUTDOWN DEFERRED (REPORTED); ARCHITECT SOURCE REVIEW ACCEPTED in scoped coverage; PUBLICATION AUTHORIZED for exact b91d23e7 candidate; actual push not yet confirmed.
- Codex writer turn for exact fast-forward publication. No GUI input required.

## Candidate (REPORTED; local tree not independently inspected)
- 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 BND-005, parent production SHA above.
- 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a BND-006A.
- 022115bbdb79529b4d0b9c16058b0058b76d87c2 BND-006B.
- ec78f3a715f22db1f593e893e1db1319052c05f4 BND-006C.
- e218b92d7cd56316635c6d2c06cd75e859ccd0f7 BND-006D.
- b91d23e7b3d36450fc5027cf75cd3a216d2b075b BND-006E, sole parent BND-006D; reported clean local HEAD and committed blobs matching tested normalized sources. Each preceding commit is reported child of previous one.
- Preserve exact six-commit chain; only approved ordinary fast-forward publication permitted. No pull/reset/stash/clean/rebase/force.

## Decisions and reported checks
- [Active Binder decisions](inbox.md); latest [BND-006E authorization](https://github.com/ssu95a/fore25/blob/5bb09fbfd30fa945af9808b772b852cab344c7fe/docs/codex/inbox.md).
- [Earlier independent review and CTX-001 outcome](https://github.com/ssu95a/fore25/blob/3525a257fe258cf72dc02566fde66063223af7db/docs/codex/checkpoint.md): BND-006D incremental patch hash matched; R01 accepted, R02 accepted in scoped coverage, footprint accepted. CTX-001 no compaction/deletion; exact remaining context UNKNOWN.
- [BND-006E final Reply](https://github.com/ssu95a/fore25/blob/453ed6881ecc57251418c204560bba8a92b2ef60/docs/codex/outbox.md): residual R03 reproduced on exact BND-006D in both release orders with/without independent validator. Legacy REQUIRED tracker survived final removal and restored stale CSS/label on editability toggle. RED natural exit 1, corrected same fixture 21 assertions GREEN. Mixed final removal resets legacy REQUIRED tracking or restores VALIDATABLE for surviving validator; legacy-only removal unchanged. No new retained per-control state/listener/registry reported.
- Changed ValidMan.java, ValidViewDecorator.java, ManagedBinderSmoke.java.
- Fresh offline compile/test-compile, six ABI surfaces, diff check, focused 6/7/13/17 and capability/traversal/adapter 46/13/2 passed. Actual shown R02 2 assertions, four focused preflights, GUI 80/80, four original frozen consumers and external WAIT all passed. Natural child/runner 0/0, no timeouts. Known TextAreaSkin diagnostics matched historical payload.
- Final rehash verified 1313 output/dependency entries, 368 frozen/external inputs, 12 managed probe artifacts, six source entries. Earlier BND-006D build files preserved/reverified. Evidence not independently inspected.
- Evidence target/bnd-006e; artifacts.sha256.csv SHA-256 428BF1B9F9D87573292E935B1839C38CE2C8B8D106857C87CEF4A97032F45A87; source.sha256.csv E202DCC5B60FDCA1A328F3F9EDBAA151379E6A25B7534DF87B89630CEE3C32D3.
- Incremental patch target/bnd-006e/incremental-local.patch SHA-256 DD9AAFA31BE13F07C054C38E4C4DF9B182C07F0592BD2562831BF6B3BA4ED56D.
- Cumulative patch target/bnd-006e/cumulative-local.patch SHA-256 A848633F2864E45B0CEF6A0379F2A0CD9643EF775A4AE90AD58147C0E51ABBC5.
- [Prior BND-006D checkpoint](https://github.com/ssu95a/fore25/blob/da0aa5bacfacce98469dbebcb7d3dafba29d1a18/docs/codex/checkpoint.md).
- [Narrow retirement deferral](https://github.com/ssu95a/fore25/blob/e676cb0ee656b5b30b99f2e4282e9d9682e6bd49/docs/codex/inbox.md#L5870-L5886): 13 assertions/PASS, forced child -1, runner 1, timeout; root cause UNKNOWN. No diagnostic rerun; not a new gate waiver.

## Blockers and deferred scope
- BND-006E incremental source review ACCEPTED. Independently computed supplied patch SHA-256 DD9AAFA31BE13F07C054C38E4C4DF9B182C07F0592BD2562831BF6B3BA4ED56D matches reported. All three file diffs inspected; old blob prefixes match BND-006D patch postimages. Compared relevant decorator release and Required registration paths. Final mixed-owner removal clears stale REQUIRED tracker or restores VALIDATABLE for remaining validator, releases scoped Binder mark; no new retained state. Regression fixture covers both release orders with/without independent validator. R01/R02/R03 review findings closed in scoped coverage. Local candidate/compiled artifact identity and test execution remain Codex-reported; no independent JVM run.
- BND-006E ran shown gates despite new desktop release not confirmed in prior decision. Reported preflights passed, but explicit release authorization for this run not established. Do not equate readiness with user authorization; clarify before further shown execution.
- Deferred: managed mapped attachments, adapter replacement/detach and external IDataSet duplication, legacy ListView cutover, isolated retirement shutdown / future ThreadPoolManager research.
- CTRL-201 and FP-014 design-only; FP-015 later; FP-010 cancelled. Action Phase III closed.

## Next action
Execute user-approved publication of exact six-commit chain to b91d23e7b3d36450fc5027cf75cd3a216d2b075b. Verify clean local HEAD, exact ancestry and reviewed/tested source identity, unchanged live remote base; publish only ordinary fast-forward, no force or rewrite. No new tests or production changes authorized. Preserve all prior evidence and frozen fixtures. Verify exact remote ancestry/SHA after approved publication. See [protocol](protocol.md) and [historical index](archive/index.md).
