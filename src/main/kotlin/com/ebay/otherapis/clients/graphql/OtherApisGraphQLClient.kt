// Copyright 2026 eBay Inc.
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.ebay.otherapis.clients.graphql

import com.ebay.otherapis.configuration.OtherApisConfiguration
import com.ebay.otherapis.configuration.TokenContext
import com.ebay.otherapis.configuration.RequestOptions
import com.ebay.otherapis.exceptions.GraphQLException
import com.ebay.otherapis.generated.graphql.*
import com.ebay.otherapis.generated.graphql.type.*
import com.apollographql.apollo.ApolloClient
import com.apollographql.apollo.api.Optional
import kotlinx.coroutines.future.future
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers

class OtherApisGraphQLClient @JvmOverloads internal constructor(
    private val apolloClient: ApolloClient,
    private val dynamicClient: DynamicGraphQLClient,
    private val config: OtherApisConfiguration,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    suspend fun userAsync(
        accessToken: String? = null
    ): UserQuery.User? {
        val prev = TokenContext.CURRENT.get()
        TokenContext.CURRENT.set(accessToken ?: prev)
        try {
            val response = apolloClient.query(UserQuery()).execute()
            if (response.hasErrors()) {
                throw GraphQLException(response.errors!!.map { it.message })
            }
            return response.dataAssertNoErrors.user
        } finally {
            TokenContext.CURRENT.set(prev)
        }
    }

    fun userFuture(accessToken: String?) =
        scope.future { userAsync(accessToken) }

    /**
     * Execute an arbitrary GraphQL query or mutation (escape hatch).
     *
     * **WARNING — GraphQL injection risk.** Never interpolate user-supplied input
     * directly into the query string. Always pass dynamic values via [variables]
     * so the server handles escaping.
     */
    fun executeRawUnsafe(
        query: String,
        variables: Any?,
        accessToken: String?,
        requestOptions: RequestOptions? = null
    ) = dynamicClient.executeRawUnsafe(query, variables, accessToken, requestOptions)
}
