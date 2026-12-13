plugins {
  id("ivy.feature")
}

android {
  namespace = "day.abhi.securewallet.poll"
}

dependencies {
  implementation(projects.shared.domain)
}