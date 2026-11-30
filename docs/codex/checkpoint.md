# Fore25 operational checkpoint

Updated for BND-006E residual R03 verification authorization. Architect owns this reviewed snapshot.
VERIFIED = independently checked GitHub state; REPORTED = Codex report; UNKNOWN = not independently established.

## Production and mailbox
- Repository: ssu95a/fore25; local Windows checkout D:\Java\Projects\fore25; remote origin.
- Production branch: migration/java25-correctness; remote SHA VERIFIED f7bfda64e79589311f3b6e81f48d730858510d2c.
- Mailbox branch: agent/codex-mailbox; last reviewed Reply commit 71c8f7a53beaa6dd54ddb6cf8006959ec27b6240.
- Historical archived snapshot: e676cb0ee656b5b30b99f2e4282e9d9682e6bd49.
- Active package: BND-005 / BND-006A/B/C/D; active task BND-006E (conditional correction).
- Status: BND-006E AUTHORIZED; previous functional gates passed (reported), narrow retirement shutdown deferred; R03 residual hypothesis pending. No production push.
- CTX-001 complete; Codex relinquished writer turn. Context sufficient for service task, exact remaining tokens and compaction history UNKNOWN, no warnings surfaced. No supported compaction/cache-clear tool, no safe disposable files identified; no deletion or compaction performed. Resume point in latest Reply; new session not presently recommended by Codex.
- Codex writer turn for BND-006E after publication; actual execution not yet confirmed. Desktop release for new shown groups not confirmed.

## Candidate (REPORTED; current local tree not independently inspected)
- 11ffca3ae780d1e1f17665daa8a4b757fbe28ff0 BND-005, parent production SHA above.
- 4eefafe042a06d5f48a4fd251cbf8eb0eb441f5a BND-006A.
- 022115bbdb79529b4d0b9c16058b0058b76d87c2 BND-006B.
- ec78f3a715f22db1f593e893e1db1319052c05f4 BND-006C.
- e218b92d7cd56316635c6d2c06cd75e859ccd0f7 BND-006D, sole parent BND-006C; reported clean local HEAD and committed blobs matching tested normalized sources. Each preceding commit is reported child of previous one.
- Preserve all five unpublished commits; no production push, pull/reset/stash/clean/rebase.

## Decisions and reported checks
- [Active Binder decisions](inbox.md); latest [desktop release and remaining gates](https://github.com/ssu95a/fore25/blob/fcbebc4e12b48a84deab4f59f76eda5c7b5569cf/docs/codex/inbox.md).
- [BND-006C cumulative PASS](https://github.com/ssu95a/fore25/blob/eb95d89babe67acb499bb900cd382b2ff7fa2bec/docs/codex/outbox.md).
- [Independent earlier review findings](https://github.com/ssu95a/fore25/blob/c9dc886e7c317f3fb7245d30b0a5a992cd903067/docs/codex/checkpoint.md): seven file diffs inspected, five production baseline blob SHAs matched. Earlier supplied cumulative patch SHA-256 af97d3b091df2a09dbecdc579a688f970e1d35a2286f7538efe1402f41a6ba05.
- [BND-006D offline RED/GREEN evidence report](https://github.com/ssu95a/fore25/blob/d940f227b8ded6ff434aa1a859d99c7f3a9700f4/docs/codex/outbox.md).
- [BND-006D final cumulative Reply](https://github.com/ssu95a/fore25/blob/dfac8968261d1376ce089d9e27181af4217e0a41/docs/codex/outbox.md): R01 6, R02 7 offline + 2 shown, R03 13 assertions passed. Actual focus-loss in new form delivers one validation with expected flags. Pre-existing legacy/application listener installations outside Binder ownership.
- Fresh offline compile/test-compile, six ABI comparisons, diff check, focused 6/7/13/17 and capability/traversal/adapter 46/13/2 passed; four independent shown preflights, GUI 80/80, four original frozen consumers and external WAIT all passed. Natural child/runner 0/0, no timeouts. Two known TextAreaSkin diagnostics matched retained payload.
- Post-gate verified 1313 candidate output/dependency entries, 368 frozen/external inputs, 12 managed probe artifacts, eight source entries. Historical Binder/ManagedBinderSmoke source rows verified at parent HEAD. Evidence not independently inspected.
- Evidence target/bnd-006d; artifact manifest SHA-256 51DDB4805C2FC724405AC61D468A239A10F6947E7DD3EB8BD245A81E7018225C; source manifest 3A6E3D2794256BD42641EBA03E97D1B64FC96B05DF4176BFC139F46C5FEB1154.
- Incremental patch target/bnd-006d/incremental-local.patch SHA-256 C90286CABF348A45874DFD97E1D69DDF6CABB66A62D48672807935D03B4F6B1E.
- Cumulative patch target/bnd-006d/cumulative-local.patch SHA-256 E0547D1E654E2EA0F13380D0D058027E9B154278ABE8ABBE710EC4A1FE07294D.
- Historical preflight/artifact identity REDs preserved; historical binary identity UNKNOWN. See [prior checkpoint](https://github.com/ssu95a/fore25/blob/fcbebc4e12b48a84deab4f59f76eda5c7b5569cf/docs/codex/checkpoint.md).
- [Narrow retirement deferral](https://github.com/ssu95a/fore25/blob/e676cb0ee656b5b30b99f2e4282e9d9682e6bd49/docs/codex/inbox.md#L5870-L5886): 13 assertions/PASS, forced child -1, runner 1, timeout; root cause UNKNOWN. No diagnostic rerun; not a new gate waiver.

## Blockers and deferred scope
- BND-006D incremental source review: supplied patch SHA-256 matched reported hash; R01 accepted, R02 accepted in scoped coverage, footprint accepted. R03 residual static hypothesis: application Required marked by markControls(), then Binder Required added, both contributions removed; legacy PROPERTY_MARK_TRACKING_TYPE may remain after removeBinderRequiredMark(), allowing editable false/true to restore stale Required decoration. Existing tests do not establish this sequence. Runtime confirmation UNKNOWN. Focused probe and conditional narrow correction now authorized; publication not authorized.
- Deferred: managed mapped attachments, adapter replacement/detach and external IDataSet duplication, legacy ListView cutover, isolated retirement shutdown / future ThreadPoolManager research.
- CTRL-201 and FP-014 design-only; FP-015 later; FP-010 cancelled. Action Phase III closed.

## Next action
Execute approved BND-006E focused R03 residual probe. If falsified, document NO_CHANGE; if confirmed, minimally correct and run complete cumulative gate before separate local commit. No production push; independent review and explicit publication approval still required. New shown gates require desktop release. No new tests or production changes authorized. Preserve all prior evidence and frozen fixtures. Verify exact remote ancestry/SHA after approved publication. See [protocol](protocol.md) and [historical index](archive/index.md).
