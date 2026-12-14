plugins {
    id("ivy.module")
}

android {
    namespace = "day.abhi.securewallet.integration"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.data.core)
    implementation(projects.shared.domain)

    implementation(libs.datastore)
    implementation(libs.bundles.room)

    testImplementation(projects.shared.data.modelTesting)
    testImplementation(projects.shared.data.coreTesting)
}
