# Changelog

What changes in the Prismio plugin for JetBrains IDEs. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Added

- The verification words (`requires`, `ensures`, `invariant`, `decreases`, `old`, `forall`, `exists`, `ghost`, `lemma`,
  `prove`) and `using` are coloured where the compiler reads them as keywords; elsewhere they stay names.
- `I128` and `U128` are coloured as built-in types.

### Changed

- The `named` live template writes `area(height = 3)`, the spelling of the next compiler. Compiler 0.3.0 wrote
  `area(height: 3)`.

## [0.3.0] - 2026-12-08

For the compiler's 0.3.0; the version follows it. The plugin still works with a 0.2.0 toolchain, and the answers below need 0.3.0.

With a 0.3.0 toolchain the server colours a named argument's label (`area(height: 3)`) as the parameter it names, shows that
parameter on hover and finds it with Go to Declaration, Find Usages and Rename; a read of a name known to hold a value
(`if x != none { x }`) shows the value's type, not the optional.

Nothing else changes in the plugin for the compiler's 0.3.0 syntax (nested structs, destructuring `let`, tuples, `if` and `match`
as values, `?`, and `match` without parentheses or braces): it is made of tokens the lexer already has, and the lexer test now
reads each (`..` in a pattern, `?`, `=>` ending an arm, `struct` as a field's type). Outline, hover, completion and Reformat
Code are the server's, and need a toolchain that ships 0.3.0.

### Added

- In `build.ums`, completion opens by itself after `= `, so the values of `optimization`, `runtime` and the profiles
  `defaultProfile` and `inherits` can name are listed without Ctrl+Space. The values are the 0.3.0 server's.
- Typing `@` lists the tags that can be written there, each with what it does: `@derive` above a struct, `@unroll` in
  front of a loop, nothing after a loop label (`outer@`).
- `build.ums` colours: outer sections in blue, and their own colours for nested blocks, keys, calls, bare values
  (`optimization = performance`), booleans and `const`/`enum`, tuned for light and dark schemes and listed on the
  colour scheme page. Words are coloured by where they stand, so a manifest newer than the plugin keeps its colours;
  names the plugin did not know were plain.
- A tag (`@derive(Eq)`, `@test`: the `@` and its name) has its own colour, **Identifiers | Tag** on the colour scheme page.
  The server does not index tags, so the colour is the lexer's. A loop label's `@` (`outer@`, `break@outer`) is unchanged.
- Live templates `derive` (a struct with derived traits), `ifsome` (`if (maybe != none) { }`), `matcho` (a `match` on an
  optional) and `named` (a call with a named argument). Each expansion is compiled by the tests.
- With a 0.3.0 toolchain built from the same change: hover on a parameter with a default shows it (`height: Int = 2`), go to
  declaration on a nested struct written as a type (`Window.size`) reaches it, and go to declaration on `import std.io`
  offers the package's files (it answered nothing).

### Changed

- After a `.` the list holds what is written for the value's type: its fields, methods and properties. `n.` on an `Int`
  no longer lists every library function that takes a count or a descriptor first, a `String` is not offered the file
  system, and a `T?` offers only what is written for optionals. A `Vec` or `HashMap` keeps the operations its module
  writes as functions, and your own functions on your own types are still offered. `std.term`'s colour methods are not
  on a bare `s.` until the file imports it (a letter after the dot finds them, with the import), the core traits'
  methods (`eq`, `cmp`, `hash`, `show`) come last, `t.` on a tuple offers `0`, `1`, and `1.` offers nothing.
- With a 0.3.0 toolchain a profile is named without quotes (`defaultProfile = release`, `inherits = release`) and a quoted
  name is an error; Reformat Code writes two or more `authors` one per line and keeps a single one as written.
- The default light and dark schemes set a colour for every Prismio key.
- New projects and New | UMS Manifest name Prismio 0.3.0 when no compiler answers, not 0.2.0.

### Fixed

- No live template was ever offered: the plugin descriptor registered neither the template file nor its context. The
  templates now load, and none applies in the name after a `.` or `@`, or on an `import` line.
- Reformat Code in `build.ums` used the plugin's own indenter, which pulled the lines inside `[` and `(` back to the
  block's edge (`authors = [`, `run(`). It is `prismio fmt` now, and the indenter used without a server counts every
  bracket.
- A number after a member's `.` is a tuple index: `t.0.1` was coloured, and read, as the float `0.1`.
- Reformat Code without a language server indented a closure that opens its block (`{` then `|x| x + 1` on its own line)
  one level too deep.

## [0.2.0] - 2026-11-10

The plugin is a client of the compiler's language server, `prismio lsp`, now. Everything that has to understand the
language (errors, completion, hover, hints, navigation, rename, the outline, name colours, Reformat Code) is answered by
the compiler you point the plugin at, so a newer or older toolchain shows its own functions, methods and errors. What
stays in the plugin is what has to answer before a server can (the lexer's colours, brackets, typing, the indent of the
line you are on) and what belongs to the IDE (run configurations, the New Project wizard, the manifest's colours).

It needs a JetBrains IDE from 2026.2 on and a Prismio toolchain that ships `prismio-lsp` (0.2.0).

### Added

- **The compiler's language server.** The plugin starts `prismio lsp` through the IDE's LSP client for `.psm` sources
  and `build.ums` manifests. From it come:
  - errors as you type, checked as part of the program a file belongs to (manifest targets tried in turn, then a
    program that imports the module, then the file alone) with every unsaved buffer, and the compiler's own `UMS####`
    diagnostics for a manifest;
  - the import quick fix (Alt+Enter on a missing name);
  - hover and Quick Documentation (the compiler's signature and comment), parameter info with every overload, and
    inlay hints for parameter names and the type of a `let`;
  - completion: every library name with the `import` it needs, `import` and `from` lines, types, `Type.` statics,
    members after a dot, and `build.ums` blocks and keys;
  - Go to Declaration, also into the standard library (`xs.contains(` opens `vec.psm`; the server writes out the source
    a `.plib` carries), Find Usages, Rename, Highlight Usages, the Structure view and Go to Symbol;
  - **name colours** from the server's semantic tokens, mapped onto the plugin's colour keys so the colour scheme page
    and your own scheme apply: function declarations and calls, methods, parameters, locals, constants, fields, enum
    variants, structs, enums, traits, type parameters and import paths;
  - **Reformat Code** and range formatting with `prismio fmt`, the same rules as the command line and VS Code. The
    plugin's own indenter still gives the indent of the line you are typing, and formats when the server is off.
- **Settings | Languages & Frameworks | Prismio | Use the Prismio language server** (on by default). Turning it off,
  or changing the compiler, stops and restarts the server at once.
- **The 0.2.0 language** is highlighted:
  - function markers `hot`, `noinline`, `noreturn`, `const`, `inline`, `inline(always)` and `inline(never)`, each a
    keyword only where the parser reads one, so a variable called `hot` or `const` stays a name;
  - `Int<N>`, `UInt<N>`, `F16`, `F32`, `F64`, `F128`, `BF16`, `UInt` and `I32` as built-in types, with `Int<24>` kept
    together by the formatter;
  - typed pointers, with `volatile` a keyword only inside `Ptr<...>`;
  - `async`, `await`, `join` and `scope` where the parser reads them as keywords;
  - `is`, `is not` and `not`; `codeset`, `typelist`, `workload`, `setup` and `measure`; `asm`; `...` as one token;
  - freestanding programs: the `export`, `naked`, `section(...)` and `align(n)` modifiers, and `repr(C)` and `packed`
    before `struct`.
- **`build.ums` with `const`, `enum` and `${}`.** `const` and `enum` declarations, the names they declare and each use
  of them (`Channel.BETA` included) are coloured, and so are `${NAME}` and `$$` inside a string. The manifest colour page
  has a demo and settings for each.
- A `codeset` live template.

### Changed

- **The lexer's word tables are held to the compiler.** `PrismioTokenTablesTest` compares the keywords, contextual
  words and built-in types with `prismio dump-tokens`; it found `...` lexing as a range and a dot, and five contextual
  keywords the plugin did not know.
- **An `if` with an `else` is formatted over several lines**, one branch to a block with `} else {` kept together; an
  empty branch stays `{ }`, and an `if` with no `else` is left as written.
- **New | UMS Manifest writes the configured compiler's version** in `prismio = "..."`, as New Project and
  `prismio init` do, instead of `0.1.0`.
- The plugin uses the IDE's LSP client API introduced in 2026.2 and no deprecated platform API.

### Fixed

- **Live templates wrote code the compiler rejects.** `let`, `let mut` and `println` ended with `;`, which is not in
  the language, and `match` had no parentheses around its value and no block around each arm. A test expands every
  template and runs `prismio check` on it.
- **The colour scheme page's demo was not valid Prismio.** It is now, and a test compiles it.
- **Rename, Highlight Usages and Reformat Code did nothing in a `.psm` file**: the IDE's LSP client offers them only
  for plain text unless a plugin says otherwise.
- **Enter after `{` with code still on the line indented that code twice.**
- **Reformat Code turned `Ptr<mut T>` into `Ptr < mut T >`.**
- The language-server setting said to restart the IDE; applying it restarts the server.

### Removed

The plugin's own copies of the language, each removed after a differential test held the server to its answers:

- the name resolver, Find Usages, rename, structure view and Go to Symbol (`navigation/`), the declaration reader,
  standard-library index and type inference (`symbols/`), completion (`completion/`, `UmsCompletionContributor`) and
  auto-import (`imports/`);
- the documentation, inlay-hint and parameter-info providers;
- the external annotator that ran `prismio check`, and `UmsValueChecks`, which had drifted from what the build accepts
  (it rejected `.cpp` native sources);
- the heuristic name colourer (`PrismioAnnotator`), now that the server colours names, and with it the **Mutable
  Variable** colour, which the server's legend has no modifier for;
- the manifest's "not a name UMS recognises" warning, which repeated `UMS2004` and was wrong whenever the toolchain
  was newer than the plugin;
- the `stdlibPath` setting, which nothing read. A project that had it set loses it silently.

### Known issues

- Only IntelliJ IDEA and CLion have been used by hand. PyCharm, RustRover, WebStorm and Rider 2026.2 pass JetBrains'
  plugin verifier.
- With the language server off there are no compiler errors, completion or navigation, and names are coloured by the
  lexer alone.
- Rendered documentation comments use the platform's `InlineDocumentation`, which JetBrains marks experimental.

## [0.1.0]

First release: highlighting, formatting and folding for `.psm` and `build.ums`; type-aware
completion with automatic imports; compiler errors as you type with import quick fixes; go to
declaration, find usages and rename; parameter and inline type hints; run configurations from
`build.ums`; the New Project wizard and New | UMS Manifest.
