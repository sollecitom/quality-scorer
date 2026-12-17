plugins {
    id("sollecitom.kotlin-application-conventions")
}

dependencies {
    api(projects.domain)
    api(projects.kotlinModel)

    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.swissknife.test.utils)
}
