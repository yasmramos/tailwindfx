# Contributing to TailwindFX

Thank you for your interest in contributing to TailwindFX! This document provides guidelines and instructions for contributing.

## Code of Conduct

Please read our [Code of Conduct](CODE_OF_CONDUCT.md) before participating in this project.

## How Can I Contribute?

### Reporting Bugs

Before creating bug reports, please check existing issues as you might find out that you don't need to create one. When you are creating a bug report, please include as many details as possible:

* Use a clear and descriptive title
* Describe the exact steps to reproduce the problem
* Provide specific examples to demonstrate the steps
* Describe the behavior you observed and what behavior you expected
* Include screenshots if possible
* Include Java version, JavaFX version, and OS information

### Suggesting Enhancements

Enhancement suggestions are tracked as GitHub issues. When creating an enhancement suggestion, please include:

* Use a clear and descriptive title
* Provide a detailed description of the suggested enhancement
* Explain why this enhancement would be useful
* List some examples of how this enhancement would be used

### Your First Code Contribution

Unsure where to begin contributing? You can start by looking at issues labeled:
* `good first issue` - These contain only a few lines of code and are ideal for first-time contributors
* `help wanted` - These need extra attention and help from contributors

### Pull Requests

1. Fork the repository
2. Create a new branch from `develop` (`git checkout -b feature/amazing-feature`)
3. Make your changes
4. Run tests to ensure everything works
5. Commit your changes (`git commit -m 'Add amazing feature'`)
6. Push to your branch (`git push origin feature/amazing-feature`)
7. Open a Pull Request against the `develop` branch

## Development Setup

### Prerequisites

* Java 21 or higher
* Maven 3.6+
* Git

### Setting Up the Project

```bash
# Clone the repository
git clone https://github.com/yasmramos/tailwindfx.git
cd tailwindfx

# Build the project
mvn clean install

# Run tests
mvn test
```

### Running Examples

```bash
# Build the project first
mvn clean install

# Run example applications from the examples module
cd tailwindfx-examples
mvn javafx:run -Djavafx.mainClass=tailwindfx.examples.DashboardApp
```

For more examples, check the `tailwindfx-examples/src/main/java/tailwindfx/examples/` directory.

## Coding Guidelines

### Java Code Style

* Follow Oracle's Java Code Conventions
* Use meaningful variable and method names
* Add Javadoc comments for public APIs
* Keep methods small and focused
* Write unit tests for new functionality

### CSS Guidelines

* Follow BEM naming conventions where applicable
* Keep utilities atomic and single-purpose
* Document new utilities with comments
* Test utilities across different JavaFX controls

### Commit Messages

Follow the [Conventional Commits](https://www.conventionalcommits.org/) specification:

```
feat: add new grid layout utilities
fix: resolve NPE in TwFlexPane when wrap=true
docs: update README with new examples
test: add unit tests for ColorPalette
refactor: simplify JitCompiler cache logic
```

## Testing

### Running Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=TwFlexPaneIT

# Run tests with coverage
mvn test jacoco:report
```

### Writing Tests

* Write unit tests for new functionality
* Aim for at least 80% code coverage
* Test edge cases and error conditions
* Use descriptive test method names

## Documentation

* Update README.md for user-facing changes
* Add Javadoc comments for public APIs
* Update CHANGELOG.md with new features
* Include code examples in documentation

### Checking the documentation

CI verifies that the markdown does not drift from the code. Run the same check
locally after touching a doc or a public signature:

```bash
mvn -B package -DskipTests      # the check reads the compiled classes
python3 tools/check-docs.py
```

It reports three things, each with `file:line`:

* a documented `Class.method(...)` that does not resolve, or that is called with
  the wrong number of arguments (varargs accept `n..N`);
* a project class name in inline code (`Tw*`, `Tailwind*`, `BP`, `Styles`) that
  no source file declares - nested types included;
* a relative markdown link that points at a missing file.

Known offences live in `tools/doc-audit-baseline.txt` so the check can pass
before they are fixed. Delete an entry once its issue is closed; if the output
prints `STALE`, the entry is already fixed. `--update-baseline` rewrites the
file, and `--verbose` also lists the known findings.

## Release Process

Releases follow semantic versioning (MAJOR.MINOR.PATCH):

1. Update version numbers in pom.xml
2. Update CHANGELOG.md with release date
3. Create a git tag
4. Build and publish to Maven Central

## Questions?

Feel free to open an issue for any questions or join our community discussions.

Thank you for contributing to TailwindFX! 🎉
