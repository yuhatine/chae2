# Harness skills inventory

Skills inspected in this agent environment and how they are used.

| Skill                                                                | Read       | Used for                                                                                                                  |
| -------------------------------------------------------------------- | ---------- | ------------------------------------------------------------------------------------------------------------------------- |
| `antislop` (core filter)                                             | Yes        | Anti-slop hard gates, purpose-gate rules, Delivery Gate, dials (ENERGY 2 / RHYTHM 2 / MOTION 1)                           |
| `antislop-ui`                                                        | Yes        | Color, layout, component, motion, empty/loading/error state rules for the shell, discovery, library, reader, and settings |
| `ui-styling`                                                         | Not loaded | Available; not needed because `DESIGN.md` plus antislop already define the component language                             |
| `ui-ux-pro-max`                                                      | Not loaded | Available; avoided to keep one design direction                                                                           |
| `taste-skill` (design-taste-frontend)                                | Not loaded | Available; superseded by `DESIGN.md`                                                                                      |
| `humanizer`, `karpathy-guidelines`, `opencode`, `ponytail`, `report` | Not loaded | Not applicable to this frontend build                                                                                     |

Version-sensitive integration was verified from installed package sources rather
than memory: `next-intl@4.17.4` locale cookie handling, `next@16.5.3` proxy.ts
convention, `@chakra-ui/react@3.38.0` createSystem/Slider API.
