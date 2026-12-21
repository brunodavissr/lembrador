# Lembrador

Aplicativo Android nativo que cria lembretes a partir da sua voz: você grava um áudio
("me lembra de pagar a conta de luz amanhã às 10h"), a IA do Google (Gemini) extrai título, data e hora,
e o app agenda um despertador real que toca até com a tela bloqueada.

> Projeto de estudo, em desenvolvimento por fases. Status atual: **Fase 1 (persistência com Room e lista de lembretes)**.

## Tecnologias

- Kotlin + Jetpack Compose (Material 3)
- Arquitetura MVVM
- Coroutines e Flow
- Room Database
- API do Gemini (modelo Flash)
- AlarmManager (alarmes exatos + Full-Screen Intent)

## Requisitos

- [Android Studio](https://developer.android.com/studio) (versão recente) com JDK 17 (já incluso no Android Studio)
- Android SDK 35 (instalado pelo Android Studio)
- Aparelho ou emulador com Android 8.0 (API 26) ou superior

## Como configurar

1. Clone o repositório e abra a pasta no Android Studio. Aguarde o *Gradle Sync* terminar.
2. Crie uma chave de API gratuita no [Google AI Studio](https://aistudio.google.com/apikey).
3. No arquivo `local.properties` da raiz do projeto (o Android Studio o cria com a linha `sdk.dir`),
   adicione a sua chave:

   ```properties
   GEMINI_API_KEY=cole_sua_chave_aqui
   ```

   Há um modelo em [`local.properties.example`](local.properties.example).
   O `local.properties` está no `.gitignore`: **a chave nunca é enviada ao GitHub**.
4. Execute o app (botão ▶) em um emulador ou aparelho.

## Estrutura de pastas

```
app/src/main/java/br/com/lembrador/
├── ui/        telas Compose (cada uma com seu ViewModel), navegação, componentes e tema (Material 3)
├── domain/    (fases seguintes) modelos e interfaces de negócio
├── data/      (fases seguintes) Room, repositório e cliente do Gemini
├── audio/     (fases seguintes) gravação de áudio
├── ai/        (fases seguintes) interpretação do áudio com o Gemini
└── alarm/     (fases seguintes) AlarmManager, notificações e tela do alarme
```

## Aviso de segurança

A chave da API fica embutida no APK via `BuildConfig`. Isso é adequado para estudo e uso pessoal,
mas qualquer pessoa com acesso ao APK pode extraí-la. Para distribuir publicamente, use um servidor
intermediário que guarde a chave.

## Plano de desenvolvimento

| Fase | Objetivo |
|---|---|
| 0 | Fundação: projeto Gradle, tema, navegação, `BuildConfig` com a chave |
| 1 | Persistência com Room e lista de lembretes |
| 2 | Gravação de áudio |
| 3 | Integração com o Gemini |
| 4 | Alarme exato (AlarmManager) |
| 5 | Tela de toque do alarme (Full-Screen Intent) |
| 6 | Robustez (reinício do aparelho, permissões negadas, erros) |
| 7 | Testes e publicação |
