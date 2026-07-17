---
name: verify
description: Runtime-verify sortbox against a live Fabric 26.1.2 server with a mineflayer bot and RCON oracle (scoped to sortbox/ — use this instead of the unscoped "verify" skill when the files being changed are under sortbox/)
---

# Verifying sortbox

Build, then run the ready-made end-to-end script in the mc-test-harness repo:

```bash
cd /c/Users/k33bz/sortbox && ./gradlew build -q
cp build/libs/sortbox-*+26.1.2.jar ../mc-test-harness/server/mods/
cd ../mc-test-harness && node scripts/verify-sortbox.js
```

`scripts/verify-sortbox.js` boots the harness server (sortbox in `server/mods/`),
bridges a mineflayer bot via ViaProxy, and asserts through RCON `data get`:
the double-click gesture on real window slots, alpha vs id order (via the
redstone/redstone_block divergent pair), merge on/off count preservation,
quick-stack (main inventory only, hotbar untouched), player-inventory sort,
and that a filled-slot double-click is never hijacked. Exit 0 = all passed.

Gotchas:

- Player settings persist in the harness world's `config/sortbox_players.json`
  across runs — the script pins them at the start; keep that if you add phases.
- The open-window round-trip through ViaProxy occasionally drops; `openChest()`
  already retries 3x. A trailing `read ECONNRESET` after the checks is teardown
  noise, not a failure — trust the `=== verify-sortbox ===` summary line.
- Server boot is ~60-90s; full run ~3 min.
