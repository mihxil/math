# Conventions

- Honour `.editorconfig` for every file you create or change, including its `ij_*` settings
  (such as the import layout).
- Add a Javadoc `@since <version>` tag to every new public class or new public method, naming the
  version it will first ship in (the current `<version>` in the root `pom.xml`, with `-SNAPSHOT`
  dropped).
- Start every new Java file with the Apache license header used in the other files, with the
  *current* year in the copyright line (`Copyright <current year> Michiel Meeuwissen`), not the year
  copied from an older file.
- Add the sources of facts and values (physical constants, sizes of units, historical claims, ...) to
  the Javadoc, as `@see <a href="...">` links that were checked to support them. If something is
  estimated or calculated by us, state that too.
- Use Lombok (`@Getter`, `@RequiredArgsConstructor`, `@With`, ...) to avoid boilerplate such as
  plain getters and field-assigning constructors, as is already done in much of the code base.

## Tests

- Some developers set `skipTests=true` (or similar) in their own `~/.m2/settings.xml`, which
  silently skips tests for every Maven build on their machine, not just this repo's. Passing
  `-DskipTests=true` yourself is fine when you only need to check that something compiles, but
  whenever you actually want tests to run, pass `-DskipTests=false -Dmaven.test.skip=false`
  explicitly, to override any such personal default — otherwise they silently don't run at all,
  and you'll wrongly read that as a pass.
- Run tests focused on the module you changed, not the whole reactor: `-am` also runs the tests of
  every upstream module. Install the upstream modules without tests first, then test only the
  module itself:
  `mvn -q -pl <module> -am install -DskipTests=true` followed by
  `mvn -pl <module> verify -DskipTests=false -Dmaven.test.skip=false` (add `-Dtest=SomeTest` to
  narrow it further).
- Use AssertJ (`assertThat(...).isEqualTo(...)`)
- Test classes and their methods (including `@Test`, `@BeforeEach`, etc.) are package-scoped, not
  `public`, unless something outside the package needs them (e.g. an abstract base class extended
  from another package).
- Don't prefix test method names with the euphemistic `test`; name the method after the behaviour
  it checks (`fetchAclFromCacheUsingViz`, not `testFetchAclFromCacheUsingViz`).
