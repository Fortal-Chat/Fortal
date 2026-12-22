package ru.fortal.android.feature.communities.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.fortal.android.R
import ru.fortal.android.domain.model.AuthError
import ru.fortal.android.domain.model.Community
import ru.fortal.android.feature.auth.presentation.toUiText

@Composable
fun CommunitiesRoute(
    username: String,
    onLogout: () -> Unit,
    onOpenCommunity: (Community) -> Unit,
    viewModel: CommunitiesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.sessionExpired) {
        if(state.sessionExpired){
            onLogout()
        }
    }

    CommunitiesScreen(
        username = username,
        state = state,
        onLogout = onLogout,
        onOpenCommunity = onOpenCommunity,
        onRefresh = viewModel::loadCommunities,
        onShowCreate = viewModel::showCreateDialog,
        onHideCreate = viewModel::hideCreateDialog,
        onCreate = viewModel::createCommunity,
        onClearCreateError = viewModel::clearCreateError
    )
}

@Composable
fun CommunitiesScreen(
    username: String,
    state: CommunitiesUiState,
    onLogout: () -> Unit,
    onOpenCommunity: (Community) -> Unit,
    onRefresh: () -> Unit,
    onShowCreate: () -> Unit,
    onHideCreate: () -> Unit,
    onCreate: (String) -> Unit,
    onClearCreateError: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.home_welcome,
                    username
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )

            TextButton(onClick = onLogout) {
                Text(
                    stringResource(R.string.auth_logout_button)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.communities_title
                ),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onShowCreate,
                enabled = !state.isLoading &&
                        !state.isCreating &&
                        !state.sessionExpired
            ) {
                Text(
                    stringResource(R.string.communities_create)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        if (state.isLoading && state.communities.isNotEmpty()) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
        }

        // Показываем ошибку обновления, сохраняя
        // уже загруженные сообщества.
        val loadError = state.loadError

        if (loadError != null && state.communities.isNotEmpty()) {
            Text(
                text = loadError.toUiText().asString(),
                color = MaterialTheme.colorScheme.error
            )

            TextButton(onClick = onRefresh) {
                Text(stringResource(R.string.auth_retry_button))
            }

            Spacer(Modifier.height(12.dp))
        }

        when {
            state.isLoading && state.communities.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            loadError != null && state.communities.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = loadError.toUiText().asString(),
                        color = MaterialTheme.colorScheme.error
                    )

                    Spacer(Modifier.height(12.dp))

                    Button(onClick = onRefresh) {
                        Text(
                            stringResource(R.string.auth_retry_button)
                        )
                    }
                }
            }

            state.communities.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(
                            R.string.communities_empty_title
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = stringResource(
                            R.string.communities_empty_hint
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = state.communities,
                        key = { it.id }
                    ) { community ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onOpenCommunity(community)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = community.name,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Spacer(Modifier.height(4.dp))

                                Text(
                                    text = stringResource(
                                        R.string.communities_item_subtitle
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isCreateDialogVisible) {
        CreateCommunityDialog(
            isCreating = state.isCreating,
            error = state.createError,
            onDismiss = onHideCreate,
            onCreate = onCreate,
            onClearError = onClearCreateError
        )
    }
}

@Composable
private fun CreateCommunityDialog(
    isCreating: Boolean,
    error: AuthError?,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onClearError: () -> Unit
) {
    var name by rememberSaveable {
        mutableStateOf("")
    }

    val normalizedName = name.trim()
    val isValid = normalizedName.length in 2..100

    AlertDialog(
        onDismissRequest = {
            if (!isCreating) {
                onDismiss()
            }
        },
        title = {
            Text(
                stringResource(R.string.communities_new_title)
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { newValue ->
                        name = newValue
                        onClearError()
                    },
                    label = {
                        Text(
                            stringResource(R.string.communities_name)
                        )
                    },
                    supportingText = {
                        Text(
                            stringResource(
                                R.string.communities_name_hint
                            )
                        )
                    },
                    singleLine = true,
                    enabled = !isCreating,
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = error.toUiText().asString(),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onCreate(normalizedName)
                },
                enabled = isValid && !isCreating
            ) {
                Text(
                    if (isCreating) {
                        stringResource(R.string.communities_creating)
                    } else {
                        stringResource(R.string.communities_create)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCreating
            ) {
                Text(
                    stringResource(R.string.communities_cancel)
                )
            }
        }
    )
}