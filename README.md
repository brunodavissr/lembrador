# Lembrador

Aplicativo Android nativo que cria lembretes a partir da sua voz: você grava um áudio
("me lembra de pagar a conta de luz amanhã às 10h"), a IA do Google (Gemini) extrai título, data e hora,
e o app agenda um despertador real que toca até com a tela bloqueada.

> Projeto de estudo, em desenvolvimento por fases. Status atual: **Fase 6 (robustez)**.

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
3. Execute o app (botão ▶) em um emulador ou aparelho.
4. Abra a aba **Configurações**, cole a chave no campo **Chave da API do Gemini** e toque em
   **Salvar chave**. A chave fica guardada somente no aparelho, fora do código e do Git.

## Estrutura de pastas

```
app/src/main/java/br/com/lembrador/
├── ui/        telas Compose (cada uma com seu ViewModel), navegação, componentes e tema (Material 3)
├── domain/    modelos e interfaces de negócio
├── data/      Room e repositório de lembretes
├── audio/     gravação de áudio
├── ai/        cliente e interpretação do áudio com o Gemini
├── alarm/     AlarmManager, notificações, tela do alarme e reagendamento
└── system/    abertura segura das telas de configurações do sistema
```

## Aviso de segurança

A chave da API é digitada na aba Configurações e fica no armazenamento privado do app
(`SharedPreferences`), sem ser embutida no código-fonte nem versionada. Ela não é criptografada;
para uso em produção, considere `EncryptedSharedPreferences`/Android Keystore ou um servidor
intermediário que guarde a chave.

## Plano de desenvolvimento

| Fase | Objetivo |
|---|---|
| 0 | Fundação: projeto Gradle, tema, navegação e configurações |
| 1 | Persistência com Room e lista de lembretes |
| 2 | Gravação de áudio |
| 3 | Integração com o Gemini |
| 4 | Alarme exato (AlarmManager) |
| 5 | Tela de toque do alarme (Full-Screen Intent) |
| 6 | Robustez (reinício do aparelho, permissões negadas, erros) |
| 7 | Testes e publicação |
