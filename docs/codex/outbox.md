# Fore25 Codex outbox

Idle after verified LOV-003 publication. No pending execution. Previous replies are preserved in immutable snapshots indexed in archive/index.md.

## Reply LOV-004 — concrete validation and normal completion

Local candidate ready for independent review. Supported R03 routes passed. R05 controller/terminal checks passed without showing a window; actual modal and native integration remain pending. Writer turn returns to Architect. Live production remains `8559701df6e07ab4f16978667a974e8502c40afc`. Local tracked tree clean, ahead two; no production push.

- R03 `5c7f3e72aff4ffa015d068dc0dc08fbc3083dfce`, parent `8559701df6e07ab4f16978667a974e8502c40afc`.
- R05 and scalar retirement follow-up `0ec4c1b67b0031985bbfa04a2ff03b30987f3fe4`, parent `5c7f3e72aff4ffa015d068dc0dc08fbc3083dfce`.

R03 changed AbstractLovBase, JInvLOV and JInvFileChooserLov. Both baseline REDs exited 1: a scalar equal-key miss bypassed JDBC via LovValidator, and Open accepted a nonexistent String path. Concrete hooks apply only to supported stock default routes. A configured scalar with a coherent visible first column verifies even equal keys, publishes the converted value only on true/success, and avoids equal notifications. Direct one-arg remains nonpublishing. No global overload redistribution, no ValidMan policy change. Open accepts existing regular files; Save accepts a regular file or absent target with a directory parent. Typed File and String paths, null/empty, directory rejection, unsupported types and custom predicate escape were tested. Hidden-first/all-hidden and local markable preserve legacy two-argument routing; external one/two/both override cases passed.

Scalar uses the installed parser and fresh locally owned statement per check. Controlled JDBC observed nine executions/prepares/closes in the main mode; dynamic values, repeated binds, source replacement, context/column replacement and query failure passed. Additional RED showed retirement during a bind callback could execute SQL; corrected candidate closes the one owned prepare and executes zero additional queries, with no borrowed connection close. The exact stock PostgreSQL wrapper omits DUAL via installed context metadata. Actual database integration remains UNKNOWN.

R05 changed JInvLOV, JInvLOVChoiceDialog, JInvEntityLov, both chooser classes and the local markable handler in ChoiceFilterController. Actual scalar controller rejects OK with no row and accepts a row with a null result. Terminal tests observed publication before true, normal false without a result write, safe absent callbacks, no success after a thrown scalar setter, and no second notification after a throwing callback. Local markable retains Long marker values, directory retains optional fileName semantics, and both relative-name chooser paths passed to the boundary without showing. REDs for no-row OK, null entity callback and relative-name parent failures preserved. An initial chooser fixture failed at ViewContext setup and was corrected with an unshown Stage. File normal result mapping was already true/false. Full shown close/veto/reuse, native operator routes and F7/ValidMan replay remain unverified. Swallowed arbitrary JavaFX listener failures and general R02 atomicity remain deferred.

Exact baseline had 1,142 matching class/resource hashes. Offline Maven test-compile and diff checks passed. All original 53 javap entries matched after accounting for three additive protected overrides; no declarations removed. 171 dependencies and 58 original LOV-002 class hashes matched. Final 19 stock modes and three retained frozen modes exited naturally 0/0, zero timeouts. No shown group, Robot, real DB, full 80/ACT-016/WAIT run or frozen recompilation. Prior accepted evidence remains retained. Next shown groups are enumerated in `remaining-shown.txt`.

