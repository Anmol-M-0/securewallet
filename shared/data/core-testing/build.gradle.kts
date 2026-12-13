plugins {
    id("ivy.feature")
    id("ivy.room")
}

android {
    namespace = "day.abhi.securewallet.data.testing"
}

dependencies {
    implementation(projects.shared.data.core)
}
