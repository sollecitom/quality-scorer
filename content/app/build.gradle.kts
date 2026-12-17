plugins {
    id("sollecitom.kotlin-wiring-conventions")
}

dependencies {
    implementation(projects.domain)
    implementation(projects.kotlinModel)
    implementation(projects.kotlinRules)
    implementation(projects.kotlinAnalysis)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.swissknife.test.utils)
}

// The vendored grader artefact: a single runnable fat jar the task harness invokes offline.
val fatJar = tasks.register<Jar>("fatJar") {
    archiveClassifier.set("all")
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    manifest { attributes["Main-Class"] = "sollecitom.quality.scorer.app.MainKt" }
    from(sourceSets.main.get().output)
    dependsOn(configurations.runtimeClasspath)
    from({ configurations.runtimeClasspath.get().filter { it.name.endsWith("jar") }.map { zipTree(it) } })
}

val smokeTest by tasks.registering(JavaExec::class) {
    group = "verification"
    classpath(fatJar.flatMap { it.archiveFile })
    args("--project", layout.projectDirectory.dir("src/test/resources/fixtures/clean").asFile.absolutePath)
}

tasks.check { dependsOn(smokeTest) }
