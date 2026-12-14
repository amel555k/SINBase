---
name: javafx-screen
description: Add a new JavaFX screen to SIN Base (FXML, controller, ViewModel, Bosnian text, light/dark theme). Use when an issue asks for a UI screen or dialog.
---

# Add a JavaFX screen

1. Create `sinbase-app/src/main/resources/ba/sinbase/app/<naziv>/<Naziv>View.fxml` and `<Naziv>Controller` in `ba.sinbase.app.<naziv>`.
2. Create `<Naziv>ViewModel` with JavaFX properties and commands. The ViewModel gets core services via its constructor; the controller only binds and forwards events.
3. All text goes to `messages_bs.properties` with keys `<naziv>.<element>`; use the resource bundle in the FXML (`%kljuc`). No literal Bosnian strings in Java or FXML.
4. Service calls run in a `Task`; show a busy state and display `PoslovnaGreska` messages through the shared error dialog.
5. Style only with shared style classes and the color variables in `light.css` / `dark.css`. Test the screen in both themes at 1366x768 and 1920x1080.
6. Register the screen in the navigation (`MainMenu` tile or dialog opener) and add its route to the app module's `module-info`/launcher if required.
7. Add a ViewModel unit test (no UI toolkit needed). Add a TestFX test only if the issue asks for it.
8. PR description: link the Figma frame, list the SRS requirement IDs covered, attach a screenshot of both themes.
