# CLAUDE.md

Fabric mod `wolfarmor` (package `dev.satyrn.wolfarmor`) for Minecraft 26.3. Required on the server, optional on a
client. The design is in `docs/specs/2026-12-01-wolfarmor-fabric-design.md`. The code wins if the two differ.

## Commands

Java 25 is required, JDK at `C:\Users\maskr\.jdks\temurin-25.0.4.1`. Loom is `net.fabricmc.fabric-loom` with Mojang
names.

```
./gradlew build            compile, test, jar, standalone resource pack
./gradlew runServer        development server in run/
./gradlew runClient        development client
./gradlew runDatagen      write recipes, loot, tags, advancements, asset JSON to src/generated/resources
```

Edit the providers and the tier table in `src/main/java/dev/satyrn/wolfarmor/datagen`, then run `runDatagen`. Do not
edit `src/generated/resources`. Textures and sounds in `src/main/resources/assets` are hand made and are not generated.

The layouts of the chest, the quiver and the riders come from the Blockbench files in `src/main/resources/models`. The
drowned rider has no file and stays in Java. After a change to a file, run `runDatagen`.

## Rules

- Register nothing in a game registry. A vanilla client must join.
- Mixins stay thin. Logic lives in plain classes.
- A config option is 1 `public static` field with `@ConfigOption` in `WolfConfig`. The class is the `common` section of
  `config/wolfarmor.yaml`. Its Javadoc is the comment in the YAML file and the tooltip in the config screen. A field
  with no Javadoc needs `@YamlComment`, or the build fails. The processor in `src/processor` writes the comments. The
  code in `config/yaml` has no mod imports.
- Item definitions, recipes, loot tables and advancements come from datagen. Chest, weapon and name logic is Java.
- Every commit is signed. The subject starts with a gitmoji. Comment lines are at most 120 characters.
- A sentinel mod adds a review line to edited files. Never remove it and never force a stage.

## Text Style

- Maximum information density. Every sentence carries information: no filler, no preamble, no restating the request, no
  summarizing what was just shown.
- Length tracks information content. Terse is correct when the answer is small; many words saying little is a failure,
  not thoroughness.
- Avoid in all cases overly complex, florid, or purple prose in writing. The less agent-generated text someone has to
  read, the more likely they are to read it.
- American English spelling only. Examples include but are not limited to color over colour, behavior over behaviour,
  math over maths.

### Partial Simplified Technical English

All prose output follows Simplified Technical English (modeled on but not completely compliant with ASD-STE100): chat
replies, plans, recaps, commit messages, PR descriptions and comments, JIRA text, docs, and code comments. Code,
identifiers, commands, paths, and quoted text are exempt.

- One topic per sentence. Procedural sentences: 20 words maximum. Descriptive sentences: 25 words maximum.
- One topic per paragraph. Six sentences maximum per paragraph.
- Active voice. Name the actor: "The script deletes the log", not "The log is deleted".
- Simple tenses only: present, simple past, simple future. No perfect or progressive forms where a simple form works.
- Instructions use the imperative: "Run the build", not "You should run the build".
- Put a condition before its action: "If the build fails, read the log."
- One word, one meaning. Use the same term for the same thing every time. No synonyms for variety.
- Common, literal words. A single verb over a phrasal verb or verb-plus-noun: "start" over "kick off", "examine" over
  "take a look at". No idioms, metaphors, or slang.
- Keep articles and connecting words; do not write telegraphic fragments. Noun clusters: three nouns maximum.
- Flat phrase structure. Start each sentence with its subject and main verb. Nest at most one clause or phrase inside
  another. No chain of more than two prepositional phrases. No sentence that opens with "Which of", "Whether", or
  another fronted clause before its verb. If a sentence needs nesting to hold its facts, split it into one short
  sentence per fact.
- No colon inside a sentence to introduce what a term means, what a condition is, or why something is true. Write a
  separate specifying sentence that names the term again. A colon before a vertical list or after a label is fine.
- Hyphenate a prefix that forms a nonstandard word: "un-reviewed", "re-snapshot", not "unreviewed", "resnapshot". Common
  dictionary words keep their usual form: "undo", "unable", "rewrite".
- Never omit "that" (or "which"/"who") at the start of a relative or content clause. Write "the rows that the request
  may attach", not "the rows the request may attach".
- Steps and parallel items go in a vertical list, one action per item.
- Define an abbreviation at first use unless it is standard in the domain (API, SQL, PR).
