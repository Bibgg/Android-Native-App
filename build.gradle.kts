/*
 * SPDX-FileCopyrightText: 2025 NewPipe e.V. <https://newpipe-ev.de>
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
plugins {
    id("com.android.application") version "9.5.0" apply false
    id("org.jetbrains.kotlin.android") version "2.5.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0" apply false
    alias(libs.plugins.google.protobuf) apply false
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
}
allprojects {
    version = "1.0.0"
    if (name != "app") {
        apply(plugin = "java-library")
        tasks.withType<JavaCompile> { options.encoding = Charsets.UTF_8.toString() }
        extensions.configure<JavaPluginExtension> {
            toolchain { languageVersion.set(JavaLanguageVersion.of(17)) }
        }
    }
}
subprojects {
    tasks.withType<Javadoc>().configureEach {
        (options as StandardJavadocDocletOptions).apply {
            encoding = Charsets.UTF_8.toString()
            links = listOf("https://docs.oracle.com/en/java/javase/17/docs/api/")
            tags = listOf("apiNote:a:API Note:", "implSpec:a:Implementation Requirements:", "implNote:a:Implementation Note:")
        }
    }
}
tasks.register<Javadoc>("aggregatedJavadocs") {
    group = "documentation"
    description = "Generates aggregated Javadocs for all library subprojects."
    (options as StandardJavadocDocletOptions).apply {
        encoding = Charsets.UTF_8.toString()
        links = listOf("https://docs.oracle.com/en/java/javase/17/docs/api/")
        title = "NewPipe Extractor " + rootProject.version
        tags = listOf("apiNote:a:API Note:", "implSpec:a:Implementation Requirements:", "implNote:a:Implementation Note:")
    }
    dependsOn(subprojects.mapNotNull { proj ->
        proj.extensions.findByType(JavaPluginExtension::class.java)?.let { proj.tasks.named("classes") }
    })
    subprojects.forEach { proj ->
        proj.extensions.findByType(JavaPluginExtension::class.java)?.sourceSets?.getByName("main")?.let { main ->
            source(main.allJava)
            classpath += main.output + proj.configurations.getByName("compileClasspath")
        }
    }
}
