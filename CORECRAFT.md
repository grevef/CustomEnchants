# CoreCraft's version of CustomEnchants

Branch `corecraft`, based on CustomEnchants 1.0.0 by Lino. Changes: everything players see is in Norwegian (enchantment names, menus,
items, messages, sub-commands such as `/ce butikk`), `/fortryllelser` alias, no enchantments in the `spawn` world, kits only for staff
(`customenchants.kits` / `customenchants.kit`), books never destroy equipment (`general.break-on-failure: false`, the original default).
Ids, permissions and item data are unchanged. Build without Maven: `corecraft-bygg.sh <folder with the Paper libraries>` (Java 25).
