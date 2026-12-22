package br.com.lembrador.ui.alarme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import br.com.lembrador.R
import br.com.lembrador.ui.tema.Dimensoes

/**
 * Conteúdo da tela que aparece quando o alarme dispara. Não conhece o AlarmManager:
 * recebe o título, a hora e um callback para fechar.
 */
@Composable
fun AlarmeScreen(
    titulo: String,
    hora: String,
    onDispensar: () -> Unit,
) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Dimensoes.EspacamentoPadrao),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.alarme_titulo),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
            Text(
                text = titulo,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))
            Text(
                text = hora,
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPadrao))
            Button(onClick = onDispensar) {
                Text(text = stringResource(R.string.alarme_dispensar))
            }
        }
    }
}
