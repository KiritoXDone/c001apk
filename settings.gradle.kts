import java.util.Properties

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

gradle.settingsEvaluated {
    val currentBranch = providers.exec {
        commandLine("git", "rev-parse", "--abbrev-ref", "HEAD")
    }.standardOutput.asText.map { it.trim() }.get()
    logger.lifecycle("当前 Git 分支: $currentBranch。请确认分支正确！若需切换：git checkout <branch>")
}

val localProperties =
    Properties().also { props ->
        val file = rootDir.resolve("local.properties")
        if (file.isFile) file.inputStream().use(props::load)
    }

fun repoCredential(envKey: String, propertyKey: String = envKey): String? =
    providers.environmentVariable(envKey).orNull?.takeIf(String::isNotBlank)
        ?: providers.gradleProperty(propertyKey).orNull?.takeIf(String::isNotBlank)
        ?: localProperties.getProperty(propertyKey)?.takeIf(String::isNotBlank)

val githubPackagesToken =
    repoCredential("GITHUB_TOKEN")
        ?: repoCredential("GPR_KEY", "gpr.key")
        ?: runCatching {
            providers.exec {
                commandLine("gh", "auth", "token")
                isIgnoreExitValue = true
            }.standardOutput.asText.map(String::trim).orNull?.takeIf(String::isNotBlank)
        }.getOrNull()
val githubPackagesUser =
    repoCredential("GITHUB_ACTOR")
        ?: repoCredential("GPR_USER", "gpr.user")
        ?: "x-access-token"

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // TODO(next-release): Miuix 恢复 Maven Central 同步后移除此临时仓库与凭据回退。
        maven("https://maven.pkg.github.com/compose-miuix-ui/miuix") {
            mavenContent {
                snapshotsOnly()
            }
            content {
                includeGroup("top.yukonga.miuix.kmp")
            }
            credentials {
                username = githubPackagesUser
                password = githubPackagesToken
            }
        }
        mavenCentral()
        maven("https://jitpack.io")
        maven("https://oss.sonatype.org/content/repositories/public")
        gradlePluginPortal()
    }
}

rootProject.name = "c001apk-compose"
include(":app")
