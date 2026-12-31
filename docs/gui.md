---
title: "Configurable Menus"
layout: default
nav_order: 1
permalink: /gui/
parent: "Configuration Reference"
---

# Configurable menus

Edit `plugins/EzGenerators/gui.yml` and run `/generators reload`. Existing servers receive the default file on startup. Unspecified text uses the configured language.

## Layout

```yaml
main:
  size: 27
  title: "&2Generator Upgrades"
  entries:
    cobble:
      slot: 11
      material: COBBLESTONE
      name: "&eCobblestone"
      lore: ["&7View {type} upgrades"]
    basalt: {slot: 13, material: BASALT}
    obsidian: {slot: 15, material: OBSIDIAN}
levels:
  size: 54
  slots: [10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25]
  titles:
    cobble: "&eCobble levels"
  icons:
    cobble: COBBLESTONE
    basalt: BASALT
    obsidian: OBSIDIAN
  name: "&6Level &e{level}"
  lore:
    current: ["&aCurrent level", "&7Cost: {cost}"]
    unlocked: ["&bUnlocked"]
    next: ["&eClick to upgrade", "&7Cost: {cost}", "&7Island level: {island}"]
    locked: ["&8Locked"]
  overrides:
    cobble:
      2:
        material: IRON_ORE
        name: "&fIron tier"
        lore: ["&7Cost: {cost}", "&7Permission: {permission}"]
  navigation:
    back: {slot: 49, material: ARROW, name: "&7Back"}
    previous: {slot: 45, material: ARROW}
    next: {slot: 53, material: ARROW}
filler:
  enabled: true
  material: GRAY_STAINED_GLASS_PANE
  name: " "
```

Sizes must be multiples of 9 from 9 to 54. A level size of 0 chooses automatically. Slots start at 0. Omit `levels.slots` to fill available slots in order. Levels paginate when they exceed available slots. Navigation slots are reserved, and conflicting slots are reassigned. Omit navigation slots to use the bottom-right positions. Invalid materials and sizes use defaults.

## Text and actions

Text supports `&` color codes. Level text and lore support `{type}`, `{level}`, `{cost}`, `{status}`, `{island}` and `{permission}`. The last two show the configured island minimum and permission node. Main entry text supports `{type}`.

Lore overrides replace the default lines for that state. Leave a state unspecified to retain the localized default. Use `messages/` to customize translated default labels. Button actions and purchase requirements remain controlled by the plugin.
