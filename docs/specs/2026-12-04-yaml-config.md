# YAML config with comments from Javadoc, and a Mod Menu screen

Status: approved. Issue 21. Scope: a YAML serializer for the mod options, a compile-time Javadoc comment processor,
a migration from the JSON files, a vanilla-widget config screen, and the Mod Menu integration.
Related specs: `2026-12-02-mod-compatibility.md` (optional integrations), `2026-12-04-multiloader.md` (module layout),
`2026-12-04-gametests.md` (the `config_reload` test).

## Goal

Server admins edit `config/wolfarmor.yaml` by hand. The file has a `common` section. Each option has a comment above it
that explains the option.

- The comment comes from the Javadoc of the option field. The Javadoc is the single source of the text.
- Players use a config screen from Mod Menu instead of the file.
- The code of the serializer is general. LepidopterAPI may adopt it later.

## Why

- The JSON files have no comments. An admin must read the source or the docs to learn what an option does.
- `WolfConfig` and the client config repeated the same Gson load and save code. Each new option needs 3 edits in 3
  places.
- The ender chest, mending XP and personality specs each add options.

## Goals

- Every option is a field with a Javadoc comment. One declaration gives the field, the file entry, the comment and the
  screen tooltip.
- A new option needs 1 field and nothing else.
- Existing JSON configs migrate without loss.
- A broken file never deletes admin data.

## Non-goals

- Lists, maps and nested tables as option values. All options are scalars and enums.
- Live reload from disk and a reload command. A dedicated server reads the file at start.
- Editing the server options of a remote server from the client screen.
- A dependency on LepidopterAPI, Cloth Config or AutoConfig.
- A NeoForge config screen. The multiloader spec defers it.
- Preserving comments that an admin typed. The mod owns the comments (see Rewrite rule).

## Anti-goals

- A comment in the file that disagrees with the Javadoc.
- A processor step that a build can skip without an error.
- Any wolfarmor, Minecraft or loader import in the serializer and the processor.

## Approaches

| Approach                              | Comment source                | YAML writer                      | Trade-off                                               |
|---------------------------------------|-------------------------------|----------------------------------|---------------------------------------------------------|
| 1. Processor and own emitter (chosen) | Javadoc, read at compile time | Own emitter                      | Needs a processor source set. Comments cannot misplace. |
| 2. Port the LepidopterAPI injector    | Annotation only, no Javadoc   | SnakeYAML dump, then text splice | Fragile key matching. Still needs a Javadoc source.     |
| 3. Depend on LepidopterAPI            | Annotation only               | AutoConfig serializer            | Excluded by the owner.                                  |

The owner chose approach 1. The code stays free of project imports, so LepidopterAPI can absorb it later. LepidopterAPI
uses the SnakeYAML copy that Cloth Config shades, so the YAML reader is the only part that needs an adapter.

## Design

### 1. Annotations

Package `dev.satyrn.wolfarmor.config.yaml`. Both annotations have runtime retention.

- `@ConfigFile(String name, String section = "", String comment = "")` on a class. The name is the file name without
  the extension. Classes with the same name write to the same file. Each class has its own section key. An empty
  section puts the options at the top level. The comment goes above the section key.
- `@ConfigOption(String key = "")` on a field. An empty key means the snake case form of the field name
  (`autoEat` becomes `auto_eat`). The field must be `public static`, not `final`, and of type `boolean`, `int`, `long`,
  `double`, `String` or an enum.
- `@YamlComment(String value)` on a field. This is the fallback comment. It applies only if the field has no Javadoc.
  If a field has both, the Javadoc wins.

### 2. Comment processor

A javac annotation processor in its own source set, `src/processor/java`. It is not part of the mod jar.

- It handles every field that has `@ConfigOption`.
- It reads the Javadoc by `Elements.getDocComment`.
- It writes one resource per class, `META-INF/wolfarmor/comments/<binary class name>.properties`. The key is the field
  name. The value is the cleaned comment text.
