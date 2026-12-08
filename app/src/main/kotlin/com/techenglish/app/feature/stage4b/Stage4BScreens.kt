package com.techenglish.app.feature.stage4b

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.techenglish.app.core.designsystem.Chunky3DButton
import com.techenglish.app.core.designsystem.MonoTagTextStyle
import com.techenglish.app.core.designsystem.TactileCard
import com.techenglish.app.core.designsystem.TactileChip
import com.techenglish.app.core.designsystem.TactileSnackbarHost
import com.techenglish.app.core.designsystem.TactileTextField
import com.techenglish.app.core.designsystem.TactileTheme
import com.techenglish.app.core.designsystem.TactileTopBar
import com.techenglish.app.core.designsystem.navigationBarContentPadding
import com.techenglish.app.feature.stage3.OfflineModeBanner

// =========================================================================
// 2. Squads Screen (ФТ-14.4: 5–10 devs, Weekly Goal, Non-Ranked Bonus)
// =========================================================================

@Composable
fun SquadsScreen(
    onBack: () -> Unit,
    viewModel: SquadsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    SquadsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onCreateSquad = viewModel::createSquad,
        onJoinSquad = viewModel::joinSquad,
        onLeaveSquad = viewModel::leaveSquad
    )
}

@Composable
fun SquadsContent(
    state: SquadsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreateSquad: (String) -> Unit,
    onJoinSquad: (String) -> Unit,
    onLeaveSquad: () -> Unit
) {
    var squadName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Учебные отряды",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding(),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: управление отрядом требует подключения к сети.") }
            }

            item {
                TactileCard(
                    containerColor = palette.selectedTileSurface,
                    borderColor = palette.accentBlue,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = palette.accentBlue)
                        Text(
                            text = "Отряд: 5–10 разработчиков, общая недельная цель XP. Множитель следующей недели не влияет на рейтинговый XP лидербордов.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            val squad = state.squad
            if (squad == null) {
                item {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Создать новый отряд", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            TactileTextField(
                                value = squadName,
                                onValueChange = { squadName = it },
                                label = "Название отряда (например, Kotlin Guild)",
                                supportingText = if (squadName.trim().length < 3) "Минимум 3 символа" else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Chunky3DButton(
                                text = "Создать отряд",
                                onClick = {
                                    onCreateSquad(squadName)
                                    squadName = ""
                                },
                                enabled = squadName.trim().length >= 3 && !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )

                            HorizontalDivider(thickness = 2.dp, color = palette.borderSubtle)

                            Text("Или вступить по коду приглашения", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            TactileTextField(
                                value = inviteCode,
                                onValueChange = { inviteCode = it },
                                label = "Код приглашения (SQ-XXXXXX)",
                                supportingText = if (inviteCode.trim().length < 4) "Введите код от 4 символов" else null,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Chunky3DButton(
                                text = "Вступить в отряд",
                                onClick = {
                                    onJoinSquad(inviteCode)
                                    inviteCode = ""
                                },
                                containerColor = palette.accentBlue,
                                lipColor = palette.accentBlueLip,
                                contentColor = palette.onAccentBlue,
                                enabled = inviteCode.trim().length >= 4 && !state.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                item {
                    TactileCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(squad.name, style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                    Text(
                                        text = "Код: ${squad.inviteCode} • Участников: ${squad.memberCount}/10",
                                        style = MonoTagTextStyle,
                                        color = palette.accentBlue
                                    )
                                }
                                Text(
                                    text = "${squad.nextWeekBonusMultiplier}x",
                                    style = MonoTagTextStyle,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryGreen
                                )
                            }
                            LinearProgressIndicator(
                                progress = { squad.progressFraction },
                                color = palette.primaryGreen,
                                trackColor = palette.surfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                            )
                            Text(
                                text = "Недельная цель: ${squad.currentWeekXp} / ${squad.weeklyGoalXp} XP" +
                                    if (!squad.isActiveForChallenge) " (нужно ≥ 5 участников для активации)" else " • Челлендж активен",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                            Chunky3DButton(
                                text = "Покинуть отряд",
                                onClick = onLeaveSquad,
                                containerColor = palette.surfaceElevated,
                                lipColor = palette.borderSubtle,
                                contentColor = palette.textPrimary,
                                borderColor = palette.borderSubtle,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                items(squad.members, key = { it.userId }) { m ->
                    TactileCard(
                        contentPadding = PaddingValues(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("@${m.username}", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Text(m.rankTitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                            Text("${m.weeklyXp} XP", style = MonoTagTextStyle, color = palette.accentBlue)
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 3. Dictionary Crowdsourcing «PR в словарь» Screen (ФТ-14.3)
// =========================================================================

@Composable
fun CrowdsourcePrScreen(
    onBack: () -> Unit,
    viewModel: CrowdsourcePrViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { snackbarHostState.showSnackbar(it) }
    }

    CrowdsourcePrContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onRefresh = viewModel::refreshPrs,
        onSubmitPr = viewModel::submitPr,
        onVotePr = viewModel::votePr,
        onReportPr = viewModel::reportPr
    )
}

@Composable
fun CrowdsourcePrContent(
    state: CrowdsourcePrUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSubmitPr: (term: String, trRu: String, trTg: String, defRu: String, sourceRef: String, licenseAccepted: Boolean) -> Unit,
    onVotePr: (String, Int) -> Unit,
    onReportPr: (String, String) -> Unit
) {
    var term by remember { mutableStateOf("") }
    var trRu by remember { mutableStateOf("") }
    var trTg by remember { mutableStateOf("") }
    var defRu by remember { mutableStateOf("") }
    var sourceRef by remember { mutableStateOf("") }
    var licenseAccepted by remember { mutableStateOf(false) }

    val palette = TactileTheme.palette
    Scaffold(
        containerColor = palette.bgCanvas,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TactileTopBar(
                title = "Краудсорсинг словаря",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Обновить", tint = palette.textPrimary)
                    }
                }
            )
        },
        snackbarHost = { TactileSnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.bgCanvas)
                .padding(padding)
                .imePadding(),
            contentPadding = navigationBarContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.isOffline) {
                item { OfflineModeBanner("Офлайн-режим: отправка и голосование по PR в словарь доступны онлайн.") }
            }

            item {
                val elig = state.eligibility
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (elig.isEligible) Icons.Rounded.WorkspacePremium else Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (elig.isEligible) palette.primaryGreen else palette.accentGold
                            )
                            Text(
                                text = if (elig.isEligible) "Допуск к «PR в словарь» открыт" else "Условия допуска Contributor",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                        }
                        EligibilityRow("Ранг Middle Developer и выше (≥ 600 XP)", elig.meetsRankMiddlePlus)
                        EligibilityRow("Возраст аккаунта ≥ 14 дней", elig.meetsAccountAge14Days)
                        EligibilityRow("Изучено ≥ 100 терминов", elig.meetsLearnedTerms100)
                        EligibilityRow("0 подтверждённых жалоб модерации", elig.meetsZeroConfirmedReports)
                    }
                }
            }

            item {
                TactileCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Предложить правку или перевод (RU / TJ)", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        TactileTextField(
                            value = term,
                            onValueChange = { term = it },
                            label = "Термин (EN)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = trRu,
                            onValueChange = { trRu = it },
                            label = "Перевод (RU)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = trTg,
                            onValueChange = { trTg = it },
                            label = "Перевод на таджикский (TJ, опционально)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = defRu,
                            onValueChange = { defRu = it },
                            label = "Краткое определение (опционально)",
                            singleLine = false,
                            modifier = Modifier.fillMaxWidth()
                        )
                        TactileTextField(
                            value = sourceRef,
                            onValueChange = { sourceRef = it },
                            label = "Источник (HTTPS URL или RFC/IEEE/NIST/ISO)",
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { licenseAccepted = !licenseAccepted }
                        ) {
                            Checkbox(checked = licenseAccepted, onCheckedChange = { licenseAccepted = it })
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Я соглашаюсь на публикацию вклада под открытой лицензией проекта (CC BY-SA 4.0) для получения бейджа Contributor.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        if (!state.eligibility.isEligible || !licenseAccepted || term.isBlank()) {
                            Text(
                                text = when {
                                    !state.eligibility.isEligible -> "Доступно после выполнения 4 условий Contributor выше"
                                    term.isBlank() -> "Укажите английский термин для PR"
                                    else -> "Подтвердите лицензию CC BY-SA 4.0 для отправки"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Chunky3DButton(
                            text = "Отправить PR в словарь",
                            onClick = {
                                onSubmitPr(term, trRu, trTg, defRu, sourceRef, licenseAccepted)
                                term = ""
                                trRu = ""
                                trTg = ""
                                defRu = ""
                                sourceRef = ""
                            },
                            enabled = state.eligibility.isEligible && licenseAccepted && term.isNotBlank() && !state.isBusy,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Text("Заявки сообщества (${state.prs.size})", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
            }

            items(state.prs, key = { it.id }) { pr ->
                TactileCard(
                    contentPadding = PaddingValues(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${pr.term} • ${pr.status.labelRu}",
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TactileChip(
                                    label = "${pr.upvotes}",
                                    selected = false,
                                    onClick = { onVotePr(pr.id, 1) },
                                    leadingIcon = Icons.Rounded.KeyboardArrowUp,
                                    useMonoStyle = true
                                )
                                IconButton(onClick = { onReportPr(pr.id, "Недостоверный источник или спам") }) {
                                    Icon(Icons.Rounded.Flag, contentDescription = "Пожаловаться на PR", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        if (pr.proposedTranslationRu.isNotBlank()) {
                            Text("RU: ${pr.proposedTranslationRu}", style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                        }
                        if (pr.proposedTranslationTg.isNotBlank()) {
                            Text("TJ: ${pr.proposedTranslationTg}", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        Text(
                            text = "@${pr.authorUsername} • Источник: ${pr.sourceReference}",
                            style = MonoTagTextStyle,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EligibilityRow(label: String, met: Boolean) {
    val palette = TactileTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
            contentDescription = null,
            tint = if (met) palette.primaryGreen else palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (met) palette.textPrimary else palette.textSecondary
        )
    }
}
