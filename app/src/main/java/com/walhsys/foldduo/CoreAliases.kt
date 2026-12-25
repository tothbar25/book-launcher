package com.walhsys.foldduo

/**
 * v196 (Step 5.1): the Intent Engine and the describe-it
 * concept layer now live in the SHARED CORE
 * (~/workspace/ecosystem/shared-core/kotlin — modules
 * intent-core + search-rank, core version in
 * com.walhsys.bookcore.BookCore). These typealiases keep
 * every existing call site in this app compiling against
 * the core types unchanged: there is exactly ONE
 * implementation of the engine now, and it is the core's.
 * New code should import the com.walhsys.bookcore types
 * directly; the aliases exist so the adoption changed no
 * behaviour-bearing call site in this build.
 */
typealias IntentSurface =
    com.walhsys.bookcore.intent.IntentSurface
typealias IntentTimeBucket =
    com.walhsys.bookcore.intent.IntentTimeBucket
typealias IntentSensitivity =
    com.walhsys.bookcore.intent.IntentSensitivity
typealias IntentReason =
    com.walhsys.bookcore.intent.IntentReason
typealias IntentFeedback =
    com.walhsys.bookcore.intent.IntentFeedback
typealias IntentContext =
    com.walhsys.bookcore.intent.IntentContext
typealias DecayedWeight =
    com.walhsys.bookcore.intent.DecayedWeight
typealias IntentProfile =
    com.walhsys.bookcore.intent.IntentProfile
typealias IntentCandidate =
    com.walhsys.bookcore.intent.IntentCandidate
typealias IntentReasonFacts =
    com.walhsys.bookcore.intent.IntentReasonFacts
typealias IntentRanking =
    com.walhsys.bookcore.intent.IntentRanking
typealias IntentEngineCore =
    com.walhsys.bookcore.intent.IntentEngineCore
typealias DescribeConcept =
    com.walhsys.bookcore.search.DescribeConcept
