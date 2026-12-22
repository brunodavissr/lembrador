// Arquivo de build da raiz: apenas declara os plugins usados pelos módulos.
// "apply false" significa "deixe o plugin disponível, mas quem o aplica é o módulo :app".

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}
