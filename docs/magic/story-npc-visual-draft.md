# Story NPCs and fighters — visual review handoff

Prepared for Gemini Helium (Medium). This is a draft. The companion [roster worksheet](story-visual-roster.md) is the work queue. No row is visually approved just because a file exists.

## First deliverable — full Guild Master skin replacement

Evan wants the entire base skin replaced for each confirmed story counterpart. Changing the hair, tint or costume accessories alone does not meet the request. Begin with one person. The other five actors in the first review set are comparison controls.

1. Start without an upload. Design an original elder guild leader who looks warm in conversation and commanding in battle. Give him swept-back silver hair, a close square beard, dark expressive brows, deep smile lines and a weathered complexion. Use a midnight-blue long coat over a copper waistcoat, a cream shoulder wrap pinned with a bronze oak leaf, stitched cuffs and dark leather boots. Carry the wrap diagonally across the back. Keep the eyes readable at ten blocks. No recognizable character replica.
2. Draw a complete 64×64 standard-width player skin including face, scalp, torso, arms, legs, boots and back. Use the outer layer for raised lapels, cuff edges and hair depth. Check the Minecraft UV layout and alpha. Keep the asset outside the set overwritten by automatic regeneration. If Evan later uploads a specific skin for adaptation, document its intended role and keep that work separate from the original pilot.
3. Select the replacement for person ID guild_master only. The trial proctor uses the same base texture. Preserve its appearance and that of guild_master_envoy. Check the existing BEARD and MANTLE overlays in ResidentLayer. Suppress any duplicate geometry only for the replacement while it is actually applied. Preserve the original fallback if the asset is unavailable.
4. Show Evan the old and new Guild Master from the front, side and back beside the unchanged proctor. Verify all seven chapter references in the worksheet, including an existing saved NPC. Check quest markers and interactions. Do not scale the hitbox or change dialogue.
5. After pilot approval, repeat with an individual original design or supplied artwork and a confirmed mapping for each applicable resident and fighter. Record the asset, role, affected encounters and before/after captures per identity. Keep unrelated background characters unchanged.

## Assignment and boundaries

Make the people in FairyCraft easy to identify by face, silhouette and role across conversations, combat and later appearances. Preserve the existing world's original visual language. Use original art. Do not recreate identifiable anime characters from web images, traced frames, downloaded skins or another mod. If Evan supplies character artwork for adaptation, inventory those attachments and identify exactly which rows they cover. Keep unprovided designs original. When a role is ambiguous, show Evan the in-game actor and quest context before changing that identity.

Start with the audit and one small comparison set. Do not repaint the whole cast before Evan reviews that set. No quest pacing, dialogue, spell, drop, faction, AI, hitbox, spawn, progression, combat, movement or release changes. Do not rename people or replace the character IDs. Do not start the quest-pacing draft in this task.

## 1. Establish the correct baseline

- Read AGENTS.md, CLAUDE.md and docs/magic/visual-style-guide.md. Start a separate work branch from current main after implementation is authorized. Suggested name is magic/story-npc-visual-review. Read the handoff on that branch and record the base SHA, latest release tag and actual installed jar version separately. Check whether other work touches the same files.
- At review time main was 663a9ef. PR #299 had merged. The installed NeoForge 0.9.beta jar predated its resident layers. Use a fresh build of main for the before pictures. An older installed jar is useful to explain a difference, never as the only design baseline. Do not change the player's installed pack.
- Create a short HANDOFF.md with completed IDs, remaining IDs, current screenshots, commands, failures and next step. Commit checkpoints on the work branch. Do not merge, tag, publish, overwrite a release or push to main.

## 2. Audit the existing cast before editing

Paths for Java below start at common/src/main/java/com/arcaneguilds. Data starts at common/src/main/resources/data/arcaneguilds. Textures start at common/src/main/resources/assets/arcaneguilds/textures/entity/quest.

