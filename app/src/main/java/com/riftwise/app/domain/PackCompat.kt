package com.riftwise.app.domain

object PackCompat {
  sealed interface Decision {
    data object NotNewer : Decision
    data object Install : Decision
    data class NeedsAppUpdate(val packVersion: Int, val minAppVersion: Int, val appVersion: Int) : Decision
  }

  fun needsAppUpdate(minAppVersion: Int, appVersionCode: Int): Boolean = minAppVersion > appVersionCode

  fun decide(packVersion: Int, minAppVersion: Int, installedVersion: Int, appVersionCode: Int): Decision =
    when {
      packVersion <= installedVersion -> Decision.NotNewer
      needsAppUpdate(minAppVersion, appVersionCode) -> Decision.NeedsAppUpdate(packVersion, minAppVersion, appVersionCode)
      else -> Decision.Install
    }
}

sealed interface PackStatus {
  data object Checking : PackStatus
  data object NoUrl : PackStatus
  data object Reset : PackStatus
  data class Installed(val packVersion: Int) : PackStatus
  data class UpToDate(val packVersion: Int) : PackStatus
  data class Failed(val reason: String) : PackStatus
  data class NeedsAppUpdate(val packVersion: Int, val minAppVersion: Int, val appVersion: Int) : PackStatus

  companion object {
    fun installed(packVersion: Int) = "installed:$packVersion"
    fun upToDate(packVersion: Int) = "uptodate:$packVersion"
    fun failed(reason: String) = "failed:$reason"
    fun needsApp(packVersion: Int, minAppVersion: Int, appVersion: Int) = "needsapp:$packVersion:$minAppVersion:$appVersion"

    fun parse(code: String): PackStatus {
      val head = code.substringBefore(':')
      val rest = code.substringAfter(':', "")
      fun int(s: String) = s.toIntOrNull() ?: 0
      return when (head) {
        "checking" -> Checking
        "no-url" -> NoUrl
        "reset" -> Reset
        "installed" -> Installed(int(rest))
        "uptodate" -> UpToDate(int(rest))
        "needsapp" -> rest.split(':').let { NeedsAppUpdate(int(it.getOrElse(0) { "" }), int(it.getOrElse(1) { "" }), int(it.getOrElse(2) { "" })) }
        else -> Failed(rest.ifEmpty { code })
      }
    }
  }
}
