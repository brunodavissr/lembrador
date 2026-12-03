package br.com.lembrador

import android.app.Application

/**
 * Classe [Application]: é criada uma única vez, antes de qualquer tela, e vive enquanto o app estiver
 * em execução. Por isso é o lugar ideal para inicializar coisas "globais".
 *
 * Nas próximas fases ela vai criar:
 *  - o banco de dados Room e o repositório (um "container" simples de dependências);
 *  - o canal de notificação usado pelo alarme.
 */
class LembradorApplication : Application()
