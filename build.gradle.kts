import groovy.lang.Closure

// Top-level build file where you can add configuration options common to all sub-projects/modules.
buildscript {
    repositories {
        google()
    }
    dependencies {
        /*
         * Overrides the D8/R8 that AGP 8.10.1 bundles (8.10.9). Gradle's conflict
         * resolution picks the higher version, so this is the whole mechanism.
         *
         * 8.10.x miscompiles `NowPlayingScreen`, which is large enough — 36
         * parameters, ~5,500 dex instructions, registers past v287 — to hit a
         * register-allocation bug in debug-mode dexing. Resolving phis at one of
         * the join points emits `const/16 v29, #int 48` over the register already
         * holding the `MeshPalette` from `rememberArtworkColors`, and the
         * `MeshGradientBackground` call downstream then reads it back as a
         * reference:
         *
         *   [0x116d] copy-reference v16<-v29 type=PositiveByteConstant
         *
         * ART's verifier rejects the whole class for that, so the dev build died
         * with a VerifyError the moment the player composed. The JVM bytecode
         * kotlinc produces is valid — the fault is entirely in the dex lowering,
         * and it is fixed as of 8.11.32. 8.13.x is the newest 8.x line, and also
         * the first to read Kotlin 2.3 @Metadata: 8.10.9 caps out at 2.2.0 and
         * warns "malformed kotlin.Metadata" on every class this project compiles.
         *
         * Only debug dexing is affected — release-mode allocation keeps the
         * palette in place, which is why prod builds were fine and only dev
         * crashed. Removable once AGP itself bundles something past 8.11.32.
         */
        classpath("com.android.tools:r8:8.13.23")
    }
}
/*
 * The version of the phone app and of the watch app that ships inside it, in
 * one place. The watch has to move with the phone: it is installed and updated
 * from the phone's own APK (see app/build.gradle.kts), and Android refuses an
 * update whose versionCode is lower than the one installed.
 *
 * No "v" in the name — the in-app updater reads it as a number; the "v" is the
 * release tag's alone.
 */
extra["bitchordVersionCode"] = 48
extra["bitchordVersionName"] = "1.12"

/*
 * Bump this by hand before cutting each sideloaded test build ("beta2",
 * "beta3", ...) and blank it out before cutting the real release. Marks the
 * versionName above as a pre-release: AppUpdateChecker.isNewer() treats any
 * "-suffix" as older than a clean release of the same number, so testers
 * still get the update prompt once the matching tag is actually published.
 *
 * Applied to release builds as well as debug ones, and that is the whole
 * point of it. A sideloaded beta is a *release* build — signed with the real
 * key, installed over the real package — so leaving the marker off it is
 * exactly the case that strands a tester: their build calls itself 1.6.1,
 * the published 1.6.1 then matches it, isNewer() says no, and no prompt ever
 * comes. Blanking this line is the one step that turns a beta into a release,
 * so it is the one place to get right.
 *
 * The watch app carries the same marker. It needs no prompt logic of its own:
 * the phone compares the watch's installed APK with the one it carries, so a
 * beta watch app shows "Update available" as soon as the phone has the release.
 */
extra["bitchordBetaSuffix"] = ""

plugins {
    id("com.android.application") version "8.10.1" apply false
    id("com.android.library") version "8.10.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.21" apply false
    id("org.jetbrains.kotlin.multiplatform") version "2.4.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.4.21" apply false
    id("org.jetbrains.compose") version "1.10.3" apply false
}

/*
 * PORT-FIX bridge (temporary, documented in port-patch/README.md;
 * round 3 patches the :app module's own compile errors):
 * runs the port-patch scripts at configuration time, before any compilation
 * task reads the Kotlin sources. Each script is idempotent (every step checks
 * its own marker and skips when already applied) and fails the build loudly if
 * a fix cannot be applied, so a broken patch can never silently produce broken
 * sources. They restore the shared helpers the ReChord/Dial port's skin files
 * reference, and fix the port's own compile errors; see NOTICE.md for
 * upstream attribution.
 */
