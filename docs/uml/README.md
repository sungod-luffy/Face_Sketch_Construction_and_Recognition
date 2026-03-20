# ThirdEye v2 UML (PlantUML)

This folder contains the simplified, generalized diagrams focused on sketch construction and recognition:

- class-diagram.puml — Simple high-level components (App, UI, FaceMatchService, FaceCollection)
- sequence-recognition.puml — Single end-to-end sequence (build sketch and recognize)
- activity-upload-sketch.puml — Single end-to-end activity (construct and recognize)
- usecase.puml — Primary user use cases

## Render locally

You can render to PNG or SVG using either the VS Code PlantUML extension or the PlantUML JAR.

### Option A: VS Code extension
1. Install the “PlantUML” extension.
2. Open a `.puml` file and use “Preview Current Diagram”.
3. Use “Export Current Diagram” to PNG/SVG as needed.

### Option B: PlantUML JAR
Requirements: Java 8+ and (recommended) Graphviz for best class diagram layout.

- Download plantuml.jar from https://plantuml.com/download
- Run from the workspace root (paths quoted to handle spaces):

```bash
# PNG outputs next to the source files
java -jar plantuml.jar -tpng "ThirdEye v2/docs/uml/*.puml"

# Or export SVGs
java -jar plantuml.jar -tsvg "ThirdEye v2/docs/uml/*.puml"
```

If you want outputs in a separate folder:

```bash
mkdir -p "ThirdEye v2/docs/uml/out"
java -jar plantuml.jar -tpng -o out "ThirdEye v2/docs/uml/*.puml"
```

## Notes
- Diagrams reflect a generalized architecture centered on constructing face sketches and recognizing them against a face collection.
- Older, more detailed sequences/activities have been deprecated to keep exactly one activity and one sequence diagram.
- If flows or components change, update the `.puml` files accordingly.
