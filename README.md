# Lycanites Reborn

**The nightmare never ended.**

Lycanites Reborn is an independent, unofficial Minecraft mod based on Lycanites Mobs. It is not affiliated with or endorsed by the original author. Original concepts and content belong to Lycanite and the original contributors.

The current target is Minecraft 1.21.1 on Fabric with Java 21. The project is in an early porting phase. The Fabric build currently contains a small playable content slice and the original resource files, while most original gameplay systems still need loader and game-version migration.

## Current Fabric slice

- 131 creature and variant entries with editable Blockbench models.
- Spawn eggs, a summoning staff, an elemental staff, and a soul incubator.
- A Lycanites Reborn creative inventory tab with a custom portal-creature icon.
- Four world-generation fluid blocks with lake features. Spring features remain disabled until custom fluid registration is ported.
- Recipes for the two staffs and incubator.
- Original assets are included in the local development build.

Natural world generation and the client should be validated in game before calling this slice stable.

## Fabric CI and releases

GitHub Actions runs the Fabric build, the Java tests and the packaged resource checks on pushes and pull requests. To reproduce these checks from the repository root with Java 21, Gradle 9.6.0 and Python 3, run

```sh
gradle -p fabric-loader build
python3 fabric-loader/src/test/verify_wild.py
```

Each verified push to `main` creates a new tag at the tested commit and publishes the Fabric JAR and `SHA256SUMS` to GitHub Releases. Other branches, pull requests and manual runs only run checks.

The `mod_version` property in `fabric-loader/gradle.properties` selects the release series. With `0.1.0-alpha`, the first tag is `v0.1.0-alpha.1`, followed by `v0.1.0-alpha.2` and so on. These are marked as prereleases. A stable base such as `0.1.0` increments the patch number after the first stable release. CI passes the computed version to Gradle without committing a version bump.

## License and credits

The original repository includes the Lycanites Mob Public License. It permits modification and requires credit to the original author. It also restricts redistribution of a complete standalone copy without the author's permission. Current jars are local development artifacts. Review the license and obtain permission before publicly distributing a complete mod that contains the original code or assets.

Original project: [lycanitesmobs.com](https://lycanitesmobs.com)
