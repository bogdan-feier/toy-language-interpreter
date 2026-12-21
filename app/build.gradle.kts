plugins {
    application
    checkstyle
    id("com.diffplug.spotless") version "8.5.1"
    id("org.openjfx.javafxplugin") version "0.1.0"
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation(libs.junit.jupiter)

    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

javafx {
    version = "25"
    modules = listOf("javafx.controls", "javafx.fxml")
}

application {
    mainClass = "interpreter.view.gui.GuiMain"
}

tasks.register<JavaExec>("runText") {
    group = "application"
    description = "Runs the text menu (A3-A6)."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass = "interpreter.Main"
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    standardInput = System.`in`
    workingDir = rootDir
}

spotless {
    java {
        googleJavaFormat().aosp()
    }
}

checkstyle {
    toolVersion = "14.1.0"
}

tasks.named<Test>("test") {
    useJUnitPlatform()
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
    workingDir = rootDir
}
