package com.example.provapontuacao


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {

    private val repo = RankingRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                TelaRanking(repo)
            }
        }
    }
}

@Composable
fun TelaRanking(repo: RankingRepository) {
    var lista by remember { mutableStateOf(listOf<Pontuacao>()) }
    var nome by remember { mutableStateOf("") }
    var pontos by remember { mutableStateOf("") }
    var selecionado by remember { mutableStateOf<Pontuacao?>(null) }
    var corrigindo by remember { mutableStateOf(false) }
    var novoValor by remember { mutableStateOf("") }

    // Fica ouvindo o Firebase e atualiza a lista sozinho
    DisposableEffect(Unit) {
        val listener = repo.ouvirRanking { lista = it }
        onDispose { listener.remove() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        OutlinedTextField(
            value = nome,
            onValueChange = { nome = it },
            label = { Text("Nome do jogador") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = pontos,
            onValueChange = { pontos = it.filter { c -> c.isDigit() } },
            label = { Text("Pontos") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val p = pontos.toLongOrNull()
                if (nome.isNotBlank() && p != null) {
                    repo.salvar(nome.trim(), p)
                    nome = ""
                    pontos = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salvar pontuação")
        }

        Spacer(Modifier.height(16.dp))
        Text("Ranking (toque em um item para mexer)", fontWeight = FontWeight.Bold)

        LazyColumn {
            itemsIndexed(lista) { i, p ->
                Text(
                    text = "${i + 1}º  ${p.nome} - ${p.pontos} pts",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selecionado = p }
                        .padding(vertical = 12.dp)
                )
            }
        }
    }

    // Menu de opções do item tocado
    val item = selecionado
    if (item != null && !corrigindo) {
        AlertDialog(
            onDismissRequest = { selecionado = null },
            title = { Text(item.nome) },
            text = {
                Column {
                    TextButton(onClick = { repo.aumentar(item.id, 10); selecionado = null }) {
                        Text("Aumentar 10")
                    }
                    TextButton(onClick = { repo.diminuir(item.id, 10); selecionado = null }) {
                        Text("Diminuir 10")
                    }
                    TextButton(onClick = { novoValor = item.pontos.toString(); corrigindo = true }) {
                        Text("Corrigir pontuação")
                    }
                    TextButton(onClick = { repo.apagar(item.id); selecionado = null }) {
                        Text("Apagar")
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { selecionado = null }) { Text("Cancelar") } }
        )
    }

    // Tela de corrigir o valor
    if (item != null && corrigindo) {
        AlertDialog(
            onDismissRequest = { corrigindo = false; selecionado = null },
            title = { Text("Novo valor para ${item.nome}") },
            text = {
                OutlinedTextField(
                    value = novoValor,
                    onValueChange = { novoValor = it.filter { c -> c.isDigit() } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    novoValor.toLongOrNull()?.let { repo.corrigir(item.id, it) }
                    corrigindo = false
                    selecionado = null
                }) { Text("Salvar") }
            },
            dismissButton = {
                TextButton(onClick = { corrigindo = false; selecionado = null }) { Text("Cancelar") }
            }
        )
    }
}