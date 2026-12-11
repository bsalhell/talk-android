/*
 * Sanita Talk - Android Client
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.nextcloud.talk.communities.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nextcloud.talk.R
import com.nextcloud.talk.communities.viewmodels.CommunitiesViewModel
import com.nextcloud.talk.communities.viewmodels.CommunitiesViewModel.CommunitiesUiState
import com.nextcloud.talk.communities.viewmodels.Community
import com.nextcloud.talk.conversationlist.ui.ConversationListItem
import com.nextcloud.talk.conversationlist.ui.ConversationListItemCallbacks
import com.nextcloud.talk.data.user.model.User
import com.nextcloud.talk.models.domain.ConversationModel

private const val AVATAR_SIZE = 52
private const val AVATAR_CORNER = 14

/**
 * Communities tab: the user's Nextcloud Teams, each opening to the conversations shared with that team.
 * Conversations come from [rooms], so only chats the user has joined are listed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunitiesScreen(
    viewModel: CommunitiesViewModel,
    rooms: List<ConversationModel>,
    currentUser: User,
    onConversationClick: (ConversationModel) -> Unit,
    onConversationLongClick: (ConversationModel) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedCommunityId.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.loadCommunities() }

    val communities = (uiState as? CommunitiesUiState.Loaded)?.communities.orEmpty()
    val selected = communities.firstOrNull { it.id == selectedId }

    if (selected != null) {
        BackHandler { viewModel.selectCommunity(null) }
        CommunityDetail(
            community = selected,
            rooms = rooms,
            currentUser = currentUser,
            onBack = { viewModel.selectCommunity(null) },
            onConversationClick = onConversationClick,
            onConversationLongClick = onConversationLongClick,
            contentPadding = contentPadding,
            modifier = modifier
        )
        return
    }

    var isRefreshing by remember { mutableStateOf(false) }
    LaunchedEffect(uiState) { if (uiState !is CommunitiesUiState.Loading) isRefreshing = false }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            isRefreshing = true
            viewModel.loadCommunities(force = true)
        },
        modifier = modifier.fillMaxSize()
    ) {
        when (val state = uiState) {
            CommunitiesUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            CommunitiesUiState.Unavailable -> CommunitiesMessage(
                title = stringResource(R.string.sanita_communities_unavailable_title),
                body = stringResource(R.string.sanita_communities_unavailable_body)
            )

            CommunitiesUiState.Error -> CommunitiesMessage(
                title = stringResource(R.string.sanita_communities_error_title),
                body = stringResource(R.string.sanita_communities_error_body),
                actionLabel = stringResource(R.string.nc_retry),
                onAction = { viewModel.loadCommunities(force = true) }
            )

            is CommunitiesUiState.Loaded -> if (state.communities.isEmpty()) {
                CommunitiesMessage(
                    title = stringResource(R.string.sanita_communities_empty_title),
                    body = stringResource(R.string.sanita_communities_empty_body)
                )
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
                    items(state.communities, key = { it.id }) { community ->
                        val joinedChats = community.conversationTokens.count { token ->
                            rooms.any { it.token == token }
                        }
                        CommunityRow(
                            community = community,
                            chatCount = joinedChats,
                            onClick = { viewModel.selectCommunity(community.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityRow(community: Community, chatCount: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CommunityAvatar(community.name)
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = community.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = communitySummary(community.memberCount, chatCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun communitySummary(memberCount: Int, chatCount: Int): String =
    pluralStringResource(R.plurals.sanita_community_members, memberCount, memberCount) +
        " · " +
        pluralStringResource(R.plurals.sanita_community_chats, chatCount, chatCount)

@Composable
private fun CommunityAvatar(name: String, size: Int = AVATAR_SIZE) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(AVATAR_CORNER.dp)),
        contentAlignment = Alignment.Center
    ) {
        val initial = name.trim().firstOrNull()?.uppercase()
        if (initial != null) {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            Icon(
                Icons.Outlined.Groups,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun CommunityDetail(
    community: Community,
    rooms: List<ConversationModel>,
    currentUser: User,
    onBack: () -> Unit,
    onConversationClick: (ConversationModel) -> Unit,
    onConversationLongClick: (ConversationModel) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val chats = remember(community, rooms) {
        val tokens = community.conversationTokens.toSet()
        rooms.filter { it.token in tokens }.sortedByDescending { it.lastActivity }
    }
    val notJoined = community.conversationTokens.size - chats.size

    LazyColumn(modifier = modifier.fillMaxSize(), contentPadding = contentPadding) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_button))
                }
                CommunityAvatar(community.name, size = 44)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = community.name,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pluralStringResource(
                            R.plurals.sanita_community_members,
                            community.memberCount,
                            community.memberCount
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (community.description.isNotBlank()) {
                Text(
                    text = community.description,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            HorizontalDivider(modifier = Modifier.padding(top = 8.dp))
            Text(
                text = stringResource(R.string.sanita_community_chats_header),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (chats.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.sanita_community_no_chats),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        items(chats, key = { it.token }) { conversation ->
            ConversationListItem(
                model = conversation,
                currentUser = currentUser,
                callbacks = ConversationListItemCallbacks(
                    onClick = { onConversationClick(conversation) },
                    onLongClick = { onConversationLongClick(conversation) }
                )
            )
        }

        if (notJoined > 0) {
            item {
                Text(
                    text = pluralStringResource(R.plurals.sanita_community_not_joined, notJoined, notJoined),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun CommunitiesMessage(
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.Outlined.Groups,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.size(16.dp))
                Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.size(8.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) { Text(actionLabel) }
                }
            }
        }
    }
}
