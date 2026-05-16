plugins {
    java
    application
    id("org.javamodularity.moduleplugin") version "1.8.15"
    id("org.openjfx.javafxplugin") version "0.0.13"
    id("org.beryx.jlink") version "3.2.1"
}

group = "ru.pogodaklimat"
version = "1.0.0"

val appName = "pogodaiklimatruPARSER"
val isWindowsBuild = System.getProperty("os.name").lowercase().contains("win")
System.setProperty("badass.jlink.jpackage.home", System.getProperty("java.home"))

repositories {
    mavenCentral()
}

val junitVersion = "5.12.1"
val junitPlatformVersion = "1.12.1"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

application {
    mainModule.set("ru.pogodaklimat.parser")
    mainClass.set("ru.pogodaklimat.parser.MainApplication")
}

javafx {
    version = "21.0.6"
    modules = listOf("javafx.controls", "javafx.fxml")
}

dependencies {
    implementation("org.jsoup:jsoup:1.17.2")

    testImplementation("org.junit.jupiter:junit-jupiter-api:${junitVersion}")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:${junitVersion}")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:${junitPlatformVersion}")
}

tasks.withType<Test> {
    useJUnitPlatform()
}

jlink {
    imageName.set(appName)
    imageZip.set(layout.buildDirectory.file("distributions/$appName-${javafx.platform.classifier}.zip"))
    options.set(listOf("--strip-debug", "--compress", "2", "--no-header-files", "--no-man-pages"))
    launcher {
        name = appName
    }
    jpackage {
        jpackageHome = System.getProperty("java.home")
        imageName = appName
        installerName = "$appName-$version"
        appVersion = version.toString()
        vendor = "pogodaiklimat.ru PARSER"

        if (isWindowsBuild) {
            installerType = "exe"
            installerOptions = listOf(
                "--win-dir-chooser",
                "--win-menu",
                "--win-menu-group", appName,
                "--win-per-user-install",
                "--win-shortcut"
            )
        } else {
            skipInstaller = true
        }
    }
}

tasks.register<Zip>("windowsPortableZip") {
    group = "distribution"
    description = "Builds a portable Windows ZIP with $appName.exe and bundled runtime. Run this task on Windows."
    dependsOn("jpackageImage")
    onlyIf { isWindowsBuild }

    archiveFileName.set("$appName-$version-windows-x64-portable.zip")
    destinationDirectory.set(layout.buildDirectory.dir("distributions"))
    from(layout.buildDirectory.dir("jpackage/$appName")) {
        into(appName)
    }
}
