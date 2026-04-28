package com.socialnetwork.nativeapp.net

import java.net.URI

fun toAbsoluteMediaUrl(pathOrUrl: String?): String? {
  val raw = pathOrUrl?.trim().orEmpty()
  if (raw.isBlank()) return null
  if (raw.startsWith("http://") || raw.startsWith("https://")) return raw
  val base = AppSession.baseUrl.trim().ifBlank { return raw }
  val uri = URI(base)
  val origin = "${uri.scheme}://${uri.authority}"
  val normalized = if (raw.startsWith("/")) raw else "/$raw"
  return origin + normalized
}

