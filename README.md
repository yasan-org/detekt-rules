# detekt-rules

<p>
  <a href="https://github.com/yasan-org/detekt-rules/actions/workflows/jvm.yml"><img alt="JVM" src="https://github.com/yasan-org/detekt-rules/actions/workflows/jvm.yml/badge.svg"/></a>
  <a href="https://central.sonatype.com/artifact/glass.yasan.detekt-rules/core"><img alt="version" src="https://img.shields.io/maven-central/v/glass.yasan.detekt-rules/core?label=version"/></a>
  <a href="https://github.com/yasan-org/detekt-rules/blob/main/LICENSE"><img alt="License" src="https://img.shields.io/github/license/yasan-org/detekt-rules"/></a>
  <a href="https://kotlinlang.org"><img alt="Kotlin" src="https://img.shields.io/badge/dynamic/toml?url=https://raw.githubusercontent.com/yasan-org/detekt-rules/main/gradle/libs.versions.toml&amp;query=$.versions.jetbrains-kotlin&amp;label=Kotlin&amp;color=purple"/></a>
  <a href="https://codecov.io/gh/yasan-org/detekt-rules"><img alt="Codecov" src="https://codecov.io/gh/yasan-org/detekt-rules/graph/badge.svg"/></a>
</p>

Custom [detekt](https://detekt.dev) rules for Kotlin and Compose.

## Rules

### `core`

- **PlatformSourceSetFileSuffix**: files in a platform source set end in its suffix, like `Clock.android.kt`.
- **TestFunctionNaming**: tests are named `givenX_whenY_thenZ`.
- **TestGivenWhenThenComments**: tests have `// given`, `// when` and `// then` comments.

### `compose`

- **ComposeHardcodedDisplayString**: no hardcoded text in the UI.
- **ModifierArgumentLast**: a named `modifier` is the last argument of a call.
- **NoPublicMutableComposeState**: Compose state can only be changed inside its own class.
