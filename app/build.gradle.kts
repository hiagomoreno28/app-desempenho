plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.hiago.desempenho"
    // 36 por causa do Health Connect; o targetSdk (comportamento em execução) continua 35
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hiago.desempenho"
        minSdk = 26
        targetSdk = 35
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.2." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")
    }

    // Chave fixa (commitada) para que cada APK novo instale por cima do anterior
    // sem perder os dados. É a mesma chave do Forja (repo gym-stats): assim o
    // Desempenho pode ler os dados do Forja por permissão de assinatura.
    // Só para uso pessoal (sideload), não para a Play Store.
    signingConfigs {
        create("pessoal") {
            storeFile = file("forja.keystore")
            storePassword = "forja123"
            keyAlias = "forja"
            keyPassword = "forja123"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("pessoal")
        }
        debug {
            signingConfig = signingConfigs.getByName("pessoal")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    // bloqueio com digital (BiometricPrompt precisa de FragmentActivity)
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    // instala os perfis de inicialização que vêm com o Compose: o app abre e rola mais rápido
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // backup automático uma vez por dia
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    // widget "Placar do dia" na tela inicial
    implementation("androidx.glance:glance-appwidget:1.1.1")

    // Health Connect: leitura de passos, sono e peso (opcional, em Corpo). Pede compileSdk 36 e AGP 8.9.1.
    implementation("androidx.health.connect:connect-client:1.1.0")

    // Escanear a lombada do livro: prévia da câmera (CameraX) e leitura do texto no próprio celular
    // (ML Kit com o modelo embutido, funciona sem internet).
    val camerax = "1.4.2"
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")
    // ProcessCameraProvider.getInstance devolve um ListenableFuture do Guava. O artefato "listenablefuture"
    // que as bibliotecas puxam é vazio de propósito (9999.0-empty); a classe de verdade vem do Guava.
    implementation("com.google.guava:guava:33.3.1-android")
    implementation("com.google.mlkit:text-recognition:16.0.1")

    val room = "2.6.1"
    implementation("androidx.room:room-runtime:$room")
    implementation("androidx.room:room-ktx:$room")
    ksp("androidx.room:room-compiler:$room")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
