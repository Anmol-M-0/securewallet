plugins {
    id("ivy.feature")
}

android {
    namespace = "day.abhi.securewallet.data.model.testing"
}

dependencies {
    implementation(projects.shared.data.model)

    implementation(libs.bundles.testing)
}