import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    // KSP lê anotações (como as do Room) e gera código na compilação.
    // Faz o mesmo papel do kapt, que é mais antigo e deixa o build mais lento.
    alias(libs.plugins.ksp)
    // Plugin que gera o código de leitura/escrita de JSON das classes marcadas com @Serializable.
    alias(libs.plugins.kotlin.serialization)
}

// --- Leitura da chave da API a partir do local.properties (arquivo NÃO versionado) ---
// Se o arquivo ou a chave não existirem, usamos string vazia como valor padrão (fallback),
// e o app mostrará uma mensagem clara em vez de quebrar o build.
val propriedadesLocais = Properties().apply {
    val arquivo = rootProject.file("local.properties")
    if (arquivo.exists()) {
        arquivo.inputStream().use { load(it) }
    }
}
val chaveGemini: String = propriedadesLocais.getProperty("GEMINI_API_KEY", "").trim()

android {
    namespace = "br.com.lembrador"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.com.lembrador"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        // Gera a constante BuildConfig.GEMINI_API_KEY, acessível no código Kotlin.
        // As aspas escapadas fazem o valor virar um String válido no código gerado.
        buildConfigField("String", "GEMINI_API_KEY", "\"$chaveGemini\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    // O BOM (Bill of Materials) garante que todas as bibliotecas Compose usem versões compatíveis entre si.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)

    // viewModel() no Compose e collectAsStateWithLifecycle, que observa o estado
    // só enquanto a tela está visível.
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Room: banco SQLite com API em Kotlin. O compiler gera a implementação do Dao.
    // O room-ktx permite que o Dao devolva Flow e use funções suspend.
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Ktor: cliente HTTP que chama a API do Gemini. O engine OkHttp faz a conexão de rede.
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    // kotlinx.serialization converte as classes Kotlin em JSON (e o JSON de volta em classes).
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    // coroutines-test troca o relógio e o dispatcher por versões controláveis.
    // Turbine lê, em ordem, cada valor emitido por um Flow.
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    // MockEngine: simula as respostas do Gemini nos testes, sem rede.
    testImplementation(libs.ktor.client.mock)
}
