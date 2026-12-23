---
applyTo: "**/*.{scss,css,html,swift},**/*.component.ts"
---

<!-- Managed by dev-standards (stacks/common/instructions/design-language.instructions.md). Edit it in https://github.com/omkarchorghe16/dev-standards and run sync.sh; local edits are overwritten. -->

# Design language (web and mobile)

One look for every application. The web and mobile apps of a product use the same colour names, the same values and
the same behaviour. A product may change the palette in its theme file; it keeps the names and the rules.

## Colours

| Name | Dark (default) | Light | Use |
|---|---|---|---|
| background | `#202023` | `#f3f4f7` | page |
| surface | `#1e1e20` | `#ffffff` | cards, panels, dialogs |
| surface raised | `#26262a` | `#eceef3` | rows and controls on a surface |
| border | `#38383e` | `#d9dce4` | card and table lines |
| text | `#dedee6` | `#1d2330` | body text |
| text muted | `#92929d` | `#5d6678` | hints, labels, secondary detail |
| primary | `#4b8cff` | `#2563eb` | links, focus, selection |
| primary solid | `#2563eb` | `#134cca` | filled buttons (white text passes 4.5:1) |
| accent | `#f2ca63` | `#b45309` | highlighted page, favorite star |
| positive | `#35be84` | `#15803d` | gain, success |
| negative | `#eb707b` | `#c62835` | loss, failure |

## Rules

- Screens and components name a colour by its purpose, never by its value. Hex values live in the theme file only.
- Green and red mean gain/success and loss/failure, nothing else. Never colour alone: add a sign, an arrow or a word.
  Zero and missing are neutral.
- Missing values are `—`, never `0` or blank.
- Corners: 6 (controls), 10 (cards, dialogs), pill (badges). Spacing steps: 4, 8, 12, 16, 24, 32.
- Buttons: one secondary look (grey fill with an edge), one primary (solid blue), destructive (secondary with red
  text). Disabled is 50% opacity. Do not invent a fourth look on a page.
- Dialogs: heading, content, then buttons at the bottom right, Cancel before the action. A tap outside never throws
  away something typed.
- Every screen that loads has loading, content, empty and error (with a way to retry) states.
- Sentence case for headings and buttons. Write what happened and what the person can do; no internal names or
  provider text in messages.
