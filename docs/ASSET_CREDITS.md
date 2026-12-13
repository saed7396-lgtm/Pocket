# Third-party asset credits and provenance

This file records the provenance visible in the retained source archives, manifests, and bundled license notes. A missing license field is not permission to redistribute an asset.

## Pet, Pimon, and Hsin

- Source archives: \`pocket_familiar_sprite_pack.zip\`, \`paimon_pocket_familiar_sprite_pack.zip\`, and \`hsin_pocket_familiar_sprite_pack.zip\` under \`docs/art/source-packs/\`.
- The original ZIPs are preserved and imported before Android resource compilation.
- The archives do not currently provide a clear creator/license statement in the inspected file inventory. Record the original source URLs and license terms before any redistribution outside the current project.

## Blue-haired Girl

- Source archive: \`docs/art/source-packs/blue_haired_girl.zip\`.
- \`SOURCE_README.txt\` states that the three original user-provided sprite sheets are retained unchanged in \`source-originals/\`.
- The jump, fall, land, and dance strips are assembled from existing source poses; the README states that the original model, palette, outfit, and proportions are preserved and that the character was not stretched or redesigned.
- No creator/license statement was present in the inspected archive inventory. Confirm attribution and redistribution terms before external redistribution.

## Abby

- Source materials are fetched by the explicit \`.github/workflows/import-abby.yml\` maintenance workflow from the \`saed7396-lgtm/nothing-browser\` repository.
- The project owner confirmed the source asset was free to use. The upstream repository did not expose a LICENSE file in the inspected root, and the source manifest does not declare an author or license.
- Converted runtime strips and the supplied UI card are bundled in \`app/src/main/assets/special_characters/abby/\` and \`app/src/main/res/drawable-nodpi/special_abby_avatar.png\`.
- Keep the original source files and conversion history. Confirm any attribution requirements before redistributing the art separately.

## Red Bouncer

- Original source archive: \`docs/art/source-packs/special/RedBouncer.zip\`.
- The archive is preserved and imported during the Android build.
- Its manifest declares the character and animation metadata but does not include creator, source, or license fields. Attribution/redistribution terms remain to be confirmed.

## Sonic

- Original source archive: \`docs/art/source-packs/special/Sonic.zip\`.
- The archive is preserved and imported during the Android build.
- Its manifest declares 30 animation categories and 240 frames but does not include creator, source, or license fields. Attribution/redistribution terms remain to be confirmed.
- The source art was not modified during the current structural/visual audit.

## MonoPixelArt Test Warrior

- Creator: MonoPixelArt.
- Source: https://monopixelart.itch.io/character-pack
- License stated by creator: free to use in personal and commercial projects; do not resell or redistribute the asset pack as a standalone product.
- Included use: selected no-weapon PNG sprite strips and a preview for the independent MonoPixelArt Test Warrior profile.
- The original pack contains additional actions and variants that are not currently mapped into Pocket Familiar's state system.

## Male Hero

- Creator: Ozzbit Games.
- Asset name: \`male_hero_free\`, no-weapon variant.
- Bundled license: \`app/src/main/assets/special_characters/male_hero/LICENSE.txt\`.
- License terms in the bundled file: personal, non-commercial projects only; modifications are allowed; reselling as an asset/NFT is prohibited; required credit is **"Ozzbit Games"**.
- The app currently has no ads or paid features. Reassess this license before any monetization or commercial distribution.
- The original source ZIP is not included in this repository; the bundled runtime assets and license note are retained.

## Custom familiars

Custom familiars reuse retained Pet, Pimon, or Hsin artwork with user-selected names, personalities, tints, and procedural accessories. They do not introduce a separately licensed sprite pack.
