plugins {
    id("com.android.application")
    id("pmd")
    id("jacoco")
    id("com.github.spotbugs") version "6.0.26"
}

android {
    namespace = "com.docucare.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.docucare.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // SQE/SCD: lets Gradle collect JaCoCo coverage while the unit tests run
            enableUnitTestCoverage = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.1")
    implementation("androidx.recyclerview:recyclerview:1.4.0")

    // JUnit for unit tests, and the real org.json library so JSON parsing can be tested on the laptop
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}

// ---------- JaCoCo: coverage of the core logic (model + util); GUI classes excluded ----------
tasks.register<JacocoReport>("jacocoCoreReport") {
    group = "verification"
    description = "Line coverage of the core logic (model and util packages)."
    dependsOn("testDebugUnitTest")
    reports {
        html.required.set(true)
        xml.required.set(true)
        html.outputLocation.set(file("$rootDir/docs/coverage"))
    }
    classDirectories.setFrom(
        fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")) {
            include("com/docucare/app/model/**", "com/docucare/app/util/**")
            // need Android (SharedPreferences / ContentResolver), checked manually instead
            exclude("**/User.class", "**/FileUtils.class")
        }
    )
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(layout.buildDirectory) { include("**/*.exec") })
}

// ---------- PMD (static analysis) ----------
extensions.configure<PmdExtension> {
    toolVersion = "7.7.0"
    isIgnoreFailures = true
}

tasks.register<Pmd>("pmdMain") {
    source = fileTree("src/main/java")
    classpath = files()
    ruleSetFiles = files()
    ruleSets = listOf(
        "category/java/bestpractices.xml",
        "category/java/codestyle.xml",
        "category/java/design.xml",
        "category/java/errorprone.xml",
        "category/java/performance.xml"
    )
    ignoreFailures = true
    reports {
        html.required.set(true)
        html.outputLocation.set(file("$rootDir/pmd-report.html"))
        xml.required.set(true)
        xml.outputLocation.set(file("$rootDir/pmd-report.xml"))
    }
}

// ---------- SpotBugs (static analysis) ----------
spotbugs {
    ignoreFailures.set(true)
}

tasks.withType<com.github.spotbugs.snom.SpotBugsTask>().configureEach {
    val taskName = name
    reports.create("html") {
        required.set(true)
        outputLocation.set(file("$rootDir/$taskName.html"))
    }
}
// ---------- Javadoc HTML for all main classes -> docs/javadoc ----------
tasks.register<Javadoc>("generateJavadoc") {
    group = "documentation"
    description = "Generates Javadoc HTML for all main classes into docs/javadoc"
    dependsOn("compileDebugJavaWithJavac")
    source = fileTree("src/main/java") { include("**/*.java") }
    setDestinationDir(file("$rootDir/docs/javadoc"))
    isFailOnError = false

    val libraryJars = configurations.getByName("debugCompileClasspath").incoming.artifactView {
        attributes {
            attribute(Attribute.of("artifactType", String::class.java), "android-classes-jar")
        }
    }.files
    classpath = files(androidComponents.sdkComponents.bootClasspath) +
            libraryJars +
            fileTree(layout.buildDirectory.dir("intermediates/compile_and_runtime_not_namespaced_r_class_jar")) {
                include("**/R.jar")
            }

    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        docEncoding = "UTF-8"
        charSet = "UTF-8"
        windowTitle = "DocuCare 1.0.0 API"
        addStringOption("Xdoclint:none", "-quiet")
    }
}