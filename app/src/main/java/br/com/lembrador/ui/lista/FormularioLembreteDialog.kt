package br.com.lembrador.ui.lista

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import br.com.lembrador.R
import br.com.lembrador.domain.ErroDeLembrete
import br.com.lembrador.domain.FormatoLembrete
import br.com.lembrador.domain.millisUtcParaLocalDate
import br.com.lembrador.domain.paraMillisUtc
import br.com.lembrador.ui.tema.Dimensoes
import java.time.LocalDate
import java.time.LocalTime

/**
 * Diálogo "Novo lembrete". Os campos são mostrados com os valores do [formulario]
 * e cada alteração é avisada por uma função; o diálogo não guarda os dados por conta própria.
 *
 * Os seletores de data e hora abrem por cima do diálogo. Por isso só guardamos aqui se eles
 * estão abertos (`mutableStateOf` é um valor que, ao mudar, redesenha a tela).
 */
@Composable
fun FormularioLembreteDialog(
    formulario: FormularioLembrete,
    onFechar: () -> Unit,
    onTituloAlterado: (String) -> Unit,
    onDataAlterada: (LocalDate) -> Unit,
    onHoraAlterada: (LocalTime) -> Unit,
    onSalvar: () -> Unit,
) {
    var seletorDataAberto by remember { mutableStateOf(false) }
    var seletorHoraAberto by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onFechar,
        title = { Text(text = stringResource(R.string.novo_lembrete)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimensoes.EspacamentoPequeno)) {
                OutlinedTextField(
                    value = formulario.titulo,
                    onValueChange = onTituloAlterado,
                    label = { Text(text = stringResource(R.string.campo_titulo)) },
                    singleLine = true,
                    isError = formulario.erro == ErroDeLembrete.TituloVazio,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { seletorDataAberto = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            R.string.campo_data,
                            FormatoLembrete.data(formulario.data),
                        ),
                    )
                }
                OutlinedButton(
                    onClick = { seletorHoraAberto = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            R.string.campo_hora,
                            FormatoLembrete.hora(formulario.hora),
                        ),
                    )
                }
                formulario.erro?.let { erro ->
                    Text(
                        text = mensagemDeErro(erro),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onSalvar,
                enabled = !formulario.salvando,
            ) {
                Text(text = stringResource(R.string.salvar))
            }
        },
        dismissButton = {
            TextButton(onClick = onFechar) {
                Text(text = stringResource(R.string.cancelar))
            }
        },
    )

    if (seletorDataAberto) {
        SeletorDeData(
            dataInicial = formulario.data,
            onConfirmar = onDataAlterada,
            onFechar = { seletorDataAberto = false },
        )
    }

    if (seletorHoraAberto) {
        SeletorDeHora(
            horaInicial = formulario.hora,
            onConfirmar = onHoraAlterada,
            onFechar = { seletorHoraAberto = false },
        )
    }
}

/**
 * `when` sobre um `sealed interface`: o compilador exige um caso para cada erro possível.
 * Se um erro novo for criado, este código não compila até que a mensagem dele seja escrita.
 */
@Composable
private fun mensagemDeErro(erro: ErroDeLembrete): String {
    return when (erro) {
        ErroDeLembrete.TituloVazio -> stringResource(R.string.erro_titulo_vazio)
        ErroDeLembrete.HorarioNoPassado -> stringResource(R.string.erro_horario_no_passado)
        ErroDeLembrete.FalhaAoSalvar -> stringResource(R.string.erro_falha_ao_salvar)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorDeData(
    dataInicial: LocalDate,
    onConfirmar: (LocalDate) -> Unit,
    onFechar: () -> Unit,
) {
    // O seletor do Material 3 trabalha com milissegundos em UTC; o paraMillisUtc faz a conversão.
    val estado = rememberDatePickerState(initialSelectedDateMillis = dataInicial.paraMillisUtc())

    DatePickerDialog(
        onDismissRequest = onFechar,
        confirmButton = {
            TextButton(
                onClick = {
                    estado.selectedDateMillis?.let { millis ->
                        onConfirmar(millisUtcParaLocalDate(millis))
                    }
                    onFechar()
                },
            ) {
                Text(text = stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onFechar) {
                Text(text = stringResource(R.string.cancelar))
            }
        },
    ) {
        DatePicker(state = estado)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorDeHora(
    horaInicial: LocalTime,
    onConfirmar: (LocalTime) -> Unit,
    onFechar: () -> Unit,
) {
    val estado = rememberTimePickerState(
        initialHour = horaInicial.hour,
        initialMinute = horaInicial.minute,
        is24Hour = true,
    )

    AlertDialog(
        onDismissRequest = onFechar,
        text = { TimePicker(state = estado) },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirmar(LocalTime.of(estado.hour, estado.minute))
                    onFechar()
                },
            ) {
                Text(text = stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onFechar) {
                Text(text = stringResource(R.string.cancelar))
            }
        },
    )
}