Evidence root `D:\Java\Projects\fore25\target\lov-004`.
- `cumulative.patch`, 41131 bytes, SHA-256 `db20307dc4fbb7e7ec04a757fa32ce7e0a8551b8758340b46d530656279f62c8`.
- `incremental-r03.patch`, 20082 bytes, SHA-256 `c4a8d32337fed8b040f3c99c94477c14389e7d5cf4087441af1da2f0223fcdaf`.
- `incremental-r05.patch`, 26231 bytes, SHA-256 `aaac245d48ac8fb0e531305b821f01d1bcfd799beda6f6c4106c657ac7cdbd53`.
- `artifact-sha256.csv`, SHA-256 `eda7326314493b1b3c13b2db564e0cdd5b8b5c429f54a53a3cb3ea0805dcc4d4`.

## Reply LOV-004A — stock scalar admission correction

Local candidate ready for independent review. Writer turn returns to Architect. Live production remains `8559701df6e07ab4f16978667a974e8502c40afc`. Local tracked tree clean, ahead three. No production push.

- Reviewed parent `0ec4c1b67b0031985bbfa04a2ff03b30987f3fe4`, preceding R03 `5c7f3e72aff4ffa015d068dc0dc08fbc3083dfce`.
- Correction `1235b8a09bb69efcf0c4833a36055601292897d2`, sole parent `0ec4c1b67b0031985bbfa04a2ff03b30987f3fe4`. Changed JInvLOV.java and LovStockCheckSmoke.java.

R1 confirmed on exact parent (all 1,142 class/resource hashes matched). Loss of SQL or context let real LovValidator accept and publish 2 with the previous single JDBC query unchanged. Closed coherent null/config-invalid cases also failed baseline assertions. Supported coherent default now rejects nonnull invalid configuration before query or publication. Both overload routes and the true/false equal/unequal matrix were exercised where applicable. Live optional null takes no SQL; closed coherent default rejects null without writing. Hidden-first/all-hidden and local markable preserve deferred validation routes. An unconfigured no-column frozen consumer and external custom overload cases passed.

R2 confirmed. Baseline bind-time SQL mutation executed stale SQL and published 2; retirement in the publication listener returned success despite closure. The correction snapshots actual SQL/context/selected column identity and metadata/parameter source, checks that snapshot before execution, before publication and before success, and rechecks retirement. Four bind-mutation fixtures (SQL, context, column, callback replacement) had zero additional executions and four additional owned prepares/closes. A change at JDBC result delivery completed one additional SQL execution and rejected before publication. Listener retirement rejected success after the already-delivered scalar write, with no rollback or reopened query. Positive dynamic callback kept exactly one evaluation per actual bind occurrence (two bind positions), and false left the scalar alone. No borrowed connection close. The parent had five expected REDs (child 1), plus a passing dynamic control. Raw results preserved.

Exact candidate gates: offline Maven test-compile and diff check passed. All original 53 scoped ABI entries matched after the same three prior additive protected overrides. 171 dependencies and 58 original LOV-002 class hashes matched. All 26 non-shown modes and three retained frozen modes exited naturally 0/0, zero timeouts. Controlled JDBC only. Actual Oracle/PostgreSQL and arbitrary external listener failures remain UNKNOWN/deferred.

Existing shown regression group is prepared in RunPendingShown.ps1, with separately compiled close/F7 support probes and independent preflight; it was not run. Integrated real modal/veto/reuse/F7 replay fixture and native operator interaction still pending. remaining-shown.txt describes the exact remaining cases and the cumulative 80/ACT-016/WAIT groups. No desktop release assumed, no Robot, no visible/native windows and no frozen recompilation.

Evidence under `D:\Java\Projects\fore25\target\lov-004a`:
- `cumulative.patch`, 51397 bytes, SHA-256 `e9bf1e133af43d7547fa0026ddaeba3ae8484cb583c044ddba1b676c3b2563d9`.
- `incremental.patch`, 15285 bytes, SHA-256 `af721feaa4792131878db19b96efbd6aaa8547e8207728ec34ef90a721362d87`.
- `artifact-sha256.csv`, SHA-256 `86223ec71a4b21bf19d5fac86660f5a0bfc7c207c219a3ccaffc0bad95e254fd`.
