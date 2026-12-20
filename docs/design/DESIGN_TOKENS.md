# DESS Design Tokens

These are proposed target values for the visual direction in
[UI_UX_DESIGN_SYSTEM.md](UI_UX_DESIGN_SYSTEM.md). The school palette follows
the [Smart Partshala reference](https://dribbble.com/shots/26325013-Smart-Partshala-Modern-School-Management-UI);
the sidebar neutrals take cues from
[RecruitSmart](https://dribbble.com/shots/27027875-RecruitSmart-Compliance-Management-for-School-HR-Systems).
They are synchronized with
dess-app/src/main/webapp/assets/css/tokens.css. Keep both files together in
any change that accepts a new value.

## Color

| Token | Proposed value | Use |
|---|---|---|
| --dess-primary | #0F5FA3 | Primary actions, active navigation, links |
| --dess-accent | #E2991C | Gold highlight and banner color |
| --dess-accent-soft | #FBF1DF | Pale gold tile and selected background |
| --dess-background | #F6F6F4 | Main application canvas |
| --dess-surface | #FFFFFF | Panels, forms, tables, and dialogs |
| --dess-overlay | rgb(15 15 15 / 45%) | Modal backdrop and navigation scrim |
| --dess-text | #0F0F0F | Main text |
| --dess-text-muted | #626362 | Secondary text |
| --dess-text-on-primary | #FFFFFF | Text on primary blue |
| --dess-text-on-accent | #0F0F0F | Text on gold |
| --dess-sidebar-background | #FAFAFB | Sidebar and compact navigation rail |
| --dess-sidebar-text | #0E0C10 | Sidebar labels and icons |
| --dess-sidebar-muted | #383C53 | Sidebar group labels and secondary details |
| --dess-sidebar-active | #E8F0F7 | Active destination background |
| --dess-border | #E1E1E2 | Decorative divider and table rules |
| --dess-border-strong | #B4BBAD | Emphasized divider or outline |
| --dess-border-control | #7F8C99 | Input and control outline |
| --dess-dot-color | #D4D4D4 | Dots on the sign-in and first-start canvas |
| --dess-blue-soft | #E8F0F7 | Pale blue tile and selected background |
| --dess-sage | #688778 | Secondary marker and icon color |
| --dess-sage-soft | #EBF0EC | Pale sage tile background |
| --dess-success | #356961 | Successful text and markers |
| --dess-success-soft | #E8F1ED | Success background |
| --dess-warning | #E2991C | Warning marker only |
| --dess-warning-strong | #81500B | Warning text |
| --dess-warning-soft | #FBF1DF | Warning background |
| --dess-danger | #B94C4C | Error and destructive marker or border |
| --dess-danger-strong | #9E3E3E | Error text and destructive hover |
| --dess-danger-soft | #F9EDED | Error background |
| --dess-info | #0F5FA3 | Information marker |
| --dess-info-strong | #0F5FA3 | Information text |
| --dess-info-soft | #E8F0F7 | Information background |
| --dess-seat-0 / -soft | #0F5FA3 / #E8F0F7 | Seating group 1 text and tile |
| --dess-seat-1 / -soft | #81500B / #FBF1DF | Seating group 2 text and tile |
| --dess-seat-2 / -soft | #356961 / #E8F1ED | Seating group 3 text and tile |
| --dess-seat-3 / -soft | #7A3E7A / #F4EAF4 | Seating group 4 text and tile |
| --dess-seat-4 / -soft | #9E3E3E / #F9EDED | Seating group 5 text and tile |
| --dess-seat-5 / -soft | #43536B / #E9EDF3 | Seating group 6 text and tile |

The institution banner may use a blue-to-gold gradient made from the primary
and accent colors. Keep text within a single color region. Do not place white
text over gold or gold text over white. The sidebar uses a near-white surface
and the DESS blue active icon; the RecruitSmart purple is a reference color,
not a DESS token.

Use --dess-sage as a marker or icon color, not normal text on white; its
contrast is below 4.5:1. Do not use --dess-warning as text. Use
--dess-warning-strong. Keep text dark on pale summary tiles.

### Checked contrast pairs

These pairs meet the listed text contrast target. Unlisted pairs are not
approved by this table.

| Foreground | Background | Ratio |
|---|---|---:|
| --dess-text | --dess-surface | 19.2:1 |
| --dess-text-muted | --dess-surface | 6.0:1 |
| --dess-text-muted | --dess-background | 5.6:1 |
| --dess-text-muted | #E1E1E2 | 4.6:1 |
| --dess-sidebar-text | --dess-sidebar-background | 18.7:1 |
| --dess-sidebar-muted | --dess-sidebar-background | 10.4:1 |
| --dess-text-on-primary | --dess-primary | 6.6:1 |
| --dess-text-on-accent | --dess-accent | 8.0:1 |
| --dess-success | --dess-surface | 6.3:1 |
| --dess-info-strong | --dess-info-soft | 5.7:1 |
| --dess-success | --dess-success-soft | 5.5:1 |
| --dess-warning-strong | --dess-warning-soft | 6.1:1 |
| --dess-danger-strong | --dess-surface | 6.5:1 |
| --dess-danger-strong | --dess-danger-soft | 5.7:1 |
| --dess-seat-0 | --dess-seat-0-soft | 5.7:1 |
| --dess-seat-1 | --dess-seat-1-soft | 6.1:1 |
| --dess-seat-2 | --dess-seat-2-soft | 5.5:1 |
| --dess-seat-3 | --dess-seat-3-soft | 6.4:1 |
| --dess-seat-4 | --dess-seat-4-soft | 5.7:1 |
| --dess-seat-5 | --dess-seat-5-soft | 6.7:1 |

For controls, --dess-border-control measures 3.4:1 against white and 3.2:1
against the proposed canvas. The lighter border token is for separation; do not
rely on it alone to identify an interactive control.

WCAG 2.2 AA requires 4.5:1 for normal text and 3:1 for large text. The
non-text contrast criterion applies to visual information needed to identify
controls and states. Check actual foreground and adjacent background pairs;
a palette table does not establish conformance for every page.

## Typography

| Token | Proposed value | Intended role |
|---|---:|---|
| --dess-font-size-brand | 1.125rem / 18px | Product or institution identity |
| --dess-font-size-page-title | 1.75rem / 28px | Page title |
| --dess-font-size-section-title | 1.25rem / 20px | Section title |
| --dess-font-size-component-title | 1rem / 16px | Card or panel title |
| --dess-font-size-body | 1rem / 16px | Body and form text |
| --dess-font-size-table | 0.875rem / 14px | Dense table content |
| --dess-font-size-label | 0.8125rem / 13px | Labels, hints, and badges |
| --dess-font-size-meta | 0.75rem / 12px | Secondary metadata only |
| --dess-line-height-heading | 1.2 | Headings |
| --dess-line-height-body | 1.5 | Body, labels, and controls |
| --dess-line-height-compact | 1.35 | Dense table rows |
| --dess-font-weight-regular | 400 | Body text |
| --dess-font-weight-medium | 500 | Labels |
| --dess-font-weight-semibold | 600 | Section and panel titles |
| --dess-font-weight-bold | 700 | Page title and key values |

Inter may be used when bundled with the application. Otherwise use a
system sans-serif stack. Do not rely on a font installed only on the
developer's computer.

## Spacing, layout, and controls

| Token | Proposed value | Intended role |
|---|---:|---|
| --dess-space-0 | 2px | Hairline gap |
| --dess-space-1 | 4px | Tight inline gap |
| --dess-space-2 | 8px | Compact control gap |
| --dess-space-3 | 12px | Related element gap |
| --dess-space-4 | 16px | Standard component spacing |
| --dess-space-5 | 20px | Section spacing |
| --dess-space-6 | 24px | Standard page gutter |
| --dess-space-8 | 32px | Large section spacing |
| --dess-content-max | 1440px | Maximum content width |
| --dess-sidebar-width | 240px | Wide-screen sidebar |
| --dess-sidebar-collapsed-width | 72px | Compact icon rail |
| --dess-sidebar-drawer-width | min(88vw, 320px) | Mobile off-canvas drawer width |
| --dess-header-height | 64px | Top navigation |
| --dess-brand-mark-size | 40px | Product mark |
| --dess-control-height | 40px | Standard control height |
| --dess-control-height-sm | 32px | Compact control height |
| --dess-touch-target | 44px | DESS target size for touch |
| --dess-sidebar-toggle-size | 44px | Sidebar show/hide control |
| --dess-dialog-width | 760px | Maximum default dialog width |

The 44px target is a DESS usability goal, not the WCAG 2.2 AA minimum.
WCAG 2.5.8 AA specifies 24 by 24 CSS pixels with exceptions; 44 by 44 is the
enhanced target-size criterion in 2.5.5 AAA. Check spacing between neighboring
controls too.

## Shape, depth, and focus

| Token | Proposed value |
|---|---|
| --dess-radius-sm | 8px |
| --dess-radius-md | 12px |
| --dess-radius-lg | 16px |
| --dess-border-width | 1px |
| --dess-shadow-panel | 0 2px 12px rgb(15 15 15 / 6%) |
| --dess-shadow-dialog | 0 18px 44px rgb(15 15 15 / 18%) |
| --dess-focus-ring | 2px white gap, then 2px near-black edge |
| --dess-focus-ring-on-blue | 2px blue gap, then 2px white edge |
| --dess-focus-ring-on-gold | 2px gold gap, then 2px near-black edge |
| --dess-transition-fast | 120ms ease |
| --dess-transition-drawer | 180ms ease |

Use panel shadows to separate dashboard modules from the canvas, not to make
every nested element float. Use the focus-ring variant that contrasts with the
surface behind the control. WCAG 2.2 AA requires visible focus and applicable
adjacent non-text contrast. Focus Appearance (2.4.13, Level AAA) separately
defines the 2 CSS pixel perimeter area and 3:1 change between focused and
unfocused states.

Respect prefers-reduced-motion. Use the drawer transition only for navigation.

## References

- [WCAG 2.2, Contrast Minimum (1.4.3)](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html)
- [WCAG 2.2, Non-text Contrast (1.4.11)](https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html)
- [WCAG 2.2, Focus Appearance (2.4.13)](https://www.w3.org/WAI/WCAG22/Understanding/focus-appearance.html)
- [WCAG 2.2, Target Size Minimum (2.5.8)](https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum)

## Change rule

Before accepting a new value, check all text and control color pairs,
the banner gradient, and data visualizations. Synchronize accepted values with
tokens.css in the implementation change.