- Cleaning rules for the Javadoc text:
  - `{@code x}` and `{@link A#b}` become `x` and `b`.
  - `<p>` becomes a blank line.
  - Other tags and other HTML elements are removed. Block tags (`@param`, `@see`, `@since`) and their text are removed.
  - Runs of white space become 1 space inside a paragraph.
- If a field has neither Javadoc nor `@YamlComment`, the processor reports a compile error. Every option must have a
  comment.
- The main source set refers to the processor by `annotationProcessor sourceSets.processor.output`. The processor finds
  the annotations by their qualified names, so it needs no compile dependency on the main source set.

### 3. Serializer

Package `dev.satyrn.wolfarmor.config.yaml`. No other project package is imported.

- A schema class reads the `@ConfigFile` and `@ConfigOption` data by reflection, once. It stores for each option the
  key, the field handle, the default value (the field value at first read), the type and the comment.
- The comment comes from the resource first, then from `@YamlComment`.
- The emitter writes each option as the comment lines, then `key: value`, then a blank line.
  - A comment line starts with `# `. The emitter wraps comment text so that no line exceeds 120 characters.
  - Strings are quoted if the plain form is not valid YAML or reads as another type.
  - An enum is written as its lower case constant name. The reader accepts any case.
- The reader loads the file with SnakeYAML Engine into a map. Flow style and other valid YAML work.
- Read rules:
  - The reader applies values to the fields only after it reads all options, as `WolfConfig.load` does now.
  - A value of the wrong type is an error for the whole file. The reader logs a warning, keeps the file as it is and
    leaves the defaults. This is the current behavior.
  - A missing key keeps the default.
  - An unknown key is logged as a warning and kept (see Rewrite rule).

### 4. Rewrite rule

The mod writes the file after each read, so new options appear in old files. This does not change.

- The mod writes only if the new text differs from the file text. An unchanged file keeps its modification time.
- The mod owns the comments. A comment that an admin typed is replaced by the Javadoc comment on the next write. The
  header comment of each file says so.
- Unknown keys are written after the known options of their section, under the comment
  `# Not a known option. Kept as it is.` An unknown top-level key or section is written at the end of the file.
- A write error is logged. It never throws.

### 5. Files and migration

The mod has 1 file, `config/wolfarmor.yaml`, with the `common` section. `WolfConfig` holds the options. The mod has no
client config. A client reads the same file. The serializer supports more sections for a later need.

| Class        | Old file                | Section  |
|--------------|-------------------------|----------|
| `WolfConfig` | `config/wolfarmor.json` | `common` |

The old `wolfarmor-client.json` had 1 option, `status_in_nameplate`. The option moved to `common`. The mod does not read
the old client file.

- The keys keep the names that the JSON files use now.
- If the `.yaml` file does not exist, the mod reads each old `.json` file with the old rules. It writes the YAML
  file and renames each JSON file that it read to `.json.bak`. The mod logs 1 line for each file.
- If both files exist, the mod reads only the YAML and leaves the JSON alone.
- A JSON file that is not valid stays where it is. The mod logs a warning and uses the defaults for its section. The
  other JSON file still migrates.
- The migration code lives in a small class outside the serializer package, so the serializer stays general. The class
  is deleted in a later release.

### 6. Config screen

Package `dev.satyrn.wolfarmor.client.config`. The screen uses vanilla widgets only. It reads the schema, so it needs no
list of options of its own.

- One row per option, in the order of the field declarations. A row has these parts, from left to right:
  - The label. It is the translated name of the option.
  - A row of dots. The dots fill the space between the label and the controls.
  - The control. `boolean` uses an ON and OFF `CycleButton`. An enum uses a `CycleButton` over the constants. `int`,
    `long`, `double` and `String` use an `EditBox`. A value that does not parse shows a red text and blocks Done.
  - A Reset button at the right edge. It is always there. It is grayed out and does not react while the option has its
    default value. A press sets the default value.
