plugins {
    kotlin("jvm") version "2.1.21"
    application
}

repositories { mavenCentral() }

kotlin { jvmToolchain(21) }

application { mainClass.set("ledger.MainKt") }

sourceSets.main {
    kotlin.srcDir("src")
}
