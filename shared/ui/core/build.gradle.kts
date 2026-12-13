plugins {
    id("ivy.feature")
}

android {
    namespace = "day.abhi.securewallet.ui"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
}