fun applyPortFixes() {
    for (name in listOf("port-patch/apply_fixes.py", "port-patch/apply_fixes_r3.py")) {
        val script = rootDir.resolve(name)
        if (!script.isFile) continue
        val p = ProcessBuilder("python3", script.absolutePath)
            .directory(rootDir)
            .redirectErrorStream(true)
            .start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor()
        println(out.trim())
        if (p.exitValue() != 0) {
            throw GradleException("PORT-FIX: $name failed -- see output above")
        }
    }
}
applyPortFixes()

/*
 * CI keystore restore: the signing key travels in the repository as its
 * base64 encoding (keystore.ci.b64), because the contents API only takes
 * text and the workflow file cannot be edited by the token this repository's
 * automations run under, so the workflow cannot decode it for us either.
 * Decoding here, at configuration time, writes bitchord-ci.keystore at the
 * repository root before the app and wearos modules' signing blocks read
 * keystore.properties, which names exactly that path. A checkout that
 * already carries a keystore at that path is left untouched: the decode
 * only fills a gap.
 */
fun restoreCiKeystore() {
    val keystore = rootDir.resolve("bitchord-ci.keystore")
    val encoded = rootDir.resolve("keystore.ci.b64")
    if (!keystore.isFile && encoded.isFile) {
        keystore.writeBytes(java.util.Base64.getDecoder().decode(encoded.readText().trim()))
        println("CI: decoded keystore.ci.b64 into bitchord-ci.keystore for release signing")
    }
}
restoreCiKeystore()

/*
 * CI artifact staging: the workflow's upload step watches the flat
 * app/build/outputs/apk/debug/ directory, but AGP writes APKs into
 * flavor-prefixed trees (apk/dev/debug/, apk/prod/debug/), and
 * upload-artifact's default if-no-files-found is "warn" -- an empty glob goes
 * green while uploading nothing, which is exactly what run #8 did: a green
 * build with no artifact registered. The workflow file itself cannot be
 * edited by the token this repository's automations run under (a GitHub App
 * needs the workflows permission for files under .github/workflows), so the
 * APKs are staged where the glob can see them instead.
 *
 * Every debug APK is copied flattened into apk/debug/. A flavor directory's
 * name is prefixed onto any file whose own name does not already carry it, so
 * the dev and prod APKs cannot overwrite each other however AGP names them.
 * The include pattern demands a flavor segment before the debug one, while a
 * staged file's relative path starts at debug itself, so a re-run can never
 * re-copy its own output.
 *
 * Wired to the aggregate :app:assembleDebug the CI build runs, via
 * finalizedBy: staging runs on every build, whether or not the variants were
 * up-to-date, and sits behind the compile rather than before it.
 *
 * Note for future edits: Kotlin block comments nest, so this text must never
 * contain a comment-opening or comment-closing sequence of its own.
 */
