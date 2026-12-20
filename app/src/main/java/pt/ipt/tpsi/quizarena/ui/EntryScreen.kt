package pt.ipt.tpsi.quizarena.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pt.ipt.tpsi.quizarena.Config
import pt.ipt.tpsi.quizarena.data.Level
import pt.ipt.tpsi.quizarena.game.EntryState
import pt.ipt.tpsi.quizarena.ui.theme.ArenaAccent
import pt.ipt.tpsi.quizarena.ui.theme.ArenaCyan
import pt.ipt.tpsi.quizarena.ui.theme.ArenaSurface
import pt.ipt.tpsi.quizarena.ui.theme.ArenaYellow

@Composable
fun EntryScreen(
    state: EntryState,
    initialName: String,
    initialCreationCode: String,
    onJoin: (code: String, name: String) -> Unit,
    onCreate: (level: Level, name: String, creationCode: String) -> Unit,
    onReloadLevels: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var code by rememberSaveable { mutableStateOf("") }
    var creationCode by rememberSaveable { mutableStateOf(initialCreationCode) }
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var selectedLevelId by rememberSaveable { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Cabeçalho
        Column(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(72.dp)
                    .background(Brush.linearGradient(listOf(ArenaAccent, ArenaCyan)), RoundedCornerShape(22.dp)),
                contentAlignment = Alignment.Center,
            ) { Text("QA", fontSize = 28.sp, fontWeight = FontWeight.Black) }
            Spacer(Modifier.height(10.dp))
            Text("Quiz Arena", style = MaterialTheme.typography.headlineMedium)
            Text("Trivia multijogador em sala de aula", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SectionCard {
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= Config.MAX_NAME_LENGTH) name = it },
                label = { Text("O teu nome ou alcunha") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Entrar numa sala", "Criar sala de teste").forEachIndexed { i, label ->
                SegmentedButton(
                    selected = mode == i,
                    onClick = { mode = i },
                    shape = SegmentedButtonDefaults.itemShape(i, 2),
                ) { Text(label) }
            }
        }

        if (mode == 0) {
            SectionCard {
                Text("Código da sala", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { v ->
                        code = v.filter { it.isLetterOrDigit() && it.code < 128 }.uppercase().take(Config.ROOM_CODE_LENGTH)
                    },
                    placeholder = {
                        Text(
                            "ABC12",
                            style = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center, letterSpacing = 8.sp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(textAlign = TextAlign.Center, letterSpacing = 8.sp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { focus.clearFocus(); onJoin(code, name) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { focus.clearFocus(); onJoin(code, name) },
                    enabled = !state.busy && code.length == Config.ROOM_CODE_LENGTH && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (state.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else { Icon(Icons.Filled.PlayArrow, null); Spacer(Modifier.size(8.dp)); Text("Entrar") }
                }
            }
        } else {
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Níveis publicados", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = onReloadLevels, enabled = !state.levelsLoading) {
                        Icon(Icons.Filled.Refresh, null); Spacer(Modifier.size(4.dp)); Text("Atualizar")
                    }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    state.levelsLoading -> Box(Modifier.fillMaxWidth().padding(20.dp), Alignment.Center) { CircularProgressIndicator() }
                    state.levelsError != null -> Text(state.levelsError, color = MaterialTheme.colorScheme.error)
                    state.levels.isEmpty() -> Text("Não há níveis publicados de momento.")
                    else -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        state.levels.forEach { level ->
                            LevelCard(level, selected = level.id == selectedLevelId) { selectedLevelId = level.id }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = creationCode,
                    onValueChange = { creationCode = it.take(32) },
                    label = { Text("Código de criação") },
                    supportingText = { Text("Fornecido pelo docente") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                val selected = state.levels.firstOrNull { it.id == selectedLevelId }
                Button(
                    onClick = { focus.clearFocus(); selected?.let { onCreate(it, name, creationCode) } },
                    enabled = !state.busy && selected != null && name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (state.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else { Icon(Icons.Filled.Add, null); Spacer(Modifier.size(8.dp)); Text("Criar sala e entrar") }
                }
            }
        }
    }
}

@Composable
private fun LevelCard(level: Level, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) ArenaAccent.copy(alpha = 0.25f) else ArenaSurface)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) ArenaYellow else MaterialTheme.colorScheme.surfaceVariant,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(level.displayName, fontWeight = FontWeight.Bold)
            level.description?.takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        level.totalRounds?.let { Pill("$it rondas") }
    }
}
