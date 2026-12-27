package br.com.lembrador.ui.lista

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.lembrador.R
import br.com.lembrador.domain.FormatoLembrete
import br.com.lembrador.domain.Lembrete
import br.com.lembrador.ui.tema.Dimensoes
import java.time.LocalDate
import java.time.YearMonth

/**
 * Visualização em calendário mensal dos lembretes.
 *
 * O mês inteiro aparece em uma grade; os dias com lembretes ganham um marcador.
 * Ao tocar em um dia, os lembretes daquela data aparecem logo abaixo.
 */
@Composable
fun CalendarioLembretes(
    lembretes: List<Lembrete>,
    onExcluir: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val hoje = remember { LocalDate.now() }
    var mesSelecionado by remember { mutableStateOf(YearMonth.from(hoje)) }
    var dataSelecionada by remember { mutableStateOf(hoje) }

    val lembretesPorData = remember(lembretes) {
        lembretes.groupBy { lembrete -> lembrete.data }
    }
    val diasDoMes = remember(mesSelecionado) {
        gerarDiasDoCalendario(mesSelecionado)
    }
    val nomesDosDias = stringArrayResource(R.array.calendario_dias_semana)

    fun mudarMes(quantidade: Long) {
        val novoMes = mesSelecionado.plusMonths(quantidade)
        mesSelecionado = novoMes
        // Ao trocar de mês, já deixa selecionado hoje (se for o mês atual) ou o dia 1.
        dataSelecionada = if (YearMonth.from(hoje) == novoMes) hoje else novoMes.atDay(1)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Dimensoes.EspacamentoPadrao),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { mudarMes(-1) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = stringResource(R.string.calendario_mes_anterior),
                )
            }
            Text(
                text = FormatoLembrete.mes(mesSelecionado),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { mudarMes(1) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = stringResource(R.string.calendario_proximo_mes),
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            nomesDosDias.forEach { nome ->
                Text(
                    text = nome,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))

        Column(modifier = Modifier.fillMaxWidth()) {
            diasDoMes.chunked(7).forEach { semana ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    semana.forEach { dia ->
                        DiaDoCalendario(
                            dia = dia,
                            pertenceAoMes = YearMonth.from(dia) == mesSelecionado,
                            selecionado = dia == dataSelecionada,
                            eHoje = dia == hoje,
                            temLembrete = !lembretesPorData[dia].isNullOrEmpty(),
                            onClick = {
                                dataSelecionada = dia
                                if (YearMonth.from(dia) != mesSelecionado) {
                                    mesSelecionado = YearMonth.from(dia)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPadrao))

        Text(
            text = stringResource(
                R.string.calendario_lembretes_do_dia,
                FormatoLembrete.data(dataSelecionada),
            ),
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(modifier = Modifier.height(Dimensoes.EspacamentoPequeno))

        val lembretesDoDia = lembretesPorData[dataSelecionada].orEmpty()
        if (lembretesDoDia.isEmpty()) {
            Text(
                text = stringResource(
                    if (lembretes.isEmpty()) R.string.lista_vazia else R.string.calendario_sem_lembretes_dia,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimensoes.EspacamentoPequeno),
            ) {
                // `key` diz ao Compose qual item é qual, para ele animar e reaproveitar corretamente.
                items(items = lembretesDoDia, key = { it.id }) { lembrete ->
                    ItemLembrete(
                        lembrete = lembrete,
                        onExcluir = { onExcluir(lembrete.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaDoCalendario(
    dia: LocalDate,
    pertenceAoMes: Boolean,
    selecionado: Boolean,
    eHoje: Boolean,
    temLembrete: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val corDoTexto = when {
        selecionado -> MaterialTheme.colorScheme.onPrimary
        !pertenceAoMes -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val corDeFundo = when {
        selecionado -> MaterialTheme.colorScheme.primary
        eHoje -> MaterialTheme.colorScheme.surfaceVariant
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0f)
    }

    Box(
        modifier = modifier
            .padding(2.dp)
            .aspectRatio(1f)
            .clip(CircleShape)
            .background(corDeFundo)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = dia.dayOfMonth.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = corDoTexto,
                fontWeight = if (eHoje) FontWeight.Bold else FontWeight.Normal,
            )
            if (temLembrete) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            if (selecionado) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        ),
                )
            }
        }
    }
}

@Composable
internal fun ItemLembrete(
    lembrete: Lembrete,
    onExcluir: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimensoes.EspacamentoPadrao),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = lembrete.titulo,
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(
                        R.string.data_hora_lembrete,
                        FormatoLembrete.data(lembrete.data),
                        FormatoLembrete.hora(lembrete.hora),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            TextButton(onClick = onExcluir) {
                Text(text = stringResource(R.string.excluir))
            }
        }
    }
}

/**
 * Monta as datas que aparecem na grade do mês, começando no domingo e terminando no sábado.
 * Inclui alguns dias dos meses vizinhos para completar as semanas.
 */
private fun gerarDiasDoCalendario(mes: YearMonth): List<LocalDate> {
    val primeiroDia = mes.atDay(1)
    val diasAntes = primeiroDia.dayOfWeek.value % DIAS_POR_SEMANA
    val inicio = primeiroDia.minusDays(diasAntes.toLong())

    val ultimoDia = mes.atEndOfMonth()
    val diasDepois = DIAS_POR_SEMANA - 1 - (ultimoDia.dayOfWeek.value % DIAS_POR_SEMANA)
    val fim = ultimoDia.plusDays(diasDepois.toLong())

    return generateSequence(inicio) { dia -> dia.plusDays(1) }
        .takeWhile { dia -> !dia.isAfter(fim) }
        .toList()
}

private const val DIAS_POR_SEMANA = 7
