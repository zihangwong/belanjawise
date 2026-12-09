---
version: 1
slug: "web-src-belanjawise-web-webserver-java"
primary_target: "web/src/belanjawise/web/WebServer.java"
related_targets: ["web/src/belanjawise/web/Html.java","web/src/belanjawise/web/Charts.java"]
---

# Surface: BelanjaWise web (login page first, then app pages)

Scope: login/register page (Persuade); dashboard, add, transactions, subscriptions, report, advice, settings, admin (Operate, inherit the world with restraint).
Audience: hackathon judges at a live demo on a projector and phones; real users are Malaysian students paying with several e-wallets and bank apps.
Action: log in or create an account; on the app, paste notifications.
Proof: the combined month total across apps, the six app strands meeting in one rosette, "reloads between your own accounts are not spending". Demo figures are labelled sample.
Constraints: server-rendered Java strings, no frameworks or JS libraries, mobile first, all existing forms, routes and copy facts keep working.

## Direction contract

THESIS: Your money printed back to you as a Malaysian polymer note: every payment app is one ink strand woven into a single guilloche rosette. Refuses the dark fintech hero with glowing cards and floating pills.

OWN-WORLD: Pale polymer ground (#eef2ee) with intaglio ink (#17202b); denomination inks for apps and categories (blue #2b5aa8, orange #e07b24, green #2e8b57, red #c8343a, teal #1f7a8c, rust #7a3b2e); microprint rules as borders; a windowed security thread; a translucent clear window holding forms; wide engraved Archivo caps and tabular figures; red serial numerals; sharp 6px radius. Night variant: ink ground, inks lifted.

STORY: The visitor sees one big ringgit value, reads "Every payment app in one ledger", sees six coloured strands become one rosette, and logs in or registers in the window.

FIRST VIEWPORT: Note face fills the viewport inside a microprint border. Left: value numeral RM1,284 (sample) over the h1 and one-line explanation. Centre: guilloche rosette, about 560px, behind the thread. Right: clear window with the login form, primary button inside the first screen. Foot: ruled billing block with the six apps and the reload fact. Phone: value, h1, window, rosette smaller below, billing block as a 2-column grid.

FORM: Polymer Note, candidate 5 of 7 on the grounded list (assigned by the roll), seed:e98152cf19a4c09a. Raises: tabular figures on ruled lines (forge); one sweeping arc rules the hero (crease); guilloche generated as SVG in Java at any width (op-art); ruled billing block locked under the hero (noir); forecast and next charge printed faintly ahead (algorave); daily row never wraps, today lit (step row). Signature interaction: on load the six strands draw in and meet (stroke-dashoffset, once, reduced-motion off); hovering an app in the billing block brings its strand forward.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
