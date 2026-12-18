import groovy.json.JsonSlurper
import java.nio.file.Files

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
    description = "Verify that the packaged CLI gives the clean fixture full credit."
    classpath(fatJar.flatMap { it.archiveFile })

    val fixture = layout.projectDirectory.dir("src/test/resources/fixtures/clean")
    val report = layout.buildDirectory.file("reports/smokeTest/score.json").get().asFile
    inputs.dir(fixture)
    outputs.file(report)
    args("--project", fixture.asFile, "--coverage", fixture.file("coverage.xml").asFile, "--out", report)

    doFirst { Files.deleteIfExists(report.toPath()) }
    doLast {
        val result = JsonSlurper().parse(report) as Map<*, *>
        val rules = (result["rules"] as List<*>).map { it as Map<*, *> }
        check((result["reward"] as Number).toDouble() == 1.0 &&
            rules.any { it["id"] == "coverage" && (it["score"] as Number).toDouble() == 1.0 } &&
            rules.all { (it["findings"] as List<*>).isEmpty() }) {
            "Expected full credit and no findings for the clean fixture. See $report"
        }
    }
}

tasks.check { dependsOn(smokeTest) }
