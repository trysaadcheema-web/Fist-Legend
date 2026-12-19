# Decisions

- Keep the project single-module and retain the existing Compose Canvas game loop while extracting domain and content seams in small buildable steps.
- Simulation frequency is fixed at 60 Hz. Catch-up is limited to eight steps per rendered frame and accumulated elapsed time is capped at 0.20 seconds to avoid lifecycle-resume stalls.
- Inputs are sampled per rendered frame and reused for catch-up steps. A later networking pass should switch to frame-stamped inputs.
- The current color-token palette in `Theme.kt` remains the visual source of truth until the design-system extraction phase.
- Economy values are integer virtual coins only. No real-money purchase, advertising, or cash-out is planned.
- Cosmetic catalog price curve: Common 240+, Rare 560+, Epic 1,050+, Legendary 1,800+ virtual coins; generated variants add up to 140 coins. Dedicated gear/weapons use hand-set prices. Daily challenges award 80–100 coins; weekly win challenge awards 350; chapter/cup prizes are separate.
- Training is six short 20-second timing/rhythm drills, with 3 daily energy units and a 1–2 point base stat reward. Owning gym equipment adds one training point. Attributes cap at 20.
- Combat is a best-of-three round match with a 99-second round timer. Each round restores health and resets energy; a 2-round lead ends the match early.
- Team relay is a local CPU best-of-three. The player rotates through a small ally lineup; the first side to two duel wins completes the series.
- Network support remains a local 1v1 implementation. The NPC bracket simulator and its virtual-coin escrow rules are local-only and do not imply network tournament betting or spectators.
- Generated cosmetic-layer items use a single equipped cosmetic slot in the current save model. Their color maps onto the matching visual layer; the inventory also provides three slots that remember one equipped item each.
- Android requires `INTERNET` permission for local TCP sockets. Multiplayer will use it only for local peer connections; no internet endpoint or service is part of the game.
- Keep Bluetooth permissions and the existing local TCP multiplayer during refactors; retain landscape immersive presentation and `minSdk 24`.
- This workspace is mounted outside a Git repository, so phase commits and pushes cannot be created from this checkout. Keep each phase's changes independently reviewable and report the limitation.
- Content names and move definitions authored for this project are original. Combat visuals remain stylized and non-graphic, with melee only.
