plugins {
    id("ivy.widget")
}

android {
    namespace = "day.abhi.securewallet.widget"
}

dependencies {
    implementation(projects.shared.base)
    implementation(projects.shared.domain)
}
