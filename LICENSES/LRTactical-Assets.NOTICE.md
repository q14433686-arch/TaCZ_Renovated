# LRTactical resource provenance and conditions（1.21.11 NeoForge line）

## Original work and scope

- Original: [LesRaisins Tactical Equipements](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements), programmer xjqsh and multiple art contributors, including LeComte.
- Original statement: **Code: GNU GPL 3.0; Art Assets: All Rights Reserved**. The original bundled pack identifies `LesRaisins Studio` and `All Right Reserved`.
- This is an **unofficial** port. These art assets are **not** relicensed as GPL merely because they are bundled with GPL code.
- Original source pin: [`cd7a39ccd681f15c5953f1b76d108458fc983e7c`](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements/tree/cd7a39ccd681f15c5953f1b76d108458fc983e7c). This branch imports the separately recorded result of sister Fabric snapshot [`1e7d2fa5b316109c5eba0a961ce436d3f99dbe28`](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/tree/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28), with NeoForge-specific integration retained here.

## Basis, not a blanket license

The sister Fabric port maintainer's request and the original programmer's response are recorded in [issue #28](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements/issues/28#issuecomment-7792133309). The request undertook to credit the original, retain All Rights Reserved, avoid relicensing, identify the port as unofficial, and respond to withdrawal or changed conditions in the next version. xjqsh's response was:

> 如果只是移植版（虽然你把它和tacz本体揉一块了，但是我姑且还是认为它是某种移植版），只要不拿去卖，你要用的话就用吧，不是特别所谓
>
> 但是，得说明一下，这不是正式授权（我也没法给你开这种东西），因为lrt的美术资产由多位作者完成，我无法代替所有人做决定，一个个去问也不现实，所以如果哪天有作者有异议，我们还是会尊重他的想法

This is explicitly **not formal authorization**, and does not represent permission from every artist. The request named the sister Fabric port, not this separate NeoForge repository; adopting the same conditions here does not by itself establish an additional grant. The maintainer of this NeoForge line has confirmed responsibility for applying the sister project's same informal basis and restrictions to this port.

As in the [sister notice](https://github.com/q14433686-arch/TaCZ_Refabricated_Unofficial/blob/1e7d2fa5b316109c5eba0a961ce436d3f99dbe28/LICENSES/LRTactical-Assets.NOTICE.md), these assets are to be included only with this unofficial port, not extracted or redistributed separately. They must not be sold or put behind a paid access requirement. If an author considers a platform's download-based payout to be selling, disable that payout or remove the relevant assets from that distribution. If any contributing author objects or changes their conditions, respect that objection and remove the affected works in the next version; remove the set if required. The source list records committers as provenance clues, **not** as definitive individual art authorship; clarify the affected files with the author when needed.

## Files and adaptation on this branch

[`LRTACTICAL_ASSETS.tsv`](../LRTACTICAL_ASSETS.tsv) records original paths and Git blob ids, shipped SHA-256 checksums, adaptation, upstream committers and classifications. It has 307 rows: **273 `ship`**, **6 `override-main`**, **3 `merge-main`**, and **24 `skip`** (NeoForge code/metadata not copied from the original resource tree).

- `src/lrtactical_assets/resources/` contains **274 files** in this branch: the 273 `ship` entries plus 1 `override-main` entry; `build.gradle` includes this resource root in the jar (see build.gradle "26.3 R2 对齐的 LRTactical 原作资产包").
- The remaining 5 `override-main` files replace existing files under `src/main/resources/`; the 3 `merge-main` entries (`en_us.json`, `zh_cn.json`, `sounds.json`) only add previously missing keys to the main resource files. The 24 `skip` entries remain in `src/main/resources/` as NeoForge code/metadata and are not part of the LR asset import.
- Models, textures, animations, audio, and scripts in the `ship` set are unchanged (`verbatim`, 272 entries); seven recipe JSON files adapt the ingredient tag `c:leather` to `c:leathers` (see the ledger); the three language/sound JSON merges only add missing keys. A `-` in the final `note` column means there is no additional note.
- This branch carries **no** `src/lrtactical_placeholders/` directory and **no** `scripts/port_lrtactical_assets.py` import/removal script. Resource import does not by itself establish functional game support: corresponding NeoForge code, dedicated server, clients and multiplayer must be validated separately.
- If a full or partial withdrawal is requested: back up first, remove the affected `ship` entries under `src/lrtactical_assets/resources/`, restore the five overridden main-resource files and strip the added keys from the three merged JSON maps, then re-run build and game tests before distributing. Do not assume all art was authored by the committer listed in the ledger.

This branch's 1.2.0 release performed dedicated-server + client regression on food/medicine/shield-hit sample flows; see the repository CHANGELOG and `docs/COMPATIBILITY.md` for the tested scope. Other LR items remain unverified where marked in those documents.