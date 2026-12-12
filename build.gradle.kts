import com.vanniktech.maven.publish.DeploymentValidation
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import org.gradle.plugins.signing.Sign
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    alias(libs.plugins.jetbrains.kotlin.jvm) apply false
    alias(libs.plugins.vanniktech.maven.publish) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.jetbrains.dokka) apply false
    alias(libs.plugins.jetbrains.kotlinx.kover)
}

dependencies {
    kover(project(":compose"))
    kover(project(":core"))
}

allprojects {
    group = "glass.yasan.detekt-rules"
    version = "0.0.1"
}

fun Project.configureDetekt() {
    pluginManager.apply("dev.detekt")
    configure<DetektExtension> {
        buildUponDefaultConfig = true
        config.setFrom("$rootDir/config/detekt/detekt.yml")
    }
    tasks.withType<Detekt>().configureEach {
        jvmTarget = rootProject.libs.versions.jvm.target.library.get()
    }
}

fun Project.configureWarningsAsErrors() {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
    }
}

fun Project.configurePublishing() {
    pluginManager.apply("com.vanniktech.maven.publish")
    configure<MavenPublishBaseExtension> {
        publishToMavenCentral(
            automaticRelease = true,
            validateDeployment = DeploymentValidation.NONE,
        )

        signAllPublications()

        pom {
            name.set("Detekt Rules")
            description.set("Detekt rules for Kotlin and Compose code style and quality.")
            inceptionYear.set("2026")
            url.set("https://github.com/yasan-org/detekt-rules/")
            licenses {
                license {
                    name.set("The Apache License, Version 2.0")
                    url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                    distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                }
            }
            developers {
                developer {
                    id.set("yasanglass")
                    name.set("Yasan Glass")
                    url.set("https://github.com/yasanglass/")
                }
            }
            scm {
                url.set("https://github.com/yasan-org/detekt-rules/")
                connection.set("scm:git:git://github.com/yasan-org/detekt-rules.git")
                developerConnection.set("scm:git:ssh://git@github.com/yasan-org/detekt-rules.git")
            }
        }
    }

    configure<PublishingExtension> {
        repositories.maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/yasan-org/detekt-rules")
            credentials(PasswordCredentials::class)
        }
    }

    tasks.withType<Sign>().configureEach {
        isEnabled = gradle.startParameter.taskNames.none { it.contains("MavenLocal") }
    }
}

subprojects {
    pluginManager.apply("org.jetbrains.dokka")
    pluginManager.apply("org.jetbrains.kotlinx.kover")

    configureDetekt()
    configureWarningsAsErrors()
    configurePublishing()

    tasks.withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) {
            into("META-INF")
        }
    }
}