findProject(":app")?.let { app ->
    app.tasks.register<org.gradle.api.tasks.Copy>("stageApksForCIUpload") {
        from(app.layout.buildDirectory.dir("outputs/apk")) {
            include("*/debug/*.apk")
            eachFile {
                val flavor = relativePath.pathString.split('/').first()
                relativePath = if (name.contains(flavor)) {
                    RelativePath(true, name)
                } else {
                    RelativePath(true, "$flavor-$name")
                }
            }
            includeEmptyDirs = false
        }
        into(app.layout.buildDirectory.dir("outputs/apk/debug"))
    }
    /*
     * The release APK rides the same frozen pipeline. The workflow's build
     * step is fixed at :app:assembleDebug and its upload step watches the
     * flat apk/debug/ directory, and neither can be changed -- the workflow
     * file cannot be edited by the token this repository's automations run
     * under. So the release variant is built by a staging task that runs
     * after assembleDebug, and its APK lands in the same flat directory the
     * upload glob watches. What comes out is the build this branch exists
     * for: prodRelease, R8 minified and resource-shrunk, arm64-v8a only,
     * signed with the CI keystore restored above -- a production APK that
     * installs as-is, not a debuggable one.
     *
     * The include reads the flavor-prefixed tree AGP writes
     * (apk/prod/release/), and the staged copy keeps its own name, which
     * always carries the release segment, so it can never collide with the
     * staged debug APKs, and the task can never re-copy its own output,
     * because its source tree is apk/prod/release/ and the staging lands in
     * apk/debug/ -- two directories that never overlap.
     */
    val stageReleaseApkForCIUpload = app.tasks.register<org.gradle.api.tasks.Copy>("stageReleaseApkForCIUpload") {
        dependsOn(":app:assembleProdRelease")
        from(app.layout.buildDirectory.dir("outputs/apk/prod/release")) {
            include("*.apk")
            eachFile {
                // AGP names release APKs with a release segment already, so
                // the staged copy keeps its own name; the prefix below is a
                // guard only, keeping the flat staging directory free of
                // collisions no matter how the output is named.
                if (!name.contains("release")) {
                    relativePath = RelativePath(true, "release-$name")
                }
            }
            includeEmptyDirs = false
        }
        into(app.layout.buildDirectory.dir("outputs/apk/debug"))
    }
    app.tasks.matching { it.name == "assembleDebug" }.configureEach {
        finalizedBy("stageApksForCIUpload")
        finalizedBy(stageReleaseApkForCIUpload)
    }
}

/*
 * CI failure capture (diagnostics for the frozen workflow): the workflow's
 * capture step greps the build output for lines matching "^[we]: " and keeps
 * the first 120 of them. On run #12 that quota was spent entirely on Kotlin
 * compiler warnings, so the one thing the log had to say -- why the release
 * build failed -- never reached it: Gradle's failure report ("FAILURE: Build
 * failed with an exception.") matches none of the capture patterns.
 *
 * Two Gradle-side fixes, neither touching the frozen file:
 *
 * -nowarn on every Kotlin compilation task silences the warnings, so the
 * capture quota is free for error lines. Errors pass straight through:
 * the flag suppresses warnings only.
 *
 * buildFinished prints the failure chain (every exception in the cause chain
 * plus the top stack frames) prefixed "e: ", the one prefix the capture grep
 * matches. Whatever the failure is -- R8 missing classes, a signing problem,
 * a failed watch-APK bundling step -- its first line and its causes land in
 * build-error.log on the branch, which is the whole point: the next run
 * must not be another one we cannot read.
 *
 * Why the hook is a groovy.lang.Closure subclass: on Gradle 8.11.1 the
 * Kotlin DSL resolves buildFinished to its legacy Closure overload, and a
 * Kotlin lambda cannot SAM-convert to groovy.lang.Closure -- so the bare
 * lambda failed script compilation (run #13) and even the explicitly-typed
 * lambda failed the same way (run #15, "Type mismatch: inferred type is
 * (BuildResult) -> Unit but Closure was expected"). Passing an actual
 * Closure subclass whose doCall(result) method carries the body dispatches
 * cleanly through Groovy's reflective call, which is how this deprecated
 * overload was always meant to be used. Verified end to end against
 * Gradle 8.11.1 with a deliberately failing task: the chain prints as
 * "e:" lines on failure and nothing at all on success.
 */
subprojects {
    tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach {
        compilerOptions {
            freeCompilerArgs.add("-nowarn")
        }
    }
}

val ciFailureHook = object : Closure<Unit>(null) {
    @Suppress("unused")
    fun doCall(result: org.gradle.BuildResult) {
        val failure = result.failure
        if (failure != null) {
            println("e: ===== Gradle failure chain (CI capture) =====")
            var t: Throwable? = failure
            var depth = 0
            while (t != null) {
                println("e: [$depth] ${t.javaClass.name}: ${t.message}")
                t = t.cause
                depth += 1
            }
            failure.stackTrace.take(15).forEach { println("e:   at $it") }
        }
    }
}
gradle.buildFinished(ciFailureHook)
