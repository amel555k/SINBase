---
applyTo: "sinbase-app/**"
---
# sinbase-app (JavaFX) rules
- JavaFX 21, FXML for layout, one controller per FXML, **controllers contain no business logic**: they bind to a ViewModel that calls core services.
- Never block the FX Application Thread: run service calls in `javafx.concurrent.Task` and update properties on the FX thread.
- All text from `messages_bs.properties`. No hard-coded KM calculations in the UI; display `RezultatKalkulacije` as returned.
- Light and dark themes are two stylesheets (`light.css`, `dark.css`) built on named color variables; switching theme must not need a restart.
- Tables use `TableView` with sortable columns; expiring rows get a CSS style class driven by the alert service, not by UI date math.
- Follow the Figma frames named in the issue. If a frame is missing, build the simplest layout and say so in the PR.
- Use the `javafx-screen` skill when adding a screen.
