# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Java annotation processor that generates midPoint/ConnId connector boilerplate. A user annotates a POJO with `@ConnectorModel`, and at compile time the processor writes a sibling class `<ClassName>Builders` with two static methods:
- `objectClassInfoBuilder()` → an `ObjectClassInfoBuilder` with one `AttributeInfo` per field (the schema)
- `connectorObjectBuilder(<ClassName> data)` → a `ConnectorObjectBuilder` with uid/name set and one `addAttribute` per field (the values)

## Build and test

Maven multi-module project on Java 17 (`maven.compiler.source/target`). There is no Maven wrapper, so use the system `mvn`.

```bash
mvn clean install                 # build everything, install to ~/.m2
mvn -B verify                     # what CI runs (tests + JaCoCo report)
mvn -pl annotation-processor -am test -Dtest=BasicTest -Dsurefire.failIfNoSpecifiedTests=false   # single test class
mvn -pl annotation-processor -am test -Dtest=BasicTest#test -Dsurefire.failIfNoSpecifiedTests=false   # single test method
```

`-am` is needed because `annotation-processor` depends on the `codegen-core` snapshot. `-Dsurefire.failIfNoSpecifiedTests=false` is needed because `codegen-core` has no tests. There is no linter or formatter configured.

## Modules

- **`codegen-core`**: the API that end users depend on: annotations (`@ConnectorModel`, `@ConnectorAttribute`, `@UidField`, `@NameField`, `@EnumAttribute`, `@IgnoreAttribute`), `ReportingPolicy` and `AnnotationDefaults` (the default values for annotation attributes live here, not inline). ConnId is `provided` scope here, only for the Javadoc links. All annotations use `RetentionPolicy.CLASS`, so they aren't visible via runtime reflection.
- **`annotation-processor`**: the processor. It depends on `codegen-core`, ConnId (compile scope), and Palantir JavaPoet (`com.palantir.javapoet`, not `com.squareup`). Google AutoService's annotations and jsr305 are `provided`, so users don't get them on their processor path. `@AutoService(Processor.class)` generates the `META-INF/services` registration, which is why the module's own compiler plugin runs `auto-service` as an annotation processor.

`example/` is a complete sample connector, but not a module: it has its own POM and uses the released CodeGen from Maven Central, so it neither tests local changes nor gets published. CI builds it with `mvn -B verify -f example/pom.xml`. Raise its `codegen.version` only after that version is on Maven Central. `BuildersTest` compares the generated builders with `HandWrittenBuilders`, and `ExampleConnectorIT` loads the packaged JAR as a ConnId bundle.

## Processor pipeline

`MidPointModelProcessor` → `ConnectorObjectBuilderGenerator.generate()` → `ConnectorModelPreprocessor.prepareClassMeta()` → JavaPoet output via `Filer`.