- The label is the lang key `wolfarmor.config.option.<key>`. If the key is missing, the label is the file key. Datagen
  writes the keys.
- The row tooltip is the lang key `wolfarmor.config.option.<key>.tooltip` if it exists. If not, the tooltip is the
  Javadoc comment. The Javadoc comment is English only.
- Buttons are Done and Cancel. Done writes the file and sets the fields. Cancel discards the edits.
- Sections:
  - The screen has 1 editor for the whole file. Done writes the file.
  - Server options show only if the client is on the title screen or in a single-player world. Edits apply to the fields
    of the same JVM. In a remote world the screen hides the server section and shows 1 line that says why.
  - A server option that the code reads only at world load gets the tag "applies after rejoining the world". The audit
    found no such option. Every server option is read at each use.

### 7. Mod Menu

Package `dev.satyrn.wolfarmor.compat.modmenu`. This is Fabric-only code.

- `WolfArmorModMenu implements ModMenuApi`. It returns the screen factory of section 6.
- The entrypoint is `"modmenu"` in `fabric.mod.json`. Mod Menu appears under `suggests`, never under `depends`.
- No other class imports a Mod Menu class. A missing Mod Menu never loads the integration.
- The build uses a compile-only dependency. The mod does not bundle Mod Menu. The datagen and the tests do not need it.
- NeoForge has no Mod Menu. The screen class stays in `common`. The NeoForge module may register it later.

## Constraints

- The mod registers nothing in a game registry. A vanilla client must join.
- The server needs the mod. The client stays optional, so the screen and Mod Menu code load on the client only.
- Comment lines in code and in the YAML output are at most 120 characters.
- SnakeYAML Engine ships inside the mod jar by Loom `include`. The builder must check the license and that Minecraft or
  the loader does not already provide a conflicting copy. If the check fails, the fallback is a reader for `key: value`
  lines. The fallback loses flow-style input.
- The Mod Menu version for Minecraft 26.3 is not verified. The builder looks it up.

## Tests

JUnit, no loader needed.

- Emitter: comment placement, wrap at 120 characters, quoting, enum case, blank-line layout.
- Reader: wrong type keeps the defaults, missing key keeps the default, unknown key is kept on rewrite, flow style
  input.
- Rewrite rule: an unchanged file is not written.
- Migration: the 4 cases of section 5.
- Processor: compile a sample class in process with `javax.tools.JavaCompiler`. Check the resource text for the Javadoc
  cleaning rules and the compile error for an option without a comment.
- Schema: key from field name, `@YamlComment` fallback, Javadoc wins over `@YamlComment`.

The `config_reload` game test in the gametests spec changes the client config file. It must write YAML.

## Specs to update when this ships

- `2026-12-01-wolfarmor-fabric-design.md` (config file name and format).
- `2026-12-03-wolf-status-nameplate.md` (`wolfarmor-client.json`, now in the `common` section).
- `2026-12-04-ender-chest-wolves.md` and `2026-12-04-wolf-mending-xp.md` (new options are fields, not JSON keys).
- `2026-12-04-multiloader.md` section 6 ("the JSON format stay") and its open question on a config screen.
- `2026-12-04-gametests.md` (`config_reload`).
- `CLAUDE.md` (add the processor source set and the rule that a new option is 1 documented field).

## Left to the builder

- The exact Gradle wiring of the processor source set under Loom, and how it moves into `common` in the multiloader
  layout.
- The widget layout and the scroll list of the screen.
- The audit of which server options need a rejoin.
- The text of the lang keys.

## Open questions

- Should the mod add a `/wolfarmor reload` command for admins? Proposal: no, not in this spec. Admins restart the
  server.
- Should the processor warn instead of fail for an option without a comment? Proposal: fail, so no option ships
  undocumented.
