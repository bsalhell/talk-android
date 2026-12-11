/*
 * Sanita Talk - Android Client
 *
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.nextcloud.talk.communities.data

import com.nextcloud.talk.models.json.teams.TeamResourcesOverall
import com.nextcloud.talk.models.json.teams.TeamsOverall

interface CommunitiesRepository {
    suspend fun getTeams(credentials: String, baseUrl: String): TeamsOverall
    suspend fun getTeamResources(credentials: String, baseUrl: String, teamId: String): TeamResourcesOverall
}
