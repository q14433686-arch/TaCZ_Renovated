# Refit option (variant / slot adapter) rule tests

Compiles the **production** `CommonAttachmentVariantIndex`, `CommonSlotAdapterIndex`,
`SlotAdapterHelper`, `VariantHelper` and `AllowAttachmentTagMatcher` against in-memory resource
doubles, then asserts the rules the server applies when it accepts or rejects a refit option.

Covered:

* variant `targets` (explicit ids) and `target_tags` (expanded once through attachment tags),
  including `sort` clamping and rejection of a variant whose data file or display is missing;
* slot-adapter `allowed_attachments` with literal ids and `#tag` references, malformed entries
  never widening a slot, and an adapter being rejected when it does not name a real slot;
* adapter offer rules: only tags under `adapter/` reach the offer list, sorted by pack `sort`,
  and only adapters whose `slot` matches;
* a **selected** adapter overrides that slot's allow list (donor semantics, not a union), while
  clearing it is only correct when the mounted part is still directly allowed;
* stale selections: an adapter the pack no longer offers, or whose index disappeared, is not
  effective and falls back to the gun's own allow tags;
* variant ids round-tripping through the stack's custom data, and a malformed stored value
  reading as "no variant" instead of throwing during rendering;
* cyclic attachment tags terminating instead of overflowing the stack.

Not covered here: model/texture loading, `GunRefitScreen` buttons, the C2S selection payload,
NeoForge channel negotiation, or an actual client/server session. Those are graded by the full
build and remain unverified on a live game.
