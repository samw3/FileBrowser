plugins {
    id("java")
    alias(libs.plugins.kotlin)
    alias(libs.plugins.intellijPlatform)
}

group = "com.samwashburn"
version = "1.0.0"

kotlin {
    jvmToolchain(17)
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        clion(providers.gradleProperty("platformVersion"))
        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)
    }
}

intellijPlatform {
    pluginConfiguration {
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
        }

        changeNotes = """
            <ul>
                <li>Initial release</li>
                <li>Add and remove external folders to a persistent collection</li>
                <li>Browse folder contents in a tree view with file-type icons</li>
                <li>Double-click to open files in the editor</li>
            </ul>
        """.trimIndent()
    }

    signing {
        certificateChainFile = providers.gradleProperty("signing.certificateChainFile").map { file(it) }
        privateKeyFile = providers.gradleProperty("signing.privateKeyFile").map { file(it) }
        password = providers.gradleProperty("signing.password")
    }

    publishing {
        token = providers.gradleProperty("marketplace.token")
    }
}

tasks {
    buildSearchableOptions {
        enabled = false
    }

    wrapper {
        gradleVersion = providers.gradleProperty("gradleVersion").get()
    }
}
