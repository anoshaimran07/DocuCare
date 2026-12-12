plugins {
    id("com.android.application")
    id("pmd")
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
        versionName = "1.0"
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
            // SQE: lets Gradle build a JaCoCo test-coverage report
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

    // SQE: JUnit for unit tests, and the real org.json library so JSON parsing can be tested on the laptop
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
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