1. Read quest/QuestCatalog.java. Enumerate quest_npcs/*.json by filename. For quests/*.json with kind story, join giver, turn_in (defaults to giver), and talk targets to person IDs. Read the relevant start, task and done text for each appearance. Also inspect guide_* entries, hidden actors, scripted allies, scene actors and transforms. Do not assume a dash in the worksheet means unused.
2. Baseline has 97 residents with 49 base look keys. Thirty people are directly referenced in the 15 story chapters. Another 15 guide IDs need separate review. Prioritize those 45 people. Check the other 52 for shared-texture regressions and additional scripted appearances. Recompute the counts on the working revision and document any difference.
3. Review all 119 story defeat tasks. There are 108 story_mage uses of 74 distinct look keys and 11 story_beast uses. Task numbers in the worksheet are one-based. Deduplicate screenshot work only when the effective outfit, tint, scale, form and model are identical. Keep a record for every encounter including repeated appearances. Beast models are a separate review path. Never route them through a player skin.
4. For each row record the role in the quest, actual model and texture, rendered accessories, same-person links, shared assets, observed issue, proposed action, before evidence, after evidence and verdict. Use **keep**, **revise**, **needs Evan** or **unseen**. A name match or passing test cannot change unseen to keep. Map a resident to an enemy only when the story establishes that identity. Shared uniforms can be intentional.
5. Sort by impact. Fix missing textures, wrong actors and identity changes first. Next address unrelated lookalikes, obscured faces and clipping. Leave a good existing design intact. For each planned edit list every other user of its texture or accessory before touching it.

## 3. First review set

Capture these six together and individually. Only change the Guild Master in the pilot. Other design ideas below are deferred. The visual suggestions are starting points for original designs, subject to what the before images show. Use two distinguishing features per named role, including at least one readable without colour.

| Person or encounter | What to check | Candidate change if needed |
| --- | --- | --- |
| guild_master | Appears in seven chapters. Compare directly with s_class_trial_proctor, which also uses guild_master. | Use the full replacement procedure above. Keep the official unchanged. |
| s_class_trial_proctor | Compare front, side and back against the leader with name tags hidden. | Verify the official still uses the original base and trial equipment. |
| celestial_mage_ally | Key Bearer in Loke uses guild_mage, shared by six people. Inspect book, halo and costume layers together. | Use a split hem and brass clasp pattern. Keep one readable focal accessory and remove visual overlap. |
| author_son | Daybreak speaker shares townsfolk with nine others. Check the spectacles and book. | Separate brows from glasses, add an ink-stained cuff and clarify the book outline. |
| daybreak / slip_past_the_patrol / Mansion Guard | Check the shoulder piece during an attack and compare with the captain. | Keep the patrol uniform simple and show an open neckline. |
| daybreak / captain_of_the_hired / Mansion Captain | Compare the cape and sword with the patrol and the Duke's hired guard. | Preserve the shared uniform but make the captain readable by the cut of the cloak and collar. |

Bring Evan a labeled before/after sheet, one sentence per change, and a list of uncertain identities. Show actual rendered results. Stop the art rollout at this review point. After approval, work in small batches by chapter, reusing approved recurring identities. Include a resident, an ordinary fighter and a boss in later reviews where present.

## 4. Implementation map

| Component | Required behavior |
| --- | --- |
| quest/QuestNpc.java and quest/client/QuestNpcRenderer.java | The saved person and look are different fields. The renderer reads npc.look() for the base texture. Preserve quest markers and labels. Check freshly spawned and already saved actors. |
| quest/client/ResidentLooks.java and ResidentLayer.java | Personal layers use npc.person(). Keep the profile for every registered person. Check actual rendered faces and silhouettes, not just unequal records. |
| quest/client/StoryOutfits.java | Resident extras use person ID. Fighter extras come from the task when nonblank and otherwise fall back by look. Inspect both paths before adding another item. |
| quest/client/StoryMageRenderer.java | Check visible equipment, crouching, held items, arm movement and scale. Do not change combat reach or body dimensions. |
| quest/client/StoryBeastRenderer.java | Verify the intended model appears in every beast encounter. File unrelated creature redesigns separately. |
| tools/art/quest_skins.py | Inspect the existing generator and its outputs. Add reproducible original texture definitions where applicable. Run from the repository root, review the diff, and regenerate twice to check stability. Do not ship unrelated PNG churn. |

**Shared asset rule.** For a personal face change on a shared skin, create a separate namespaced texture key and select it by stable person ID on the client. Keep the existing fallback for unknown IDs. Check resource-pack and custom look behavior before overriding anything. Never globally repaint guild_mage, townsfolk, rune_knight or another shared texture for one person. Saved QuestNpc entities retain look in NBT, so changing only a JSON default can leave previously spawned NPCs unchanged. Prefer a scoped client mapping over rewriting saves. If a fighter has only a shared look key and needs a separate identity, document the exact affected tasks and propose a narrowly scoped visual key before changing shared quest data.

**Concrete collision test.** black_market_broker uses ogre_collector. The X791 debt collector, doorman and club carrier also use that base. They differ in scale or equipment. A change to one must not unintentionally alter the others. Capture all four if that asset changes.

**Skin quality.** Use the existing 64×64 standard-width player UV layout. Inspect head sides, hairline, top, back, both arms, sleeve seams, boot soles and outer-layer transparency. Keep pixels crisp. Shade cloth folds, trim and hair in small deliberate clusters. Avoid transparent gaps on visible base faces, baked-in name tags, oversized headwear, duplicate tools and overlapping coplanar layers. Prefer a texture edit over new per-frame geometry. No new particles, animation system, network traffic or server logic.

## 5. Prove it in the client

1. Read magic/client/ContentBench.java and quest/QuestProbe.java. The existing lineUp sorts active person IDs alphabetically, five per image. The worksheet gives the expected people-N image and one-based spawn slot for the bundled set. Verify the active catalog before trusting those numbers. Expect 20 images for 97 people. Label the evidence with IDs outside the game view.
2. The existing bench's handful of named bosses does not cover all story fighters. Add a test-only deterministic capture list using the actual quest task, preserving look, extra, scale and tint. Include all unique variants in batches. Use a fixed angle, daylight, consistent exposure and matching distance for each comparison. Confirm no actor is hidden by another. Restore test state afterward.
3. In .github/workflows/ci.yml the content-pictures job at the baseline runs only for two older branches. A green generic bench is insufficient. Run FC_BENCH_CONTENT=1 ./gradlew :neoforge:runBenchClient and inspect neoforge/run-bench/screenshots/fairycraft-bench/auto/content/. If CI is needed, append only the work branch to the existing job condition. Preserve the previous branches and gates. Verify the job actually ran and printed the expected images.
4. Capture each changed design in daylight and at night, front, three-quarter and back. Check at conversation distance and 10 blocks away, with and without name tags. Include an in-world shot with the ! or ? visible. For fighters include idle, attack and crouch where relevant. Check both loaders, relog, resource reload and at least one old-save actor in a disposable copy. Follow AGENTS.md section 5. Keep large captures outside Git.
5. Run ./gradlew :common:test --tests '*ResidentLooksTest' --tests '*StoryShowLookTest' and ./gradlew build. Run the NeoForge GameTests and both client benches. Add tests for unresolved textures, invalid keys, unintended shared overrides and fallback behavior. Existing ResidentLooksTest checks distinct profiles. StoryShowLookTest checks resources and model coverage. Neither measures resemblance, quality or clipping.

## 6. Exit criteria and report

- Every worksheet row has a verdict and evidence or an explicit blocker. List unseen and unresolved rows by ID. Never report the full roster complete from the pilot.
- No unrelated visual changes, missing textures, new clipping, broken markers or quest interaction regressions. Confirm a speaker still offers and accepts a quest and a fighter still credits its objective.
- Post a compact table of reviewed, kept, revised, pending and blocked counts separately for residents and encounters. Include base SHA, work SHA, before/after links, individual test outcomes and the exact list of files changed. Distinguish compiled, rendered, reviewed, merged and released.
- End with numbered recommendations and identify the next one or two batches to prioritize. Wait for Evan's review. Never merge or publish.
