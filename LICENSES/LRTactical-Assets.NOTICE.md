# LRTactical resource provenance and conditions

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

## Files, adaptation, and removal

[`LRTACTICAL_ASSETS.tsv`](../LRTACTICAL_ASSETS.tsv) records original paths and Git blob ids, shipped SHA-256 checksums, adaptation, upstream committers and classifications. The independent `src/lrtactical_assets/resources/` root contains 273 recorded files (including functional data/recipes as well as art); `build.gradle` includes that root in the jar. Six original-art files replace main-resource placeholders. Five placeholders predate this import; the flammable-effect icon is an independently generated fallback for withdrawal. All six are retained outside the resource source set under `src/lrtactical_placeholders/resources/`, with their hashes and the exact added JSON keys in `src/lrtactical_placeholders/restore.json`. English/Chinese language files and `sounds.json` only gain previously missing keys. Other mod-specific or loader data remain in the main resource root.

Models, textures, animations, audio, and scripts in the recorded set are unchanged. Seven recipe JSON files adapt the ingredient tag `c:leather` to `c:leathers`; see the ledger. A `-` in its final `note` column means there is no additional note. Resource import does not by itself establish functional game support: corresponding NeoForge code, dedicated server, clients and multiplayer must be validated separately.

```sh
python3 scripts/port_lrtactical_assets.py                  # offline ledger/disk check
python3 scripts/port_lrtactical_assets.py --original DIR   # also check pinned original blobs
python3 scripts/port_lrtactical_assets.py --original DIR --write  # re-import
python3 scripts/port_lrtactical_assets.py --remove         # remove recorded set and restore placeholders
python3 scripts/port_lrtactical_assets.py --verify-withdrawn  # check the recorded removal
```

`DIR` is an extracted checkout of the original pinned commit. The script checks each source blob and each adapted result. Removal first verifies recorded bytes and backups; changed recorded files, unrecorded entries in the isolated root, and symlinks or special files in recorded paths cause a refusal. The ledger and restore metadata are checked before reading. This preflight is not transactional: concurrent edits or later I/O failures can still leave a partial change. Keep a backup and do not edit the checkout while import or removal is running. It removes `ship` entries, restores `override-main` placeholders and removes recorded additions from merged JSON maps while preserving unrelated keys. Entries classified `skip` are **not** removed; neither are unrecorded or renamed copies elsewhere, and `--verify-withdrawn` does not prove their absence or legal sufficiency. The flammable placeholder can be reproduced with `scripts/gen_effect_icons.py --output-dir DIR` in a separate directory. The stock-resource smoke definition and workbench fallback model paths are checked in a temporary-copy test, but not in a running game. Review remaining functional data, code and notices, and run the relevant build and game tests before distributing a version after full or partial removal. For a partial objection, identify the files with the contributor and review dependent definitions instead of assuming a committer is the artist.