1. **Preprocess (`generator/util/ConnectorModelPreprocessor`)**: turns the annotated `TypeElement` into a `ClassMeta` (names, target package, `ObjectClassMeta`) plus a list of `FieldMeta`. All validation and type analysis happens here:
   - Every non-static, non-`@IgnoreAttribute` field declared in the class itself becomes an attribute. Inherited fields don't: they are listed in a warning per superclass, unless they are static or `@IgnoreAttribute`. The attribute name and getter name come from `@ConnectorAttribute` or JavaBean defaults (`is` prefix only for primitive `boolean`). Two generated attributes whose names differ at most in case are an error (ConnId rejects the schema, or a `ConnectorObject` keeps only one of them), and only a `String` `@UidField`/`@NameField` may be named `__UID__`/`__NAME__`, in exactly that case. `__PASSWORD__` and `__CURRENT_PASSWORD__`, in any case, must be a single `GuardedString`. `readable = false` with `returnedByDefault = true` (the default) is an error, because ConnId's `AttributeInfo` constructor throws for it.
   - The getter is located by name on the same class, must take no parameters and must return a value (a `void` method doesn't count). A missing getter is handled according to `missingGetterPolicy` (`ERROR` reports every one of them), and is always an error for the uid or name field, and a field without a getter is left out of both generated methods, without checking its type. The class, the getters the generated class calls and the enums of enum attributes must be accessible from the generated package (public, or not private and declared in that package), otherwise `InaccessibleElementException` is thrown. The same goes for the `@EnumAttribute.toStringMethod`, which must also exist on the enum as an instance method that takes no parameters and returns `String` (as seen from the enum, so a generic interface's method counts).
   - Type mapping: the getter's return type decides the attribute type, not the field's, because the generator adds what the getter returns; when the two differ, an unsupported type is reported on the getter. Enums become `String` attributes, read via `@EnumAttribute.toStringMethod` (default `name`); `@EnumAttribute` on a field whose getter doesn't return an enum is ignored with a warning. Arrays and any `java.util.Collection` become multivalued attributes of the element type (a collection's element type is resolved through its `iterator()`, so `ArrayList<String>` works too). The generator copies array elements into a boxed `List<Object>`, using the getter's element type, and passes a collection to `addAttribute(String, Collection<?>)`. Exceptions: `byte[]` is a single-valued binary attribute of type `byte[]`, and `char[]`, type variables, and arrays or collections of enums are unsupported. A getter returning `Optional<T>` becomes a single-valued attribute of `T` (an enum `T` becomes `String` as above). The generator calls the getter once and adds the attribute only when the `Optional` is non-null and present, even when the attribute is `required`. An `Optional` of an array other than `byte[]`, of a collection, `Optional` or type variable is unsupported, and `OptionalInt`/`OptionalLong`/`OptionalDouble` aren't unwrapped (they are unsupported). Support is decided by matching `TypeName.toString()` against the `SUPPORTED_BASIC_CLASSES` FQN set, and unsupported types are reported according to `unsupportedTypePolicy` and then skipped during generation.
   - Exactly one `@UidField` and one `@NameField` are required (they may be the same field), and their getter (the field, when it has none) may not return an array, `Iterable`, `Optional`, `OptionalInt`/`OptionalLong`/`OptionalDouble`, a ConnId `Attribute` such as `Uid`/`Name`, a record (its generated `toString()` gives `UserId[value=abc]`, and the processor can't tell a hand-written one apart), or a type without its own `toString()` (such as `GuardedString` or a plain class, which would give an identity hash). The generator converts a non-String value to `String` for `setUid`/`setName`, enums via their `@EnumAttribute` method and other objects (such as `UUID`) via `toString`; a connector that needs a `Uid` with a revision calls `setUid` on the returned builder. A uid or name field whose type isn't a supported attribute type is only the uid or name: it is left out as a regular attribute without an unsupported-type diagnostic, unless it has `@ConnectorAttribute`.
2. **Object class (`meta/ObjectClassMeta`)**: `__ACCOUNT__` / `__GROUP__` (any case) map to the ConnId `ObjectClass` constants. `__ALL__` (any case) and a blank value are compile errors, because ConnId's `ConnectorObjectBuilder.setObjectClass` rejects `__ALL__`. Any other string produces a custom `new ObjectClass("...")`.
3. **Generate (`ConnectorObjectBuilderGenerator` + `PoetUtil`)**: builds the two `CodeBlock`s and writes the file. A null value (or a null or empty `Optional`, or an enum whose `@EnumAttribute` method returns null) adds no attribute, whatever its type; an empty array or collection adds an attribute with no values. `creatable`, `updateable`, `readable` and `returnedByDefault` give an `AttributeInfoBuilder` setter only when they are `false`, and don't affect `connectorObjectBuilder`. The generated parameter and local variable names are the constants `PARAM_CONNECTOR_BUILDER = "data"` and `BUILDER_NAME = "builder"`, which `PoetUtil` also references.

Diagnostics go through `MessagingService` (a thin wrapper over `Messager` that formats with `String.format`). Use it with the offending `Element` so errors point at user source. The generator prints nothing itself; inspect generated code through `compilation.generatedSourceFile(...)` in tests.

## Tests

Tests use Google `compile-testing` with JUnit 5. Each fixture is a plain `.java` file in `annotation-processor/src/test/resources/`, loaded with `JavaFileObjects.forResource(...)`. A test for a valid model calls `ProcessorFixesTest.compileAndRecompile`, which does two things:
1. compile the fixture with `new MidPointModelProcessor()` and assert success
2. recompile the fixture together with `compilation.generatedSourceFiles()` without the processor, to prove the generated code itself compiles

`BasicTest` + `SampleClass.java` is the smallest example, and `compileFailing` covers models that must give exactly one error.

## Conventions

- Every source file (Java and POM) starts with the Apache 2.0 license header (`Copyright 2025 Jakub Koláček`).
- Package root: `dev.kolacek.midpoint.codegen`.

## Release

Releases are done only by the manual `release.yml` GitHub Actions workflow (`workflow_dispatch`, from `main` only). It strips `-SNAPSHOT`, deploys to Maven Central with `-P release` (GPG signing, sources and javadoc jars, `central-publishing-maven-plugin`), commits the release version and tags that commit `vX.Y.Z`, then bumps the patch number to the next `-SNAPSHOT`, commits with `[skip ci]`, and pushes `main` and the tag in one atomic push. Don't hand-edit versions: the parent and both child POMs must stay in sync, and the workflow manages them.
