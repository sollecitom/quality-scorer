plugins {
    id("sollecitom.kotlin-adapter-conventions")
}

dependencies {
    api(projects.kotlinModel)

    testImplementation(libs.swissknife.test.utils)
}
