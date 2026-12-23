import me.whereareiam.toolkit.architecture.model.ArchitectureExtension

plugins {
    id("module-java")
}

// Puts implementations together, those of one family or all that run on a platform, so it may depend on them.
extensions.configure<ArchitectureExtension> {
    kind = assembly
}
